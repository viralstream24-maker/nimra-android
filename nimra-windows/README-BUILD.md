# Nimra Desktop v0.3.0 — Windows build

## New in v0.3.0
- Chat panel connects to the existing Nimra backend at the AppDeploy backend URL.
- Uses the existing `POST /api/chat` endpoint and its AppDeploy AI fallback / configured Groq provider.
- Conversation history (last 30 messages) and optional memory notes are saved locally in this Windows app's WebView storage.
- Voice commands can be routed to AI chat; explicit allowlisted app-opening commands still launch local Windows apps.
- No API key is placed in desktop source code.

## Build
Install Node.js LTS, Rust via rustup, Microsoft C++ Build Tools (Desktop development with C++), and WebView2 Runtime. Open PowerShell in this folder:
`npm install`
`npm run tauri build`
Installer output: `src-tauri/target/release/bundle/`.

## Notes and limitations
- The AI chat requires internet and the existing Nimra backend to be online. Free-tier limits or provider outages can interrupt replies.
- Cross-origin requests are made to the existing AppDeploy backend URL. If a browser/WebView policy blocks the request, the backend needs to allow the desktop app origin or a small authenticated relay must be added.
- Voice recognition depends on WebView2/browser support and microphone permissions; Windows speech voices depend on installed language packs.
- This version does not implement arbitrary computer control, file edits, screen capture, wake word, or unattended actions.
