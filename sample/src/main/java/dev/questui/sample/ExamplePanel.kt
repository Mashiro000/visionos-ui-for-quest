package dev.questui.sample

import dev.questui.QuestToggle
import dev.questui.QuestSelectionItem
import dev.questui.QuestOrnamentToolbar
import dev.questui.QuestTabBar

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import dev.questui.QuestTextField
import dev.questui.QuestTextFieldShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.questui.QuestInsetTable

private val ExampleText = Color(0xF5FFFFFF)
private val ExampleSecondary = Color(0xA6FFFFFF)
private val ExampleButtonTint = Color.White.copy(alpha = .13f)

@Composable
internal fun ExamplePanel(
    panel: Panel, l: Language, appearance: Appearance, close: () -> Unit, copy: () -> Unit, share: () -> Unit,
) {
    when (panel) {
        Panel.WINDOW -> SearchExample(l, appearance)
        Panel.SIDEBAR_TABLE, Panel.SIDEBAR_TABS, Panel.GESTURES -> SidebarExample(panel, l, appearance)
        Panel.COLLAPSED_TABS, Panel.EXPANDED_TABS -> TabExample(l, appearance, panel == Panel.EXPANDED_TABS)
        Panel.LABEL_TOOLBAR, Panel.TOOLTIP -> ToolbarExample(l, appearance, panel == Panel.TOOLTIP)
        Panel.PLAIN_TABLE -> PlainExample(l, appearance, close)
        Panel.SHARE -> ShareExample(l, appearance, copy, share)
        Panel.HOME -> HomeExample(l, appearance)
        Panel.ALERT -> PromptDemo(PromptVariant.TWO, l, appearance, close)
    }
}

@Composable
internal fun ExampleHeader(
    title: String,
    modifier: Modifier = Modifier,
    centered: Boolean = true,
    titleInset: Dp = 0.dp,
    leading: @Composable RowScope.() -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Box(modifier.fillMaxWidth().height(92.dp).padding(horizontal = 24.dp)) {
        Text(
            title,
            Modifier.align(if (centered) Alignment.Center else Alignment.CenterStart).padding(horizontal = titleInset),
            fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, color = ExampleText,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        Row(Modifier.align(Alignment.CenterStart), horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically, content = leading)
        Row(Modifier.align(Alignment.CenterEnd), horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically, content = trailing)
    }
}

@Composable
internal fun ExampleCircle(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    icon: @Composable () -> Unit = { ExamplePlaceholder() },
) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(44.dp).semantics { contentDescription = label },
        shape = CircleShape,
        color = Color.White.copy(alpha = if (active) .24f else .13f),
    ) { Box(contentAlignment = Alignment.Center) { icon() } }
}

@Composable
internal fun ExampleGlyph(resource: Int, tint: Color = ExampleText, size: Int = 22) {
    Image(painterResource(resource), null, Modifier.size(size.dp), colorFilter = ColorFilter.tint(tint))
}

@Composable
private fun ExamplePlaceholder(color: Color = ExampleText) {
    ExampleGlyph(R.drawable.example_glyph_square, color, 22)
}

@Composable
private fun SearchExample(l: Language, appearance: Appearance) {
    var value by rememberSaveable { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val search = l("Search", "搜索")
    BoxWithConstraints(Modifier.galleryWindow(appearance)) {
        val fieldWidth = (maxWidth * .52f).coerceAtMost(305.dp)
        ExampleHeader(l("Header", "标题"), centered = false, trailing = {
            QuestTextField(
                value = value,
                onValueChange = { value = it },
                label = search,
                shape = QuestTextFieldShape.Pill,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                modifier = Modifier.width(fieldWidth),
                leading = { ExampleGlyph(R.drawable.example_glyph_mic, ExampleSecondary) },
                trailing = {
                    if (value.isNotEmpty()) {
                        Box(Modifier.size(28.dp).clickable { value = "" }
                            .semantics { contentDescription = l("Clear", "清除") },
                            contentAlignment = Alignment.Center) { Text("×", fontSize = 20.sp) }
                    }
                },
            )
        })
    }
}

@Composable
private fun SidebarExample(panel: Panel, l: Language, appearance: Appearance) {
    val withRail = panel != Panel.SIDEBAR_TABLE
    var selected by rememberSaveable { mutableIntStateOf(3) }
    var rail by rememberSaveable { mutableIntStateOf(1) }
    var spatialRail by remember { mutableStateOf(false) }
    var sectionOpen by rememberSaveable { mutableStateOf(true) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var profile by rememberSaveable { mutableStateOf(false) }
    BoxWithConstraints(Modifier.galleryWindow(appearance)) {
        val left = if (withRail && !spatialRail) InlineRailSpace else 0.dp
        val sidebar = ((maxWidth - left) / 4).coerceIn(130.dp, 320.dp)
        val tableInset = ((maxWidth - left - sidebar) * .094f).coerceIn(12.dp, 90.dp)
        Row(Modifier.fillMaxSize().padding(start = left)) {
            Column(
                Modifier.width(sidebar).fillMaxHeight().background(Color.Black.copy(alpha = .22f))
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(
                    Modifier.fillMaxWidth().height(84.dp).padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(l("Title", "标题"), Modifier.weight(1f), fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Surface(onClick = { editing = !editing }, shape = CircleShape, color = ExampleButtonTint) {
                        Box(Modifier.height(44.dp).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                            Text(if (editing) l("Done", "完成") else l("Edit", "编辑"), fontSize = 15.sp)
                        }
                    }
                }
                repeat(6) { index ->
                    SidebarLabel(l("Label", "标签"), selected == index,
                        if (index == 0 || index == 2) "2" else null) { selected = index }
                }
                Row(
                    Modifier.fillMaxWidth().height(76.dp).clickable { sectionOpen = !sectionOpen }
                        .padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(l("Section Title", "章节标题"), Modifier.weight(1f), fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold)
                    Text(if (sectionOpen) "⌄" else "›", fontSize = 22.sp)
                }
                if (sectionOpen) repeat(4) { index ->
                    SidebarLabel(l("Label", "标签"), selected == index + 6, if (index == 0) "42" else null) {
                        selected = index + 6
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                ExampleHeader(
                    l("Header", "标题"),
                    leading = {
                        ExampleCircle(l("Back", "返回"), { selected = 3 }) { ExampleGlyph(R.drawable.example_glyph_back) }
                    },
                    trailing = {
                        ExampleCircle(l("Profile", "个人资料"), { profile = !profile }) {
                            Image(painterResource(R.drawable.example_profile), null,
                                Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
                        }
                    },
                )
                if (panel == Panel.SIDEBAR_TABLE) {
                    SidebarTables(l, Modifier.fillMaxWidth().weight(1f).padding(horizontal = tableInset))
                }
            }
        }
        if (withRail) {
            ExampleRail(
                l, appearance, false, rail, Modifier.align(Alignment.CenterStart),
                onSpatialChanged = { spatialRail = it },
            ) { rail = it }
        }
        if (panel == Panel.GESTURES) {
            Image(painterResource(R.drawable.example_extra_5), l("Pointing hand", "指向手势"),
                modifier = Modifier.align(Alignment.BottomStart).width(maxWidth * .19f).fillMaxHeight(.62f),
                contentScale = ContentScale.Fit, alignment = Alignment.BottomStart)
            Image(painterResource(R.drawable.example_extra_6), l("Pinching hand", "捏合手势"),
                modifier = Modifier.align(Alignment.BottomCenter).width(maxWidth * .24f).fillMaxHeight(.30f),
                contentScale = ContentScale.Fit, alignment = Alignment.BottomCenter)
        }
        if (profile) {
            AlertDialog(
                onDismissRequest = { profile = false }, title = { Text(l("Profile", "个人资料")) },
                confirmButton = { TextButton({ profile = false }, shape = RoundedCornerShape(12.dp)) {
                    Text(l("Done", "完成"))
                } },
                containerColor = appearance.floatingColor,
            )
        }
    }
}

@Composable
internal fun SidebarLabel(
    l: String,
    selected: Boolean,
    count: String? = null,
    compact: Boolean = false,
    icon: @Composable () -> Unit = { ExamplePlaceholder(Color(0xFF0091FF)) },
    click: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(60.dp).padding(horizontal = if (compact) 6.dp else 12.dp, vertical = 2.dp).clip(CircleShape)
            .background(if (selected) Color.White.copy(alpha = .12f) else Color.Transparent)
            .selectable(selected, onClick = click, role = Role.Tab).padding(horizontal = if (compact) 8.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 14.dp),
    ) {
        icon()
        Text(l, Modifier.weight(1f), color = ExampleText, fontSize = 15.sp,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
        count?.let { Text(it, color = ExampleSecondary, fontSize = 15.sp) }
    }
}

@Composable
private fun SidebarTables(l: Language, modifier: Modifier) {
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(32.dp)) {
        repeat(2) { section ->
            Column {
                Box(Modifier.height(32.dp).padding(start = 20.dp), contentAlignment = Alignment.CenterStart) {
                    Text(l("Header", "标题"), fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                }
                QuestInsetTable {
                    repeat(4) { row ->
                        val id = section * 4 + row
                        ExampleTableRow(l("Title", "标题"), highlighted = selected == id,
                            separator = row != 3, onClick = { selected = id })
                    }
                }
            }
        }
    }
}

@Composable
private fun TabExample(l: Language, appearance: Appearance, expanded: Boolean) {
    var selection by rememberSaveable { mutableIntStateOf(1) }
    var action by rememberSaveable { mutableIntStateOf(-1) }
    var spatialRail by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences("gallery", android.content.Context.MODE_PRIVATE) }
    Box(Modifier.galleryWindow(appearance)) {
        Column(Modifier.fillMaxSize().padding(start = if (spatialRail) 0.dp else InlineRailSpace)) {
            ExampleHeader(
                l("Header", "标题"),
                leading = {
                    repeat(2) { i -> ExampleCircle(l("Leading action ${i + 1}", "左侧操作 ${i + 1}"),
                        { action = i }, active = action == i) }
                },
                trailing = {
                    repeat(2) { i -> ExampleCircle(l("Trailing action ${i + 1}", "右侧操作 ${i + 1}"),
                        { action = i + 2 }, active = action == i + 2) }
                },
            )
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier
                    .padding(horizontal = 32.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        l("Sink Tab Bar when collapsed", "TabBar 收起时下沉"),
                        color = ExampleText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        l(
                            "Sinks behind the main window when collapsed and rises on hover so left-edge buttons stay clickable.",
                            "开启后收起态位于主窗口下方，指针移过去自动上浮展开；关闭则保持原高度。",
                        ),
                        color = ExampleSecondary,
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
        ExampleRail(
            l, appearance, expanded, selection, Modifier.align(Alignment.CenterStart),
            onSpatialChanged = { spatialRail = it },
        ) { selection = it }
    }
}

@Composable
private fun ExampleRail(
    l: Language, appearance: Appearance, expanded: Boolean, selected: Int, modifier: Modifier,
    onSpatialChanged: (Boolean) -> Unit, select: (Int) -> Unit,
) {
    var railExpanded by remember(expanded) { mutableStateOf(expanded) }
    val sunk = appearance.tabBarSinkWhenCollapsed && !railExpanded
    ExampleAccessory(
        "tab-bar",
        railPlacement(5, if (expanded) 0.dp else 7.dp, sunk = sunk),
        modifier,
        onSpatialChanged,
    ) {
        AnimatedExampleRail(
            appearance = appearance,
            labels = List(5) { l("Label", "标签") },
            selected = selected,
            initiallyExpanded = expanded,
            onExpandedChange = { railExpanded = it },
            select = select,
        ) { ExamplePlaceholder() }
    }
}

@Composable
internal fun AnimatedExampleRail(
    appearance: Appearance,
    labels: List<String>,
    selected: Int,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
    backgroundOpacity: Float? = null,
    shadowElevation: Dp = 12.dp,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    select: (Int) -> Unit,
    icon: @Composable (Int) -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val expanded = initiallyExpanded || hovered || focused
    LaunchedEffect(expanded) { onExpandedChange?.invoke(expanded) }
    val width by animateDpAsState(
        if (expanded) ExpandedRailWidth else 68.dp,
        spring(dampingRatio = .85f, stiffness = Spring.StiffnessMediumLow), label = "Rail width",
    )
    val labelAlpha by animateFloatAsState(
        if (expanded) 1f else 0f, spring(dampingRatio = .9f, stiffness = 480f), label = "Rail labels",
    )
    val alpha by animateFloatAsState(
        backgroundOpacity ?: if (expanded) 1f else appearance.floatingColor.alpha,
        tween(180, easing = FastOutSlowInEasing), label = "Rail background",
    )
    val shape = RoundedCornerShape(34.dp)
    QuestTabBar(expanded, modifier.shadow(shadowElevation, shape).hoverable(interactions)
        .onFocusChanged { focused = it.hasFocus }.focusGroup(),
        color = appearance.tint.copy(alpha = alpha), width = width) {
        labels.forEachIndexed { index, label ->
            val itemSource = remember { MutableInteractionSource() }
            QuestSelectionItem(selected == index, label, { select(index) },
                Modifier.fillMaxWidth().height(44.dp), interactionSource = itemSource) { active ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(44.dp).graphicsLayer {
                            this.alpha = if (selected == index || active) .96f else .62f
                        },
                        contentAlignment = Alignment.Center,
                    ) { icon(index) }
                    if (expanded || labelAlpha > .01f) {
                        Text(
                            label, color = ExampleText, fontSize = 15.sp, maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 6.dp)
                                .graphicsLayer { this.alpha = labelAlpha },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolbarExample(l: Language, appearance: Appearance, symbols: Boolean) {
    var selected by rememberSaveable { mutableIntStateOf(3) }
    var topAction by rememberSaveable { mutableIntStateOf(-1) }
    var hover by remember { mutableIntStateOf(-1) }
    Box(Modifier.galleryWindow(appearance)) {
        ExampleHeader(l("Header", "标题"), centered = false, trailing = {
            repeat(if (symbols) 1 else 4) { index ->
                ExampleCircle(l("Action ${index + 1}", "操作 ${index + 1}"), { topAction = index },
                    active = topAction == index)
            }
        })
        ExampleAccessory(
            "bottom-toolbar", toolbarPlacement(symbols), Modifier.align(Alignment.BottomCenter),
        ) {
            BoxWithConstraints {
                val toolbarWidth = maxWidth.coerceAtMost(if (symbols) 308.dp else 476.dp)
                val slotWidth = (toolbarWidth - (if (symbols) 68.dp else 56.dp)) / 5
                QuestOrnamentToolbar(Modifier.width(toolbarWidth).shadow(12.dp, CircleShape),
                    appearance.floatingColor, Arrangement.SpaceBetween, 8.dp) {
                    repeat(5) { index ->
                        val interactions = remember { MutableInteractionSource() }
                        val pointer by interactions.collectIsHoveredAsState()
                        val focused by interactions.collectIsFocusedAsState()
                        LaunchedEffect(pointer, focused) {
                            if (pointer || focused) hover = index else if (hover == index) hover = -1
                        }
                        QuestSelectionItem(selected == index,
                            l("Toolbar item ${index + 1}", "工具栏项目 ${index + 1}"), { selected = index },
                            Modifier.width(slotWidth.coerceAtLeast(32.dp)).height(48.dp),
                            interactionSource = interactions) {
                            if (symbols) ExamplePlaceholder()
                            else Text(l("Label", "标签"), color = ExampleText, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
        if (symbols) {
            val effective = if (hover >= 0) hover else selected
            ExampleAccessory(
                "bottom-toolbar-tooltip", toolbarTooltipPlacement(),
                Modifier.align(Alignment.BottomCenter).padding(bottom = ExampleToolbarHeight),
                shadowPadding = 0.dp,
            ) {
                BoxWithConstraints {
                    val toolbarWidth = maxWidth.coerceAtMost(308.dp)
                    Row(Modifier.width(toolbarWidth).padding(horizontal = 12.dp)) {
                        repeat(5) { index ->
                            Box(Modifier.weight(1f).height(ExampleTooltipHeight),
                                contentAlignment = Alignment.Center) {
                                ExampleTooltip(index == effective, l("Tooltip", "提示"), appearance.floatingColor)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExampleTooltip(visible: Boolean, text: String, color: Color) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(80)) + scaleIn(
            tween(180, easing = CubicBezierEasing(.16f, 1f, .3f, 1f)), initialScale = 1f / 1.3f,
        ),
        exit = fadeOut(tween(140)) + scaleOut(
            tween(160, easing = CubicBezierEasing(.22f, 1f, .36f, 1f)), targetScale = 1f / 1.3f,
        ),
    ) {
        Surface(shape = CircleShape, color = color) {
            Box(Modifier.height(26.dp).padding(horizontal = 7.dp), contentAlignment = Alignment.Center) {
                Text(text, fontSize = 12.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun PlainExample(l: Language, appearance: Appearance, close: () -> Unit) {
    var selected by rememberSaveable { mutableIntStateOf(1) }
    var enabled by rememberSaveable { mutableStateOf(true) }
    Column(Modifier.galleryWindow(appearance)) {
        ExampleHeader(l("Header", "标题"), leading = {
            ExampleCircle(l("Close", "关闭"), close) { Text("×", fontSize = 26.sp) }
        })
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
            repeat(11) { index ->
                ExampleTableRow(
                    title = if (index == 5) l("This is a title", "这是标题") else l("Title", "标题"),
                    subtitle = if (index == 5) l("This is a subtitle example", "这是一条副标题示例") else null,
                    highlighted = selected == index, separator = index >= 2,
                    onClick = { if (index == 7) enabled = !enabled else selected = index },
                    trailing = {
                        when (index) {
                            1, 4, 8 -> Text("›", fontSize = 25.sp, color = ExampleSecondary)
                            2 -> ExamplePlaceholder()
                            3 -> ExampleCircle(l("Action", "操作"), { selected = index }) { ExamplePlaceholder() }
                            5, 6 -> Text("≡", fontSize = 21.sp, color = ExampleSecondary)
                            7 -> QuestToggle(enabled, { enabled = it })
                            10 -> Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                repeat(2) { ExamplePlaceholder() }
                            }
                        }
                    },
                )
            }
        }
    }
}

@Composable
internal fun ExampleTableRow(
    title: String, highlighted: Boolean, separator: Boolean, onClick: () -> Unit,
    subtitle: String? = null, trailing: @Composable (() -> Unit)? = null,
) {
    Box(
        Modifier.fillMaxWidth().height(if (subtitle != null) 72.dp else 60.dp)
            .clip(RoundedCornerShape(if (highlighted) 13.dp else 0.dp))
            .background(if (highlighted) ExampleButtonTint else Color.Transparent)
            .clickable(onClick = onClick),
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 17.sp, color = ExampleText)
                subtitle?.let { Text(it, fontSize = 13.sp, color = ExampleSecondary) }
            }
            trailing?.invoke()
        }
        if (separator) HorizontalDivider(Modifier.align(Alignment.BottomCenter),
            color = Color.White.copy(alpha = .07f))
    }
}

@Composable
private fun ShareExample(l: Language, appearance: Appearance, copy: () -> Unit, share: () -> Unit) {
    var opened by rememberSaveable { mutableStateOf(true) }
    var action by rememberSaveable { mutableIntStateOf(-1) }
    BackHandler(enabled = opened) { opened = false }
    BoxWithConstraints(Modifier.galleryWindow(appearance)) {
        val sheetWidth = (maxWidth - 32.dp).coerceAtMost(380.dp)
        ExampleHeader(l("Header", "标题"), trailing = {
            repeat(2) { index ->
                ExampleCircle(l("Action ${index + 1}", "操作 ${index + 1}"),
                    { action = index }, active = action == index)
            }
            ExampleCircle(l("Share", "分享"), { opened = !opened }, active = opened) { ExampleGlyph(R.drawable.example_glyph_share) }
        })
        if (opened) {
            ShareSheet(ActivityView.COLLABORATION, l, appearance, { opened = false }, copy, share,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 80.dp, end = 16.dp, bottom = 12.dp)
                    .width(sheetWidth).fillMaxHeight().clip(RoundedCornerShape(30.dp))
                    .background(appearance.floatingColor))
        }
    }
}

