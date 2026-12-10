# Nimra Desktop v0.2.0 — Windows build

## New in v0.2.0
- Voice input using SpeechRecognition where the Windows WebView supports it.
- Voice replies using installed Windows/WebView speech synthesis voices.
- Language selector: English (Pakistan), Urdu, English (US).
- Typed command fallback.
- Supported commands: Notepad, Calculator, Paint, File Explorer, Nimra dashboard.
- Commands remain allowlisted; arbitrary terminal commands are never executed.

## Build on Windows 10/11
Install Node.js LTS, Rust via rustup, Microsoft C++ Build Tools (Desktop development with C++), and WebView2 Runtime. Open PowerShell in this folder and run:
`npm install`
`npm run tauri build`

Installer output: `src-tauri/target/release/bundle/`.

## Voice support
Speech recognition depends on WebView2 support and Windows microphone permissions. If unavailable, use the command text box. Speech synthesis depends on installed Windows voices; Urdu availability varies.

## Not implemented
Cloud AI chat, wake word, always-on listening, ElevenLabs integration, screen understanding, general mouse/keyboard automation, and file modification.
