package com.geminidictation.android.gemini

import com.geminidictation.android.data.ContextToneMode
import com.geminidictation.android.data.DictationProvider
import com.geminidictation.android.data.DictationSettings
import com.geminidictation.android.security.SecurityGuards
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

object TonePromptBuilder {
  fun buildSystemInstruction(
    toneMode: ContextToneMode,
    customVocabulary: List<String>,
    maxTerms: Int = 1000,
  ): String {
    val modeRule =
      when (toneMode) {
        ContextToneMode.CLEAN ->
          "Clean up grammar, punctuation, and capitalization, remove filler sounds (um, uh, er, like), and apply obvious spoken self-corrections while keeping wording faithful to the speaker."
        ContextToneMode.FORMAL_EMAIL ->
          "Convert the spoken transcript into a polished, formal business email with an appropriate greeting, clear structured paragraphs, and a courteous sign-off. Preserve all facts, names, dates, and requests faithfully without inventing new details."
        ContextToneMode.BULLET_SUMMARY ->
          "Extract the key points from the spoken transcript into concise, scannable bullet points (starting each bullet with '• '). Preserve every concrete detail, action item, name, and number."
        ContextToneMode.CASUAL_CHAT ->
          "Format the spoken transcript in natural, friendly, conversational phrasing suited for messaging apps. Clean filler words and fix punctuation without sounding stiff or robotic."
        ContextToneMode.ACADEMIC ->
          "Rewrite the spoken transcript in clear, structured, formal academic prose with precise phrasing and logical flow while preserving all claims and technical facts accurately."
      }

    val cleanVocab =
      customVocabulary
        .asSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
        .take(maxTerms)
        .toList()

    val sb = StringBuilder()
    sb.append("You are a strict voice-dictation formatter. ")
    sb.append(modeRule)
    sb.append(
      " Preserve programming identifiers, camelCase/snake_case symbols, CLI commands, file paths, URLs, version numbers, and code syntax verbatim. ",
    )
    sb.append(
      "Do NOT answer questions conversationally, do NOT add meta-commentary, and do NOT wrap output in quotation marks or markdown fences. Return ONLY the formatted text.",
    )
    if (cleanVocab.isNotEmpty()) {
      sb.append("\nCustom Vocabulary (prefer these exact spellings/terms when applicable): ")
      sb.append(cleanVocab.joinToString(", "))
      sb.append(".")
    }
    return sb.toString()
  }
}

class ToneFormatterClient(private val http: OkHttpClient) {
  private val json = Json { ignoreUnknownKeys = true }

  suspend fun formatText(
    rawText: String,
    targetTone: ContextToneMode,
    settings: DictationSettings,
  ): String =
    withContext(Dispatchers.IO) {
      val cleanInput = rawText.trim()
      if (cleanInput.isEmpty()) return@withContext ""

      val activeProvider = resolveProvider(settings)
      val apiKey = settings.keyFor(activeProvider)
      if (apiKey.isBlank()) {
        throw IOException("Set an API key in Settings before reformatting.")
      }

      when (activeProvider) {
        DictationProvider.GEMINI -> formatWithGemini(cleanInput, targetTone, settings.customVocabulary, apiKey)
        DictationProvider.GROQ ->
          formatWithChatCompletions(
            endpoint = GROQ_CHAT_URL,
            model = GROQ_REFORMAT_MODEL,
            providerLabel = "Groq",
            rawText = cleanInput,
            toneMode = targetTone,
            customVocabulary = settings.customVocabulary,
            apiKey = apiKey,
          )
        DictationProvider.OPENAI ->
          formatWithChatCompletions(
            endpoint = OPENAI_CHAT_URL,
            model = OPENAI_REFORMAT_MODEL,
            providerLabel = "OpenAI",
            rawText = cleanInput,
            toneMode = targetTone,
            customVocabulary = settings.customVocabulary,
            apiKey = apiKey,
          )
      }
    }

  private fun resolveProvider(settings: DictationSettings): DictationProvider {
    if (settings.activeApiKey().isNotBlank()) return settings.provider
    return settings.configuredProviders().firstOrNull() ?: settings.provider
  }

  private fun formatWithGemini(
    rawText: String,
    toneMode: ContextToneMode,
    customVocabulary: List<String>,
    apiKey: String,
  ): String {
    val systemInstruction = TonePromptBuilder.buildSystemInstruction(toneMode, customVocabulary, maxTerms = 1000)
    val payload =
      buildJsonObject {
        put("model", GEMINI_REFORMAT_MODEL)
        put("store", false)
        put("system_instruction", systemInstruction)
        put("input", "<transcript>\n$rawText\n</transcript>")
        put(
          "generation_config",
          buildJsonObject {
            put("thinking_level", "minimal")
            put("max_output_tokens", 2048)
          },
        )
      }.toString()

    val req =
      Request.Builder()
        .url(GEMINI_INTERACTIONS_URL)
        .addHeader("x-goog-api-key", apiKey)
        .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
        .build()

    var interactionFailure: String? = null
    http.newCall(req).execute().use { resp ->
      val bodyStr = resp.body?.string().orEmpty()
      if (resp.isSuccessful) {
        val out = GeminiProtocol.parseBatchTranscribeResponse(bodyStr).trim()
        if (out.isNotEmpty()) return out
        interactionFailure = "Empty formatting response from Gemini"
      } else {
        if (resp.code == 401 || resp.code == 403) {
          val msg = extractError(bodyStr) ?: bodyStr.take(180)
          throw IOException(SecurityGuards.sanitizeErrorMessage("Gemini HTTP ${resp.code}: $msg"))
        }
        val msg = extractError(bodyStr) ?: bodyStr.take(180)
        interactionFailure = "Gemini HTTP ${resp.code}: $msg"
      }
    }

    // Fallback to classic generateContent in case Interactions returns empty or unsupported status.
    return formatWithGeminiGenerateContent(
      rawText = rawText,
      systemInstruction = systemInstruction,
      apiKey = apiKey,
      priorFailure = interactionFailure,
    )
  }

  private fun formatWithGeminiGenerateContent(
    rawText: String,
    systemInstruction: String,
    apiKey: String,
    priorFailure: String?,
  ): String {
    val payload =
      buildJsonObject {
        put(
          "system_instruction",
          buildJsonObject {
            put(
              "parts",
              buildJsonArray {
                add(buildJsonObject { put("text", systemInstruction) })
              },
            )
          },
        )
        put(
          "contents",
          buildJsonArray {
            add(
              buildJsonObject {
                put("role", "user")
                put(
                  "parts",
                  buildJsonArray {
                    add(buildJsonObject { put("text", "<transcript>\n$rawText\n</transcript>") })
                  },
                )
              },
            )
          },
        )
        put(
          "generationConfig",
          buildJsonObject {
            put("maxOutputTokens", 2048)
          },
        )
      }.toString()

    val fallbackUrl =
      "https://generativelanguage.googleapis.com/v1beta/models/$GEMINI_REFORMAT_MODEL:generateContent"
    val req =
      Request.Builder()
        .url(fallbackUrl)
        .addHeader("x-goog-api-key", apiKey)
        .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
        .build()

    return http.newCall(req).execute().use { resp ->
      val bodyStr = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) {
        val msg = extractError(bodyStr) ?: bodyStr.take(180)
        throw IOException(SecurityGuards.sanitizeErrorMessage("Gemini HTTP ${resp.code}: $msg"))
      }
      val out = GeminiProtocol.parseBatchTranscribeResponse(bodyStr).trim()
      if (out.isEmpty()) {
        throw IOException(
          SecurityGuards.sanitizeErrorMessage(priorFailure, "Empty formatting response from Gemini."),
        )
      }
      out
    }
  }

  private fun formatWithChatCompletions(
    endpoint: String,
    model: String,
    providerLabel: String,
    rawText: String,
    toneMode: ContextToneMode,
    customVocabulary: List<String>,
    apiKey: String,
  ): String {
    val systemInstruction = TonePromptBuilder.buildSystemInstruction(toneMode, customVocabulary, maxTerms = 400)
    val payload =
      buildJsonObject {
        put("model", model)
        put("temperature", 0.2)
        put("max_tokens", 1024)
        put(
          "messages",
          buildJsonArray {
            add(
              buildJsonObject {
                put("role", "system")
                put("content", systemInstruction)
              },
            )
            add(
              buildJsonObject {
                put("role", "user")
                put("content", "<transcript>\n$rawText\n</transcript>")
              },
            )
          },
        )
      }.toString()

    val req =
      Request.Builder()
        .url(endpoint)
        .addHeader("Authorization", "Bearer $apiKey")
        .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
        .build()

    return http.newCall(req).execute().use { resp ->
      val bodyStr = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) {
        val msg = extractError(bodyStr)
        val detail = msg ?: bodyStr.take(180)
        throw IOException(SecurityGuards.sanitizeErrorMessage("$providerLabel HTTP ${resp.code}: $detail"))
      }
      val root = json.parseToJsonElement(bodyStr).jsonObject
      val out =
        root["choices"]
          ?.jsonArray
          ?.firstOrNull()
          ?.jsonObject
          ?.get("message")
          ?.jsonObject
          ?.get("content")
          ?.jsonPrimitive
          ?.contentOrNull
          ?.trim()
          .orEmpty()
      if (out.isEmpty()) throw IOException("Empty formatting response from $providerLabel.")
      out
    }
  }

  private fun extractError(body: String): String? =
    runCatching {
      json.parseToJsonElement(body).jsonObject["error"]
        ?.jsonObject
        ?.get("message")
        ?.jsonPrimitive
        ?.contentOrNull
    }.getOrNull()

  companion object {
    private const val GEMINI_INTERACTIONS_URL = "https://generativelanguage.googleapis.com/v1beta/interactions"
    private const val GEMINI_REFORMAT_MODEL = "gemini-3.5-flash-lite"
    private const val GROQ_CHAT_URL = "https://api.groq.com/openai/v1/chat/completions"
    private const val GROQ_REFORMAT_MODEL = "openai/gpt-oss-20b"
    private const val OPENAI_CHAT_URL = "https://api.openai.com/v1/chat/completions"
    private const val OPENAI_REFORMAT_MODEL = "gpt-4o-mini"
  }
}
