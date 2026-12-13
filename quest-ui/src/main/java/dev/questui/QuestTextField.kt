package dev.questui

import android.graphics.BlurMaskFilter
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
    val hoverPosition = remember(enabled) { mutableStateOf<Offset?>(null) }
    val radius = if (shape == QuestTextFieldShape.Pill) 22.dp else 12.dp
    val fill by animateColorAsState(
        when {
            previewDictation -> Color(0x37508BDB)
            !enabled -> Color(0x14000000)
            else -> Color(0x1A000000)
        }, label = "Text field fill",
    )
    val ink = Color(0xF5FFFFFF).copy(alpha = if (enabled || previewDictation) .96f else .32f)
    val style = TextStyle(color = ink, fontSize = 17.sp, lineHeight = 22.sp, textAlign = textAlign)
    BasicTextField(
        value, onValueChange,
        modifier = Modifier.width(304.dp).then(modifier).height(44.dp)
            .clip(RoundedCornerShape(radius)).background(fill)
            .trackQuestHover(enabled, hoverPosition)
            .drawWithCache {
                val rPx = radius.toPx().coerceAtMost(size.minDimension / 2f)
                val clipPath = AndroidPath().apply {
                    addRoundRect(RectF(0f, 0f, size.width, size.height), rPx, rPx, AndroidPath.Direction.CW)
                }

                fun buildInnerShadow(dxPx: Float, dyPx: Float, blurPx: Float, colorInt: Int): Pair<AndroidPath, AndroidPaint> {
                    val pad = blurPx * 3f + maxOf(kotlin.math.abs(dxPx), kotlin.math.abs(dyPx)) + 4f
                    val path = AndroidPath().apply {
                        fillType = AndroidPath.FillType.EVEN_ODD
                        addRect(-pad, -pad, size.width + pad, size.height + pad, AndroidPath.Direction.CW)
                        addRoundRect(
                            RectF(dxPx, dyPx, size.width + dxPx, size.height + dyPx),
                            rPx, rPx, AndroidPath.Direction.CW
                        )
                    }
                    val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        this.color = colorInt
                        if (blurPx > 0.5f) {
                            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                        }
                    }
                    return path to paint
                }

                // Sketch Text Field / Search Field 精确双层内阴影（凹陷浮雕质感）
                val topInnerShadow = buildInnerShadow(
                    dxPx = 1.dp.toPx(),
                    dyPx = 1.5.dp.toPx(),
                    blurPx = 4.dp.toPx(),
                    colorInt = Color(0x14000000).toArgb()
                )
                val bottomRimHighlight = buildInnerShadow(
                    dxPx = 0f,
                    dyPx = (-0.5).dp.toPx(),
                    blurPx = 1.dp.toPx(),
                    colorInt = (if (enabled) Color(0x4DFFFFFF) else Color(0x1FFFFFFF)).toArgb()
                )

                onDrawWithContent {
                    val highlightCenter = hoverPosition.value ?: center.takeIf { previewHover }
                    if (enabled && highlightCenter != null) {
                        drawRect(
                            Brush.radialGradient(
                                listOf(Color(0x29FFFFFF), Color.Transparent),
                                highlightCenter,
                                size.width * .33f
                            )
                        )
                    }
                    drawContent()
                    drawIntoCanvas { canvas ->
                        val native = canvas.nativeCanvas
                        native.save()
                        native.clipPath(clipPath)
                        native.drawPath(topInnerShadow.first, topInnerShadow.second)
                        native.drawPath(bottomRimHighlight.first, bottomRimHighlight.second)
                        native.restore()
                    }
                }
            }
            .semantics { contentDescription = label },
        enabled = enabled, singleLine = true, textStyle = style,
        visualTransformation = visualTransformation,
        cursorBrush = SolidColor(Color(0xFF0091FF)), interactionSource = source,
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

/**
 * visionOS 风格搜索框（默认胶囊形 Pill，不带语音按钮，内置放大镜图标与清除按钮）。
 */
@Composable
fun QuestSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Search",
    placeholder: String = label,
    shape: QuestTextFieldShape = QuestTextFieldShape.Pill,
    enabled: Boolean = true,
    previewHover: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    clearContentDescription: String = "Clear",
) {
    val iconColor = Color.White.copy(alpha = if (enabled) .56f else .28f)
    QuestTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier,
        placeholder = placeholder,
        shape = shape,
        enabled = enabled,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        horizontalPadding = 10.dp,
        trailingPadding = 8.dp,
        previewHover = previewHover,
        leading = {
            Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(16.dp)) {
                    val stroke = 1.8.dp.toPx()
                    val r = size.minDimension * 0.34f
                    val c = Offset(size.width * 0.42f, size.height * 0.42f)
                    drawCircle(color = iconColor, radius = r, center = c, style = Stroke(width = stroke))
                    val start = Offset(c.x + r * 0.72f, c.y + r * 0.72f)
                    val end = Offset(size.width * 0.88f, size.height * 0.88f)
                    drawLine(color = iconColor, start = start, end = end, strokeWidth = stroke, cap = StrokeCap.Round)
                }
            }
        },
        trailing = if (value.isNotEmpty() && enabled) {
            {
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0x3DFFFFFF))
                        .clickable(role = Role.Button) { onValueChange("") }
                        .semantics { contentDescription = clearContentDescription },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.size(10.dp)) {
                        val stroke = 1.8.dp.toPx()
                        val fg = Color.White.copy(alpha = 0.92f)
                        drawLine(fg, Offset(0f, 0f), Offset(size.width, size.height), stroke, StrokeCap.Round)
                        drawLine(fg, Offset(size.width, 0f), Offset(0f, size.height), stroke, StrokeCap.Round)
                    }
                }
            }
        } else null,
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
