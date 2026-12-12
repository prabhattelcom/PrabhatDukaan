# Prabhat AI

Prabhat AI is an Android-first, privacy-focused Hindi voice assistant starter.

## Current build
- Offline-first app shell; no INTERNET permission is requested.
- Hindi speech input using Android SpeechRecognizer (requests offline recognition where available).
- Hindi text-to-speech.
- Phone calls open the system dialer; SMS opens the system message composer. The user reviews and confirms every action.
- No automatic SMS sending and no direct-call permission.
- Microphone is used only after the user taps the microphone button.

## Important Android limitations
The current version does not provide an always-listening "Hey Prabhat" hotword service. Screen-off wake-word detection needs a separately designed foreground microphone service, visible notification, battery handling and device-specific testing. Android does not permit unrestricted control of every system setting or protected app.

## Build
GitHub Actions builds a debug APK on pushes to main and on manual workflow dispatch. Open Actions → Build Prabhat AI APK → Artifacts.

## Privacy
This build has no Internet permission and does not upload voice, contacts, messages or other data.
