package dev.questui.sample

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import dev.questui.QuestKeyboard
import dev.questui.QuestKeyboardLabels
import dev.questui.QuestTheme
import dev.questui.configureQuestGlass
import kotlinx.coroutines.launch

class KeyboardWindow : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureQuestGlass()
        val preferences = getSharedPreferences("gallery", MODE_PRIVATE)
        setContent {
            QuestTheme {
                val language = rememberAppLanguage(preferences)
                val appearance = rememberAppearance(preferences)
                var value by rememberSaveable(stateSaver = TextFieldValue.Saver) {
                    mutableStateOf(TextFieldValue("Hello", TextRange(5)))
                }
                val snackbar = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()
                val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
                    if (result.resultCode == Activity.RESULT_OK) {
                        result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { speech ->
                            val start = value.selection.min
                            val end = value.selection.max
                            val separator = if (start > 0 && !value.text[start - 1].isWhitespace()) " " else ""
                            val inserted = separator + speech
                            value = TextFieldValue(value.text.replaceRange(start, end, inserted), TextRange(start + inserted.length))
                        }
                    }
                }
                val glass = if (appearance.hasAmbientSample) appearance.tint else Color(0xFF959595)
                Box(
                    Modifier.fillMaxSize().background(glass.copy(alpha = appearance.windowOpacity / 100f))
                        .systemBarsPadding(),
                ) {
                    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                        contentAlignment = Alignment.TopCenter) {
                        QuestKeyboard(
                            value = value,
                            onValueChange = { value = it },
                            suggestions = suggestions(value.text),
                            labels = keyboardLabels(language),
                            onClose = ::finishAndRemoveTask,
                            onDictation = {
                                try {
                                    voice.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (language == Language.ZH) "zh-CN" else "en-US"))
                                } catch (_: ActivityNotFoundException) {
                                    scope.launch { snackbar.showSnackbar(language("Dictation unavailable", "设备没有可用的语音输入服务")) }
                                }
                            },
                        )
                    }
                    SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
                }
            }
        }
    }
}

internal fun suggestions(text: String): List<String> {
    val last = text.substringAfterLast(' ').substringAfterLast('\n')
    return when {
        text.isEmpty() -> listOf("Hello", "Thank you", "Good morning")
        last.equals("hello", ignoreCase = true) -> listOf("world", "sunshine", "darkness")
        last.isNotEmpty() -> listOf("world", "sunshine", "darkness", "Quest", "hello", "keyboard")
            .filter { !it.equals(last, ignoreCase = true) && it.startsWith(last, ignoreCase = true) }
            .take(3).ifEmpty { listOf("and", "the", "to") }
        else -> listOf("and", "the", "to")
    }
}

internal fun keyboardLabels(language: Language): QuestKeyboardLabels =
    if (language == Language.ZH) QuestKeyboardLabels(
        input = "输入内容", space = "空格", enter = "换行", shift = "切换大小写",
        delete = "删除", emoji = "表情", numbers = "数字和符号", letters = "字母", dictation = "语音输入",
    ) else QuestKeyboardLabels()
