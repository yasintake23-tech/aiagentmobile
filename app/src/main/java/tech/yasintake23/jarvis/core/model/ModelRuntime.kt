package tech.yasintake23.jarvis.core.model

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import tech.yasintake23.jarvis.core.domain.ModelCompatibility
import tech.yasintake23.jarvis.core.domain.ModelMetadata
import java.io.File

@Serializable
data class ModelConfig(
    val maxContextTokens: Int = 2048,
    val threadCount: Int = 4,
    val useGpu: Boolean = false,
    val temperature: Float = 0.2f,
    val topP: Float = 0.9f
)

@Serializable
data class GenerationParams(
    val temperature: Float = 0.2f,
    val maxNewTokens: Int = 512,
    val stopTokens: List<String> = emptyList(),
    val jsonSchemaConstraint: String? = null
)

interface ModelRuntime {
    val backendName: String

    suspend fun load(modelMetadata: ModelMetadata, config: ModelConfig): Result<Unit>
    fun generate(prompt: String, params: GenerationParams): Flow<String>
    suspend fun unload()
    fun isLoaded(): Boolean
    fun getLoadedModel(): ModelMetadata?
    fun validateCompatibility(file: File): ModelCompatibility
}
