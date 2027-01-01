package dev.questui.sample

import android.view.ContextThemeWrapper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import metavrx.layout.window.compose.SpatialWindow
import metavrx.layout.window.compose.layout.OffsetStep
import metavrx.layout.window.compose.layout.WindowAnchor
import metavrx.layout.window.compose.layout.WindowEdge
import metavrx.layout.window.compose.layout.WindowModifier
import metavrx.layout.window.compose.layout.anchor
import metavrx.layout.window.compose.layout.offset
import metavrx.layout.window.compose.layout.size
import metavrx.layout.window.compose.state.WindowFallback
import metavrx.layout.window.compose.state.WindowLifecycle
import metavrx.layout.window.compose.state.rememberWindowState

private val ShadowPadding = 16.dp
internal val CollapsedRailWidth = 68.dp
private val RailGap = 28.dp
internal val ExpandedRailWidth = 137.dp
internal val InlineRailSpace = CollapsedRailWidth + RailGap

@Composable
internal fun ExampleAccessory(
    key: String,
    placement: WindowModifier,
    modifier: Modifier,
    onSpatialChanged: ((Boolean) -> Unit)? = null,
    shadowPadding: Dp = ShadowPadding,
    content: @Composable () -> Unit,
) {
    val state = rememberWindowState()
    val lifecycle by state.lifecycle.collectAsState()
    val spatial = lifecycle == WindowLifecycle.Active
    val context = LocalContext.current
    val transparentContext = remember(context) { ContextThemeWrapper(context, R.style.QuestTransparentWindow) }
    SideEffect { onSpatialChanged?.invoke(spatial) }
    Box(modifier) {
        CompositionLocalProvider(LocalContext provides transparentContext) {
            SpatialWindow(
                key = key,
                modifier = placement,
                windowState = state,
                fallbackStrategy = WindowFallback.Inline,
            ) {
                val windowLifecycle by state.lifecycle.collectAsState()
                // Match Animeko: reserve room for the shadow in the child surface.
                Box(Modifier.padding(if (windowLifecycle == WindowLifecycle.Active) shadowPadding else 0.dp)) {
                    content()
                }
            }
        }
    }
}

internal fun railPlacement(
    items: Int,
    y: Dp,
    outsideParent: Boolean = true,
    shadowPadding: Dp = ShadowPadding,
    sunk: Boolean = false,
): WindowModifier =
    WindowModifier.size(ExpandedRailWidth + shadowPadding * 2, (items * 56 + 12).dp + shadowPadding * 2)
        .anchor(WindowAnchor(parent = WindowEdge.Start, child = WindowEdge.Start))
        .offset(
            x = shadowPadding + (if (outsideParent) InlineRailSpace else 0.dp),
            y = y,
            z = if (sunk) -OffsetStep.Near else OffsetStep.Near,
        )

internal val ExampleToolbarHeight = 68.dp
internal val ExampleTooltipHeight = 26.dp
private val ToolbarCenterY = (-2).dp
private val SymbolToolbarWidth = 308.dp
private val SymbolToolbarX = (-13).dp

internal fun toolbarPlacement(symbols: Boolean): WindowModifier =
    WindowModifier.size(
        (if (symbols) SymbolToolbarWidth else 476.dp) + ShadowPadding * 2,
        ExampleToolbarHeight + ShadowPadding * 2,
    )
        .anchor(WindowAnchor(parent = WindowEdge.Bottom, child = WindowEdge.Center))
        .offset(x = if (symbols) SymbolToolbarX else 0.dp, y = ToolbarCenterY, z = OffsetStep.Near)

internal fun toolbarTooltipPlacement(): WindowModifier =
    WindowModifier.size(SymbolToolbarWidth, ExampleTooltipHeight)
        .anchor(WindowAnchor(parent = WindowEdge.Bottom, child = WindowEdge.Center))
        .offset(
            x = SymbolToolbarX,
            y = ToolbarCenterY - (ExampleToolbarHeight + ExampleTooltipHeight) / 2,
            z = OffsetStep.Near,
        )

internal fun homeEditDonePlacement(): WindowModifier =
    WindowModifier.size(164.dp + ShadowPadding * 2, 52.dp + ShadowPadding * 2)
        .anchor(WindowAnchor(parent = WindowEdge.Top, child = WindowEdge.Bottom))
        .offset(x = 0.dp, y = (-12).dp, z = OffsetStep.Near)
