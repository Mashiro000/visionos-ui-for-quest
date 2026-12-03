package dev.questui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class QuestTextFieldShape { Rounded, Pill }

@Composable
fun QuestTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = label,
    shape: QuestTextFieldShape = QuestTextFieldShape.Rounded,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    textAlign: TextAlign = TextAlign.Start,
    horizontalPadding: androidx.compose.ui.unit.Dp = 16.dp,
    previewHover: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingPadding: androidx.compose.ui.unit.Dp = horizontalPadding,
    previewDictation: Boolean = false,
) {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val hoverPosition = remember(enabled) { mutableStateOf<Offset?>(null) }
    val radius = if (shape == QuestTextFieldShape.Pill) 22.dp else 12.dp
    val fill by animateColorAsState(
        when {
            previewDictation -> Color(0x37508BDB)
            !enabled -> Color(0x14000000)
            else -> Color(0x1A000000)
        }, label = "Text field fill",
    )
    val ink = Color.White.copy(alpha = if (enabled || previewDictation) .96f else .32f)
    val style = TextStyle(color = ink, fontSize = 17.sp, lineHeight = 22.sp, textAlign = textAlign)
    BasicTextField(
        value, onValueChange,
        modifier = modifier.width(304.dp).height(44.dp)
            .clip(RoundedCornerShape(radius)).background(fill)
            .trackQuestHover(enabled, hoverPosition)
            .drawWithContent {
                val highlightCenter = hoverPosition.value ?: center.takeIf { focused || previewHover }
                if (enabled && highlightCenter != null) drawRect(Brush.radialGradient(
                    listOf(Color(0x29FFFFFF), Color.Transparent), highlightCenter, size.width * .33f))
                drawContent()
            }
            .semantics { contentDescription = label },
        enabled = enabled, singleLine = true, textStyle = style,
        visualTransformation = visualTransformation,
        cursorBrush = SolidColor(ink), interactionSource = source,
        keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
        decorationBox = { inner ->
            Row(Modifier.fillMaxSize().padding(start = horizontalPadding, end = trailingPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                leading?.invoke()
                Box(Modifier.weight(1f), propagateMinConstraints = true) {
                    if (value.isEmpty()) Text(placeholder, Modifier.fillMaxWidth(),
                        style = style.copy(color = ink.copy(alpha = if (enabled || previewDictation) .56f else .28f)),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    inner()
                }
                trailing?.invoke()
            }
        },
    )
}

@Composable
fun QuestVerificationCodeField(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    textColor: Color = Color.White,
    onChange: (String) -> Unit,
) {
    BasicTextField(
        value = value,
        onValueChange = { onChange(it.filter { char -> char in '0'..'9' }.take(6)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        textStyle = MaterialTheme.typography.titleLarge.copy(color = Color.Transparent),
        cursorBrush = SolidColor(Color.Transparent),
        modifier = modifier.fillMaxWidth().semantics { contentDescription = label },
        decorationBox = { inner ->
            Box(Modifier.fillMaxWidth().height(40.dp), contentAlignment = Alignment.Center) {
                inner()
                Row(Modifier.widthIn(max = 252.dp).fillMaxWidth()) {
                    repeat(6) { index ->
                        if (index == 3) Spacer(Modifier.width(12.dp))
                        Box(Modifier.weight(1f).height(40.dp), contentAlignment = Alignment.Center) {
                            val digit = value.getOrNull(index)
                            if (digit == null) {
                                HorizontalDivider(Modifier.width(28.dp), thickness = 2.dp,
                                    color = Color.White.copy(alpha = .5f))
                            } else {
                                Text(digit.toString(), color = textColor, fontSize = 38.sp,
                                    lineHeight = 40.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        },
    )
}
