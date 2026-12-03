# DIM Dictation

> **Version 1.0** · Open-Source Android Voice Dictation & AI Keyboard by **MRM-24**

**DIM Dictation** is an Android Bring-Your-Own-Key (BYOK) voice dictation app, floating bubble assistant, and custom Voice Keyboard supporting **Google Gemini Live / Interactions**, **Groq Whisper**, and **OpenAI Whisper** — with built-in multilingual support, custom vocabulary accuracy, Context & Tone formatting modes, and modern glassmorphism UI.

---

## Download (GitHub Releases)

Compiled Android packages (`*.apk`) are distributed exclusively through **GitHub Releases** — never committed inside the Git source tree — and official release builds are signed with a private release keystore with R8 shrinking enabled.

- **Download Latest Release:** [GitHub Releases](https://github.com/MRM-24/DIM_Dictation/releases)

---

## Features & Highlights (v1.0)

### Context & Tone Modes + Card Reformat & Undo
- **5 Built-In Modes:** Switch between **Clean** (direct STT cleanup), **Formal Email**, **Bullet Summary**, **Casual Chat**, and **Academic** directly from the **Home** quick-pill bar, the **Voice Keyboard** tone chip, or **Settings -> Context & Tone Mode**.
- **Code & Vocabulary Safe:** Preserves identifier casing (`snake_case`, `camelCase`), CLI flags, and up to **1,000 Custom Vocabulary** terms cleanly.
- **1-Tap Reformat & Undo on History Cards:** Reformat any saved transcript on the **Home** tab into another tone without losing your original dictated text, and tap **Undo** anytime to revert cleanly.

### Voice Keyboard, Floating Bubble & Game Filter
- **Custom Branded Voice Keyboard (`InputMethodService`):**
  - Integrated switch key to jump seamlessly back to Gboard or your default keyboard.
  - Scrollable live transcript preview, quick Context & Tone selector chip, clear/undo-last-word, hold/tap mic, and quick punctuation keys.
- **Floating Mic Bubble (`AccessibilityService` + Optional Overlay):**
  - Appears automatically when focusing **non-password** text inputs and hides rapidly on dismiss.
  - Drag to the **bottom-center drop zone** to close/hide cleanly, with configurable **enable toggle**, **size**, and **opacity**.
- **Per-App Overlay Filter (Anti-Cheat Safe):**
  - Choose **All Apps Except Excluded** or **Only Selected Apps** in **Settings -> Floating Mic Bubble -> Per-App Overlay Filter**, with one-tap **Exclude All Detected Games** to automatically stay hidden over anti-cheat games (PUBG Mobile, BGMI, CODM, Free Fire, etc.).
- **Built-In Provider Key Guides & FAQ:**
  - Step-by-step API key acquisition guides (Google Gemini, Groq, OpenAI), searchable FAQ accordion, and Android 13+ **Restricted Settings** instructions inside the app.

---

## Security & Privacy Architecture

- **Private Release Keystore + R8 Shrinking:** Release builds load credentials strictly from a gitignored `keystore.properties` or `DIM_KEYSTORE_*` environment variables (never the Android debug key) with `isMinifyEnabled = true` and `isShrinkResources = true`.
- **Encrypted Storage:** API keys and saved dictation transcripts (`text` and `original_text` in `dictation_history.db`) are encrypted at rest via **Android Keystore (`AES/GCM/NoPadding`, 256-bit)**.
- **Direct Node Insertion & Clipboard Protection:** Text insertion attempts `ACTION_SET_TEXT` directly before falling back to clipboard paste, tags fallback clips with `ClipDescription.EXTRA_IS_SENSITIVE`, and restores prior clipboard content (or clears empty clipboards on exit).
- **Password & Incognito Field Protection:** Password fields (`TYPE_TEXT_VARIATION_PASSWORD`, `WEB_PASSWORD`, `VISIBLE_PASSWORD`, `NUMBER_VARIATION_PASSWORD`) and incognito editors (`IME_FLAG_NO_PERSONALIZED_LEARNING`) block recording/auto-paste and bypass history/clipboard storage.
- **Zero Backend, Zero Telemetry, Zero Ads:** Audio and prompts go directly from your device over TLS (`cleartextTrafficPermitted="false"`) to your chosen AI provider (`generativelanguage.googleapis.com`, `api.groq.com`, or `api.openai.com`) under your own BYOK key, and client error messages scrub URLs, `?key=`, `Bearer` headers, and API keys before surfacing.
- Read full legal & privacy details: [PRIVACY.md](PRIVACY.md) · [TERMS.md](TERMS.md) · [NOTICE](NOTICE)

---

## Building from Source (Release Signing)

1. Clone the repository and open in Android Studio or use Gradle CLI.
2. Create a private release keystore outside the repo (`keytool -genkeypair ...`) and configure `keystore.properties` (gitignored) in `gemini-dictation-android/` (or set `DIM_KEYSTORE_FILE`, `DIM_KEYSTORE_PASSWORD`, `DIM_KEY_ALIAS`, `DIM_KEY_PASSWORD` env vars):
   ```properties
   storeFile=..\\DIM_Dictation_backup\\dim-dictation-release.jks
   storePassword=your_store_password
   keyAlias=your_alias
   keyPassword=your_key_password
   ```
3. Run unit tests and build the signed, R8-shrunk release APK:
   ```powershell
   .\gradlew.bat testDebugUnitTest assembleRelease
   ```
   Output APK: `app/build/outputs/apk/release/DIM Dictation-release.apk`

---

## License & Mandatory Attribution

Licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see [LICENSE](LICENSE) and [NOTICE](NOTICE).  
Anyone copying, forking, repackaging, or redistributing this project or derivative works (in source or compiled APK form) must **retain copyright notices crediting MRM-24**, link to `https://github.com/MRM-24/DIM_Dictation`, document modifications, and distribute derivative works under **GPL-3.0** with corresponding source code.
