package dev.questui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

enum class QuestColorPickerMode { GRID, SPECTRUM, SLIDES }

data class QuestColorPickerLabels(
    val title: String = "Color", val grid: String = "Grid", val spectrum: String = "Spectrum",
    val slides: String = "Slides", val opacity: String = "Opacity", val red: String = "Red",
    val green: String = "Green", val blue: String = "Blue", val hex: String = "RGB Hex Color #",
    val close: String = "Close", val add: String = "Add color",
)

private val PickerWell = Color.Black.copy(alpha = .28f)
private val PickerSecondary = Color.White.copy(alpha = .66f)
private val PickerDefault = 0xFF5505

@Composable
fun QuestColorPicker(
    color: Color,
    onColorChange: (Color) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    initialMode: QuestColorPickerMode = QuestColorPickerMode.GRID,
    labels: QuestColorPickerLabels = QuestColorPickerLabels(),
) {
    var mode by rememberSaveable(initialMode) { mutableStateOf(initialMode) }
    var swatches by rememberSaveable { mutableStateOf(PickerSwatches.toIntArray()) }
    val argb = color.toArgb()
    val rgb = argb and 0xFFFFFF
    val opaque = pickerColor(rgb)
    val changeRgb = { next: Int -> onColorChange(pickerColor(next).copy(alpha = color.alpha)) }

    Column(modifier.widthIn(max = 408.dp).fillMaxWidth().padding(horizontal = 24.dp)) {
        Box(Modifier.fillMaxWidth().height(92.dp), contentAlignment = Alignment.Center) {
            Text(labels.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp)
            PickerIconButton(labels.close, R.drawable.quest_color_close, Modifier.align(Alignment.CenterStart), onClose)
        }
        Row(
            Modifier.fillMaxWidth().height(44.dp).clip(CircleShape).background(PickerWell)
                .border(1.dp, Color.White.copy(alpha = .26f), CircleShape).padding(4.dp).selectableGroup(),
        ) {
            val modeLabels = listOf(labels.grid, labels.spectrum, labels.slides)
            QuestColorPickerMode.entries.forEachIndexed { index, item ->
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                        .background(if (mode == item) Color.White.copy(alpha = .26f) else Color.Transparent)
                        .selectable(mode == item, role = Role.Tab, onClick = { mode = item }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(modeLabels[index], color = if (mode == item) Color.White else PickerSecondary,
                        fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        when (mode) {
            QuestColorPickerMode.GRID -> ColorGrid(rgb, changeRgb)
            QuestColorPickerMode.SPECTRUM -> Spectrum(rgb, labels.spectrum, changeRgb)
            QuestColorPickerMode.SLIDES -> {
                ColorTrack(labels.red, color.red, listOf(opaque.copy(red = 0f), opaque.copy(red = 1f))) {
                    onColorChange(color.copy(red = it))
                }
                Spacer(Modifier.height(16.dp))
                ColorTrack(labels.green, color.green, listOf(opaque.copy(green = 0f), opaque.copy(green = 1f))) {
                    onColorChange(color.copy(green = it))
                }
                Spacer(Modifier.height(16.dp))
                ColorTrack(labels.blue, color.blue, listOf(opaque.copy(blue = 0f), opaque.copy(blue = 1f))) {
                    onColorChange(color.copy(blue = it))
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(labels.hex, Modifier.weight(1f), color = PickerSecondary, textAlign = TextAlign.End,
                        fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    PickerField(hex(rgb), labels.hex, "", KeyboardType.Ascii, 6, { it in "0123456789abcdefABCDEF" }) {
                        if (it.length == 6) it.toIntOrNull(16)?.let(changeRgb)
                    }
                }
            }
        }
        Spacer(Modifier.height(if (mode == QuestColorPickerMode.SLIDES) 8.dp else 16.dp))
        ColorTrack(labels.opacity, color.alpha, listOf(opaque.copy(alpha = 0f), opaque), checker = true) {
            onColorChange(opaque.copy(alpha = it))
        }
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth().height(104.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            val shape = RoundedCornerShape(24.dp)
            Box(Modifier.weight(104f).fillMaxHeight().clip(shape)) {
                Checkerboard(Modifier.matchParentSize())
                Box(Modifier.matchParentSize().background(color))
            }
            Column(Modifier.weight(236f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                repeat(2) { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        repeat(4) { column ->
                            val index = row * 4 + column
                            if (index == 7) {
                                PickerIconButton(labels.add, R.drawable.quest_color_add) {
                                    if (rgb !in swatches) swatches = (intArrayOf(rgb) + swatches).take(7).toIntArray()
                                }
                            } else {
                                val value = swatches[index]
                                Box(
                                    Modifier.size(44.dp).clip(CircleShape).background(pickerColor(value))
                                        .selectable(rgb == value, role = Role.RadioButton, onClick = { changeRgb(value) })
                                        .semantics { contentDescription = "#${hex(value)}" },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (rgb == value) Box(Modifier.size(37.dp).border(1.5.dp, Color.White, CircleShape))
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ColorGrid(rgb: Int, change: (Int) -> Unit) {
    val selected = PickerGrid.indexOf(rgb).let { if (it == -1 && rgb == PickerDefault) 66 else it }
    Column(Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(16.dp)).selectableGroup()) {
        repeat(10) { row ->
            Row(Modifier.weight(1f)) {
                repeat(12) { column ->
                    val index = row * 12 + column
                    val value = PickerGrid[index]
                    val chosen = selected == index
                    Box(
                        Modifier.weight(1f).fillMaxHeight().background(pickerColor(if (chosen) rgb else value))
                            .then(if (chosen) Modifier.border(2.dp, Color.White) else Modifier)
                            .selectable(chosen, role = Role.RadioButton, onClick = { change(value) })
                            .semantics { contentDescription = "#${hex(value)}" },
                    )
                }
            }
        }
    }
}

@Composable
private fun Spectrum(rgb: Int, label: String, change: (Int) -> Unit) {
    val bitmap = ImageBitmap.imageResource(R.drawable.quest_color_spectrum)
    val pixels = remember(bitmap) { bitmap.toPixelMap() }
    var picked by remember { mutableStateOf<Pair<Int, Offset>?>(null) }
    val marker = picked?.takeIf { it.first == rgb }?.second ?: remember(pixels, rgb) {
        if (rgb == PickerDefault) Offset(.514f, .052f) else nearestColor(pixels, rgb)
    }
    val currentChange by rememberUpdatedState(change)
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(300.dp)
            .semantics { contentDescription = label }
            .pointerInput(pixels) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    fun update(point: Offset) {
                        val x = (point.x / size.width).coerceIn(0f, 1f)
                        val y = (point.y / size.height).coerceIn(0f, 1f)
                        val color = pixels[(x * (pixels.width - 1)).roundToInt(),
                            (y * (pixels.height - 1)).roundToInt()].toArgb() and 0xFFFFFF
                        picked = color to Offset(x, y)
                        currentChange(color)
                    }
                    update(down.position)
                    down.consume()
                    do {
                        val event = awaitPointerEvent()
                        val pointer = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (pointer.pressed) update(pointer.position)
                        pointer.consume()
                    } while (pointer.pressed)
                }
            },
    ) {
        Image(bitmap, null, Modifier.matchParentSize().clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.FillBounds)
        Box(Modifier.offset(x = maxWidth * marker.x - 18.dp, y = 300.dp * marker.y - 18.dp)
            .size(36.dp).background(pickerColor(rgb), CircleShape).border(2.dp, Color.White, CircleShape))
    }
}

private fun nearestColor(pixels: PixelMap, rgb: Int): Offset {
    val target = pickerColor(rgb)
    var distance = Float.MAX_VALUE
    var nearest = Offset(.5f, .5f)
    for (y in 1 until pixels.height step 4) {
        for (x in 1 until pixels.width step 4) {
            val p = pixels[x, y]
            val red = p.red - target.red
            val green = p.green - target.green
            val blue = p.blue - target.blue
            val difference = red * red + green * green + blue * blue
            if (difference < distance) {
                distance = difference
                nearest = Offset(x.toFloat() / pixels.width, y.toFloat() / pixels.height)
            }
        }
    }
    return nearest
}

@Composable
private fun ColorTrack(
    label: String, value: Float, stops: List<Color>, checker: Boolean = false, change: (Float) -> Unit,
) {
    val update by rememberUpdatedState(change)
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.height(20.dp).padding(start = 2.dp), contentAlignment = Alignment.CenterStart) {
            Text(label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            BoxWithConstraints(
                Modifier.weight(1f).height(44.dp).clip(CircleShape)
                    .semantics {
                        contentDescription = label
                        progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f)
                        setProgress { update(it.coerceIn(0f, 1f)); true }
                    }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            val inset = 22.dp.toPx()
                            fun fraction(x: Float) = ((x - inset) / (size.width - inset * 2).coerceAtLeast(1f))
                                .coerceIn(0f, 1f)
                            update(fraction(down.position.x))
                            down.consume()
                            do {
                                val p = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                if (p.pressed) update(fraction(p.position.x))
                                p.consume()
                            } while (p.pressed)
                        }
                    },
            ) {
                if (checker) Checkerboard(Modifier.matchParentSize())
                Box(Modifier.matchParentSize().background(Brush.horizontalGradient(stops))
                    .border(1.dp, Color.White.copy(alpha = .26f), CircleShape))
                val travel = (maxWidth - 44.dp).coerceAtLeast(0.dp)
                Box(Modifier.offset(x = 6.dp + travel * value, y = 6.dp).size(32.dp)
                    .background(lerp(stops.first(), stops.last(), value), CircleShape)
                    .border(2.dp, Color.White, CircleShape))
            }
            PickerField((value * 100f).roundToInt().toString(), label, "%", KeyboardType.Number, 3,
                { it in '0'..'9' }) {
                it.toIntOrNull()?.let { percent -> change(percent.coerceIn(0, 100) / 100f) }
            }
        }
    }
}

@Composable
private fun PickerField(
    value: String, label: String, suffix: String, keyboard: KeyboardType, limit: Int,
    valid: (Char) -> Boolean, change: (String) -> Unit,
) {
    var draft by remember { mutableStateOf(value) }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(value, focused) { if (!focused) draft = value }
    QuestTextField(
        value = if (focused) draft else value,
        onValueChange = {
            draft = it.filter(valid).take(limit).uppercase()
            change(draft)
        },
        label = label,
        modifier = Modifier.width(88.dp).onFocusChanged { focused = it.isFocused },
        shape = QuestTextFieldShape.Pill,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        textAlign = TextAlign.Center,
        horizontalPadding = 6.dp,
        trailing = { if (!focused && suffix.isNotEmpty()) Text(suffix, color = Color.White) },
    )
}

@Composable
private fun PickerIconButton(label: String, icon: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = .21f))
            .clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(icon), null, Modifier.size(20.dp))
    }
}

@Composable
private fun Checkerboard(modifier: Modifier) {
    Canvas(modifier) {
        val square = 10.dp.toPx()
        for (y in 0..(size.height / square).toInt()) for (x in 0..(size.width / square).toInt()) {
            drawRect(if ((x + y) % 2 == 0) Color(0xFFD5D5D5) else Color(0xFF898989),
                Offset(x * square, y * square), Size(square, square))
        }
    }
}

private fun pickerColor(rgb: Int) = Color(rgb or 0xFF000000.toInt())
private fun hex(rgb: Int) = rgb.toString(16).uppercase().padStart(6, '0')
