package com.geminidictation.android.ui.main

import android.Manifest
import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.geminidictation.android.data.AppFilterMode
import com.geminidictation.android.data.ContextToneMode
import com.geminidictation.android.data.DictationEntry
import com.geminidictation.android.data.DictationProvider
import com.geminidictation.android.data.DictationSettings
import com.geminidictation.android.data.GroqWhisperModel
import com.geminidictation.android.data.InstalledAppItem
import com.geminidictation.android.data.InstalledAppsLoader
import com.geminidictation.android.data.LanguagePreset
import com.geminidictation.android.data.OverlayTriggerMode
import com.geminidictation.android.data.RetentionPolicy
import com.geminidictation.android.data.SilenceAutoStop
import com.geminidictation.android.data.TranscriptionMode
import com.geminidictation.android.security.SecurityGuards
import com.geminidictation.android.service.DictationCoordinator
import com.geminidictation.android.service.DictationPhase
import com.geminidictation.android.service.DictationUiState
import com.geminidictation.android.service.ServiceBridge
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PermissionSnapshot(
  val micGranted: Boolean = false,
  val overlayGranted: Boolean = false,
  val accessibilityEnabled: Boolean = false,
  val batteryUnrestricted: Boolean = false,
  val imeEnabled: Boolean = false,
)

class MainScreenViewModel(application: Application) : AndroidViewModel(application) {
  private val appCtx = application.applicationContext
  private val settingsStore = ServiceBridge.getSettingsStore(appCtx)
  private val historyRepo = ServiceBridge.getHistoryRepository(appCtx)
  private val testCoordinator = DictationCoordinator(appCtx, settingsStore, historyRepo)

  val settings: StateFlow<DictationSettings> = settingsStore.settings
  val history: StateFlow<List<DictationEntry>> = historyRepo.entries
  val accessibilityConnected: StateFlow<Boolean> = ServiceBridge.accessibilityConnected
  val overlayDiagnostics: StateFlow<List<String>> = ServiceBridge.diagnostics
  val testState: StateFlow<DictationUiState> = testCoordinator.state

  private val _permissions = MutableStateFlow(PermissionSnapshot())
  val permissions: StateFlow<PermissionSnapshot> = _permissions.asStateFlow()

  private val _testOutput = MutableStateFlow("")
  val testOutput: StateFlow<String> = _testOutput.asStateFlow()

  private val _installedApps = MutableStateFlow<List<InstalledAppItem>>(emptyList())
  val installedApps: StateFlow<List<InstalledAppItem>> = _installedApps.asStateFlow()

  private val _loadingApps = MutableStateFlow(false)
  val loadingApps: StateFlow<Boolean> = _loadingApps.asStateFlow()

  private val _reformattingId = MutableStateFlow<Long?>(null)
  val reformattingId: StateFlow<Long?> = _reformattingId.asStateFlow()

  init {
    refreshPermissions()
  }

  fun refreshPermissions() {
    val mic =
      ContextCompat.checkSelfPermission(appCtx, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED
    val overlay = Settings.canDrawOverlays(appCtx)
    val a11y = ServiceBridge.isAccessibilityEnabledInSystem(appCtx)
    val pm = appCtx.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val batteryUnrestricted = pm?.isIgnoringBatteryOptimizations(appCtx.packageName) == true
    val ime = ServiceBridge.isImeEnabled(appCtx)
    _permissions.value =
      PermissionSnapshot(
        micGranted = mic,
        overlayGranted = overlay,
        accessibilityEnabled = a11y,
        batteryUnrestricted = batteryUnrestricted,
        imeEnabled = ime,
      )
    ServiceBridge.syncOverlayServiceFromForeground(appCtx)
  }

  fun saveApiKey(rawKey: String, provider: DictationProvider = DictationProvider.GEMINI) {
    settingsStore.updateApiKey(rawKey, provider)
  }

  fun setProvider(provider: DictationProvider) {
    settingsStore.update { it.copy(provider = provider) }
  }

  fun setGroqModel(model: GroqWhisperModel) {
    settingsStore.update { it.copy(groqModel = model) }
  }

  fun setGroqAiCleanup(enabled: Boolean) {
    settingsStore.update { it.copy(groqAiCleanup = enabled) }
  }

  fun setLiveStreaming(enabled: Boolean) {
    settingsStore.update { it.copy(liveStreaming = enabled) }
  }

  fun setBatchFallback(enabled: Boolean) {
    settingsStore.update { it.copy(batchFallbackEnabled = enabled) }
  }

  fun setTranscriptionMode(mode: TranscriptionMode) {
    settingsStore.update { it.copy(transcriptionMode = mode) }
  }

  fun setToneMode(toneMode: ContextToneMode) {
    settingsStore.update { it.copy(toneMode = toneMode) }
  }

  fun reformatHistoryEntry(
    entry: DictationEntry,
    targetTone: ContextToneMode,
    onFeedback: (String) -> Unit,
  ) {
    if (_reformattingId.value != null) return
    val sourceRaw = entry.originalText?.takeIf { it.isNotBlank() } ?: entry.text
    _reformattingId.value = entry.id
    viewModelScope.launch {
      try {
        val reformatted = testCoordinator.reformatText(sourceRaw, targetTone)
        if (reformatted.isBlank()) {
          onFeedback("Reformat returned empty output")
        } else {
          historyRepo.applyReformattedVariant(entry.id, reformatted, targetTone)
          onFeedback("Reformatted as ${targetTone.label}")
        }
      } catch (t: Throwable) {
        onFeedback(SecurityGuards.sanitizeErrorMessage(t.message, "Reformat failed"))
      } finally {
        _reformattingId.value = null
      }
    }
  }

  fun undoHistoryReformat(id: Long) {
    historyRepo.undoReformat(id)
  }

  fun setLanguagePreset(preset: LanguagePreset) {
    settingsStore.update { it.copy(languagePreset = preset) }
  }

  fun setAutoCapitalize(enabled: Boolean) {
    settingsStore.update { it.copy(autoCapitalize = enabled) }
  }

  fun setTrailingSpace(enabled: Boolean) {
    settingsStore.update { it.copy(trailingSpace = enabled) }
  }

  fun setMicBoost(enabled: Boolean) {
    settingsStore.update { it.copy(micBoost = enabled) }
  }

  fun setHapticFeedback(enabled: Boolean) {
    settingsStore.update { it.copy(hapticFeedback = enabled) }
  }

  fun setOverlayTriggerMode(mode: OverlayTriggerMode) {
    settingsStore.update { it.copy(overlayTriggerMode = mode) }
    ServiceBridge.syncOverlayServiceFromForeground(appCtx)
  }

  fun setFloatingMicEnabled(enabled: Boolean) {
    settingsStore.update { it.copy(floatingMicEnabled = enabled) }
    ServiceBridge.syncOverlayServiceFromForeground(appCtx)
  }

  fun setFloatingMicSizeDp(sizeDp: Int) {
    settingsStore.update { it.copy(floatingMicSizeDp = sizeDp.coerceIn(38, 72)) }
  }

  fun setFloatingMicOpacity(opacity: Float) {
    settingsStore.update { it.copy(floatingMicOpacity = opacity.coerceIn(0.3f, 1.0f)) }
  }

  fun setSilenceAutoStop(stop: SilenceAutoStop) {
    settingsStore.update { it.copy(silenceAutoStop = stop) }
  }

  fun setKeyboardReviewBeforeInsert(enabled: Boolean) {
    settingsStore.update { it.copy(keyboardReviewBeforeInsert = enabled) }
  }

  fun setRetentionPolicy(policy: RetentionPolicy) {
    settingsStore.update { it.copy(retentionPolicy = policy) }
    historyRepo.pruneExpired(policy)
  }

  fun loadInstalledApps(force: Boolean = false) {
    if (_loadingApps.value || (!force && _installedApps.value.isNotEmpty())) return
    _loadingApps.value = true
    viewModelScope.launch {
      try {
        _installedApps.value = InstalledAppsLoader.loadLaunchableApps(appCtx)
      } finally {
        _loadingApps.value = false
      }
    }
  }

  fun setAppFilterMode(mode: AppFilterMode) {
    settingsStore.update { it.copy(appFilterMode = mode) }
    ServiceBridge.syncOverlayServiceFromForeground(appCtx)
  }

  fun toggleAppInFilter(packageName: String) {
    settingsStore.update { st ->
      if (st.appFilterMode == AppFilterMode.ALL_EXCEPT_EXCLUDED) {
        val next =
          if (packageName in st.excludedApps) st.excludedApps - packageName
          else st.excludedApps + packageName
        st.copy(excludedApps = next)
      } else {
        val next =
          if (packageName in st.allowedApps) st.allowedApps - packageName
          else st.allowedApps + packageName
        st.copy(allowedApps = next)
      }
    }
    ServiceBridge.syncOverlayServiceFromForeground(appCtx)
  }

  fun excludeAllDetectedGames() {
    val gamePkgs = _installedApps.value.filter { it.isGame }.map { it.packageName }.toSet()
    if (gamePkgs.isEmpty()) return
    settingsStore.update { st ->
      st.copy(
        appFilterMode = AppFilterMode.ALL_EXCEPT_EXCLUDED,
        excludedApps = st.excludedApps + gamePkgs,
      )
    }
    ServiceBridge.syncOverlayServiceFromForeground(appCtx)
  }

  fun clearSelectedAppsForCurrentMode() {
    settingsStore.update { st ->
      if (st.appFilterMode == AppFilterMode.ALL_EXCEPT_EXCLUDED) {
        st.copy(excludedApps = emptySet())
      } else {
        st.copy(allowedApps = emptySet())
      }
    }
    ServiceBridge.syncOverlayServiceFromForeground(appCtx)
  }

  fun acceptTerms() {
    settingsStore.update {
      it.copy(acceptedTermsVersion = DictationSettings.CURRENT_TERMS_VERSION)
    }
  }

  fun addVocabularyTerm(term: String) {
    val clean = term.trim()
    if (clean.isEmpty()) return
    settingsStore.update { st ->
      st.copy(customVocabulary = (listOf(clean) + st.customVocabulary).distinct().take(1000))
    }
  }

  fun removeVocabularyTerm(term: String) {
    settingsStore.update { st ->
      st.copy(customVocabulary = st.customVocabulary.filterNot { it == term })
    }
  }

  fun deleteHistoryEntry(id: Long) {
    historyRepo.deleteEntry(id)
  }

  fun clearAllHistory() {
    historyRepo.clearAll()
  }

  fun copyToClipboard(text: String) {
    val cb = appCtx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cb.setPrimaryClip(ClipData.newPlainText("dim_dictation", text))
  }

  fun toggleInAppTest() {
    val phase = testCoordinator.state.value.phase
    if (phase == DictationPhase.LISTENING || phase == DictationPhase.MUTED) {
      testCoordinator.finishAndDeliver()
    } else {
      testCoordinator.start { delivered ->
        _testOutput.value =
          if (_testOutput.value.isBlank()) delivered else "${_testOutput.value}$delivered"
      }
    }
  }

  fun toggleInAppTestMute() {
    testCoordinator.toggleMute()
  }

  fun cancelInAppTest() {
    testCoordinator.cancel()
  }

  fun clearTestOutput() {
    _testOutput.value = ""
  }

  override fun onCleared() {
    testCoordinator.cancel()
    super.onCleared()
  }
}
