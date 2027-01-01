package dev.questui

import android.graphics.BlendMode as AndroidBlendMode
import android.graphics.BlurMaskFilter
import android.graphics.LinearGradient as AndroidLinearGradient
import android.graphics.Paint as AndroidPaint
import android.graphics.RectF
import android.graphics.Shader as AndroidShader
import android.os.Build
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val QuestDestructiveRed = Color(0xFFFF5A52)
private const val SubpageTransitionMillis = 300

@Immutable
data class QuestMenuGlassStyle(
    val baseColor: Color = Color(0xFF24201D),
    val isDark: Boolean = true,
    val glassOpacity: Float = 0.72f,
)

val LocalQuestMenuGlassStyle = staticCompositionLocalOf { QuestMenuGlassStyle() }

val QuestPopoverOpenSpring = spring<Float>(
    dampingRatio = 0.52f,
    stiffness = 205f,
    visibilityThreshold = 0.001f,
)

val QuestPopoverCloseTween = tween<Float>(
    durationMillis = 180,
    easing = FastOutLinearInEasing,
)

fun questPopoverScale(progress: Float): Float = 0.76f + 0.24f * progress

fun questPopoverOpacity(progress: Float): Float = (progress * 1.65f).coerceIn(0f, 1f)

@Composable
fun rememberQuestPopoverHazeStyle(
    style: QuestMenuGlassStyle = LocalQuestMenuGlassStyle.current,
): HazeStyle {
    return remember(style) {
        val lifted = lerp(style.baseColor, Color.White, if (style.isDark) 0.10f else 0.14f)
        val tintAlpha = if (style.isDark) {
            (style.glassOpacity * 0.78f).coerceIn(0.48f, 0.66f)
        } else {
            (style.glassOpacity * 0.86f).coerceIn(0.56f, 0.74f)
        }
        HazeStyle(
            backgroundColor = Color.Transparent,
            tint = HazeTint(lifted.copy(alpha = tintAlpha)),
            blurRadius = 56.dp,
            noiseFactor = 0.015f,
        )
    }
}

@Composable
fun rememberQuestFloatingCardBaseColor(
    style: QuestMenuGlassStyle = LocalQuestMenuGlassStyle.current,
): Color {
    return remember(style) {
        lerp(style.baseColor, Color.White, if (style.isDark) 0.14f else 0.20f)
    }
}

/**
 * Physical blend-mode glass thickness and specular edge finish:
 * 1. SoftLight vertical shading across the surface
 * 2. ColorDodge directional edge refraction
 * 3. Overlay thin bevel stroke
 */
fun Modifier.questPopoverGlassFinish(
    cornerRadius: Dp,
    alpha: Float = 1f,
): Modifier = this.drawWithContent {
    drawContent()
    val a = alpha.coerceIn(0f, 1f)
    if (a <= 0.01f || size.width <= 2f || size.height <= 2f) return@drawWithContent
    val r = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
    val w = size.width
    val h = size.height
    val outline = Path().apply {
        addRoundRect(RoundRect(0f, 0f, w, h, r, r))
    }

    clipPath(outline, ClipOp.Intersect) {
        drawIntoCanvas { canvas ->
            val nc = canvas.nativeCanvas

            val surfacePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                style = AndroidPaint.Style.FILL
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    blendMode = AndroidBlendMode.SOFT_LIGHT
                }
                shader = AndroidLinearGradient(
                    0f, 0f, 0f, h,
                    intArrayOf(
                        Color.White.copy(alpha = 0.22f * a).toArgb(),
                        Color.Transparent.toArgb(),
                        Color.Black.copy(alpha = 0.24f * a).toArgb(),
                    ),
                    floatArrayOf(0f, 0.45f, 1f),
                    AndroidShader.TileMode.CLAMP,
                )
            }
            nc.drawRoundRect(RectF(0f, 0f, w, h), r, r, surfacePaint)

            val dodgeBlur = 1.6.dp.toPx().coerceAtLeast(0.8f)
            val dodgePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                style = AndroidPaint.Style.STROKE
                strokeWidth = 2.4.dp.toPx()
                maskFilter = BlurMaskFilter(dodgeBlur, BlurMaskFilter.Blur.NORMAL)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    blendMode = AndroidBlendMode.COLOR_DODGE
                }
                shader = AndroidLinearGradient(
                    0f, 0f, w, h,
                    intArrayOf(
                        Color.White.copy(alpha = 0.36f * a).toArgb(),
                        Color.White.copy(alpha = 0.03f * a).toArgb(),
                        Color.White.copy(alpha = 0.02f * a).toArgb(),
                        Color.White.copy(alpha = 0.20f * a).toArgb(),
                    ),
                    floatArrayOf(0f, 0.32f, 0.72f, 1f),
                    AndroidShader.TileMode.CLAMP,
                )
            }
            nc.drawRoundRect(RectF(0f, 0f, w, h), r, r, dodgePaint)

            val overlayBlur = 0.6.dp.toPx().coerceAtLeast(0.5f)
            val overlayPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                style = AndroidPaint.Style.STROKE
                strokeWidth = 1.2.dp.toPx()
                maskFilter = BlurMaskFilter(overlayBlur, BlurMaskFilter.Blur.NORMAL)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    blendMode = AndroidBlendMode.OVERLAY
                }
                shader = AndroidLinearGradient(
                    0f, 0f, w, h,
                    intArrayOf(
                        Color.White.copy(alpha = 0.34f * a).toArgb(),
                        Color.White.copy(alpha = 0.04f * a).toArgb(),
                        Color.White.copy(alpha = 0.03f * a).toArgb(),
                        Color.White.copy(alpha = 0.18f * a).toArgb(),
                    ),
                    floatArrayOf(0f, 0.34f, 0.72f, 1f),
                    AndroidShader.TileMode.CLAMP,
                )
            }
            nc.drawRoundRect(RectF(0f, 0f, w, h), r, r, overlayPaint)
        }
    }
}

private fun questMenuAnchorFraction(center: Float, windowWidth: Float): Float = when {
    center > windowWidth * 2 / 3 -> 1f
    center < windowWidth / 3 -> 0f
    else -> 0.5f
}

fun DrawScope.drawQuestMenuBackdropCutoutAndShadow(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    cornerPx: Float,
    alpha: Float,
    blurPx: Float,
    shadowOffsetY: Float,
) {
    if (alpha <= 0.01f || width <= 0f || height <= 0f) return
    drawRoundRect(
        color = Color.Black.copy(alpha = alpha),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(cornerPx, cornerPx),
        blendMode = BlendMode.DstOut,
    )
    val ambientAlpha = (0.34f * alpha).coerceIn(0f, 1f)
    val contactAlpha = (0.24f * alpha).coerceIn(0f, 1f)
    if (ambientAlpha > 0.01f) {
        val outline = Path().apply {
            addRoundRect(RoundRect(left, top, left + width, top + height, cornerPx, cornerPx))
        }
        val ambientBlur = (blurPx * 1.6f).coerceAtLeast(1f)
        val ambientOffsetY = shadowOffsetY * 1.75f
        val ambientPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = Color.Black.copy(alpha = ambientAlpha).toArgb()
            maskFilter = BlurMaskFilter(ambientBlur, BlurMaskFilter.Blur.NORMAL)
        }
        val contactBlur = (blurPx * 0.38f).coerceAtLeast(1f)
        val contactOffsetY = shadowOffsetY * 0.38f
        val contactPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = Color.Black.copy(alpha = contactAlpha).toArgb()
            maskFilter = BlurMaskFilter(contactBlur, BlurMaskFilter.Blur.NORMAL)
        }
        clipPath(outline, ClipOp.Difference) {
            drawIntoCanvas { canvas ->
                canvas.nativeCanvas.drawRoundRect(
                    RectF(left, top + ambientOffsetY, left + width, top + height + ambientOffsetY),
                    cornerPx,
                    cornerPx,
                    ambientPaint,
                )
                canvas.nativeCanvas.drawRoundRect(
                    RectF(left, top + contactOffsetY, left + width, top + height + contactOffsetY),
                    cornerPx,
                    cornerPx,
                    contactPaint,
                )
            }
        }
    }
}

private class QuestMenuAnchorState {
    var bounds by mutableStateOf<Rect?>(null)
    var expanded by mutableStateOf(false)
    var offset by mutableStateOf(Offset.Zero)
    var width by mutableStateOf(248.dp)
    var content by mutableStateOf<@Composable ColumnScope.() -> Unit>({})
    var dismiss: () -> Unit = {}
}

private class QuestMenuHostState(val view: View) {
    var origin by mutableStateOf(Offset.Zero)
    var anchor by mutableStateOf<QuestMenuAnchorState?>(null)
}

private val LocalQuestMenuHost = compositionLocalOf<QuestMenuHostState?> { null }

/**
 * Window-level host that enables real-time Haze backdrop sampling and in-window spring animations
 * for any nested [QuestDropdownMenu].
 */
@Composable
fun QuestMenuHost(
    modifier: Modifier = Modifier,
    glassStyle: QuestMenuGlassStyle = LocalQuestMenuGlassStyle.current,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    val host = remember(view) { QuestMenuHostState(view) }
    val haze = remember { HazeState() }
    val anchor = host.anchor

    CompositionLocalProvider(
        LocalQuestMenuHost provides host,
        LocalQuestMenuGlassStyle provides glassStyle,
    ) {
        Box(
            modifier.onGloballyPositioned { host.origin = it.boundsInRoot().topLeft },
            propagateMinConstraints = true,
        ) {
            Box(
                if (anchor != null) Modifier.hazeSource(haze) else Modifier,
                propagateMinConstraints = true,
            ) {
                content()
            }
            if (anchor != null) {
                BackHandler(enabled = anchor.expanded) { anchor.dismiss() }
                Box(Modifier.matchParentSize()) {
                    val bounds = anchor.bounds?.translate(-host.origin)
                    val menuBounds = if (bounds != null && anchor.offset != Offset.Zero) {
                        val point = bounds.bottomLeft + anchor.offset
                        Rect(point, point)
                    } else bounds
                    QuestAnchoredMenu(
                        expanded = anchor.expanded,
                        anchorBounds = menuBounds,
                        hazeState = haze,
                        onDismissRequest = { anchor.dismiss() },
                        width = anchor.width,
                        onClosed = { if (host.anchor === anchor) host.anchor = null },
                        content = anchor.content,
                    )
                }
            }
        }
    }
}

/**
 * VisionOS-style animated dropdown menu. Place inside the same [Box] as the trigger button.
 * When wrapped in [QuestMenuHost], renders in-window with real-time Haze glass blur and cutout shadow.
 */
@Composable
fun QuestDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    width: Dp = 248.dp,
    offset: DpOffset = DpOffset.Zero,
    content: @Composable ColumnScope.() -> Unit,
) {
    val host = LocalQuestMenuHost.current
    val density = LocalDensity.current
    val offsetPx = with(density) { Offset(offset.x.toPx(), offset.y.toPx()) }
    if (host == null || host.view !== LocalView.current) {
        QuestDropdownPopupFallback(expanded, onDismissRequest, width, offsetPx, content)
        return
    }

    val anchor = remember(host) { QuestMenuAnchorState() }
    Box(Modifier.onGloballyPositioned {
        anchor.bounds = it.parentLayoutCoordinates?.boundsInRoot()
    })
    SideEffect {
        anchor.expanded = expanded
        anchor.offset = offsetPx
        anchor.width = width
        anchor.content = content
        anchor.dismiss = onDismissRequest
        if (expanded) host.anchor = anchor
    }
    DisposableEffect(host, anchor) {
        onDispose { if (host.anchor === anchor) host.anchor = null }
    }
}

@Composable
private fun QuestDropdownPopupFallback(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    width: Dp,
    offset: Offset,
    content: @Composable ColumnScope.() -> Unit,
) {
    val transition = updateTransition(expanded, label = "QuestDropdownMenu")
    val progress by transition.animateFloat(
        transitionSpec = { if (targetState) QuestPopoverOpenSpring else QuestPopoverCloseTween },
        label = "QuestMenuProgress",
    ) { if (it) 1f else 0f }
    if (!transition.currentState && !transition.targetState) return

    val shape = RoundedCornerShape(26.dp)
    val margin = with(LocalDensity.current) { 8.dp.roundToPx() }
    val position = remember(margin, offset) {
        object : PopupPositionProvider {
            var pivot by mutableStateOf(TransformOrigin.Center)
                private set
            var opensAbove by mutableStateOf(false)
                private set

            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                val anchorCenter = if (offset == Offset.Zero) anchorBounds.center.x.toFloat()
                else anchorBounds.left + offset.x
                val fraction = questMenuAnchorFraction(anchorCenter, windowSize.width.toFloat())
                val x = if (offset == Offset.Zero) anchorBounds.left + anchorBounds.width * fraction else anchorCenter
                val below = anchorBounds.bottom + margin + offset.y.toInt()
                val above = anchorBounds.top - margin - popupContentSize.height
                val maxY = (windowSize.height - popupContentSize.height).coerceAtLeast(0)
                opensAbove = below > maxY && above >= 0 && offset == Offset.Zero
                val popupWidth = popupContentSize.width.coerceAtLeast(1)
                val left = (x - popupWidth * fraction).roundToInt()
                    .coerceIn(0, (windowSize.width - popupWidth).coerceAtLeast(0))
                pivot = TransformOrigin(
                    ((x - left) / popupWidth).coerceIn(0f, 1f),
                    if (opensAbove) 1f else 0f,
                )
                val y = if (opensAbove) above else below
                return IntOffset(left, y.coerceIn(0, maxY))
            }
        }
    }
    Popup(position, onDismissRequest = onDismissRequest, properties = PopupProperties(focusable = true)) {
        QuestMenuSurface(
            drawOwnBackdrop = false,
            modifier = Modifier
                .width(width)
                .graphicsLayer {
                    val scale = questPopoverScale(progress)
                    scaleX = scale
                    scaleY = scale
                    alpha = questPopoverOpacity(progress)
                    transformOrigin = position.pivot
                    translationY = 12.dp.toPx() * (progress - 1f) * if (position.opensAbove) -1f else 1f
                }
                .shadow(16.dp, shape),
            content = content,
        )
    }
}

/**
 * In-window anchored frosted glass menu with spring open animation, real-time Haze backdrop sampling,
 * and automatic height constraint with scrollbar.
 */
@Composable
fun QuestAnchoredMenu(
    expanded: Boolean,
    anchorBounds: Rect?,
    hazeState: HazeState,
    onDismissRequest: () -> Unit,
    width: Dp = 248.dp,
    horizontalAlignFraction: Float? = null,
    animateContentSize: Boolean = true,
    onClosed: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    var mounted by remember { mutableStateOf(expanded) }
    val progress = remember { Animatable(0f) }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }
    val ready = anchorBounds != null && menuSize.height > 0

    LaunchedEffect(expanded, ready) {
        if (expanded) {
            mounted = true
            if (ready) progress.animateTo(1f, QuestPopoverOpenSpring)
        } else if (mounted) {
            progress.animateTo(0f, QuestPopoverCloseTween)
            mounted = false
            menuSize = IntSize.Zero
            onClosed()
        }
    }

    if ((!expanded && !mounted) || anchorBounds == null) return

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val rootW = constraints.maxWidth.toFloat()
        val rootH = constraints.maxHeight.toFloat()
        val marginPx = with(density) { 16.dp.toPx() }
        val widthPx = with(density) { width.toPx() }.coerceAtMost((rootW - 2 * marginPx).coerceAtLeast(1f))
        val gapPx = with(density) { 8.dp.toPx() }
        val cornerPx = with(density) { 26.dp.toPx() }
        val blurPx = with(density) { 26.dp.toPx() }
        val shadowOffsetY = with(density) { 8.dp.toPx() }

        val alignFraction = horizontalAlignFraction ?: questMenuAnchorFraction(anchorBounds.center.x, rootW)
        val anchorX = if (horizontalAlignFraction == null) {
            anchorBounds.left + anchorBounds.width * alignFraction
        } else anchorBounds.center.x
        val desiredX = anchorX - widthPx * alignFraction
        val clampedX = desiredX.coerceIn(marginPx, (rootW - widthPx - marginPx).coerceAtLeast(marginPx))
        val belowTop = (anchorBounds.bottom + gapPx).coerceIn(marginPx, (rootH - marginPx).coerceAtLeast(marginPx))
        val aboveBottom = (anchorBounds.top - gapPx).coerceIn(marginPx, (rootH - marginPx).coerceAtLeast(marginPx))
        val below = rootH - marginPx - belowTop
        val above = aboveBottom - marginPx
        val preferredHeight = with(density) { 180.dp.toPx() }
        val opensAbove = below < preferredHeight && above > below
        val availableMaxHeightDp = with(density) { (if (opensAbove) above else below).coerceAtLeast(1f).toDp() }
        val pivotX = ((anchorX - clampedX) / widthPx).coerceIn(0f, 1f)
        val menuProgress = progress.value
        val curScale = questPopoverScale(menuProgress)
        val curAlpha = questPopoverOpacity(menuProgress)
        val curSlidePx = with(density) { 12.dp.toPx() } * (menuProgress - 1f)
        val fullW = if (menuSize.width > 0) menuSize.width.toFloat() else widthPx
        val fullH = if (menuSize.height > 0) menuSize.height.toFloat() else 0f
        val curW = fullW * curScale
        val curH = fullH * curScale
        val curLeft = clampedX + fullW * pivotX * (1f - curScale)
        val layoutTop = if (opensAbove) aboveBottom - fullH - curSlidePx else belowTop + curSlidePx
        val curTop = if (opensAbove) layoutTop + fullH - curH else layoutTop

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    if (curW > 1f && curH > 1f && curAlpha > 0.01f) {
                        drawQuestMenuBackdropCutoutAndShadow(
                            left = curLeft,
                            top = curTop,
                            width = curW,
                            height = curH,
                            cornerPx = cornerPx * curScale,
                            alpha = curAlpha,
                            blurPx = blurPx,
                            shadowOffsetY = shadowOffsetY,
                        )
                    }
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest,
                ),
        ) {
            val popoverHazeStyle = rememberQuestPopoverHazeStyle()
            if (curW > 1f && curH > 1f) {
                val liveCorner = (26f * curScale).dp
                val liveShape = RoundedCornerShape(liveCorner)
                Box(
                    modifier = Modifier
                        .absoluteOffset { IntOffset(curLeft.roundToInt(), curTop.roundToInt()) }
                        .size(
                            width = with(density) { curW.toDp() },
                            height = with(density) { curH.toDp() },
                        )
                        .clip(liveShape)
                        .hazeEffect(state = hazeState, style = popoverHazeStyle) {
                            alpha = curAlpha
                        }
                        .questPopoverGlassFinish(cornerRadius = liveCorner, alpha = curAlpha),
                )
            }

            QuestMenuSurface(
                hazeState = hazeState,
                hazeAlpha = curAlpha,
                drawOwnBackdrop = false,
                drawOwnHaze = false,
                maxHeight = availableMaxHeightDp,
                animateContentSize = animateContentSize,
                modifier = Modifier
                    .absoluteOffset { IntOffset(clampedX.roundToInt(), layoutTop.roundToInt()) }
                    .width(with(density) { widthPx.toDp() })
                    .onSizeChanged { menuSize = it }
                    .graphicsLayer {
                        scaleX = curScale
                        scaleY = curScale
                        alpha = curAlpha
                        transformOrigin = TransformOrigin(pivotX, if (opensAbove) 1f else 0f)
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                content = content,
            )
        }
    }
}

@Composable
fun QuestMenuSurface(
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    hazeAlpha: Float = 1f,
    drawOwnBackdrop: Boolean = true,
    drawOwnHaze: Boolean = true,
    maxHeight: Dp = 500.dp,
    animateContentSize: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val scrollState = rememberScrollState()
    val popoverHazeStyle = rememberQuestPopoverHazeStyle()

    Box(
        modifier = modifier
            .heightIn(max = maxHeight)
            .then(
                if (drawOwnBackdrop) {
                    Modifier.drawBehind {
                        drawQuestMenuBackdropCutoutAndShadow(
                            left = 0f,
                            top = 0f,
                            width = size.width,
                            height = size.height,
                            cornerPx = cornerRadius.toPx(),
                            alpha = hazeAlpha,
                            blurPx = 26.dp.toPx(),
                            shadowOffsetY = 8.dp.toPx(),
                        )
                    }
                } else Modifier,
            )
            .clip(shape)
            .then(
                when {
                    !drawOwnHaze -> Modifier
                    hazeState == null -> Modifier
                        .background(rememberQuestFloatingCardBaseColor().copy(alpha = 0.97f))
                        .questPopoverGlassFinish(cornerRadius, hazeAlpha)
                    else -> Modifier
                        .hazeEffect(state = hazeState, style = popoverHazeStyle) { alpha = hazeAlpha }
                        .questPopoverGlassFinish(cornerRadius, hazeAlpha)
                },
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (animateContentSize) {
                        Modifier.animateContentSize(animationSpec = spring(dampingRatio = 0.86f, stiffness = 460f))
                    } else Modifier,
                )
                .verticalScroll(scrollState)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            content = content,
        )

        QuestMenuScrollIndicator(
            scrollState = scrollState,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 3.dp),
        )
    }
}

@Composable
private fun QuestMenuScrollIndicator(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
) {
    val available = scrollState.maxValue in 1 until Int.MAX_VALUE
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val dragged by interactions.collectIsDraggedAsState()
    var recentlyScrolled by remember { mutableStateOf(false) }

    LaunchedEffect(scrollState.isScrollInProgress) {
        if (scrollState.isScrollInProgress) {
            recentlyScrolled = true
        } else {
            delay(900L)
            recentlyScrolled = false
        }
    }

    val visibleAlpha by animateFloatAsState(
        targetValue = if (available && (scrollState.isScrollInProgress || recentlyScrolled || hovered || dragged)) 1f else 0f,
        animationSpec = tween(durationMillis = if (scrollState.isScrollInProgress || hovered || dragged) 120 else 300),
        label = "QuestMenuScrollAlpha",
    )

    if (!available && visibleAlpha <= 0.01f) return

    val density = LocalDensity.current
    val trackHeightDp = 88.dp
    val trackHeightPx = with(density) { trackHeightDp.toPx() }
    val innerPadPx = with(density) { 3.dp.toPx() }
    val usable = (trackHeightPx - innerPadPx * 2f).coerceAtLeast(1f)
    val thumbPx = (usable * 0.48f).coerceAtLeast(with(density) { 26.dp.toPx() })
    val travel = (usable - thumbPx).coerceAtLeast(1f)
    val fraction = if (available) (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f) else 0f

    Box(
        modifier = modifier
            .width(14.dp)
            .height(trackHeightDp)
            .alpha(visibleAlpha),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .hoverable(interactions, available)
                .draggable(
                    state = rememberDraggableState { delta ->
                        if (available) scrollState.dispatchRawDelta(delta / travel * scrollState.maxValue)
                    },
                    orientation = Orientation.Vertical,
                    enabled = available,
                    interactionSource = interactions,
                ),
        ) {
            if (!available) return@Canvas
            val outerW = (if (dragged) 11.dp else if (hovered) 9.dp else 8.dp).toPx()
            val innerW = (if (dragged) 6.dp else if (hovered) 5.dp else 4.dp).toPx()
            val thumbTop = innerPadPx + fraction * travel

            drawRoundRect(
                color = Color.White.copy(alpha = if (dragged || hovered) 0.28f else 0.20f),
                topLeft = Offset((size.width - outerW) / 2f, 0f),
                size = Size(outerW, size.height),
                cornerRadius = CornerRadius(outerW / 2f),
            )
            drawRoundRect(
                color = Color.White.copy(alpha = if (dragged) 0.94f else if (hovered) 0.82f else 0.68f),
                topLeft = Offset((size.width - innerW) / 2f, thumbTop),
                size = Size(innerW, thumbPx),
                cornerRadius = CornerRadius(innerW / 2f),
            )
        }
    }
}

@Composable
fun QuestMenuDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        thickness = 1.dp,
        color = Color(0x1FFFFFFF),
    )
}

@Composable
fun QuestMenuRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    leadingPainter: Painter? = null,
    reserveLeadingIconSpace: Boolean = false,
    checkmarkSlot: Boolean = false,
    checked: Boolean = false,
    showChevron: Boolean = false,
    destructive: Boolean = false,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val focused by source.collectIsFocusedAsState()
    val pressed by source.collectIsPressedAsState()
    val highlight by animateColorAsState(
        targetValue = when {
            !enabled -> Color.Transparent
            pressed -> Color(0x30FFFFFF)
            hovered || focused -> Color(0x1CFFFFFF)
            else -> Color.Transparent
        },
        label = "QuestMenuRowHighlight",
    )
    val baseInk = if (destructive) QuestDestructiveRed else Color.White
    val ink = baseInk.copy(alpha = if (enabled) 0.96f else 0.34f)
    val rowShape = if (subtitle == null) CircleShape else RoundedCornerShape(16.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(if (subtitle == null) 44.dp else 56.dp)
            .clip(rowShape)
            .then(if (checkmarkSlot) Modifier.semantics { selected = checked } else Modifier)
            .background(highlight)
            .hoverable(source, enabled)
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(
                start = if (checkmarkSlot) 10.dp else 14.dp,
                end = 12.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (checkmarkSlot) {
            Box(
                modifier = Modifier.width(18.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (checked) {
                    Image(
                        painter = painterResource(R.drawable.quest_checkbox_check),
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        contentScale = ContentScale.Fit,
                        colorFilter = ColorFilter.tint(ink),
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
        }

        if (leadingIcon != null || leadingPainter != null || reserveLeadingIconSpace) {
            Box(
                modifier = Modifier.width(22.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = ink.copy(alpha = ink.alpha * 0.92f),
                        modifier = Modifier.size(18.dp),
                    )
                } else if (leadingPainter != null) {
                    Icon(
                        painter = leadingPainter,
                        contentDescription = null,
                        tint = ink.copy(alpha = ink.alpha * 0.92f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = ink,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = ink.copy(alpha = ink.alpha * 0.62f),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (showChevron) {
            Spacer(Modifier.width(6.dp))
            Image(
                painter = painterResource(R.drawable.quest_chevron_right),
                contentDescription = null,
                modifier = Modifier.size(width = 7.dp, height = 12.dp),
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(ink.copy(alpha = 0.55f)),
            )
        }
    }
}

/**
 * In-menu depth subpage container with spatial scale (1.0 <-> 0.94 / 1.06) and optical blur transition.
 */
@Composable
fun QuestMenuDepthSubpage(
    inSubpage: Boolean,
    mainContent: @Composable ColumnScope.() -> Unit,
    subpageContent: @Composable ColumnScope.() -> Unit,
) {
    AnimatedContent(
        targetState = inSubpage,
        transitionSpec = {
            (fadeIn(animationSpec = tween(SubpageTransitionMillis, easing = FastOutSlowInEasing)) togetherWith
                fadeOut(animationSpec = tween(SubpageTransitionMillis, easing = FastOutSlowInEasing)))
                .using(SizeTransform(clip = true) { _, _ ->
                    tween(SubpageTransitionMillis, easing = FastOutSlowInEasing)
                })
        },
        label = "QuestMenuDepthSubpage",
    ) { showSub ->
        val transScale by transition.animateFloat(
            transitionSpec = { tween(SubpageTransitionMillis, easing = FastOutSlowInEasing) },
            label = "QuestMenuSubpageScale",
        ) { state ->
            when (state) {
                EnterExitState.PreEnter -> if (inSubpage) 1.06f else 0.94f
                EnterExitState.Visible -> 1f
                EnterExitState.PostExit -> if (inSubpage) 0.94f else 1.06f
            }
        }
        val transBlurPx by transition.animateFloat(
            transitionSpec = { tween(SubpageTransitionMillis, easing = FastOutSlowInEasing) },
            label = "QuestMenuSubpageBlur",
        ) { state ->
            when (state) {
                EnterExitState.Visible -> 0f
                else -> 12f
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = transScale
                    scaleY = transScale
                    transformOrigin = TransformOrigin.Center
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && transBlurPx > 0.3f) {
                        renderEffect = android.graphics.RenderEffect
                            .createBlurEffect(transBlurPx, transBlurPx, android.graphics.Shader.TileMode.CLAMP)
                            .asComposeRenderEffect()
                    }
                },
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (showSub) subpageContent() else mainContent()
        }
    }
}
