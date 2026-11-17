package tech.yasintake23.jarvis.core.orchestrator

import android.os.SystemClock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import tech.yasintake23.jarvis.core.accessibility.AccessibilityExecutionEngine
import tech.yasintake23.jarvis.core.accessibility.ActionExecutionOutcome
import tech.yasintake23.jarvis.core.agents.AgentOutput
import tech.yasintake23.jarvis.core.agents.AnalystAgent
import tech.yasintake23.jarvis.core.agents.OperatorAgent
import tech.yasintake23.jarvis.core.agents.PlannerAgent
import tech.yasintake23.jarvis.core.domain.AccessibilityNodeSnapshot
import tech.yasintake23.jarvis.core.domain.AgentRole
import tech.yasintake23.jarvis.core.domain.AgentState
import tech.yasintake23.jarvis.core.domain.ExecutionPlan
import tech.yasintake23.jarvis.core.domain.PlanStep
import tech.yasintake23.jarvis.core.domain.StepStatus
import tech.yasintake23.jarvis.core.domain.TaskAnalysisResult
import tech.yasintake23.jarvis.core.domain.UiAction
import tech.yasintake23.jarvis.core.domain.VerificationOutcome
import tech.yasintake23.jarvis.core.memory.ActionRecordEntity
import tech.yasintake23.jarvis.core.memory.MemoryRepository
import tech.yasintake23.jarvis.core.memory.TaskRecordEntity
import tech.yasintake23.jarvis.core.model.ModelSessionManager
import tech.yasintake23.jarvis.core.security.ActionSafetyEvaluator
import tech.yasintake23.jarvis.core.security.EmergencyStopManager
import tech.yasintake23.jarvis.core.voice.VoiceAssistantEngine
import java.util.UUID

data class ExecutionLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val state: AgentState,
    val agentRole: AgentRole?,
    val message: String,
    val isError: Boolean = false
)

class AgentOrchestrator(
    private val modelSessionManager: ModelSessionManager,
    private val analystAgent: AnalystAgent = AnalystAgent(),
    private val plannerAgent: PlannerAgent = PlannerAgent(),
    private val operatorAgent: OperatorAgent = OperatorAgent(),
    private val accessibilityEngine: AccessibilityExecutionEngine,
    private val memoryRepository: MemoryRepository,
    private val emergencyStopManager: EmergencyStopManager,
    private val voiceEngine: VoiceAssistantEngine? = null,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
) {
    private val _state = MutableStateFlow(AgentState.IDLE)
    val state: StateFlow<AgentState> = _state.asStateFlow()

    private val _activeRole = MutableStateFlow<AgentRole?>(null)
    val activeRole: StateFlow<AgentRole?> = _activeRole.asStateFlow()

    private val _streamingOutput = MutableStateFlow("")
    val streamingOutput: StateFlow<String> = _streamingOutput.asStateFlow()

    private val _currentAnalysis = MutableStateFlow<TaskAnalysisResult?>(null)
    val currentAnalysis: StateFlow<TaskAnalysisResult?> = _currentAnalysis.asStateFlow()

    private val _currentPlan = MutableStateFlow<ExecutionPlan?>(null)
    val currentPlan: StateFlow<ExecutionPlan?> = _currentPlan.asStateFlow()

    private val _pendingApprovalStep = MutableStateFlow<PlanStep?>(null)
    val pendingApprovalStep: StateFlow<PlanStep?> = _pendingApprovalStep.asStateFlow()

    private val _logs = MutableStateFlow<List<ExecutionLogEntry>>(emptyList())
    val logs: StateFlow<List<ExecutionLogEntry>> = _logs.asStateFlow()

    private var activeJob: Job? = null
    private var approvalDeferred: CompletableDeferred<Boolean>? = null
    private var pauseDeferred: CompletableDeferred<Unit>? = null

    private fun log(message: String, isError: Boolean = false) {
        val entry = ExecutionLogEntry(
            state = _state.value,
            agentRole = _activeRole.value,
            message = message,
            isError = isError
        )
        val updated = _logs.value.toMutableList().apply { add(entry) }
        _logs.value = updated
    }

    /**
     * Initiates execution of a new user command through the multi-agent pipeline.
     */
    fun startTask(userPrompt: String) {
        if (_state.value != AgentState.IDLE && _state.value != AgentState.COMPLETED && _state.value != AgentState.FAILED) {
            log("Cannot start new task: existing task is in state ${_state.value}", isError = true)
            return
        }

        activeJob?.cancel()
        emergencyStopManager.resetEmergencyStop()
        _streamingOutput.value = ""
        _currentAnalysis.value = null
        _currentPlan.value = null
        _pendingApprovalStep.value = null

        activeJob = scope.launch {
            val startTime = System.currentTimeMillis()
            val taskId = "task_${System.currentTimeMillis()}"

            try {
                log("Received user request: \"$userPrompt\"")

                // PHASE 1: ANALYZING (Analyst Agent - Qwen)
                _state.value = AgentState.ANALYZING
                _activeRole.value = AgentRole.ANALYST
                log("Switching model to Analyst Agent (Qwen)...")

                val analystRuntimeResult = modelSessionManager.switchModelForRole(AgentRole.ANALYST)
                if (analystRuntimeResult.isFailure) {
                    throw IllegalStateException("Analyst model unavailable: ${analystRuntimeResult.exceptionOrNull()?.message}")
                }
                val analystRuntime = analystRuntimeResult.getOrThrow()

                log("Executing Analyst inference (intent & safety analysis)...")
                var analysisResult: TaskAnalysisResult? = null

                analystAgent.analyzeTask(userPrompt, "Local device context permitted", analystRuntime)
                    .collect { output ->
                        when (output) {
                            is AgentOutput.StreamingToken -> {
                                _streamingOutput.value += output.token
                            }
                            is AgentOutput.Success -> {
                                analysisResult = output.data
                            }
                            is AgentOutput.Error -> {
                                throw RuntimeException(output.message)
                            }
                        }
                    }

                val analysis = analysisResult ?: throw IllegalStateException("Analysis output could not be parsed.")
                _currentAnalysis.value = analysis
                memoryRepository.initializeWorkingMemory(taskId, analysis)
                log("Analysis complete. Intent: \"${analysis.userIntent}\" | Risk: ${analysis.safetyRiskLevel}")

                // Check for cancellation/emergency stop
                checkInterrupts()

                // Sequential model release: Free Analyst model to liberate RAM
                log("Releasing Analyst Agent session...")
                modelSessionManager.releaseCurrentSession()

                // PHASE 2: PLANNING (Planner Agent - Gemma)
                _state.value = AgentState.PLANNING
                _activeRole.value = AgentRole.PLANNER
                log("Switching model to Planner Agent (Gemma)...")

                val plannerRuntimeResult = modelSessionManager.switchModelForRole(AgentRole.PLANNER)
                if (plannerRuntimeResult.isFailure) {
                    throw IllegalStateException("Planner model unavailable: ${plannerRuntimeResult.exceptionOrNull()?.message}")
                }
                val plannerRuntime = plannerRuntimeResult.getOrThrow()

                val screenTreeSnapshot = accessibilityEngine.captureScreenTree()
                log("Planner formulating execution steps...")
                _streamingOutput.value = ""

                var executionPlanResult: ExecutionPlan? = null
                plannerAgent.createPlan(analysis, screenTreeSnapshot.toSemanticTreeString(), plannerRuntime)
                    .collect { output ->
                        when (output) {
                            is AgentOutput.StreamingToken -> {
                                _streamingOutput.value += output.token
                            }
                            is AgentOutput.Success -> {
                                executionPlanResult = output.data
                            }
                            is AgentOutput.Error -> {
                                throw RuntimeException(output.message)
                            }
                        }
                    }

                var plan = executionPlanResult ?: throw IllegalStateException("Plan generation failed.")
                _currentPlan.value = plan
                memoryRepository.updateWorkingPlan(plan)
                log("Plan generated: ${plan.steps.size} steps. Consequential: ${plan.isConsequential}")

                // Sequential model release: Free Planner model
                log("Releasing Planner Agent session...")
                modelSessionManager.releaseCurrentSession()

                // PHASE 3: EXECUTION & VERIFICATION LOOP
                var currentStepIdx = 0
                while (currentStepIdx < plan.steps.size) {
                    checkInterrupts()
                    handlePause()

                    val step = plan.steps[currentStepIdx]
                    log("--- Step [${step.stepIndex + 1}/${plan.steps.size}]: ${step.description} ---")

                    // 1. OBSERVING: Read UI State
                    _state.value = AgentState.OBSERVING
                    _activeRole.value = AgentRole.OPERATOR
                    val activeTree = accessibilityEngine.captureScreenTree()
                    val screenshot = accessibilityEngine.captureScreenshot()

                    // 2. SAFETY CHECK: Consequential action interception
                    val safety = ActionSafetyEvaluator.evaluateStep(step)
                    if (safety.requiresExplicitApproval) {
                        log("Step requires explicit authorization: ${safety.reason}")
                        _state.value = AgentState.WAITING_FOR_APPROVAL
                        _pendingApprovalStep.value = step
                        memoryRepository.setAwaitingApproval(true)

                        // Await user approval
                        approvalDeferred = CompletableDeferred()
                        val approved = approvalDeferred!!.await()
                        _pendingApprovalStep.value = null
                        memoryRepository.setAwaitingApproval(false)

                        if (!approved) {
                            log("User rejected step execution. Stopping task safely.", isError = true)
                            _state.value = AgentState.FAILED
                            return@launch
                        }
                        log("User approved step execution.")
                    }

                    // 3. GROUNDING & ACTION FORMULATION: Operator Agent
                    val observation = operatorAgent.interpretScreenAndFormulateAction(step, activeTree, screenshot)
                    log("Formulated UI Action: ${observation.action.actionName} (A11yOnly: ${observation.isAccessibilityOnlyMode})")

                    // 4. EXECUTING: Dispatch Action via Accessibility Engine
                    _state.value = AgentState.EXECUTING
                    log("Dispatching ${observation.action.explanation}...")
                    val stepStartTime = System.currentTimeMillis()

                    val execOutcome = accessibilityEngine.executeAction(observation.action, step.expectedUiState)
                    val stepDuration = System.currentTimeMillis() - stepStartTime

                    // Record action in episodic memory
                    memoryRepository.recordAction(
                        ActionRecordEntity(
                            taskId = taskId,
                            stepIndex = step.stepIndex,
                            actionType = observation.action.actionName,
                            explanation = observation.action.explanation,
                            targetApp = step.targetApp,
                            success = execOutcome.success,
                            verificationOutcome = execOutcome.verificationOutcome.name,
                            timestamp = System.currentTimeMillis()
                        )
                    )

                    // 5. VERIFYING: Screen State Outcome
                    _state.value = AgentState.VERIFYING
                    log("Verifying step outcome: ${execOutcome.verificationOutcome}")

                    if (execOutcome.verificationOutcome == VerificationOutcome.SUCCESS) {
                        log("Step [${step.stepIndex + 1}] completed successfully in ${stepDuration}ms.")
                        currentStepIdx++
                    } else {
                        log("Step verification failed (${execOutcome.verificationOutcome}). Initiating recovery/replan...", isError = true)

                        if (plan.currentReplanCount < plan.totalReplanLimit) {
                            _state.value = AgentState.PLANNING
                            _activeRole.value = AgentRole.PLANNER
                            val recoveredPlannerRuntime = modelSessionManager.switchModelForRole(AgentRole.PLANNER).getOrThrow()

                            var newPlan: ExecutionPlan? = null
                            plannerAgent.replan(
                                failedPlan = plan,
                                failedStepIndex = step.stepIndex,
                                failureReason = execOutcome.verificationOutcome.name,
                                currentScreenTree = execOutcome.postActionTree?.toSemanticTreeString() ?: "",
                                runtime = recoveredPlannerRuntime
                            ).collect { out ->
                                if (out is AgentOutput.Success) newPlan = out.data
                            }

                            modelSessionManager.releaseCurrentSession()

                            if (newPlan != null) {
                                plan = newPlan!!
                                _currentPlan.value = plan
                                currentStepIdx = plan.currentStepIndex
                                log("Replan successful. Proceeding with new plan.")
                                continue
                            }
                        }

                        // Replan failed or exhausted
                        throw IllegalStateException("Task failed at step ${step.stepIndex}: ${execOutcome.verificationOutcome}")
                    }
                }

                // PHASE 4: COMPLETION
                val totalDuration = System.currentTimeMillis() - startTime
                _state.value = AgentState.COMPLETED
                _activeRole.value = null
                log("Task completed successfully in ${totalDuration}ms.")

                memoryRepository.saveCompletedTask(
                    TaskRecordEntity(
                        id = taskId,
                        userPrompt = userPrompt,
                        intent = analysis.userIntent,
                        domain = analysis.targetDomain,
                        status = "COMPLETED",
                        durationMs = totalDuration,
                        timestamp = System.currentTimeMillis(),
                        replanCount = plan.currentReplanCount,
                        wasApproved = plan.isConsequential
                    )
                )

                voiceEngine?.speak("Task completed: ${analysis.userIntent}")

            } catch (ce: CancellationException) {
                log("Task cancelled by user.")
                _state.value = AgentState.PAUSED
            } catch (e: Exception) {
                log("Task execution failed: ${e.message}", isError = true)
                _state.value = AgentState.FAILED
                _activeRole.value = null

                memoryRepository.saveCompletedTask(
                    TaskRecordEntity(
                        id = taskId,
                        userPrompt = userPrompt,
                        intent = _currentAnalysis.value?.userIntent ?: "Unknown",
                        domain = _currentAnalysis.value?.targetDomain ?: "SYSTEM",
                        status = "FAILED",
                        durationMs = System.currentTimeMillis() - startTime,
                        timestamp = System.currentTimeMillis(),
                        replanCount = _currentPlan.value?.currentReplanCount ?: 0,
                        wasApproved = false
                    )
                )
            } finally {
                modelSessionManager.releaseCurrentSession()
            }
        }
    }

    fun approvePendingAction() {
        approvalDeferred?.complete(true)
    }

    fun rejectPendingAction(reason: String = "User declined action") {
        log("User declined action: $reason")
        approvalDeferred?.complete(false)
    }

    fun pauseTask() {
        if (_state.value == AgentState.EXECUTING || _state.value == AgentState.PLANNING || _state.value == AgentState.ANALYZING) {
            _state.value = AgentState.PAUSED
            pauseDeferred = CompletableDeferred()
            log("Task execution paused by user.")
        }
    }

    fun resumeTask() {
        if (_state.value == AgentState.PAUSED) {
            pauseDeferred?.complete(Unit)
            pauseDeferred = null
            log("Task resumed by user.")
        }
    }

    fun cancelTask() {
        log("Cancelling task execution...")
        activeJob?.cancel()
        _state.value = AgentState.IDLE
        _activeRole.value = null
        _pendingApprovalStep.value = null
        approvalDeferred?.cancel()
        pauseDeferred?.cancel()
    }

    fun emergencyStop() {
        log("!!! EMERGENCY STOP TRIGGERED !!! Instant shutdown.", isError = true)
        emergencyStopManager.triggerEmergencyStop()
        activeJob?.cancel()
        _state.value = AgentState.FAILED
        _activeRole.value = null
        _pendingApprovalStep.value = null
        approvalDeferred?.cancel()
        pauseDeferred?.cancel()
        scope.launch {
            modelSessionManager.releaseCurrentSession()
        }
    }

    private fun checkInterrupts() {
        if (emergencyStopManager.isEmergencyStopActive.value) {
            throw IllegalStateException("Execution aborted by Emergency Stop.")
        }
    }

    private suspend fun handlePause() {
        pauseDeferred?.await()
    }
}
