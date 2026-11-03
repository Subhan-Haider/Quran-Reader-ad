package tech.subhan.data.repository

import tech.subhan.BuildConfig
import tech.subhan.data.database.*
import tech.subhan.data.model.*
import tech.subhan.data.network.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class QuranRepository(
    private val surahDao: SurahDao,
    private val ayahDao: AyahDao,
    private val bookmarkDao: BookmarkDao,
    private val readingHistoryDao: ReadingHistoryDao,
    private val reflectionNoteDao: ReflectionNoteDao,
    private val memorizationDao: MemorizationDao,
    private val dailyGoalDao: DailyGoalDao
) {
    // Flow of all Surahs ordered by number
    val allSurahs: Flow<List<SurahEntity>> = surahDao.getAllSurahs()

    // Flow of all bookmarks
    val allBookmarks: Flow<List<BookmarkEntity>> = bookmarkDao.getAllBookmarks()

    // Flow of reading history
    val readingHistory: Flow<ReadingHistoryEntity?> = readingHistoryDao.getReadingHistory()

    // Flow of all reflection notes
    val allNotes: Flow<List<ReflectionNoteEntity>> = reflectionNoteDao.getAllNotes()

    // Flow of all memorization items
    val allMemorizationItems: Flow<List<MemorizationEntity>> = memorizationDao.getAllMemorizationItems()

    // Flow of counts
    val memorizedCount: Flow<Int> = memorizationDao.getMemorizedCount()
    val learningCount: Flow<Int> = memorizationDao.getLearningCount()

    // Save/Update memorization progress
    suspend fun saveMemorizationItem(item: MemorizationEntity) = withContext(Dispatchers.IO) {
        memorizationDao.saveMemorizationItem(item)
    }

    // Delete memorization progress
    suspend fun deleteMemorizationItem(id: String) = withContext(Dispatchers.IO) {
        memorizationDao.deleteMemorizationItemById(id)
    }

    // Get specific memorization item
    suspend fun getMemorizationItem(id: String): MemorizationEntity? = withContext(Dispatchers.IO) {
        memorizationDao.getMemorizationItemById(id)
    }

    // Daily Goals helpers
    fun getGoalForDate(date: String): Flow<DailyGoalEntity?> {
        return dailyGoalDao.getGoalForDate(date)
    }

    fun getRecentGoals(): Flow<List<DailyGoalEntity>> {
        return dailyGoalDao.getRecentGoals()
    }

    suspend fun saveGoal(goal: DailyGoalEntity) = withContext(Dispatchers.IO) {
        dailyGoalDao.saveGoal(goal)
    }

    suspend fun refreshSurahs() = withContext(Dispatchers.IO) {
        val count = surahDao.getSurahCount()
        if (count == 0) {
            try {
                val response = QuranApiClient.service.getSurahList()
                val entities = response.data.map {
                    SurahEntity(
                        number = it.number,
                        name = it.name,
                        englishName = it.englishName,
                        englishNameTranslation = it.englishNameTranslation,
                        numberOfAyahs = it.numberOfAyahs,
                        revelationType = it.revelationType
                    )
                }
                surahDao.insertSurahs(entities)
            } catch (e: Exception) {
                e.printStackTrace()
                // If offline and DB is empty, let's seed Al-Fatihah, Ya-Sin, Al-Mulk, Al-Kahf as basic fallback offline data
                seedDefaultSurahs()
            }
        }
    }

    private suspend fun seedDefaultSurahs() {
        surahDao.insertSurahs(DefaultQuranData.surahs)
    }

    // Download/Cache all Surahs' verses sequentially
    suspend fun downloadAllSurahs(editionCode: String = "en.sahih", onProgress: (Int, Int) -> Unit) = withContext(Dispatchers.IO) {
        val count = surahDao.getSurahCount()
        if (count == 0) {
            seedDefaultSurahs()
        }
        val total = 114
        for (i in 1..total) {
            try {
                refreshAyahsForSurah(i, editionCode)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            onProgress(i, total)
        }
    }

    suspend fun clearAllAyahs() = withContext(Dispatchers.IO) {
        ayahDao.clearAllAyahs()
    }

    fun getAyahsForSurah(surahNumber: Int): Flow<List<AyahEntity>> {
        return ayahDao.getAyahsForSurah(surahNumber)
    }

    suspend fun refreshAyahsForSurah(surahNumber: Int, editionCode: String = "en.sahih") = withContext(Dispatchers.IO) {
        val localCount = ayahDao.getAyahCountForSurah(surahNumber)
        val surahMeta = surahDao.getSurahByNumber(surahNumber)
        val expectedCount = surahMeta?.numberOfAyahs ?: 0

        if (localCount < expectedCount || localCount == 0) {
            try {
                val response = QuranApiClient.service.getSurahDetail(surahNumber, "quran-uthmani,$editionCode")
                val detailAr = response.data.firstOrNull { it.edition.identifier == "quran-uthmani" }
                val detailEn = response.data.firstOrNull { it.edition.identifier == editionCode }

                if (detailAr != null && detailEn != null) {
                    val entities = detailAr.ayahs.zip(detailEn.ayahs) { ar, en ->
                        AyahEntity(
                            id = "${surahNumber}_${ar.numberInSurah}",
                            surahNumber = surahNumber,
                            numberInSurah = ar.numberInSurah,
                            arabicText = ar.text,
                            englishText = en.text,
                            juz = ar.juz,
                            page = ar.page
                        )
                    }
                    ayahDao.insertAyahs(entities)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                if (localCount == 0) {
                    seedDefaultAyahsForSurah(surahNumber)
                }
            }
        }
    }

    private suspend fun seedDefaultAyahsForSurah(surahNumber: Int) {
        // Fallback offline verses for Surah Al-Fatihah (1) and Al-Ikhlas (112)
        if (surahNumber == 1) {
            val fatihahAyahs = listOf(
                AyahEntity("1_1", 1, 1, "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", "In the name of Allah, the Entirely Merciful, the Especially Merciful.", 1, 1),
                AyahEntity("1_2", 1, 2, "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ", "[All] praise is [due] to Allah, Lord of the worlds -", 1, 1),
                AyahEntity("1_3", 1, 3, "الرَّحْمَٰنِ الرَّحِيمِ", "The Entirely Merciful, the Especially Merciful,", 1, 1),
                AyahEntity("1_4", 1, 4, "مَالِكِ يَوْمِ الدِّينِ", "Sovereign of the Day of Recompense.", 1, 1),
                AyahEntity("1_5", 1, 5, "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ", "It is You we worship and You we ask for help.", 1, 1),
                AyahEntity("1_6", 1, 6, "اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ", "Guide us to the straight path -", 1, 1),
                AyahEntity("1_7", 1, 7, "صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ", "The path of those upon whom You have bestowed favor, not of those who have evoked [Your] anger or of those who are astray.", 1, 1)
            )
            ayahDao.insertAyahs(fatihahAyahs)
        } else if (surahNumber == 112) {
            val ikhlasAyahs = listOf(
                AyahEntity("112_1", 112, 1, "قُلْ هُوَ اللَّهُ أَحَدٌ", "Say, \"He is Allah, [who is] One,", 30, 604),
                AyahEntity("112_2", 112, 2, "اللَّهُ الصَّمَدُ", "Allah, the Eternal Refuge.", 30, 604),
                AyahEntity("112_3", 112, 3, "لَمْ يَلِدْ وَلَمْ يُولَدْ", "He neither begets nor is born,", 30, 604),
                AyahEntity("112_4", 112, 4, "وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ", "Nor is there to Him any equivalent.\"", 30, 604)
            )
            ayahDao.insertAyahs(ikhlasAyahs)
        } else {
            // General offline warning item placeholder
            val emptyAyahs = listOf(
                AyahEntity("${surahNumber}_1", surahNumber, 1, "الرَّجَاءُ الِاتِّصَالُ بِالنَّتِّ لِتَحْمِيلِ السُّورَةِ", "Please connect to the internet to load this Surah's content online.", 1, 1)
            )
            ayahDao.insertAyahs(emptyAyahs)
        }
    }

    // Bookmarks logic
    suspend fun toggleBookmark(surahNumber: Int, ayahNumber: Int, surahName: String) = withContext(Dispatchers.IO) {
        val id = "${surahNumber}_${ayahNumber}"
        val exists = bookmarkDao.getAllBookmarks() // we can check directly
        // Let's check with a single query of existence if we can, or just toggle
        val entity = BookmarkEntity(id, surahNumber, ayahNumber, surahName)
        bookmarkDao.insertBookmark(entity)
    }

    suspend fun removeBookmark(surahNumber: Int, ayahNumber: Int) = withContext(Dispatchers.IO) {
        bookmarkDao.deleteBookmarkById("${surahNumber}_${ayahNumber}")
    }

    fun isBookmarked(surahNumber: Int, ayahNumber: Int): Flow<Boolean> {
        return bookmarkDao.isBookmarked("${surahNumber}_${ayahNumber}")
    }

    // Reading History logic
    suspend fun saveReadingPosition(surahNumber: Int, ayahNumber: Int, surahName: String) = withContext(Dispatchers.IO) {
        val history = ReadingHistoryEntity(
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            surahName = surahName,
            timestamp = System.currentTimeMillis()
        )
        readingHistoryDao.saveReadingHistory(history)
    }

    // Reflection Notes logic
    fun getNoteForAyah(surahNumber: Int, ayahNumber: Int): Flow<ReflectionNoteEntity?> {
        return reflectionNoteDao.getNoteForAyah("${surahNumber}_${ayahNumber}")
    }

    suspend fun saveNote(surahNumber: Int, ayahNumber: Int, surahName: String, noteText: String) = withContext(Dispatchers.IO) {
        val entity = ReflectionNoteEntity(
            id = "${surahNumber}_${ayahNumber}",
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            surahName = surahName,
            noteText = noteText,
            timestamp = System.currentTimeMillis()
        )
        reflectionNoteDao.saveNote(entity)
    }

    suspend fun deleteNote(surahNumber: Int, ayahNumber: Int) = withContext(Dispatchers.IO) {
        reflectionNoteDao.deleteNoteById("${surahNumber}_${ayahNumber}")
    }


}
