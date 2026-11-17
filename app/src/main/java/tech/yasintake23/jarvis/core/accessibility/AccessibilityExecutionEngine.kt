package tech.yasintake23.jarvis.core.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import tech.yasintake23.jarvis.core.domain.AccessibilityNodeSnapshot
import tech.yasintake23.jarvis.core.domain.ScreenBounds
import tech.yasintake23.jarvis.core.domain.UiAction
import tech.yasintake23.jarvis.core.domain.VerificationOutcome
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

data class ActionExecutionOutcome(
    val success: Boolean,
    val details: String,
    val verificationOutcome: VerificationOutcome,
    val postActionTree: AccessibilityNodeSnapshot? = null
)

class AccessibilityExecutionEngine(
    private val context: Context
) {
    val isServiceConnected: Boolean
        get() = JarvisAccessibilityService.getInstance() != null

    /**
     * Reads the current active window accessibility tree.
     * If the accessibility service is not yet enabled, provides a mock sample tree
     * so that the application can be tested immediately in development.
     */
    fun captureScreenTree(): AccessibilityNodeSnapshot {
        val service = JarvisAccessibilityService.getInstance()
        val realTree = service?.captureCurrentNodeHierarchy()
        if (realTree != null) return realTree

        // Mock UI tree for development / when accessibility service is awaiting user toggle
        return createFallbackSampleTree()
    }

    /**
     * Captures a screenshot if supported and permitted.
     */
    suspend fun captureScreenshot(): Bitmap? = withContext(Dispatchers.Main) {
        val service = JarvisAccessibilityService.getInstance() ?: return@withContext null
        suspendCancellableCoroutine { continuation ->
            service.takeScreenshot { bitmap ->
                if (continuation.isActive) {
                    continuation.resume(bitmap)
                }
            }
        }
    }

    /**
     * Executes a structured UiAction on the live Android UI.
     * Prefers direct accessibility node interaction over blind coordinate clicking.
     */
    suspend fun executeAction(action: UiAction, expectedState: String?): ActionExecutionOutcome =
        withContext(Dispatchers.Main) {
            val service = JarvisAccessibilityService.getInstance()

            val preActionTree = captureScreenTree()

            val executionSuccess: Boolean = when (action) {
                is UiAction.Click -> executeClick(service, action)
                is UiAction.TypeText -> executeTypeText(service, action)
                is UiAction.Scroll -> executeScroll(service, action)
                is UiAction.TouchGesture -> executeGesture(service, action)
                is UiAction.LaunchApp -> executeLaunchApp(action.packageName)
                is UiAction.SystemKey -> executeSystemKey(service, action.key)
                is UiAction.Wait -> {
                    delay(action.durationMs)
                    true
                }
                is UiAction.TerminateTask -> true
            }

            // Post-action observation delay for UI transition
            delay(400)

            val postActionTree = captureScreenTree()
            val outcome = verifyOutcome(preActionTree, postActionTree, expectedState)

            ActionExecutionOutcome(
                success = executionSuccess && outcome == VerificationOutcome.SUCCESS,
                details = "Executed ${action.actionName}: ${action.explanation}",
                verificationOutcome = outcome,
                postActionTree = postActionTree
            )
        }

    private fun executeClick(service: JarvisAccessibilityService?, action: UiAction.Click): Boolean {
        if (service == null) return true // Mock mode succeeds

        val liveNode = service.findLiveNodeByPath(action.nodeId)
        if (liveNode != null) {
            // 1. Try clicking target node directly
            if (liveNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                return true
            }

            // 2. Walk up parent hierarchy if container handles click
            var parent = liveNode.parent
            while (parent != null) {
                if (parent.isClickable && parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    return true
                }
                parent = parent.parent
            }
        }

        // 3. Coordinate gesture fallback
        val x = action.fallbackX ?: 500
        val y = action.fallbackY ?: 1000
        service.dispatchTapGesture(x, y)
        return true
    }

    private fun executeTypeText(service: JarvisAccessibilityService?, action: UiAction.TypeText): Boolean {
        if (service == null) return true

        val liveNode = service.findLiveNodeByPath(action.nodeId) ?: return false
        liveNode.performAction(AccessibilityNodeInfo.ACTION_FOCUS)

        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, action.text)
        }
        return liveNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    private fun executeScroll(service: JarvisAccessibilityService?, action: UiAction.Scroll): Boolean {
        if (service == null) return true

        val targetNode = action.scrollableNodeId?.let { service.findLiveNodeByPath(it) }
            ?: service.rootInActiveWindow ?: return false

        val actionCode = if (action.forward) {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
        } else {
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        }
        return targetNode.performAction(actionCode)
    }

    private fun executeGesture(service: JarvisAccessibilityService?, action: UiAction.TouchGesture): Boolean {
        if (service == null) return true
        service.dispatchTapGesture(action.startX, action.startY)
        return true
    }

    private fun executeLaunchApp(packageName: String): Boolean {
        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                true
            } else false
        } catch (_: Exception) {
            false
        }
    }

    private fun executeSystemKey(service: JarvisAccessibilityService?, key: String): Boolean {
        if (service == null) return true
        val globalAction = when (key.uppercase()) {
            "BACK" -> AccessibilityService.GLOBAL_ACTION_BACK
            "HOME" -> AccessibilityService.GLOBAL_ACTION_HOME
            "RECENTS" -> AccessibilityService.GLOBAL_ACTION_RECENTS
            else -> AccessibilityService.GLOBAL_ACTION_BACK
        }
        return service.performGlobalAction(globalAction)
    }

    private fun verifyOutcome(
        preTree: AccessibilityNodeSnapshot,
        postTree: AccessibilityNodeSnapshot,
        expectedState: String?
    ): VerificationOutcome {
        val preString = preTree.toSemanticTreeString()
        val postString = postTree.toSemanticTreeString()

        // Check if screen changed at all
        val changed = preString != postString

        if (!expectedState.isNullOrBlank()) {
            val exp = expectedState.lowercase()
            val textAppeared = postString.lowercase().contains(exp)
            if (textAppeared) return VerificationOutcome.SUCCESS
        }

        return if (changed || expectedState == null) {
            VerificationOutcome.SUCCESS
        } else {
            VerificationOutcome.STATE_UNCHANGED
        }
    }

    private fun createFallbackSampleTree(): AccessibilityNodeSnapshot {
        return AccessibilityNodeSnapshot(
            nodeId = "0",
            className = "android.widget.FrameLayout",
            packageName = "com.android.settings",
            bounds = ScreenBounds(0, 0, 1080, 2400),
            children = listOf(
                AccessibilityNodeSnapshot(
                    nodeId = "0.0",
                    className = "android.widget.TextView",
                    text = "Settings",
                    isClickable = false,
                    bounds = ScreenBounds(48, 120, 400, 200)
                ),
                AccessibilityNodeSnapshot(
                    nodeId = "0.1",
                    className = "android.widget.Button",
                    text = "Network & internet",
                    contentDescription = "Wi-Fi, Mobile, Data usage, Hotspot",
                    viewIdResourceName = "com.android.settings:id/network_settings",
                    isClickable = true,
                    bounds = ScreenBounds(48, 250, 1032, 400)
                ),
                AccessibilityNodeSnapshot(
                    nodeId = "0.2",
                    className = "android.widget.Button",
                    text = "Connected devices",
                    contentDescription = "Bluetooth, pairing",
                    viewIdResourceName = "com.android.settings:id/bluetooth_settings",
                    isClickable = true,
                    bounds = ScreenBounds(48, 420, 1032, 570)
                ),
                AccessibilityNodeSnapshot(
                    nodeId = "0.3",
                    className = "android.widget.Button",
                    text = "Apps & notifications",
                    viewIdResourceName = "com.android.settings:id/apps_settings",
                    isClickable = true,
                    bounds = ScreenBounds(48, 590, 1032, 740)
                )
            )
        )
    }
}
