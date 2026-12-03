package com.geminidictation.android.ui.main

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.geminidictation.android.data.DictationProvider
import com.geminidictation.android.ui.theme.GlassCard
import com.geminidictation.android.ui.theme.GlassDialogSurface
import com.geminidictation.android.ui.theme.GlassRowContainer
import com.geminidictation.android.ui.theme.StatusPill
import com.geminidictation.android.ui.theme.dimColors

private data class ProviderTutorial(
  val provider: DictationProvider,
  val tabLabel: String,
  val badge: String,
  val isFreeTierAvailable: Boolean,
  val url: String,
  val keyPrefix: String,
  val steps: List<String>,
  val tip: String,
)

private val PROVIDER_TUTORIALS =
  listOf(
    ProviderTutorial(
      provider = DictationProvider.GEMINI,
      tabLabel = "Gemini (Free)",
      badge = "Recommended • Unlimited Live Streaming",
      isFreeTierAvailable = true,
      url = "https://aistudio.google.com/app/apikey",
      keyPrefix = "Starts with AIza...",
      steps =
        listOf(
          "Tap 'Open Official Key Page' below to visit Google AI Studio (aistudio.google.com/app/apikey).",
          "Sign in with any normal Google / Gmail account.",
          "Tap 'Create API key' (choose 'Create API key in new project' if asked).",
          "Copy the generated key (starts with AIza...). Never share it publicly.",
          "Back in DIM Dictation, open Settings → Gemini API Key (or tap the Key chip on Home), paste it, and tap Save.",
        ),
      tip =
        "Keep 'Live Streaming (gemini-3.5-transcribe-live)' enabled in Settings for unlimited free-tier RPM/RPD and lowest latency.",
    ),
    ProviderTutorial(
      provider = DictationProvider.GROQ,
      tabLabel = "Groq (Free)",
      badge = "Ultra-Fast Whisper • Generous Free Tier",
      isFreeTierAvailable = true,
      url = "https://console.groq.com/keys",
      keyPrefix = "Starts with gsk_...",
      steps =
        listOf(
          "Tap 'Open Official Key Page' below to visit GroqCloud Console (console.groq.com/keys).",
          "Sign in with Google, GitHub, or email (no credit card required for the free tier).",
          "Tap 'Create API Key', enter a label like DIM Dictation, and submit.",
          "Copy the key immediately (starts with gsk_...) — Groq only shows it once.",
          "In DIM Dictation Settings, paste it under Groq API Key and switch Speech Provider to Groq Whisper.",
        ),
      tip =
        "Groq Whisper Large v3 Turbo is great for short batch clips; enable 'Groq AI Smart Cleanup' for cleaner punctuation.",
    ),
    ProviderTutorial(
      provider = DictationProvider.OPENAI,
      tabLabel = "OpenAI",
      badge = "Paid API Credits Required",
      isFreeTierAvailable = false,
      url = "https://platform.openai.com/api-keys",
      keyPrefix = "Starts with sk-... / sk-proj-...",
      steps =
        listOf(
          "Tap 'Open Official Key Page' below to open OpenAI Platform (platform.openai.com/api-keys).",
          "Sign in and make sure prepaid API billing credits are added under Billing.",
          "Tap '+ Create new secret key', give it a name, and copy it right away.",
          "In DIM Dictation Settings, paste it under OpenAI API Key and select OpenAI as your provider.",
        ),
      tip =
        "Important: A $20/month ChatGPT Plus subscription does NOT cover OpenAI API usage. For completely free usage, choose Google Gemini or Groq.",
    ),
  )

private enum class FaqActionType {
  NONE,
  API_GUIDE,
  RESTRICTED_GUIDE,
}

private data class FaqItem(
  val question: String,
  val answer: String,
  val category: String,
  val action: FaqActionType = FaqActionType.NONE,
)

private val FAQ_ITEMS =
  listOf(
    FaqItem(
      category = "API Keys",
      question = "How do I get a free API key to start using DIM Dictation?",
      answer =
        "Both Google Gemini (via Google AI Studio) and Groq (via GroqCloud Console) offer free API keys without needing a credit card. Sign in with your Google account at aistudio.google.com/app/apikey, create a key (AIza...), paste it in Setup, and you are ready to dictate.",
      action = FaqActionType.API_GUIDE,
    ),
    FaqItem(
      category = "API Keys",
      question = "Why does Gemini say 'quota / 3 out of 3 RPM' exceeded on batch mode?",
      answer =
        "Google's classic batch transcribe endpoint has a low free-tier RPM limit (e.g., 3 RPM), whereas Gemini Live streaming ('gemini-3.5-transcribe-live') has generous unlimited Live RPM/RPD. Make sure 'Live Streaming' stays turned ON in Settings → Gemini Streaming.",
    ),
    FaqItem(
      category = "Languages",
      question = "Which provider is best for Bangla, Banglish, and English?",
      answer =
        "Google Gemini Live performs best for Bangla (bn-BD), English, and natural mixed Bangla + English speech. Under Settings → Language, choose 'English + Bangla' or 'Bangla (bn-BD)' (or 'Auto-Detect') and add common names/slang to the Dictionary tab.",
    ),
    FaqItem(
      category = "Tone & Formatting",
      question = "How do Context & Tone Modes and Reformat work?",
      answer =
        "Select Clean, Formal Email, Bullet Summary, Casual Chat, or Academic right above Quick Mic Test (or tap the tone chip on DIM Voice Keyboard / Settings). Live dictation keeps your custom vocabulary and code syntax intact and formats automatically. You can also tap Reformat on any saved note card to switch tones anytime—and tap Undo to restore the original transcript.",
    ),
    FaqItem(
      category = "Permissions",
      question = "Why does Android block Accessibility with 'Restricted setting'?",
      answer =
        "Android 13+ (across standard and OEM builds) automatically locks Accessibility for any APK installed outside Google Play until you unlock it once: open Phone Settings → Apps → DIM Dictation → tap the ⋮ menu (top-right) → Allow restricted settings → authenticate → then enable Text-Box Detector.",
      action = FaqActionType.RESTRICTED_GUIDE,
    ),
    FaqItem(
      category = "Permissions",
      question = "Do I need to grant 'Display Over Other Apps' (Overlay Fallback)?",
      answer =
        "No — it is completely optional. When Text-Box Detector (Accessibility) is ON, DIM uses Android's safer accessibility overlay automatically. Granting Overlay Fallback is unnecessary unless your ROM restricts accessibility overlays.",
    ),
    FaqItem(
      category = "Gaming Safety",
      question = "Can the floating egg icon trigger anti-cheat warnings in PUBG, BGMI, or CODM?",
      answer =
        "Competitive games scan for active screen overlays and accessibility windows. Before opening games, go to Settings → Floating Mic Bubble → Per-App Overlay Filter and tap 'Exclude All Detected Games' (or switch to 'Only Selected Apps') so the overlay hides completely inside games.",
    ),
    FaqItem(
      category = "Floating Egg",
      question = "How do I move, resize, change opacity, or hide the floating egg mic?",
      answer =
        "In Settings → Floating Mic Bubble, adjust Mic Bubble Size (38–72 dp) and Opacity (30%–100%). Press and drag the egg anywhere on screen; drag it onto the center ✕ target to dismiss it until the next text box or toggle.",
    ),
    FaqItem(
      category = "Floating Egg",
      question = "Why did the floating egg not appear on a text box?",
      answer =
        "Check five things: (1) Text-Box Detector (Accessibility) is ON, (2) Unrestricted Battery is enabled so Android doesn't sleep the service, (3) you are NOT in an excluded app in Per-App Overlay Filter, (4) the text field is not a password field (passwords are always ignored for security), and (5) you are not already using DIM Voice Keyboard (where the bubble hides intentionally).",
    ),
    FaqItem(
      category = "Keyboard",
      question = "How do I use DIM Voice Keyboard and switch back to Gboard?",
      answer =
        "Enable 'Voice Keyboard' in Quick Setup, then tap Android's keyboard switcher icon in the bottom navigation bar while typing. Tap the center mic to speak with Spotify-style scrolling captions, review or backspace if needed, insert, and tap the keyboard icon to return to Gboard.",
    ),
    FaqItem(
      category = "Privacy & Terms",
      question = "Does the developer collect my voice recordings, transcripts, or API keys?",
      answer =
        "Never. DIM Dictation has zero developer servers, zero analytics, and zero ads. Audio travels directly over TLS (HTTPS/WSS) to the API provider you choose; API keys and local dictation history are encrypted at rest via Android Keystore AES-256-GCM; password and incognito IME fields never dictate or save history.",
    ),
  )

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApiKeyGuideDialog(
  initialProvider: DictationProvider = DictationProvider.GEMINI,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val dim = MaterialTheme.dimColors
  var selectedProvider by rememberSaveable { mutableStateOf(initialProvider) }
  var copiedProvider by remember { mutableStateOf<DictationProvider?>(null) }

  val tutorial =
    remember(selectedProvider) {
      PROVIDER_TUTORIALS.first { it.provider == selectedProvider }
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    GlassDialogSurface(
      modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.86f),
      cornerRadius = 24.dp,
    ) {
      Column(modifier = Modifier.fillMaxSize().padding(18.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier =
              Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(dim.warningContainer)
                .border(1.dp, dim.warningBorder, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Key,
              contentDescription = null,
              tint = dim.accentGold,
              modifier = Modifier.size(18.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "How to Get an API Key",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Step-by-step BYOK setup for new users",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Spacer(Modifier.height(10.dp))

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          PROVIDER_TUTORIALS.forEach { item ->
            FilterChip(
              selected = selectedProvider == item.provider,
              onClick = {
                selectedProvider = item.provider
                copiedProvider = null
              },
              label = { Text(item.tabLabel) },
            )
          }
        }

        Spacer(Modifier.height(6.dp))
        HorizontalDivider(color = dim.cardBorderSubtle)

        Column(
          modifier =
            Modifier.weight(1f)
              .fillMaxWidth()
              .verticalScroll(rememberScrollState())
              .padding(vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            StatusPill(
              text = tutorial.badge,
              accentColor =
                if (tutorial.isFreeTierAvailable) dim.readyGreen else dim.warningAmber,
              containerColor =
                if (tutorial.isFreeTierAvailable) dim.readyContainer else dim.warningContainer,
              borderColor =
                if (tutorial.isFreeTierAvailable) dim.readyBorder else dim.warningBorder,
              showDot = true,
            )
          }

          GlassCard(
            cornerRadius = 16.dp,
            contentPadding = PaddingValues(14.dp),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = "Website: ${tutorial.url}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "Key format: ${tutorial.keyPrefix}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              HorizontalDivider(color = dim.cardBorderSubtle)
              tutorial.steps.forEachIndexed { idx, step ->
                Row(
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  verticalAlignment = Alignment.Top,
                ) {
                  Box(
                    modifier =
                      Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(dim.warningContainer)
                        .border(1.dp, dim.warningBorder, RoundedCornerShape(7.dp)),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = "${idx + 1}",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = dim.accentGold,
                    )
                  }
                  Text(
                    text = step,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                  )
                }
              }
            }
          }

          GlassCard(
            cornerRadius = 16.dp,
            highlighted = true,
            highlightColor = dim.accentGold,
            contentPadding = PaddingValues(12.dp),
          ) {
            Text(
              text = "Tip: ${tutorial.tip}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = {
                val cb =
                  context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cb?.setPrimaryClip(ClipData.newPlainText("api_key_url", tutorial.url))
                copiedProvider = tutorial.provider
              },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(if (copiedProvider == tutorial.provider) "Link Copied!" else "Copy Link")
            }

            Button(
              onClick = {
                runCatching {
                  context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(tutorial.url)),
                  )
                }
              },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1.25f),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text("Open Key Page")
            }
          }

          Text(
            text =
              "Security: Your key is encrypted locally via Android Keystore (AES-256-GCM) and sent only directly to ${tutorial.provider.shortLabel}.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          Button(onClick = onDismiss, shape = RoundedCornerShape(12.dp)) {
            Text("Done")
          }
        }
      }
    }
  }
}

@Composable
fun FaqDialog(
  onDismiss: () -> Unit,
  onOpenApiGuide: (DictationProvider) -> Unit,
  onOpenRestrictedHelp: () -> Unit,
) {
  val dim = MaterialTheme.dimColors
  var query by remember { mutableStateOf("") }
  var expandedIndex by rememberSaveable { mutableIntStateOf(0) }

  val filteredItems =
    remember(query) {
      val q = query.trim().lowercase()
      if (q.isEmpty()) {
        FAQ_ITEMS
      } else {
        FAQ_ITEMS.filter { item ->
          item.question.lowercase().contains(q) ||
            item.answer.lowercase().contains(q) ||
            item.category.lowercase().contains(q)
        }
      }
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    GlassDialogSurface(
      modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.88f),
      cornerRadius = 24.dp,
    ) {
      Column(modifier = Modifier.fillMaxSize().padding(18.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier =
              Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(dim.warningContainer)
                .border(1.dp, dim.warningBorder, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
              contentDescription = null,
              tint = dim.accentGold,
              modifier = Modifier.size(18.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Frequently Asked Questions",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Quick answers for setup, API keys, games & privacy",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          label = { Text("Search FAQ...") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = dim.cardBorderSubtle)

        LazyColumn(
          modifier = Modifier.weight(1f).fillMaxWidth(),
          contentPadding = PaddingValues(vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (filteredItems.isEmpty()) {
            item(key = "faq_empty") {
              Text(
                text = "No matching FAQ found. Try searching 'key', 'restricted', 'PUBG', or 'egg'.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp),
              )
            }
          } else {
            itemsIndexed(filteredItems, key = { _, item -> item.question }) { idx, item ->
              val isExpanded = expandedIndex == idx || query.isNotBlank()
              GlassRowContainer(
                selected = isExpanded,
                onClick = {
                  expandedIndex = if (expandedIndex == idx) -1 else idx
                },
              ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                      Text(
                        text = item.category.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = dim.accentGold,
                        fontWeight = FontWeight.Bold,
                      )
                      Spacer(Modifier.height(2.dp))
                      Text(
                        text = item.question,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                    Icon(
                      imageVector =
                        if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }

                  AnimatedVisibility(visible = isExpanded) {
                    Column(modifier = Modifier.padding(top = 10.dp)) {
                      HorizontalDivider(color = dim.cardBorderSubtle)
                      Spacer(Modifier.height(8.dp))
                      Text(
                        text = item.answer,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      when (item.action) {
                        FaqActionType.API_GUIDE -> {
                          Spacer(Modifier.height(8.dp))
                          OutlinedButton(
                            onClick = {
                              onDismiss()
                              onOpenApiGuide(DictationProvider.GEMINI)
                            },
                            shape = RoundedCornerShape(12.dp),
                          ) {
                            Text("Open Step-by-Step API Key Guide")
                          }
                        }
                        FaqActionType.RESTRICTED_GUIDE -> {
                          Spacer(Modifier.height(8.dp))
                          OutlinedButton(
                            onClick = {
                              onDismiss()
                              onOpenRestrictedHelp()
                            },
                            shape = RoundedCornerShape(12.dp),
                          ) {
                            Text("Open Restricted Settings Guide")
                          }
                        }
                        FaqActionType.NONE -> Unit
                      }
                    }
                  }
                }
              }
            }
          }
        }

        Spacer(Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedButton(
            onClick = {
              onDismiss()
              onOpenApiGuide(DictationProvider.GEMINI)
            },
            shape = RoundedCornerShape(12.dp),
          ) {
            Text("API Key Tutorial")
          }
          Button(onClick = onDismiss, shape = RoundedCornerShape(12.dp)) {
            Text("Close")
          }
        }
      }
    }
  }
}
