# STRUCTURE.md - every file and what it does

One line per file: ``- `path` — what it does``. `python3 brain/brain.py structure` fails if a file is missing here.
Rule: add/rename/move/delete a file => update this file in the same change. Do not read it whole: `brain.py map DIR`.

### Added 2026-12-08 (replace every "describe me")
- `.gitignore` — ignored build output and caches
- `README.md` — Analyser
- `docs/AI_START_HERE.md` — AI start here (Analyser)
- `docs/PLAN_TEMPLATE.md` — PLAN: <name of the work>   (copy this file to docs/<NAME>_PLAN.md)

### Added 2026-12-08 (replace every "describe me")
- `.github/workflows/build-apk.yml` — CI: builds debug APK, uploads artifact, publishes rolling "latest" release
- `app/build.gradle.kts` — app module: SDK levels, Compose, dependencies
- `app/src/main/AndroidManifest.xml` — Fully offline: the only permission is reading the call log. No INTERNET.
- `app/src/main/java/com/yourfriendy/analyser/MainActivity.kt` — edge-to-edge activity hosting the Compose root
- `app/src/main/java/com/yourfriendy/analyser/analytics/Analytics.kt` — pure functions turning call entries into Stats (counts, heatmap, contacts, insights, persona)
- `app/src/main/java/com/yourfriendy/analyser/analytics/Format.kt` — duration/hour/weekday formatting helpers
- `app/src/main/java/com/yourfriendy/analyser/data/CallEntry.kt` — One row of the device call log. [date] is epoch millis, [duration] seconds.
- `app/src/main/java/com/yourfriendy/analyser/data/CallLogRepository.kt` — Reads the whole call log on-device. Needs READ_CALL_LOG.
- `app/src/main/java/com/yourfriendy/analyser/data/DemoData.kt` — Believable fake call history so the app can be explored without permission.
- `app/src/main/java/com/yourfriendy/analyser/ui/AppRoot.kt` — permission flow, welcome screen, dashboard scaffold with tabs and period pills
- `app/src/main/java/com/yourfriendy/analyser/ui/Charts.kt` — Canvas charts: donut, bars, smooth trend line, weekly heatmap
- `app/src/main/java/com/yourfriendy/analyser/ui/Screens.kt` — Overview, Trends and People screens and their cards
- `app/src/main/java/com/yourfriendy/analyser/ui/Theme.kt` — dark palette, Material theme, GlassCard and SectionTitle
- `app/src/main/res/drawable/ic_launcher_foreground.xml` — adaptive icon foreground (three bars)
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` — adaptive icon definition
- `app/src/main/res/values/colors.xml` — window background and icon colours
- `app/src/main/res/values/themes.xml` — app theme (dark, no action bar)
- `build.gradle.kts` — root Gradle plugins (AGP, Kotlin)
- `docs/APP_PLAN.md` — PLAN: Call Analyser Android app
- `gradle.properties` — Gradle and AndroidX flags
- `settings.gradle.kts` — Gradle repositories and module list

### Added 2026-12-08 (replace every "describe me")
- `app/proguard-rules.pro` — Compose and AndroidX ship their own consumer rules; nothing extra needed.
- `app/src/main/java/com/yourfriendy/analyser/ui/Motion.kt` — Fade + rise entrance, staggered by [index]. Animation is applied in the layer phase (no recomposition).
- `app/src/main/java/com/yourfriendy/analyser/ui/UpdateUi.kt` — update banner (check/download/install states) with animated visibility
- `app/src/main/java/com/yourfriendy/analyser/update/Updater.kt` — checks GitHub 'latest' release, downloads APK, launches installer
- `app/src/main/res/xml/file_paths.xml` — FileProvider path for downloaded update APK
### Added 2026-12-08 (WhatsApp analyser)
- `app/src/main/java/com/yourfriendy/analyser/chat/ChatParser.kt` — parses WhatsApp export text (Android/iOS, 12h/24h, day/month-first) into messages
- `app/src/main/java/com/yourfriendy/analyser/chat/ChatAnalytics.kt` — per-person stats, reply times, starters, hour/weekday/heatmap, words, emojis, streak, insights
- `app/src/main/java/com/yourfriendy/analyser/chat/ChatImport.kt` — reads .txt/.zip from a Uri; SharedChat holds a file received from the share sheet
- `app/src/main/java/com/yourfriendy/analyser/chat/DemoChat.kt` — fake group chat in export format for the demo button
- `app/src/main/java/com/yourfriendy/analyser/ui/ChatScreens.kt` — Chats tab, standalone chat screen, ChatController, result cards and charts
- `app/src/test/java/com/yourfriendy/analyser/chat/ChatParserTest.kt` — JUnit tests for parser and analytics
- `docs/WHATSAPP_PLAN.md` — PLAN: WhatsApp chat & group analyser
