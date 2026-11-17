package tech.yasintake23.jarvis.core.domain

import kotlinx.serialization.Serializable

@Serializable
data class ScreenBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val centerX: Int get() = (left + right) / 2
    val centerY: Int get() = (top + bottom) / 2
    val width: Int get() = right - left
    val height: Int get() = bottom - top
}

@Serializable
data class AccessibilityNodeSnapshot(
    val nodeId: String,
    val className: String,
    val text: String? = null,
    val contentDescription: String? = null,
    val viewIdResourceName: String? = null,
    val isClickable: Boolean = false,
    val isEditable: Boolean = false,
    val isScrollable: Boolean = false,
    val isEnabled: Boolean = true,
    val isFocused: Boolean = false,
    val isPassword: Boolean = false,
    val bounds: ScreenBounds,
    val packageName: String = "",
    val children: List<AccessibilityNodeSnapshot> = emptyList()
) {
    /**
     * Converts node tree into a token-efficient semantic tree for LLM inference.
     * Skips non-interactive decorative containers and masks sensitive fields.
     */
    fun toSemanticTreeString(depth: Int = 0): String {
        val indent = "  ".repeat(depth)
        val sb = StringBuilder()

        val isInteractive = isClickable || isEditable || isScrollable
        val hasMeaningfulContent = !text.isNullOrBlank() || !contentDescription.isNullOrBlank()

        if (isInteractive || hasMeaningfulContent || depth == 0) {
            val type = className.substringAfterLast('.')
            val label = when {
                isPassword -> "[PROTECTED PASSWORD FIELD]"
                !text.isNullOrBlank() -> "\"$text\""
                !contentDescription.isNullOrBlank() -> "desc=\"$contentDescription\""
                else -> ""
            }
            val idStr = viewIdResourceName?.substringAfterLast('/')?.let { "id=$it" } ?: ""
            val flags = mutableListOf<String>().apply {
                if (isClickable) add("clickable")
                if (isEditable) add("editable")
                if (isScrollable) add("scrollable")
                if (isFocused) add("focused")
            }.joinToString(",")

            sb.appendLine("$indent- [$nodeId] $type $label $idStr ($flags) [${bounds.left},${bounds.top},${bounds.right},${bounds.bottom}]")
        }

        for (child in children) {
            val childStr = child.toSemanticTreeString(depth + 1)
            if (childStr.isNotBlank()) {
                sb.append(childStr)
            }
        }
        return sb.toString()
    }

    fun findNodeById(targetId: String): AccessibilityNodeSnapshot? {
        if (this.nodeId == targetId) return this
        for (child in children) {
            val found = child.findNodeById(targetId)
            if (found != null) return found
        }
        return null
    }

    fun findFirstInteractiveMatching(query: String): AccessibilityNodeSnapshot? {
        val q = query.lowercase()
        val textMatch = text?.lowercase()?.contains(q) == true
        val descMatch = contentDescription?.lowercase()?.contains(q) == true
        val idMatch = viewIdResourceName?.lowercase()?.contains(q) == true

        if ((textMatch || descMatch || idMatch) && (isClickable || isEditable)) {
            return this
        }
        for (child in children) {
            val found = child.findFirstInteractiveMatching(query)
            if (found != null) return found
        }
        return null
    }
}
