package dev.questui.sample

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.questui.QuestSelectionItem
import dev.questui.QuestTextField
import dev.questui.QuestTextFieldShape
import kotlin.math.roundToInt

private enum class NavigationBarExample(val label: Copy) {
    AVATAR(Copy("Trailing Avatar", "右侧头像")),
    ICON(Copy("Trailing Icon", "右侧图标")),
    TRAILING(Copy("Trailing Buttons", "右侧按钮")),
    SEARCH(Copy("Trailing Search", "右侧搜索")),
    BOTH(Copy("Leading and Trailing Buttons", "两侧按钮")),
    BACK(Copy("Back and Trailing Buttons", "返回与右侧按钮")),
    BACK_HOVER(Copy("Back Hover and Trailing Buttons", "返回悬停与右侧按钮")),
    NO_HEADER(Copy("No Header", "无标题")),
    MODAL(Copy("Modal", "模态导航栏")),
}

@Composable
internal fun NavigationBarsGallery(language: Language) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        items(NavigationBarExample.entries.size, key = { NavigationBarExample.entries[it].name }) { index ->
            val style = NavigationBarExample.entries[index]
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(language(style.label), style = MaterialTheme.typography.titleSmall)
                NavigationBarPreview(language, style)
            }
        }
    }
}

@Composable
private fun NavigationBarPreview(l: Language, style: NavigationBarExample) {
    val modal = style == NavigationBarExample.MODAL
    val designWidth = if (modal) 510 else 1306
    var active by rememberSaveable { mutableIntStateOf(-1) }
    var query by rememberSaveable { mutableStateOf("") }
    val select: (Int) -> Unit = { active = if (active == it) -1 else it }
    Layout(content = {
        Box(Modifier.size(designWidth.dp, 92.dp)) {
            if (style != NavigationBarExample.NO_HEADER) {
                val center = modal || style == NavigationBarExample.BOTH || style == NavigationBarExample.BACK ||
                    style == NavigationBarExample.BACK_HOVER
                val titleModifier = if (center) Modifier.align(Alignment.Center)
                    else Modifier.align(Alignment.CenterStart).padding(start = 26.dp)
                Text(l("Header", "标题"), titleModifier, color = Color(0xF5FFFFFF),
                    fontSize = if (modal) 22.sp else 28.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            when (style) {
                NavigationBarExample.AVATAR, NavigationBarExample.ICON -> {
                    val avatar = style == NavigationBarExample.AVATAR
                    NavigationAsset(if (avatar) R.drawable.nav_avatar else R.drawable.nav_badge,
                        l(style.label), active == 0, { select(0) }, Modifier.offset(1236.dp, 22.dp), 46)
                }
                NavigationBarExample.SEARCH -> {
                    QuestTextField(query, { query = it }, l("Search", "搜索"),
                        modifier = Modifier.offset(975.dp, 24.dp).width(305.dp),
                        shape = QuestTextFieldShape.Pill, horizontalPadding = 8.dp,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        leading = {
                            if (query.isEmpty()) Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                                Image(painterResource(R.drawable.control_search_mic), null, Modifier.size(14.dp, 19.dp))
                            }
                        },
                        trailing = if (query.isNotEmpty()) {{
                            NavigationAsset(R.drawable.control_field_clear, l("Clear", "清除"), false, { query = "" }, size = 28)
                        }} else null)
                }
                else -> {
                    val rightCount = when (style) {
                        NavigationBarExample.MODAL -> 1
                        NavigationBarExample.NO_HEADER, NavigationBarExample.BOTH -> 2
                        else -> 6
                    }
                    val rightStart = when (style) {
                        NavigationBarExample.MODAL -> 442
                        NavigationBarExample.BOTH, NavigationBarExample.NO_HEADER -> 1178
                        NavigationBarExample.TRAILING -> 936
                        else -> 938
                    }
                    repeat(rightCount) { index ->
                        NavigationAsset(R.drawable.nav_action, l("Action ${index + 1}", "操作 ${index + 1}"),
                            active == index, { select(index) }, Modifier.offset((rightStart + index * 60).dp, 24.dp))
                    }
                    when (style) {
                        NavigationBarExample.MODAL -> NavigationAsset(R.drawable.nav_close, l("Close", "关闭"),
                            active == 10, { select(10) }, Modifier.offset(24.dp, 24.dp))
                        NavigationBarExample.BOTH -> repeat(2) { index ->
                            NavigationAsset(R.drawable.nav_action, l("Leading action ${index + 1}", "左侧操作 ${index + 1}"),
                                active == index + 10, { select(index + 10) }, Modifier.offset((24 + index * 60).dp, 24.dp))
                        }
                        NavigationBarExample.BACK_HOVER -> {
                            QuestSelectionItem(active == 10, l("Back", "返回"), { select(10) },
                                Modifier.offset(24.dp, 24.dp).size(109.dp, 44.dp)
                                    .background(Color(0x14FFFFFF), CircleShape)) {
                                Row(verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Image(painterResource(R.drawable.example_glyph_back), null, Modifier.size(16.dp))
                                    Text(l("Back", "返回"), color = Color(0xF5FFFFFF), fontSize = 17.sp)
                                }
                            }
                        }
                        NavigationBarExample.BACK, NavigationBarExample.NO_HEADER ->
                            NavigationAsset(R.drawable.nav_back, l("Back", "返回"),
                                active == 10, { select(10) }, Modifier.offset(24.dp, 24.dp))
                        else -> Unit
                    }
                }
            }
        }
    }) { measurables, constraints ->
        val width = designWidth.dp.roundToPx()
        val height = 92.dp.roundToPx()
        val scale = (constraints.maxWidth.toFloat() / width).coerceAtMost(1f)
        val preview = measurables.single().measure(Constraints.fixed(width, height))
        layout(constraints.constrainWidth((width * scale).roundToInt()),
            constraints.constrainHeight((height * scale).roundToInt())) {
            preview.placeWithLayer(0, 0) {
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = scale
                scaleY = scale
            }
        }
    }
}

@Composable
private fun NavigationAsset(
    asset: Int,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Int = 44,
) {
    if (size == 46) {
        val interaction = remember { MutableInteractionSource() }
        val hovered by interaction.collectIsHoveredAsState()
        Image(painterResource(asset), null,
            modifier.size(size.dp).clickable(interaction, indication = null, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = label },
            alpha = if (hovered || selected) .82f else 1f)
    } else {
        QuestSelectionItem(selected, label, onClick, modifier.size(size.dp)) { active ->
            Image(painterResource(asset), null, Modifier.fillMaxSize(), alpha = if (active) .80f else 1f)
        }
    }
}
