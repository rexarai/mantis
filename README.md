# MANTIS

A fully on-device Android AI agent. Give it a plain-language task — it takes over your phone, completes it autonomously, and you watch it happen in real time.

No backend. No accounts. No telemetry. Everything runs on your device.

---

## Features

- **Autonomous agent loop** — screenshot → LLM → action → repeat until task is done
- **Full UI control** — taps, swipes, typing, scrolling across any app
- **Live view** — watch the agent work in real time
- **Skills system** — bundled and community-installable task templates
- **Proactive scheduler** — run tasks on a schedule without user prompting
- **Memory** — remembers your preferences and habits across sessions
- **Multi-provider LLM** — Claude, OpenAI, Gemini, or a local model
- **Lock screen** — PIN + biometric protection

---

## Requirements

- Android 8.0 (API 26) or higher
- Accessibility Service permission
- Screen Capture (MediaProjection) permission
- An API key for your chosen LLM provider

---

## Getting Started

1. Build and install the APK from source
2. Open MANTIS and complete the 7-screen onboarding
3. Grant the required permissions
4. Type a task and tap Send

---

## Attribution

Accessibility layer adapted from [DroidRun](https://github.com/droidrun/droidrun-portal) (MIT) — github.com/droidrun/droidrun-portal

Original work Copyright (c) DroidRun contributors. Licensed under MIT License.

Files adapted from DroidRun:
- `MantisAccessibilityService.kt`
- `MantisActionExecutor.kt`
- `MantisKeyboardIME.kt`
- `MantisScreenCapture.kt`
- `MantisOverlayService.kt`

---

## License

MIT License — see [LICENSE](LICENSE) for details.

GitHub: [github.com/sajjad-vahdatzadeh/mantis](https://github.com/sajjad-vahdatzadeh/mantis)
