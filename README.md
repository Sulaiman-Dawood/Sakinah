# Sakinah (سكينة)

A modern native Android prayer times app combining a realistic living atmospheric sky — inspired by Apple's Weather app with automatic day-to-night transitions, volumetric clouds, stars, and rain — with a minimal pure-achromatic translucent glass UI, **dedicated exclusively to prayer times with zero weather data or forecasts shown.**

## Highlights

- **GPU-Accelerated Living Atmospheric Sky (AGSL `RuntimeShader`)**: Full-bleed edge-to-edge shader sky on Android 13+ (with a lightweight gradient fallback for API 26–32) rendering physically inspired Rayleigh/Mie atmospheric scattering, domain-warped 5-octave fBM volumetric clouds with directional sun-rim lighting, off-screen corner sunbeams/moonbeams (never showing the sun or moon disc on screen), twinkling procedural starfield, and OLED anti-banding dithering — lifecycle-aware and zero-allocation per frame.
- **Automatic Background Sky Sync**: Continuously transitions through dawn, day, golden hour, dusk, and night using real solar elevation and silently syncs your location's clear, cloudy, or rainy sky state in the background with multi-depth rain streaks and card-rim splashes — without manual sky toggles or weather metrics.
- **Minimal Achromatic Glass UI & Full Arabic RTL Support**:
  - **Prayers (Home)**: Clean hero display with live tabular countdown (`HH:MM:SS`) to the next prayer, location pill, optional Hijri date, and numbered `01`–`06` daily prayer schedule.
  - **Qibla**: Dedicated full-page live hardware Qibla compass with alignment glow and bearing/distance readout.
  - **Alarms**: Curated obligatory pre-prayer lead times (`At time`, `-10m`, `-15m`, `-30m`), Sunnah reminders (`Qiyam`, `Shuruq`, `Dhuha`, `Jumu'ah`), and seasonal fasting alerts (`Suhoor`, `Iftar`, `Day of Arafah`).
  - **Settings**: Instant **English / العربية** language switcher with native RTL layout mirroring (`LocalLayoutDirection.Rtl`), 12/24-hour time, Hijri date toggle with `-2d..+2d` adjustment, automatic geolocation or manual city search, notification tone, per-prayer minute offsets (`-30m..+30m`), and 8 global calculation conventions.
- **Astronomical Prayer Engine**: Pure-Kotlin NOAA / Jean Meeus solar position engine supporting 8 conventions (Umm al-Qura, MWL, ISNA, Egyptian, Karachi, Dubai, Singapore, Diyanet), Standard & Hanafi Asr, and high-latitude adjustments.
- **Native Locations & Notifications**: Built-in global cities, worldwide geocoding search, native Android `LocationManager` GPS detection (no Google Play Services required), and `AlarmManager` prayer notifications with boot rescheduling.

## Tech Stack

- **Kotlin 2.0** & **Jetpack Compose** (Material 3, Edge-to-Edge)
- **Android SDK 35** (`minSdk 26`, `targetSdk 35`)
- **DataStore Preferences** & **Kotlin Coroutines / StateFlow**
- **Pure-Kotlin Astronomical Calculator** with JUnit test suite

## Building

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## License

MIT License — see [LICENSE](LICENSE).
