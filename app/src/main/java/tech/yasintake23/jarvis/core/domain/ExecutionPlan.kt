package tech.yasintake23.jarvis.core.domain

import kotlinx.serialization.Serializable

@Serializable
enum class StepStatus {
    PENDING,
    EXECUTING,
    WAITING_APPROVAL,
    VERIFYING,
    COMPLETED,
    FAILED,
    SKIPPED
}

@Serializable
enum class VerificationOutcome {
    SUCCESS,
    STATE_UNCHANGED,
    UNEXPECTED_SCREEN,
    TIMEOUT,
    RECOVERABLE_REPLAN_NEEDED,
    FATAL_ERROR
}

@Serializable
data class PlanStep(
    val stepIndex: Int,
    val description: String,
    val targetApp: String? = null,
    val targetElementHint: String? = null,
    val expectedUiState: String,
    val riskLevel: SafetyRiskLevel = SafetyRiskLevel.SAFE,
    val requiresExplicitApproval: Boolean = false,
    val consequenceSummary: String? = null,
    val status: StepStatus = StepStatus.PENDING,
    val failureReason: String? = null,
    val executionDurationMs: Long = 0L
)

@Serializable
data class ExecutionPlan(
    val planId: String,
    val taskId: String,
    val goalDescription: String,
    val steps: List<PlanStep>,
    val currentStepIndex: Int = 0,
    val maxRetriesPerStep: Int = 2,
    val totalReplanLimit: Int = 3,
    val currentReplanCount: Int = 0,
    val isConsequential: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
