package dev.questui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class QuestControlPreview { Idle, Hover, Pressed, Disabled }

@Composable
fun QuestToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    preview: QuestControlPreview = QuestControlPreview.Idle,
) {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val available = enabled && preview != QuestControlPreview.Disabled
    val pinching = available && (pressed || preview == QuestControlPreview.Pressed)
    val looking = available && (hovered || focused || preview == QuestControlPreview.Hover || pinching)
    val diameter by animateDpAsState(if (pinching) 24.dp else 28.dp, label = "Toggle handle size")
    val center by animateDpAsState(if (checked) 40.dp else 16.dp, label = "Toggle handle position")
    val fill by animateColorAsState(when {
        !available -> Color(0x14000000)
        checked -> Color(0xFF30D158)
        else -> Color(0x1A000000)
    }, label = "Toggle fill")
    Box(modifier.size(56.dp, 32.dp).clip(CircleShape).background(fill)
        .toggleable(checked, source, indication = null, enabled = available, role = Role.Switch, onValueChange = onCheckedChange)) {
        if (looking) Canvas(Modifier.matchParentSize()) {
            val glow = Offset((if (pinching == checked) 38.dp else 20.dp).toPx(), size.height / 2)
            drawRect(Brush.radialGradient(listOf(Color(0x38FFFFFF), Color.Transparent), glow, 23.dp.toPx()))
        }
        Box(Modifier.offset(x = center - diameter / 2, y = (32.dp - diameter) / 2)
            .size(diameter).background(Color.White.copy(alpha = if (available) 1f else .38f), CircleShape))
    }
}

enum class QuestSliderSize(val height: Dp) { Mini(12.dp), Small(16.dp), Regular(28.dp), Large(44.dp) }

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun QuestSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    size: QuestSliderSize = QuestSliderSize.Regular,
    minimum: (@Composable () -> Unit)? = null,
    maximum: (@Composable () -> Unit)? = null,
    glyph: (@Composable () -> Unit)? = null,
    preview: QuestControlPreview = QuestControlPreview.Idle,
    colorTrack: Color? = null,
) {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val focused by source.collectIsFocusedAsState()
    val pressed by source.collectIsPressedAsState()
    val dragged by source.collectIsDraggedAsState()
    val extent = valueRange.endInclusive - valueRange.start
    val progress = if (extent > 0) ((value - valueRange.start) / extent).coerceIn(0f, 1f) else 0f
    val available = enabled && preview != QuestControlPreview.Disabled
    val pinching = available && (pressed || dragged || preview == QuestControlPreview.Pressed)
    val looking = available && (hovered || focused || preview == QuestControlPreview.Hover || pinching)
    val fill by animateColorAsState(Color.White.copy(alpha = when {
        !available -> .26f
        else -> .60f
    }), label = "Slider fill")
    val hasIcons = minimum != null || maximum != null
    val width = when {
        !hasIcons -> 288.dp
        steps != 0 -> 352.dp
        size == QuestSliderSize.Large -> 376.dp
        size == QuestSliderSize.Regular -> 360.dp
        else -> 352.dp
    }
    Row(modifier.width(width), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        minimum?.invoke()
        Slider(value = value, onValueChange = onValueChange, modifier = Modifier.weight(1f).height(size.height).hoverable(source, available),
            enabled = available, valueRange = valueRange, steps = steps, onValueChangeFinished = onValueChangeFinished,
            interactionSource = source, thumb = {},
            track = {
                Box(Modifier.fillMaxWidth().height(size.height)) {
                    Canvas(Modifier.matchParentSize()) {
                        val radius = this.size.height / 2
                        val fillWidth = this.size.height + (this.size.width - this.size.height).coerceAtLeast(0f) * progress
                        val trackColor = if (available) Color(0x1A000000) else Color(0x14000000)
                        drawRoundRect(trackColor, cornerRadius = CornerRadius(radius))
                        if (steps == 0 && (colorTrack == null || pinching)) {
                            drawRoundRect(fill, size = Size(fillWidth.coerceAtMost(this.size.width), this.size.height),
                                cornerRadius = CornerRadius(radius))
                        }
                        val edge = when (size) {
                            QuestSliderSize.Large -> 22.dp
                            QuestSliderSize.Regular -> 14.dp
                            QuestSliderSize.Small -> 8.dp
                            QuestSliderSize.Mini -> 6.dp
                        }.toPx().coerceAtMost(this.size.width / 2)
                        val travel = this.size.width - 2 * edge
                        if (steps > 0) {
                            val tick = when (size) {
                                QuestSliderSize.Large -> 4.dp
                                QuestSliderSize.Regular -> 3.dp
                                else -> 1.5.dp
                            }.toPx()
                            for (step in 0..steps + 1) {
                                val x = edge + travel * step / (steps + 1)
                                drawCircle(Color.White.copy(alpha = .28f), tick, Offset(x, radius))
                            }
                        }
                        if (steps > 0 || looking || colorTrack != null) {
                            val inset = when {
                                colorTrack != null && !looking -> 6.dp
                                size.height >= 28.dp -> 4.dp
                                else -> 2.dp
                            }
                            val knob = (size.height / 2 - inset).toPx()
                            val center = Offset(edge + travel * progress, radius)
                            if (looking) drawCircle(Brush.radialGradient(
                                listOf(Color(0x45FFFFFF), Color.Transparent), center, radius * 1.35f),
                                radius * 1.35f, center)
                            drawCircle(colorTrack ?: Color.White.copy(alpha = if (available) 1f else .32f),
                                knob * if (pinching) .78f else 1f, center)
                        }
                    }
                    if (glyph != null && steps == 0 && size.height >= 28.dp) {
                        Box(Modifier.align(Alignment.CenterStart).size(size.height), contentAlignment = Alignment.Center) { glyph() }
                    }
                }
            })
        maximum?.invoke()
    }
}

@Composable
fun QuestSelectionItem(
    selected: Boolean,
    label: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    role: Role = Role.Tab,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    previewHover: Boolean = false,
    content: @Composable BoxScope.(active: Boolean) -> Unit,
) {
    val hovered by interactionSource.collectIsHoveredAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val active = hovered || focused || pressed || previewHover
    val fill by animateColorAsState(Color.White.copy(alpha = when {
        pressed -> .20f
        selected && active -> .16f
        selected -> .08f
        active -> .08f
        else -> 0f
    }), label = "Selection fill")
    Box(modifier.alpha(if (enabled) 1f else .4f).clip(CircleShape).background(fill)
        .selectable(selected, interactionSource, indication = null, enabled = enabled, role = role, onClick = onClick)
        .then(if (label == null) Modifier else Modifier.semantics { contentDescription = label }),
        contentAlignment = Alignment.Center) { content(active) }
}

@Composable
fun QuestSegmentedControl(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    previewHoverIndex: Int? = null,
) {
    if (labels.isEmpty()) return
    val position by animateFloatAsState(selected.coerceIn(0, labels.lastIndex).toFloat(),
        tween(220), label = "Segment selection position")
    val edge = Brush.verticalGradient(
        0f to Color.White.copy(alpha = .055f),
        .72f to Color.White.copy(alpha = .08f),
        1f to Color.White.copy(alpha = .48f),
    )
    BoxWithConstraints(
        modifier.width((labels.size * 104 + 4).dp).height(44.dp).clip(CircleShape)
            .background(if (enabled) Color(0x1A000000) else Color(0x14000000))
            .border(1.dp, if (enabled) edge else SolidColor(Color(0x12FFFFFF)), CircleShape)
            .selectableGroup().padding(4.dp),
    ) {
        val gap = minOf(4.dp, maxWidth / labels.size)
        val pitch = (maxWidth + gap) / labels.size
        val segmentWidth = pitch - gap
        if (enabled && selected in labels.indices) {
            Box(Modifier.offset(x = pitch * position).width(segmentWidth).fillMaxHeight()
                .drawWithCache {
                    val radius = CornerRadius(size.minDimension / 2)
                    val outline = Path().apply {
                        addRoundRect(RoundRect(0f, 0f, size.width, size.height, radius))
                    }
                    onDrawBehind {
                        clipPath(outline, ClipOp.Difference) {
                            drawRoundRect(Color.Black.copy(alpha = .12f), Offset(0f, 3.dp.toPx()),
                                size, radius)
                            drawRoundRect(Color.Black.copy(alpha = .18f), Offset(0f, 2.dp.toPx()),
                                size, radius)
                        }
                    }
                }
                .background(Color(0x16FFFFFF), CircleShape)
                .border(.5.dp, Brush.verticalGradient(
                    listOf(Color(0x2BFFFFFF), Color.Transparent, Color(0x14FFFFFF)),
                ), CircleShape))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            labels.forEachIndexed { index, label ->
                val source = remember { MutableInteractionSource() }
                val focused by source.collectIsFocusedAsState()
                val pressed by source.collectIsPressedAsState()
                val hoverPosition = remember(enabled) { mutableStateOf<Offset?>(null) }
                val isSelected = selected == index
                val ink by animateColorAsState(Color.White.copy(alpha = when {
                    !enabled -> .25f
                    isSelected -> .96f
                    focused || pressed -> .72f
                    else -> .38f
                }), tween(180), label = "Segment label")
                Box(Modifier.width(segmentWidth).fillMaxHeight().clip(CircleShape)
                    .trackQuestHover(enabled, hoverPosition)
                    .drawWithContent {
                        val pointer = hoverPosition.value
                        if (enabled && (pointer != null || focused || previewHoverIndex == index || pressed)) {
                            drawRect(Brush.radialGradient(
                                listOf(Color.White.copy(alpha = if (pressed) .2f else .16f), Color.Transparent),
                                pointer ?: Offset(size.width * .62f, size.height * 1.1f),
                                maxOf(size.minDimension, size.width * .55f, 1f),
                            ))
                        }
                        drawContent()
                    }
                    .selectable(isSelected, source, indication = null, enabled = enabled, role = Role.RadioButton,
                        onClick = { onSelect(index) }), contentAlignment = Alignment.Center) {
                    Text(label, Modifier.padding(horizontal = 4.dp), color = ink, fontSize = 15.sp,
                        lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun QuestTabBar(
    expanded: Boolean,
    modifier: Modifier = Modifier,
    color: Color = Color(0x40959595),
    width: Dp = if (expanded) 137.dp else 68.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.width(width).clip(RoundedCornerShape(34.dp))
        .background(color).visionSpecularBorder(34.dp).selectableGroup().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

@Composable
fun QuestOrnamentToolbar(
    modifier: Modifier = Modifier,
    color: Color = Color(0x40959595),
    arrangement: Arrangement.Horizontal = Arrangement.Center,
    horizontalPadding: Dp = 10.dp,
    content: @Composable RowScope.() -> Unit,
) {
    Row(modifier.height(68.dp).clip(CircleShape).background(color).visionSpecularBorder(34.dp)
        .selectableGroup().padding(horizontal = horizontalPadding), horizontalArrangement = arrangement,
        verticalAlignment = Alignment.CenterVertically, content = content)
}
