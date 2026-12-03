package com.geminidictation.android.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun TermsConsentScreen(
  onAccept: () -> Unit,
  onOpenRestrictedHelp: () -> Unit,
) {
  val scrollState = rememberScrollState()
  var hasScrolledToEnd by rememberSaveable { mutableStateOf(false) }
  var acknowledged by rememberSaveable { mutableStateOf(false) }

  val reachedEnd by remember {
    derivedStateOf {
      scrollState.maxValue == 0 || scrollState.value >= scrollState.maxValue - 24
    }
  }
  LaunchedEffect(reachedEnd) {
    if (reachedEnd) {
      hasScrolledToEnd = true
    }
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    bottomBar = {
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp,
      ) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .navigationBarsPadding(),
        ) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
          LinearProgressIndicator(
            progress = {
              val max = scrollState.maxValue
              when {
                hasScrolledToEnd -> 1f
                max <= 0 || max == Int.MAX_VALUE -> 0f
                else -> (scrollState.value.toFloat() / max.toFloat()).coerceIn(0f, 1f)
              }
            },
            modifier = Modifier.fillMaxWidth().height(3.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
          )
          Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            ScrollStatusIndicator(hasScrolledToEnd = hasScrolledToEnd)

            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable(enabled = hasScrolledToEnd) { acknowledged = !acknowledged }
                  .padding(vertical = 4.dp, horizontal = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Checkbox(
                checked = acknowledged,
                onCheckedChange = { checked ->
                  if (hasScrolledToEnd) acknowledged = checked
                },
                enabled = hasScrolledToEnd,
              )
              Text(
                text =
                  "I acknowledge that I have read, understood, and agree to the Terms & Conditions, Privacy Policy, and GNU GPL v3.0 License.",
                style = MaterialTheme.typography.bodySmall,
                color =
                  MaterialTheme.colorScheme.onSurface.copy(
                    alpha = if (hasScrolledToEnd) 1f else 0.55f,
                  ),
                modifier = Modifier.weight(1f),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedButton(
                onClick = onOpenRestrictedHelp,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f),
              ) {
                Text("Restricted Help")
              }
              Button(
                onClick = onAccept,
                enabled = hasScrolledToEnd && acknowledged,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f),
              ) {
                Text("Proceed")
              }
            }
          }
        }
      }
    },
  ) { padding ->
    Column(
      modifier =
        Modifier.fillMaxSize()
          .padding(padding)
          .padding(horizontal = 18.dp, vertical = 14.dp)
          .verticalScroll(scrollState),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      ConsentHeroHeader()

      LegalSectionCard(
        title = "1. Release v1.0, Open Source License & Attribution",
        body =
          "• DIM Dictation v1.0 is the first public GitHub release by MRM-24 (https://github.com/MRM-24/DIM_Dictation).\n" +
            "• Copyright (c) 2026 MRM-24. Licensed under the GNU General Public License v3.0 (GPL-3.0).\n" +
            "• You are free to audit, build, modify, and share the source code under GPL-3.0. Anyone copying, forking, repackaging, or redistributing this app or code MUST retain copyright notices and attribution to MRM-24, link to the original GitHub repository, document changes, and distribute modifications under GPL-3.0 with Corresponding Source.",
      )

      LegalSectionCard(
        title = "2. Zero Backend, Zero Telemetry & Zero Cookies",
        body =
          "• No Developer Servers: The author (MRM-24) operates no backend servers, no cloud storage, and no user accounts.\n" +
            "• Zero Data Collection: MRM-24 never receives, stores, or accesses your voice recordings, transcripts, usage logs, IP addresses, or personal data.\n" +
            "• Zero Trackers or Cookies: There are no advertising SDKs, analytics trackers, crash-reporting telemetry, or tracking cookies.\n" +
            "• Data Controller Status (EU/EEA/UK GDPR & International): Because MRM-24 collects and stores zero personal data on any server, MRM-24 does not act as a central data controller processing your dictation data.",
      )

      LegalSectionCard(
        title = "3. Direct BYOK Processing, GDPR Rights & Age Eligibility",
        body =
          "• Direct Bring-Your-Own-Key (BYOK): Only when you actively start dictation are audio and optional custom vocabulary/cleanup prompts sent directly from your device over TLS-encrypted HTTPS/WSS (cleartext disabled) to your chosen provider—Google Gemini (generativelanguage.googleapis.com), Groq (api.groq.com), or OpenAI (api.openai.com)—using your own API key.\n" +
            "• External Processor Clarity: Your chosen AI provider is the external processor (or third-party controller) governed strictly by your own API account agreement, DPA, and privacy policy with that provider.\n" +
            "• On-Device Security: API keys are encrypted locally using Android Keystore (AES-256-GCM). FLAG_SECURE blocks screenshots on the API key dialog, internal services are unexported, anti-tapjacking touch filtering is enabled, and cloud/ADB backups are disabled (allowBackup=false).\n" +
            "• Your Rights & Control: You control local retention (Don't Save, 24 Hours, 7 Days, or Forever), can delete individual items or wipe all history (Settings -> Clear All Saved History), clear API keys anytime, revoke system permissions, or uninstall to remove all local data and Keystore keys. Provider-side rights must be exercised directly with Google, Groq, or OpenAI.\n" +
            "• Age Eligibility: You must be 16+ in the EEA/UK (or have verifiable parental consent where allowed by local law) and 13+ elsewhere (with guardian consent where required by local law and provider API terms).",
      )

      LegalSectionCard(
        title = "4. Permissions & International Legal Responsibilities",
        body =
          "• Plain-Language Permissions: Microphone (RECORD_AUDIO) is active strictly while you dictate. Accessibility Service inspects only non-password text fields (isPassword is strictly ignored) to show the floating mic and insert text at your cursor (`ACTION_SET_TEXT` first, with `EXTRA_IS_SENSITIVE` clipboard fallback restoring/clearing prior contents when needed; incognito IME mode skips history/clipboard). Display Over Other Apps is strictly optional.\n" +
            "• Direct Internet Transmission: Audio goes directly over your internet connection to your chosen BYOK provider using your API key—never to MRM-24.\n" +
            "• Compliance with Applicable Laws: Users worldwide must use DIM Dictation lawfully under all applicable national and international laws—including obtaining lawful consent before recording or transcribing another person's voice or private conversation, and complying with applicable telecommunications, cyber security, and data privacy regulations. Never use the app for covert recording, harassment, fraud, or unlawful surveillance.\n" +
            "• Third-Party App Rules: You are solely responsible for following the terms of service of any messaging, banking, workplace, exam, or gaming apps in which you use voice input or overlays.",
      )

      LegalSectionCard(
        title = "5. Anti-Cheat & Competitive Game Overlay Risk Warning",
        body =
          "• Competitive online mobile games—including PUBG Mobile, BGMI, Call of Duty Mobile (CODM), and Free Fire—run anti-cheat engines that may flag floating screen overlays or active Accessibility services regardless of intent.\n" +
            "• Before launching games, open Settings -> Floating Mic Bubble -> Per-App Overlay Filter -> Exclude All Detected Games (or switch to Only Selected Apps allowlist mode), or turn off Floating Mic.\n" +
            "• MRM-24 is not responsible or liable for any third-party game or app warnings, suspensions, or account bans.",
      )

      LegalSectionCard(
        title = "6. Android 13+ Restricted Settings (Sideloaded APKs)",
        body =
          "• Android 13+ and compatible OEM systems mark sideloaded APKs installed outside Google Play as 'Restricted' for Accessibility and Overlay permissions by default.\n" +
            "• This is a standard Android OS security safeguard. Tap 'Restricted Help' below for exact App Info unlock steps, or audit the full source code on GitHub.",
      )

      LegalSectionCard(
        title = "7. Warranty Disclaimer, Liability Limit, BYOK Billing & Severability",
        body =
          "• Open-Source 'AS IS' Disclaimer: Provided 'AS IS' and 'AS AVAILABLE' without express, implied, or statutory warranties (including accuracy of AI transcription). Always review dictated text—especially multilingual, technical, medical, legal, or financial text—before sending.\n" +
            "• Maximum Limitation of Liability: DIM Dictation is free, personal open-source software. To the maximum extent permitted by applicable law, MRM-24 and contributors shall not be liable for any direct, indirect, incidental, special, consequential, or punitive damages, lost data, API charges, compromised keys, or third-party account bans.\n" +
            "• BYOK Billing & Quota Responsibility: You are solely responsible for safeguarding your API keys and paying any API fees, overages, or rate-limit charges from Google, Groq, or OpenAI.\n" +
            "• Indemnification: To the extent permitted by law, you agree to indemnify and hold harmless MRM-24 from claims arising out of unlawful recording, misuse, or violation of third-party rules.\n" +
            "• Severability & Updates: If any clause is held unenforceable, the remaining terms remain in full force. Future updates may increment the terms version and ask for renewed consent.",
      )

      Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Shield,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "End of Terms, Privacy Policy & GNU GPL v3.0 Summary (v1.0)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      Spacer(Modifier.height(6.dp))
    }
  }
}

@Composable
private fun ConsentHeroHeader() {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        shape = RoundedCornerShape(50),
      ) {
        Text(
          text = "DIM Dictation v1.0 • GNU GPL v3.0",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
      }
      Text(
        text = "Terms, Privacy & Safety Consent",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text =
          "Please read the full Terms & Conditions, Privacy Policy, regional responsibilities, and open-source license below before proceeding.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun ScrollStatusIndicator(hasScrolledToEnd: Boolean) {
  val containerColor =
    if (hasScrolledToEnd) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
    } else {
      MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
    }
  val contentColor =
    if (hasScrolledToEnd) {
      MaterialTheme.colorScheme.onPrimaryContainer
    } else {
      MaterialTheme.colorScheme.onSecondaryContainer
    }
  val borderColor =
    if (hasScrolledToEnd) {
      MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
    } else {
      MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    }

  Surface(
    color = containerColor,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, borderColor),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector =
          if (hasScrolledToEnd) Icons.Default.CheckCircle else Icons.Default.ArrowDownward,
        contentDescription = null,
        tint = if (hasScrolledToEnd) MaterialTheme.colorScheme.primary else contentColor,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text =
          if (hasScrolledToEnd) {
            "End of document reached"
          } else {
            "Scroll to the bottom to read everything and unlock acknowledgment"
          },
        style = MaterialTheme.typography.labelMedium,
        color = contentColor,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}

@Composable
fun LegalInfoDialog(onDismiss: () -> Unit) {
  var tab by remember { mutableIntStateOf(0) }
  val contentScroll = rememberScrollState()

  LaunchedEffect(tab) {
    contentScroll.scrollTo(0)
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.86f),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
      tonalElevation = 6.dp,
    ) {
      Column(modifier = Modifier.fillMaxSize().padding(18.dp)) {
        Text(
          text = "Terms, Privacy & License",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = "DIM Dictation v1.0 • MRM-24",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("Terms") })
          FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("Privacy") })
          FilterChip(selected = tab == 2, onClick = { tab = 2 }, label = { Text("License") })
        }
        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

        Column(
          modifier =
            Modifier.weight(1f)
              .fillMaxWidth()
              .verticalScroll(contentScroll)
              .padding(vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          when (tab) {
            0 -> {
              Text(
                "Terms & Conditions (v1.0)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text =
                  "1. Acceptance & Open Source: Using DIM Dictation v1.0 constitutes acceptance of these Terms, the Privacy Policy, and GNU GPL v3.0 (Copyright (c) 2026 MRM-24, https://github.com/MRM-24/DIM_Dictation).\n\n" +
                    "2. BYOK API Billing & Key Responsibility: You provide your own Google Gemini, Groq, or OpenAI API keys. All token/audio charges, quotas, rate limits, and key security are solely your responsibility under your agreement with your chosen provider.\n\n" +
                    "3. International Legal Responsibilities: Users worldwide must obtain lawful consent before recording others, comply with applicable telecommunications, cyber security, and privacy laws in their jurisdiction, and abide by third-party app rules.\n\n" +
                    "4. Anti-Cheat & Game Overlay Risk Warning: Competitive games (PUBG Mobile, BGMI, CODM, Free Fire) may flag overlays or Accessibility services. Exclude all games via Settings -> Per-App Overlay Filter -> Exclude All Detected Games before playing. MRM-24 is not liable for third-party account penalties.\n\n" +
                    "5. Age Eligibility: 16+ in EEA/UK (or parental consent where permitted); 13+ elsewhere (subject to local law and API provider terms).\n\n" +
                    "6. 'AS IS' Warranty Disclaimer, Liability Limit & Indemnification: Provided 'AS IS' without warranty of any kind (always review AI transcription before sending). To the maximum extent permitted by law, MRM-24 is not liable for any damages, and you agree to indemnify MRM-24 for misuse or unlawful recording. Unenforceable clauses are severed without affecting remaining terms.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            1 -> {
              Text(
                "Privacy Policy (v1.0)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text =
                  "• Zero Backend, Zero Telemetry, Zero Cookies: MRM-24 operates no servers, stores no recordings/logs/personal data, runs no analytics or ad SDKs, uses no cookies, and does not act as a central data controller.\n\n" +
                    "• Direct BYOK Processing (GDPR & International): Audio and optional custom vocabulary/prompts are sent directly from your device over TLS-encrypted HTTPS/WSS (cleartextTrafficPermitted=false) only to your chosen provider (generativelanguage.googleapis.com, api.groq.com, or api.openai.com) using your own API key. That provider acts as the external processor under your own API agreement.\n\n" +
                    "• On-Device Security Controls: API keys and saved dictation history are encrypted locally via Android Keystore (AES-256-GCM); FLAG_SECURE blocks screenshots on the API key dialog; internal services are unexported; error messages strip API keys/URLs; anti-tapjacking touch filtering is active; and cloud/ADB backups are disabled (allowBackup=false).\n\n" +
                    "• Accessibility & Microphone Boundaries: Microphone runs only when you start dictation. Accessibility detects only non-password focused text fields (isPassword ignored) to place the floating mic and insert text via ACTION_SET_TEXT first (falling back to EXTRA_IS_SENSITIVE clipboard paste with restore/clear only when needed; incognito IME mode skips history/clipboard), never logging or uploading screen contents.\n\n" +
                    "• Your Rights & Retention Controls: Choose Don't Save, 24 Hours, 7 Days, or Forever retention; delete individual items or clear all history (Settings -> Clear All Saved History); clear API keys anytime; revoke permissions; or uninstall to wipe all local data and Keystore keys.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            else -> {
              Text(
                "GNU General Public License v3.0 (GPL-3.0)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text =
                  "DIM Dictation v1.0 (Public GitHub Release)\n" +
                    "Copyright (c) 2026 MRM-24\n" +
                    "Repository: https://github.com/MRM-24/DIM_Dictation\n\n" +
                    "This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.\n\n" +
                    "Mandatory Attribution & Copyleft:\n" +
                    "• Appropriate copyright notices and attribution crediting MRM-24 and linking to https://github.com/MRM-24/DIM_Dictation must remain intact in all copies, forks, and derivative works.\n" +
                    "• Modified builds must clearly state changes made with dates and must be licensed under GPL-3.0 with full Corresponding Source made available.\n" +
                    "• Distributed 'AS IS' without warranty (GPL-3.0 Sections 15–17).\n\n" +
                    "See the LICENSE and NOTICE files in the GitHub repository for full legal text.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          Button(onClick = onDismiss, shape = RoundedCornerShape(14.dp)) { Text("Close") }
        }
      }
    }
  }
}

@Composable
fun RestrictedSettingsHelpDialog(
  onDismiss: () -> Unit,
  onOpenAppInfo: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(24.dp),
    containerColor = MaterialTheme.colorScheme.surface,
    titleContentColor = MaterialTheme.colorScheme.onSurface,
    textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    title = { Text("Android 13+ Restricted Settings") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text =
            "On Android 13+ and custom OEM builds, APKs installed outside Google Play have Accessibility and Overlay locked under 'Restricted setting' by default — even when open-source and safe.",
          style = MaterialTheme.typography.bodySmall,
        )
        Text(
          text =
            "How to unlock cleanly:\n" +
              "1. Note: 'Overlay Fallback' is OPTIONAL. If you enable Accessibility (or use Voice Keyboard), you do NOT need to grant Display Over Other Apps.\n" +
              "2. Tap 'Open App Info' below.\n" +
              "3. Tap the three-dot menu (⋮) at top-right of App Info.\n" +
              "4. Tap 'Allow restricted settings' and verify with fingerprint/PIN.\n" +
              "5. Return here and enable Accessibility Service.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
          fontWeight = FontWeight.Medium,
        )
      }
    },
    confirmButton = {
      Button(onClick = onOpenAppInfo, shape = RoundedCornerShape(14.dp)) {
        Text("Open App Info")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}

@Composable
private fun LegalSectionCard(title: String, body: String) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = body,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
