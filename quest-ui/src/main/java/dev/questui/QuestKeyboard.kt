package dev.questui

import android.content.ClipboardManager
import android.icu.text.BreakIterator
import android.view.KeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.Text
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.setSelection
import androidx.compose.ui.semantics.textSelectionRange
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class QuestKeyboardLabels(
    val input: String = "Keyboard input",
    val space: String = "space",
    val enter: String = "return",
    val shift: String = "Shift",
    val delete: String = "Delete",
    val emoji: String = "Emoji",
    val numbers: String = "Numbers and symbols",
    val letters: String = "Letters",
    val dictation: String = "Dictation",
)

private enum class KeyboardLayout { LETTERS, NUMBERS, SYMBOLS, EMOJI }
private enum class LetterLayout(val rows: List<String>) {
    QWERTY(listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")),
    QWERTZ(listOf("qwertzuiop", "asdfghjkl", "yxcvbnm")),
    AZERTY(listOf("azertyuiop", "qsdfghjklm", "wxcvbn")),
}
private enum class KeyboardMenu { FEATURES, CLIPBOARD, LAYOUT, CURSOR, LANGUAGE, DICTATION }

private object QuestClipboardHistory {
    private const val MAX_ITEMS = 12
    val items = mutableStateListOf<String>()

    fun syncFromSystem(context: android.content.Context) {
        val manager = context.getSystemService(ClipboardManager::class.java) ?: return
        val clip = runCatching { manager.primaryClip }.getOrNull() ?: return
        if (clip.itemCount <= 0) return
        val text = runCatching { clip.getItemAt(0)?.coerceToText(context)?.toString() }.getOrNull()
            ?.takeIf { it.isNotBlank() } ?: return
        items.remove(text)
        items.add(0, text)
        while (items.size > MAX_ITEMS) items.removeAt(items.lastIndex)
    }

    fun clear(context: android.content.Context) {
        items.clear()
        val manager = context.getSystemService(ClipboardManager::class.java) ?: return
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                manager.clearPrimaryClip()
            } else {
                manager.setPrimaryClip(android.content.ClipData.newPlainText("", ""))
            }
        }
    }
}

private val chineseNumberRows = listOf(
    listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
    listOf("-", "/", ":", ";", "(", ")", "¥", "@", "“", "”"),
    listOf("。", "，", "、", "？", "！", "."),
)
private val englishNumberRows = listOf(
    listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
    listOf("-", "/", ":", ";", "(", ")", "$", "&", "@", "\""),
    listOf(".", ",", "?", "!", "'", "_"),
)

@Composable
fun QuestKeyboard(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    suggestions: List<String>,
    modifier: Modifier = Modifier,
    labels: QuestKeyboardLabels = QuestKeyboardLabels(),
    onDictation: (() -> Unit)? = null,
    onReturn: (() -> Unit)? = null,
    onInsert: ((String) -> Unit)? = null,
    onInsertRaw: ((String) -> Unit)? = null,
    onPaste: ((String) -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onSuggestion: ((String) -> Unit)? = null,
    onClose: (() -> Unit)? = null,
) {
    QuestKeyboardContent(
        value = value,
        onValueChange = onValueChange,
        suggestions = suggestions,
        modifier = modifier,
        labels = labels,
        onDictation = onDictation,
        onReturn = onReturn,
        onInsert = onInsert,
        onPaste = onPaste,
        onDelete = onDelete,
        onSuggestion = onSuggestion,
        onClose = onClose,
    )
}

@Composable
internal fun QuestKeyboardContent(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    suggestions: List<String>,
    modifier: Modifier = Modifier,
    labels: QuestKeyboardLabels = QuestKeyboardLabels(),
    onDictation: (() -> Unit)? = null,
    onReturn: (() -> Unit)? = null,
    onInsert: ((String) -> Unit)? = null,
    onInsertRaw: ((String) -> Unit)? = null,
    onPaste: ((String) -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onSuggestion: ((String) -> Unit)? = null,
    onToggleLanguage: (() -> Unit)? = null,
    onCandidateIndex: ((Int) -> Unit)? = null,
    candidateRevision: Int = 0,
    onLoadCandidates: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    mode: QuestImeMode = QuestImeMode.ENGLISH,
    availableModes: List<QuestImeMode> = emptyList(),
    languageStatus: Int? = null,
    onSelectMode: ((QuestImeMode) -> Unit)? = null,
    isTraditional: Boolean = false,
    onToggleScript: (() -> Unit)? = null,
    onMoveCursor: ((Int) -> Unit)? = null,
    dictationPhase: DictationPhase? = null,
    dictationError: Int = R.string.quest_dictation_unavailable,
    dictationPartialText: String = "",
    dictationLevel: Float = 0f,
    onDictationPermission: (() -> Unit)? = null,
    onCancelDictation: (() -> Unit)? = null,
    showQuickNumberRow: Boolean = true,
    autoResetShift: Boolean = true,
    clipboardHistoryEnabled: Boolean = true,
    initialLetterLayout: String = QuestImePrefs.DEFAULT_LETTER_LAYOUT,
    onLetterLayoutChange: ((String) -> Unit)? = null,
    onKeyFeedback: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var layout by rememberSaveable { mutableStateOf(KeyboardLayout.LETTERS) }
    var letterLayout by rememberSaveable {
        mutableStateOf(
            LetterLayout.entries.firstOrNull { it.name.equals(initialLetterLayout, ignoreCase = true) }
                ?: LetterLayout.QWERTY
        )
    }
    LaunchedEffect(initialLetterLayout) {
        val target = LetterLayout.entries.firstOrNull { it.name.equals(initialLetterLayout, ignoreCase = true) }
        if (target != null && target != letterLayout) {
            letterLayout = target
        }
    }
    var shift by rememberSaveable { mutableStateOf(false) }
    var menu by rememberSaveable { mutableStateOf<KeyboardMenu?>(null) }

    fun changeMenu(next: KeyboardMenu?) {
        if (menu == KeyboardMenu.DICTATION && next != menu) onCancelDictation?.invoke()
        menu = next
    }

    fun moveCursor(key: Int) {
        if (onMoveCursor != null) {
            onMoveCursor(key)
            return
        }
        val boundaries = BreakIterator.getCharacterInstance().apply { setText(value.text) }
        val next = when (key) {
            KeyEvent.KEYCODE_DPAD_LEFT -> if (value.selection.collapsed) {
                boundaries.preceding(value.selection.min).coerceAtLeast(0)
            } else value.selection.min
            KeyEvent.KEYCODE_DPAD_RIGHT -> if (value.selection.collapsed) {
                boundaries.following(value.selection.max).takeIf { it != BreakIterator.DONE } ?: value.text.length
            } else value.selection.max
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_MOVE_HOME -> 0
            else -> value.text.length
        }
        onValueChange(value.copy(selection = TextRange(next)))
    }

    fun insert(text: String) {
        if (onInsert != null) {
            onInsert(text)
            return
        }
        val start = value.selection.min
        val end = value.selection.max
        onValueChange(TextFieldValue(value.text.replaceRange(start, end, text), TextRange(start + text.length)))
    }

    fun insertRaw(text: String) {
        if (onInsertRaw != null) {
            onInsertRaw(text)
            return
        }
        insert(text)
    }

    fun paste(text: String) {
        if (text.isEmpty()) return
        if (onPaste != null) {
            onPaste(text)
        } else {
            insert(text)
        }
    }

    fun delete() {
        if (onDelete != null) {
            onDelete()
            return
        }
        val start = value.selection.min
        val end = value.selection.max
        if (start != end) {
            onValueChange(TextFieldValue(value.text.removeRange(start, end), TextRange(start)))
        } else if (start > 0) {
            val breaker = BreakIterator.getCharacterInstance().apply { setText(value.text) }
            val previous = breaker.preceding(start).coerceAtLeast(0)
            onValueChange(TextFieldValue(value.text.removeRange(previous, start), TextRange(previous)))
        }
    }

    BoxWithConstraints(modifier.widthIn(max = 624.dp).fillMaxWidth().clipToBounds()) {
        val containerWidth = maxWidth
        val ratio = (containerWidth / 544.dp).coerceAtLeast(.1f)
        val bopomofo = mode == QuestImeMode.BOPOMOFO && layout == KeyboardLayout.LETTERS
        val terraTones = mode == QuestImeMode.TERRA_PINYIN && layout == KeyboardLayout.LETTERS
        val verticalRatio = if (maxHeight.value.isFinite()) {
            (maxHeight / (if (bopomofo || terraTones) 384.dp else 331.dp)).coerceIn(.1f, ratio)
        } else ratio
        val inputWidth = (maxWidth - (if (onClose == null) 118.dp else 194.dp) * ratio).coerceAtLeast(0.dp)
        val keyHeight = 44.dp * verticalRatio
        val gap = 8.dp * ratio
        val letterWidth = if (bopomofo) (maxWidth - 32.dp * ratio - gap * 10) / 11 else 44.dp * ratio
        val isFullPanel = layout == KeyboardLayout.EMOJI || layout == KeyboardLayout.SYMBOLS
        val isChineseMode = mode.schema != null
        val lettersReturnText = when (mode) {
            QuestImeMode.ENGLISH -> "ABC"
            QuestImeMode.BOPOMOFO -> stringResource(R.string.quest_ime_short_bopomofo)
            QuestImeMode.WUBI -> stringResource(R.string.quest_ime_short_wubi)
            QuestImeMode.CANGJIE -> stringResource(R.string.quest_ime_short_cangjie)
            QuestImeMode.QUICK -> stringResource(R.string.quest_ime_short_quick)
            QuestImeMode.STROKE -> stringResource(R.string.quest_ime_short_stroke)
            else -> stringResource(R.string.quest_ime_short_pinyin)
        }
        val rows = when (layout) {
            KeyboardLayout.LETTERS -> letterLayout.rows.map { row ->
                (if (shift) row.uppercase() else row).map(Char::toString)
            }
            KeyboardLayout.NUMBERS -> if (isChineseMode) chineseNumberRows else englishNumberRows
            KeyboardLayout.SYMBOLS, KeyboardLayout.EMOJI -> emptyList()
        }
        val candidateScroll = key(candidateRevision) { rememberLazyListState() }
        val lastVisible = candidateScroll.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
        val loadCandidates by rememberUpdatedState(onLoadCandidates)
        LaunchedEffect(candidateRevision, suggestions.size, lastVisible) {
            if (lastVisible >= 0 && lastVisible >= suggestions.size - 4) loadCandidates?.invoke()
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(bottom = if (isFullPanel) 0.dp else 16.dp * verticalRatio),
        ) {
            Box(
                Modifier.fillMaxWidth().height(48.dp * verticalRatio).background(Color(0x4F000000)),
                contentAlignment = Alignment.Center,
            ) {
                KeyboardKey(
                    label = labels.dictation,
                    width = 32.dp * ratio,
                    height = 32.dp * verticalRatio,
                    ratio = ratio,
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 18.dp * ratio),
                    icon = R.drawable.quest_keyboard_mic,
                    iconWidth = 12.dp,
                    iconHeight = 17.dp,
                    enabled = onDictation != null,
                    active = menu == KeyboardMenu.DICTATION,
                    appearance = KeyAppearance.MICROPHONE,
                    onClick = {
                        if (dictationPhase != null) {
                            if (menu == KeyboardMenu.DICTATION) changeMenu(null)
                            else {
                                changeMenu(KeyboardMenu.DICTATION)
                                onDictation?.invoke()
                            }
                        } else onDictation?.invoke()
                    },
                )
                KeyboardTextPreview(value, onValueChange, labels.input, inputWidth, verticalRatio)
                Row(
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 18.dp * ratio),
                    horizontalArrangement = Arrangement.spacedBy(8.dp * ratio),
                ) {
                    KeyboardKey(
                        label = stringResource(R.string.quest_keyboard_more),
                        width = 32.dp * ratio,
                        height = 32.dp * verticalRatio,
                        ratio = ratio,
                        text = "···",
                        active = menu != null,
                        appearance = KeyAppearance.MICROPHONE,
                    ) { changeMenu(if (menu == null || menu == KeyboardMenu.DICTATION) KeyboardMenu.FEATURES else null) }
                    if (onClose != null) {
                        KeyboardKey(
                            label = stringResource(R.string.quest_keyboard_close),
                            width = 32.dp * ratio,
                            height = 32.dp * verticalRatio,
                            ratio = ratio,
                            text = "×",
                            appearance = KeyAppearance.MICROPHONE,
                        ) {
                            menu = null
                            onClose()
                        }
                    }
                }
            }
            if (layout == KeyboardLayout.EMOJI) {
                QuestEmojiPanel(
                    ratio = ratio,
                    verticalRatio = verticalRatio,
                    returnText = lettersReturnText,
                    returnLabel = labels.letters,
                    deleteLabel = labels.delete,
                    onInsertEmoji = ::insertRaw,
                    onDelete = ::delete,
                    onReturnLetters = { layout = KeyboardLayout.LETTERS },
                    modifier = Modifier.weight(1f),
                )
            } else if (layout == KeyboardLayout.SYMBOLS) {
                QuestSymbolPanel(
                    ratio = ratio,
                    verticalRatio = verticalRatio,
                    deleteLabel = labels.delete,
                    onInsertSymbol = ::insertRaw,
                    onDelete = ::delete,
                    onReturnNumbers = { layout = KeyboardLayout.NUMBERS },
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(Modifier.height(16.dp * verticalRatio))
                val showQuickNumbers = showQuickNumberRow && layout == KeyboardLayout.LETTERS && suggestions.isEmpty()
                val isEmailSuggestionMode = suggestions.isNotEmpty() && suggestions.first().startsWith("@")
                if (layout == KeyboardLayout.NUMBERS) {
                    Spacer(Modifier.height(32.dp * verticalRatio))
                } else if (languageStatus != null && mode.schema != null && layout == KeyboardLayout.LETTERS && !isEmailSuggestionMode) {
                    Box(
                        Modifier.fillMaxWidth().height(32.dp * verticalRatio),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(languageStatus), color = Color(0xD9FFFFFF), fontSize = 13.sp)
                    }
                } else if (showQuickNumbers) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(32.dp * verticalRatio)
                            .padding(horizontal = 16.dp * ratio),
                        horizontalArrangement = Arrangement.spacedBy(6.dp * ratio),
                    ) {
                        "1234567890".forEach { digit ->
                            val digitText = digit.toString()
                            val interactions = remember { MutableInteractionSource() }
                            val pressed by interactions.collectIsPressedAsState()
                            val hovered by interactions.collectIsHoveredAsState()
                            val fill = when {
                                pressed -> Color(0x4DFFFFFF)
                                hovered -> Color(0x26FFFFFF)
                                else -> Color(0x16FFFFFF)
                            }
                            Box(
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(fill)
                                    .questKeyGesture(
                                        interactionSource = interactions,
                                        enabled = true,
                                        label = digitText,
                                        onClick = { insertRaw(digitText) },
                                    )
                                    .visionSpecularBorder(100.dp, interactions),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    digitText,
                                    color = Color(0xF5FFFFFF),
                                    fontSize = (14 * minOf(ratio, verticalRatio)).sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                } else if (suggestions.isEmpty()) {
                    Spacer(Modifier.height(32.dp * verticalRatio))
                } else if (isEmailSuggestionMode || (onCandidateIndex == null && suggestions.size > 3)) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().height(32.dp * verticalRatio),
                        contentPadding = PaddingValues(horizontal = 17.dp * ratio),
                        horizontalArrangement = Arrangement.spacedBy(8.dp * ratio),
                    ) {
                        itemsIndexed(suggestions) { index, text ->
                            val interactions = remember { MutableInteractionSource() }
                            val pressed by interactions.collectIsPressedAsState()
                            val hovered by interactions.collectIsHoveredAsState()
                            val fill = when {
                                pressed -> Color(0x48FFFFFF)
                                hovered -> Color(0x28FFFFFF)
                                index == 0 -> Color(0x220A84FF)
                                else -> Color(0x14FFFFFF)
                            }
                            Box(
                                Modifier.fillMaxHeight().clip(CircleShape).background(fill)
                                    .hoverable(interactions)
                                    .clickable(interactionSource = interactions, indication = null, role = Role.Button) {
                                        if (onSuggestion != null) {
                                            onSuggestion(text)
                                        } else {
                                            insert(text)
                                        }
                                    }
                                    .visionSpecularBorder(100.dp, interactions)
                                    .padding(horizontal = 13.dp * ratio),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text,
                                    color = Color.White,
                                    fontSize = (13 * minOf(ratio, verticalRatio)).sp,
                                    fontWeight = if (index == 0) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                } else if (onCandidateIndex != null) {
                    LazyRow(
                        state = candidateScroll,
                        modifier = Modifier.fillMaxWidth().height(32.dp * verticalRatio),
                        contentPadding = PaddingValues(horizontal = 17.dp * ratio),
                        horizontalArrangement = Arrangement.spacedBy(10.dp * ratio),
                    ) {
                        itemsIndexed(suggestions) { index, text ->
                            val interactions = remember { MutableInteractionSource() }
                            val pressed by interactions.collectIsPressedAsState()
                            val hovered by interactions.collectIsHoveredAsState()
                            val fill = when {
                                pressed -> Color(0x48FFFFFF)
                                hovered -> Color(0x24FFFFFF)
                                index == 0 -> Color(0x1CFFFFFF)
                                else -> Color(0x10FFFFFF)
                            }
                            Box(
                                Modifier.fillMaxHeight().clip(CircleShape).background(fill)
                                    .hoverable(interactions)
                                    .clickable(interactionSource = interactions, indication = null, role = Role.Button) {
                                        onCandidateIndex(index)
                                    }
                                    .visionSpecularBorder(100.dp, interactions)
                                    .padding(horizontal = 13.dp * ratio),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text,
                                    color = Color.White,
                                    fontSize = (13.5f * minOf(ratio, verticalRatio)).sp,
                                    fontWeight = if (index == 0) FontWeight.Medium else FontWeight.Normal,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 17.dp * ratio),
                        horizontalArrangement = Arrangement.spacedBy(12.dp * ratio),
                    ) {
                        repeat(3) { index ->
                            val text = suggestions.getOrNull(index)
                            Box(
                                Modifier.weight(1f).height(32.dp * verticalRatio).clip(CircleShape)
                                    .background(Color(0x0DFFFFFF))
                                    .clickable(enabled = !text.isNullOrEmpty(), role = Role.Button) {
                                        if (text != null && onSuggestion != null) {
                                            onSuggestion(text)
                                        } else if (text != null) {
                                            val at = value.selection.min
                                            val before = value.text.substring(0, at)
                                            val prefix = before.takeLastWhile { !it.isWhitespace() }
                                            if (value.selection.collapsed && prefix.isNotEmpty() &&
                                                text.startsWith(prefix, ignoreCase = true)
                                            ) {
                                                val updated = value.text.replaceRange(at - prefix.length, at, text)
                                                onValueChange(TextFieldValue(updated, TextRange(at - prefix.length + text.length)))
                                            } else {
                                                val separator = if (prefix.isNotEmpty()) " " else ""
                                                insert(separator + text)
                                            }
                                        }
                                    }.semantics {
                                        if (!text.isNullOrEmpty()) contentDescription = text
                                    }.padding(horizontal = 6.dp * ratio),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (text != null) Text(text, color = Color.White, fontSize = (13 * ratio).sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp * verticalRatio))
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp * ratio),
                    verticalArrangement = Arrangement.spacedBy(9.dp * verticalRatio),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    @Composable
                    fun KeyRow(characters: List<String>, keyWidth: Dp = letterWidth, raw: Boolean = false) {
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            characters.forEach { character ->
                                KeyboardKey(character, keyWidth, keyHeight, minOf(ratio, verticalRatio)) {
                                    if (raw) insertRaw(character) else insert(character)
                                    if (shift && autoResetShift) shift = false
                                }
                            }
                        }
                    }

                    if (bopomofo) {
                        listOf("1234567890-", "qwertyuiop", "asdfghjkl;", "zxcvbnm,./").forEach { keys ->
                            KeyRow(keys.map { bopomofoGlyph(it).toString() })
                        }
                    } else if (layout == KeyboardLayout.NUMBERS) {
                        val wideKeyWidth = ((containerWidth - 32.dp * ratio - 56.dp * ratio * 2 - gap * 7) / 6)
                            .coerceAtLeast(36.dp * ratio)
                        KeyRow(rows[0], raw = true)
                        KeyRow(rows[1], raw = true)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            KeyboardKey(
                                label = stringResource(R.string.quest_keyboard_symbols),
                                width = 56.dp * ratio,
                                height = keyHeight,
                                ratio = ratio,
                                text = "#+=",
                                appearance = KeyAppearance.FUNCTION,
                            ) {
                                layout = KeyboardLayout.SYMBOLS
                                shift = false
                            }
                            KeyRow(rows[2], keyWidth = wideKeyWidth, raw = true)
                            KeyboardKey(labels.delete, 56.dp * ratio, keyHeight, ratio,
                                icon = R.drawable.quest_keyboard_delete, iconWidth = 18.dp, iconHeight = 16.dp,
                                appearance = KeyAppearance.FUNCTION, repeatOnHold = true, onClick = ::delete)
                        }
                    } else {
                        if (terraTones) KeyRow(listOf("1", "2", "3", "4", "5"))
                        KeyRow(rows[0])
                        KeyRow(rows[1])
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            KeyboardKey(
                                labels.shift, 56.dp * ratio, keyHeight, ratio,
                                icon = R.drawable.quest_keyboard_shift, iconWidth = 19.dp, iconHeight = 16.dp,
                                active = shift,
                                appearance = KeyAppearance.FUNCTION,
                            ) {
                                if (layout != KeyboardLayout.LETTERS) layout = KeyboardLayout.LETTERS
                                shift = !shift
                            }
                            KeyRow(rows[2])
                            KeyboardKey(labels.delete, 56.dp * ratio, keyHeight, ratio,
                                icon = R.drawable.quest_keyboard_delete, iconWidth = 18.dp, iconHeight = 16.dp,
                                appearance = KeyAppearance.FUNCTION, repeatOnHold = true, onClick = ::delete)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        KeyboardKey(
                            if (layout == KeyboardLayout.NUMBERS) labels.letters else labels.numbers,
                            56.dp * ratio, keyHeight, ratio,
                            text = if (layout == KeyboardLayout.NUMBERS) lettersReturnText else "123",
                            appearance = KeyAppearance.FUNCTION,
                            active = false,
                        ) {
                            layout = if (layout == KeyboardLayout.NUMBERS) KeyboardLayout.LETTERS else KeyboardLayout.NUMBERS
                            shift = false
                        }
                        KeyboardKey(labels.emoji, 56.dp * ratio, keyHeight, ratio,
                            icon = R.drawable.quest_keyboard_emoji, iconWidth = 18.dp, iconHeight = 18.dp,
                            appearance = KeyAppearance.FUNCTION, active = false) {
                            layout = KeyboardLayout.EMOJI
                            shift = false
                        }
                        if (bopomofo) {
                            KeyboardKey(labels.delete, 56.dp * ratio, keyHeight, ratio,
                                icon = R.drawable.quest_keyboard_delete, iconWidth = 18.dp, iconHeight = 16.dp,
                                appearance = KeyAppearance.FUNCTION, repeatOnHold = true, onClick = ::delete)
                        }
                        KeyboardKey(labels.space, (if (bopomofo) 189.dp else 253.dp) * ratio, keyHeight, ratio,
                            text = if (bopomofo) "${labels.space} · ˉ" else labels.space,
                            onLongClick = onToggleLanguage, onLongClickLabel = context.getString(R.string.quest_switch_language)) { insert(" ") }
                        KeyboardKey(labels.enter, 123.dp * ratio, keyHeight, ratio, appearance = KeyAppearance.FUNCTION) {
                            if (onReturn == null) insert("\n") else onReturn()
                        }
                    }
                }
            }
        }
        val shownMenu = menu
        LaunchedEffect(shownMenu, clipboardHistoryEnabled) {
            if (clipboardHistoryEnabled && (shownMenu == KeyboardMenu.CLIPBOARD || shownMenu == KeyboardMenu.FEATURES)) {
                QuestClipboardHistory.syncFromSystem(context)
            }
        }
        AnimatedVisibility(
            visible = shownMenu != null,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .padding(top = 48.dp * verticalRatio).fillMaxHeight(),
            enter = slideInVertically(tween(220)) { it / 2 } + fadeIn(tween(160)),
            exit = slideOutVertically(tween(180)) { it / 2 } + fadeOut(tween(140)),
        ) {
            var lastMenu by remember { mutableStateOf(KeyboardMenu.FEATURES) }
            SideEffect { if (shownMenu != null) lastMenu = shownMenu }
            val current = shownMenu ?: lastMenu
            Column(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF28282C), Color(0xFF1D1D20)),
                        ),
                    ),
            ) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x26FFFFFF)))
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (current != KeyboardMenu.FEATURES) {
                        val headerTitle = when (current) {
                            KeyboardMenu.CLIPBOARD -> stringResource(R.string.quest_keyboard_clipboard)
                            KeyboardMenu.LAYOUT -> stringResource(R.string.quest_keyboard_layout)
                            KeyboardMenu.LANGUAGE -> stringResource(R.string.quest_switch_language)
                            KeyboardMenu.CURSOR -> stringResource(R.string.quest_keyboard_cursor)
                            KeyboardMenu.DICTATION -> labels.dictation
                            KeyboardMenu.FEATURES -> ""
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            KeyboardGlassPill(
                                label = "‹ ${stringResource(R.string.quest_keyboard_back)}",
                                selected = false,
                                compact = true,
                                onClick = { changeMenu(if (current == KeyboardMenu.DICTATION) null else KeyboardMenu.FEATURES) },
                            )
                            Text(
                                headerTitle,
                                color = Color(0xF5FFFFFF),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (current == KeyboardMenu.CLIPBOARD && QuestClipboardHistory.items.isNotEmpty()) {
                                KeyboardGlassPill(
                                    label = stringResource(R.string.quest_keyboard_clipboard_clear),
                                    selected = false,
                                    compact = true,
                                    onClick = { QuestClipboardHistory.clear(context) },
                                )
                            }
                        }
                    }
                    when (current) {
                        KeyboardMenu.FEATURES -> {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        stringResource(R.string.quest_keyboard_more),
                                        color = Color(0xF5FFFFFF),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Box(
                                        Modifier
                                            .clip(CircleShape)
                                            .background(Color(0x1EFFFFFF))
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                    ) {
                                        Text(
                                            stringResource(mode.title),
                                            color = Color(0xD9FFFFFF),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                if (onToggleScript != null) {
                                    KeyboardScriptToggle(
                                        isTraditional = isTraditional,
                                        onToggle = onToggleScript,
                                    )
                                }
                            }
                            Row(
                                Modifier.fillMaxWidth().padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                KeyboardFeatureCard(
                                    label = stringResource(R.string.quest_switch_language),
                                    detail = stringResource(mode.title),
                                    enabled = onSelectMode != null,
                                    modifier = Modifier.weight(1f),
                                    onClick = { menu = KeyboardMenu.LANGUAGE },
                                ) { KeyboardGlobeGlyph() }

                                KeyboardFeatureCard(
                                    label = stringResource(R.string.quest_keyboard_clipboard),
                                    detail = if (!clipboardHistoryEnabled) "已关闭"
                                    else QuestClipboardHistory.items.size.takeIf { it > 0 }?.let { "$it" }
                                        ?: stringResource(R.string.quest_keyboard_clipboard_empty).take(5),
                                    enabled = clipboardHistoryEnabled,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        if (clipboardHistoryEnabled) {
                                            QuestClipboardHistory.syncFromSystem(context)
                                            menu = KeyboardMenu.CLIPBOARD
                                        }
                                    },
                                ) { KeyboardClipboardGlyph() }

                                KeyboardFeatureCard(
                                    label = stringResource(R.string.quest_keyboard_layout),
                                    detail = if (mode == QuestImeMode.BOPOMOFO) stringResource(R.string.quest_ime_bopomofo) else letterLayout.name,
                                    enabled = true,
                                    modifier = Modifier.weight(1f),
                                    onClick = { menu = KeyboardMenu.LAYOUT },
                                ) { KeyboardLayoutGlyph() }

                                KeyboardFeatureCard(
                                    label = stringResource(R.string.quest_keyboard_cursor),
                                    detail = "← ↑ ↓ →",
                                    enabled = true,
                                    modifier = Modifier.weight(1f),
                                    onClick = { menu = KeyboardMenu.CURSOR },
                                ) { KeyboardCursorGlyph() }
                            }
                        }
                        KeyboardMenu.CLIPBOARD -> {
                            if (QuestClipboardHistory.items.isEmpty()) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color(0x14FFFFFF))
                                        .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(18.dp))
                                        .padding(horizontal = 20.dp, vertical = 28.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        stringResource(R.string.quest_keyboard_clipboard_empty),
                                        color = Color(0xA6FFFFFF),
                                        fontSize = 13.5.sp,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            } else {
                                Column(
                                    Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    QuestClipboardHistory.items.forEach { clipText ->
                                        KeyboardClipboardItem(
                                            text = clipText,
                                            pasteLabel = stringResource(R.string.quest_keyboard_clipboard_paste),
                                            onClick = {
                                                paste(clipText)
                                                menu = null
                                            },
                                        )
                                    }
                                }
                            }
                        }
                        KeyboardMenu.LAYOUT -> {
                            KeyboardSectionLabel(stringResource(R.string.quest_keyboard_layout_letters))
                            FlowRow(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (mode == QuestImeMode.BOPOMOFO) {
                                    KeyboardGlassPill(
                                        label = stringResource(R.string.quest_ime_bopomofo),
                                        selected = layout == KeyboardLayout.LETTERS,
                                        onClick = {
                                            layout = KeyboardLayout.LETTERS
                                            menu = null
                                        },
                                    )
                                } else {
                                    LetterLayout.entries.forEach { option ->
                                        KeyboardGlassPill(
                                            label = option.name,
                                            selected = layout == KeyboardLayout.LETTERS && letterLayout == option,
                                            onClick = {
                                                letterLayout = option
                                                onLetterLayoutChange?.invoke(option.name)
                                                layout = KeyboardLayout.LETTERS
                                                shift = false
                                                menu = null
                                            },
                                        )
                                    }
                                }
                            }
                            KeyboardSectionLabel(stringResource(R.string.quest_keyboard_layout_panels))
                            FlowRow(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(
                                    KeyboardLayout.NUMBERS to labels.numbers,
                                    KeyboardLayout.SYMBOLS to stringResource(R.string.quest_keyboard_symbols),
                                    KeyboardLayout.EMOJI to labels.emoji,
                                )
                                    .forEach { (option, title) ->
                                        KeyboardGlassPill(
                                            label = title,
                                            selected = layout == option,
                                            onClick = {
                                                layout = option
                                                shift = false
                                                menu = null
                                            },
                                        )
                                    }
                            }
                        }
                        KeyboardMenu.LANGUAGE -> {
                            if (languageStatus != null) KeyboardSectionLabel(stringResource(languageStatus))
                            val commonModes = availableModes.filter {
                                it in setOf(
                                    QuestImeMode.ICE_PINYIN, QuestImeMode.ENGLISH,
                                    QuestImeMode.LUNA_PINYIN, QuestImeMode.TERRA_PINYIN, QuestImeMode.BOPOMOFO,
                                )
                            }
                            val doubleModes = availableModes.filter {
                                it in setOf(
                                    QuestImeMode.DOUBLE_PINYIN, QuestImeMode.DOUBLE_FLYPY,
                                    QuestImeMode.DOUBLE_ABC, QuestImeMode.DOUBLE_MSPY,
                                    QuestImeMode.DOUBLE_PYJJ, QuestImeMode.DOUBLE_ST,
                                )
                            }
                            val shapeModes = availableModes.filter {
                                it in setOf(QuestImeMode.WUBI, QuestImeMode.CANGJIE, QuestImeMode.QUICK, QuestImeMode.STROKE)
                            }
                            val groups = listOf(
                                R.string.quest_ime_group_common to commonModes,
                                R.string.quest_ime_group_double to doubleModes,
                                R.string.quest_ime_group_shape to shapeModes,
                            ).filter { it.second.isNotEmpty() }
                            groups.forEach { (groupTitle, items) ->
                                KeyboardSectionLabel(stringResource(groupTitle))
                                FlowRow(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items.forEach { option ->
                                        KeyboardGlassPill(
                                            label = stringResource(option.title),
                                            selected = mode == option,
                                            onClick = {
                                                onSelectMode?.invoke(option)
                                                layout = KeyboardLayout.LETTERS
                                                shift = false
                                                menu = null
                                            },
                                        )
                                    }
                                }
                            }
                        }
                        KeyboardMenu.DICTATION -> KeyboardDictationPanel(
                            phase = dictationPhase ?: DictationPhase.Idle,
                            error = dictationError,
                            partialText = dictationPartialText,
                            level = dictationLevel,
                            onDictation = onDictation,
                            onPermission = onDictationPermission,
                        )
                        KeyboardMenu.CURSOR -> {
                            Row(
                                Modifier.fillMaxWidth().padding(top = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                listOf(
                                    Triple(KeyEvent.KEYCODE_MOVE_HOME, "⇤", R.string.quest_keyboard_cursor_home),
                                    Triple(KeyEvent.KEYCODE_DPAD_LEFT, "←", R.string.quest_keyboard_cursor_left),
                                    Triple(KeyEvent.KEYCODE_DPAD_UP, "↑", R.string.quest_keyboard_cursor_up),
                                    Triple(KeyEvent.KEYCODE_DPAD_DOWN, "↓", R.string.quest_keyboard_cursor_down),
                                    Triple(KeyEvent.KEYCODE_DPAD_RIGHT, "→", R.string.quest_keyboard_cursor_right),
                                    Triple(KeyEvent.KEYCODE_MOVE_END, "⇥", R.string.quest_keyboard_cursor_end),
                                ).forEach { (key, arrow, label) ->
                                    val repeatable = key != KeyEvent.KEYCODE_MOVE_HOME && key != KeyEvent.KEYCODE_MOVE_END
                                    KeyboardCursorButton(
                                        arrow = arrow,
                                        label = stringResource(label),
                                        repeatOnHold = repeatable,
                                        modifier = Modifier.weight(1f),
                                        onClick = { moveCursor(key) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyboardSectionLabel(text: String) {
    Text(
        text,
        color = Color(0x8CFFFFFF),
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 2.dp),
    )
}

@Composable
private fun KeyboardScriptToggle(
    isTraditional: Boolean,
    onToggle: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    Row(
        Modifier
            .height(30.dp)
            .clip(CircleShape)
            .background(Color(if (pressed) 0x2EFFFFFF else 0x1AFFFFFF))
            .questKeyGesture(
                interactionSource = interactions,
                enabled = true,
                label = stringResource(R.string.quest_keyboard_script),
                onClick = onToggle,
            )
            .visionSpecularBorder(100.dp, interactions)
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(
            false to stringResource(R.string.quest_keyboard_simplified),
            true to stringResource(R.string.quest_keyboard_traditional),
        ).forEach { (trad, text) ->
            val selected = isTraditional == trad
            Box(
                Modifier
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(if (selected) Color(0x3DFFFFFF) else Color.Transparent)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text,
                    color = if (selected) Color.White else Color(0x99FFFFFF),
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
private fun KeyboardDictationPanel(
    phase: DictationPhase,
    error: Int,
    partialText: String,
    level: Float,
    onDictation: (() -> Unit)?,
    onPermission: (() -> Unit)?,
) {
    val status = when (phase) {
        DictationPhase.Idle -> R.string.quest_dictation_idle
        DictationPhase.NeedsPermission -> R.string.quest_dictation_permission
        DictationPhase.Starting -> R.string.quest_dictation_starting
        DictationPhase.Listening -> R.string.quest_dictation_listening
        DictationPhase.Processing -> R.string.quest_dictation_processing
        DictationPhase.Finished -> R.string.quest_dictation_finished
        DictationPhase.Error -> error
    }
    val busy = phase == DictationPhase.Starting || phase == DictationPhase.Processing
    val listening = phase == DictationPhase.Listening
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0x14FFFFFF))
            .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(18.dp))
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (busy) {
                CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
            } else {
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (listening) Color(0x40FF453A) else Color(0x1FFFFFFF)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(painterResource(R.drawable.quest_keyboard_mic), null, Modifier.size(14.dp))
                }
            }
            Text(
                stringResource(status),
                color = Color(0xF5FFFFFF),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
            if (listening) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.height(18.dp),
                ) {
                    listOf(0.55f, 1.0f, 0.75f, 0.9f, 0.5f).forEach { weight ->
                        val barHeight = (4f + (level.coerceIn(0f, 1f) * weight * 14f)).dp
                        Box(
                            Modifier
                                .width(3.dp)
                                .height(barHeight)
                                .clip(CircleShape)
                                .background(Color(0xFF64D2FF)),
                        )
                    }
                }
            }
        }
        if (partialText.isNotEmpty()) {
            Text(
                partialText,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
        if (!busy) {
            val needsPermission = phase == DictationPhase.NeedsPermission
            val label = stringResource(when {
                needsPermission -> R.string.quest_dictation_allow
                listening -> R.string.quest_dictation_stop
                else -> R.string.quest_dictation_start
            })
            KeyboardGlassPill(
                label = label,
                selected = listening,
                onClick = { if (needsPermission) onPermission?.invoke() else onDictation?.invoke() },
            )
        }
    }
}

@Composable
private fun KeyboardFeatureCard(
    label: String,
    detail: String?,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val focused by interactions.collectIsFocusedAsState()
    val pressed by interactions.collectIsPressedAsState()
    val cardFill by animateColorAsState(
        Color.White.copy(
            alpha = when {
                !enabled -> 0.05f
                pressed -> 0.28f
                hovered || focused -> 0.20f
                else -> 0.12f
            },
        ),
        label = "KeyboardFeatureCardFill",
    )
    Column(
        modifier
            .height(112.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(cardFill)
            .questKeyGesture(
                interactionSource = interactions,
                enabled = enabled,
                label = label,
                allowScroll = true,
                onClick = onClick,
            )
            .visionSpecularBorder(18.dp, interactions)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (enabled) 0.14f else 0.06f)),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.graphicsLayer { alpha = if (enabled) 1f else 0.38f }) {
                icon()
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                label,
                color = Color(0xF5FFFFFF).copy(alpha = if (enabled) 1f else 0.4f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            if (detail != null) {
                Text(
                    detail,
                    color = Color(0x99FFFFFF).copy(alpha = if (enabled) 1f else 0.4f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun KeyboardCursorButton(
    arrow: String,
    label: String,
    repeatOnHold: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val pressed by interactions.collectIsPressedAsState()
    val fill by animateColorAsState(
        Color.White.copy(
            alpha = when {
                pressed -> 0.32f
                hovered -> 0.22f
                else -> 0.12f
            },
        ),
        label = "KeyboardCursorBtnFill",
    )
    Column(
        modifier
            .height(92.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(fill)
            .questKeyGesture(
                interactionSource = interactions,
                enabled = true,
                label = label,
                repeatOnHold = repeatOnHold,
                allowScroll = true,
                onClick = onClick,
            )
            .visionSpecularBorder(18.dp, interactions)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(arrow, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        Text(
            label,
            color = Color(0xB3FFFFFF),
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun KeyboardGlassPill(
    label: String,
    selected: Boolean,
    compact: Boolean = false,
    onClick: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val focused by interactions.collectIsFocusedAsState()
    val pressed by interactions.collectIsPressedAsState()
    val fill by animateColorAsState(
        when {
            selected && pressed -> Color(0xCC0A84FF)
            selected && (hovered || focused) -> Color(0xB30A84FF)
            selected -> Color(0x8C0A84FF)
            pressed -> Color(0x40FFFFFF)
            hovered || focused -> Color(0x26FFFFFF)
            else -> Color(0x16FFFFFF)
        },
        label = "KeyboardGlassPillFill",
    )
    Row(
        Modifier
            .height(if (compact) 32.dp else 36.dp)
            .clip(RoundedCornerShape(if (compact) 16.dp else 12.dp))
            .background(fill)
            .questKeyGesture(
                interactionSource = interactions,
                enabled = true,
                label = label,
                allowScroll = true,
                onClick = onClick,
            )
            .visionSpecularBorder(if (compact) 16.dp else 12.dp, interactions)
            .padding(horizontal = if (compact) 12.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (selected) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(Color.White))
        }
        Text(
            label,
            color = Color(0xF5FFFFFF),
            fontSize = if (compact) 12.5.sp else 13.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
        )
    }
}

@Composable
private fun KeyboardClipboardItem(
    text: String,
    pasteLabel: String,
    onClick: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val focused by interactions.collectIsFocusedAsState()
    val pressed by interactions.collectIsPressedAsState()
    val fill by animateColorAsState(
        Color.White.copy(
            alpha = when {
                pressed -> 0.28f
                hovered || focused -> 0.20f
                else -> 0.12f
            },
        ),
        label = "KeyboardClipboardItemFill",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(fill)
            .questKeyGesture(
                interactionSource = interactions,
                enabled = true,
                label = text,
                allowScroll = true,
                onClick = onClick,
            )
            .visionSpecularBorder(14.dp, interactions)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text.replace('\n', ' '),
            color = Color(0xF5FFFFFF),
            fontSize = 13.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(pasteLabel, color = Color(0x99FFFFFF), fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun KeyboardClipboardGlyph() {
    androidx.compose.foundation.Canvas(Modifier.size(22.dp)) {
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(
            width = 1.8.dp.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
            join = androidx.compose.ui.graphics.StrokeJoin.Round,
        )
        val ink = Color(0xF5FFFFFF)
        // Board body
        drawRoundRect(
            color = ink,
            topLeft = Offset(size.width * 0.18f, size.height * 0.18f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.64f, size.height * 0.72f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.5.dp.toPx()),
            style = stroke,
        )
        // Top clip
        drawRoundRect(
            color = ink,
            topLeft = Offset(size.width * 0.35f, size.height * 0.08f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.30f, size.height * 0.16f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()),
            style = stroke,
        )
        // Text lines
        drawLine(ink, Offset(size.width * 0.32f, size.height * 0.46f), Offset(size.width * 0.68f, size.height * 0.46f), strokeWidth = 1.6.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(ink, Offset(size.width * 0.32f, size.height * 0.66f), Offset(size.width * 0.58f, size.height * 0.66f), strokeWidth = 1.6.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
    }
}

@Composable
private fun KeyboardLayoutGlyph() {
    androidx.compose.foundation.Canvas(Modifier.size(22.dp)) {
        val ink = Color(0xF5FFFFFF)
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.8.dp.toPx())
        drawRoundRect(
            color = ink,
            topLeft = Offset(size.width * 0.08f, size.height * 0.22f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.84f, size.height * 0.56f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.5.dp.toPx()),
            style = stroke,
        )
        for (col in 0..2) {
            val x = size.width * (0.26f + col * 0.24f)
            drawCircle(ink, radius = 1.4.dp.toPx(), center = Offset(x, size.height * 0.43f))
        }
        drawLine(
            ink,
            Offset(size.width * 0.30f, size.height * 0.62f),
            Offset(size.width * 0.70f, size.height * 0.62f),
            strokeWidth = 1.8.dp.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
    }
}

@Composable
private fun KeyboardCursorGlyph() {
    androidx.compose.foundation.Canvas(Modifier.size(22.dp)) {
        val ink = Color(0xF5FFFFFF)
        val w = 1.8.dp.toPx()
        val c = Offset(size.width / 2f, size.height / 2f)
        val arm = size.width * 0.36f
        val tip = size.width * 0.13f
        // Horizontal & vertical axes
        drawLine(ink, Offset(c.x - arm, c.y), Offset(c.x + arm, c.y), strokeWidth = w, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(ink, Offset(c.x, c.y - arm), Offset(c.x, c.y + arm), strokeWidth = w, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        // Left & right chevrons
        drawLine(ink, Offset(c.x - arm, c.y), Offset(c.x - arm + tip, c.y - tip), strokeWidth = w, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(ink, Offset(c.x - arm, c.y), Offset(c.x - arm + tip, c.y + tip), strokeWidth = w, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(ink, Offset(c.x + arm, c.y), Offset(c.x + arm - tip, c.y - tip), strokeWidth = w, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(ink, Offset(c.x + arm, c.y), Offset(c.x + arm - tip, c.y + tip), strokeWidth = w, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    }
}

@Composable
private fun KeyboardGlobeGlyph() {
    androidx.compose.foundation.Canvas(Modifier.size(22.dp)) {
        val ink = Color(0xF5FFFFFF)
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.7.dp.toPx())
        val r = size.minDimension * 0.40f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(ink, radius = r, center = c, style = stroke)
        drawOval(
            color = ink,
            topLeft = Offset(c.x - r * 0.48f, c.y - r),
            size = androidx.compose.ui.geometry.Size(r * 0.96f, r * 2f),
            style = stroke,
        )
        drawLine(ink, Offset(c.x - r, c.y), Offset(c.x + r, c.y), strokeWidth = 1.6.dp.toPx())
    }
}

@Composable
private fun KeyboardTextPreview(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    label: String,
    maxWidth: Dp,
    ratio: Float,
) {
    val style = TextStyle(color = Color.White, fontSize = (13 * ratio).sp)
    val textMeasurer = rememberTextMeasurer()
    val line = value.text.replace('\n', ' ')
    val layout = textMeasurer.measure(line, style, maxLines = 1, softWrap = false)
    val selectionChanged by rememberUpdatedState { selection: TextRange ->
        onValueChange(value.copy(selection = selection, composition = null))
    }
    val caretX = layout.getCursorRect(value.selection.end.coerceIn(0, value.text.length)).left
    val density = LocalDensity.current
    val textWidth = with(density) { layout.size.width.toDp() + 2.dp * ratio }
    val scroll = rememberScrollState()
    LaunchedEffect(caretX, scroll.viewportSize, scroll.maxValue) {
        if (!value.selection.collapsed || scroll.viewportSize <= 0) return@LaunchedEffect
        val target = caretX.toInt()
        val viewportEnd = scroll.value + scroll.viewportSize - 3
        if (target > viewportEnd) scroll.scrollTo(target - scroll.viewportSize + 3)
        else if (target < scroll.value) scroll.scrollTo(target)
    }
    Box(Modifier.widthIn(max = maxWidth).horizontalScroll(scroll), contentAlignment = Alignment.Center) {
        Box(
            Modifier.width(textWidth).height(20.dp * ratio)
                .semantics(mergeDescendants = true) {
                    contentDescription = label
                    textSelectionRange = value.selection
                    setSelection { start, end, _ ->
                        if (start !in 0..line.length || end !in 0..line.length) false
                        else {
                            selectionChanged(TextRange(start, end))
                            true
                        }
                    }
                }
                .pointerInput(layout) {
                    detectTapGestures { position ->
                        selectionChanged(TextRange(layout.getOffsetForPosition(Offset(position.x, 0f))))
                    }
                }
                .drawWithContent {
                    drawContent()
                    if (value.selection.collapsed) {
                        val x = caretX.coerceIn(0f, (size.width - 1.dp.toPx()).coerceAtLeast(0f)) + .5.dp.toPx()
                        drawLine(Color.White, Offset(x, 0f), Offset(x, size.height), (1.dp * ratio).toPx())
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(line, style = style, maxLines = 1, softWrap = false)
        }
    }
}

private enum class KeyAppearance(val fill: Color) {
    STANDARD(Color(0x26FFFFFF)),
    FUNCTION(Color(0x26000000)),
    MICROPHONE(Color(0x1AFFFFFF)),
}

internal val LocalQuestImeHoverFeedback = staticCompositionLocalOf<(() -> Unit)?> { null }

@Composable
internal fun Modifier.questKeyGesture(
    interactionSource: MutableInteractionSource,
    enabled: Boolean,
    label: String,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    repeatOnHold: Boolean = false,
    allowScroll: Boolean = false,
    onClick: () -> Unit,
): Modifier {
    val feedback = LocalQuestImeHoverFeedback.current
    if (feedback != null && enabled) {
        LaunchedEffect(interactionSource, feedback) {
            interactionSource.interactions.collect { if (it is HoverInteraction.Enter) feedback() }
        }
    }
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)
    val hasLongClick = onLongClick != null
    return this
        .hoverable(interactionSource = interactionSource, enabled = enabled)
        .semantics {
            role = Role.Button
            contentDescription = label
            if (enabled) {
                onClick(label = label) {
                    currentOnClick()
                    true
                }
                if (hasLongClick) {
                    onLongClick(label = onLongClickLabel) {
                        currentOnLongClick?.invoke()
                        true
                    }
                }
            }
        }
        .pointerInput(enabled, interactionSource, repeatOnHold, hasLongClick, allowScroll) {
            if (!enabled) return@pointerInput
            val slopPx = 16.dp.toPx()
            coroutineScope {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!allowScroll) down.consume()
                    val press = PressInteraction.Press(down.position)
                    interactionSource.tryEmit(press)
                    var inside = true
                    var longTriggered = false
                    var repeated = false

                    val holdJob = when {
                        repeatOnHold -> launch {
                            delay(420L)
                            while (true) {
                                repeated = true
                                currentOnClick()
                                delay(65L)
                            }
                        }
                        hasLongClick -> launch {
                            delay(550L)
                            longTriggered = true
                            currentOnLongClick?.invoke()
                        }
                        else -> null
                    }

                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                            if (change == null) {
                                inside = false
                                break
                            }
                            if (allowScroll && change.isConsumed) {
                                inside = false
                                holdJob?.cancel()
                                break
                            }
                            val pos = change.position
                            val nowInside = pos.x >= -slopPx && pos.x <= size.width + slopPx &&
                                pos.y >= -slopPx && pos.y <= size.height + slopPx
                            if (!nowInside) {
                                inside = false
                                holdJob?.cancel()
                            }
                            if (change.changedToUpIgnoreConsumed()) {
                                if (!allowScroll) change.consume()
                                break
                            }
                            if (!change.pressed) {
                                inside = false
                                break
                            }
                            if (!allowScroll) change.consume()
                        }
                    } finally {
                        holdJob?.cancel()
                        interactionSource.tryEmit(
                            if (inside) PressInteraction.Release(press) else PressInteraction.Cancel(press),
                        )
                    }

                    if (inside && !longTriggered && !repeated) {
                        currentOnClick()
                    }
                }
            }
        }
}

@Composable
private fun KeyboardKey(
    label: String,
    width: Dp,
    height: Dp,
    ratio: Float,
    modifier: Modifier = Modifier,
    text: String = label,
    icon: Int? = null,
    iconWidth: Dp = 18.dp,
    iconHeight: Dp = 18.dp,
    enabled: Boolean = true,
    active: Boolean = false,
    appearance: KeyAppearance = KeyAppearance.STANDARD,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    repeatOnHold: Boolean = false,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val hovered by source.collectIsHoveredAsState()
    val fill = when {
        !enabled -> appearance.fill.copy(alpha = appearance.fill.alpha * 0.45f)
        pressed -> if (appearance == KeyAppearance.FUNCTION) Color(0x4DFFFFFF) else Color(0x5EFFFFFF)
        active -> Color(0x55FFFFFF)
        hovered -> if (appearance == KeyAppearance.FUNCTION) Color(0x3D000000) else Color(0x36FFFFFF)
        else -> appearance.fill
    }
    Box(
        modifier.size(width, height)
            .clip(CircleShape).background(fill)
            .questKeyGesture(
                interactionSource = source,
                enabled = enabled,
                label = label,
                onLongClick = onLongClick,
                onLongClickLabel = onLongClickLabel,
                repeatOnHold = repeatOnHold,
                onClick = onClick,
            )
            .visionSpecularBorder(100.dp, source)
            .semantics {
                if (active) selected = true
            },
        contentAlignment = Alignment.Center,
    ) {
        if (icon == null) {
            Text(text, color = Color.White, fontSize = (if (width == height) 17 * ratio else 15 * ratio).sp,
                lineHeight = (18 * ratio).sp, textAlign = TextAlign.Center, maxLines = 1)
        } else {
            Image(painterResource(icon), null, Modifier.size(iconWidth * ratio, iconHeight * ratio))
        }
    }
}
