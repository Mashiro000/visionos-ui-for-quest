package dev.questui.sample

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.questui.*

@Composable
private fun RightPanelGallery(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        content = content,
    )
}

@Composable
private fun GalleryCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
private fun SectionCaption(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.92f))
}

@Composable
private fun StateLabel(text: String) {
    Text(text, fontSize = 12.sp, lineHeight = 16.sp, color = Color.White.copy(alpha = 0.56f))
}

private fun QuestButtonPreview.label(l: Language): String = when (this) {
    QuestButtonPreview.IdleNoBackground -> l("Idle No BG", "无背景默认")
    QuestButtonPreview.Idle -> l("Idle", "默认")
    QuestButtonPreview.Hover -> l("Hover", "悬停")
    QuestButtonPreview.Selected -> l("Selected", "已选中")
    QuestButtonPreview.Disabled -> l("Disabled", "禁用")
    QuestButtonPreview.Tooltip -> l("Tooltip", "提示")
}

// ---------------------------------------------------------------------------
// 1. Separator
// ---------------------------------------------------------------------------

@Composable
internal fun SeparatorGallery(l: Language) = RightPanelGallery {
    var visible by rememberSaveable { mutableStateOf(true) }
    GalleryCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SectionCaption(l("Interactive", "交互预览"))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StateLabel(if (visible) l("Show", "显示") else l("Hide", "隐藏"))
                QuestToggle(visible, { visible = it })
            }
        }
        Column(Modifier.widthIn(max = 360.dp).fillMaxWidth()) {
            Text(l("First Row", "第一行"), Modifier.padding(vertical = 10.dp), fontSize = 15.sp)
            QuestSeparator(visible = visible)
            Text(l("Second Row", "第二行"), Modifier.padding(vertical = 10.dp), fontSize = 15.sp)
        }
    }

    GalleryCard(Modifier.fillMaxWidth()) {
        SectionCaption(l("States", "状态"))
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StateLabel(l("Show (260 × 1 dp)", "显示 (260 × 1 dp)"))
                QuestSeparator(Modifier.width(260.dp), visible = true)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StateLabel(l("Hide (260 × 1 dp)", "隐藏 (260 × 1 dp)"))
                QuestSeparator(Modifier.width(260.dp), visible = false)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 2. Section Headers
// ---------------------------------------------------------------------------

@Composable
internal fun SectionHeadersGallery(l: Language) = RightPanelGallery {
    var showChevron by rememberSaveable { mutableStateOf(true) }
    var lastTapped by rememberSaveable { mutableStateOf("") }

    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(l("Action chevron", "右侧箭头按钮"))
        QuestToggle(showChevron, { showChevron = it })
        if (lastTapped.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            StateLabel(l("Tapped: $lastTapped", "已点击：$lastTapped"))
        }
    }

    GalleryCard(Modifier.fillMaxWidth()) {
        StateLabel(l("Standard (60 dp)", "标准 (60 dp)"))
        QuestSectionHeader(
            title = l("Header", "标题"),
            onActionClick = if (showChevron) ({ lastTapped = l("Standard", "标准") }) else null,
            actionDescription = l("Open section", "打开分区"),
        )
    }

    GalleryCard(Modifier.fillMaxWidth()) {
        StateLabel(l("Header with Eyebrow (84 dp)", "带眉标 (84 dp)"))
        QuestSectionHeader(
            title = l("Header", "标题"),
            eyebrow = l("Eyebrow", "眉标"),
            onActionClick = if (showChevron) ({ lastTapped = l("Eyebrow", "带眉标") }) else null,
            actionDescription = l("Open eyebrow section", "打开眉标分区"),
        )
    }

    GalleryCard(Modifier.fillMaxWidth()) {
        StateLabel(l("Header with Subtitle (84 dp)", "带副标题 (84 dp)"))
        QuestSectionHeader(
            title = l("Header", "标题"),
            subtitle = l("Subtitle", "副标题"),
            onActionClick = if (showChevron) ({ lastTapped = l("Subtitle", "带副标题") }) else null,
            actionDescription = l("Open subtitle section", "打开副标题分区"),
        )
    }
}

// ---------------------------------------------------------------------------
// 3. Page Controls
// ---------------------------------------------------------------------------

@Composable
internal fun PageControlsGallery(l: Language) = RightPanelGallery {
    var progress by rememberSaveable { mutableFloatStateOf(0.5f) }

    GalleryCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SectionCaption(l("Progress fill", "选中进度"))
            QuestSlider(
                value = progress,
                onValueChange = { progress = it },
                size = QuestSliderSize.Small,
                modifier = Modifier.width(180.dp),
            )
            StateLabel("${(progress * 100).toInt()}%")
        }
    }

    GalleryCard(Modifier.fillMaxWidth()) {
        SectionCaption(l("Pagination Dots (2–8)", "分页圆点 (2–8)"))
        for (count in 2..8) {
            var currentPage by rememberSaveable(count) { mutableIntStateOf(0) }
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                StateLabel(l("$count dots (${currentPage + 1}/$count)", "$count 点 (${currentPage + 1}/$count)"))
                QuestPageControl(
                    pageCount = count,
                    currentPage = currentPage,
                    onPageSelect = { currentPage = it },
                    progress = progress,
                )
            }
        }
    }

    GalleryCard(Modifier.fillMaxWidth()) {
        SectionCaption(l("Dot Primitives", "圆点元素"))
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(
                QuestPaginationDotKind.Selected to l("Selected", "已选中"),
                QuestPaginationDotKind.Default to l("Default (8 dp)", "默认 (8 dp)"),
                QuestPaginationDotKind.Medium to l("Medium (6 dp)", "中号 (6 dp)"),
                QuestPaginationDotKind.Small to l("Small (4 dp)", "小号 (4 dp)"),
            ).forEach { (kind, caption) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StateLabel(caption)
                    QuestPaginationDot(kind = kind, progress = progress)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 4. Dropdown Buttons
// ---------------------------------------------------------------------------

@Composable
internal fun DropdownButtonsGallery(l: Language) = RightPanelGallery {
    val options = listOf(l("Label", "标签"), l("Favorites", "收藏"), l("Recent", "最近"), l("Downloads", "下载"))
    val sortOptions = listOf(l("Name", "名称"), l("Date Modified", "修改日期"), l("Size", "大小"), l("Kind", "种类"))
    var regularIndex by rememberSaveable { mutableIntStateOf(0) }
    var regularOpen by rememberSaveable { mutableStateOf(false) }
    var regularInSubmenu by rememberSaveable { mutableStateOf(false) }
    var selectedSort by rememberSaveable { mutableIntStateOf(0) }
    var smallIndex by rememberSaveable { mutableIntStateOf(0) }
    var smallOpen by rememberSaveable { mutableStateOf(false) }
    var lastAction by rememberSaveable { mutableStateOf("") }

    GalleryCard(Modifier.fillMaxWidth()) {
        SectionCaption(l("Interactive", "交互预览"))
        StateLabel(
            l(
                "Click a button to preview the spring-animated frosted glass dropdown menu with inline subpage.",
                "点击按钮体验弹性展开的实时模糊玻璃下拉菜单（含二级子菜单纵深切换动画）。",
            ),
        )
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StateLabel(l("Regular (44 dp)", "标准 (44 dp)"))
                Box {
                    QuestDropdownButton(
                        label = options[regularIndex],
                        onClick = {
                            regularInSubmenu = false
                            regularOpen = !regularOpen
                        },
                        size = QuestDropdownSize.Regular,
                        selected = regularOpen,
                    )
                    QuestDropdownMenu(
                        expanded = regularOpen,
                        onDismissRequest = {
                            regularOpen = false
                            regularInSubmenu = false
                        },
                        width = 256.dp,
                    ) {
                        QuestMenuDepthSubpage(
                            inSubpage = regularInSubmenu,
                            mainContent = {
                                options.forEachIndexed { index, option ->
                                    QuestMenuRow(
                                        label = option,
                                        checkmarkSlot = true,
                                        checked = regularIndex == index,
                                        onClick = {
                                            regularIndex = index
                                            lastAction = option
                                            regularOpen = false
                                        },
                                    )
                                }
                                QuestMenuDivider()
                                QuestMenuRow(
                                    label = l("Sort By", "排序方式"),
                                    subtitle = sortOptions[selectedSort],
                                    leadingIcon = Icons.Rounded.Tune,
                                    showChevron = true,
                                    onClick = { regularInSubmenu = true },
                                )
                                QuestMenuRow(
                                    label = l("Get Info", "显示简介"),
                                    leadingIcon = Icons.Rounded.Info,
                                    onClick = {
                                        lastAction = l("Get Info", "显示简介")
                                        regularOpen = false
                                    },
                                )
                                QuestMenuDivider()
                                QuestMenuRow(
                                    label = l("Move to Trash", "移到最近删除"),
                                    leadingIcon = Icons.Rounded.DeleteOutline,
                                    destructive = true,
                                    onClick = {
                                        lastAction = l("Move to Trash", "移到最近删除")
                                        regularOpen = false
                                    },
                                )
                            },
                            subpageContent = {
                                QuestMenuRow(
                                    label = l("Sort By", "排序方式"),
                                    leadingIcon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    onClick = { regularInSubmenu = false },
                                )
                                QuestMenuDivider()
                                sortOptions.forEachIndexed { index, sortLabel ->
                                    QuestMenuRow(
                                        label = sortLabel,
                                        checkmarkSlot = true,
                                        checked = selectedSort == index,
                                        onClick = {
                                            selectedSort = index
                                            lastAction = "${l("Sort", "排序")}: $sortLabel"
                                            regularOpen = false
                                            regularInSubmenu = false
                                        },
                                    )
                                }
                            },
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StateLabel(l("Small (32 dp)", "小号 (32 dp)"))
                Box {
                    QuestDropdownButton(
                        label = options[smallIndex],
                        onClick = { smallOpen = !smallOpen },
                        size = QuestDropdownSize.Small,
                        selected = smallOpen,
                    )
                    QuestDropdownMenu(
                        expanded = smallOpen,
                        onDismissRequest = { smallOpen = false },
                        width = 228.dp,
                    ) {
                        options.forEachIndexed { index, option ->
                            QuestMenuRow(
                                label = option,
                                checkmarkSlot = true,
                                checked = smallIndex == index,
                                onClick = {
                                    smallIndex = index
                                    lastAction = option
                                    smallOpen = false
                                },
                            )
                        }
                    }
                }
            }
        }
        if (lastAction.isNotEmpty()) {
            StateLabel(l("Last action: $lastAction", "最近操作：$lastAction"))
        }
    }

    val states = listOf(
        QuestButtonPreview.IdleNoBackground to l("Idle", "默认"),
        QuestButtonPreview.Hover to l("Hover", "悬停"),
        QuestButtonPreview.Selected to l("Selected", "已选中"),
        QuestButtonPreview.Disabled to l("Disabled", "禁用"),
    )

    for ((size, title) in listOf(
        QuestDropdownSize.Regular to l("Regular (44 dp)", "标准 (44 dp)"),
        QuestDropdownSize.Small to l("Small (32 dp)", "小号 (32 dp)"),
    )) {
        GalleryCard(Modifier.fillMaxWidth()) {
            SectionCaption(title)
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                states.forEach { (preview, caption) ->
                    var toggled by rememberSaveable(size.name, preview.name) {
                        mutableStateOf(preview == QuestButtonPreview.Selected)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StateLabel(caption)
                        QuestDropdownButton(
                            label = l("Label", "标签"),
                            onClick = { toggled = !toggled },
                            size = size,
                            selected = if (preview == QuestButtonPreview.Selected) toggled else false,
                            enabled = preview != QuestButtonPreview.Disabled,
                            preview = if (preview == QuestButtonPreview.Selected && !toggled) {
                                QuestButtonPreview.IdleNoBackground
                            } else preview,
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 5. Checkboxes
// ---------------------------------------------------------------------------

@Composable
internal fun CheckboxesGallery(l: Language) = RightPanelGallery {
    GalleryCard(Modifier.fillMaxWidth()) {
        SectionCaption(l("States (28 × 28 dp)", "状态 (28 × 28 dp)"))
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(32.dp),
        ) {
            listOf(
                QuestControlPreview.Idle to l("Idle", "默认"),
                QuestControlPreview.Hover to l("Hover", "悬停"),
                QuestControlPreview.Disabled to l("Disabled", "禁用"),
            ).forEach { (state, caption) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    StateLabel(caption)
                    listOf(false, true).forEach { initial ->
                        var checked by rememberSaveable(state.name, initial) { mutableStateOf(initial) }
                        QuestCheckbox(
                            checked = checked,
                            onCheckedChange = { checked = it },
                            enabled = state != QuestControlPreview.Disabled,
                            preview = state,
                        )
                    }
                }
            }
        }
    }

    GalleryCard(Modifier.fillMaxWidth()) {
        SectionCaption(l("Interactive Checklist", "交互清单"))
        val labels = listOf(
            l("Spatial audio", "空间音频"),
            l("Hand tracking", "手部追踪"),
            l("Auto-dim environment", "自动调暗环境"),
        )
        labels.forEachIndexed { index, item ->
            var checked by rememberSaveable("chk_$index") { mutableStateOf(index != 1) }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QuestCheckbox(checked = checked, onCheckedChange = { checked = it })
                Text(item, fontSize = 16.sp, color = Color.White.copy(alpha = 0.92f))
            }
            if (index < labels.lastIndex) QuestSeparator()
        }
    }
}

// ---------------------------------------------------------------------------
// 6. Buttons
// ---------------------------------------------------------------------------

@Composable
internal fun ButtonsGallery(l: Language) = RightPanelGallery {
    // 1. Symbol Buttons
    GalleryCard(Modifier.fillMaxWidth()) {
        SectionCaption(l("Symbol Buttons", "图标按钮"))
        val symbolStates = listOf(
            QuestButtonPreview.IdleNoBackground,
            QuestButtonPreview.Idle,
            QuestButtonPreview.Hover,
            QuestButtonPreview.Selected,
            QuestButtonPreview.Disabled,
            QuestButtonPreview.Tooltip,
        )
        for (size in QuestSymbolButtonSize.entries) {
            val sizeLabel = when (size) {
                QuestSymbolButtonSize.Mini -> l("Mini (28 dp)", "迷你 (28 dp)")
                QuestSymbolButtonSize.Small -> l("Small (32 dp)", "小号 (32 dp)")
                QuestSymbolButtonSize.Regular -> l("Regular (44 dp)", "标准 (44 dp)")
                QuestSymbolButtonSize.Large -> l("Large (52 dp)", "大号 (52 dp)")
                QuestSymbolButtonSize.ExtraLarge -> l("Extra Large (64 dp)", "特大 (64 dp)")
            }
            StateLabel(sizeLabel)
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.Top,
            ) {
                symbolStates.forEach { state ->
                    var selected by rememberSaveable("sym_${size.name}_${state.name}") {
                        mutableStateOf(state == QuestButtonPreview.Selected)
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StateLabel(state.label(l))
                        QuestSymbolButton(
                            onClick = { selected = !selected },
                            size = size,
                            selected = if (state == QuestButtonPreview.Selected) selected else false,
                            enabled = state != QuestButtonPreview.Disabled,
                            showBackground = state != QuestButtonPreview.IdleNoBackground,
                            tooltip = l("Tooltip", "提示"),
                            contentDescription = "$sizeLabel ${state.label(l)}",
                            preview = if (state == QuestButtonPreview.Selected && !selected) QuestButtonPreview.Idle else state,
                        ) { tint ->
                            Image(
                                painter = painterResource(R.drawable.button_glyph_square),
                                contentDescription = null,
                                modifier = Modifier.size(size.glyphSize),
                                contentScale = ContentScale.Fit,
                                colorFilter = ColorFilter.tint(tint),
                            )
                        }
                    }
                }
            }
        }
    }

    // 2. Pill & 3. Rounded Rect Buttons
    val textStates = listOf(
        QuestButtonPreview.IdleNoBackground,
        QuestButtonPreview.Idle,
        QuestButtonPreview.Hover,
        QuestButtonPreview.Selected,
        QuestButtonPreview.Disabled,
    )
    for ((shape, title) in listOf(
        QuestButtonShape.Pill to l("Pill Buttons", "胶囊按钮"),
        QuestButtonShape.RoundedRect to l("Rounded Rect Buttons", "圆角矩形按钮"),
    )) {
        GalleryCard(Modifier.fillMaxWidth()) {
            SectionCaption(title)
            for (size in QuestButtonSize.entries) {
                val sizeLabel = when (size) {
                    QuestButtonSize.Small -> l("Small (32 dp)", "小号 (32 dp)")
                    QuestButtonSize.Regular -> l("Regular (44 dp)", "标准 (44 dp)")
                    QuestButtonSize.Large -> l("Large (52 dp)", "大号 (52 dp)")
                }
                StateLabel(sizeLabel)
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    textStates.forEach { state ->
                        var selected by rememberSaveable("${shape.name}_${size.name}_${state.name}") {
                            mutableStateOf(state == QuestButtonPreview.Selected)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StateLabel(state.label(l))
                            QuestButton(
                                label = if (size == QuestButtonSize.Small && shape == QuestButtonShape.RoundedRect) {
                                    l("Clear", "清除")
                                } else {
                                    l("Button", "按钮")
                                },
                                onClick = { selected = !selected },
                                size = size,
                                buttonShape = shape,
                                selected = if (state == QuestButtonPreview.Selected) selected else false,
                                enabled = state != QuestButtonPreview.Disabled,
                                showBackground = state != QuestButtonPreview.IdleNoBackground,
                                preview = if (state == QuestButtonPreview.Selected && !selected) QuestButtonPreview.Idle else state,
                            )
                        }
                    }
                }
            }
        }
    }

    // 4. Symbol + Label Buttons
    GalleryCard(Modifier.fillMaxWidth()) {
        SectionCaption(l("Symbol + Label Buttons", "图标 + 文字按钮"))
        val symbolLabelStates = listOf(
            QuestButtonPreview.Idle,
            QuestButtonPreview.Hover,
            QuestButtonPreview.Selected,
            QuestButtonPreview.Disabled,
        )
        for (size in QuestButtonSize.entries) {
            val sizeLabel = when (size) {
                QuestButtonSize.Small -> l("Small (32 dp)", "小号 (32 dp)")
                QuestButtonSize.Regular -> l("Regular (44 dp)", "标准 (44 dp)")
                QuestButtonSize.Large -> l("Large (52 dp)", "大号 (52 dp)")
            }
            StateLabel(sizeLabel)
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                symbolLabelStates.forEach { state ->
                    var selected by rememberSaveable("symlbl_${size.name}_${state.name}") {
                        mutableStateOf(state == QuestButtonPreview.Selected)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StateLabel(state.label(l))
                        QuestButton(
                            label = l("Button", "按钮"),
                            onClick = { selected = !selected },
                            size = size,
                            buttonShape = QuestButtonShape.Pill,
                            selected = if (state == QuestButtonPreview.Selected) selected else false,
                            enabled = state != QuestButtonPreview.Disabled,
                            preview = if (state == QuestButtonPreview.Selected && !selected) QuestButtonPreview.Idle else state,
                            leadingIcon = { tint ->
                                when (size) {
                                    QuestButtonSize.Large -> Image(
                                        painter = painterResource(R.drawable.button_glyph_video),
                                        contentDescription = null,
                                        modifier = Modifier.size(width = 24.dp, height = 16.dp),
                                        contentScale = ContentScale.Fit,
                                        colorFilter = ColorFilter.tint(tint),
                                    )
                                    QuestButtonSize.Regular -> Image(
                                        painter = painterResource(R.drawable.button_glyph_back),
                                        contentDescription = null,
                                        modifier = Modifier.size(width = 10.dp, height = 17.dp),
                                        contentScale = ContentScale.Fit,
                                        colorFilter = ColorFilter.tint(tint),
                                    )
                                    QuestButtonSize.Small -> Image(
                                        painter = painterResource(R.drawable.button_glyph_back),
                                        contentDescription = null,
                                        modifier = Modifier.size(width = 9.dp, height = 15.dp),
                                        contentScale = ContentScale.Fit,
                                        colorFilter = ColorFilter.tint(tint),
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    // 5. Link Buttons
    GalleryCard(Modifier.fillMaxWidth()) {
        SectionCaption(l("Link Buttons", "链接按钮"))
        var linkClicks by rememberSaveable { mutableIntStateOf(0) }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(
                QuestControlPreview.Idle to l("Idle", "默认"),
                QuestControlPreview.Hover to l("Hover", "悬停"),
                QuestControlPreview.Pressed to l("Pinch", "捏合"),
            ).forEach { (state, caption) ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StateLabel(caption)
                    QuestLinkButton(
                        label = l("This is a link", "这是一个链接"),
                        onClick = { linkClicks++ },
                        preview = state,
                    )
                }
            }
            if (linkClicks > 0) {
                StateLabel(l("Clicked $linkClicks×", "已点击 $linkClicks 次"))
            }
        }
    }
}
