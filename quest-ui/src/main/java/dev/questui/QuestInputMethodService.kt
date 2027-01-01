package dev.questui

import android.content.Context
import android.content.SharedPreferences
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.provider.Settings
import android.text.InputType
import android.view.ContextThemeWrapper
import android.view.InputDevice
import android.view.MotionEvent
import android.widget.Toast
import android.view.Gravity
import android.view.WindowManager
import android.view.View
import android.view.Window
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.motionEventSpy
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import android.icu.text.BreakIterator
import android.icu.text.Transliterator
import android.view.KeyEvent
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

private const val QuestImeWidth = 624
private const val QuestImeHeight = 284
private const val QuestCandidatesBarHeight = 72
private const val HardwareCandidatesPerPage = 7

open class QuestInputMethodService : InputMethodService(), LifecycleOwner, SavedStateRegistryOwner {
    companion object {
        suspend fun warmUpChineseInput(context: Context): Boolean = QuestRime.prepare(context.applicationContext)
    }

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val stateRegistry = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry get() = stateRegistry.savedStateRegistry

    private var editor by mutableStateOf(EditorPreview())
    private var session by mutableIntStateOf(0)
    private var inputView: ComposeView? = null
    private var privateEditor by mutableStateOf(true)
    private var hardwarePreedit by mutableStateOf("")
    private var hardwareCandidatePage by mutableIntStateOf(0)
    private var shiftTapPending = false
    private var hardwareBarVisible by mutableStateOf(false)
    private val dictation by lazy { QuestImeDictation(this, ::commitDictation) }

    private val scope = MainScope()
    private var rimeReady by mutableStateOf<Boolean?>(null)
    private var mode by mutableStateOf(QuestImeMode.ENGLISH)
    private var availableModes by mutableStateOf(listOf(QuestImeMode.ENGLISH))
    private var lastChinese = QuestImeMode.ICE_PINYIN
    private val chinese get() = mode.schema != null
    private var traditional by mutableStateOf(false)
    private var cnPunctuation by mutableStateOf(QuestImePrefs.DEFAULT_CN_PUNCTUATION)
    private var spaceCommitFirst by mutableStateOf(QuestImePrefs.DEFAULT_SPACE_COMMIT_FIRST)
    private var enterCommitsRaw by mutableStateOf(QuestImePrefs.DEFAULT_ENTER_COMMITS_RAW)
    private var candidateBatchSize by mutableIntStateOf(QuestImePrefs.DEFAULT_CANDIDATE_BATCH_SIZE)
    private var quickNumberRow by mutableStateOf(QuestImePrefs.DEFAULT_QUICK_NUMBER_ROW)
    private var autoResetShift by mutableStateOf(QuestImePrefs.DEFAULT_AUTO_RESET_SHIFT)
    private var emailSuggestionsEnabled by mutableStateOf(QuestImePrefs.DEFAULT_EMAIL_SUGGESTIONS)
    private var clipboardHistoryEnabled by mutableStateOf(QuestImePrefs.DEFAULT_CLIPBOARD_HISTORY)
    private var preferredLetterLayout by mutableStateOf(QuestImePrefs.DEFAULT_LETTER_LAYOUT)
    private var hoverHapticsEnabled by mutableStateOf(QuestImePrefs.DEFAULT_HOVER_HAPTICS)
    private var hardwareCandidateOnly by mutableStateOf(QuestImePrefs.DEFAULT_HARDWARE_CANDIDATE_ONLY)
    private var soundEnabled by mutableStateOf(QuestImePrefs.DEFAULT_SOUND_ENABLED)
    private var soundVolume by mutableFloatStateOf(QuestImePrefs.DEFAULT_SOUND_VOLUME)
    private var soundStyle by mutableStateOf(QuestKeySoundStyle.CRISP)
    private val toTraditional by lazy {
        if (Build.VERSION.SDK_INT >= 29) runCatching { Transliterator.getInstance("Simplified-Traditional") }.getOrNull() else null
    }
    private val toSimplified by lazy {
        if (Build.VERSION.SDK_INT >= 29) runCatching { Transliterator.getInstance("Traditional-Simplified") }.getOrNull() else null
    }
    private val inputPreferences by lazy { QuestImePrefs.prefs(this) }
    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        syncPreferences()
    }
    private var rimeSession = 0L
    private var composing = false
    private var candidateRevision by mutableIntStateOf(0)
    private var hasMoreCandidates by mutableStateOf(false)
    private var candidates by mutableStateOf<List<String>>(emptyList())

    @Composable
    protected open fun keyboardLabels(): QuestKeyboardLabels = QuestKeyboardLabels()

    protected open fun englishSuggestions(text: String): List<String> = emptyList()

    /** Email domain suffixes (each starting with `@`) suggested when the user types `@`. */
    protected open fun emailDomains(): List<String> = emptyList()

    private fun syncPreferences() {
        val stored = inputPreferences.getString(QuestImePrefs.KEY_INPUT_MODE, null)
        val firstChinese = availableModes.firstOrNull { it.schema != null }
        lastChinese = availableModes.firstOrNull {
            it.schema != null && it.name == inputPreferences.getString(QuestImePrefs.KEY_LAST_CHINESE, null)
        } ?: firstChinese ?: QuestImeMode.ICE_PINYIN
        val nextMode = availableModes.firstOrNull { it.name == stored }
            ?: if (inputPreferences.getBoolean("chinese", false)) {
                firstChinese ?: QuestImeMode.ENGLISH
            } else {
                QuestImeMode.ENGLISH
            }
        if (nextMode != mode) {
            endComposition()
            mode = nextMode
        }
        val nextTrad = inputPreferences.getBoolean(QuestImePrefs.KEY_TRADITIONAL, false)
        if (nextTrad != traditional) {
            traditional = nextTrad
            if (rimeSession != 0L) {
                candidateRevision++
                candidates = emptyList()
                loadCandidates()
            }
        }
        cnPunctuation = inputPreferences.getBoolean(QuestImePrefs.KEY_CN_PUNCTUATION, QuestImePrefs.DEFAULT_CN_PUNCTUATION)
        spaceCommitFirst = inputPreferences.getBoolean(QuestImePrefs.KEY_SPACE_COMMIT_FIRST, QuestImePrefs.DEFAULT_SPACE_COMMIT_FIRST)
        enterCommitsRaw = inputPreferences.getBoolean(QuestImePrefs.KEY_ENTER_COMMITS_RAW, QuestImePrefs.DEFAULT_ENTER_COMMITS_RAW)
        candidateBatchSize = inputPreferences.getInt(QuestImePrefs.KEY_CANDIDATE_BATCH_SIZE, QuestImePrefs.DEFAULT_CANDIDATE_BATCH_SIZE)
            .coerceIn(6, 60)
        quickNumberRow = inputPreferences.getBoolean(QuestImePrefs.KEY_QUICK_NUMBER_ROW, QuestImePrefs.DEFAULT_QUICK_NUMBER_ROW)
        autoResetShift = inputPreferences.getBoolean(QuestImePrefs.KEY_AUTO_RESET_SHIFT, QuestImePrefs.DEFAULT_AUTO_RESET_SHIFT)
        emailSuggestionsEnabled = inputPreferences.getBoolean(QuestImePrefs.KEY_EMAIL_SUGGESTIONS, QuestImePrefs.DEFAULT_EMAIL_SUGGESTIONS)
        clipboardHistoryEnabled = inputPreferences.getBoolean(QuestImePrefs.KEY_CLIPBOARD_HISTORY, QuestImePrefs.DEFAULT_CLIPBOARD_HISTORY)
        preferredLetterLayout = inputPreferences.getString(QuestImePrefs.KEY_LETTER_LAYOUT, QuestImePrefs.DEFAULT_LETTER_LAYOUT)
            ?: QuestImePrefs.DEFAULT_LETTER_LAYOUT
        hoverHapticsEnabled = inputPreferences.getBoolean(QuestImePrefs.KEY_HOVER_HAPTICS, QuestImePrefs.DEFAULT_HOVER_HAPTICS)
        hardwareCandidateOnly = inputPreferences.getBoolean(
            QuestImePrefs.KEY_HARDWARE_CANDIDATE_ONLY,
            QuestImePrefs.DEFAULT_HARDWARE_CANDIDATE_ONLY,
        )
        soundEnabled = inputPreferences.getBoolean(QuestImePrefs.KEY_SOUND_ENABLED, QuestImePrefs.DEFAULT_SOUND_ENABLED)
        soundVolume = inputPreferences.getFloat(QuestImePrefs.KEY_SOUND_VOLUME, QuestImePrefs.DEFAULT_SOUND_VOLUME).coerceIn(0f, 1f)
        soundStyle = QuestKeySoundStyle.fromId(inputPreferences.getString(QuestImePrefs.KEY_SOUND_STYLE, QuestImePrefs.DEFAULT_SOUND_STYLE))
        if (soundEnabled) {
            QuestKeySoundPlayer.warmUp(applicationContext, soundStyle)
        }
    }

    private fun playKeySound(kind: QuestKeySoundKind = QuestKeySoundKind.KEY) {
        QuestKeySoundPlayer.play(applicationContext, soundEnabled, soundStyle, soundVolume, kind)
    }

    private fun computeEmailSuggestions(value: TextFieldValue): List<String> {
        if (!emailSuggestionsEnabled || privateEditor || composing) return emptyList()
        val domains = emailDomains()
        if (domains.isEmpty()) return emptyList()
        val cursor = value.selection.min.coerceIn(0, value.text.length)
        val before = value.text.substring(0, cursor)
        val token = before.takeLastWhile { !it.isWhitespace() }
        val atIdx = token.lastIndexOf('@')
        if (atIdx < 0) return emptyList()
        val query = token.substring(atIdx)
        val matches = domains.filter { it.startsWith(query, ignoreCase = true) }
        if (matches.size == 1 && matches[0].equals(query, ignoreCase = true)) return emptyList()
        return matches
    }

    override fun onCreate() {
        setTheme(R.style.QuestImeTheme)
        super.onCreate()
        stateRegistry.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        val bundledFiles = assets.list("quest_rime").orEmpty().toSet()
        availableModes = QuestImeMode.entries.filter { option ->
            option.schema == null || "${option.schema}.schema.yaml" in bundledFiles
        }
        val stored = inputPreferences.getString(QuestImePrefs.KEY_INPUT_MODE, null)
        val firstChinese = availableModes.firstOrNull { it.schema != null }
        lastChinese = availableModes.firstOrNull {
            it.schema != null && it.name == inputPreferences.getString(QuestImePrefs.KEY_LAST_CHINESE, null)
        } ?: firstChinese ?: QuestImeMode.ICE_PINYIN
        mode = availableModes.firstOrNull { it.name == stored }
            ?: if (inputPreferences.getBoolean("chinese", false)) {
                firstChinese ?: QuestImeMode.ENGLISH
            } else {
                QuestImeMode.ENGLISH
            }
        traditional = inputPreferences.getBoolean(QuestImePrefs.KEY_TRADITIONAL, false)
        syncPreferences()
        inputPreferences.registerOnSharedPreferenceChangeListener(prefListener)

        if (firstChinese == null) {
            rimeReady = false
        } else {
            scope.launch {
                val ready = warmUpChineseInput(applicationContext)
                if (!ready) {
                    mode = QuestImeMode.ENGLISH
                    availableModes = listOf(QuestImeMode.ENGLISH)
                }
                rimeReady = ready
            }
        }
    }

    private var hoverDevice: InputDevice? = null
    private var lastHoverTickMs = 0L

    private fun trackHoverDevice(event: MotionEvent) {
        when (event.actionMasked) {
            MotionEvent.ACTION_HOVER_ENTER, MotionEvent.ACTION_HOVER_MOVE -> hoverDevice = event.device
            MotionEvent.ACTION_HOVER_EXIT -> hoverDevice = null
        }
    }

    private fun performKeyHoverFeedback() {
        if (!hoverHapticsEnabled) return
        val now = SystemClock.uptimeMillis()
        if (now - lastHoverTickMs < 24L) return
        if (Settings.System.getInt(contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) == 0) return
        lastHoverTickMs = now

        @Suppress("DEPRECATION")
        val vibrator = hoverDevice?.let { device ->
            if (Build.VERSION.SDK_INT >= 31) device.vibratorManager.defaultVibrator else device.vibrator
        }
        if (vibrator?.hasVibrator() == true && runCatching {
                vibrator.vibrate(VibrationEffect.createOneShot(24, 120))
            }.isSuccess
        ) return

        val effect = if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
        else HapticFeedbackConstants.CLOCK_TICK
        inputView?.performHapticFeedback(effect)
    }

    override fun onCreateInputView(): View {
        inputView?.disposeComposition()
        val context = ContextThemeWrapper(this, R.style.QuestImeTheme)
        val compose = ComposeView(context)
        compose.setViewTreeLifecycleOwner(this)
        compose.setViewTreeSavedStateRegistryOwner(this)
        compose.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        window?.window?.decorView?.apply {
            setViewTreeLifecycleOwner(this@QuestInputMethodService)
            setViewTreeSavedStateRegistryOwner(this@QuestInputMethodService)
        }
        compose.setContent {
            val hoverFeedback = remember { { performKeyHoverFeedback() } }
            CompositionLocalProvider(LocalQuestImeHoverFeedback provides hoverFeedback) {
                QuestTheme {
                    Box(
                        (if (hardwareBarVisible) {
                            Modifier.size(QuestImeWidth.dp, QuestCandidatesBarHeight.dp)
                        } else {
                            Modifier.fillMaxSize()
                        })
                            .motionEventSpy(::trackHoverDevice)
                            .padding(bottom = if (hardwareBarVisible) 0.dp else 8.dp),
                    ) {
                        key(session) {
                            val displayedRevision = candidateRevision
                            val displayedCandidates = candidates
                            val onValueChangeCb = remember {
                                { updated: TextFieldValue ->
                                    val base = editor.offset
                                    if (base >= 0 && updated.text == editor.value.text) {
                                        endComposition()
                                        currentInputConnection?.setSelection(
                                            base + updated.selection.start, base + updated.selection.end,
                                        )
                                        editor = editor.copy(value = updated)
                                    }
                                }
                            }
                            val onDictationCb = remember { { toggleDictation() } }
                            val onDictationPermissionCb = remember { { dictation.requestPermission() } }
                            val onCancelDictationCb = remember { { dictation.cancel() } }
                            val onReturnCb = remember { { submit() } }
                            val onInsertCb = remember { { text: String -> insert(text) } }
                            val onInsertRawCb = remember { { text: String -> insertRaw(text) } }
                            val onPasteCb = remember { { text: String -> pasteText(text) } }
                            val onDeleteCb = remember { { delete() } }
                            val onSuggestionCb = remember { { text: String -> suggest(text) } }
                            val onToggleLanguageCb = remember { { toggleLanguage() } }
                            val onCloseCb = remember { { requestHideSelf(0) } }
                            val onSelectModeCb = remember { { next: QuestImeMode -> selectMode(next) } }
                            val onToggleScriptCb = remember { { toggleScript() } }
                            val onMoveCursorCb = remember { { keyCode: Int -> moveEditorCursor(keyCode) } }
                            val onCandidateIndexCb = remember(displayedRevision, displayedCandidates) {
                                { index: Int ->
                                    if (displayedRevision == candidateRevision && index in displayedCandidates.indices) {
                                        chooseCandidate(index)
                                    }
                                }
                            }
                            val onLoadCandidatesCb = remember(displayedRevision, displayedCandidates) {
                                {
                                    if (displayedRevision == candidateRevision && displayedCandidates === candidates) {
                                        loadCandidates()
                                    }
                                }
                            }
                            val canToggleScript = !privateEditor && Build.VERSION.SDK_INT >= 29 && rimeReady == true
                            val emailSuggestions = if (!privateEditor && !composing) computeEmailSuggestions(editor.value) else emptyList()
                            val activeSuggestions = when {
                                privateEditor -> emptyList()
                                emailSuggestions.isNotEmpty() -> emailSuggestions
                                chinese -> displayedCandidates
                                else -> englishSuggestions(editor.value.text)
                            }
                            val usingEmailSuggestions = emailSuggestions.isNotEmpty()
                            if (hardwareBarVisible) {
                                val pageStart = hardwareCandidatePage * HardwareCandidatesPerPage
                                val pageItems = candidates.drop(pageStart).take(HardwareCandidatesPerPage)
                                val hasPrev = hardwareCandidatePage > 0
                                val hasNext = (pageStart + HardwareCandidatesPerPage) < candidates.size || hasMoreCandidates
                                HardwareCandidateBar(
                                    isChinese = chinese,
                                    preedit = hardwarePreedit,
                                    candidates = pageItems,
                                    hasPrev = hasPrev,
                                    hasNext = hasNext,
                                    onToggleLanguage = { toggleLanguage() },
                                    onSelect = { offset ->
                                        val idx = pageStart + offset
                                        if (idx in candidates.indices) {
                                            chooseCandidate(idx)
                                            updateHardwareCandidateVisibility(composing)
                                        }
                                    },
                                    onPrevPage = {
                                        if (hardwareCandidatePage > 0) hardwareCandidatePage--
                                    },
                                    onNextPage = {
                                        val nextStart = (hardwareCandidatePage + 1) * HardwareCandidatesPerPage
                                        if (nextStart >= candidates.size && hasMoreCandidates) {
                                            loadCandidates()
                                        }
                                        if (nextStart < candidates.size) {
                                            hardwareCandidatePage++
                                        }
                                    },
                                    onCancel = {
                                        clearRimeSession()
                                        currentInputConnection?.setComposingText("", 1)
                                        currentInputConnection?.finishComposingText()
                                        updateHardwareCandidateVisibility(false)
                                    },
                                )
                            } else {
                            QuestKeyboardContent(
                                value = editor.value,
                                onValueChange = onValueChangeCb,
                                suggestions = activeSuggestions,
                                modifier = Modifier.fillMaxSize(),
                                labels = keyboardLabels(),
                                onDictation = if (!privateEditor) onDictationCb else null,
                                dictationPhase = if (!privateEditor) dictation.phase else null,
                                dictationError = dictation.errorMessage,
                                dictationPartialText = dictation.partialText,
                                dictationLevel = dictation.level,
                                onDictationPermission = onDictationPermissionCb,
                                onCancelDictation = onCancelDictationCb,
                                onReturn = onReturnCb,
                                onInsert = onInsertCb,
                                onInsertRaw = onInsertRawCb,
                                onPaste = onPasteCb,
                                onDelete = onDeleteCb,
                                onSuggestion = onSuggestionCb,
                                onToggleLanguage = if (privateEditor) null else onToggleLanguageCb,
                                onClose = onCloseCb,
                                mode = if (privateEditor) QuestImeMode.ENGLISH else mode,
                                availableModes = if (privateEditor) emptyList() else availableModes,
                                languageStatus = when {
                                    privateEditor -> null
                                    rimeReady == false -> R.string.quest_chinese_unavailable
                                    rimeReady == null -> R.string.quest_chinese_preparing
                                    else -> null
                                },
                                onSelectMode = if (privateEditor) null else onSelectModeCb,
                                isTraditional = traditional,
                                onToggleScript = if (canToggleScript) onToggleScriptCb else null,
                                onMoveCursor = onMoveCursorCb,
                                onCandidateIndex = if (chinese && !privateEditor && !usingEmailSuggestions) onCandidateIndexCb else null,
                                candidateRevision = displayedRevision,
                                onLoadCandidates = if (hasMoreCandidates && !privateEditor && !usingEmailSuggestions) onLoadCandidatesCb else null,
                                showQuickNumberRow = quickNumberRow,
                                autoResetShift = autoResetShift,
                                clipboardHistoryEnabled = clipboardHistoryEnabled,
                                initialLetterLayout = preferredLetterLayout,
                                onLetterLayoutChange = { nextLayout ->
                                    inputPreferences.edit().putString(QuestImePrefs.KEY_LETTER_LAYOUT, nextLayout).apply()
                                },
                                onKeyFeedback = { playKeySound(QuestKeySoundKind.KEY) },
                            )
                            }
                        }
                    }
                }
            }
        }
        inputView = compose
        return compose
    }

    private fun pasteText(text: String) {
        if (text.isEmpty()) return
        endComposition()
        currentInputConnection?.commitText(text, 1)
        refreshPreview()
    }

    private fun hasConnectedHardwareKeyboard(): Boolean {
        return InputDevice.getDeviceIds().any { id ->
            val dev = InputDevice.getDevice(id) ?: return@any false
            if (dev.name?.contains("Surface Keyboard", ignoreCase = true) == true) return@any true
            dev.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC && !dev.isVirtual
        }
    }

    override fun onEvaluateInputViewShown(): Boolean {
        if (hardwareCandidateOnly && hasConnectedHardwareKeyboard()) {
            return composing || hardwareBarVisible
        }
        return true
    }

    private fun isHardwareAlphabeticEvent(event: KeyEvent): Boolean {
        val dev = event.device ?: return false
        if (dev.name?.contains("Surface Keyboard", ignoreCase = true) == true) return true
        return dev.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC && !dev.isVirtual
    }

    private fun updateHardwareCandidateVisibility(show: Boolean) {
        if (!hardwareCandidateOnly) {
            hardwareBarVisible = false
            return
        }
        hardwareBarVisible = show
        if (show) {
            if (lifecycleRegistry.currentState != Lifecycle.State.RESUMED) {
                lifecycleRegistry.currentState = Lifecycle.State.RESUMED
            }
            showWindow(true)
            window?.window?.let { onConfigureWindow(it, false, true) }
        } else {
            requestHideSelf(0)
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (privateEditor || currentInputConnection == null) return super.onKeyDown(keyCode, event)
        if (!isHardwareAlphabeticEvent(event)) return super.onKeyDown(keyCode, event)

        // Solo Shift tap detection for instant Chinese/English toggle
        if (keyCode == KeyEvent.KEYCODE_SHIFT_LEFT || keyCode == KeyEvent.KEYCODE_SHIFT_RIGHT) {
            if (event.repeatCount == 0 && !event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed) {
                shiftTapPending = true
            }
            return super.onKeyDown(keyCode, event)
        } else {
            shiftTapPending = false
        }

        // Ctrl + Space -> toggle Chinese / English
        if (keyCode == KeyEvent.KEYCODE_SPACE && event.isCtrlPressed) {
            toggleLanguage()
            updateHardwareCandidateVisibility(composing)
            return true
        }

        // Ignore Ctrl/Alt/Meta shortcuts so copy/paste/system shortcuts pass through
        if (event.isCtrlPressed || event.isAltPressed || event.isMetaPressed) {
            return super.onKeyDown(keyCode, event)
        }

        if (!chinese || rimeReady != true) {
            return super.onKeyDown(keyCode, event)
        }

        // A-Z letters -> feed Rime Chinese Pinyin engine
        if (keyCode in KeyEvent.KEYCODE_A..KeyEvent.KEYCODE_Z && !event.isShiftPressed) {
            val ch = ('a'.code + (keyCode - KeyEvent.KEYCODE_A))
            val schema = mode.schema ?: return super.onKeyDown(keyCode, event)
            if (rimeSession == 0L) {
                rimeSession = QuestRime.create(schema)
            }
            if (rimeSession != 0L && handleRimeKey(ch)) {
                playKeySound(QuestKeySoundKind.KEY)
                hardwareCandidatePage = 0
                updateHardwareCandidateVisibility(composing)
                return true
            }
        }

        if (composing) {
            when (keyCode) {
                KeyEvent.KEYCODE_SPACE -> {
                    val idx = hardwareCandidatePage * HardwareCandidatesPerPage
                    if (idx in candidates.indices) {
                        chooseCandidate(idx)
                    } else {
                        endComposition()
                    }
                    updateHardwareCandidateVisibility(composing)
                    return true
                }
                in KeyEvent.KEYCODE_1..KeyEvent.KEYCODE_7 -> {
                    val offset = keyCode - KeyEvent.KEYCODE_1
                    val idx = hardwareCandidatePage * HardwareCandidatesPerPage + offset
                    if (idx in candidates.indices) {
                        chooseCandidate(idx)
                        updateHardwareCandidateVisibility(composing)
                        return true
                    }
                }
                KeyEvent.KEYCODE_DEL -> {
                    handleRimeKey(0xff08)
                    hardwareCandidatePage = 0
                    updateHardwareCandidateVisibility(composing)
                    return true
                }
                KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                    val raw = if (rimeSession != 0L) QuestRime.input(rimeSession).orEmpty() else hardwarePreedit
                    clearRimeSession()
                    if (raw.isNotEmpty()) {
                        currentInputConnection?.commitText(raw, 1)
                    } else {
                        currentInputConnection?.finishComposingText()
                    }
                    updateHardwareCandidateVisibility(false)
                    return true
                }
                KeyEvent.KEYCODE_ESCAPE -> {
                    clearRimeSession()
                    currentInputConnection?.setComposingText("", 1)
                    currentInputConnection?.finishComposingText()
                    updateHardwareCandidateVisibility(false)
                    return true
                }
                KeyEvent.KEYCODE_MINUS, KeyEvent.KEYCODE_COMMA, KeyEvent.KEYCODE_DPAD_LEFT -> {
                    if (hardwareCandidatePage > 0) hardwareCandidatePage--
                    return true
                }
                KeyEvent.KEYCODE_EQUALS, KeyEvent.KEYCODE_PERIOD, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    val nextStart = (hardwareCandidatePage + 1) * HardwareCandidatesPerPage
                    if (nextStart >= candidates.size && hasMoreCandidates) {
                        loadCandidates()
                    }
                    if (nextStart < candidates.size) hardwareCandidatePage++
                    return true
                }
            }
        } else if (cnPunctuation) {
            val punct = when {
                keyCode == KeyEvent.KEYCODE_COMMA && !event.isShiftPressed -> "，"
                keyCode == KeyEvent.KEYCODE_PERIOD && !event.isShiftPressed -> "。"
                keyCode == KeyEvent.KEYCODE_SLASH && event.isShiftPressed -> "？"
                keyCode == KeyEvent.KEYCODE_1 && event.isShiftPressed -> "！"
                keyCode == KeyEvent.KEYCODE_SEMICOLON && event.isShiftPressed -> "："
                keyCode == KeyEvent.KEYCODE_SEMICOLON && !event.isShiftPressed -> "；"
                else -> null
            }
            if (punct != null) {
                currentInputConnection?.commitText(punct, 1)
                return true
            }
        }

        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if ((keyCode == KeyEvent.KEYCODE_SHIFT_LEFT || keyCode == KeyEvent.KEYCODE_SHIFT_RIGHT) && shiftTapPending) {
            shiftTapPending = false
            if (!privateEditor && isHardwareAlphabeticEvent(event)) {
                toggleLanguage()
                if (!chinese && composing) {
                    val raw = if (rimeSession != 0L) QuestRime.input(rimeSession).orEmpty() else hardwarePreedit
                    clearRimeSession()
                    if (raw.isNotEmpty()) currentInputConnection?.commitText(raw, 1)
                    updateHardwareCandidateVisibility(false)
                }
            }
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onEvaluateFullscreenMode() = false

    override fun onConfigureWindow(win: Window, isFullscreen: Boolean, isCandidatesOnly: Boolean) {
        super.onConfigureWindow(win, false, isCandidatesOnly)
        val density = resources.displayMetrics.density
        val compact = hardwareBarVisible
        if (compact) {
            win.setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
            win.setLayout((QuestImeWidth * density).roundToInt(), (QuestCandidatesBarHeight * density).roundToInt())
            win.setBackgroundDrawableResource(android.R.color.transparent)
        } else {
            // Fill the full HorizonOS panel bounds (e.g. 780x425) from (0,0), while enforcing
            // at least QuestImeWidth x QuestImeHeight (624dp x 284dp) so a tiny initial/collapsed
            // currentWindowMetrics.bounds (e.g. 360x355) can never lock the IME into a narrow box.
            win.setGravity(Gravity.TOP or Gravity.START)
            val minW = (QuestImeWidth * density).roundToInt()
            val minH = (QuestImeHeight * density).roundToInt()
            val bounds = if (Build.VERSION.SDK_INT >= 30) win.windowManager.currentWindowMetrics.bounds else null
            val targetW = maxOf(bounds?.width() ?: 0, minW)
            val targetH = maxOf(bounds?.height() ?: 0, minH)
            win.setLayout(targetW, targetH)
            win.setBackgroundDrawableResource(R.color.quest_ime_background)
        }
        win.decorView.clipToOutline = false
    }

    override fun onWindowShown() {
        super.onWindowShown()
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        window?.window?.let { onConfigureWindow(it, false, hardwareBarVisible) }
    }

    override fun onWindowHidden() {
        dictation.cancel()
        hoverDevice = null
        endComposition()
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
        super.onWindowHidden()
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        dictation.cancel()
        super.onStartInput(attribute, restarting)
        if (!restarting) {
            clearRimeSession()
            setCandidatesViewShown(false)
            hardwareBarVisible = false
            session++
        }
        privateEditor = attribute?.isPrivateEditor() ?: true
        if (privateEditor) clearRimeSession()
        refreshPreview()
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        if (!(hardwareCandidateOnly && hasConnectedHardwareKeyboard())) {
            hardwareBarVisible = false
        }
        window?.window?.let { onConfigureWindow(it, false, hardwareBarVisible) }
        refreshPreview()
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int,
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (composing && candidatesStart >= 0 &&
            (newSelStart != newSelEnd || newSelEnd !in candidatesStart..candidatesEnd)
        ) endComposition()
        refreshPreview()
    }

    override fun onFinishInput() {
        dictation.cancel()
        endComposition()
        super.onFinishInput()
        privateEditor = true
        editor = EditorPreview()
    }

    override fun onDestroy() {
        inputPreferences.unregisterOnSharedPreferenceChangeListener(prefListener)
        dictation.release()
        scope.cancel()
        clearRimeSession()
        inputView?.disposeComposition()
        inputView = null
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        super.onDestroy()
    }

    private fun toggleDictation() {
        if (privateEditor || currentInputConnection == null) return
        if (!dictation.active) endComposition()
        val language = if (chinese) {
            if (traditional || mode == QuestImeMode.BOPOMOFO) "zh-TW" else "zh-CN"
        } else {
            Locale.getDefault().takeIf { it.language == "en" }?.toLanguageTag() ?: "en-US"
        }
        dictation.toggle(language)
    }

    private fun commitDictation(text: String) {
        if (privateEditor) return
        currentInputConnection?.commitText(if (chinese) outputScript(text) else text, 1)
        refreshPreview()
    }

    private fun refreshPreview() {
        val connection = currentInputConnection
        editor = if (privateEditor || connection == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            EditorPreview()
        } else {
            val text = connection.getSurroundingText(96, 32, 0)
            if (text == null) EditorPreview() else {
                val content = text.text.toString()
                val selection = TextRange(
                    text.selectionStart.coerceIn(0, content.length),
                    text.selectionEnd.coerceIn(0, content.length),
                )
                EditorPreview(TextFieldValue(content, selection), text.offset)
            }
        }
    }

    private fun insert(text: String) {
        val connection = currentInputConnection ?: return
        playKeySound(if (text == " ") QuestKeySoundKind.SPACE else QuestKeySoundKind.KEY)
        if (chinese && !privateEditor) {
            val char = text.singleOrNull()
            val rimeKey = if (mode == QuestImeMode.BOPOMOFO) {
                if (text == " " && composing && spaceCommitFirst) ' ' else char?.let(::bopomofoKey)
            } else {
                char?.lowercaseChar()?.takeIf { it in 'a'..'z' || it == '\'' ||
                    (mode == QuestImeMode.TERRA_PINYIN && it in '1'..'5') }
            }
            if (rimeKey != null) {
                if (rimeReady != true) return
                if (rimeSession == 0L) {
                    rimeSession = QuestRime.create(checkNotNull(mode.schema))
                    if (rimeSession == 0L) {
                        Toast.makeText(this, R.string.quest_chinese_unavailable, Toast.LENGTH_SHORT).show()
                        return
                    }
                }
                if (handleRimeKey(rimeKey.code)) return
            }
            if (composing) {
                if (text == " ") {
                    if (spaceCommitFirst && chooseCandidate(0)) return
                    if (!spaceCommitFirst) {
                        val raw = QuestRime.input(rimeSession).orEmpty()
                        endComposition()
                        if (raw.isNotEmpty()) connection.commitText(raw, 1)
                        connection.commitText(" ", 1)
                        refreshPreview()
                        return
                    }
                }
                if (text != " ") chooseCandidate(0)
                endComposition()
            }
        }
        val output = if (chinese && !privateEditor && cnPunctuation) {
            when (text) {
                "," -> "，"
                "." -> "。"
                "?" -> "？"
                "!" -> "！"
                ":" -> "："
                ";" -> "；"
                else -> text
            }
        } else text
        connection.commitText(output, 1)
        refreshPreview()
    }

    private fun insertRaw(text: String) {
        val connection = currentInputConnection ?: return
        playKeySound(if (text == " ") QuestKeySoundKind.SPACE else QuestKeySoundKind.KEY)
        if (chinese && !privateEditor && composing) {
            chooseCandidate(0)
            endComposition()
        }
        connection.commitText(text, 1)
        refreshPreview()
    }

    private fun delete() {
        val connection = currentInputConnection ?: return
        playKeySound(QuestKeySoundKind.DELETE)
        if (composing && handleRimeKey(0xff08)) return
        if (!privateEditor && !connection.getSelectedText(0).isNullOrEmpty()) {
            connection.commitText("", 1)
        } else if (privateEditor || !deleteGrapheme(connection)) {
            sendDownUpKeyEvents(android.view.KeyEvent.KEYCODE_DEL)
        }
        refreshPreview()
    }

    private fun deleteGrapheme(connection: InputConnection): Boolean {
        val before = connection.getTextBeforeCursor(64, 0)?.toString().orEmpty()
        if (before.isEmpty()) return false
        val boundary = BreakIterator.getCharacterInstance().apply { setText(before) }.preceding(before.length)
        return connection.deleteSurroundingText(before.length - boundary.coerceAtLeast(0), 0)
    }

    private fun suggest(text: String) {
        val connection = currentInputConnection ?: return
        playKeySound(QuestKeySoundKind.CANDIDATE)
        val value = editor.value
        val cursor = value.selection.min.coerceIn(0, value.text.length)
        val before = value.text.substring(0, cursor)
        val prefix = before.takeLastWhile { !it.isWhitespace() }
        if (text.startsWith("@") && value.selection.collapsed) {
            val atIdx = prefix.lastIndexOf('@')
            if (atIdx >= 0) {
                val replaceLen = prefix.length - atIdx
                connection.beginBatchEdit()
                try {
                    connection.deleteSurroundingText(replaceLen, 0)
                    connection.commitText(text, 1)
                } finally {
                    connection.endBatchEdit()
                }
                refreshPreview()
                return
            }
        }
        if (value.selection.collapsed && prefix.isNotEmpty() && text.startsWith(prefix, ignoreCase = true)) {
            connection.beginBatchEdit()
            try {
                connection.deleteSurroundingText(prefix.length, 0)
                connection.commitText(text, 1)
            } finally {
                connection.endBatchEdit()
            }
        } else {
            connection.commitText(if (prefix.isEmpty()) text else " $text", 1)
        }
        refreshPreview()
    }

    private fun toggleLanguage() {
        if (privateEditor) return
        val next = if (chinese) QuestImeMode.ENGLISH else lastChinese
        if (next !in availableModes) {
            Toast.makeText(this, R.string.quest_chinese_unavailable, Toast.LENGTH_SHORT).show()
            return
        }
        selectMode(next)
        Toast.makeText(this, mode.title, Toast.LENGTH_SHORT).show()
    }

    private fun selectMode(next: QuestImeMode) {
        if (privateEditor || next !in availableModes || next == mode) return
        endComposition()
        mode = next
        if (next.schema != null) lastChinese = next
        inputPreferences.edit().putString("input_mode", mode.name)
            .putString("last_chinese", lastChinese.name).apply()
    }

    private fun toggleScript() {
        traditional = !traditional
        inputPreferences.edit().putBoolean("traditional", traditional).apply()
        candidateRevision++
        candidates = emptyList()
        loadCandidates()
    }

    private fun outputScript(text: String): String =
        if (Build.VERSION.SDK_INT >= 29) {
            (if (traditional) toTraditional else toSimplified)?.transliterate(text) ?: text
        } else text

    private fun moveEditorCursor(keyCode: Int) {
        endComposition()
        sendDownUpKeyEvents(keyCode)
        refreshPreview()
    }

    private fun handleRimeKey(key: Int): Boolean {
        if (rimeSession == 0L || !QuestRime.key(rimeSession, key)) return false
        applyRimeUpdate()
        return true
    }

    private fun chooseCandidate(index: Int): Boolean {
        if (rimeSession == 0L || !QuestRime.select(rimeSession, index)) return false
        playKeySound(QuestKeySoundKind.CANDIDATE)
        applyRimeUpdate()
        return true
    }

    private fun applyRimeUpdate() {
        val connection = currentInputConnection ?: return clearRimeSession()
        val commit = QuestRime.commit(rimeSession)?.let(::outputScript)
        val rawPreedit = QuestRime.input(rimeSession).orEmpty()
        val preedit = if (mode == QuestImeMode.BOPOMOFO) rawPreedit.map(::bopomofoGlyph).joinToString("") else rawPreedit
        connection.beginBatchEdit()
        try {
            if (commit != null) {
                if (!connection.commitText(commit, 1)) {
                    endComposition()
                    return
                }
                composing = false
            }
            if (preedit.isNotEmpty()) {
                if (!connection.setComposingText(preedit, 1)) {
                    endComposition()
                    return
                }
                composing = true
                hardwarePreedit = preedit
            } else if (composing) {
                connection.setComposingText("", 1)
                connection.finishComposingText()
                composing = false
                hardwarePreedit = ""
            } else {
                hardwarePreedit = ""
            }
            candidateRevision++
            candidates = emptyList()
            loadCandidates()
            if (hardwareBarVisible && !composing) {
                updateHardwareCandidateVisibility(false)
            }
        } finally {
            connection.endBatchEdit()
            refreshPreview()
        }
    }

    private fun loadCandidates() {
        if (rimeSession == 0L) return
        val batchSize = candidateBatchSize
        val batch = QuestRime.candidates(rimeSession, candidates.size, batchSize + 1).filterNotNull()
        hasMoreCandidates = batch.size > batchSize
        candidates = candidates + batch.take(batchSize).map(::outputScript)
    }

    private fun endComposition() {
        if (composing) currentInputConnection?.finishComposingText()
        clearRimeSession()
    }

    private fun clearRimeSession() {
        if (rimeSession != 0L) QuestRime.destroy(rimeSession)
        rimeSession = 0L
        composing = false
        hardwarePreedit = ""
        hardwareCandidatePage = 0
        candidateRevision++
        hasMoreCandidates = false
        candidates = emptyList()
    }

    private fun submit() {
        playKeySound(QuestKeySoundKind.RETURN)
        if (composing) {
            if (enterCommitsRaw) {
                val raw = QuestRime.input(rimeSession).orEmpty()
                endComposition()
                if (raw.isNotEmpty()) currentInputConnection?.commitText(raw, 1)
                refreshPreview()
                return
            }
            if (!handleRimeKey(0xff0d)) {
                endComposition()
                refreshPreview()
            }
            return
        }
        if (!sendDefaultEditorAction(true)) sendDownUpKeyEvents(android.view.KeyEvent.KEYCODE_ENTER)
        refreshPreview()
    }
}

private data class EditorPreview(val value: TextFieldValue = TextFieldValue(), val offset: Int = -1)

private fun EditorInfo.isPrivateEditor(): Boolean {
    if (imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING != 0) return true
    val inputClass = inputType and InputType.TYPE_MASK_CLASS
    val variation = inputType and InputType.TYPE_MASK_VARIATION
    return when (inputClass) {
        InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
        InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
        else -> false
    }
}

@Composable
private fun HardwareCandidateBar(
    isChinese: Boolean,
    preedit: String,
    candidates: List<String>,
    hasPrev: Boolean,
    hasNext: Boolean,
    onToggleLanguage: () -> Unit,
    onSelect: (Int) -> Unit,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    onCancel: () -> Unit,
) {
    Box(
        modifier = Modifier
            .width(QuestImeWidth.dp)
            .height(QuestCandidatesBarHeight.dp)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xEB161B26))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Language badge + live pinyin preedit
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0x3338BDF8))
                    .border(1.dp, Color(0x6638BDF8), CircleShape)
                    .clickable(onClick = onToggleLanguage)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = if (isChinese) "拼" else "EN",
                    color = Color(0xFF7DD3FC),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (preedit.isNotEmpty()) {
                    Text(
                        text = preedit,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Numbered Chinese candidates (1..7)
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                candidates.forEachIndexed { idx, word ->
                    val primary = idx == 0
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (primary) Color(0x4438BDF8) else Color.White.copy(alpha = 0.08f))
                            .border(
                                width = 1.dp,
                                color = if (primary) Color(0x8838BDF8) else Color.White.copy(alpha = 0.10f),
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable { onSelect(idx) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "${idx + 1}",
                            color = if (primary) Color(0xFF7DD3FC) else Color.White.copy(alpha = 0.50f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = word,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = if (primary) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Page controls + cancel
            if (hasPrev || hasNext) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (hasPrev) 0.12f else 0.04f))
                        .clickable(enabled = hasPrev, onClick = onPrevPage)
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    Text("‹", color = Color.White.copy(alpha = if (hasPrev) 0.92f else 0.30f), fontSize = 14.sp)
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (hasNext) 0.12f else 0.04f))
                        .clickable(enabled = hasNext, onClick = onNextPage)
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    Text("›", color = Color.White.copy(alpha = if (hasNext) 0.92f else 0.30f), fontSize = 14.sp)
                }
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .clickable(onClick = onCancel)
                    .padding(horizontal = 9.dp, vertical = 5.dp),
            ) {
                Text("✕", color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp)
            }
        }
    }
}
