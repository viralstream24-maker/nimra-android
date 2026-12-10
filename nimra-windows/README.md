# Nimra Windows Desktop

This folder is the separate Windows desktop track for Nimra. The Android project on the main branch is intentionally untouched.

## Target
- Windows 10/11 desktop application
- Lightweight desktop shell built with Tauri v2 + React
- Existing Nimra web dashboard remains a separate web experience
- First milestone: safe, allowlisted app launching and opening the web dashboard
- Later milestones: Urdu/Roman Urdu/English voice input and speech, permissioned file operations, and user-approved desktop automation

## Development constraints
- Keep the app lightweight for older PCs (including 4 GB RAM systems).
- Prefer free/open-source components and avoid requiring paid API keys for core desktop functions.
- Never execute arbitrary AI-generated shell commands. Desktop actions must use explicit allowlists and confirmation for sensitive operations.
- Do not claim an action succeeded unless the operating system confirms it.

## Build overview
The starter project is provided separately as **Nimra Desktop Starter v0.1**. Extract it on a Windows PC, install Node.js LTS, Rust, and the Visual Studio C++ build tools, then follow the included README and run `npm run tauri build` to produce a Windows installer.

## Roadmap
1. Desktop shell + safe app launcher
2. Voice input/output with language selection
3. Dashboard connection and conversation sync
4. Permissioned file and browser workflows
5. Screen-aware assistance and controlled mouse/keyboard automation
