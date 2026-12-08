# PLAN: Call Analyser Android app
**Goal:** offline Kotlin/Compose app that analyses the device call log; APK built by GitHub Actions.
**Status:** in progress

## Checklist
- [x] 1. Gradle project + manifest (only READ_CALL_LOG, no INTERNET) - done when: CI assembleDebug green
- [x] 2. Data + analytics (CallLogRepository, DemoData, Analytics.kt) - done when: compiles
- [x] 3. Visual UI (Overview, Trends, People, Welcome) with Canvas charts - done when: compiles
- [x] 4. GitHub Actions build + rolling "latest" release with APK - done when: workflow green, APK artifact present
- [ ] 5. Owner installs APK, reports visual/behaviour feedback

## Notes
- No chart library: all charts drawn with Compose Canvas.
- Gradle wrapper not committed; CI uses gradle/actions/setup-gradle with Gradle 8.7.
- AGP 8.5.2, Kotlin 1.9.24, Compose compiler 1.5.14, Compose BOM 2024.06.00.

## Log
- 2026-12-08 created, steps 1-4 written
