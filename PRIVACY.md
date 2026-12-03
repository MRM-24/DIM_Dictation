# Privacy Policy — DIM Dictation

Effective Version: **1.0** (Public GitHub Release)  
Author / Maintainer: **MRM-24**  
Official Repository: https://github.com/MRM-24/DIM_Dictation

This Privacy Policy explains clearly how **DIM Dictation** handles audio, permissions, and local device data. Our guiding rule is strict data minimization: **your voice, your API key, and your transcripts stay between your device and the AI provider you choose.**

---

## 1. Zero Backend, Zero Telemetry & Zero Cookies
DIM Dictation operates **100% locally on your Android device** except when you actively start a dictation session:
- **No Developer Servers:** `MRM-24` operates **no backend servers, no cloud storage, and no user account system**.
- **No Stored Logs or Recordings:** `MRM-24` never receives, accesses, logs, or stores your audio recordings, transcripts, API keys, IP addresses, or device identifiers.
- **No Analytics, Crash Trackers, or Ads:** The application contains **no advertising SDKs, no analytics trackers, and no third-party crash-reporting telemetry**.
- **Zero Cookies:** DIM Dictation is a native Android application and sets **no HTTP cookies, browser trackers, or cross-app tracking identifiers**.
- **Data Controller Clarification (EU/EEA/UK GDPR & International):** Because `MRM-24` neither collects, receives, accesses, nor stores any personal data, `MRM-24` **does not act as a central data controller (or data processor)** collecting personal data on developer servers.

---

## 2. Direct Bring-Your-Own-Key (BYOK) Processing & External Processors
When you explicitly start dictation, recorded audio (along with optional custom vocabulary words and cleanup/formatting prompt settings you configured) is transmitted **directly from your Android device over TLS-encrypted HTTPS/WSS** (`cleartextTrafficPermitted="false"`) strictly to the single provider you chose using **your own API key**:
- **Google Gemini:** `generativelanguage.googleapis.com`
- **Groq:** `api.groq.com`
- **OpenAI:** `api.openai.com`

**External Processor Relationship (GDPR / UK GDPR / International):**
- Your chosen API provider (**Google, Groq, or OpenAI**) acts as the external third-party processor (or independent controller depending on your account plan) under **your own API agreement, Data Processing Addendum (DPA), and privacy policy** with that provider—never under `MRM-24`.
- Because requests go directly from your device to your chosen provider's endpoints, cross-border data transfers occur strictly between your device and that provider under their terms and safeguards.
- **Legal Basis:** Processing is strictly user-initiated at your explicit command when you tap to dictate, carried out solely to fulfill your transcription request using your own credentials.

---

## 3. Permissions & Plain-Language Explanation
DIM Dictation requests only the permissions required for the dictation features you choose to enable:
- **Microphone (`RECORD_AUDIO`):** Active **only** while you start an in-app Mic Test, Floating Mic dictation, or DIM Voice Keyboard session. Never listens passively in the background.
- **Accessibility Service (`BIND_ACCESSIBILITY_SERVICE`):** Inspects only whether a **non-password** editable text field (`isPassword == false`) is focused so the floating mic bubble can appear and insert dictated text at your cursor.
  - Password fields (`isPassword == true`) are **strictly ignored**.
  - General screen contents are **never logged, saved, or uploaded**.
  - When inserting dictated text into another app, the service inserts directly into editable nodes (`ACTION_SET_TEXT`) first whenever supported. Only when an app requires paste fallback does it briefly use the local Android clipboard tagged with `ClipDescription.EXTRA_IS_SENSITIVE`, and then restores your previous clipboard (or clears it if empty). Password fields (`isPassword == true`) and incognito keyboard mode (`IME_FLAG_NO_PERSONALIZED_LEARNING`) bypass auto-paste/history and never place dictated text on the clipboard.
- **Display Over Other Apps (`SYSTEM_ALERT_WINDOW`) — Optional:** Only needed as a fallback if you want a floating bubble without enabling Accessibility. Not required when Accessibility or DIM Voice Keyboard is used.
- **Foreground Microphone Service (`FOREGROUND_SERVICE_MICROPHONE`) & Notifications (`POST_NOTIFICATIONS`):** Keeps active dictation sessions reliable under Android background rules.
- **Installed Launcher Apps Query (`<queries>` `MAIN`/`LAUNCHER`):** Read locally on-device solely to display your installed apps in **Per-App Overlay Filter** so you can exclude games (such as PUBG Mobile, BGMI, CODM, or Free Fire) or run an allowlist. Never transmitted anywhere; `QUERY_ALL_PACKAGES` is not used.
- **Internet (`INTERNET`):** Used strictly for direct TLS-encrypted BYOK calls to `generativelanguage.googleapis.com`, `api.groq.com`, or `api.openai.com`.

---

## 4. On-Device Security Controls
- **Encrypted Key & History Storage:** API keys and saved dictation transcripts (`text` and original raw variants in `dictation_history.db`) are encrypted at rest via **Android Keystore (`AES/GCM/NoPadding`, 256-bit key)** (`KeystoreCrypto`). Client error messages also scrub URLs, query parameters (`?key=`), and `Bearer` credentials before surfacing.
- **Screen Capture Protection:** `FLAG_SECURE` is enabled whenever the API key entry dialog is open, blocking screenshots and screen recording.
- **Unexported Internal Services:** Internal services and trampoline activities (`FloatingDictationService`, `MicBridgeActivity`) are marked `android:exported="false"` so third-party apps cannot start mic capture or read state via IPC. Accessibility and IME services are bound strictly by Android OS permissions.
- **Anti-Tapjacking:** Touch filtering (`filterTouchesWhenObscured = true`) helps block malicious overlay tapjacking.
- **Cloud & ADB Backups Disabled:** `android:allowBackup="false"` along with `data_extraction_rules.xml` and `backup_rules.xml` prevent API keys, settings, and local history databases from being backed up to cloud storage or extracted via ADB device transfers.
- **Strict TLS Transport:** `network_security_config.xml` enforces `cleartextTrafficPermitted="false"` across the app and all API domains.

---

## 5. Local Data Retention & Your Privacy Rights (GDPR / UK GDPR / International)
Only the following data is stored **exclusively on your device**:
1. Keystore-encrypted API keys (`dictation_settings`).
2. Local preferences, custom vocabulary terms, and Per-App Overlay Filter package lists.
3. Optional local dictation history in a private on-device SQLite database (`dictation_history.db`), governed by the **Retention Policy** you choose:
   - **Don't Save History (Off)**
   - **Delete After 24 Hours**
   - **Delete After 7 Days** (default)
   - **Keep Forever** (until you delete it)

**How to Exercise Your Rights (Access, Erasure, Withdrawal, Portability):**
- **View, Copy & Delete Local History:** Copy or delete individual history entries on the Home tab, or delete everything instantly via **Settings -> Clear All Saved History**.
- **Delete Stored API Keys:** Clear an API key field and tap **Save** in Settings to erase it immediately.
- **Withdraw Permissions / Stop Processing:** Revoke Microphone, Accessibility, Overlay, or Keyboard permissions anytime in Android System Settings, or disable the Floating Mic Bubble in Settings.
- **Full Deletion:** Uninstalling DIM Dictation permanently deletes all local app data, preferences, SQLite history, and Android Keystore keys.
- **Provider-Side Rights:** For audio or prompts already transmitted directly under your BYOK key, requests for access, deletion, or GDPR/UK GDPR rights must be submitted directly to Google, Groq, or OpenAI via your API account controls.

---

## 6. Children & Age Eligibility
- **EEA / UK:** You must be **16 years or older** (or meet your member state's minimum digital consent age with verifiable parental/guardian consent).
- **All Other Regions (International):** You must be **13 years or older** (or meet the minimum age required by applicable local law, with parent/guardian consent where required, as well as complying with Google, Groq, and OpenAI account age requirements).

---

## 7. Responsible & Lawful Use (International Notice)
Users worldwide are solely responsible for obtaining lawful consent before recording or dictating another person's speech and for complying with all applicable local telecommunications, data protection, cyber security, and privacy laws.

---

## 8. Source Audit & Policy Updates
All source code is open for independent security and privacy inspection at `https://github.com/MRM-24/DIM_Dictation`. If future releases update this Privacy Policy, `CURRENT_TERMS_VERSION` may be incremented so you can review and acknowledge changes in-app.
