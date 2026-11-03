package tech.subhan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import tech.subhan.data.database.QuranDatabase
import tech.subhan.data.repository.QuranRepository
import tech.subhan.ui.screens.MainScreen
import tech.subhan.ui.theme.MyApplicationTheme
import tech.subhan.ui.viewmodel.QuranViewModel
import android.content.Intent
import android.os.Build
import android.provider.Settings
import tech.subhan.ui.viewmodel.QuranViewModelFactory
import com.google.android.gms.ads.MobileAds

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        MobileAds.initialize(this) {}

        // 1. Initialize local Room Database & DAOs
        val database = QuranDatabase.getDatabase(applicationContext)
        val surahDao = database.surahDao()
        val ayahDao = database.ayahDao()
        val bookmarkDao = database.bookmarkDao()
        val readingHistoryDao = database.readingHistoryDao()
        val reflectionNoteDao = database.reflectionNoteDao()
        val memorizationDao = database.memorizationDao()
        val dailyGoalDao = database.dailyGoalDao()

        // 2. Instantiate repository with all localized DAOs
        val repository = QuranRepository(
            surahDao = surahDao,
            ayahDao = ayahDao,
            bookmarkDao = bookmarkDao,
            readingHistoryDao = readingHistoryDao,
            reflectionNoteDao = reflectionNoteDao,
            memorizationDao = memorizationDao,
            dailyGoalDao = dailyGoalDao
        )

        // 3. Resolve ViewModel using custom Factory (injecting Application and Repository)
        val viewModelFactory = QuranViewModelFactory(application, repository)
        val viewModel = ViewModelProvider(this, viewModelFactory)[QuranViewModel::class.java]

        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    MainScreen(viewModel = viewModel)
                }
            }
        }
    }
}
