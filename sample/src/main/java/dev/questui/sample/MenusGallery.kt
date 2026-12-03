package dev.questui.sample

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.questui.QuestSelectionItem
import dev.questui.QuestTheme
import dev.questui.configureQuestGlass

internal enum class MenuExample(val label: Copy, val window: Class<out ComponentActivity>) {
    STANDARD(Copy("Standard", "标准菜单"), StandardMenuWindow::class.java),
    INLINE(Copy("With Inline Accessory Menu", "带内嵌操作的菜单"), InlineMenuWindow::class.java),
    HEADER(Copy("With Header", "带标题的菜单"), HeaderMenuWindow::class.java),
    CHECKMARK(Copy("With Checkmark", "带勾选的菜单"), CheckmarkMenuWindow::class.java),
    ACCESSORIES(Copy("Accessory Items Menu", "快捷操作菜单"), AccessoryMenuWindow::class.java),
}

abstract class MenuWindow : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val variant = MenuExample.entries.firstOrNull { it.name == intent.getStringExtra("menu") }
            ?: return finish()
        configureQuestGlass()
        setContent {
            val language = rememberAppLanguage(getSharedPreferences("gallery", MODE_PRIVATE))
            QuestTheme { MenuExampleContent(language, variant, ::finishAndRemoveTask) }
        }
    }
}

class StandardMenuWindow : MenuWindow()
class InlineMenuWindow : MenuWindow()
class HeaderMenuWindow : MenuWindow()
class CheckmarkMenuWindow : MenuWindow()
class AccessoryMenuWindow : MenuWindow()

@Composable
internal fun MenusGallery(language: Language, open: (MenuExample) -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        MenuExample.entries.forEach { item ->
            dev.questui.QuestTableRow(language(item.label), onClick = { open(item) })
        }
        Spacer(Modifier.height(16.dp))
        Text(language("Menu rows", "菜单行"))
        for (subtitle in listOf(false, true)) {
            for (check in listOf(false, true)) {
                var selected by rememberSaveable { mutableIntStateOf(2) }
                Column(Modifier.width(280.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(4) { index ->
                        MenuRow(language("Label", "标签"),
                            if (subtitle) language("Subtitle", "副标题") else null,
                            checkmark = check, selected = selected == index,
                            enabled = index != 3, previewHover = index == 1,
                            onClick = { selected = index })
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuExampleContent(l: Language, variant: MenuExample, close: () -> Unit) {
    val glass = Color(0x40959595)
    if (variant == MenuExample.ACCESSORIES) {
        Box(Modifier.fillMaxSize().background(glass).padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center) { MenuActions(l) { close() } }
        return
    }
    var selected by rememberSaveable { mutableStateOf(if (variant == MenuExample.CHECKMARK) arrayListOf(0, 1, 5, 6) else arrayListOf<Int>()) }
    var submenu by rememberSaveable { mutableIntStateOf(-1) }
    val count = if (variant == MenuExample.STANDARD || variant == MenuExample.CHECKMARK) 10 else 8
    Column(Modifier.fillMaxSize().background(glass).verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (submenu >= 0) {
            MenuRow(l("Back", "返回"), showChevron = false, onClick = { submenu = -1 })
            repeat(3) { index -> MenuRow(l("Option ${index + 1}", "选项 ${index + 1}"), onClick = close) }
        } else {
            when (variant) {
                MenuExample.HEADER -> Column(Modifier.fillMaxWidth().height(69.dp).padding(horizontal = 8.dp)) {
                    Box(Modifier.height(60.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(l("Donec efficitur, elit sit amet luctus elementum, nulla sem mattis.", "菜单说明文字"),
                            color = Color(0x99FFFFFF), fontSize = 13.sp, textAlign = TextAlign.Center)
                    }
                    MenuDivider()
                }
                MenuExample.INLINE -> Column(Modifier.fillMaxWidth().height(73.dp).padding(horizontal = 8.dp)) {
                    Box(Modifier.height(64.dp).fillMaxWidth(), contentAlignment = Alignment.Center) { MenuActions(l) { close() } }
                    MenuDivider()
                }
                else -> Unit
            }
            repeat(count) { index ->
                val sectionStart = when (variant) {
                    MenuExample.INLINE -> 3
                    MenuExample.HEADER -> 4
                    else -> 5
                }
                if (index == sectionStart) {
                    Column(Modifier.fillMaxWidth().height(47.dp).padding(horizontal = 8.dp)) {
                        Spacer(Modifier.height(8.dp))
                        MenuDivider()
                        Spacer(Modifier.weight(1f))
                        Text(l("Section Header", "分区标题"), color = Color(0x99FFFFFF), fontSize = 13.sp,
                            lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                val hasSubtitle = (variant == MenuExample.INLINE && index in 4..6) ||
                    (variant == MenuExample.HEADER && index >= 6)
                val checks = variant == MenuExample.CHECKMARK
                val opensSubmenu = variant != MenuExample.CHECKMARK && index == 0
                MenuRow(l("Label", "标签"), if (hasSubtitle) l("Subtitle", "副标题") else null,
                    checkmark = checks, selected = index in selected,
                    showChevron = !checks || index < 5, showIcon = !checks || index in listOf(0, 1, 5, 6),
                    onClick = {
                        when {
                            checks -> selected = ArrayList(if (index in selected) selected - index else selected + index)
                            opensSubmenu -> submenu = index
                            else -> close()
                        }
                    })
            }
        }
    }
}

@Composable
private fun MenuDivider() = HorizontalDivider(thickness = 1.dp, color = Color(0x19FFFFFF))

@Composable
private fun MenuActions(l: Language, onAction: () -> Unit) {
    val actions = listOf(
        Copy("Cut", "剪切") to R.drawable.menu_tool_1,
        Copy("Copy", "复制") to R.drawable.menu_tool_2,
        Copy("Duplicate", "副本") to R.drawable.menu_tool_3,
        Copy("Delete", "删除") to R.drawable.menu_tool_4,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        actions.forEach { (label, icon) ->
            QuestSelectionItem(false, l(label), onAction, Modifier.size(44.dp)) {
                Image(painterResource(icon), null, Modifier.size(24.dp))
            }
        }
    }
}

@Composable
private fun MenuRow(
    label: String,
    subtitle: String? = null,
    checkmark: Boolean = false,
    selected: Boolean = false,
    enabled: Boolean = true,
    previewHover: Boolean = false,
    showIcon: Boolean = true,
    showChevron: Boolean = true,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val hover by source.collectIsHoveredAsState()
    val focused by source.collectIsFocusedAsState()
    val pressed by source.collectIsPressedAsState()
    val highlight by animateColorAsState(when {
        !enabled -> Color.Transparent
        pressed -> Color(0x30FFFFFF)
        hover || focused || previewHover -> Color(0x19FFFFFF)
        else -> Color.Transparent
    }, label = "Menu interaction")
    val ink = Color.White.copy(alpha = if (enabled) .96f else .34f)
    Row(Modifier.fillMaxWidth().height(if (subtitle == null) 56.dp else 65.dp)
        .clip(RoundedCornerShape(16.dp)).background(highlight)
        .clickable(source, null, enabled = enabled, role = Role.Button, onClick = onClick)
        .padding(start = if (checkmark) 12.dp else 20.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        if (checkmark) {
            Box(Modifier.size(16.dp, 24.dp)) {
                if (selected) Image(painterResource(R.drawable.menu_check), null, Modifier.fillMaxSize())
            }
            Spacer(Modifier.width(6.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(label, color = ink, fontSize = 17.sp, lineHeight = 22.sp, maxLines = 1)
            if (subtitle != null) Text(subtitle, color = ink.copy(alpha = ink.alpha * .60f),
                fontSize = 13.sp, lineHeight = 18.sp, maxLines = 1)
        }
        if (showIcon) Image(painterResource(R.drawable.menu_symbol), null, Modifier.size(32.dp, 24.dp), alpha = ink.alpha)
        if (showChevron) Image(painterResource(R.drawable.menu_chevron), null, Modifier.size(12.dp, 24.dp), alpha = ink.alpha)
    }
}
