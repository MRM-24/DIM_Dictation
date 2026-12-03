package com.geminidictation.android.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.ContextCompat
import com.geminidictation.android.audio.AudioDsp
import com.geminidictation.android.audio.MicStreamRecorder
import com.geminidictation.android.data.ContextToneMode
import com.geminidictation.android.data.DictationProvider
import com.geminidictation.android.data.DictationSettings
import com.geminidictation.android.data.HistoryRepository
import com.geminidictation.android.data.RetentionPruner
import com.geminidictation.android.data.SettingsStore
import com.geminidictation.android.gemini.GeminiLiveClient
import com.geminidictation.android.gemini.GeminiLiveException
import com.geminidictation.android.gemini.GeminiProtocol
import com.geminidictation.android.gemini.LiveSessionHandle
import com.geminidictation.android.gemini.ToneFormatterClient
import com.geminidictation.android.gemini.WhisperRestClient
import com.geminidictation.android.security.SecurityGuards
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

enum class DictationPhase {
  IDLE,
  LISTENING,
  MUTED,
  FINALIZING,
  REVIEW,
  ERROR,
}

data class DictationUiState(
  val phase: DictationPhase = DictationPhase.IDLE,
  val liveCaption: String = "",
  val reviewText: String = "",
  val audioLevel: Float = 0f,
  val statusMessage: String = "",
)

class DictationCoordinator(
  private val context: Context,
  private val settingsStore: SettingsStore,
  private val historyRepository: HistoryRepository,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val liveClient = GeminiLiveClient()
  private val whisperClient = WhisperRestClient(liveClient.sharedHttpClient)
  private val toneFormatter = ToneFormatterClient(liveClient.sharedHttpClient)

  private val _state = MutableStateFlow(DictationUiState())
  val state: StateFlow<DictationUiState> = _state.asStateFlow()

  private var recorder: MicStreamRecorder? = null
  private var liveHandle: LiveSessionHandle? = null
  private var activeSettings: DictationSettings = settingsStore.settings.value
  private var startedAtMillis: Long = 0L
  private var pendingDurationMs: Long = 0L
  private var reviewBeforeDeliver: Boolean = false
  private var skipHistory: Boolean = false
  private var shouldSaveHistoryCheck: () -> Boolean = { true }
  private var pendingOriginalRawText: String? = null
  private var onDeliverCallback: ((String) -> Unit)? = null

  private val stopping = AtomicBoolean(false)
  private var hadSpeechEnergy = false
  private var lastSpeechMillis = 0L

  suspend fun reformatText(text: String, targetTone: ContextToneMode): String {
    val clean = toneFormatter.formatText(text, targetTone, settingsStore.settings.value)
    return clean.trim()
  }

  fun start(
    reviewBeforeDeliver: Boolean = false,
    skipHistory: Boolean = false,
    shouldSaveHistory: () -> Boolean = { true },
    onDeliver: (String) -> Unit,
  ) {
    val cur = _state.value.phase
    if (cur == DictationPhase.LISTENING ||
      cur == DictationPhase.MUTED ||
      cur == DictationPhase.FINALIZING
    ) {
      return
    }

    val settings = settingsStore.settings.value
    if (settings.activeApiKey().isBlank()) {
      _state.value =
        DictationUiState(
          phase = DictationPhase.ERROR,
          statusMessage = "Set your ${settings.provider.shortLabel} API key in Settings first.",
        )
      return
    }
    if (
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) !=
        PackageManager.PERMISSION_GRANTED
    ) {
      _state.value =
        DictationUiState(
          phase = DictationPhase.ERROR,
          statusMessage = "Microphone permission is required.",
        )
      return
    }

    stopping.set(false)
    activeSettings = settings
    this.reviewBeforeDeliver = reviewBeforeDeliver
    this.skipHistory = skipHistory
    this.shouldSaveHistoryCheck = shouldSaveHistory
    pendingOriginalRawText = null
    onDeliverCallback = onDeliver
    startedAtMillis = System.currentTimeMillis()
    pendingDurationMs = 0L
    hadSpeechEnergy = false
    lastSpeechMillis = startedAtMillis

    val useGeminiLive =
      settings.provider == DictationProvider.GEMINI && settings.liveStreaming
    val session =
      if (useGeminiLive) {
        liveClient.startLiveSession(settings) { interim ->
          if (_state.value.phase == DictationPhase.LISTENING ||
            _state.value.phase == DictationPhase.MUTED
          ) {
            _state.value = _state.value.copy(liveCaption = interim)
          }
        }
      } else {
        null
      }
    liveHandle = session

    val mic =
      MicStreamRecorder(
        sampleRate = 16000,
        micBoost = settings.micBoost,
        targetRms = settings.targetRms,
        maxGain = settings.maxGain,
      )
    recorder = mic

    _state.value =
      DictationUiState(
        phase = DictationPhase.LISTENING,
        liveCaption = "",
        reviewText = "",
        audioLevel = 0f,
        statusMessage = "Listening (${settings.provider.shortLabel})...",
      )
    vibrateTick(settings)

    val autoStopMs = settings.silenceAutoStop.millis
    mic.start(
      onBoostedPcmChunk = { pcmBytes -> session?.pushAudio(pcmBytes) },
      onAudioLevel = { level ->
        val p = _state.value.phase
        if (p == DictationPhase.LISTENING) {
          _state.value = _state.value.copy(audioLevel = level)
        }
      },
      onRawChunk = { _, rms ->
        val now = System.currentTimeMillis()
        if (rms >= 0.001) {
          hadSpeechEnergy = true
          lastSpeechMillis = now
        } else if (autoStopMs > 0L && hadSpeechEnergy && now - lastSpeechMillis >= autoStopMs) {
          scope.launch { finishAndDeliver() }
        }
      },
      onError = { err ->
        scope.launch {
          session?.cancel()
          mic.stopAndCollectRaw()
          _state.value =
            DictationUiState(
              phase = DictationPhase.ERROR,
              statusMessage = err.message ?: "Microphone error",
            )
        }
      },
    )
  }

  fun toggleMute() {
    val mic = recorder ?: return
    val nextMute = !mic.isMuted
    mic.isMuted = nextMute
    _state.value =
      _state.value.copy(
        phase = if (nextMute) DictationPhase.MUTED else DictationPhase.LISTENING,
        audioLevel = if (nextMute) 0f else _state.value.audioLevel,
        statusMessage =
          if (nextMute) "Muted"
          else "Listening (${activeSettings.provider.shortLabel})...",
      )
  }

  fun finishAndDeliver() {
    if (!stopping.compareAndSet(false, true)) return
    val mic = recorder ?: run {
      stopping.set(false)
      return
    }
    val session = liveHandle
    val deliver = onDeliverCallback
    val settings = activeSettings
    val holdForReview = reviewBeforeDeliver

    _state.value =
      _state.value.copy(
        phase = DictationPhase.FINALIZING,
        audioLevel = 0f,
        statusMessage = "Finalizing...",
      )

    scope.launch {
      try {
        val rawSamples = withContext(Dispatchers.IO) { mic.stopAndCollectRaw() }
        val durationMs = (rawSamples.size * 1000L) / 16000L
        val activeRms = AudioDsp.computeActiveRms(rawSamples, 1600)
        val hasLiveText = session?.hasTranscript == true

        if (durationMs < 250L || (activeRms < 0.0005 && !hasLiveText)) {
          session?.cancel()
          onDeliverCallback = null
          _state.value =
            DictationUiState(
              phase = DictationPhase.IDLE,
              statusMessage = if (durationMs < 250L) "Tap mic and speak" else "No speech detected",
            )
          return@launch
        }

        val rawText =
          when (settings.provider) {
            DictationProvider.GEMINI -> {
              var liveOut = ""
              var usedLive = false
              if (session != null) {
                try {
                  liveOut = session.finish(10_000L)
                  usedLive = true
                } catch (_: GeminiLiveException) {
                  if (!settings.batchFallbackEnabled) {
                    throw GeminiLiveException("Live transcription failed")
                  }
                }
              }
              if (usedLive) liveOut else liveClient.transcribeBatch(rawSamples, settings, 16000)
            }
            DictationProvider.GROQ, DictationProvider.OPENAI -> {
              whisperClient.transcribe(rawSamples, settings, 16000)
            }
          }

        val cleanBaseText =
          GeminiProtocol.cleanTranscript(
            rawText,
            autoCapitalize = settings.autoCapitalize,
            trailingSpace = false,
          )

        var formattedText = cleanBaseText
        var originalRaw: String? = null
        if (cleanBaseText.isNotBlank() && settings.toneMode != ContextToneMode.CLEAN) {
          _state.value =
            _state.value.copy(statusMessage = "Formatting (${settings.toneMode.shortLabel})...")
          val formatted =
            runCatching {
              toneFormatter.formatText(cleanBaseText, settings.toneMode, settings)
            }.getOrNull()?.trim()
          if (!formatted.isNullOrEmpty()) {
            originalRaw = cleanBaseText
            formattedText = formatted
          }
        }

        val finalText =
          if (formattedText.isNotBlank() && settings.trailingSpace && !formattedText.endsWith(" ")) {
            "$formattedText "
          } else {
            formattedText
          }

        if (finalText.isNotBlank()) {
          if (holdForReview) {
            pendingDurationMs = durationMs
            pendingOriginalRawText = originalRaw
            vibrateTick(settings)
            val words = RetentionPruner.countWords(finalText)
            _state.value =
              DictationUiState(
                phase = DictationPhase.REVIEW,
                liveCaption = finalText,
                reviewText = finalText,
                statusMessage = "$words words • Scroll to review, tap ✓ to insert",
              )
          } else {
            val allowSave = !skipHistory && shouldSaveHistoryCheck()
            if (allowSave) {
              withContext(Dispatchers.IO) {
                historyRepository.recordDictation(
                  text = finalText,
                  durationMs = durationMs,
                  mode = settings.transcriptionMode,
                  policy = settings.retentionPolicy,
                  toneMode = settings.toneMode,
                  originalRawText = originalRaw,
                )
              }
            }
            vibrateTick(settings)
            deliver?.invoke(finalText)
            onDeliverCallback = null
            _state.value = DictationUiState(phase = DictationPhase.IDLE)
          }
        } else {
          onDeliverCallback = null
          _state.value =
            DictationUiState(
              phase = DictationPhase.IDLE,
              statusMessage = "No speech transcribed",
            )
        }
      } catch (t: Throwable) {
        session?.cancel()
        onDeliverCallback = null
        _state.value =
          DictationUiState(
            phase = DictationPhase.ERROR,
            statusMessage = SecurityGuards.sanitizeErrorMessage(t.message, "Transcription failed"),
          )
      } finally {
        recorder = null
        liveHandle = null
        stopping.set(false)
      }
    }
  }

  fun commitReview() {
    val st = _state.value
    if (st.phase != DictationPhase.REVIEW) return
    val finalText = st.reviewText
    val deliver = onDeliverCallback
    val durationMs = pendingDurationMs
    val originalRaw = pendingOriginalRawText
    val settings = activeSettings
    val allowSave = !skipHistory && shouldSaveHistoryCheck()

    onDeliverCallback = null
    pendingOriginalRawText = null
    _state.value = DictationUiState(phase = DictationPhase.IDLE)

    if (finalText.isNotBlank()) {
      if (allowSave) {
        scope.launch(Dispatchers.IO) {
          historyRepository.recordDictation(
            text = finalText,
            durationMs = durationMs,
            mode = settings.transcriptionMode,
            policy = settings.retentionPolicy,
            toneMode = settings.toneMode,
            originalRawText = originalRaw,
          )
        }
      }
      vibrateTick(settings)
      deliver?.invoke(finalText)
    }
  }

  fun discardReview() {
    onDeliverCallback = null
    _state.value = DictationUiState(phase = DictationPhase.IDLE)
  }

  fun cancel() {
    stopping.set(true)
    val session = liveHandle
    val mic = recorder
    liveHandle = null
    recorder = null
    onDeliverCallback = null
    session?.cancel()
    scope.launch(Dispatchers.IO) { mic?.stopAndCollectRaw() }
    _state.value = DictationUiState(phase = DictationPhase.IDLE)
    stopping.set(false)
  }

  fun clearError() {
    if (_state.value.phase == DictationPhase.ERROR || _state.value.statusMessage.isNotEmpty()) {
      _state.value = DictationUiState(phase = DictationPhase.IDLE)
    }
  }

  private fun vibrateTick(settings: DictationSettings) {
    if (!settings.hapticFeedback) return
    runCatching {
      val vibrator =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
          vm?.defaultVibrator
        } else {
          @Suppress("DEPRECATION")
          context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
      vibrator?.vibrate(VibrationEffect.createOneShot(22, VibrationEffect.DEFAULT_AMPLITUDE))
    }
  }
}
