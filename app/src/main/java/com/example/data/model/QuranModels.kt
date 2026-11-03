package tech.subhan.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

// ==========================================
// ROOM ENTITIES (Local DB Storage)
// ==========================================

@Entity(tableName = "surahs")
data class SurahEntity(
    @PrimaryKey val number: Int,
    val name: String,
    val englishName: String,
    val englishNameTranslation: String,
    val numberOfAyahs: Int,
    val revelationType: String
)

@Entity(tableName = "ayahs")
data class AyahEntity(
    @PrimaryKey val id: String, // format: "surahNumber_ayahNumber"
    val surahNumber: Int,
    val numberInSurah: Int,
    val arabicText: String,
    val englishText: String,
    val juz: Int,
    val page: Int
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val id: String, // format: "surahNumber_ayahNumber"
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahName: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "reading_history")
data class ReadingHistoryEntity(
    @PrimaryKey val id: Int = 1, // Single entry to persist the "Last Read" position
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahName: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "reflection_notes")
data class ReflectionNoteEntity(
    @PrimaryKey val id: String, // format: "surahNumber_ayahNumber"
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahName: String,
    val noteText: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "memorization_items")
data class MemorizationEntity(
    @PrimaryKey val id: String, // format: "surahNumber_ayahNumber"
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahName: String,
    val boxNumber: Int = 1, // Leitner Box 1-5 for spaced repetition
    val nextReviewTimestamp: Long = System.currentTimeMillis(),
    val lastReviewedTimestamp: Long = System.currentTimeMillis(),
    val status: String = "learning", // "learning" or "memorized"
    val arabicText: String = "",
    val englishText: String = ""
)

@Entity(tableName = "daily_goals")
data class DailyGoalEntity(
    @PrimaryKey val date: String, // format: "yyyy-MM-dd"
    val targetVersesCount: Int,
    val completedVersesCount: Int,
    val lastUpdated: Long = System.currentTimeMillis()
)

// ==========================================
// API DTOs (Moshi Deserialization)
// ==========================================

@JsonClass(generateAdapter = true)
data class SurahsResponse(
    val code: Int,
    val status: String,
    val data: List<ApiSurah>
)

@JsonClass(generateAdapter = true)
data class ApiSurah(
    val number: Int,
    val name: String,
    val englishName: String,
    val englishNameTranslation: String,
    val numberOfAyahs: Int,
    val revelationType: String
)

@JsonClass(generateAdapter = true)
data class SurahDetailResponse(
    val code: Int,
    val status: String,
    val data: List<ApiSurahDetailEdition>
)

@JsonClass(generateAdapter = true)
data class ApiSurahDetailEdition(
    val number: Int,
    val name: String,
    val englishName: String,
    val englishNameTranslation: String,
    val revelationType: String,
    val numberOfAyahs: Int,
    val ayahs: List<ApiAyah>,
    val edition: ApiEdition
)

@JsonClass(generateAdapter = true)
data class ApiAyah(
    val number: Int, // global ayah number
    val text: String,
    val numberInSurah: Int,
    val juz: Int,
    val page: Int
)

@JsonClass(generateAdapter = true)
data class ApiEdition(
    val identifier: String,
    val language: String,
    val type: String
)


