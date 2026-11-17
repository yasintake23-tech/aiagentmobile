package tech.yasintake23.jarvis.core.model

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import tech.yasintake23.jarvis.core.domain.AgentRole
import tech.yasintake23.jarvis.core.domain.CompatibilityLevel
import tech.yasintake23.jarvis.core.domain.ModelCompatibility
import tech.yasintake23.jarvis.core.domain.ModelFormat
import tech.yasintake23.jarvis.core.domain.ModelMetadata
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID

sealed class ImportProgress {
    data class Progress(val bytesCopied: Long, val totalBytes: Long, val percentage: Int) : ImportProgress()
    data class Success(val metadata: ModelMetadata) : ImportProgress()
    data class Failure(val error: String) : ImportProgress()
}

class SafModelImporter(
    private val context: Context,
    private val ggufRuntime: GgufRuntime = GgufRuntime(),
    private val liteRtRuntime: LiteRtRuntime = LiteRtRuntime(),
    private val visionRuntime: VisionRuntime = VisionRuntime()
) {
    private val modelsDir: File
        get() = File(context.getExternalFilesDir(null) ?: context.filesDir, "models").apply {
            if (!exists()) mkdirs()
        }

    /**
     * Imports a model from an Android Storage Access Framework Uri.
     */
    fun importModel(uri: Uri, assignedRole: AgentRole? = null): Flow<ImportProgress> = flow {
        var tempFile: File? = null
        try {
            val contentResolver = context.contentResolver
            var fileName = "imported_model_${System.currentTimeMillis()}"
            var fileSize = 0L

            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIndex != -1) fileName = cursor.getString(nameIndex) ?: fileName
                    if (sizeIndex != -1) fileSize = cursor.getLong(sizeIndex)
                }
            }

            val targetFile = File(modelsDir, fileName)
            tempFile = File(modelsDir, "${fileName}.tmp")

            contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var bytesCopied = 0L
                    var read: Int

                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        bytesCopied += read
                        val pct = if (fileSize > 0) ((bytesCopied * 100) / fileSize).toInt() else 0
                        emit(ImportProgress.Progress(bytesCopied, fileSize, pct))
                    }
                    output.flush()
                }
            } ?: run {
                emit(ImportProgress.Failure("Failed to open input stream for Uri: $uri"))
                return@flow
            }

            if (targetFile.exists()) targetFile.delete()
            tempFile.renameTo(targetFile)

            val metadata = inspectAndCreateMetadata(targetFile, uri.toString(), assignedRole)
            emit(ImportProgress.Success(metadata))

        } catch (e: Exception) {
            tempFile?.delete()
            emit(ImportProgress.Failure("Import failed: ${e.message}"))
        }
    }

    /**
     * Inspects a local file and evaluates its compatibility and metadata.
     */
    fun inspectAndCreateMetadata(file: File, sourceUri: String = file.toURI().toString(), overrideRole: AgentRole? = null): ModelMetadata {
        val format = when {
            file.name.endsWith(".gguf", ignoreCase = true) -> ModelFormat.GGUF
            file.name.endsWith(".task", ignoreCase = true) -> ModelFormat.LITERT
            file.name.endsWith(".bin", ignoreCase = true) -> ModelFormat.BIN
            else -> ModelFormat.UNKNOWN
        }

        val compatibility: ModelCompatibility = when (format) {
            ModelFormat.GGUF -> ggufRuntime.validateCompatibility(file)
            ModelFormat.LITERT, ModelFormat.BIN -> liteRtRuntime.validateCompatibility(file)
            else -> ModelCompatibility(
                level = CompatibilityLevel.UNSUPPORTED_ARCHITECTURE,
                reason = "Unknown model format extension: ${file.extension}",
                estimatedRamMb = 0,
                maxContextTokens = 0,
                recommendedRole = null
            )
        }

        val role = overrideRole ?: compatibility.recommendedRole ?: when {
            file.name.contains("qwen", ignoreCase = true) -> AgentRole.ANALYST
            file.name.contains("gemma", ignoreCase = true) -> AgentRole.PLANNER
            file.name.contains("vision", ignoreCase = true) -> AgentRole.OPERATOR
            else -> AgentRole.ANALYST
        }

        val architecture = when {
            file.name.contains("qwen", ignoreCase = true) -> "Qwen2.5"
            file.name.contains("gemma", ignoreCase = true) -> "Gemma-2"
            file.name.contains("vision", ignoreCase = true) -> "Multimodal Vision"
            else -> "Transformer LLM"
        }

        return ModelMetadata(
            id = UUID.randomUUID().toString(),
            name = file.nameWithoutExtension,
            fileName = file.name,
            localUri = sourceUri,
            filePath = file.absolutePath,
            fileSize = file.length(),
            format = format,
            architecture = architecture,
            quantization = if (file.name.contains("q4", ignoreCase = true)) "Q4_K_M" else "Q8_0",
            parameterCount = if (file.name.contains("2b", ignoreCase = true)) "2B" else "0.5B",
            contextWindow = compatibility.maxContextTokens.takeIf { it > 0 } ?: 2048,
            compatibility = compatibility,
            assignedRole = role
        )
    }

    /**
     * Creates a lightweight local mock model file for testing and offline development
     * if no large GGUF model is provided by the user.
     */
    suspend fun createLocalSampleModel(name: String, role: AgentRole): ModelMetadata = withContext(Dispatchers.IO) {
        val fileName = when (role) {
            AgentRole.ANALYST -> "${name.lowercase()}_qwen2.5_0.5b.gguf"
            AgentRole.PLANNER -> "${name.lowercase()}_gemma2_2b.gguf"
            AgentRole.OPERATOR -> "${name.lowercase()}_vision_screen.task"
        }
        val file = File(modelsDir, fileName)
        if (!file.exists()) {
            file.outputStream().use { fos ->
                // Write valid GGUF header (0x46554747, version 3, 10 tensors, 2 metadata entries)
                val buf = java.nio.ByteBuffer.allocate(1024).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                buf.putInt(0x46554747) // GGUF
                buf.putInt(3) // Version 3
                buf.putLong(12L) // Tensor count
                buf.putLong(2L) // Metadata count
                // Padding to simulate valid container
                buf.put(ByteArray(buf.remaining()))
                fos.write(buf.array())
                fos.flush()
            }
        }
        inspectAndCreateMetadata(file, overrideRole = role)
    }

    fun listImportedModels(): List<File> {
        return modelsDir.listFiles { f ->
            f.isFile && (f.name.endsWith(".gguf") || f.name.endsWith(".task") || f.name.endsWith(".bin"))
        }?.toList() ?: emptyList()
    }

    fun deleteModel(filePath: String): Boolean {
        val f = File(filePath)
        return if (f.exists()) f.delete() else false
    }
}
