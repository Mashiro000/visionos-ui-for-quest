package dev.questui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------------------------------------------------------------------------
// 1. Separator (Controls/Separator/Show & Hide)
// ---------------------------------------------------------------------------

@Composable
fun QuestSeparator(
    modifier: Modifier = Modifier,
    visible: Boolean = true,
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(if (visible) Color.White.copy(alpha = 0.08f) else Color.Transparent),
    )
}

// ---------------------------------------------------------------------------
// 2. Section Headers (Controls/Section Header/{Standard, Eyebrow, Subtitle})
// ---------------------------------------------------------------------------

@Composable
fun QuestSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    subtitle: String? = null,
    onActionClick: (() -> Unit)? = null,
    actionDescription: String? = null,
) {
    val hasSecondary = eyebrow != null || subtitle != null
    val height = if (hasSecondary) 84.dp else 60.dp
    Column(
        modifier
            .fillMaxWidth()
            .height(height),
        verticalArrangement = Arrangement.Center,
    ) {
        if (eyebrow != null) {
            Text(
                text = eyebrow,
                color = Color.White.copy(alpha = 0.40f),
                fontSize = 17.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            modifier = Modifier.height(28.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Text(
                text = title,
                color = Color.White.copy(alpha = 0.96f),
                fontSize = 22.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (onActionClick != null) {
                QuestSymbolButton(
                    onClick = onActionClick,
                    size = QuestSymbolButtonSize.Mini,
                    contentDescription = actionDescription ?: title,
                ) { tint ->
                    Image(
                        painter = painterResource(R.drawable.quest_chevron_right),
                        contentDescription = null,
                        modifier = Modifier.size(width = 7.dp, height = 12.dp),
                        contentScale = ContentScale.Fit,
                        colorFilter = ColorFilter.tint(tint),
                    )
                }
            }
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.40f),
                fontSize = 17.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 3. Page Controls (Controls/Pagination Dots)
// ---------------------------------------------------------------------------

enum class QuestPaginationDotKind { Selected, Default, Medium, Small }

@Composable
fun QuestPaginationDot(
    kind: QuestPaginationDotKind,
    modifier: Modifier = Modifier,
    progress: Float = 0.5f,
    onClick: (() -> Unit)? = null,
    contentDescription: String? = null,
) {
    val width by animateDpAsState(
        targetValue = if (kind == QuestPaginationDotKind.Selected) 16.dp else 8.dp,
        animationSpec = tween(200),
        label = "Pagination dot width",
    )
    val diameter by animateDpAsState(
        targetValue = when (kind) {
            QuestPaginationDotKind.Selected -> 8.dp
            QuestPaginationDotKind.Default -> 8.dp
            QuestPaginationDotKind.Medium -> 6.dp
            QuestPaginationDotKind.Small -> 4.dp
        },
        animationSpec = tween(200),
        label = "Pagination dot diameter",
    )
    val clampedProgress = progress.coerceIn(0f, 1f)
    Box(
        modifier
            .width(width)
            .height(8.dp)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Tab,
                        onClick = onClick,
                    )
                } else Modifier,
            )
            .then(
                if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription }
                else Modifier,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (kind == QuestPaginationDotKind.Selected) {
            Canvas(Modifier.fillMaxSize()) {
                val r = CornerRadius(size.height / 2f)
                drawRoundRect(Color.White.copy(alpha = 0.08f), cornerRadius = r)
                val fillW = (size.height + (size.width - size.height) * (clampedProgress - 0.5f).coerceAtLeast(0f) * 2f)
                    .coerceIn(size.height, size.width)
                drawRoundRect(
                    color = Color.White,
                    size = Size(fillW, size.height),
                    cornerRadius = r,
                )
            }
        } else {
            Canvas(Modifier.size(diameter)) {
                drawCircle(Color.White.copy(alpha = 0.08f))
            }
        }
    }
}

@Composable
fun QuestPageControl(
    pageCount: Int,
    currentPage: Int,
    onPageSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    progress: Float = 0.5f,
) {
    if (pageCount <= 0) return
    val clamped = currentPage.coerceIn(0, pageCount - 1)
    Row(
        modifier = modifier.height(8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (index in 0 until pageCount) {
            val dist = kotlin.math.abs(index - clamped)
            val kind = when {
                index == clamped -> QuestPaginationDotKind.Selected
                pageCount >= 8 && dist >= pageCount - 1 -> QuestPaginationDotKind.Small
                pageCount >= 8 && dist == pageCount - 2 -> QuestPaginationDotKind.Medium
                pageCount in 6..7 && dist >= pageCount - 1 -> QuestPaginationDotKind.Medium
                else -> QuestPaginationDotKind.Default
            }
            QuestPaginationDot(
                kind = kind,
                progress = progress,
                onClick = { onPageSelect(index) },
                contentDescription = "Page ${index + 1} of $pageCount",
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 4. Dropdown Buttons (Controls/Dropdown Buttons/{Regular, Small})
// ---------------------------------------------------------------------------

enum class QuestDropdownSize(
    val height: Dp,
    val startPadding: Dp,
    val endPadding: Dp,
    val gap: Dp,
    val fontSize: TextUnit,
    val lineHeight: TextUnit,
    val fontWeight: FontWeight,
    val chevronWidth: Dp,
    val chevronHeight: Dp,
) {
    Small(
        height = 32.dp,
        startPadding = 16.dp,
        endPadding = 16.dp,
        gap = 6.dp,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium,
        chevronWidth = 13.dp,
        chevronHeight = 8.dp,
    ),
    Regular(
        height = 44.dp,
        startPadding = 20.dp,
        endPadding = 21.dp,
        gap = 6.dp,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        chevronWidth = 17.dp,
        chevronHeight = 10.dp,
    ),
}

enum class QuestButtonPreview {
    IdleNoBackground,
    Idle,
    Hover,
    Selected,
    Disabled,
    Tooltip,
}

@Composable
fun QuestDropdownButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: QuestDropdownSize = QuestDropdownSize.Regular,
    selected: Boolean = false,
    enabled: Boolean = true,
    preview: QuestButtonPreview = QuestButtonPreview.IdleNoBackground,
) {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val focused by source.collectIsFocusedAsState()
    val pressed by source.collectIsPressedAsState()
    val hoverPos = remember(enabled) { mutableStateOf<Offset?>(null) }

    val isDisabled = !enabled || preview == QuestButtonPreview.Disabled
    val isSelected = !isDisabled && (selected || preview == QuestButtonPreview.Selected)
    val isHovered = !isDisabled && !isSelected && (hovered || focused || pressed || hoverPos.value != null || preview == QuestButtonPreview.Hover)

    val bg by animateColorAsState(
        targetValue = when {
            isSelected -> Color.White
            isDisabled -> Color.White.copy(alpha = 0.04f)
            isHovered -> Color.White.copy(alpha = 0.04f)
            else -> Color.Transparent
        },
        label = "Dropdown bg",
    )
    val labelColor by animateColorAsState(
        targetValue = when {
            isSelected -> Color.Black.copy(alpha = 0.96f)
            isDisabled -> Color.White.copy(alpha = 0.20f)
            else -> Color.White.copy(alpha = 0.96f)
        },
        label = "Dropdown label",
    )
    val chevronColor by animateColorAsState(
        targetValue = when {
            isSelected -> Color(0xFF98989D)
            isDisabled -> Color.White.copy(alpha = 0.20f)
            else -> Color.White.copy(alpha = 0.40f)
        },
        label = "Dropdown chevron",
    )

    val shadowMod = if (isSelected) {
        Modifier.shadow(elevation = 4.dp, shape = CircleShape, ambientColor = Color(0x1F000000), spotColor = Color(0x1F000000))
    } else Modifier

    Row(
        modifier = modifier
            .height(size.height)
            .then(shadowMod)
            .clip(CircleShape)
            .background(bg)
            .trackQuestHover(!isDisabled, hoverPos)
            .drawWithContent {
                if (isHovered) {
                    val center = hoverPos.value ?: Offset(this.size.width * 0.56f, this.size.height * 0.72f)
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = if (pressed) 0.22f else 0.15f), Color.Transparent),
                            center = center,
                            radius = maxOf(this.size.width * 0.6f, this.size.height * 0.9f),
                        ),
                    )
                }
                drawContent()
            }
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = !isDisabled,
                role = Role.DropdownList,
                onClick = onClick,
            )
            .padding(start = size.startPadding, end = size.endPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(size.gap),
    ) {
        Text(
            text = label,
            color = labelColor,
            fontSize = size.fontSize,
            lineHeight = size.lineHeight,
            fontWeight = size.fontWeight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Image(
            painter = painterResource(R.drawable.quest_chevron_down),
            contentDescription = null,
            modifier = Modifier.size(width = size.chevronWidth, height = size.chevronHeight),
            contentScale = ContentScale.Fit,
            colorFilter = ColorFilter.tint(chevronColor),
        )
    }
}

// ---------------------------------------------------------------------------
// 5. Checkboxes (Controls/Checkboxes)
// ---------------------------------------------------------------------------

@Composable
fun QuestCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    preview: QuestControlPreview = QuestControlPreview.Idle,
) {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val focused by source.collectIsFocusedAsState()
    val pressed by source.collectIsPressedAsState()
    val hoverPos = remember(enabled) { mutableStateOf<Offset?>(null) }

    val available = enabled && preview != QuestControlPreview.Disabled
    val isHovered = available && (hovered || focused || pressed || hoverPos.value != null || preview == QuestControlPreview.Hover || preview == QuestControlPreview.Pressed)

    val fill by animateColorAsState(
        targetValue = when {
            checked && available -> Color(0xFF0091FF)
            checked -> Color(0x660091FF)
            available -> Color(0x1A000000)
            else -> Color(0x10000000)
        },
        label = "Checkbox fill",
    )

    Box(
        modifier = modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(fill)
            .trackQuestHover(available, hoverPos)
            .drawBehind {
                if (!checked) {
                    // Subtle recessed top-left shadow & bottom rim highlight matching Sketch innerShadows
                    drawCircle(
                        brush = Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.14f),
                            0.45f to Color.Transparent,
                            0.85f to Color.White.copy(alpha = 0.08f),
                            1f to Color.White.copy(alpha = 0.30f),
                        ),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
            }
            .drawWithContent {
                if (isHovered) {
                    val center = hoverPos.value ?: Offset(size.width * 0.75f, size.height * 0.75f)
                    val glowAlpha = if (checked) 0.40f else 0.175f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = glowAlpha), Color.Transparent),
                            center = center,
                            radius = size.maxDimension * 0.82f,
                        ),
                    )
                }
                drawContent()
            }
            .toggleable(
                value = checked,
                interactionSource = source,
                indication = null,
                enabled = available,
                role = Role.Checkbox,
                onValueChange = onCheckedChange,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Image(
                painter = painterResource(R.drawable.quest_checkbox_check),
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(Color.White.copy(alpha = if (available) 1f else 0.45f)),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 6. Buttons & Tooltip (Controls/Buttons & Controls/Tooltip)
// ---------------------------------------------------------------------------

@Composable
fun QuestTooltip(
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(24.dp)
            .clip(CircleShape)
            .background(Color(0x40959595))
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.12f)),
                ),
                shape = CircleShape,
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.96f),
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

enum class QuestSymbolButtonSize(val size: Dp, val glyphSize: Dp) {
    Mini(28.dp, 12.dp),
    Small(32.dp, 14.dp),
    Regular(44.dp, 18.dp),
    Large(52.dp, 23.dp),
    ExtraLarge(64.dp, 28.dp),
}

@Composable
fun QuestSymbolButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: QuestSymbolButtonSize = QuestSymbolButtonSize.Regular,
    selected: Boolean = false,
    enabled: Boolean = true,
    showBackground: Boolean = true,
    tooltip: String? = null,
    contentDescription: String? = null,
    preview: QuestButtonPreview = if (showBackground) QuestButtonPreview.Idle else QuestButtonPreview.IdleNoBackground,
    icon: @Composable (tint: Color) -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val focused by source.collectIsFocusedAsState()
    val pressed by source.collectIsPressedAsState()
    val hoverPos = remember(enabled) { mutableStateOf<Offset?>(null) }

    val isDisabled = !enabled || preview == QuestButtonPreview.Disabled
    val isSelected = !isDisabled && (selected || preview == QuestButtonPreview.Selected)
    val isTooltip = !isDisabled && (preview == QuestButtonPreview.Tooltip || (tooltip != null && (hovered || focused)))
    val isHovered = !isDisabled && !isSelected && (hovered || focused || pressed || hoverPos.value != null || preview == QuestButtonPreview.Hover || isTooltip)
    val hasBg = showBackground && preview != QuestButtonPreview.IdleNoBackground

    val bg by animateColorAsState(
        targetValue = when {
            isSelected -> Color.White
            isDisabled -> Color.White.copy(alpha = 0.04f)
            isHovered || hasBg -> Color.White.copy(alpha = 0.08f)
            else -> Color.Transparent
        },
        label = "Symbol button bg",
    )
    val tint by animateColorAsState(
        targetValue = when {
            isSelected -> Color.Black.copy(alpha = 0.96f)
            isDisabled -> Color.White.copy(alpha = 0.30f)
            else -> Color.White.copy(alpha = 0.96f)
        },
        label = "Symbol button tint",
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val shadowMod = if (isSelected) {
            Modifier.shadow(elevation = 4.dp, shape = CircleShape, ambientColor = Color(0x1F000000), spotColor = Color(0x1F000000))
        } else Modifier
        Box(
            modifier = Modifier
                .size(size.size)
                .then(shadowMod)
                .clip(CircleShape)
                .background(bg)
                .trackQuestHover(!isDisabled, hoverPos)
                .drawWithContent {
                    if (isHovered) {
                        val center = hoverPos.value ?: Offset(this.size.width * 0.72f, this.size.height * 0.78f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = if (pressed) 0.32f else 0.25f), Color.Transparent),
                                center = center,
                                radius = this.size.maxDimension * 0.85f,
                            ),
                        )
                    }
                    drawContent()
                }
                .clickable(
                    interactionSource = source,
                    indication = null,
                    enabled = !isDisabled,
                    role = Role.Button,
                    onClick = onClick,
                )
                .then(
                    if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription }
                    else Modifier,
                ),
            contentAlignment = Alignment.Center,
        ) {
            icon(tint)
        }
        if (isTooltip && tooltip != null) {
            Spacer(Modifier.height(6.dp))
            QuestTooltip(tooltip)
        }
    }
}

enum class QuestButtonSize(
    val height: Dp,
    val horizontalPadding: Dp,
    val roundedRadius: Dp,
    val fontSize: TextUnit,
    val lineHeight: TextUnit,
    val iconGap: Dp,
) {
    Small(32.dp, 12.dp, 8.dp, 15.sp, 20.sp, 4.dp),
    Regular(44.dp, 20.dp, 12.dp, 17.sp, 22.sp, 6.dp),
    Large(52.dp, 26.dp, 16.dp, 19.sp, 24.sp, 8.dp),
}

enum class QuestButtonShape { Pill, RoundedRect }

@Composable
fun QuestButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: QuestButtonSize = QuestButtonSize.Regular,
    buttonShape: QuestButtonShape = QuestButtonShape.Pill,
    selected: Boolean = false,
    enabled: Boolean = true,
    showBackground: Boolean = true,
    preview: QuestButtonPreview = if (showBackground) QuestButtonPreview.Idle else QuestButtonPreview.IdleNoBackground,
    leadingIcon: (@Composable (tint: Color) -> Unit)? = null,
) {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val focused by source.collectIsFocusedAsState()
    val pressed by source.collectIsPressedAsState()
    val hoverPos = remember(enabled) { mutableStateOf<Offset?>(null) }

    val isDisabled = !enabled || preview == QuestButtonPreview.Disabled
    val isSelected = !isDisabled && (selected || preview == QuestButtonPreview.Selected)
    val isHovered = !isDisabled && !isSelected && (hovered || focused || pressed || hoverPos.value != null || preview == QuestButtonPreview.Hover)
    val hasBg = showBackground && preview != QuestButtonPreview.IdleNoBackground

    val shape: Shape = when (buttonShape) {
        QuestButtonShape.Pill -> CircleShape
        QuestButtonShape.RoundedRect -> RoundedCornerShape(size.roundedRadius)
    }

    val bg by animateColorAsState(
        targetValue = when {
            isSelected -> Color.White
            isDisabled -> Color.White.copy(alpha = 0.04f)
            isHovered || hasBg -> Color.White.copy(alpha = 0.08f)
            else -> Color.Transparent
        },
        label = "Button bg",
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            isSelected -> Color.Black.copy(alpha = 0.96f)
            isDisabled -> Color.White.copy(alpha = 0.20f)
            else -> Color.White.copy(alpha = 0.96f)
        },
        label = "Button fg",
    )

    val shadowMod = if (isSelected) {
        Modifier.shadow(elevation = 4.dp, shape = shape, ambientColor = Color(0x1F000000), spotColor = Color(0x1F000000))
    } else Modifier

    Row(
        modifier = modifier
            .height(size.height)
            .then(shadowMod)
            .clip(shape)
            .background(bg)
            .trackQuestHover(!isDisabled, hoverPos)
            .drawWithContent {
                if (isHovered) {
                    val center = hoverPos.value ?: Offset(this.size.width * 0.62f, this.size.height * 0.72f)
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = if (pressed) 0.22f else 0.15f), Color.Transparent),
                            center = center,
                            radius = maxOf(this.size.width * 0.58f, this.size.height * 0.9f),
                        ),
                    )
                }
                drawContent()
            }
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = !isDisabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = size.horizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(size.iconGap, Alignment.CenterHorizontally),
    ) {
        if (leadingIcon != null) {
            leadingIcon(contentColor)
        }
        Text(
            text = label,
            color = contentColor,
            fontSize = size.fontSize,
            lineHeight = size.lineHeight,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun QuestLinkButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    preview: QuestControlPreview = QuestControlPreview.Idle,
) {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val focused by source.collectIsFocusedAsState()
    val pressed by source.collectIsPressedAsState()
    val hoverPos = remember(enabled) { mutableStateOf<Offset?>(null) }

    val available = enabled && preview != QuestControlPreview.Disabled
    val isPressed = available && (pressed || preview == QuestControlPreview.Pressed)
    val isHovered = available && (hovered || focused || hoverPos.value != null || preview == QuestControlPreview.Hover || isPressed)
    val scale by animateFloatAsState(if (isPressed) 0.97f else 1f, label = "Link scale")
    val shape = RoundedCornerShape(8.dp)

    Box(
        modifier = modifier
            .scale(scale)
            .height(26.dp)
            .clip(shape)
            .background(if (isHovered) Color.White.copy(alpha = 0.08f) else Color.Transparent)
            .trackQuestHover(available, hoverPos)
            .drawWithContent {
                if (isHovered) {
                    val center = hoverPos.value ?: Offset(size.width * 0.62f, size.height * 0.68f)
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = if (isPressed) 0.18f else 0.13f), Color.Transparent),
                            center = center,
                            radius = maxOf(size.width * 0.65f, size.height * 1.1f),
                        ),
                    )
                }
                drawContent()
            }
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = available,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = Color(0xFF00D2E0).copy(alpha = if (available) 1f else 0.35f),
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}
