# Terms and Conditions — DIM Dictation

Effective Version: **1.0** (Public GitHub Release)  
Original Creator & Copyright Holder: **MRM-24**  
Official Repository: https://github.com/MRM-24/DIM_Dictation

By downloading, installing, accessing, or tapping **"Proceed"** in **DIM Dictation**, you acknowledge that you have read, understood, and agree to be bound by these Terms and Conditions, the [Privacy Policy](PRIVACY.md), and the [GNU General Public License v3.0](LICENSE). If you do not agree, do not use the application and uninstall it from your device.

---

## 1. Open Source License & Mandatory Attribution
DIM Dictation is free, open-source software licensed under the **GNU General Public License v3.0 (GPL-3.0)** (see `LICENSE` and `NOTICE`).
- You are free to inspect, compile, run, modify, and redistribute the source code under the conditions of GPL-3.0.
- **Mandatory Attribution:** Anyone copying, forking, repackaging, or redistributing this software or derivative works (in source or compiled APK form) **must retain copyright and attribution crediting MRM-24**, preserve the link to `https://github.com/MRM-24/DIM_Dictation`, prominently document any modifications with dates, and distribute the entire derivative work under **GPL-3.0** with full Corresponding Source made available.
- **License Precedence:** Nothing in these Terms restricts your rights under GNU GPL v3.0 with respect to the source code or redistribution of the Program; if any usage provision conflicts with GPL-3.0 regarding software licensing freedoms, GPL-3.0 controls for those licensing rights.

---

## 2. Zero Developer Infrastructure & Bring-Your-Own-Key (BYOK) Responsibility
- **No Developer Backend:** `MRM-24` operates no servers, cloud databases, user accounts, analytics platforms, or telemetry services.
- **Direct BYOK Architecture:** DIM Dictation is a client-side Bring-Your-Own-Key (BYOK) tool. You must supply your own API key from a supported third-party AI provider (**Google Gemini**, **Groq**, or **OpenAI**).
- **Billing, Quotas & Key Security:** You are solely responsible for:
  - Creating and maintaining your API account(s) directly with Google, Groq, or OpenAI.
  - All usage fees, overages, token/audio charges, rate limits, and quota limits billed to your API key.
  - Safeguarding your API keys, keeping your Android device secure, and rotating or revoking compromised keys immediately.
  - Complying with the Terms of Service, Acceptable Use Policies, and pricing rules of your chosen API provider.

---

## 3. Age Eligibility
- **EU / EEA / UK Users:** You must be **at least 16 years old** (or the minimum digital consent age permitted under applicable local law with verifiable parental/guardian consent) to use DIM Dictation.
- **All Other Regions (International):** You must be **at least 13 years old** (or the minimum age required under applicable local law, with parent or legal guardian consent and supervision where required for minors).
- You must also meet the minimum age and eligibility requirements of your chosen third-party API provider (Google Gemini, Groq, or OpenAI).

---

## 4. Plain-Language Permissions & International Legal Responsibilities
DIM Dictation supports English, multilingual, and mixed-language dictation worldwide. Permissions and legal responsibilities apply globally as follows:
- **Microphone (`RECORD_AUDIO`):** Your microphone is activated **only** when you explicitly start dictation (via the Floating Mic, Voice Keyboard, or in-app mic test) and stops as soon as dictation ends or is cancelled.
- **Accessibility Service (`BIND_ACCESSIBILITY_SERVICE`):** Used strictly to detect when a **non-password** text input box is focused, show the floating mic bubble, and insert your dictated text at your cursor (`ACTION_SET_TEXT` first; if paste fallback is required, local clipboard paste uses `EXTRA_IS_SENSITIVE` while restoring or clearing prior clipboard contents). Password inputs (`isPassword == true`) are strictly ignored, and arbitrary screen contents are never logged, saved, or uploaded.
- **Display Over Other Apps (`SYSTEM_ALERT_WINDOW`):** Strictly optional fallback only if you want a floating bubble without Accessibility enabled.
- **Direct BYOK Internet Transmission:** Your audio and optional custom vocabulary prompts travel directly from your phone over encrypted HTTPS/WSS using your own internet connection and your own API key to Google Gemini, Groq, or OpenAI—never to `MRM-24`.
- **Compliance with Applicable National & International Laws:** You must use DIM Dictation lawfully and responsibly in compliance with all applicable laws in your country or jurisdiction, including:
  - Obtaining **lawful consent before recording or transcribing any third party's voice or private conversation**, respecting personal voice and privacy rights.
  - Complying with applicable **telecommunications, electronic communications, cyber security, and data protection laws** in your jurisdiction.
  - Refraining from unauthorized surveillance, covert eavesdropping, harassment, fraud, impersonation, or unlawful interception.
- **Third-Party App Rules:** You are solely responsible for complying with the terms of service of any messaging, financial/mobile banking, workplace, examination, or gaming app in which you use dictation or screen overlays.

---

## 5. Anti-Cheat & Competitive Gaming Overlay Risk Warning
- Competitive online mobile games—including but not limited to **PUBG Mobile**, **BGMI**, **Call of Duty Mobile (CODM)**, and **Free Fire**—deploy automated anti-cheat systems that may flag floating screen overlays (`TYPE_ACCESSIBILITY_OVERLAY` or `SYSTEM_ALERT_WINDOW`) or active Accessibility services regardless of benign intent.
- **Required Safeguard Before Gaming:** Before launching any competitive game, open **Settings -> Floating Mic Bubble -> Per-App Overlay Filter -> Exclude All Detected Games** (or switch to **Only Selected Apps** allowlist mode), and/or disable the Floating Mic Bubble.
- **Zero Liability for Account Penalties:** The creator (`MRM-24`) is not liable for any warnings, temporary suspensions, or permanent bans issued by third-party games, apps, or platforms.

---

## 6. Android 13+ Sideload Restricted Settings
- Android 13+ and compatible OEM systems automatically mark APKs installed outside Google Play as "Restricted" for Accessibility and Overlay permissions by default.
- Unlocking those permissions requires explicit user confirmation in Android **App Info -> three-dot menu -> Allow restricted settings**. This is a standard Android OS safeguard applied to sideloaded open-source software.

---

## 7. Disclaimer of Warranties ("AS IS")
TO THE MAXIMUM EXTENT PERMITTED BY APPLICABLE LAW (AND CONSISTENT WITH GNU GPL V3.0 SECTION 15), DIM DICTATION IS PROVIDED **"AS IS"** AND **"AS AVAILABLE"**, WITHOUT WARRANTY OF ANY KIND, EXPRESS, IMPLIED, OR STATUTORY, INCLUDING WITHOUT LIMITATION ANY IMPLIED WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE, TITLE, NON-INFRINGEMENT, UNINTERRUPTED OPERATION, OR ACCURACY.
- AI speech-to-text transcription and cleanup can mishear, omit, or alter words (especially across mixed languages, accents, or noisy environments). **You are solely responsible for reviewing and verifying all dictated text before sending, saving, or acting on it**—especially in medical, legal, financial, or safety-critical contexts.

---

## 8. Maximum Limitation of Liability
DIM Dictation is free, personal, open-source software distributed at zero cost by an individual developer (`MRM-24`). TO THE MAXIMUM EXTENT PERMITTED BY APPLICABLE LAW (CONSISTENT WITH GNU GPL V3.0 SECTIONS 16 AND 17):
- IN NO EVENT SHALL `MRM-24` OR ANY CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, PUNITIVE, OR CONSEQUENTIAL DAMAGES WHATSOEVER—INCLUDING LOSS OF DATA, CORRUPTED OR INACCURATE TRANSCRIPTS, THIRD-PARTY API CHARGES OR QUOTA EXHAUSTION, COMPROMISED API KEYS, DEVICE MALFUNCTION, OR THIRD-PARTY APP/GAME ACCOUNT BANS OR SUSPENSIONS—ARISING OUT OF OR RELATING TO THE USE OR INABILITY TO USE THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGES.
- WHERE APPLICABLE CONSUMER OR STATUTORY LAW (SUCH AS MANDATORY CONSUMER PROVISIONS IN THE EU/EEA/UK OR YOUR JURISDICTION) DOES NOT PERMIT COMPLETE EXCLUSION OF CERTAIN LIABILITIES, LIABILITY IS LIMITED TO THE MINIMUM EXTENT PERMITTED BY LAW (AND IN NO EVENT EXCEEDING ZERO FEES PAID TO THE DEVELOPER, OR THE MINIMUM STATUTORY AMOUNT).

---

## 9. Indemnification
To the fullest extent permitted by applicable law, you agree to indemnify, defend, and hold harmless `MRM-24` and project contributors from and against any third-party claims, demands, damages, losses, liabilities, fines, and reasonable legal expenses arising out of or relating to: (a) your misuse of DIM Dictation; (b) unauthorized or unlawful recording of any person without lawful consent; (c) your violation of third-party app, game, or API provider terms of service; or (d) your breach of these Terms or applicable law.

---

## 10. Severability, No Waiver & Updates
- **Severability:** If any provision of these Terms is determined by a court of competent jurisdiction to be invalid, illegal, or unenforceable, that provision shall be enforced to the maximum extent permissible and the remaining provisions shall remain in full force and effect.
- **No Waiver:** Any failure by `MRM-24` to enforce any right or provision of these Terms shall not constitute a waiver of that right or provision.
- **Updates:** Future releases of DIM Dictation may update these Terms or the Privacy Policy and increment the internal consent version (`CURRENT_TERMS_VERSION`), requiring renewed review and acknowledgment in the app before continued use.
