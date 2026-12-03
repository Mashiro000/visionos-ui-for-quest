package dev.questui.sample

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import dev.questui.QuestPromptAction
import dev.questui.QuestTextField
import dev.questui.QuestVerificationCodeField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import dev.questui.*

internal enum class PromptVariant(val label: Copy, val actions: Int, val window: Class<out PromptActivity>, val height: Int) {
    SHEET_ONE(Copy("One action", "单个操作"), 1, SheetOneWindow::class.java, 170),
    SHEET_TWO(Copy("Two actions", "两个操作"), 2, SheetTwoWindow::class.java, 230),
    SHEET_THREE(Copy("Three actions", "三个操作"), 3, SheetThreeWindow::class.java, 290),
    STATUS(Copy("No buttons", "无按钮"), 0, StatusWindow::class.java, 158),
    ONE(Copy("One button", "单按钮"), 1, SingleAlertWindow::class.java, 227),
    TWO(Copy("Two buttons", "双按钮"), 2, DoubleAlertWindow::class.java, 283),
    THREE(Copy("Three buttons", "三个按钮"), 3, TripleAlertWindow::class.java, 339),
    DESTRUCTIVE(Copy("Destructive action", "破坏性操作"), 3, TripleAlertWindow::class.java, 339),
    FIELD(Copy("Text input", "文本输入"), 2, TextAlertWindow::class.java, 318),
    CUSTOM(Copy("Custom content", "自定义内容"), 3, CustomAlertWindow::class.java, 494),
    CODE(Copy("Code input", "验证码输入"), 2, CodeAlertWindow::class.java, 342),
    FILLED(Copy("Filled code", "已填验证码"), 2, CodeAlertWindow::class.java, 342);

    val isSheet get() = this == SHEET_ONE || this == SHEET_TWO || this == SHEET_THREE
}

abstract class PromptActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val variant = PromptVariant.entries.firstOrNull { it.name == intent.getStringExtra("prompt") }
            ?: return finish()
        configureQuestGlass()
        val preferences = getSharedPreferences("gallery", MODE_PRIVATE)
        setContent {
            QuestTheme {
                PromptDemo(variant, rememberAppLanguage(preferences), rememberAppearance(preferences),
                    ::finishAndRemoveTask)
            }
        }
    }
}

class SheetOneWindow : PromptActivity()
class SheetTwoWindow : PromptActivity()
class SheetThreeWindow : PromptActivity()
class StatusWindow : PromptActivity()
class SingleAlertWindow : PromptActivity()
class DoubleAlertWindow : PromptActivity()
class TripleAlertWindow : PromptActivity()
class TextAlertWindow : PromptActivity()
class CustomAlertWindow : PromptActivity()
class CodeAlertWindow : PromptActivity()

@Composable
internal fun ActionSheetsAndAlertsGallery(l: Language, open: (PromptVariant) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(154.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(l("Action Sheets", "操作表单"), style = MaterialTheme.typography.titleMedium)
        }
        items(PromptVariant.entries.filter { it.isSheet }, key = { it.name }) { variant ->
            PromptEntry(l(variant.label)) { open(variant) }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(l("Alerts", "提醒"), Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.titleMedium)
        }
        items(PromptVariant.entries.filterNot { it.isSheet }, key = { it.name }) { variant ->
            PromptEntry(l(variant.label)) { open(variant) }
        }
    }
}

@Composable
private fun PromptEntry(label: String, open: () -> Unit) {
    Surface(onClick = open, shape = MaterialTheme.shapes.medium, color = Color.White.copy(alpha = 0.08f)) {
        Box(Modifier.heightIn(min = 56.dp).padding(12.dp), contentAlignment = Alignment.CenterStart) {
            Text(label)
        }
    }
}

private val PromptLabel = Color(0xF5FFFFFF)
private val PromptDescription = Color(0xB3FFFFFF)
private val PromptRed = Color(0xFFFF4245)

@Composable
internal fun PromptDemo(
    variant: PromptVariant,
    l: Language,
    appearance: Appearance,
    dismiss: () -> Unit,
) {
    var input by rememberSaveable {
        mutableStateOf(if (variant == PromptVariant.FILLED) "434745" else "")
    }
    val isCode = variant == PromptVariant.CODE || variant == PromptVariant.FILLED
    val width = when {
        variant.isSheet -> 308.dp
        variant == PromptVariant.STATUS -> 256.dp
        else -> 320.dp
    }
    val glass = if (appearance.hasAmbientSample) appearance.tint else Color(0xFF959595)
    Box(
        Modifier.fillMaxSize().background(glass.copy(alpha = appearance.windowOpacity / 200f)).systemBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.widthIn(max = width).fillMaxWidth().verticalScroll(rememberScrollState()),
        ) {
            Box(Modifier.fillMaxWidth().height(variant.height.dp).padding(horizontal = 20.dp)) {
                if (variant.isSheet) {
                    PromptText(l("A Short Title is Best", "简短标题为宜"), 20, 13, 18, true, PromptLabel)
                    PromptText(l("A message should be a short, complete sentence.", "说明应简短，并使用完整的句子。"),
                        40, 13, 18, false, PromptDescription)
                    PromptDivider(89)
                } else {
                    val icon = when {
                        variant == PromptVariant.CUSTOM -> R.drawable.quest_alert_custom_icon
                        isCode -> R.drawable.quest_alert_code_icon
                        else -> R.drawable.quest_alert_icon
                    }
                    Image(
                        painterResource(icon), contentDescription = null,
                        modifier = Modifier.align(Alignment.TopCenter).offset(
                            x = if (variant == PromptVariant.CUSTOM) 1.dp else 0.dp, y = 20.dp,
                        ).size(if (variant == PromptVariant.CUSTOM) 54.dp else 52.dp),
                    )
                    PromptText(l("Title", "标题"), 88, 19, 24, true, PromptLabel)
                    PromptText(l("Description text about this alert", "关于此提醒的说明"),
                        114, 15, 20, false, PromptDescription)
                    if (variant in listOf(PromptVariant.ONE, PromptVariant.TWO,
                            PromptVariant.THREE, PromptVariant.DESTRUCTIVE)) {
                        PromptDivider(150)
                    }
                }

                when (variant) {
                    PromptVariant.CUSTOM -> {
                        Image(
                            painterResource(R.drawable.quest_alert_map),
                            contentDescription = l("Map centered on Midland", "以米德兰为中心的地图"),
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.offset(y = 150.dp).fillMaxWidth().height(156.dp),
                        )
                    }
                    PromptVariant.FIELD -> {
                        QuestTextField(input, { input = it }, l("Label", "标签"),
                            Modifier.offset(y = 146.dp).fillMaxWidth())
                    }
                    PromptVariant.CODE, PromptVariant.FILLED -> {
                        QuestVerificationCodeField(input, l("Verification code", "验证码"),
                            Modifier.offset(y = 158.dp), textColor = PromptLabel) {
                            input = it
                        }
                    }
                    else -> Unit
                }

                val firstAction = when {
                    variant.isSheet -> 106
                    variant == PromptVariant.FIELD -> 202
                    isCode -> 222
                    variant == PromptVariant.CUSTOM -> 318
                    else -> 163
                }
                repeat(variant.actions) { index ->
                    val last = index == variant.actions - 1
                    val destructive = (variant == PromptVariant.DESTRUCTIVE && index == 1) ||
                        (variant == PromptVariant.SHEET_THREE && last)
                    val cancel = !variant.isSheet && variant.actions > 1 && last
                    val requestCode = variant == PromptVariant.CODE && index == 0 && input.isEmpty()
                    val label = when {
                        destructive -> l("Destructive", "破坏性操作")
                        cancel -> l("Cancel", "取消")
                        requestCode -> l("Didn't get a code?", "没有收到验证码？")
                        else -> l("Action", "操作")
                    }
                    QuestPromptAction(
                        label,
                        if (destructive) PromptRed else if (cancel) PromptDescription else PromptLabel,
                        emphasized = !cancel,
                        defaultAction = !destructive && !cancel,
                        modifier = Modifier.offset(y = (firstAction + index * if (variant.isSheet) 60 else 56).dp),
                        onClick = {
                            if (requestCode) {
                                input = ""
                            } else {
                                dismiss()
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun PromptText(text: String, top: Int, size: Int, line: Int, bold: Boolean, color: Color) {
    Text(
        text,
        color = color,
        fontSize = size.sp,
        lineHeight = line.sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        textAlign = TextAlign.Center,
        modifier = Modifier.offset(y = top.dp).fillMaxWidth(),
    )
}

@Composable
private fun PromptDivider(top: Int) {
    HorizontalDivider(Modifier.offset(y = top.dp), thickness = 1.dp,
        color = Color.White.copy(alpha = .19f))
}
