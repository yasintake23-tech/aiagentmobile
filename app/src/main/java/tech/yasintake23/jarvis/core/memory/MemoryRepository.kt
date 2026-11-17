package tech.yasintake23.jarvis.core.memory

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import tech.yasintake23.jarvis.core.domain.ExecutionPlan
import tech.yasintake23.jarvis.core.domain.TaskAnalysisResult
import java.util.UUID

data class WorkingMemory(
    val activeTaskId: String? = null,
    val currentAnalysis: TaskAnalysisResult? = null,
    val currentPlan: ExecutionPlan? = null,
    val currentStepIndex: Int = 0,
    val stepNotes: MutableList<String> = mutableListOf(),
    val isAwaitingApproval: Boolean = false,
    val replanCount: Int = 0
)

class MemoryRepository(
    private val database: JarvisDatabase
) {
    private val _workingMemory = MutableStateFlow(WorkingMemory())
    val workingMemory: StateFlow<WorkingMemory> = _workingMemory.asStateFlow()

    // Working memory operations
    fun initializeWorkingMemory(taskId: String, analysis: TaskAnalysisResult) {
        _workingMemory.value = WorkingMemory(
            activeTaskId = taskId,
            currentAnalysis = analysis,
            currentStepIndex = 0,
            stepNotes = mutableListOf("Task initialized: ${analysis.userIntent}")
        )
    }

    fun updateWorkingPlan(plan: ExecutionPlan) {
        _workingMemory.value = _workingMemory.value.copy(
            currentPlan = plan,
            currentStepIndex = plan.currentStepIndex,
            replanCount = plan.currentReplanCount
        )
    }

    fun recordStepNote(note: String) {
        val current = _workingMemory.value
        val updatedNotes = current.stepNotes.toMutableList().apply { add(note) }
        _workingMemory.value = current.copy(stepNotes = updatedNotes)
    }

    fun setAwaitingApproval(awaiting: Boolean) {
        _workingMemory.value = _workingMemory.value.copy(isAwaitingApproval = awaiting)
    }

    fun clearWorkingMemory() {
        _workingMemory.value = WorkingMemory()
    }

    // Episodic task memory
    fun getAllTasks(): Flow<List<TaskRecordEntity>> = database.taskDao().getAllTasks()

    suspend fun saveCompletedTask(task: TaskRecordEntity) {
        database.taskDao().insertTask(task)
    }

    suspend fun recordAction(action: ActionRecordEntity) {
        database.taskDao().insertActionRecord(action)
    }

    fun getActionsForTask(taskId: String): Flow<List<ActionRecordEntity>> =
        database.taskDao().getActionsForTask(taskId)

    suspend fun deleteTask(taskId: String) {
        database.taskDao().deleteTask(taskId)
        database.taskDao().deleteActionsForTask(taskId)
    }

    suspend fun clearAllTasks() {
        database.taskDao().clearAllTasks()
    }

    // Semantic preferences
    fun getAllPreferences(): Flow<List<SemanticPreferenceEntity>> =
        database.semanticPreferenceDao().getAllPreferences()

    suspend fun savePreference(key: String, category: String, value: String, confidence: Float = 1.0f) {
        database.semanticPreferenceDao().insertPreference(
            SemanticPreferenceEntity(
                key = key,
                category = category,
                value = value,
                confidence = confidence,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deletePreference(key: String) {
        database.semanticPreferenceDao().deletePreference(key)
    }

    suspend fun clearAllPreferences() {
        database.semanticPreferenceDao().clearAllPreferences()
    }

    // Writing style memory & conversation export chunker
    fun getAllWritingStyles(): Flow<List<WritingStyleEntity>> =
        database.writingStyleDao().getAllWritingStyles()

    suspend fun importConversationExport(sourceName: String, rawConversationText: String): List<WritingStyleEntity> {
        val chunks = chunkConversation(rawConversationText, maxChunkChars = 800)
        val entities = mutableListOf<WritingStyleEntity>()

        for ((index, chunk) in chunks.withIndex()) {
            val summary = generateCompactSummary(chunk)
            val tone = detectToneCharacteristics(chunk)
            val entity = WritingStyleEntity(
                id = UUID.randomUUID().toString(),
                sourceName = "$sourceName (Part ${index + 1})",
                rawChunk = chunk,
                summary = summary,
                toneCharacteristics = tone,
                timestamp = System.currentTimeMillis()
            )
            database.writingStyleDao().insertWritingStyle(entity)
            entities.add(entity)
        }
        return entities
    }

    suspend fun deleteWritingStyle(id: String) {
        database.writingStyleDao().deleteWritingStyle(id)
    }

    suspend fun clearAllWritingStyles() {
        database.writingStyleDao().clearAllWritingStyles()
    }

    private fun chunkConversation(text: String, maxChunkChars: Int): List<String> {
        val lines = text.lines()
        val chunks = mutableListOf<String>()
        val currentChunk = StringBuilder()

        for (line in lines) {
            if (currentChunk.length + line.length > maxChunkChars && currentChunk.isNotEmpty()) {
                chunks.add(currentChunk.toString().trim())
                currentChunk.clear()
            }
            currentChunk.appendLine(line)
        }
        if (currentChunk.isNotEmpty()) {
            chunks.add(currentChunk.toString().trim())
        }
        return chunks
    }

    private fun generateCompactSummary(chunk: String): String {
        val snippet = chunk.take(120).replace("\n", " ")
        return "Conversation excerpt: \"$snippet...\" [Style: Compact, On-device]"
    }

    private fun detectToneCharacteristics(chunk: String): String {
        val lower = chunk.lowercase()
        return when {
            lower.contains("please") || lower.contains("thank") || lower.contains("regards") -> "Polite, Formal"
            lower.contains("lol") || lower.contains("hey") || lower.contains("haha") -> "Casual, Conversational"
            lower.contains("bug") || lower.contains("fix") || lower.contains("code") -> "Technical, Concise"
            else -> "Direct, Informative"
        }
    }
}
