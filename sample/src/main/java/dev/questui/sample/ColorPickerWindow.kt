package dev.questui.sample

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import dev.questui.QuestColorPicker
import dev.questui.QuestColorPickerLabels
import dev.questui.QuestColorPickerMode
import dev.questui.QuestTheme
import dev.questui.configureQuestGlass

class ColorPickerWindow : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialMode = QuestColorPickerMode.entries.firstOrNull {
            it.name == intent.getStringExtra("colorPicker")
        } ?: return finish()
        configureQuestGlass()
        val preferences = getSharedPreferences("gallery", MODE_PRIVATE)
        setContent {
            QuestTheme {
                val language = rememberAppLanguage(preferences)
                val appearance = rememberAppearance(preferences)
                var selected by rememberSaveable { mutableIntStateOf(0xFFFF5505.toInt()) }
                Box(Modifier.galleryWindow(appearance).verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.TopCenter) {
                    QuestColorPicker(
                        color = Color(selected),
                        onColorChange = { selected = it.toArgb() },
                        onClose = ::finishAndRemoveTask,
                        initialMode = initialMode,
                        labels = if (language == Language.ZH) QuestColorPickerLabels(
                            title = "颜色", grid = "色格", spectrum = "光谱", slides = "滑块",
                            opacity = "不透明度", red = "红色", green = "绿色", blue = "蓝色",
                            hex = "RGB 十六进制颜色 #", close = "关闭", add = "添加颜色",
                        ) else QuestColorPickerLabels(),
                    )
                }
            }
        }
    }
}
