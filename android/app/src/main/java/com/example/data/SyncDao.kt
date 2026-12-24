package com.example.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

// Split large checkpoints into small rows below Android's cursor window limit.
@Entity(tableName = "sync_parts", primaryKeys = ["name", "part"])
data class SyncPart(val name: String, val part: Int, val value: String)

@Entity(
    tableName = "reminders",
    foreignKeys = [ForeignKey(
        entity = Task::class, parentColumns = ["id"], childColumns = ["taskId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("taskId")]
)
data class Reminder(
    @PrimaryKey val id: String,
    val taskId: Int,
    val at: Long,
    val phone: Boolean,
    // Kept for the Room schema and older JSON files. Local reminders never enable this channel.
    val ntfy: Boolean,
    @androidx.room.ColumnInfo(defaultValue = "3") val priority: Int = 3
)

data class PhoneReminder(val id: String, val at: Long, val taskId: Int, val listId: Int, val title: String)

@Dao
interface SyncDao {
    @Query("""
        SELECT r.id, r.at, r.taskId, t.listId, t.title
        FROM reminders r JOIN tasks t ON t.id=r.taskId
        WHERE r.phone=1 AND t.isCompleted=0 ORDER BY r.at, r.id
    """)
    suspend fun phoneReminders(): List<PhoneReminder>


    @Query("SELECT value FROM sync_parts WHERE name=:name ORDER BY part")
    suspend fun parts(name: String): List<String>

    @Query("SELECT value FROM sync_parts WHERE name='phone-notifications' ORDER BY part")
    fun phoneSchedule(): Flow<List<String>>

    @Query("SELECT * FROM reminders WHERE id=:id")
    suspend fun reminder(id: String): Reminder?

    @Query("SELECT EXISTS(SELECT 1 FROM sync_parts WHERE name='base')")
    suspend fun connected(): Boolean

    @Query("DELETE FROM sync_parts WHERE name=:name")
    suspend fun clear(name: String)

    @Insert
    suspend fun insert(parts: List<SyncPart>)

    @Query("SELECT * FROM reminders ORDER BY id")
    suspend fun reminders(): List<Reminder>

    @Query("SELECT * FROM reminders ORDER BY at")
    fun observeReminders(): Flow<List<Reminder>>

    @Query("SELECT * FROM reminders WHERE taskId=:id ORDER BY at")
    suspend fun forTask(id: Int): List<Reminder>

    @Query("SELECT * FROM reminders WHERE taskId=:id ORDER BY at")
    fun observe(id: Int): Flow<List<Reminder>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(reminders: List<Reminder>)

    @Query("DELETE FROM reminders WHERE id=:id")
    suspend fun deleteReminder(id: String)

    @Query("DELETE FROM reminders WHERE taskId=:taskId AND at > :now")
    suspend fun deleteFutureForTask(taskId: Int, now: Long)

    @Query("DELETE FROM reminders WHERE taskId=:taskId")
    suspend fun deleteForTask(taskId: Int)
}
