package tech.yasintake23.jarvis.core.memory

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY timestamp DESC")
    fun getAllTasks(): Flow<List<TaskRecordEntity>>

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: String): TaskRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskRecordEntity)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTask(taskId: String)

    @Query("DELETE FROM tasks")
    suspend fun clearAllTasks()

    // Action records
    @Query("SELECT * FROM action_records WHERE taskId = :taskId ORDER BY stepIndex ASC")
    fun getActionsForTask(taskId: String): Flow<List<ActionRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActionRecord(record: ActionRecordEntity)

    @Query("DELETE FROM action_records WHERE taskId = :taskId")
    suspend fun deleteActionsForTask(taskId: String)
}

@Dao
interface SemanticPreferenceDao {
    @Query("SELECT * FROM semantic_preferences ORDER BY category ASC")
    fun getAllPreferences(): Flow<List<SemanticPreferenceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreference(pref: SemanticPreferenceEntity)

    @Query("DELETE FROM semantic_preferences WHERE `key` = :key")
    suspend fun deletePreference(key: String)

    @Query("DELETE FROM semantic_preferences")
    suspend fun clearAllPreferences()
}

@Dao
interface WritingStyleDao {
    @Query("SELECT * FROM writing_style_memory ORDER BY timestamp DESC")
    fun getAllWritingStyles(): Flow<List<WritingStyleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWritingStyle(style: WritingStyleEntity)

    @Query("DELETE FROM writing_style_memory WHERE id = :id")
    suspend fun deleteWritingStyle(id: String)

    @Query("DELETE FROM writing_style_memory")
    suspend fun clearAllWritingStyles()
}
