# Quran Reader

> A full-featured Android Quran app with surah reading, audio recitation, prayer times, Qibla compass, bookmarks, notes, and daily Azan scheduling.

---

## Features

| Feature | Description |
|---|---|
| **Full Quran Text** | Complete Quran with all 114 surahs and ayahs |
| **Audio Recitation** | Background audio service for surah recitation playback |
| **Surah List & Detail** | Browse all surahs and read individual ayahs |
| **Prayer Times Screen** | Accurate prayer times based on location and calculation method |
| **Azan Scheduling** | Automatic Azan alarm scheduling via BroadcastReceiver |
| **Qibla Compass** | Live compass screen pointing toward Mecca |
| **Bookmarks & Notes** | Save ayahs and add personal study notes |
| **Thematic Browsing** | Browse Quran by theme/topic via ThematicData |
| **Language Selection** | Switch between supported Quran translation languages |
| **Onboarding** | First-launch guidelines screen |
| **Premium Screen** | Unlock advanced features via Google Play Billing |
| **AdMob Ads** | Banner ads in the UI |

---

## Architecture

MVVM with Room for local data, a custom prayer time calculator, and foreground audio/Azan services.

```
app/src/main/java/
├── data/
│   ├── QuranDatabase.kt
│   ├── QuranDao.kt
│   ├── QuranModels.kt
│   ├── DefaultQuranData.kt          # Embedded Quran text dataset
│   ├── ThematicData.kt              # Topic-based verse groupings
│   └── QuranRepository.kt
├── network/
│   └── QuranApiService.kt           # Optional remote API for translations
├── prayer/
│   ├── PrayerTimeCalculator.kt      # Prayer time calculation engine
│   ├── AzanSchedulingManager.kt
│   └── AzanBroadcastReceiver.kt
├── service/
│   ├── AzanService.kt               # Foreground Azan playback service
│   └── QuranAudioService.kt         # Recitation audio service
├── ui/
│   ├── MainScreen.kt
│   ├── SurahListScreen.kt
│   ├── SurahDetailScreen.kt
│   ├── PrayerTimesScreen.kt
│   ├── QiblaCompassScreen.kt
│   ├── BookmarksNotesScreen.kt
│   ├── PremiumScreen.kt
│   ├── OnboardingGuidelinesScreen.kt
│   └── components/
│       ├── AdBanner.kt
│       └── LanguageSelectionDialog.kt
├── BillingManager.kt
├── QuranViewModel.kt
└── MainActivity.kt
```

---

## Tech Stack

| Layer | Technology |
|---|---|
| **Language** | Kotlin |
| **UI** | Jetpack Compose + Material 3 |
| **Architecture** | MVVM |
| **Database** | Room |
| **Audio** | Android MediaPlayer (Foreground Service) |
| **Location** | Android Location API (Qibla + Prayer Times) |
| **Billing** | Google Play Billing |
| **Ads** | AdMob |
| **Build** | Gradle Kotlin DSL + KSP |

---

## Keystore Details

| Parameter | Value |
|---|---|
| **Keystore File** | `new-upload-key.jks` |
| **Key Alias** | `upload` |
| **Store Password** | `Subhanapps2026` |
| **Key Password** | `Subhanapps2026` |

---

## Getting Started

```bash
./gradlew assembleDebug
```

Min SDK: 24 · Target SDK: 36

---

## Testing
```bash
./gradlew test
./gradlew verifyRoborazziDebug
```

---

## License
Proprietary  All rights reserved.
