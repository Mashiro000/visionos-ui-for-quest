package dev.questui

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class VisionGlassMaterial(val edgeWidth: Dp = 1.4.dp, val reflection: Float = .22f)

val LocalVisionGlassMaterial = staticCompositionLocalOf { VisionGlassMaterial() }

/** Panel-local view direction. A spatial host may supply its own tracked direction. */
val LocalVisionViewDirection = staticCompositionLocalOf<State<Offset>?> { null }

fun Modifier.visionSpecularBorder(
    radius: Dp,
    interactions: MutableInteractionSource? = null,
    inset: Dp = 0.dp,
    material: VisionGlassMaterial? = null,
): Modifier = composed {
    val hovered = interactions?.collectIsHoveredAsState()?.value == true
    val focused = interactions?.collectIsFocusedAsState()?.value == true
    val pressed = interactions?.collectIsPressedAsState()?.value == true
    val intensity = animateFloatAsState(if (pressed) 1f else if (hovered || focused) .55f else 0f)
    val pointer = remember { mutableStateOf(Offset.Zero) }
    val hostView = LocalVisionViewDirection.current
    val style = material ?: LocalVisionGlassMaterial.current
    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val position = event.changes.firstOrNull()?.position
                if (event.type == PointerEventType.Exit) {
                    pointer.value = Offset.Zero
                } else if (position != null && size.width > 0 && size.height > 0) {
                    pointer.value = Offset(
                        (position.x / size.width * 2f - 1f).coerceIn(-1f, 1f),
                        (position.y / size.height * 2f - 1f).coerceIn(-1f, 1f),
                    ) * .65f
                }
            }
        }
    }.drawWithCache {
        if (Build.VERSION.SDK_INT < 33 || size.minDimension <= inset.toPx() * 2f) {
            onDrawWithContent { drawContent() }
        } else {
            val shader = RuntimeShader(EdgeShader)
            val brush = ShaderBrush(shader)
            val padding = inset.toPx()
            val halfWidth = size.width / 2f - padding
            val halfHeight = size.height / 2f - padding
            shader.setFloatUniform("center", size.width / 2f, size.height / 2f)
            shader.setFloatUniform("extent", halfWidth, halfHeight)
            shader.setFloatUniform("radius", radius.toPx().coerceIn(0f, minOf(halfWidth, halfHeight)))
            shader.setFloatUniform("edge", style.edgeWidth.toPx().coerceAtLeast(.5f))
            onDrawWithContent {
                drawContent()
                val view = hostView?.value ?: pointer.value
                shader.setFloatUniform("view", view.x, view.y)
                shader.setFloatUniform("strength", style.reflection + intensity.value * .36f)
                drawRect(brush)
            }
        }
    }
}

@Composable
fun VisionGlassSurface(
    modifier: Modifier = Modifier,
    radius: Dp = 12.dp,
    content: @Composable () -> Unit,
) {
    Box(modifier.visionSpecularBorder(radius)) { content() }
}

@Composable
fun VisionGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    radius: Dp = 12.dp,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    Box(modifier.clickable(interactionSource = interactions, indication = null,
        enabled = enabled, role = Role.Button, onClick = onClick)
        .visionSpecularBorder(radius, interactions)) { content() }
}

private const val EdgeShader = """
uniform float2 center;
uniform float2 extent;
uniform float radius;
uniform float edge;
uniform float strength;
uniform float2 view;
float distanceToEdge(float2 p) {
    float2 q = abs(p - center) - extent + radius;
    return length(max(q, 0.0)) + min(max(q.x,q.y),0.0) - radius;
}
half4 main(float2 p) {
    float d = distanceToEdge(p);
    if (d < -edge * 2.0 || d > 0.5) return half4(0.0);
    float band = (1.0 - smoothstep(.0, edge * 1.3, abs(d + edge * .55))) *
                 (1.0 - smoothstep(-.45, .5, d));
    float2 gradient = float2(
        distanceToEdge(p + float2(.5,0)) - distanceToEdge(p - float2(.5,0)),
        distanceToEdge(p + float2(0,.5)) - distanceToEdge(p - float2(0,.5)));
    float bevel = smoothstep(-edge * 1.8, .5, d);
    float3 normal = normalize(float3(gradient * (.22 + bevel), .55));
    float3 camera = normalize(float3(view, 1.0));
    float3 light = normalize(float3(-.65,-.8,1.0));
    float facing = clamp(dot(normal,camera),0.0,1.0);
    float fresnel = .04 + .96 * pow(1.0 - facing,5.0);
    float specular = pow(max(dot(normal,normalize(light + camera)),0.0),24.0);
    float reflection = pow(max(dot(normal,light),0.0),4.0);
    float a = clamp(band * strength * (fresnel * .6 + specular + reflection * .75),0.0,.52);
    return half4(half3(.91,.96,1.0) * a,a);
}
"""
