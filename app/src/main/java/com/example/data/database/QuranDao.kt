package tech.subhan.data.database

import androidx.room.*
import tech.subhan.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SurahDao {
    @Query("SELECT * FROM surahs ORDER BY number ASC")
    fun getAllSurahs(): Flow<List<SurahEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSurahs(surahs: List<SurahEntity>)

    @Query("SELECT * FROM surahs WHERE number = :number")
    suspend fun getSurahByNumber(number: Int): SurahEntity?

    @Query("SELECT COUNT(*) FROM surahs")
    suspend fun getSurahCount(): Int
}

@Dao
interface AyahDao {
    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber ORDER BY numberInSurah ASC")
    fun getAyahsForSurah(surahNumber: Int): Flow<List<AyahEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAyahs(ayahs: List<AyahEntity>)

    @Query("SELECT COUNT(*) FROM ayahs WHERE surahNumber = :surahNumber")
    suspend fun getAyahCountForSurah(surahNumber: Int): Int

    @Query("DELETE FROM ayahs")
    suspend fun clearAllAyahs()
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks ORDER BY timestamp DESC")
    fun getAllBookmarks(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmarkById(id: String)

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE id = :id)")
    fun isBookmarked(id: String): Flow<Boolean>
}

@Dao
interface ReadingHistoryDao {
    @Query("SELECT * FROM reading_history WHERE id = 1")
    fun getReadingHistory(): Flow<ReadingHistoryEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveReadingHistory(history: ReadingHistoryEntity)
}

@Dao
interface ReflectionNoteDao {
    @Query("SELECT * FROM reflection_notes ORDER BY timestamp DESC")
    fun getAllNotes(): Flow<List<ReflectionNoteEntity>>

    @Query("SELECT * FROM reflection_notes WHERE id = :id")
    fun getNoteForAyah(id: String): Flow<ReflectionNoteEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveNote(note: ReflectionNoteEntity)

    @Query("DELETE FROM reflection_notes WHERE id = :id")
    suspend fun deleteNoteById(id: String)
}

@Dao
interface MemorizationDao {
    @Query("SELECT * FROM memorization_items ORDER BY nextReviewTimestamp ASC")
    fun getAllMemorizationItems(): Flow<List<MemorizationEntity>>

    @Query("SELECT * FROM memorization_items WHERE id = :id")
    suspend fun getMemorizationItemById(id: String): MemorizationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveMemorizationItem(item: MemorizationEntity)

    @Query("DELETE FROM memorization_items WHERE id = :id")
    suspend fun deleteMemorizationItemById(id: String)

    @Query("SELECT COUNT(*) FROM memorization_items WHERE status = 'memorized'")
    fun getMemorizedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM memorization_items WHERE status = 'learning'")
    fun getLearningCount(): Flow<Int>
}

@Dao
interface DailyGoalDao {
    @Query("SELECT * FROM daily_goals WHERE date = :date")
    fun getGoalForDate(date: String): Flow<DailyGoalEntity?>

    @Query("SELECT * FROM daily_goals ORDER BY date DESC LIMIT 7")
    fun getRecentGoals(): Flow<List<DailyGoalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveGoal(goal: DailyGoalEntity)
}
