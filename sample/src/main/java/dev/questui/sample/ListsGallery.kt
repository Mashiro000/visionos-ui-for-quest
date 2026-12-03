package dev.questui.sample

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.questui.QuestTextField
import dev.questui.QuestTextFieldShape
import dev.questui.QuestToggle
import kotlinx.coroutines.launch

private enum class ListAccessory { None, Icon, TwoIcons, Chevron, Value, ValueChevron, Toggle, Check, Info, Reorder }

private data class ListExampleRow(
    val accessory: ListAccessory = ListAccessory.None,
    val icon: Boolean = false,
    val subtitle: Boolean = false,
    val editable: Boolean = false,
    val leadingCheck: Boolean = false,
)

private val insetVariants = listOf(
    ListExampleRow(ListAccessory.Chevron),
    ListExampleRow(ListAccessory.Info),
    ListExampleRow(ListAccessory.TwoIcons),
    ListExampleRow(ListAccessory.ValueChevron, icon = true),
    ListExampleRow(ListAccessory.Check),
    ListExampleRow(ListAccessory.Toggle),
    ListExampleRow(ListAccessory.Reorder, editable = true),
    ListExampleRow(ListAccessory.Icon),
    ListExampleRow(ListAccessory.ValueChevron),
    ListExampleRow(leadingCheck = true),
    ListExampleRow(),
    ListExampleRow(ListAccessory.Reorder, icon = true, editable = true),
    ListExampleRow(icon = true),
    ListExampleRow(ListAccessory.Toggle, icon = true),
    ListExampleRow(ListAccessory.Icon, icon = true, subtitle = true),
    ListExampleRow(ListAccessory.ValueChevron, icon = true, subtitle = true),
    ListExampleRow(ListAccessory.Toggle, icon = true, subtitle = true),
    ListExampleRow(ListAccessory.Chevron, subtitle = true),
)

@Composable
internal fun ListsGallery(l: Language) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            ListExampleCard(l, l("Plain Style Without Separators", "普通列表 · 无分隔线"),
                List(10) { ListExampleRow(ListAccessory.Icon) }, inset = false, separators = false)
        }
        item {
            ListExampleCard(l, l("Plain Style With Separators", "普通列表 · 有分隔线"),
                List(10) { index -> insetVariants[index] }, inset = false)
        }
        item { IndexedListExample(l) }
        item {
            ListExampleCard(l, l("Inset Style 1", "内嵌列表 1"), insetVariants.take(8), inset = true,
                groups = listOf(2, 3, 1, 2), footer = true)
        }
        item {
            ListExampleCard(l, l("Inset Style 2", "内嵌列表 2"), List(11) { index ->
                ListExampleRow(subtitle = index in 2..4)
            }, inset = true)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(l("Inset Style Group of Two", "内嵌组 · 两行"))
                ListRows(l, List(2) { ListExampleRow() }, inset = true)
                Text(l("Inset Style Group of Ten", "内嵌组 · 十行"))
                ListRows(l, List(10) { ListExampleRow() }, inset = true)
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(l("Inset Style Rows", "内嵌列表行"))
                insetVariants.forEach { row -> ListRows(l, listOf(row), inset = true) }
                Box(Modifier.width(460.dp).height(94.dp).background(Color(0x1A000000), RoundedCornerShape(16.dp))
                    .padding(16.dp), contentAlignment = Alignment.CenterStart) {
                    Text(l("This is a multiline text box.", "这是一段多行文本。"), color = Color(0xB3FFFFFF), fontSize = 17.sp)
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(l("Plain Style Row States", "普通列表行状态"))
                for (subtitle in listOf(false, true)) {
                    for (state in listOf("Idle", "Selected", "Hover", "Pinch")) {
                        Text(l(state, when (state) {
                            "Idle" -> "默认"
                            "Selected" -> "选中"
                            "Hover" -> "悬停"
                            else -> "捏合"
                        }), fontSize = 13.sp)
                        ListRows(l, listOf(ListExampleRow(ListAccessory.Icon, subtitle = subtitle)), inset = false,
                            preview = state)
                    }
                }
            }
        }
    }
}

@Composable
private fun ListExampleCard(
    l: Language,
    title: String,
    rows: List<ListExampleRow>,
    inset: Boolean,
    separators: Boolean = true,
    groups: List<Int> = listOf(rows.size),
    footer: Boolean = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title)
        Column(Modifier.width(500.dp).background(Color(0x17959595), RoundedCornerShape(28.dp))
            .padding(horizontal = 20.dp, vertical = 12.dp)) {
            ListExampleHeader(l)
            var offset = 0
            groups.forEachIndexed { index, size ->
                if (index > 0 && inset) {
                    Text(l("Header", "标题"), Modifier.height(32.dp).padding(start = 16.dp, top = 8.dp),
                        color = Color(0xD9FFFFFF), fontWeight = FontWeight.SemiBold)
                }
                ListRows(l, rows.subList(offset, offset + size), inset, separators)
                offset += size
                if (footer && index == 1) Text(l("Some elements will be grouped automatically.", "系统会自动为部分项目分组。"),
                    Modifier.padding(horizontal = 16.dp, vertical = 6.dp), color = Color(0x99FFFFFF), fontSize = 13.sp)
                if (groups.size > 1) Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun ListExampleHeader(l: Language) {
    Box(Modifier.fillMaxWidth().height(68.dp)) {
        Image(painterResource(R.drawable.nav_close), null, Modifier.align(Alignment.CenterStart).size(44.dp))
        Text(l("Header", "标题"), Modifier.align(Alignment.Center), fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun IndexedListExample(l: Language) {
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var search by rememberSaveable { mutableStateOf("") }
    val sections = ('A'..'Z').filter { search.isBlank() || it.toString().startsWith(search, ignoreCase = true) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(l("Plain Style With A–Z Index", "普通列表 · A–Z 索引"))
        Column(Modifier.width(500.dp).background(Color(0x17959595), RoundedCornerShape(28.dp)).padding(20.dp)) {
            ListExampleHeader(l)
            QuestTextField(search, { search = it }, l("Search", "搜索"), Modifier.fillMaxWidth(),
                shape = QuestTextFieldShape.Pill)
            Row(Modifier.height(646.dp)) {
                Column(Modifier.weight(1f).verticalScroll(scroll)) {
                    for (section in sections) {
                        Text(section.toString(), Modifier.height(32.dp).padding(start = 16.dp, top = 7.dp),
                            fontWeight = FontWeight.SemiBold)
                        ListRows(l, List(4) { ListExampleRow(ListAccessory.Icon) }, inset = false)
                    }
                }
                if (search.isBlank()) Column(Modifier.padding(top = 4.dp)) {
                    for (letter in 'A'..'Z') {
                        val offset = with(androidx.compose.ui.platform.LocalDensity.current) {
                            ((letter - 'A') * 272).dp.roundToPx()
                        }
                        Text(letter.toString(), Modifier.size(20.dp, 22.dp)
                            .clickable { scope.launch { scroll.animateScrollTo(offset.coerceAtMost(scroll.maxValue)) } },
                            color = Color(0x99FFFFFF), fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ListRows(
    l: Language,
    rows: List<ListExampleRow>,
    inset: Boolean,
    separators: Boolean = true,
    preview: String = "Idle",
) {
    var order by remember(rows) { mutableStateOf(rows.indices.toList()) }
    var selected by rememberSaveable { mutableIntStateOf(if (preview == "Selected") 0 else -1) }
    val shape = RoundedCornerShape(16.dp)
    Column(Modifier.width(460.dp).clip(shape).background(if (inset) Color(0x1A000000) else Color.Transparent)) {
        order.forEachIndexed { index, id ->
            key(id) {
                val item = rows[id]
                Box {
                    ListRow(l, item, selected == id, preview,
                        onSelect = { selected = if (selected == id) -1 else id },
                        onDelete = { order = order - id },
                        onMove = { direction ->
                            val target = (index + direction).coerceIn(0, order.lastIndex)
                            if (target != index) order = order.toMutableList().apply { add(target, removeAt(index)) }
                        })
                    if (separators && index != order.lastIndex) {
                        HorizontalDivider(Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp),
                            thickness = 1.dp, color = Color(0x15FFFFFF))
                    }
                }
            }
        }
    }
}

@Composable
private fun ListRow(
    l: Language,
    item: ListExampleRow,
    selected: Boolean,
    preview: String,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    onMove: (Int) -> Unit,
) {
    var checked by rememberSaveable { mutableStateOf(true) }
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val focused by source.collectIsFocusedAsState()
    val pressed by source.collectIsPressedAsState()
    val fill by animateColorAsState(when {
        pressed || preview == "Pinch" -> Color(0x28FFFFFF)
        hovered || focused || preview == "Hover" -> Color(0x20FFFFFF)
        selected -> Color(0x16FFFFFF)
        else -> Color.Transparent
    }, label = "List row interaction")
    Row(Modifier.fillMaxWidth().height(if (item.subtitle) 72.dp else 60.dp)
        .clip(RoundedCornerShape(12.dp)).background(fill)
        .clickable(source, null, onClick = onSelect).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (item.editable) ListIcon(R.drawable.list_delete, l("Delete", "删除"), Modifier.clickable(onClick = onDelete))
        if (item.leadingCheck) ListIcon(R.drawable.menu_check, l("Selected", "已选中"))
        if (item.icon) ListIcon(R.drawable.example_glyph_square, null)
        Column(Modifier.weight(1f)) {
            Text(if (item.subtitle) l("This is a title", "这是标题") else l("Title", "标题"),
                color = Color(0xF5FFFFFF), fontSize = 17.sp, lineHeight = 22.sp)
            if (item.subtitle) Text(l("This is a subtitle example", "这是一条副标题示例"),
                color = Color(0x99FFFFFF), fontSize = 13.sp, lineHeight = 18.sp)
        }
        when (item.accessory) {
            ListAccessory.None -> Unit
            ListAccessory.Icon -> ListIcon(R.drawable.example_glyph_square, null)
            ListAccessory.TwoIcons -> repeat(2) { ListIcon(R.drawable.example_glyph_square, null) }
            ListAccessory.Chevron -> ListIcon(R.drawable.menu_chevron, null)
            ListAccessory.Value, ListAccessory.ValueChevron -> {
                Text(l("Value", "数值"), color = Color(0x99FFFFFF), fontSize = 17.sp)
                if (item.accessory == ListAccessory.ValueChevron) ListIcon(R.drawable.menu_chevron, null)
            }
            ListAccessory.Toggle -> QuestToggle(checked, { checked = it })
            ListAccessory.Check -> if (selected) ListIcon(R.drawable.menu_check, l("Selected", "已选中"))
            ListAccessory.Info -> ListIcon(R.drawable.example_glyph_square, l("Info", "信息"), Modifier.clickable(onClick = onSelect))
            ListAccessory.Reorder -> {
                val move by rememberUpdatedState(onMove)
                ListIcon(R.drawable.list_reorder, l("Reorder", "重新排序"), Modifier.pointerInput(Unit) {
                    var distance = 0f
                    detectVerticalDragGestures(onDragStart = { distance = 0f }, onDragEnd = {
                        if (kotlin.math.abs(distance) >= 20.dp.toPx()) move(if (distance > 0) 1 else -1)
                    }) { change, delta ->
                        change.consume()
                        distance += delta
                    }
                })
            }
        }
    }
}

@Composable
private fun ListIcon(asset: Int, description: String?, modifier: Modifier = Modifier) {
    val width = when (asset) {
        R.drawable.menu_chevron -> 12.dp
        R.drawable.menu_check -> 16.dp
        else -> 28.dp
    }
    Image(painterResource(asset), description, modifier.size(width, 28.dp))
}
