package dev.questui.sample

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import dev.questui.QuestTheme
import dev.questui.configureQuestGlass
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.questui.QuestDatePicker
import dev.questui.QuestTimePicker
import java.time.LocalDate
import java.util.Locale

class PickerWindow : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureQuestGlass()
        val preferences = getSharedPreferences("gallery", MODE_PRIVATE)
        setContent {
            QuestTheme {
                Box(Modifier.galleryWindow(rememberAppearance(preferences)).padding(20.dp)) {
                    PickerGallery(rememberAppLanguage(preferences))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PickerGallery(language: Language) {
    var day by rememberSaveable { mutableLongStateOf(LocalDate.of(2025, 6, 9).toEpochDay()) }
    var hour by rememberSaveable { mutableIntStateOf(9) }
    var minute by rememberSaveable { mutableIntStateOf(41) }
    var dateExpanded by rememberSaveable { mutableStateOf(true) }
    var timeExpanded by rememberSaveable { mutableStateOf(true) }
    val locale = if (language == Language.ZH) Locale.SIMPLIFIED_CHINESE else Locale.US
    val date = LocalDate.ofEpochDay(day)
    FlowRow(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            PickerValue(date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))) {
                dateExpanded = !dateExpanded
            }
            if (dateExpanded) QuestDatePicker(date, { day = it.toEpochDay() }, locale = locale,
                previousMonthLabel = language("Previous month", "上个月"),
                nextMonthLabel = language("Next month", "下个月"))
        }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            PickerValue(LocalTime.of(hour, minute).format(DateTimeFormatter.ofPattern("h:mm a", locale))) {
                timeExpanded = !timeExpanded
            }
            if (timeExpanded) QuestTimePicker(hour, minute, { h, m -> hour = h; minute = m },
                labels = listOf(language("Hour", "小时"), language("Minute", "分钟"), language("Period", "时段")),
                periods = listOf(language("AM", "上午"), language("PM", "下午")))
        }
    }
}


@Composable
private fun PickerValue(value: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(12.dp), color = Color.White) {
        Box(Modifier.height(44.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            Text(value, color = Color.Black, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
        }
    }
}
