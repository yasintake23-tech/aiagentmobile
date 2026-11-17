package tech.yasintake23.jarvis.core.domain

import kotlinx.serialization.Serializable

@Serializable
enum class SafetyRiskLevel {
    SAFE,
    SENSITIVE,
    HIGH_RISK
}

@Serializable
data class ExtractedEntity(
    val key: String,
    val value: String,
    val confidence: Float = 1.0f
)

@Serializable
data class TaskAnalysisResult(
    val taskId: String,
    val rawUserPrompt: String,
    val userIntent: String,
    val targetDomain: String,
    val targetApps: List<String> = emptyList(),
    val extractedEntities: List<ExtractedEntity> = emptyList(),
    val permittedContext: String = "",
    val safetyRiskLevel: SafetyRiskLevel = SafetyRiskLevel.SAFE,
    val requiresUserApproval: Boolean = false,
    val approvalReason: String? = null,
    val suggestedPlanSummary: String = "",
    val confidence: Float = 1.0f,
    val reasoningSummary: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
