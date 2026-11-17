package tech.yasintake23.jarvis.core.memory

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "tasks")
@Serializable
data class TaskRecordEntity(
    @PrimaryKey val id: String,
    val userPrompt: String,
    val intent: String,
    val domain: String,
    val status: String, // COMPLETED, FAILED, CANCELLED
    val durationMs: Long,
    val timestamp: Long,
    val replanCount: Int,
    val wasApproved: Boolean
)

@Entity(tableName = "action_records")
@Serializable
data class ActionRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: String,
    val stepIndex: Int,
    val actionType: String,
    val explanation: String,
    val targetApp: String?,
    val success: Boolean,
    val verificationOutcome: String,
    val timestamp: Long
)

@Entity(tableName = "semantic_preferences")
@Serializable
data class SemanticPreferenceEntity(
    @PrimaryKey val key: String,
    val category: String, // e.g. "APP_PREFERENCE", "COMMUNICATION_STYLE", "SYSTEM"
    val value: String,
    val confidence: Float,
    val updatedAt: Long
)

@Entity(tableName = "writing_style_memory")
@Serializable
data class WritingStyleEntity(
    @PrimaryKey val id: String,
    val sourceName: String,
    val rawChunk: String,
    val summary: String,
    val toneCharacteristics: String,
    val timestamp: Long
)
