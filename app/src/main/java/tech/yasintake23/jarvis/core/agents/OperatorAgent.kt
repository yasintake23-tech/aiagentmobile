package tech.yasintake23.jarvis.core.agents

import android.graphics.Bitmap
import tech.yasintake23.jarvis.core.domain.AccessibilityNodeSnapshot
import tech.yasintake23.jarvis.core.domain.AgentRole
import tech.yasintake23.jarvis.core.domain.PlanStep
import tech.yasintake23.jarvis.core.domain.UiAction
import tech.yasintake23.jarvis.core.model.VisionRuntime

data class OperatorObservation(
    val action: UiAction,
    val isAccessibilityOnlyMode: Boolean,
    val groundedNodeSnapshot: AccessibilityNodeSnapshot?,
    val visualConfidence: Float
)

class OperatorAgent(
    private val visionRuntime: VisionRuntime = VisionRuntime()
) {
    val role: AgentRole = AgentRole.OPERATOR

    fun interpretScreenAndFormulateAction(
        step: PlanStep,
        nodeTree: AccessibilityNodeSnapshot?,
        screenshot: Bitmap?
    ): OperatorObservation {
        val isA11yOnly = visionRuntime.isInAccessibilityOnlyMode()

        val action = visionRuntime.resolveNextAction(
            stepGoal = step.description,
            targetApp = step.targetApp,
            nodeTree = nodeTree,
            screenshot = screenshot
        )

        val targetNode = if (action is UiAction.Click) {
            nodeTree?.findNodeById(action.nodeId)
        } else null

        val confidence = if (!isA11yOnly && screenshot != null) 0.95f else 0.85f

        return OperatorObservation(
            action = action,
            isAccessibilityOnlyMode = isA11yOnly,
            groundedNodeSnapshot = targetNode,
            visualConfidence = confidence
        )
    }
}
