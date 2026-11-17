package tech.yasintake23.jarvis.core.agents

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json
import tech.yasintake23.jarvis.core.domain.AgentRole
import tech.yasintake23.jarvis.core.domain.ExecutionPlan
import tech.yasintake23.jarvis.core.domain.PlanStep
import tech.yasintake23.jarvis.core.domain.SafetyRiskLevel
import tech.yasintake23.jarvis.core.domain.StepStatus
import tech.yasintake23.jarvis.core.domain.TaskAnalysisResult
import tech.yasintake23.jarvis.core.model.GenerationParams
import tech.yasintake23.jarvis.core.model.ModelRuntime

class PlannerAgent {
    val role: AgentRole = AgentRole.PLANNER

    private val jsonParser = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    /**
     * Generates a structured ExecutionPlan using the Gemma model runtime.
     */
    fun createPlan(
        analysis: TaskAnalysisResult,
        activeScreenSummary: String?,
        runtime: ModelRuntime
    ): Flow<AgentOutput<ExecutionPlan>> = flow {
        val prompt = """
            <start_of_turn>user
            You are the Planner Agent (Role: Gemma) in JARVIS Android Assistant.
            Convert the following task analysis and current screen hierarchy into an executable sequential plan.
            
            Task Analysis:
            - Goal: "${analysis.userIntent}"
            - Target Domain: ${analysis.targetDomain}
            - Risk Level: ${analysis.safetyRiskLevel}
            - Requires Approval: ${analysis.requiresUserApproval}
            - Screen Hierarchy Context: ${activeScreenSummary ?: "Device home / launcher active"}
            
            Requirements:
            1. Formulate sequential PlanStep items.
            2. Mark any consequential or sensitive step (messaging, finance, deletions) with requiresExplicitApproval = true.
            3. Provide expectedUiState for each step for verification.
            4. Output ONLY valid JSON adhering to ExecutionPlan schema.
            <end_of_turn>
            <start_of_turn>model
        """.trimIndent()

        val params = GenerationParams(
            temperature = 0.2f,
            maxNewTokens = 800,
            stopTokens = listOf("<end_of_turn>", "</s>")
        )

        val fullTextBuilder = StringBuilder()

        runtime.generate(prompt, params).collect { token ->
            fullTextBuilder.append(token)
            emit(AgentOutput.StreamingToken(token))
        }

        val rawOutput = fullTextBuilder.toString()
        val plan = parseExecutionPlan(analysis, rawOutput)
        emit(AgentOutput.Success(plan))
    }

    /**
     * Replans when a step has failed or screen state verification failed.
     */
    fun replan(
        failedPlan: ExecutionPlan,
        failedStepIndex: Int,
        failureReason: String,
        currentScreenTree: String,
        runtime: ModelRuntime
    ): Flow<AgentOutput<ExecutionPlan>> = flow {
        if (failedPlan.currentReplanCount >= failedPlan.totalReplanLimit) {
            emit(AgentOutput.Error("Replan limit reached (${failedPlan.totalReplanLimit}). Task stopped safely."))
            return@flow
        }

        val prompt = """
            <start_of_turn>user
            Step $failedStepIndex failed with reason: "$failureReason".
            Current screen tree:
            $currentScreenTree
            
            Formulate a recovered ExecutionPlan with alternative safe actions. Output ONLY valid JSON.
            <end_of_turn>
            <start_of_turn>model
        """.trimIndent()

        val params = GenerationParams(temperature = 0.3f, maxNewTokens = 600)
        val fullTextBuilder = StringBuilder()

        runtime.generate(prompt, params).collect { token ->
            fullTextBuilder.append(token)
            emit(AgentOutput.StreamingToken(token))
        }

        val recoveredPlan = parseExecutionPlan(
            TaskAnalysisResult(
                taskId = failedPlan.taskId,
                rawUserPrompt = failedPlan.goalDescription,
                userIntent = failedPlan.goalDescription,
                targetDomain = "REPLAN"
            ),
            fullTextBuilder.toString()
        ).copy(
            planId = "replan_${System.currentTimeMillis()}",
            currentReplanCount = failedPlan.currentReplanCount + 1
        )

        emit(AgentOutput.Success(recoveredPlan))
    }

    private fun parseExecutionPlan(analysis: TaskAnalysisResult, rawOutput: String): ExecutionPlan {
        try {
            val jsonStart = rawOutput.indexOf('{')
            val jsonEnd = rawOutput.lastIndexOf('}')
            if (jsonStart != -1 && jsonEnd != -1 && jsonEnd > jsonStart) {
                val jsonString = rawOutput.substring(jsonStart, jsonEnd + 1)
                return jsonParser.decodeFromString<ExecutionPlan>(jsonString)
            }
        } catch (_: Exception) {
            // Fallback plan builder
        }

        val targetApp = analysis.targetApps.firstOrNull()
        val isConsequential = analysis.requiresUserApproval || analysis.safetyRiskLevel != SafetyRiskLevel.SAFE

        val steps = mutableListOf<PlanStep>()
        if (!targetApp.isNullOrBlank()) {
            steps.add(
                PlanStep(
                    stepIndex = 0,
                    description = "Launch target application $targetApp",
                    targetApp = targetApp,
                    expectedUiState = "Target app opened and responsive",
                    riskLevel = SafetyRiskLevel.SAFE,
                    requiresExplicitApproval = false
                )
            )
        }
        steps.add(
            PlanStep(
                stepIndex = steps.size,
                description = "Locate and interact with requested element for '${analysis.userIntent}'",
                targetApp = targetApp,
                expectedUiState = "Action completed on screen",
                riskLevel = analysis.safetyRiskLevel,
                requiresExplicitApproval = isConsequential,
                consequenceSummary = analysis.approvalReason
            )
        )
        steps.add(
            PlanStep(
                stepIndex = steps.size,
                description = "Verify screen state change and confirm completion",
                targetApp = targetApp,
                expectedUiState = "Verified expected UI outcome",
                riskLevel = SafetyRiskLevel.SAFE,
                requiresExplicitApproval = false
            )
        )

        return ExecutionPlan(
            planId = "plan_${System.currentTimeMillis()}",
            taskId = analysis.taskId,
            goalDescription = analysis.userIntent,
            steps = steps,
            isConsequential = isConsequential
        )
    }
}
