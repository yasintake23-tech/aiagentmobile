package tech.yasintake23.jarvis.core.security

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import tech.yasintake23.jarvis.core.domain.PlanStep
import tech.yasintake23.jarvis.core.domain.SafetyRiskLevel
import tech.yasintake23.jarvis.core.domain.UiAction

data class SafetyEvaluation(
    val riskLevel: SafetyRiskLevel,
    val requiresExplicitApproval: Boolean,
    val reason: String?
)

object ActionSafetyEvaluator {

    private val HIGH_RISK_KEYWORDS = listOf(
        "pay", "purchase", "buy", "transfer", "bank", "credit card", "debit card",
        "delete", "remove", "wipe", "format", "uninstall", "factory reset",
        "password", "pin", "credential", "biometric", "security setting"
    )

    private val SENSITIVE_KEYWORDS = listOf(
        "send", "post", "submit", "message", "sms", "email", "tweet",
        "call", "contact", "permission", "toggle", "bluetooth", "wifi", "hotspot"
    )

    private val PROTECTED_PACKAGES = listOf(
        "com.google.android.apps.walletnfcrel",
        "com.paypal.android.p2pmobile",
        "com.android.settings.password"
    )

    fun evaluateStep(step: PlanStep): SafetyEvaluation {
        if (step.requiresExplicitApproval) {
            return SafetyEvaluation(
                riskLevel = step.riskLevel,
                requiresExplicitApproval = true,
                reason = step.consequenceSummary ?: "Marked by Planner as requiring explicit confirmation."
            )
        }

        val text = "${step.description} ${step.targetApp.orEmpty()}".lowercase()

        for (kw in HIGH_RISK_KEYWORDS) {
            if (text.contains(kw)) {
                return SafetyEvaluation(
                    riskLevel = SafetyRiskLevel.HIGH_RISK,
                    requiresExplicitApproval = true,
                    reason = "Consequential action detected: contains '$kw'."
                )
            }
        }

        for (kw in SENSITIVE_KEYWORDS) {
            if (text.contains(kw)) {
                return SafetyEvaluation(
                    riskLevel = SafetyRiskLevel.SENSITIVE,
                    requiresExplicitApproval = true,
                    reason = "Sensitive user data/communication action: contains '$kw'."
                )
            }
        }

        if (step.targetApp in PROTECTED_PACKAGES) {
            return SafetyEvaluation(
                riskLevel = SafetyRiskLevel.HIGH_RISK,
                requiresExplicitApproval = true,
                reason = "Interacting with protected application package: ${step.targetApp}"
            )
        }

        return SafetyEvaluation(
            riskLevel = SafetyRiskLevel.SAFE,
            requiresExplicitApproval = false,
            reason = null
        )
    }

    fun evaluateUiAction(action: UiAction): SafetyEvaluation {
        if (action.isConsequential) {
            return SafetyEvaluation(
                riskLevel = SafetyRiskLevel.SENSITIVE,
                requiresExplicitApproval = true,
                reason = action.explanation
            )
        }

        if (action is UiAction.TypeText) {
            val lower = action.text.lowercase()
            for (kw in HIGH_RISK_KEYWORDS) {
                if (lower.contains(kw)) {
                    return SafetyEvaluation(
                        riskLevel = SafetyRiskLevel.HIGH_RISK,
                        requiresExplicitApproval = true,
                        reason = "Typing text containing high-risk keyword: '$kw'"
                    )
                }
            }
        }

        return SafetyEvaluation(
            riskLevel = SafetyRiskLevel.SAFE,
            requiresExplicitApproval = false,
            reason = null
        )
    }
}

/**
 * Emergency stop manager providing instantaneous abort functionality across all agents.
 */
class EmergencyStopManager {
    private val _isEmergencyStopActive = MutableStateFlow(false)
    val isEmergencyStopActive: StateFlow<Boolean> = _isEmergencyStopActive.asStateFlow()

    fun triggerEmergencyStop() {
        _isEmergencyStopActive.value = true
    }

    fun resetEmergencyStop() {
        _isEmergencyStopActive.value = false
    }
}

/**
 * Privacy guard to prevent credential persistence or transmission.
 */
object PrivacyGuard {
    private val SENSITIVE_INPUT_REGEX = Regex("(?i)(password|pin|otp|cvv|token|secret)")

    fun sanitizeText(input: String?): String? {
        if (input == null) return null
        return if (SENSITIVE_INPUT_REGEX.containsMatchIn(input)) {
            "[REDACTED_SENSITIVE_DATA]"
        } else input
    }
}
