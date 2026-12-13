package dev.questui

import android.content.Context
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
import android.view.View
import android.view.Window
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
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
    private val dictation by lazy { QuestImeDictation(this, ::commitDictation) }

    private val scope = MainScope()
    private var rimeReady by mutableStateOf<Boolean?>(null)
    private var mode by mutableStateOf(QuestImeMode.ENGLISH)
    private var availableModes by mutableStateOf(listOf(QuestImeMode.ENGLISH))
    private var lastChinese = QuestImeMode.ICE_PINYIN
    private val chinese get() = mode.schema != null
    private var traditional by mutableStateOf(false)
    private val toTraditional by lazy {
        if (Build.VERSION.SDK_INT >= 29) runCatching { Transliterator.getInstance("Simplified-Traditional") }.getOrNull() else null
    }
    private val toSimplified by lazy {
        if (Build.VERSION.SDK_INT >= 29) runCatching { Transliterator.getInstance("Traditional-Simplified") }.getOrNull() else null
    }
    private val inputPreferences by lazy { getSharedPreferences("quest_ui_ime", MODE_PRIVATE) }
    private var rimeSession = 0L
    private var composing = false
    private var candidateRevision by mutableIntStateOf(0)
    private var hasMoreCandidates by mutableStateOf(false)
    private var candidates by mutableStateOf<List<String>>(emptyList())

    @Composable
    protected open fun keyboardLabels(): QuestKeyboardLabels = QuestKeyboardLabels()

    protected open fun englishSuggestions(text: String): List<String> = emptyList()

    override fun onCreate() {
        setTheme(R.style.QuestImeTheme)
        super.onCreate()
        stateRegistry.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        val bundledFiles = assets.list("quest_rime").orEmpty().toSet()
        availableModes = QuestImeMode.entries.filter { option ->
            option.schema == null || "${option.schema}.schema.yaml" in bundledFiles
        }
        val stored = inputPreferences.getString("input_mode", null)
        val firstChinese = availableModes.firstOrNull { it.schema != null }
        lastChinese = availableModes.firstOrNull {
            it.schema != null && it.name == inputPreferences.getString("last_chinese", null)
        } ?: firstChinese ?: QuestImeMode.ICE_PINYIN
        mode = availableModes.firstOrNull { it.name == stored }
            ?: if (inputPreferences.getBoolean("chinese", false)) {
                firstChinese ?: QuestImeMode.ENGLISH
            } else {
                QuestImeMode.ENGLISH
            }
        traditional = inputPreferences.getBoolean("traditional", false)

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
                    Box(Modifier.size(QuestImeWidth.dp, QuestImeHeight.dp)
                        .motionEventSpy(::trackHoverDevice)
                        .padding(bottom = 8.dp)) {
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
                            QuestKeyboardContent(
                                value = editor.value,
                                onValueChange = onValueChangeCb,
                                suggestions = when {
                                    privateEditor -> emptyList()
                                    chinese -> displayedCandidates
                                    else -> englishSuggestions(editor.value.text)
                                },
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
                                onCandidateIndex = if (chinese && !privateEditor) onCandidateIndexCb else null,
                                candidateRevision = displayedRevision,
                                onLoadCandidates = if (hasMoreCandidates && !privateEditor) onLoadCandidatesCb else null,
                            )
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

    override fun onEvaluateFullscreenMode() = false

    override fun onConfigureWindow(win: Window, isFullscreen: Boolean, isCandidatesOnly: Boolean) {
        super.onConfigureWindow(win, false, isCandidatesOnly)
        val density = resources.displayMetrics.density
        win.setLayout((QuestImeWidth * density).roundToInt(), (QuestImeHeight * density).roundToInt())
        win.setBackgroundDrawableResource(R.color.quest_ime_background)
    }

    override fun onWindowShown() {
        super.onWindowShown()
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        window?.window?.let { onConfigureWindow(it, false, false) }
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
            session++
        }
        privateEditor = attribute?.isPrivateEditor() ?: true
        if (privateEditor) clearRimeSession()
        refreshPreview()
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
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
        if (chinese && !privateEditor) {
            val char = text.singleOrNull()
            val rimeKey = if (mode == QuestImeMode.BOPOMOFO) {
                if (text == " " && composing) ' ' else char?.let(::bopomofoKey)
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
                if (text == " " && chooseCandidate(0)) return
                if (text != " ") chooseCandidate(0)
                endComposition()
            }
        }
        val output = if (chinese && !privateEditor) {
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

    private fun delete() {
        val connection = currentInputConnection ?: return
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
        val value = editor.value
        val prefix = value.text.take(value.selection.min).takeLastWhile { !it.isWhitespace() }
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
            } else if (composing) {
                connection.setComposingText("", 1)
                connection.finishComposingText()
                composing = false
            }
            candidateRevision++
            candidates = emptyList()
            loadCandidates()
        } finally {
            connection.endBatchEdit()
            refreshPreview()
        }
    }

    private fun loadCandidates() {
        if (rimeSession == 0L) return
        val batchSize = 24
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
        candidateRevision++
        hasMoreCandidates = false
        candidates = emptyList()
    }

    private fun submit() {
        if (composing) {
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
