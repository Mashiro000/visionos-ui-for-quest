package dev.questui.sample

import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import dev.questui.*
import java.util.UUID

internal data class Copy(val en: String, val zh: String)
internal enum class Language {
    EN, ZH;
    operator fun invoke(en: String, zh: String) = if (this == ZH) zh else en
    operator fun invoke(copy: Copy) = invoke(copy.en, copy.zh)
}

internal enum class Panel(val title: Copy) {
    WINDOW(Copy("Window and Navigation Bar", "窗口与导航栏")),
    SIDEBAR_TABLE(Copy("Sidebar and Table", "侧栏与表格")),
    COLLAPSED_TABS(Copy("Tab Bar · Collapsed", "折叠标签栏")),
    LABEL_TOOLBAR(Copy("Toolbar · Label", "文字工具栏")),
    PLAIN_TABLE(Copy("Plain Style Table", "普通样式表格")),
    SHARE(Copy("Navigation Bar with Share Sheet", "导航栏与分享面板")),
    SIDEBAR_TABS(Copy("Sidebar and Tab Bar", "侧栏与标签栏")),
    EXPANDED_TABS(Copy("Tab Bar · Expanded", "展开标签栏")),
    TOOLTIP(Copy("Toolbar · Symbol with Tooltip", "图标工具栏与提示")),
    ALERT(Copy("Alert", "提醒弹窗")),
    HOME(Copy("Home View", "主屏幕")),
    GESTURES(Copy("Gestures", "手势")),
}

private enum class GallerySection(val label: Copy, val icon: ImageVector) {
    EXAMPLES(Copy("Examples", "示例"), Icons.Outlined.Dashboard),
    WINDOW_BLUR(Copy("Window Blur", "窗口背景模糊"), Icons.Outlined.BlurOn),
    ACTION_SHEETS_ALERTS(Copy("Action Sheets and Alerts", "操作表单与提醒"), Icons.Outlined.Notifications),
    ACTIVITY_VIEWS(Copy("Activity Views", "活动视图"), Icons.Outlined.Share),
    COLOR_PICKER(Copy("Color Picker", "颜色选择器"), Icons.Outlined.Palette),
    KEYBOARD(Copy("Keyboard", "键盘"), Icons.Outlined.Keyboard),
    PROGRESS_INDICATORS(Copy("Progress Indicators", "进度指示器"), Icons.Outlined.HourglassEmpty),
    SCROLL_INDICATOR(Copy("Scroll Indicator", "滚动指示器"), Icons.Outlined.SwapVert),
    TOGGLES(Copy("Toggles", "开关"), Icons.Outlined.ToggleOn),
    TAB_BAR(Copy("Tab Bar", "标签栏"), Icons.Outlined.Tab),
    LISTS(Copy("Lists", "列表"), Icons.AutoMirrored.Outlined.FormatListBulleted),
    MENUS(Copy("Menus", "菜单"), Icons.Outlined.Menu),
    NAVIGATION_BARS(Copy("Navigation Bars", "导航栏"), Icons.Outlined.WebAsset),
    SLIDERS(Copy("Sliders", "滑块"), Icons.Outlined.Tune),
    TOOLBARS(Copy("Toolbars", "工具栏"), Icons.Outlined.Build),
    SEGMENTED(Copy("Segmented Control", "分段控件"), Icons.Outlined.ViewWeek),
    TEXT_FIELD(Copy("Text Field", "文本输入框"), Icons.Outlined.TextFields),
    SHARE_PLAY(Copy("SharePlay", "同播共享"), Icons.Outlined.Group),
    PICKERS(Copy("Pickers", "选择器"), Icons.Outlined.DateRange),
    SEPARATOR(Copy("Separator", "分隔线"), Icons.Outlined.HorizontalRule),
    SECTION_HEADERS(Copy("Section Headers", "分区标题"), Icons.Outlined.Title),
    PAGE_CONTROLS(Copy("Page Controls", "分页控件"), Icons.Outlined.MoreHoriz),
    DROPDOWN_BUTTONS(Copy("Dropdown Buttons", "下拉按钮"), Icons.Outlined.ArrowDropDownCircle),
    CHECKBOXES(Copy("Checkboxes", "复选框"), Icons.Outlined.CheckBox),
    BUTTONS(Copy("Buttons", "按钮"), Icons.Outlined.SmartButton),
    SETTINGS(Copy("Settings", "设置"), Icons.Outlined.Settings),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        HomeAppCatalog.start(this)
        configureQuestGlass()
        val preferences = getSharedPreferences("gallery", MODE_PRIVATE)
        setContent {
            val language = rememberAppLanguage(preferences)
            QuestTheme {
                Gallery(
                    language,
                    preferences,
                    openExample = { panel ->
                        when (panel) {
                            Panel.ALERT -> openWindow(DoubleAlertWindow::class.java, "prompt", PromptVariant.TWO.name)
                            Panel.HOME -> openWindow(HomeScreenExampleWindow::class.java, "panel", panel.name)
                            Panel.PLAIN_TABLE -> openWindow(PlainTableExampleWindow::class.java, "panel", panel.name)
                            else -> openWindow(PanelActivity::class.java, "panel", panel.name)
                        }
                    },
                    openPrompt = { variant ->
                        openWindow(variant.window, "prompt", variant.name)
                    },
                    openActivityView = { view ->
                        openWindow(view.activity, "activityView", view.name)
                    },
                    openColorPicker = { mode ->
                        openWindow(ColorPickerWindow::class.java, "colorPicker", mode.name)
                    },
                    openMenu = { openWindow(it.window, "menu", it.name) },
                    openSharePlay = { variant ->
                        openSharePlay(variant, preferences.getBoolean(SHARE_PLAY_SYSTEM_DIALOG, false))
                    },
                    openPickers = { openWindow(PickerWindow::class.java, "pickers", "main") },
                    openKeyboard = { openWindow(KeyboardWindow::class.java, "keyboard", "system") },
                )
            }
        }
    }

    internal fun openSharePlay(variant: SharePlayVariant, systemDialog: Boolean = false) {
        if (systemDialog) {
            startActivity(Intent(this, variant.windowSize.systemDialog).apply {
                putExtra("sharePlay", variant.name)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        } else {
            openWindow(variant.windowSize.regular, "sharePlay", variant.name)
        }
    }

    private fun openWindow(activity: Class<out ComponentActivity>, type: String, name: String) {
        startActivity(Intent(this, activity).apply {
            data = Uri.parse("quest-ui://$type/$name/${UUID.randomUUID()}")
            putExtra(type, name)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NEW_DOCUMENT or
                Intent.FLAG_ACTIVITY_MULTIPLE_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
        })
    }
}

@Composable
private fun Gallery(
    language: Language,
    preferences: SharedPreferences,
    openExample: (Panel) -> Unit,
    openPrompt: (PromptVariant) -> Unit,
    openActivityView: (ActivityView) -> Unit,
    openColorPicker: (QuestColorPickerMode) -> Unit,
    openMenu: (MenuExample) -> Unit,
    openSharePlay: (SharePlayVariant) -> Unit,
    openPickers: () -> Unit,
    openKeyboard: () -> Unit,
) {
    val appearance = rememberAppearance(preferences)
    var savedSection by rememberSaveable { mutableStateOf(GallerySection.EXAMPLES) }
    val section = if (savedSection == GallerySection.PICKERS) GallerySection.EXAMPLES else savedSection
    BackHandler(enabled = section != GallerySection.EXAMPLES) { savedSection = GallerySection.EXAMPLES }
    QuestMenuHost(glassStyle = QuestMenuGlassStyle(baseColor = appearance.tint)) {
    BoxWithConstraints(Modifier.galleryWindow(appearance)) {
        val compact = maxWidth < 620.dp
        val sidebarWidth = (maxWidth / 4).coerceIn(130.dp, 320.dp)
        val tableInset = ((maxWidth - sidebarWidth) * .094f).coerceIn(12.dp, 90.dp)
        Row(Modifier.fillMaxSize()) {
            Column(
                Modifier.width(sidebarWidth).fillMaxHeight()
                    .background(Color.Black.copy(alpha = .22f))
                    .verticalScroll(rememberScrollState()),
            ) {
                Box(Modifier.fillMaxWidth().height(84.dp).padding(horizontal = if (compact) 12.dp else 24.dp),
                    contentAlignment = Alignment.CenterStart) {
                    Text("Quest UI", fontSize = if (compact) 22.sp else 28.sp, fontWeight = FontWeight.Bold)
                }
                GallerySection.entries.forEach { item ->
                    SidebarLabel(
                        language(item.label),
                        selected = item == section,
                        compact = compact,
                        icon = {
                            Icon(item.icon, contentDescription = null, modifier = Modifier.size(22.dp),
                                tint = Color(0xFF0091FF))
                        },
                    ) {
                        if (item == GallerySection.PICKERS) openPickers() else savedSection = item
                    }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                ExampleHeader(
                    language(section.label),
                    titleInset = 52.dp,
                    leading = {
                        if (section != GallerySection.EXAMPLES) {
                            ExampleCircle(language("Back", "返回"), { savedSection = GallerySection.EXAMPLES }) {
                                ExampleGlyph(R.drawable.example_glyph_back)
                            }
                        }
                    },
                    trailing = {
                        ExampleCircle(language("Share", "分享"), { openActivityView(ActivityView.COPY) }) {
                            ExampleGlyph(R.drawable.example_glyph_share)
                        }
                    },
                )
                Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = tableInset)) {
                    when (section) {
                        GallerySection.SETTINGS -> AppearanceSettings(language, appearance, preferences)
                        GallerySection.WINDOW_BLUR -> WindowBlurGallery(language, appearance, preferences)
                        GallerySection.ACTION_SHEETS_ALERTS -> ActionSheetsAndAlertsGallery(language, openPrompt)
                        GallerySection.ACTIVITY_VIEWS -> ActivityViewsGallery(language, openActivityView)
                        GallerySection.COLOR_PICKER -> LazyVerticalGrid(
                            GridCells.Adaptive(180.dp),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(QuestColorPickerMode.entries, key = { it.name }) { mode ->
                                val title = when (mode) {
                                    QuestColorPickerMode.GRID -> language("Grid", "色格")
                                    QuestColorPickerMode.SPECTRUM -> language("Spectrum", "光谱")
                                    QuestColorPickerMode.SLIDES -> language("Slides", "滑块")
                                }
                                Surface(onClick = { openColorPicker(mode) }, shape = RoundedCornerShape(12.dp),
                                    color = Color.White.copy(alpha = .08f)) {
                                    Box(Modifier.heightIn(min = 68.dp).padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.CenterStart) {
                                        Text(title, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                        GallerySection.PROGRESS_INDICATORS -> ProgressIndicatorGallery(language)
                        GallerySection.SCROLL_INDICATOR -> ScrollIndicatorGallery(language)
                        GallerySection.TOGGLES -> ToggleGallery(language)
                        GallerySection.TAB_BAR -> TabGallery(language, appearance, preferences)
                        GallerySection.LISTS -> ListsGallery(language)
                        GallerySection.MENUS -> MenusGallery(language, openMenu)
                        GallerySection.NAVIGATION_BARS -> NavigationBarsGallery(language)
                        GallerySection.SLIDERS -> SliderGallery(language)
                        GallerySection.TOOLBARS -> ToolbarGallery(language)
                        GallerySection.SEGMENTED -> SegmentedGallery(language)
                        GallerySection.TEXT_FIELD -> TextFieldGallery(language)
                        GallerySection.SHARE_PLAY -> SharePlayGallery(language, openSharePlay)
                        GallerySection.PICKERS -> Unit
                        GallerySection.SEPARATOR -> SeparatorGallery(language)
                        GallerySection.SECTION_HEADERS -> SectionHeadersGallery(language)
                        GallerySection.PAGE_CONTROLS -> PageControlsGallery(language)
                        GallerySection.DROPDOWN_BUTTONS -> DropdownButtonsGallery(language)
                        GallerySection.CHECKBOXES -> CheckboxesGallery(language)
                        GallerySection.BUTTONS -> ButtonsGallery(language)
                        GallerySection.KEYBOARD -> KeyboardSetup(language, openKeyboard)
                        GallerySection.EXAMPLES -> Column(
                            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)
                        ) {
                            QuestInsetTable {
                                Panel.entries.forEachIndexed { index, panel ->
                                    ExampleTableRow(
                                        title = language(panel.title),
                                        highlighted = false,
                                        separator = index != Panel.entries.lastIndex,
                                        onClick = { openExample(panel) },
                                        trailing = { Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}
