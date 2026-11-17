package tech.yasintake23.jarvis.core.model

import android.os.Debug
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import tech.yasintake23.jarvis.core.domain.AgentRole
import tech.yasintake23.jarvis.core.domain.ModelFormat
import tech.yasintake23.jarvis.core.domain.ModelMetadata

data class MemoryMetrics(
    val totalDeviceRamMb: Long,
    val freeDeviceRamMb: Long,
    val appHeapUsedMb: Long,
    val appNativeAllocatedMb: Long,
    val activeModelEstimatedMb: Long
)

class ModelSessionManager(
    private val ggufRuntime: GgufRuntime = GgufRuntime(),
    private val liteRtRuntime: LiteRtRuntime = LiteRtRuntime(),
    private val visionRuntime: VisionRuntime = VisionRuntime()
) {
    private val mutex = Mutex()

    private val _activeModel = MutableStateFlow<ModelMetadata?>(null)
    val activeModel: StateFlow<ModelMetadata?> = _activeModel.asStateFlow()

    private val _activeRole = MutableStateFlow<AgentRole?>(null)
    val activeRole: StateFlow<AgentRole?> = _activeRole.asStateFlow()

    private val _isTransitioning = MutableStateFlow(false)
    val isTransitioning: StateFlow<Boolean> = _isTransitioning.asStateFlow()

    private val _assignedModels = MutableStateFlow<Map<AgentRole, ModelMetadata>>(emptyMap())
    val assignedModels: StateFlow<Map<AgentRole, ModelMetadata>> = _assignedModels.asStateFlow()

    private var currentActiveRuntime: ModelRuntime? = null

    fun assignModelToRole(role: AgentRole, model: ModelMetadata) {
        val updated = _assignedModels.value.toMutableMap()
        updated[role] = model.copy(assignedRole = role)
        _assignedModels.value = updated
    }

    fun getAssignedModel(role: AgentRole): ModelMetadata? {
        return _assignedModels.value[role]
    }

    /**
     * Sequentially switches inference model to the one assigned to [targetRole].
     * Unloads inactive session first, frees native tensors, and loads the target model.
     */
    suspend fun switchModelForRole(targetRole: AgentRole, config: ModelConfig = ModelConfig()): Result<ModelRuntime> =
        mutex.withLock {
            withContext(Dispatchers.IO) {
                // If the target role is already active and loaded, return immediately
                if (_activeRole.value == targetRole && currentActiveRuntime?.isLoaded() == true) {
                    return@withContext Result.success(currentActiveRuntime!!)
                }

                _isTransitioning.value = true

                try {
                    // Step 1: Sequential teardown - release inactive model & native resources
                    releaseCurrentSession()

                    // Step 2: Retrieve target model
                    val targetModel = _assignedModels.value[targetRole]

                    // If Operator role has no dedicated model, run VisionRuntime in accessibility-only mode
                    if (targetRole == AgentRole.OPERATOR && targetModel == null) {
                        visionRuntime.enableAccessibilityOnlyMode()
                        currentActiveRuntime = visionRuntime
                        _activeRole.value = targetRole
                        _activeModel.value = null
                        _isTransitioning.value = false
                        return@withContext Result.success(visionRuntime)
                    }

                    if (targetModel == null) {
                        _isTransitioning.value = false
                        return@withContext Result.failure(
                            IllegalStateException("No model assigned for role ${targetRole.displayName}. Please assign a model in Model Manager.")
                        )
                    }

                    // Step 3: Select appropriate backend
                    val runtime: ModelRuntime = when (targetModel.format) {
                        ModelFormat.GGUF -> ggufRuntime
                        ModelFormat.LITERT, ModelFormat.BIN -> liteRtRuntime
                        else -> ggufRuntime
                    }

                    // Step 4: Load model into isolated session
                    val loadResult = runtime.load(targetModel, config)
                    if (loadResult.isFailure) {
                        _isTransitioning.value = false
                        return@withContext Result.failure(
                            loadResult.exceptionOrNull() ?: RuntimeException("Failed to load model: ${targetModel.name}")
                        )
                    }

                    currentActiveRuntime = runtime
                    _activeRole.value = targetRole
                    _activeModel.value = targetModel.copy(isCurrentlyLoaded = true)
                    _isTransitioning.value = false

                    return@withContext Result.success(runtime)
                } catch (e: Exception) {
                    releaseCurrentSession()
                    _isTransitioning.value = false
                    return@withContext Result.failure(e)
                }
            }
        }

    /**
     * Unloads all active models and native resources.
     */
    suspend fun releaseCurrentSession() = withContext(Dispatchers.IO) {
        currentActiveRuntime?.unload()
        currentActiveRuntime = null
        _activeModel.value = null
        _activeRole.value = null
        // Trigger GC to release native mapped buffers
        System.gc()
    }

    fun getMemoryMetrics(): MemoryMetrics {
        val runtime = Runtime.getRuntime()
        val heapUsedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024)
        val nativeAllocatedMb = Debug.getNativeHeapAllocatedSize() / (1024 * 1024)
        val totalRamMb = runtime.maxMemory() / (1024 * 1024)
        val freeRamMb = (runtime.maxMemory() - runtime.totalMemory() + runtime.freeMemory()) / (1024 * 1024)
        val activeEstimatedMb = _activeModel.value?.compatibility?.estimatedRamMb ?: 0L

        return MemoryMetrics(
            totalDeviceRamMb = totalRamMb,
            freeDeviceRamMb = freeRamMb,
            appHeapUsedMb = heapUsedMb,
            appNativeAllocatedMb = nativeAllocatedMb,
            activeModelEstimatedMb = activeEstimatedMb
        )
    }

    fun getActiveRuntime(): ModelRuntime? = currentActiveRuntime
}
