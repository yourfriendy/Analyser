# LESSONS (each cost time once). One line each; `python3 brain/brain.py audit` flags lines whose files/symbols changed or vanished.
Add with: `python3 brain/brain.py learn "what went wrong and the fix" --ref path/or/symbol`
Format: `- [date] lesson — refs: path, symbol`
- [2026-12-08] Sandbox cannot compile Android; always verify via GitHub Actions run logs after pushing — refs: .github/workflows/build-apk.yml
- [2026-12-08] Pure-Kotlin packages can be compiled+tested in the sandbox: kotlinc 1.9.24 zip from github releases + a tiny junit shim; Compose code still only compiles in CI — refs: app/src/main/java/com/yourfriendy/analyser/chat/ChatParser.kt
