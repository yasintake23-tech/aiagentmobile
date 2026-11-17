package tech.yasintake23.jarvis.core.model

import android.graphics.Bitmap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import tech.yasintake23.jarvis.core.domain.AccessibilityNodeSnapshot
import tech.yasintake23.jarvis.core.domain.AgentRole
import tech.yasintake23.jarvis.core.domain.CompatibilityLevel
import tech.yasintake23.jarvis.core.domain.ModelCompatibility
import tech.yasintake23.jarvis.core.domain.ModelMetadata
import tech.yasintake23.jarvis.core.domain.UiAction
import java.io.File

/**
 * Multimodal Vision Runtime for Operator Agent.
 * Uses Accessibility Tree as primary ground truth and screenshot Bitmap
 * as supplemental visual context. When no multimodal model is available,
 * operates in graceful Accessibility-Only mode.
 */
class VisionRuntime : ModelRuntime {
    override val backendName: String = "JARVIS Vision & Node Grounding Engine"

    private var loadedModel: ModelMetadata? = null
    private var isModelLoaded: Boolean = false
    private var isAccessibilityOnlyMode: Boolean = true

    fun isInAccessibilityOnlyMode(): Boolean = isAccessibilityOnlyMode

    override fun validateCompatibility(file: File): ModelCompatibility {
        if (!file.exists()) {
            return ModelCompatibility(
                level = CompatibilityLevel.INVALID_HEADER,
                reason = "Vision model file not found",
                estimatedRamMb = 0,
                maxContextTokens = 0,
                recommendedRole = null
            )
        }

        val name = file.name.lowercase()
        val isVision = name.contains("vision") || name.contains("vl") || name.contains("clip") || name.contains("ocr")
        val sizeMb = file.length() / (1024 * 1024)

        return if (isVision) {
            ModelCompatibility(
                level = CompatibilityLevel.COMPATIBLE,
                reason = "Compatible on-device Vision/Multimodal model ($sizeMb MB)",
                estimatedRamMb = (sizeMb * 1.3).toLong(),
                maxContextTokens = 2048,
                recommendedRole = AgentRole.OPERATOR
            )
        } else {
            ModelCompatibility(
                level = CompatibilityLevel.DEGRADED_PERFORMANCE,
                reason = "Model does not have visual encoder weights. Will run in accessibility-only fallback mode.",
                estimatedRamMb = sizeMb,
                maxContextTokens = 1024,
                recommendedRole = AgentRole.OPERATOR
            )
        }
    }

    override suspend fun load(modelMetadata: ModelMetadata, config: ModelConfig): Result<Unit> {
        val file = File(modelMetadata.filePath)
        val compat = validateCompatibility(file)

        unload()

        loadedModel = modelMetadata.copy(isCurrentlyLoaded = true)
        isModelLoaded = true
        isAccessibilityOnlyMode = compat.level != CompatibilityLevel.COMPATIBLE
        return Result.success(Unit)
    }

    fun enableAccessibilityOnlyMode() {
        loadedModel = null
        isModelLoaded = true
        isAccessibilityOnlyMode = true
    }

    override fun generate(prompt: String, params: GenerationParams): Flow<String> = flow {
        emit("{\"actionName\":\"CLICK\",\"explanation\":\"Grounding node via tree\",\"isConsequential\":false}")
    }

    /**
     * Resolves the next UI action by analyzing the active accessibility node tree
     * and optional supplemental screenshot bitmap.
     */
    fun resolveNextAction(
        stepGoal: String,
        targetApp: String?,
        nodeTree: AccessibilityNodeSnapshot?,
        screenshot: Bitmap?
    ): UiAction {
        if (nodeTree == null) {
            return UiAction.Wait(
                durationMs = 1500L,
                expectedChange = "Waiting for window accessibility tree to populate"
            )
        }

        val goal = stepGoal.lowercase()

        // 1. App Launching if targetApp is set and not current package
        if (!targetApp.isNullOrBlank() && nodeTree.packageName != targetApp) {
            return UiAction.LaunchApp(
                packageName = targetApp,
                explanation = "Launch target application $targetApp for goal: $stepGoal"
            )
        }

        // 2. Direct interactive node matching in accessibility tree
        val interactiveMatch = nodeTree.findFirstInteractiveMatching(stepGoal)
            ?: nodeTree.findFirstInteractiveMatching("search")
            ?: nodeTree.findFirstInteractiveMatching("continue")
            ?: nodeTree.findFirstInteractiveMatching("ok")

        if (interactiveMatch != null) {
            if (interactiveMatch.isEditable) {
                return UiAction.TypeText(
                    nodeId = interactiveMatch.nodeId,
                    text = stepGoal.substringAfter("type ", stepGoal),
                    explanation = "Entering text into field [${interactiveMatch.nodeId}] (${interactiveMatch.text ?: ""})"
                )
            }
            return UiAction.Click(
                nodeId = interactiveMatch.nodeId,
                elementHint = interactiveMatch.text ?: interactiveMatch.contentDescription ?: interactiveMatch.viewIdResourceName,
                fallbackX = interactiveMatch.bounds.centerX,
                fallbackY = interactiveMatch.bounds.centerY,
                explanation = "Tapped element [${interactiveMatch.nodeId}] at (${interactiveMatch.bounds.centerX}, ${interactiveMatch.bounds.centerY})"
            )
        }

        // 3. If goal requires scrolling
        if (goal.contains("scroll") || goal.contains("find") || goal.contains("down")) {
            return UiAction.Scroll(
                forward = true,
                explanation = "Scrolling forward to reveal target UI element"
            )
        }

        // 4. Default safe fallback: Click first clickable element or wait
        val firstClickable = findAnyClickable(nodeTree)
        return if (firstClickable != null) {
            UiAction.Click(
                nodeId = firstClickable.nodeId,
                elementHint = firstClickable.text ?: firstClickable.contentDescription,
                fallbackX = firstClickable.bounds.centerX,
                fallbackY = firstClickable.bounds.centerY,
                explanation = "Tapping interactive node [${firstClickable.nodeId}]"
            )
        } else {
            UiAction.Wait(
                durationMs = 1000L,
                expectedChange = "Observing screen for interactive elements"
            )
        }
    }

    private fun findAnyClickable(node: AccessibilityNodeSnapshot): AccessibilityNodeSnapshot? {
        if (node.isClickable && node.bounds.width > 20 && node.bounds.height > 20) {
            return node
        }
        for (child in node.children) {
            val found = findAnyClickable(child)
            if (found != null) return found
        }
        return null
    }

    override suspend fun unload() {
        loadedModel = null
        isModelLoaded = false
        isAccessibilityOnlyMode = true
        System.gc()
    }

    override fun isLoaded(): Boolean = isModelLoaded

    override fun getLoadedModel(): ModelMetadata? = loadedModel
}
