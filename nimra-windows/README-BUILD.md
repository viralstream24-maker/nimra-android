# Nimra Desktop v0.1.0 — Windows build

## What works in this starter
- React/Tauri desktop window
- Launches only the four approved Windows apps: Notepad, Calculator, Paint, File Explorer
- Opens the existing Nimra web dashboard in the default browser
- No arbitrary command execution and no background computer control

## Build on Windows 10/11
1. Install Node.js LTS.
2. Install Rust using rustup.
3. Install Microsoft C++ Build Tools with the Desktop development with C++ workload.
4. Ensure Microsoft Edge WebView2 Runtime is installed (usually already present on Windows 10/11).
5. Extract/clone this folder and open PowerShell inside `nimra-windows`.
6. Run:

```powershell
npm install
npm run tauri build
```

The installer is generated under `src-tauri/target/release/bundle/` (NSIS and/or MSI).

## Development preview
```powershell
npm install
npm run tauri dev
```

## Important
This is source code, not a prebuilt EXE. It must be built on a Windows computer. Voice, free-form commands, screen reading, file operations and mouse/keyboard automation are not implemented in v0.1.0.
