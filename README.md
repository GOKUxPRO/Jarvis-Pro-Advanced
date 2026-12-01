# Jarvis (Android)

Kotlin + Jetpack Compose. Tabs: Home (orb, battery, weather), Chat, Models, Settings, Permissions.

## Build via GitHub
1. Create a new GitHub repo, upload all these files (keep `.github/workflows/build.yml`).
2. Push to `main` -> Actions tab -> "Build Jarvis APK" -> download `Jarvis-debug-apk` artifact.
3. Install the APK on your phone (allow "install unknown apps").

## First use
- Models tab: add OpenAI / DeepSeek / Groq (or custom Base URL), set Primary + Backup.
- Access tab: allow permissions + enable Accessibility service.
- Chat commands: `open youtube`, `play arijit singh`, `alarm 7:30`, `call 9876543210`,
  `whatsapp 919876543210 hi`, `remember: ...`, `busy reply`, `back`, `home`, `click Send`, `type hello`, `screenshot`.

## TODO (next steps)
- Wake word: add Porcupine in `service/JarvisService.kt` -> `startListening()`
- Telegram bot, more messaging, UI polish

## v5 notes
- Home has an "Always listening" switch (Google engine, no download). Offline Vosk is optional in Settings.
- Settings > Assistant: set your YouTube app (e.g. YouTube ReVanced).

## v4 notes
- Chat history is saved (chat.json). Speaker button in Chat = speech on/off.
- Wake word: Settings > Listening > Download (Vosk small model, ~40 MB), then switch on "Listen for the wake word".
- For background app opening allow: Accessibility + "Display over apps" (+ on Xiaomi: "Display pop-up windows while running in background").
