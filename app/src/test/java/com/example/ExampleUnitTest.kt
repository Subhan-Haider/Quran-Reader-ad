package tech.subhan

import tech.subhan.ui.screens.calculateDistanceToMecca
import tech.subhan.ui.screens.calculateQiblaDirection
import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests verifying accuracy of the Qibla Compass mathematical formulas.
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun qiblaDistance_fromMecca_isZero() {
    // Distance from the Kaaba in Mecca to itself should be 0.0 km (with tiny float/rounding delta)
    val distance = calculateDistanceToMecca(21.4225, 39.8262)
    assertEquals(0.0, distance, 0.5) // Allow small delta
  }

  @Test
  fun qiblaDistance_fromCairo_isCorrect() {
    // Cairo coordinates: 30.0444 N, 31.2357 E
    // Real distance is roughly ~1280 km
    val distance = calculateDistanceToMecca(30.0444, 31.2357)
    assertTrue("Distance from Cairo should be approx 1280km", distance in 1200.0..1350.0)
  }

  @Test
  fun qiblaDirection_fromMedina_isSouthward() {
    // Medina is north of Mecca, so heading should be close to 180° (South)
    // Medina coordinates: 24.4672 N, 39.6111 E
    val direction = calculateQiblaDirection(24.4672, 39.6111)
    assertTrue("Medina is north of Mecca, Qibla should be southward (170-185°)", direction in 170.0..185.0)
  }

  @Test
  fun supportedLanguages_containsKeyEditions() {
    // Verify that the list of supported translation languages exists and has core items
    val languages = tech.subhan.ui.viewmodel.SUPPORTED_TRANSLATION_LANGUAGES
    assertNotNull("Supported translation languages list should not be null", languages)
    assertTrue("Should support multiple languages", languages.size >= 5)

    // Verify key translation codes are present
    val codes = languages.map { it.code }
    assertTrue("Should support English", codes.contains("en.sahih"))
    assertTrue("Should support French", codes.contains("fr.hamidullah"))
    assertTrue("Should support Spanish", codes.contains("es.cortes"))
    assertTrue("Should support Indonesian", codes.contains("id.indonesian"))
    assertTrue("Should support Urdu", codes.contains("ur.jalandhry"))
  }
}
