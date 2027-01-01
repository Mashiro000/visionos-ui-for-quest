package dev.questui.sample

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.questui.QuestSearchField
import dev.questui.QuestTextField
import dev.questui.QuestTextFieldShape

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TextFieldGallery(language: Language) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)) {
        val names = listOf(language("Text Field", "文本输入框"), language("Search Field", "搜索框"),
            language("Secure Field", "密码输入框"))
        names.forEachIndexed { kind, name ->
            Text(name)
            QuestTextFieldShape.entries.forEach { shape ->
                Text(if (shape == QuestTextFieldShape.Rounded) language("Rounded", "圆角矩形")
                    else language("Pill", "胶囊形"))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(26.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    repeat(if (kind == 1) 6 else 4) { index ->
                        var value by rememberSaveable {
                            mutableStateOf(if (index == 2) language("Text", "文本") else "")
                        }
                        val state = when (index) {
                            0 -> language("Idle", "默认")
                            1 -> language("Hover", "悬停")
                            2 -> language("Filled", "已填写")
                            3 -> language("Disabled", "禁用")
                            4 -> language("Look Dwell", "凝视停留")
                            else -> language("Quicktation Invoked", "快速听写已启动")
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(state)
                            QuestTextField(value, { value = it }, "$name · $state",
                                placeholder = when (kind) {
                                    1 -> if (index == 5) language("Speak to search", "请说出搜索内容") else language("Search", "搜索")
                                    2 -> "••••••"
                                    else -> language("Label", "标签")
                                },
                                shape = shape, enabled = index != 3 && index != 5, previewHover = index == 1 || index == 4,
                                previewDictation = index == 5,
                                horizontalPadding = if (kind == 1) 8.dp else if (kind == 2) 16.dp else 20.dp,
                                trailingPadding = 8.dp,
                                leading = if (kind == 1 && value.isEmpty()) {{
                                    Box(Modifier.size(28.dp).then(if (index == 4) Modifier.background(Color(0x29FFFFFF), CircleShape)
                                        else Modifier), contentAlignment = Alignment.Center) {
                                        Image(painterResource(R.drawable.control_search_mic), null, Modifier.size(14.dp, 19.dp))
                                    }
                                }} else null,
                                trailing = if (value.isNotEmpty()) {{
                                    Image(painterResource(R.drawable.control_field_clear), language("Clear", "清除"),
                                        Modifier.size(28.dp).clickable { value = "" })
                                }} else null,
                                keyboardOptions = if (kind == 2) KeyboardOptions(keyboardType = KeyboardType.Password)
                                    else KeyboardOptions.Default,
                                visualTransformation = if (kind == 2) PasswordVisualTransformation() else VisualTransformation.None)
                        }
                    }
                }
            }
        }
        Text(language("Search Field (Pill · No Voice)", "搜索框（胶囊形 · 无语音）"))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(4) { index ->
                var value by rememberSaveable {
                    mutableStateOf(if (index == 2) language("Text", "文本") else "")
                }
                val state = when (index) {
                    0 -> language("Idle", "默认")
                    1 -> language("Hover", "悬停")
                    2 -> language("Filled", "已填写")
                    else -> language("Disabled", "禁用")
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(state)
                    QuestSearchField(
                        value = value,
                        onValueChange = { value = it },
                        label = "${language("Search", "搜索")} · $state",
                        placeholder = language("Search", "搜索"),
                        shape = QuestTextFieldShape.Pill,
                        enabled = index != 3,
                        previewHover = index == 1,
                        clearContentDescription = language("Clear", "清除"),
                    )
                }
            }
        }
    }
}
