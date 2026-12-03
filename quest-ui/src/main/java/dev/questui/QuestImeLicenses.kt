package dev.questui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.IOException

/** Settings entry for third-party notices associated with the Quest keyboard. */
@Composable
fun QuestImeLicensesButton(chinese: Boolean, modifier: Modifier = Modifier) {
    val title = if (chinese) "开源许可证" else "Open-source licenses"
    var open by remember { mutableStateOf(false) }
    TextButton(onClick = { open = true }, modifier = modifier) { Text(title) }
    if (open) {
        val assets = LocalContext.current.assets
        val notices = remember(assets) {
            assets.list("quest_licenses").orEmpty().sorted().map { name ->
                val source = assets.open("quest_licenses/$name").bufferedReader().use { it.readText() }
                name.substringAfter('-').substringBeforeLast('.') to source
            }
        }
        val bundled = remember(assets) {
            try {
                assets.open("quest_rime/version.txt").use { true }
            } catch (_: IOException) {
                false
            }
        }
        var selected by remember { mutableStateOf<Int?>(null) }
        val detail = selected?.let(notices::get)
        val sources = if (chinese) "来源与声明" else "Sources and notices"
        AlertDialog(
            onDismissRequest = { if (selected != null) selected = null else open = false },
            title = { Text(detail?.first?.let { if (it == "sources") sources else it } ?: title) },
            text = {
                key(selected) {
                    Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                        if (detail != null) {
                            SelectionContainer { Text(detail.second) }
                        } else {
                            Text(if (bundled) {
                                if (chinese) "本构建包含 Rime 和雾凇拼音词库。" else "This build includes Rime and Rime Ice data."
                            } else {
                                if (chinese) "以下为可选中文输入组件的许可。本构建未包含这些组件。" else
                                    "Third-party notices for optional Chinese input components. This build omits those components."
                            })
                            notices.forEachIndexed { index, (name, _) ->
                                TextButton(onClick = { selected = index }) {
                                    Text(if (name == "sources") sources else name)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (selected != null) selected = null else open = false
                }) {
                    Text(if (selected != null) {
                        if (chinese) "返回" else "Back"
                    } else {
                        if (chinese) "关闭" else "Close"
                    })
                }
            },
        )
    }
}
