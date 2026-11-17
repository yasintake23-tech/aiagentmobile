package tech.yasintake23.jarvis.core.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import tech.yasintake23.jarvis.core.domain.AccessibilityNodeSnapshot
import tech.yasintake23.jarvis.core.domain.ScreenBounds
import java.util.concurrent.Executor

class JarvisAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "JarvisA11yService"

        private var instance: JarvisAccessibilityService? = null

        private val _isServiceConnected = MutableStateFlow(false)
        val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

        fun getInstance(): JarvisAccessibilityService? = instance
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isServiceConnected.value = true
        Log.i(TAG, "JarvisAccessibilityService connected and ready.")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Events are observed dynamically during step execution
    }

    override fun onInterrupt() {
        Log.w(TAG, "JarvisAccessibilityService interrupted.")
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance == this) {
            instance = null
            _isServiceConnected.value = false
        }
        Log.i(TAG, "JarvisAccessibilityService destroyed.")
    }

    /**
     * Traverses the active window and builds a sanitized AccessibilityNodeSnapshot hierarchy.
     */
    fun captureCurrentNodeHierarchy(): AccessibilityNodeSnapshot? {
        val root = rootInActiveWindow ?: return null
        return try {
            buildNodeSnapshot(root, "0")
        } finally {
            // Note: root will be recycled appropriately
        }
    }

    private fun buildNodeSnapshot(node: AccessibilityNodeInfo, pathIndex: String): AccessibilityNodeSnapshot {
        val bounds = Rect()
        node.getBoundsInScreen(bounds)

        val isPass = node.isPassword || node.className?.contains("password", ignoreCase = true) == true
        val textValue = if (isPass) "[PROTECTED PASSWORD]" else node.text?.toString()

        val childrenList = mutableListOf<AccessibilityNodeSnapshot>()
        for (i in 0 until node.childCount) {
            val child = node.getChild(i)
            if (child != null) {
                childrenList.add(buildNodeSnapshot(child, "$pathIndex.$i"))
            }
        }

        return AccessibilityNodeSnapshot(
            nodeId = pathIndex,
            className = node.className?.toString() ?: "android.view.View",
            text = textValue,
            contentDescription = node.contentDescription?.toString(),
            viewIdResourceName = node.viewIdResourceName,
            isClickable = node.isClickable,
            isEditable = node.isEditable,
            isScrollable = node.isScrollable,
            isEnabled = node.isEnabled,
            isFocused = node.isFocused,
            isPassword = isPass,
            bounds = ScreenBounds(bounds.left, bounds.top, bounds.right, bounds.bottom),
            packageName = node.packageName?.toString() ?: "",
            children = childrenList
        )
    }

    /**
     * Finds the live AccessibilityNodeInfo corresponding to a path index or ID.
     */
    fun findLiveNodeByPath(path: String): AccessibilityNodeInfo? {
        val root = rootInActiveWindow ?: return null
        if (path == "0") return root

        val indices = path.split(".").drop(1).mapNotNull { it.toIntOrNull() }
        var current: AccessibilityNodeInfo = root
        for (idx in indices) {
            if (idx in 0 until current.childCount) {
                val next = current.getChild(idx)
                if (next != null) {
                    current = next
                } else return null
            } else return null
        }
        return current
    }

    /**
     * Dispatches a tap gesture at coordinate (x, y) using GestureDescription.
     */
    fun dispatchTapGesture(x: Int, y: Int, onComplete: ((Boolean) -> Unit)? = null) {
        val path = Path().apply {
            moveTo(x.toFloat(), y.toFloat())
        }
        val stroke = GestureDescription.StrokeDescription(path, 0, 100)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()

        dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                onComplete?.invoke(true)
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                onComplete?.invoke(false)
            }
        }, null)
    }

    /**
     * Safe screenshot capture using AccessibilityService.takeScreenshot (API 30+).
     */
    fun takeScreenshot(callback: (Bitmap?) -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            takeScreenshot(
                Display.DEFAULT_DISPLAY,
                mainExecutor,
                object : TakeScreenshotCallback {
                    override fun onSuccess(screenshotResult: ScreenshotResult) {
                        try {
                            val hardwareBitmap = Bitmap.wrapHardwareBuffer(
                                screenshotResult.hardwareBuffer,
                                screenshotResult.colorSpace
                            )
                            val copy = hardwareBitmap?.copy(Bitmap.Config.ARGB_8888, false)
                            screenshotResult.hardwareBuffer.close()
                            callback(copy)
                        } catch (e: Exception) {
                            Log.e(TAG, "Screenshot extraction error: ${e.message}")
                            callback(null)
                        }
                    }

                    override fun onFailure(errorCode: Int) {
                        Log.w(TAG, "Screenshot capture failed with code: $errorCode")
                        callback(null)
                    }
                }
            )
        } else {
            callback(null)
        }
    }
}
