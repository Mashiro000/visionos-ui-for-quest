package dev.questui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal enum class QuestSymbolCategory(
    val titleRes: Int,
    val tabBadge: String?,
    val items: List<String>,
) {
    RECENT(R.string.quest_symbol_cat_recent, null, emptyList()),
    COMMON(
        R.string.quest_symbol_cat_common,
        "常用",
        listOf(
            ".", ",", "。", "，", "、", "：", "；", "？", "！", "~",
            "[", "]", "{", "}", "#", "%", "^", "*", "+", "=",
            "_", "\\", "|", "<", ">", "`", "$", "€", "£", "¥",
            "(", ")", "（", "）", "【", "】", "《", "》", "“", "”",
            "‘", "’", "「", "」", "—", "——", "…", "……", "·", "•",
            "@", "&", "/", "-", "±", "×", "÷", "°", "℃", "‰",
            "№", "©", "®", "™", "★", "☆", "♥", "✔", "✘", "→",
        ),
    ),
    CHINESE(
        R.string.quest_symbol_cat_chinese,
        "中",
        listOf(
            "。", "，", "、", "；", "：", "？", "！", "“", "”", "‘",
            "’", "（", "）", "【", "】", "《", "》", "〈", "〉", "「",
            "」", "『", "』", "〔", "〕", "〖", "〗", "〘", "〙", "〚",
            "〛", "——", "……", "—", "…", "·", "～", "￥", "％", "＃",
            "＠", "＆", "＊", "＋", "－", "＝", "．", "：", "；", "‼",
            "⁉", "⁈", "⁇", "〃", "々", "〆", "〇", "〒", "〓", "〜",
            "〝", "〞", "〟", "〰", "〽", "《》", "【】", "（）", "“”", "「」",
            "『』", "〔〕", "〈〉", "‘’", "﹁", "﹂", "﹃", "﹄", "︙", "︱",
            "︻", "︼", "︵", "︶", "︷", "︸", "︹", "︺", "︿", "﹀",
            "︽", "︾", "﹏", "︐", "︑", "︒", "︔", "︕", "︖",
        ),
    ),
    ENGLISH(
        R.string.quest_symbol_cat_english,
        "En",
        listOf(
            ".", ",", ";", ":", "!", "?", "'", "\"", "`", "~",
            "@", "#", "$", "%", "^", "&", "*", "(", ")", "-",
            "_", "=", "+", "[", "]", "{", "}", "\\", "|", "/",
            "<", ">", "...", "--", "::", "->", "=>", "!=", "==", "<=",
            ">=", "&&", "||", "++", "??", "?.", "//", "/*", "*/", "<>",
            "‐", "–", "—", "―", "‖", "‘", "’", "“", "”", "‚",
            "„", "‹", "›", "•", "‣", "․", "‥", "…", "‧", "′",
            "″", "‴", "‾", "‿", "⁀", "⁄", "¡", "¿", "‽", "※",
            "⌘", "⌥", "⌃", "⇧", "⇪", "⇥", "⇤", "↩", "⌫", "⌦",
            "⎋", "⌨", "␣", "⏏",
        ),
    ),
    MATH(
        R.string.quest_symbol_cat_math,
        "∑",
        listOf(
            "+", "-", "×", "÷", "=", "≠", "≈", "≡", "≤", "≥",
            "≦", "≧", "≮", "≯", "±", "∓", "∞", "√", "∛", "∜",
            "∑", "∏", "∫", "∬", "∭", "∮", "∂", "∆", "∇", "π",
            "°", "′", "″", "‰", "‱", "％", "∝", "∈", "∉", "∋",
            "⊂", "⊃", "⊄", "⊅", "⊆", "⊇", "∪", "∩", "∅", "∀",
            "∃", "∄", "∴", "∵", "∷", "∠", "∟", "⊿", "⊥", "∥",
            "∦", "≅", "≌", "≒", "∼", "∽", "⊕", "⊖", "⊗", "⊙",
            "¬", "∧", "∨", "⇒", "⇔", "㏑", "㏒", "½", "⅓", "⅔",
            "¼", "¾", "⅕", "⅖", "⅗", "⅘", "⅙", "⅚", "⅛", "⅜",
            "⅝", "⅞", "⅟",
        ),
    ),
    NUMBERS(
        R.string.quest_symbol_cat_numbers,
        "①",
        listOf(
            "⓪", "①", "②", "③", "④", "⑤", "⑥", "⑦", "⑧", "⑨",
            "⑩", "⑪", "⑫", "⑬", "⑭", "⑮", "⑯", "⑰", "⑱", "⑲",
            "⑳", "⓿", "❶", "❷", "❸", "❹", "❺", "❻", "❼", "❽",
            "❾", "❿", "⓫", "⓬", "⓭", "⓮", "⓯", "⓰", "⓱", "⓲",
            "⓳", "⓴", "⑴", "⑵", "⑶", "⑷", "⑸", "⑹", "⑺", "⑻",
            "⑼", "⑽", "⑾", "⑿", "⒀", "⒁", "⒂", "⒃", "⒄", "⒅",
            "⒆", "⒇", "⒈", "⒉", "⒊", "⒋", "⒌", "⒍", "⒎", "⒏",
            "⒐", "⒑", "㈠", "㈡", "㈢", "㈣", "㈤", "㈥", "㈦", "㈧",
            "㈨", "㈩", "㊀", "㊁", "㊂", "㊃", "㊄", "㊅", "㊆", "㊇",
            "㊈", "㊉", "Ⅰ", "Ⅱ", "Ⅲ", "Ⅳ", "Ⅴ", "Ⅵ", "Ⅶ", "Ⅷ",
            "Ⅸ", "Ⅹ", "Ⅺ", "Ⅻ", "Ⅼ", "Ⅽ", "Ⅾ", "Ⅿ", "ⅰ", "ⅱ",
            "ⅲ", "ⅳ", "ⅴ", "ⅵ", "ⅶ", "ⅷ", "ⅸ", "ⅹ", "ⅺ", "ⅻ",
            "⁰", "¹", "²", "³", "⁴", "⁵", "⁶", "⁷", "⁸", "⁹",
            "⁺", "⁻", "⁼", "⁽", "⁾", "₀", "₁", "₂", "₃", "₄",
            "₅", "₆", "₇", "₈", "₉", "₊", "₋", "₌", "₍", "₎",
        ),
    ),
    ARROWS(
        R.string.quest_symbol_cat_arrows,
        "→",
        listOf(
            "←", "→", "↑", "↓", "↔", "↕", "↖", "↗", "↘", "↙",
            "⇐", "⇒", "⇑", "⇓", "⇔", "⇕", "⇖", "⇗", "⇘", "⇙",
            "↩", "↪", "↫", "↬", "↰", "↱", "↲", "↳", "↴", "↵",
            "↶", "↷", "↺", "↻", "⇄", "⇅", "⇆", "⇇", "⇈", "⇉",
            "⇊", "⇋", "⇌", "↼", "↽", "↾", "↿", "⇀", "⇁", "⇂",
            "⇃", "↤", "↥", "↦", "↧", "↞", "↟", "↠", "↡", "⇠",
            "⇡", "⇢", "⇣", "⇞", "⇟", "⇚", "⇛", "⇜", "⇝", "➔",
            "➜", "➤", "➥", "➦", "▲", "▼", "◀", "▶", "◁", "▷",
            "△", "▽", "▸", "▹", "◂", "◃", "▴", "▾",
        ),
    ),
    CURRENCY(
        R.string.quest_symbol_cat_currency,
        "¥",
        listOf(
            "¥", "￥", "$", "€", "£", "₩", "₹", "₽", "¢", "₿",
            "฿", "₫", "₱", "₴", "₺", "₦", "₪", "₡", "₣", "₤",
            "₮", "₭", "₲", "₵", "₸", "¤", "℃", "℉", "°", "％",
            "‰", "‱", "㎡", "㎥", "㎜", "㎟", "㎣", "㎝", "㎠", "㎤",
            "㎞", "㎢", "㎦", "㎎", "㎏", "㎖", "㎗", "㏄", "㎐", "㎑",
            "㎒", "㎓", "㎃", "㎄", "㎷", "㎸", "㎽", "㎾", "㎿", "㎩",
            "㎪", "㎫", "㎬", "㎧", "㎨", "㎰", "㎱", "㎲", "㎳", "㎚",
            "㎅", "㎆", "㎇", "㏈", "㏐", "㏓", "㏗", "Ω", "μ", "Å",
            "№", "©", "®", "℗", "℠", "™", "℡", "§", "¶", "†",
            "‡",
        ),
    ),
    GREEK(
        R.string.quest_symbol_cat_greek,
        "α",
        listOf(
            "α", "β", "γ", "δ", "ε", "ζ", "η", "θ", "ι", "κ",
            "λ", "μ", "ν", "ξ", "ο", "π", "ρ", "σ", "τ", "υ",
            "φ", "χ", "ψ", "ω", "Α", "Β", "Γ", "Δ", "Ε", "Ζ",
            "Η", "Θ", "Ι", "Κ", "Λ", "Μ", "Ν", "Ξ", "Ο", "Π",
            "Ρ", "Σ", "Τ", "Υ", "Φ", "Χ", "Ψ", "Ω", "ā", "á",
            "ǎ", "à", "ō", "ó", "ǒ", "ò", "ē", "é", "ě", "è",
            "ī", "í", "ǐ", "ì", "ū", "ú", "ǔ", "ù", "ü", "ǖ",
            "ǘ", "ǚ", "ǜ", "а", "б", "в", "г", "д", "е", "ё",
            "ж", "з", "и", "й", "к", "л", "м", "н", "о", "п",
            "р", "с", "т", "у", "ф", "х", "ц", "ч", "ш", "щ",
            "ъ", "ы", "ь", "э", "ю", "я",
        ),
    ),
    SHAPES(
        R.string.quest_symbol_cat_shapes,
        "★",
        listOf(
            "★", "☆", "✦", "✧", "✩", "✪", "✫", "✬", "✭", "✮",
            "✯", "✰", "✱", "✲", "✳", "✴", "✵", "✶", "✷", "✸",
            "✹", "✺", "✻", "✼", "✽", "✾", "✿", "❀", "❁", "❂",
            "❃", "❄", "❅", "❆", "❇", "❈", "❉", "❊", "❋", "●",
            "○", "◉", "◎", "◯", "◌", "◍", "◐", "◑", "◒", "◓",
            "■", "□", "▢", "▣", "▤", "▥", "▦", "▧", "▨", "▩",
            "▪", "▫", "▬", "▭", "◆", "◇", "◈", "◊", "▲", "△",
            "▼", "▽", "◀", "◁", "▶", "▷", "▀", "▄", "█", "░",
            "▒", "▓", "♥", "♡", "♠", "♤", "♣", "♧", "♦", "♢",
            "♔", "♕", "♖", "♗", "♘", "♙", "♚", "♛", "♜", "♝",
            "♞", "♟", "⚀", "⚁", "⚂", "⚃", "⚄", "⚅", "♩", "♪",
            "♫", "♬", "♭", "♮", "♯", "☀", "☁", "☂", "☃", "☄",
            "♂", "♀", "⚧", "♈", "♉", "♊", "♋", "♌", "♍", "♎",
            "♏", "♐", "♑", "♒", "♓", "☰", "☱", "☲", "☳", "☴",
            "☵", "☶", "☷", "☯", "☮", "☢", "☣", "⚠", "⚡", "♻",
            "✔", "✘", "✓", "✗", "☐", "☑", "☒", "☎", "☏", "※",
            "❖",
        ),
    ),
}

@Composable
internal fun QuestSymbolPanel(
    ratio: Float,
    verticalRatio: Float,
    deleteLabel: String,
    onInsertSymbol: (String) -> Unit,
    onDelete: () -> Unit,
    onReturnNumbers: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { QuestImeRecents.ensureLoaded(context) }

    var selectedCategory by rememberSaveable { mutableStateOf(QuestSymbolCategory.COMMON) }
    val gridState = rememberLazyGridState()
    LaunchedEffect(selectedCategory) {
        gridState.scrollToItem(0)
    }

    val displayedItems = remember(selectedCategory, QuestImeRecents.symbols.toList()) {
        if (selectedCategory == QuestSymbolCategory.RECENT) {
            QuestImeRecents.symbols.toList()
        } else {
            selectedCategory.items
        }
    }

    val scale = minOf(ratio, verticalRatio)

    Column(
        modifier
            .fillMaxWidth()
            .padding(top = 8.dp * verticalRatio, bottom = 8.dp * verticalRatio),
    ) {
        Text(
            text = stringResource(selectedCategory.titleRes),
            color = Color(0xEBFFFFFF),
            fontSize = (13.5f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 20.dp * ratio, vertical = 2.dp * verticalRatio),
        )
        Spacer(Modifier.height(6.dp * verticalRatio))
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            if (displayedItems.isEmpty()) {
                Text(
                    text = stringResource(R.string.quest_panel_recent_empty),
                    color = Color(0x8CFFFFFF),
                    fontSize = (13f * scale).sp,
                )
            } else {
                LazyHorizontalGrid(
                    rows = GridCells.Fixed(3),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp * ratio),
                    horizontalArrangement = Arrangement.spacedBy(8.dp * ratio),
                    verticalArrangement = Arrangement.spacedBy(8.dp * verticalRatio),
                ) {
                    items(displayedItems) { symbol ->
                        SymbolGridCell(
                            symbol = symbol,
                            ratio = ratio,
                            scale = scale,
                            onClick = {
                                QuestImeRecents.recordSymbol(context, symbol)
                                onInsertSymbol(symbol)
                            },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp * verticalRatio))
        Row(
            Modifier
                .fillMaxWidth()
                .height(38.dp * verticalRatio)
                .padding(horizontal = 16.dp * ratio),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            PanelReturnButton(
                text = "123",
                label = stringResource(R.string.quest_keyboard_back),
                ratio = ratio,
                verticalRatio = verticalRatio,
                onClick = onReturnNumbers,
            )
            Row(
                Modifier.weight(1f).padding(horizontal = 6.dp * ratio),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QuestSymbolCategory.entries.forEach { category ->
                    SymbolCategoryTab(
                        category = category,
                        selected = selectedCategory == category,
                        ratio = ratio,
                        verticalRatio = verticalRatio,
                        onClick = { selectedCategory = category },
                    )
                }
            }
            PanelDeleteButton(
                label = deleteLabel,
                ratio = ratio,
                verticalRatio = verticalRatio,
                onDelete = onDelete,
            )
        }
    }
}

@Composable
private fun SymbolGridCell(
    symbol: String,
    ratio: Float,
    scale: Float,
    onClick: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val hovered by interactions.collectIsHoveredAsState()
    val fill = when {
        pressed -> Color(0x52FFFFFF)
        hovered -> Color(0x2EFFFFFF)
        else -> Color(0x1CFFFFFF)
    }
    val cellWidth = if (symbol.length >= 2) 58.dp * ratio else 48.dp * ratio
    Box(
        Modifier
            .width(cellWidth)
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp * scale))
            .background(fill)
            .questKeyGesture(
                interactionSource = interactions,
                enabled = true,
                label = symbol,
                allowScroll = true,
                onClick = onClick,
            )
            .visionSpecularBorder(12.dp * scale, interactions),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            color = Color.White,
            fontSize = ((if (symbol.length >= 2) 15f else 18f) * scale).sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
private fun SymbolCategoryTab(
    category: QuestSymbolCategory,
    selected: Boolean,
    ratio: Float,
    verticalRatio: Float,
    onClick: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val hovered by interactions.collectIsHoveredAsState()
    val fill = when {
        pressed -> Color(0x45FFFFFF)
        selected -> Color(0x33FFFFFF)
        hovered -> Color(0x1EFFFFFF)
        else -> Color.Transparent
    }
    val size = 32.dp * minOf(ratio, verticalRatio)
    val label = stringResource(category.titleRes)
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(fill)
            .questKeyGesture(
                interactionSource = interactions,
                enabled = true,
                label = label,
                onClick = onClick,
            )
            .semantics { if (selected) this.selected = true },
        contentAlignment = Alignment.Center,
    ) {
        val tint = if (selected) Color.White else Color(0xB8FFFFFF)
        if (category == QuestSymbolCategory.RECENT) {
            PanelClockGlyph(tint = tint, size = 16.dp * minOf(ratio, verticalRatio))
        } else {
            val badge = category.tabBadge.orEmpty()
            val fontSize = when {
                badge.length >= 2 -> 10.5f
                else -> 13f
            }
            Text(
                text = badge,
                color = tint,
                fontSize = (fontSize * minOf(ratio, verticalRatio)).sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun PanelReturnButton(
    text: String,
    label: String,
    ratio: Float,
    verticalRatio: Float,
    onClick: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val hovered by interactions.collectIsHoveredAsState()
    val fill = when {
        pressed -> Color(0x42FFFFFF)
        hovered -> Color(0x26FFFFFF)
        else -> Color.Transparent
    }
    Box(
        Modifier
            .height(34.dp * verticalRatio)
            .widthIn(min = 48.dp * ratio)
            .clip(CircleShape)
            .background(fill)
            .questKeyGesture(
                interactionSource = interactions,
                enabled = true,
                label = label,
                onClick = onClick,
            )
            .padding(horizontal = 10.dp * ratio),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = Color(0xEBFFFFFF),
            fontSize = (14f * minOf(ratio, verticalRatio)).sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
internal fun PanelDeleteButton(
    label: String,
    ratio: Float,
    verticalRatio: Float,
    onDelete: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val hovered by interactions.collectIsHoveredAsState()
    val fill = when {
        pressed -> Color(0x42FFFFFF)
        hovered -> Color(0x26FFFFFF)
        else -> Color.Transparent
    }
    val scale = minOf(ratio, verticalRatio)
    Box(
        Modifier
            .size(width = 44.dp * ratio, height = 34.dp * verticalRatio)
            .clip(CircleShape)
            .background(fill)
            .questKeyGesture(
                interactionSource = interactions,
                enabled = true,
                label = label,
                repeatOnHold = true,
                onClick = onDelete,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painterResource(R.drawable.quest_keyboard_delete),
            contentDescription = null,
            modifier = Modifier.size(18.dp * scale, 16.dp * scale),
        )
    }
}

@Composable
internal fun PanelClockGlyph(tint: Color, size: androidx.compose.ui.unit.Dp) {
    Canvas(Modifier.size(size)) {
        val w = 1.5.dp.toPx()
        val r = this.size.minDimension * 0.42f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        drawCircle(tint, radius = r, center = c, style = Stroke(width = w))
        drawLine(tint, c, Offset(c.x, c.y - r * 0.56f), strokeWidth = w, cap = StrokeCap.Round)
        drawLine(tint, c, Offset(c.x + r * 0.42f, c.y + r * 0.22f), strokeWidth = w, cap = StrokeCap.Round)
    }
}
