package dev.questui.sample

import dev.questui.QuestTextField
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
internal fun KeyboardSetup(l: Language, openPreview: () -> Unit) {
    val context = LocalContext.current
    var sampleText by rememberSaveable { mutableStateOf("") }
    var settingsUnavailable by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(l("Quest UI Keyboard", "Quest UI 键盘"), style = MaterialTheme.typography.titleMedium)
        Text(l("Enable Quest UI Keyboard, switch to it, then tap the test field.",
            "启用 Quest UI Keyboard 并切换到它，然后点击测试输入框。"))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                settingsUnavailable = !openAndroidKeyboardSettings(context)
            }) { Text(l("Enable keyboard", "启用输入法")) }
            OutlinedButton(onClick = {
                context.getSystemService(InputMethodManager::class.java).showInputMethodPicker()
            }) { Text(l("Switch keyboard", "切换输入法")) }
        }
        if (settingsUnavailable) {
            Text(l("Open Android Settings → System → Keyboard → On-screen keyboard to enable the input method.",
                "请在 Android 原生设置 → 系统 → 键盘 → 屏幕键盘中启用这个输入法。"), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(l("Hold Space to switch between English and Chinese.",
            "长按空格键切换中英文。"), color = MaterialTheme.colorScheme.onSurfaceVariant)
        QuestTextField(
            value = sampleText,
            onValueChange = { sampleText = it },
            label = l("Test input", "测试输入"),
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
        )
        TextButton(onClick = openPreview) { Text(l("Open keyboard preview", "打开键盘预览")) }
    }
}
