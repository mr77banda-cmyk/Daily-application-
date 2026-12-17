package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "local_user_snapshot")
data class LocalUserSnapshotEntity(
    @PrimaryKey val uid: String,
    val displayName: String,
    val username: String,
    val publicId: String,
    val bio: String,
    val availablePoints: Long,
    val reservedPoints: Long,
    val totalEarnedPoints: Long,
    val level: Long,
    val streakDays: Long,
    val completedTasksCount: Long,
    val supportPhone: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "local_task_completions")
data class LocalTaskCompletionEntity(
    @PrimaryKey val completionKey: String,
    val userId: String,
    val taskId: String,
    val taskTitle: String,
    val periodKey: String,
    val pointsAwarded: Long,
    val syncedToCloud: Boolean,
    val createdAtMillis: Long
)

@Entity(tableName = "local_schedules")
data class LocalScheduleEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val description: String,
    val dateKey: String,
    val timeText: String,
    val repeatRule: String,
    val priority: String,
    val colorHex: String,
    val reminderMinutes: Long,
    val completed: Boolean,
    val sharedWithFriends: Boolean,
    val syncedToCloud: Boolean,
    val updatedAtMillis: Long
)

@Entity(tableName = "local_lessons")
data class LocalLessonEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val subject: String,
    val lessonTitle: String,
    val teacherName: String,
    val timeText: String,
    val dateKey: String,
    val lessonUrl: String,
    val homework: String,
    val completed: Boolean,
    val syncedToCloud: Boolean,
    val updatedAtMillis: Long
)

@Entity(tableName = "local_notifications")
data class LocalNotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val body: String,
    val type: String,
    val targetRoute: String,
    val readStatus: Boolean,
    val createdAtMillis: Long
)

@Entity(tableName = "local_points_ledger")
data class LocalPointsLedgerEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val delta: Long,
    val entryType: String,
    val reason: String,
    val createdAtMillis: Long
)

@Dao
interface YomiLocalDao {
    @Query("SELECT * FROM local_user_snapshot WHERE uid = :uid LIMIT 1")
    fun observeUserSnapshot(uid: String): Flow<LocalUserSnapshotEntity?>

    @Query("SELECT * FROM local_user_snapshot WHERE uid = :uid LIMIT 1")
    suspend fun getUserSnapshot(uid: String): LocalUserSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserSnapshot(entity: LocalUserSnapshotEntity)

    @Query("SELECT * FROM local_task_completions WHERE userId = :uid ORDER BY createdAtMillis DESC")
    fun observeCompletions(uid: String): Flow<List<LocalTaskCompletionEntity>>

    @Query("SELECT * FROM local_task_completions WHERE userId = :uid AND syncedToCloud = 0")
    suspend fun getUnsyncedCompletions(uid: String): List<LocalTaskCompletionEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM local_task_completions WHERE completionKey = :key)")
    suspend fun hasCompletion(key: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCompletion(entity: LocalTaskCompletionEntity): Long

    @Query("UPDATE local_task_completions SET syncedToCloud = 1 WHERE completionKey = :key")
    suspend fun markCompletionSynced(key: String)

    @Query("SELECT * FROM local_schedules WHERE userId = :uid ORDER BY dateKey ASC, timeText ASC")
    fun observeSchedules(uid: String): Flow<List<LocalScheduleEntity>>

    @Query("SELECT * FROM local_schedules WHERE userId = :uid AND syncedToCloud = 0")
    suspend fun getUnsyncedSchedules(uid: String): List<LocalScheduleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchedule(entity: LocalScheduleEntity)

    @Query("DELETE FROM local_schedules WHERE id = :id")
    suspend fun deleteSchedule(id: String)

    @Query("SELECT * FROM local_lessons WHERE userId = :uid ORDER BY dateKey ASC, timeText ASC")
    fun observeLessons(uid: String): Flow<List<LocalLessonEntity>>

    @Query("SELECT * FROM local_lessons WHERE userId = :uid AND syncedToCloud = 0")
    suspend fun getUnsyncedLessons(uid: String): List<LocalLessonEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLesson(entity: LocalLessonEntity)

    @Query("DELETE FROM local_lessons WHERE id = :id")
    suspend fun deleteLesson(id: String)

    @Query("SELECT * FROM local_notifications WHERE userId = :uid ORDER BY createdAtMillis DESC")
    fun observeNotifications(uid: String): Flow<List<LocalNotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(entity: LocalNotificationEntity)

    @Query("UPDATE local_notifications SET readStatus = 1 WHERE userId = :uid")
    suspend fun markAllNotificationsRead(uid: String)

    @Query("UPDATE local_notifications SET readStatus = 1 WHERE id = :id")
    suspend fun markNotificationRead(id: String)

    @Query("SELECT * FROM local_points_ledger WHERE userId = :uid ORDER BY createdAtMillis DESC")
    fun observePointsLedger(uid: String): Flow<List<LocalPointsLedgerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPointsEntry(entity: LocalPointsLedgerEntity)
}

@Database(
    entities = [
        LocalUserSnapshotEntity::class,
        LocalTaskCompletionEntity::class,
        LocalScheduleEntity::class,
        LocalLessonEntity::class,
        LocalNotificationEntity::class,
        LocalPointsLedgerEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class YomiLocalDatabase : RoomDatabase() {
    abstract fun dao(): YomiLocalDao

    companion object {
        @Volatile
        private var INSTANCE: YomiLocalDatabase? = null

        fun getInstance(context: Context): YomiLocalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    YomiLocalDatabase::class.java,
                    "yomi_offline_cache.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
