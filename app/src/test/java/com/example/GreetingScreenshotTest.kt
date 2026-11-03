package tech.subhan

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import tech.subhan.data.model.SurahEntity
import tech.subhan.ui.screens.SurahCard
import tech.subhan.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class GreetingScreenshotTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun greeting_screenshot() {
    composeTestRule.setContent {
      MyApplicationTheme {
        SurahCard(
          surah = SurahEntity(
            number = 1,
            name = "سُورَةُ الْفَاتِحَةِ",
            englishName = "Al-Fatihah",
            englishNameTranslation = "The Opening",
            numberOfAyahs = 7,
            revelationType = "Meccan"
          ),
          onClick = {}
        )
      }
    }

    composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/greeting.png")
  }
}
