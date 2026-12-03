package com.geminidictation.android.service

import android.accessibilityservice.AccessibilityService
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import android.widget.Toast
import com.geminidictation.android.data.OverlayTriggerMode
import com.geminidictation.android.security.SecurityGuards
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

/**
 * Least-privilege AccessibilityService that:
 * - Hosts the floating mic bubble via TYPE_ACCESSIBILITY_OVERLAY so it survives app closures.
 * - Uses interactive windows + bounded BFS focus lookup + IME bounds checks so Messenger,
 *   Chrome, and custom editors work consistently with Gboard after any number of switches.
 * - Automatically hides while DIM Voice Keyboard is active, and supports drag-to-center close.
 */
class DictationAccessibilityService : AccessibilityService() {
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val mainHandler = Handler(Looper.getMainLooper())
  private var lastEditableRef: WeakReference<AccessibilityNodeInfo>? = null

  private var overlayUi: FloatingOverlayUi? = null
  private var stateJob: Job? = null
  private var settingsJob: Job? = null
  private var currentFocused = false
  private var wasImeOpen = false
  private var dismissedByDrag = false
  private var lastContentCheckUptime = 0L
  private var currentForegroundPkg: String? = null

  private val pendingHideRunnable = Runnable {
    if (!hasExternalImeWindowOpen() && findEditableFocusFromEventOrWindows(null, allowBfs = true) == null) {
      setFocusedState(false, reason = "debounced_hide")
    }
  }

  private val recheckFocusRunnable = Runnable {
    evaluateCurrentFocus(null, scheduleFollowUp = false, allowContentEditable = true)
  }

  override fun onServiceConnected() {
    super.onServiceConnected()
    ServiceBridge.init(this)
    ServiceBridge.attachAccessibility(this)

    val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    val coordinator = ServiceBridge.getCoordinator(this)
    val settingsStore = ServiceBridge.getSettingsStore(this)

    overlayUi =
      FloatingOverlayUi(
        context = this,
        windowManager = wm,
        overlayWindowType = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        onStartTap = { ServiceBridge.requestStartMicDictation(this) },
        onMuteTap = { coordinator.toggleMute() },
        onDoneTap = { coordinator.finishAndDeliver() },
        onCancelTap = { coordinator.cancel() },
        onDismissByDrag = {
          dismissedByDrag = true
          ServiceBridge.recordDiag("overlay_drag_closed")
          Toast.makeText(this, "Floating mic closed", Toast.LENGTH_SHORT).show()
          refreshOverlayVisibility()
        },
      )

    stateJob?.cancel()
    stateJob =
      serviceScope.launch {
        coordinator.state.collectLatest { st ->
          overlayUi?.render(st)
          refreshOverlayVisibility()
        }
      }

    settingsJob?.cancel()
    settingsJob =
      serviceScope.launch {
        settingsStore.settings.collectLatest { st ->
          if (!st.floatingMicEnabled) {
            dismissedByDrag = false
          }
          overlayUi?.applyAppearance(st.floatingMicSizeDp, st.floatingMicOpacity)
          refreshOverlayVisibility()
        }
      }

    refreshOverlayVisibility()
  }

  fun onVoiceImeVisibilityChanged(active: Boolean) {
    mainHandler.post {
      if (active) {
        cancelPendingHide()
        cancelRechecks()
        refreshOverlayVisibility()
      } else {
        dismissedByDrag = false
        evaluateCurrentFocus(null, scheduleFollowUp = true, allowContentEditable = true)
      }
    }
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    if (event == null) return
    val type = event.eventType
    if (
      type != AccessibilityEvent.TYPE_VIEW_FOCUSED &&
        type != AccessibilityEvent.TYPE_VIEW_CLICKED &&
        type != AccessibilityEvent.TYPE_VIEW_TEXT_SELECTION_CHANGED &&
        type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
        type != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
        type != AccessibilityEvent.TYPE_WINDOWS_CHANGED
    ) {
      return
    }

    val pkg = event.packageName?.toString()
    if (pkg == packageName) return

    if (type == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
      val now = SystemClock.uptimeMillis()
      if (now - lastContentCheckUptime < 140L) return
      lastContentCheckUptime = now
    }

    val isExplicitInputEvent =
      type == AccessibilityEvent.TYPE_VIEW_FOCUSED ||
        type == AccessibilityEvent.TYPE_VIEW_CLICKED ||
        type == AccessibilityEvent.TYPE_VIEW_TEXT_SELECTION_CHANGED

    val shouldFollowUp =
      type == AccessibilityEvent.TYPE_VIEW_CLICKED ||
        type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
        type == AccessibilityEvent.TYPE_WINDOWS_CHANGED

    evaluateCurrentFocus(
      event = event,
      scheduleFollowUp = shouldFollowUp,
      allowContentEditable = isExplicitInputEvent || currentFocused,
    )
  }

  private fun evaluateCurrentFocus(
    event: AccessibilityEvent?,
    scheduleFollowUp: Boolean,
    allowContentEditable: Boolean,
  ) {
    updateForegroundAppPackage(event)
    val settings = ServiceBridge.getSettingsStore(this).settings.value
    if (!settings.isOverlayAllowedForPackage(currentForegroundPkg)) {
      cancelPendingHide()
      cancelRechecks()
      if (currentFocused) {
        setFocusedState(false, reason = "app_filtered")
      } else {
        refreshOverlayVisibility()
      }
      return
    }

    // Sync voiceImeActive against actual system IME selection so it can never get stuck true.
    val ourImeDefault = ServiceBridge.isOurImeSelectedAsDefault(this)
    if (!ourImeDefault && ServiceBridge.voiceImeActive.value) {
      ServiceBridge.setVoiceImeActive(false)
    }

    val imeBoundsVisible = hasVisibleImeWindow()
    val ourImeOpen = ourImeDefault && (ServiceBridge.voiceImeActive.value || imeBoundsVisible)
    if (ourImeOpen) {
      cancelPendingHide()
      cancelRechecks()
      wasImeOpen = true
      refreshOverlayVisibility()
      return
    }

    val imeOpen = imeBoundsVisible
    val passwordFocused = isPasswordFieldFocused()

    // If an external keyboard (Gboard) just closed on a window event, hide promptly.
    val isWindowTransition =
      event == null ||
        event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED ||
        event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
    if (wasImeOpen && !imeOpen && isWindowTransition) {
      wasImeOpen = false
      cancelRechecks()
      if (currentFocused) {
        setFocusedState(false, reason = "ime_closed")
      }
      return
    }
    wasImeOpen = imeOpen

    if (imeOpen && !passwordFocused) {
      cancelPendingHide()
      if (!currentFocused) {
        dismissedByDrag = false
        setFocusedState(true, reason = "ime_open")
      } else {
        refreshOverlayVisibility()
      }
      return
    }

    if (allowContentEditable) {
      val directFocused = findEditableFocusFromEventOrWindows(event, allowBfs = true)
      if (directFocused != null) {
        val prevNode = lastEditableRef?.get()
        if (prevNode != directFocused && !currentFocused) {
          dismissedByDrag = false
        }
        lastEditableRef = WeakReference(directFocused)
        cancelPendingHide()
        if (!currentFocused) {
          setFocusedState(true, reason = "editable_focus")
        } else {
          refreshOverlayVisibility()
        }
        return
      }
    }

    if (scheduleFollowUp && !currentFocused) {
      scheduleRechecks()
    }

    if (currentFocused) {
      if (event?.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED && !imeOpen) {
        cancelPendingHide()
        setFocusedState(false, reason = "windows_changed_no_ime")
      } else {
        scheduleFastHide()
      }
    }
  }

  private fun setFocusedState(focused: Boolean, reason: String) {
    currentFocused = focused
    if (!focused) dismissedByDrag = false
    ServiceBridge.recordDiag("focus=$focused($reason)")
    ServiceBridge.onTextBoxFocusChanged(focused)
    refreshOverlayVisibility()
  }

  private fun scheduleRechecks() {
    cancelRechecks()
    mainHandler.postDelayed(recheckFocusRunnable, 90L)
    mainHandler.postDelayed(recheckFocusRunnable, 240L)
    mainHandler.postDelayed(recheckFocusRunnable, 480L)
  }

  private fun cancelRechecks() {
    mainHandler.removeCallbacks(recheckFocusRunnable)
  }

  private fun cancelPendingHide() {
    mainHandler.removeCallbacks(pendingHideRunnable)
  }

  private fun scheduleFastHide() {
    mainHandler.removeCallbacks(pendingHideRunnable)
    mainHandler.postDelayed(pendingHideRunnable, 85L)
  }

  private fun isOurVoiceImeOpen(): Boolean {
    val ourDefault = ServiceBridge.isOurImeSelectedAsDefault(this)
    if (!ourDefault) return false
    return ServiceBridge.voiceImeActive.value || hasVisibleImeWindow()
  }

  private fun refreshOverlayVisibility() {
    val ui = overlayUi ?: return
    val settings = ServiceBridge.getSettingsStore(this).settings.value
    val coordinator = ServiceBridge.getCoordinator(this)
    val phase = coordinator.state.value.phase
    val activeSession =
      phase == DictationPhase.LISTENING ||
        phase == DictationPhase.MUTED ||
        phase == DictationPhase.FINALIZING

    // Anti-cheat protection: NEVER display an overlay window inside excluded / non-allowed apps.
    if (!settings.isOverlayAllowedForPackage(currentForegroundPkg)) {
      ui.hide()
      return
    }

    if (activeSession) {
      ui.show()
      return
    }

    if (!settings.floatingMicEnabled || dismissedByDrag || isOurVoiceImeOpen()) {
      ui.hide()
      return
    }

    val shouldShow =
      settings.overlayTriggerMode == OverlayTriggerMode.ALWAYS_VISIBLE || currentFocused
    if (shouldShow) {
      ui.show()
    } else {
      ui.hide()
    }
  }

  private fun updateForegroundAppPackage(event: AccessibilityEvent?) {
    val imePackages = getImeWindowPackages()
    fun isAppPackage(pkg: String?): Boolean {
      if (pkg.isNullOrBlank()) return false
      if (pkg == packageName || pkg == "com.android.systemui") return false
      if (imePackages.contains(pkg)) return false
      return true
    }

    val allWindows = runCatching { windows }.getOrDefault(emptyList())
    val activeAppWin =
      allWindows.firstOrNull {
        it.type == AccessibilityWindowInfo.TYPE_APPLICATION && it.isActive
      } ?: allWindows.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }

    val candidate =
      activeAppWin?.root?.packageName?.toString()?.takeIf { isAppPackage(it) }
        ?: rootInActiveWindow?.packageName?.toString()?.takeIf { isAppPackage(it) }
        ?: event?.packageName?.toString()?.takeIf { isAppPackage(it) }

    if (candidate != null && candidate != currentForegroundPkg) {
      currentForegroundPkg = candidate
      ServiceBridge.setForegroundPackage(candidate)
    }
  }

  private fun getImeWindowPackages(): Set<String> {
    val result = HashSet<String>()
    val allWindows = runCatching { windows }.getOrDefault(emptyList())
    for (win in allWindows) {
      if (win.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD) {
        win.root?.packageName?.toString()?.let { result.add(it) }
      }
    }
    return result
  }

  private fun findEditableFocusFromEventOrWindows(
    event: AccessibilityEvent?,
    allowBfs: Boolean,
  ): AccessibilityNodeInfo? {
    val src = event?.source
    if (src != null && src.isEditable && !src.isPassword && src.isVisibleToUser) {
      return src
    }
    val activeRoot = rootInActiveWindow
    val rootFocus = activeRoot?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
    if (rootFocus != null && rootFocus.isEditable && !rootFocus.isPassword && rootFocus.isVisibleToUser) {
      return rootFocus
    }
    val allWindows = runCatching { windows }.getOrDefault(emptyList())
    for (win in allWindows) {
      if (win.type != AccessibilityWindowInfo.TYPE_APPLICATION) continue
      val focused = win.root?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
      if (focused != null && focused.isEditable && !focused.isPassword && focused.isVisibleToUser) {
        return focused
      }
    }
    if (allowBfs && activeRoot != null) {
      return findFocusedEditableBfs(activeRoot)
    }
    return null
  }

  /**
   * Bounded BFS fallback for React Native / Litho / custom editors (such as Messenger)
   * where findFocus(FOCUS_INPUT) returns null even though a visible EditText is focused.
   */
  private fun findFocusedEditableBfs(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
    val queue = ArrayDeque<AccessibilityNodeInfo>()
    queue.add(root)
    var visited = 0
    while (queue.isNotEmpty() && visited < 64) {
      val node = queue.removeFirst()
      visited++
      if (node.isEditable && !node.isPassword && node.isFocused && node.isVisibleToUser) {
        return node
      }
      val childCount = node.childCount.coerceAtMost(24)
      for (i in 0 until childCount) {
        node.getChild(i)?.let { queue.addLast(it) }
      }
    }
    return null
  }

  private fun isPasswordFieldFocused(): Boolean {
    val active = rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
    if (active != null && active.isPassword) return true
    val allWindows = runCatching { windows }.getOrDefault(emptyList())
    return allWindows.any { win ->
      win.type == AccessibilityWindowInfo.TYPE_APPLICATION &&
        win.root?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.isPassword == true
    }
  }

  private fun hasVisibleImeWindow(): Boolean {
    val allWindows = runCatching { windows }.getOrDefault(emptyList())
    val minHeightPx = (16 * resources.displayMetrics.density).toInt()
    val bounds = Rect()
    for (win in allWindows) {
      if (win.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD) {
        win.getBoundsInScreen(bounds)
        if (bounds.height() >= minHeightPx) {
          return true
        }
      }
    }
    return false
  }

  private fun hasExternalImeWindowOpen(): Boolean {
    if (isOurVoiceImeOpen()) return false
    return hasVisibleImeWindow()
  }

  fun isPasswordFocusedPublic(): Boolean = isPasswordFieldFocused()

  fun insertTextIntoFocusedField(text: String): InsertResult {
    if (text.isEmpty()) return InsertResult.NO_TARGET
    if (isPasswordFieldFocused()) return InsertResult.BLOCKED_PASSWORD
    val target = resolveEditableNode() ?: return InsertResult.NO_TARGET
    if (!target.isEditable) return InsertResult.NO_TARGET
    if (target.isPassword) return InsertResult.BLOCKED_PASSWORD

    if (insertViaSetText(target, text)) {
      return InsertResult.INSERTED
    }
    return if (pasteViaClipboardPreservingPrior(target, text)) {
      InsertResult.INSERTED
    } else {
      InsertResult.NO_TARGET
    }
  }

  private fun resolveEditableNode(): AccessibilityNodeInfo? {
    val fromWindows = findEditableFocusFromEventOrWindows(null, allowBfs = true)
    if (fromWindows != null) {
      lastEditableRef = WeakReference(fromWindows)
      return fromWindows
    }
    val cached = lastEditableRef?.get()
    if (cached != null && cached.refresh() && cached.isEditable && !cached.isPassword) {
      return cached
    }
    return null
  }

  private fun pasteViaClipboardPreservingPrior(node: AccessibilityNodeInfo, text: String): Boolean {
    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
    val previousClip = runCatching { clipboard.primaryClip }.getOrNull()
    val setOk =
      runCatching {
        clipboard.setPrimaryClip(SecurityGuards.buildSensitiveClipData("dim_dictation", text))
        true
      }.getOrDefault(false)
    if (!setOk) return false

    val pasted = runCatching { node.performAction(AccessibilityNodeInfo.ACTION_PASTE) }.getOrDefault(false)
    mainHandler.postDelayed(
      {
        runCatching {
          if (previousClip != null) {
            clipboard.setPrimaryClip(previousClip)
          } else {
            SecurityGuards.clearClipboardCompat(clipboard)
          }
        }
      },
      300L,
    )
    return pasted
  }

  private fun insertViaSetText(node: AccessibilityNodeInfo, text: String): Boolean {
    val existing =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && node.isShowingHintText) {
        ""
      } else {
        node.text?.toString().orEmpty()
      }
    val rawStart = node.textSelectionStart
    val rawEnd = node.textSelectionEnd
    val start = if (rawStart < 0) existing.length else rawStart.coerceIn(0, existing.length)
    val end = if (rawEnd < 0) start else rawEnd.coerceIn(start, existing.length)
    val updated = existing.substring(0, start) + text + existing.substring(end)

    val args =
      Bundle().apply {
        putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, updated)
      }
    return runCatching { node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args) }
      .getOrDefault(false)
  }

  override fun onInterrupt() {
    cancelPendingHide()
    cancelRechecks()
    wasImeOpen = false
    setFocusedState(false, reason = "onInterrupt")
    overlayUi?.hide()
  }

  override fun onDestroy() {
    cancelPendingHide()
    cancelRechecks()
    overlayUi?.hide()
    overlayUi = null
    stateJob?.cancel()
    settingsJob?.cancel()
    serviceScope.cancel()
    ServiceBridge.attachAccessibility(null)
    ServiceBridge.onTextBoxFocusChanged(false)
    super.onDestroy()
  }
}
