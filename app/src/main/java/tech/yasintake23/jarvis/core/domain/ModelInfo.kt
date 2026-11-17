package tech.yasintake23.jarvis.core.domain

import kotlinx.serialization.Serializable

@Serializable
enum class ModelFormat(val extension: String, val displayName: String) {
    GGUF(".gguf", "GGUF Quantized"),
    LITERT(".task", "Google LiteRT / MediaPipe"),
    BIN(".bin", "LiteRT Binary"),
    UNKNOWN("", "Unknown Format")
}

@Serializable
enum class CompatibilityLevel {
    COMPATIBLE,
    DEGRADED_PERFORMANCE,
    INSUFFICIENT_RAM,
    UNSUPPORTED_ARCHITECTURE,
    INVALID_HEADER
}

@Serializable
data class ModelCompatibility(
    val level: CompatibilityLevel,
    val reason: String,
    val estimatedRamMb: Long,
    val maxContextTokens: Int,
    val recommendedRole: AgentRole?
)

@Serializable
data class ModelMetadata(
    val id: String,
    val name: String,
    val fileName: String,
    val localUri: String,
    val filePath: String,
    val fileSize: Long,
    val format: ModelFormat,
    val architecture: String,
    val quantization: String,
    val parameterCount: String,
    val contextWindow: Int,
    val compatibility: ModelCompatibility,
    val assignedRole: AgentRole?,
    val isCurrentlyLoaded: Boolean = false,
    val lastLoadedTimestamp: Long? = null
)
