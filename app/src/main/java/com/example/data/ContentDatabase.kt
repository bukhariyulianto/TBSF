package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "content_items")
data class ContentItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val trendUrlOrTopic: String = "",
    val hook: String = "",
    val script: String = "",
    val cta: String = "",
    val caption: String = "",
    val notes: String = "",
    val status: String = "Trend Research", // "Trend Research", "Planning/Scripting", "Video Production", "Editing", "Upload", "Completed"
    val scheduleTime: Long = System.currentTimeMillis(),
    val isSyncedToCalendar: Boolean = false,
    val isSyncedToTasks: Boolean = false,
    val isBackupToDrive: Boolean = false,
    val retentionRate: Double = 0.0,
    val viewCount: Int = 0,
    val completionScore: Int = 0
)

@Entity(tableName = "daily_analytics")
data class DailyAnalytics(
    @PrimaryKey val date: String, // format "yyyy-MM-dd"
    val consistencyScore: Int = 0,
    val completedCount: Int = 0,
    val totalScheduledCount: Int = 0
)

@Dao
interface ContentDao {
    @Query("SELECT * FROM content_items ORDER BY scheduleTime ASC")
    fun getAllItemsFlow(): Flow<List<ContentItem>>

    @Query("SELECT * FROM content_items WHERE id = :id")
    suspend fun getItemById(id: Int): ContentItem?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: ContentItem): Long

    @Update
    suspend fun updateItem(item: ContentItem)

    @Delete
    suspend fun deleteItem(item: ContentItem)

    @Query("DELETE FROM content_items WHERE id = :id")
    suspend fun deleteItemById(id: Int)

    @Query("SELECT * FROM daily_analytics ORDER BY date DESC")
    fun getDailyAnalyticsFlow(): Flow<List<DailyAnalytics>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyAnalytics(analytics: DailyAnalytics)
}

@Database(entities = [ContentItem::class, DailyAnalytics::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun contentDao(): ContentDao
}
