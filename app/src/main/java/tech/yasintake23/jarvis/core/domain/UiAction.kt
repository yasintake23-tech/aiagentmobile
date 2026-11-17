package tech.yasintake23.jarvis.core.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed class UiAction {
    abstract val actionName: String
    abstract val explanation: String
    abstract val isConsequential: Boolean

    @Serializable
    @SerialName("click")
    data class Click(
        val nodeId: String,
        val elementHint: String? = null,
        val fallbackX: Int? = null,
        val fallbackY: Int? = null,
        override val explanation: String = "Click on element [$nodeId] ($elementHint)",
        override val isConsequential: Boolean = false
    ) : UiAction() {
        override val actionName: String = "CLICK"
    }

    @Serializable
    @SerialName("type_text")
    data class TypeText(
        val nodeId: String,
        val text: String,
        val clearExisting: Boolean = false,
        override val explanation: String = "Enter text into [$nodeId]",
        override val isConsequential: Boolean = false
    ) : UiAction() {
        override val actionName: String = "TYPE_TEXT"
    }

    @Serializable
    @SerialName("scroll")
    data class Scroll(
        val forward: Boolean = true,
        val scrollableNodeId: String? = null,
        override val explanation: String = if (forward) "Scroll down / forward" else "Scroll up / backward",
        override val isConsequential: Boolean = false
    ) : UiAction() {
        override val actionName: String = "SCROLL"
    }

    @Serializable
    @SerialName("touch_gesture")
    data class TouchGesture(
        val startX: Int,
        val startY: Int,
        val endX: Int,
        val endY: Int,
        val durationMs: Long = 300L,
        override val explanation: String = "Gesture swipe from ($startX, $startY) to ($endX, $endY)",
        override val isConsequential: Boolean = false
    ) : UiAction() {
        override val actionName: String = "TOUCH_GESTURE"
    }

    @Serializable
    @SerialName("launch_app")
    data class LaunchApp(
        val packageName: String,
        val appName: String? = null,
        override val explanation: String = "Launch application: ${appName ?: packageName}",
        override val isConsequential: Boolean = false
    ) : UiAction() {
        override val actionName: String = "LAUNCH_APP"
    }

    @Serializable
    @SerialName("system_key")
    data class SystemKey(
        val key: String, // "BACK", "HOME", "RECENTS"
        override val explanation: String = "Press system navigation key: $key",
        override val isConsequential: Boolean = false
    ) : UiAction() {
        override val actionName: String = "SYSTEM_KEY"
    }

    @Serializable
    @SerialName("wait")
    data class Wait(
        val durationMs: Long = 1000L,
        val expectedChange: String? = null,
        override val explanation: String = "Wait for UI update ($durationMs ms)",
        override val isConsequential: Boolean = false
    ) : UiAction() {
        override val actionName: String = "WAIT"
    }

    @Serializable
    @SerialName("terminate_task")
    data class TerminateTask(
        val reason: String,
        val success: Boolean,
        override val explanation: String = "Task finished: $reason",
        override val isConsequential: Boolean = false
    ) : UiAction() {
        override val actionName: String = "TERMINATE_TASK"
    }
}
