# PLAN: WhatsApp chat & group analyser
**Goal:** offline analysis of a WhatsApp "Export chat" file (1-on-1 or group), reachable from the Chats tab, the welcome screen and the Android share sheet.
**Status:** in review (PR; UI screenshots need an APK from CI)

## Checklist
- [x] 1. Parser (Android/iOS, 12h/24h, day-first/month-first, multi-line, media, system lines) - done when: ChatParserTest passes
- [x] 2. Analytics (per person, replies, starters, hours, heatmap, words, emojis, streak) - done when: tests pass
- [x] 3. Import (.txt or .zip from file picker or share sheet), no new permission - done when: compiles
- [x] 4. UI: Chats tab + standalone screen + demo chat - done when: CI assembleRelease green
- [ ] 5. Owner installs the PR APK, reports visual/behaviour feedback

## Notes
- No new dependency except junit for unit tests. Pure-Kotlin chat package verified with kotlinc 1.9.24 outside Gradle.
- Timestamps are the wall-clock times written in the export (no timezone conversion).
- Date order is auto-detected from the file (any number >12 decides); ambiguous files assume day-first.

## Log
- 2026-12-08 created, steps 1-4 written
