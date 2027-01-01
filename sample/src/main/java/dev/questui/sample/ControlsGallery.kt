package dev.questui.sample

import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.questui.*

@Composable
private fun ComponentGallery(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
}

private fun QuestControlPreview.label(l: Language) = when (this) {
    QuestControlPreview.Idle -> l("Idle", "默认")
    QuestControlPreview.Hover -> l("Hover", "悬停")
    QuestControlPreview.Pressed -> l("Pinch", "捏合")
    QuestControlPreview.Disabled -> l("Disabled", "禁用")
}

@Composable
internal fun ToggleGallery(l: Language) = ComponentGallery {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        QuestControlPreview.entries.forEach { state ->
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(state.label(l))
                listOf(true, false).forEach { initial ->
                    var checked by rememberSaveable { mutableStateOf(initial) }
                    QuestToggle(checked, { checked = it }, preview = state)
                }
            }
        }
    }
}

@Composable
internal fun TabGallery(
    l: Language,
    appearance: Appearance? = null,
    preferences: android.content.SharedPreferences? = null,
) = ComponentGallery {
    if (appearance != null && preferences != null) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(l("Sink Tab Bar when collapsed", "TabBar 收起时下沉"))
                Text(
                    l(
                        "When enabled, collapsed spatial Tab Bar sits behind the main window and rises on hover.",
                        "开启后收起态下沉在主窗口下方，手势悬停时自动上浮展开；关闭则保持原高度。",
                    ),
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 13.sp,
                )
            }
            QuestToggle(
                checked = appearance.tabBarSinkWhenCollapsed,
                onCheckedChange = { enabled ->
                    preferences.edit().putBoolean(TAB_BAR_SINK_WHEN_COLLAPSED, enabled).apply()
                },
            )
        }
    }
    for (count in 2..7) {
        Text(l("$count tabs", "$count 个标签"))
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            listOf(false, true).forEach { expanded ->
                var selected by rememberSaveable { mutableIntStateOf(0) }
                QuestTabBar(expanded) {
                    repeat(count) { index ->
                        GalleryTab(l, expanded, selected == index, { selected = index }, Modifier.fillMaxWidth(),
                            description = "${l("Tab", "标签")} ${index + 1}")
                    }
                }
            }
        }
    }
    Text(l("Tab Item", "标签项"))
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf(l("Idle", "默认"), l("Hover", "悬停"), l("Selected", "已选中"),
            l("Selected Hover", "选中并悬停")).forEachIndexed { index, title ->
            Column {
                Text(title)
                GalleryTab(l, true, index >= 2, {}, Modifier.width(113.dp), referenceHover = index % 2 == 1)
            }
        }
    }
}

@Composable
private fun GalleryTab(
    l: Language,
    expanded: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    description: String? = null,
    referenceHover: Boolean = false,
) {
    QuestSelectionItem(selected, description, onClick, modifier.height(44.dp), previewHover = referenceHover) { active ->
        val ink = Color.White.copy(alpha = if (selected || active) .96f else .57f)
        Box(Modifier.align(Alignment.CenterStart).size(44.dp), contentAlignment = Alignment.Center) {
            ControlGlyph(R.drawable.control_tab_glyph, ink)
        }
        if (expanded) Text(l("Label", "标签"), Modifier.align(Alignment.CenterStart).padding(start = 48.dp),
            color = ink, fontSize = 17.sp)
    }
}

@Composable
internal fun SliderGallery(l: Language) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        for (stepped in listOf(false, true)) {
            item { Text(if (stepped) l("Segmented", "分段") else l("Continuous", "连续")) }
            for (size in QuestSliderSize.entries) {
                for (endpoints in listOf(false, true)) {
                    item {
                        val sizeLabel = when (size) {
                            QuestSliderSize.Mini -> l("Mini", "迷你")
                            QuestSliderSize.Small -> l("Small", "小号")
                            QuestSliderSize.Regular -> l("Regular", "标准")
                            QuestSliderSize.Large -> l("Large", "大号")
                        }
                        val mode = if (endpoints) l("Min and max icons", "带端点图标")
                            else l("No min or max icons", "无端点图标")
                        Text("$sizeLabel · $mode")
                    }
                    QuestControlPreview.entries.forEach { state ->
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(state.label(l))
                                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                                    for (value in 0..4) {
                                        var position by rememberSaveable { mutableFloatStateOf(value / 4f) }
                                        val iconSize = when (size) {
                                            QuestSliderSize.Large -> 32.dp
                                            QuestSliderSize.Regular -> 24.dp
                                            else -> 20.dp
                                        }
                                        Column {
                                            Text("${25 * value}%")
                                            QuestSlider(position, { position = it }, size = size,
                                                steps = if (stepped) 3 else 0, preview = state,
                                                minimum = if (endpoints) {{ SliderEndpoint(R.drawable.control_slider_min, iconSize) }} else null,
                                                maximum = if (endpoints) {{ SliderEndpoint(R.drawable.control_slider_max, iconSize) }} else null,
                                                glyph = { ControlGlyph(R.drawable.control_toolbar_glyph, Color(0xFF333333)) })
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Text(l("Color", "颜色")) }
        QuestControlPreview.entries.take(3).forEach { state ->
            item {
                var value by rememberSaveable { mutableFloatStateOf(.26f) }
                Column {
                    Text(state.label(l))
                    QuestSlider(value, { value = it }, size = QuestSliderSize.Large, preview = state,
                        colorTrack = Color(0xFF9F537E))
                }
            }
        }
    }
}

@Composable
private fun SliderEndpoint(asset: Int, size: Dp) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Image(painterResource(asset), null, Modifier.size(size * .72f))
    }
}

@Composable
internal fun ToolbarGallery(l: Language) = ComponentGallery {
    for (labels in listOf(true, false)) {
        Text(if (labels) l("Label Toolbar", "文字工具栏") else l("Glyph Toolbar", "图标工具栏"))
        for (count in 2..8) {
            var selected by rememberSaveable { mutableIntStateOf(-1) }
            val referenceHover = (count - 1).coerceAtMost(3)
            Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                QuestOrnamentToolbar(horizontalPadding = 12.dp, arrangement = Arrangement.spacedBy(if (labels) 8.dp else 16.dp)) {
                    repeat(count) { index ->
                        QuestSelectionItem(selected == index, "${l("Tool", "工具")} ${index + 1}", { selected = index },
                            Modifier.width(if (labels) { if (index == referenceHover) 94.dp else 84.dp } else 44.dp)
                                .height(44.dp), previewHover = selected == -1 && index == referenceHover) {
                            if (labels) Text(l("Label", "标签"), fontSize = 16.sp)
                            else ControlGlyph(R.drawable.control_toolbar_glyph)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SegmentedGallery(l: Language) = ComponentGallery {
    var selectedPreview by rememberSaveable { mutableIntStateOf(0) }
    Text(l("Hover and selection", "悬停与选中"))
    QuestSegmentedControl(List(3) { l("Label", "标签") }, selectedPreview, { selectedPreview = it },
        previewHoverIndex = 1.takeIf { selectedPreview == 0 })
    for (enabled in listOf(true, false)) {
        Text(if (enabled) l("Default", "默认") else l("Disabled", "禁用"))
        for (count in 2..6) {
            var selected by rememberSaveable { mutableIntStateOf(0) }
            Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                QuestSegmentedControl(List(count) { l("Label", "标签") }, selected, { selected = it }, enabled = enabled)
            }
        }
    }
}

@Composable
private fun ControlGlyph(asset: Int, tint: Color = Color.White) {
    Image(painterResource(asset), null, Modifier.size(18.dp),
        colorFilter = ColorFilter.tint(tint))
}
