package dev.questui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale
import androidx.compose.animation.core.animateFloatAsState

private val PickerShape = RoundedCornerShape(36.dp)
private val PickerBackground = Color(0x40959595)

@Composable
fun QuestDatePicker(
    date: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    locale: Locale = Locale.getDefault(),
    previousMonthLabel: String = "Previous month",
    nextMonthLabel: String = "Next month",
) {
    var month by remember(date) { mutableStateOf(YearMonth.from(date)) }
    val firstDay = WeekFields.of(locale).firstDayOfWeek
    val start = (month.atDay(1).dayOfWeek.value - firstDay.value + 7) % 7
    val format = DateTimeFormatter.ofPattern(if (locale.language == "zh") "yyyy年M月" else "MMMM yyyy", locale)
    val headerDate = if (YearMonth.from(date) == month) date.format(
        DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM).withLocale(locale))
    else month.atDay(1).format(format)
    Column(modifier.size(436.dp, 432.dp).clip(PickerShape).background(PickerBackground)
        .visionSpecularBorder(36.dp).padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.height(44.dp).clip(CircleShape).background(Color.White.copy(alpha = .2f))
                .padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
                Text("$headerDate ›", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
            Spacer(Modifier.weight(1f))
            DateCell("‹", previousMonthLabel, false, navigation = true) { month = month.minusMonths(1) }
            Spacer(Modifier.width(16.dp))
            DateCell("›", nextMonthLabel, false, navigation = true) { month = month.plusMonths(1) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            repeat(7) { index ->
                Box(Modifier.size(44.dp, 32.dp), contentAlignment = Alignment.Center) {
                    Text(firstDay.plus(index.toLong()).getDisplayName(TextStyle.SHORT, locale),
                        color = Color.White.copy(alpha = .4f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        repeat(if (start + month.lengthOfMonth() > 35) 6 else 5) { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                repeat(7) { column ->
                    val day = row * 7 + column - start + 1
                    if (day in 1..month.lengthOfMonth()) {
                        val candidate = month.atDay(day)
                        DateCell(day.toString(),
                            candidate.format(DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.LONG).withLocale(locale)),
                            candidate == date) { onDateChange(candidate) }
                    } else Spacer(Modifier.size(44.dp))
                }
            }
        }
    }
}

@Composable
private fun DateCell(text: String, label: String, chosen: Boolean, navigation: Boolean = false, action: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    Box(Modifier.size(44.dp).clip(CircleShape)
        .background(when {
            chosen -> Color.White
            hovered -> Color.White.copy(alpha = .32f)
            navigation -> Color.White.copy(alpha = .20f)
            else -> Color.Transparent
        }).clickable(interactionSource = interactions, indication = null, role = Role.Button, onClick = action)
        .semantics { contentDescription = label; selected = chosen }, contentAlignment = Alignment.Center) {
        Text(text, color = if (chosen) Color.Black else Color.White, fontSize = if (navigation) 28.sp else 20.sp,
            fontWeight = FontWeight.Medium)
    }
}

@Composable
fun QuestTimePicker(
    hour: Int,
    minute: Int,
    onTimeChange: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    labels: List<String> = listOf("Hour", "Minute", "Period"),
    periods: List<String> = listOf("AM", "PM"),
) {
    require(hour in 0..23 && minute in 0..59)
    val period = hour / 12
    fun update(h: Int, m: Int, p: Int) = onTimeChange(h + p * 12, m)
    Box(modifier.size(254.dp, 236.dp).clip(PickerShape).background(PickerBackground)
        .visionSpecularBorder(36.dp).padding(start = 16.dp), contentAlignment = Alignment.CenterStart) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TimeWheel((1..12).map(Int::toString).let { listOf(it.last()) + it.dropLast(1) },
                hour % 12, labels[0], Modifier.width(64.dp)) { update(it, minute, period) }
            TimeWheel((0..59).map { it.toString().padStart(2, '0') },
                minute, labels[1], Modifier.width(64.dp)) { update(hour % 12, it, period) }
            TimeWheel(periods, period, labels[2], Modifier.width(64.dp)) { update(hour % 12, minute, it) }
        }
    }
}

@Composable
private fun TimeWheel(values: List<String>, selectedIndex: Int, label: String, modifier: Modifier, change: (Int) -> Unit) {
    val state = rememberLazyListState(selectedIndex)
    val centered by remember(state) {
        derivedStateOf {
            val layout = state.layoutInfo
            val center = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
            layout.visibleItemsInfo.minByOrNull {
                kotlin.math.abs(it.offset + it.size / 2 - center)
            }?.index ?: state.firstVisibleItemIndex
        }
    }
    val latestChange by rememberUpdatedState(change)
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val scope = rememberCoroutineScope()
    val bend = animateFloatAsState(if (state.isScrollInProgress) 1f else 0f, label = "Roller curvature")
    LaunchedEffect(state) {
        snapshotFlow { if (!state.isScrollInProgress && state.layoutInfo.visibleItemsInfo.isNotEmpty()) centered else null }
            .collect { if (it != null) latestChange(it.coerceIn(values.indices)) }
    }
    LaunchedEffect(selectedIndex) {
        if (!state.isScrollInProgress && centered != selectedIndex) state.scrollToItem(selectedIndex)
    }
    LazyColumn(modifier.height(204.dp).clip(RoundedCornerShape(22.dp))
        .hoverable(interactions)
        .background(if (hovered) Color.White.copy(alpha = .08f) else Color.Transparent)
        .semantics { contentDescription = label },
        state = state, contentPadding = PaddingValues(vertical = 86.dp),
        flingBehavior = rememberSnapFlingBehavior(state)) {
        items(values.size) { index ->
            Box(Modifier.fillMaxWidth().height(32.dp)
                .clickable {
                    scope.launch { state.animateScrollToItem(index) }
                }, contentAlignment = Alignment.Center) {
                Text(values[index], modifier = Modifier.graphicsLayer {
                    val layout = state.layoutInfo
                    val item = layout.visibleItemsInfo.firstOrNull { it.index == index }
                    if (item != null) {
                        val center = (layout.viewportStartOffset + layout.viewportEndOffset) / 2f
                        val distance = (item.offset + item.size / 2f - center) / item.size
                        val angle = (distance * 24f).coerceIn(-74f, 74f) * bend.value
                        rotationX = -angle
                        translationY = distance.coerceIn(-1f, 1f) * 6.dp.toPx()
                        cameraDistance = 12.dp.toPx() * 8f
                        scaleX = 1f - kotlin.math.abs(angle) * .002f
                        val distanceFromCenter = kotlin.math.abs(distance)
                        alpha = (1f - distanceFromCenter * .6f).coerceIn(.4f, 1f) *
                            (3.25f - distanceFromCenter).coerceIn(0f, 1f)
                    }
                }, color = Color.White, fontSize = if (index == centered) 29.sp else 22.sp,
                    fontWeight = if (index == centered) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
            }
        }
    }
}
