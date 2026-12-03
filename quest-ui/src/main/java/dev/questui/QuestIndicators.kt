package dev.questui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun QuestProgressBar(progress: Float, modifier: Modifier = Modifier, lightBackground: Boolean = false) {
    val fraction = progress.coerceIn(0f, 1f)
    val ink = if (lightBackground) Color.Black else Color.White
    Canvas(modifier.width(288.dp).height(4.dp).semantics {
        progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
    }) {
        val radius = size.height / 2
        drawRoundRect(ink.copy(alpha = .18f), cornerRadius = CornerRadius(radius))
        if (fraction > 0f) {
            val width = size.width * fraction
            drawRoundRect(ink.copy(alpha = .9f), size = Size(width, size.height),
                cornerRadius = CornerRadius(minOf(radius, width / 2), radius))
        }
    }
}

@Composable
fun QuestActivityIndicator(size: Dp, animated: Boolean = false, modifier: Modifier = Modifier) {
    val rotation = if (animated) {
        val transition = rememberInfiniteTransition(label = "Activity")
        val phase = transition.animateFloat(0f, 12f,
            infiniteRepeatable(tween(900, easing = LinearEasing)), label = "Spokes")
        phase.value.toInt()
    } else 0
    Canvas(modifier.size(size).semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }) {
        repeat(12) { index ->
            val angle = index * Math.PI / 6
            val direction = Offset(kotlin.math.sin(angle).toFloat(), -kotlin.math.cos(angle).toFloat())
            val age = (rotation - index + 12) % 12
            drawLine(Color.White.copy(alpha = 1f - age * .07f),
                center + direction * (this.size.width * .27f),
                center + direction * (this.size.width * .44f),
                strokeWidth = this.size.width * .074f, cap = StrokeCap.Round)
        }
    }
}

@Composable
fun QuestScrollIndicator(state: ScrollState, label: String, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.width(16.dp).fillMaxHeight()) {
        val track = constraints.maxHeight.toFloat()
        val thumb = with(androidx.compose.ui.platform.LocalDensity.current) { 96.dp.toPx() }.coerceAtMost(track)
        val travel = track - thumb
        val interactions = remember { MutableInteractionSource() }
        val hovered by interactions.collectIsHoveredAsState()
        val dragged by interactions.collectIsDraggedAsState()
        val scope = rememberCoroutineScope()
        val available = state.maxValue in 1 until Int.MAX_VALUE && travel > 0
        val fraction = if (available) state.value.toFloat() / state.maxValue else 0f
        Canvas(Modifier.fillMaxSize().hoverable(interactions, available)
            .draggable(rememberDraggableState { delta ->
                if (available) state.dispatchRawDelta(delta / travel * state.maxValue)
            }, Orientation.Vertical, enabled = available, interactionSource = interactions)
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                if (available) setProgress { target ->
                    scope.launch { state.scrollTo((target.coerceIn(0f, 1f) * state.maxValue).roundToInt()) }
                    true
                }
            }) {
            val width = (if (dragged) 10.dp else if (hovered) 8.dp else 4.dp).toPx()
            if (available) drawRoundRect(Color.White.copy(alpha = if (dragged) .9f else if (hovered) .65f else .4f),
                topLeft = Offset((size.width - width) / 2f, fraction * travel),
                size = Size(width, thumb), cornerRadius = CornerRadius(width / 2))
        }
    }
}
