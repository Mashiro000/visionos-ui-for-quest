package dev.questui.sample

import dev.questui.QuestToggle

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.questui.QuestActivityIndicator
import dev.questui.QuestProgressBar
import dev.questui.QuestScrollIndicator

@Composable
internal fun ProgressIndicatorGallery(language: Language) {
    var animated by rememberSaveable { mutableStateOf(false) }
    val phase = if (animated) {
        val loop = rememberInfiniteTransition(label = "Progress")
        loop.animateFloat(0f, 1f, infiniteRepeatable(tween(2200), RepeatMode.Reverse), label = "Fill").value
    } else 0f
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(language("Animate", "动态演示"))
            QuestToggle(animated, { animated = it })
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val sideBySide = maxWidth >= 690.dp
            val groups: @Composable () -> Unit = {
                ProgressSamples(language("Dark background", "深色背景"), false, phase, animated)
                ProgressSamples(language("Light background", "浅色背景"), true, phase, animated)
            }
            if (sideBySide) Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { groups() }
            else Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { groups() }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(28, 44, 52).forEach { QuestActivityIndicator(it.dp, animated) }
        }
    }
}

@Composable
private fun ProgressSamples(title: String, light: Boolean, phase: Float, animated: Boolean) {
    val ink = if (light) Color.Black else Color.White
    Surface(color = if (light) Color(0xFFEAEAEA) else Color(0xFF252528), shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.widthIn(max = 330.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(title, color = ink)
            repeat(11) { index ->
                val base = index / 10f
                val progress = if (animated) base + (1f - base) * phase else base
                Text("${index * 10}%", color = ink, style = MaterialTheme.typography.labelSmall)
                QuestProgressBar(progress, lightBackground = light)
            }
        }
    }
}

@Composable
internal fun ScrollIndicatorGallery(language: Language) {
    val state = rememberScrollState()
    Row(Modifier.widthIn(max = 560.dp).fillMaxWidth().height(340.dp)
        .background(Color.White.copy(alpha = .06f), RoundedCornerShape(12.dp))
        .padding(horizontal = 12.dp)) {
        Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(state).padding(horizontal = 8.dp)) {
            repeat(20) { index ->
                Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.CenterStart) {
                    Text(language("Item ${index + 1}", "项目 ${index + 1}"))
                }
                HorizontalDivider(color = Color.White.copy(alpha = .12f))
            }
        }
        QuestScrollIndicator(state, language("Scroll indicator", "滚动指示器"), Modifier.padding(vertical = 12.dp))
    }
}
