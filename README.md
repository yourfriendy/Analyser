# Call Analyser

Fully offline Android app (Kotlin + Jetpack Compose) that turns your call log into charts and insights.
Permissions: `READ_CALL_LOG` (analysis is on-device) and `INTERNET` (only to check GitHub Releases for in-app updates). Try it without permission via "demo data".

**Download:** the newest APK is on the [Releases page](../../releases/latest) (built by GitHub Actions on every push to `main`).
Enable "install unknown apps" to sideload the debug APK.

Build locally: `gradle assembleDebug` (Gradle 8.7, JDK 17, Android SDK 34).
