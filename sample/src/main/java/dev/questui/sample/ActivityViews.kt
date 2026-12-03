package dev.questui.sample

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.questui.QuestInsetTable
import dev.questui.QuestTheme
import dev.questui.configureQuestGlass

internal enum class ActivityView(val title: Copy, val activity: Class<out ActivityViewWindow>) {
    COLLABORATION(Copy("With Collaboration", "协作分享"), CollaborationShareWindow::class.java),
    COPY(Copy("No Collaboration", "普通分享"), BasicShareWindow::class.java),
    MODAL(Copy("Modal", "模态分享"), ModalShareWindow::class.java),
    ICONS(Copy("Icon List Items", "图标列表项"), ShareIconListWindow::class.java),
}

abstract class ActivityViewWindow : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val view = ActivityView.entries.firstOrNull { it.name == intent.getStringExtra("activityView") }
            ?: return finish()
        configureQuestGlass()
        val preferences = getSharedPreferences("gallery", MODE_PRIVATE)
        setContent {
            QuestTheme {
                val language = rememberAppLanguage(preferences)
                val appearance = rememberAppearance(preferences)
                if (view == ActivityView.ICONS) {
                    ShareIconList(language, appearance, ::finishAndRemoveTask)
                } else {
                    ShareSheet(view, language, appearance, ::finishAndRemoveTask,
                        copy = {
                            getSystemService(ClipboardManager::class.java)
                                .setPrimaryClip(ClipData.newPlainText("Quest UI", language("Title", "标题")))
                        },
                        share = {
                            val data = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, language("Title", "标题"))
                            }
                            startActivity(Intent.createChooser(data, language("Share", "分享")))
                        },
                    )
                }
            }
        }
    }
}

class CollaborationShareWindow : ActivityViewWindow()
class BasicShareWindow : ActivityViewWindow()
class ModalShareWindow : ActivityViewWindow()
class ShareIconListWindow : ActivityViewWindow()

@Composable
internal fun ActivityViewsGallery(language: Language, open: (ActivityView) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(180.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(ActivityView.entries, key = { it.name }) { example ->
            Surface(
                onClick = { open(example) },
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = .08f),
            ) {
                Box(Modifier.heightIn(min = 68.dp).padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart) {
                    Text(language(example.title), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

private data class ShareDestination(val title: Copy, val image: Int)

private val people = listOf(
    ShareDestination(Copy("Matan Stauber", "Matan Stauber"), R.drawable.share_person_1),
    ShareDestination(Copy("Maddie McCarthy", "Maddie McCarthy"), R.drawable.share_person_2),
    ShareDestination(Copy("Jon Dascola", "Jon Dascola"), R.drawable.share_person_3),
    ShareDestination(Copy("Amy Dedonato", "Amy Dedonato"), R.drawable.share_person_4),
    ShareDestination(Copy("Stephanie Sanchez", "Stephanie Sanchez"), R.drawable.share_person_5),
    ShareDestination(Copy("Sofia Roman", "Sofia Roman"), R.drawable.share_person_6),
)

private val apps = listOf(
    ShareDestination(Copy("AirDrop", "隔空投送"), R.drawable.share_app_1),
    ShareDestination(Copy("Messages", "信息"), R.drawable.share_app_2),
    ShareDestination(Copy("Mail", "邮件"), R.drawable.share_app_3),
    ShareDestination(Copy("Notes", "备忘录"), R.drawable.share_app_4),
    ShareDestination(Copy("Safari", "Safari"), R.drawable.share_app_5),
    ShareDestination(Copy("Freeform", "无边记"), R.drawable.share_app_6),
)

@Composable
internal fun ShareSheet(
    view: ActivityView,
    l: Language,
    appearance: Appearance,
    close: () -> Unit,
    copy: () -> Unit,
    share: () -> Unit,
    modifier: Modifier = Modifier.galleryWindow(appearance),
) {
    var collaborate by rememberSaveable { mutableStateOf(true) }
    var person by rememberSaveable { mutableIntStateOf(if (view == ActivityView.COLLABORATION) -1 else 2) }
    var app by rememberSaveable { mutableIntStateOf(-1) }
    var options by rememberSaveable { mutableStateOf(false) }
    var action by remember { mutableStateOf<Copy?>(null) }
    val hasCollaboration = view != ActivityView.COPY
    val rowMargin = Modifier.padding(horizontal = 24.dp)
    Box(modifier) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(rowMargin.fillMaxWidth().height(44.dp), horizontalArrangement = Arrangement.spacedBy(11.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (view == ActivityView.MODAL) ShareHeaderButton("×", l("Close", "关闭"), close)
                Image(
                    painterResource(R.drawable.share_thumbnail), contentDescription = null,
                    modifier = Modifier.size(60.dp, 44.dp),
                )
                Text(l("Title", "标题"), Modifier.weight(1f), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                if (view == ActivityView.COPY) {
                    Box {
                        ShareHeaderButton("⋯", l("More", "更多")) { options = true }
                        DropdownMenu(options, { options = false }, containerColor = appearance.floatingColor) {
                            DropdownMenuItem(text = { Text(l("Share", "分享")) }, onClick = {
                                options = false
                                share()
                            })
                            DropdownMenuItem(text = { Text(l("Close", "关闭")) }, onClick = close)
                        }
                    }
                }
            }
            if (hasCollaboration) {
                Row(
                    rowMargin.fillMaxWidth().height(44.dp).clip(CircleShape)
                        .background(Color.Black.copy(alpha = .23f)).selectableGroup().padding(4.dp),
                ) {
                    ShareSegment(l("Collaborate", "协作"), R.drawable.share_glyph_collaborate, collaborate,
                        Modifier.weight(1f)) { collaborate = true }
                    ShareSegment(l("Send Copy", "发送副本"), R.drawable.share_glyph_send_copy, !collaborate,
                        Modifier.weight(1f)) { collaborate = false }
                }
                QuestInsetTable(rowMargin) {
                    Row(
                        Modifier.fillMaxWidth().height(72.dp).clickable {
                            action = if (collaborate) Copy("Collaboration settings", "协作设置")
                            else Copy("Send a copy", "发送副本")
                        }.padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(l("This is a title", "这是标题"), fontSize = 17.sp, fontWeight = FontWeight.Medium)
                            Text(l("This is a subtitle example", "这是一条副标题示例"), fontSize = 13.sp,
                                color = Color.White.copy(alpha = .70f))
                        }
                        Text("›", fontSize = 28.sp, color = Color.White.copy(alpha = .65f))
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ShareDestinationRow(people, l, person, 108) { person = if (person == it) -1 else it }
                ShareDestinationRow(apps, l, app, 90) { app = if (app == it) -1 else it }
            }
            QuestInsetTable(rowMargin) {
                ShareOperation("SharePlay", R.drawable.share_glyph_shareplay) {
                    action = Copy("SharePlay", "同播共享")
                }
            }
            QuestInsetTable(rowMargin) {
                ShareOperation(l("Copy", "复制"), R.drawable.share_glyph_copy, divider = true) {
                    copy()
                    action = Copy("Copied", "已复制")
                }
                ShareOperation(l("Print", "打印"), R.drawable.share_glyph_print, divider = true) {
                    action = Copy("Print", "打印")
                }
                ShareOperation(l("Duplicate", "创建副本"), R.drawable.share_glyph_duplicate) {
                    action = Copy("Duplicated", "已创建副本")
                }
            }
        }
    }
    action?.let { completed ->
        AlertDialog(
            onDismissRequest = { action = null },
            title = { Text(l(completed)) },
            confirmButton = {
                TextButton(onClick = { action = null }, shape = RoundedCornerShape(12.dp)) {
                    Text(l("Done", "完成"))
                }
            },
            containerColor = appearance.floatingColor,
        )
    }
}

@Composable
private fun ShareHeaderButton(symbol: String, label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick, modifier = Modifier.size(44.dp).semantics { contentDescription = label },
        shape = CircleShape, color = Color.White.copy(alpha = .20f),
    ) {
        Box(contentAlignment = Alignment.Center) { Text(symbol, fontSize = 26.sp) }
    }
}

@Composable
private fun ShareSegment(label: String, image: Int, selected: Boolean, modifier: Modifier, select: () -> Unit) {
    Row(
        modifier.fillMaxHeight().clip(CircleShape)
            .background(if (selected) Color.White.copy(alpha = .24f) else Color.Transparent)
            .selectable(selected, onClick = select, role = Role.Tab),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
    ) {
        Image(painterResource(image), null, Modifier.size(20.dp))
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = if (selected) .96f else .65f), maxLines = 1)
    }
}

@Composable
private fun ShareDestinationRow(
    destinations: List<ShareDestination>,
    l: Language,
    selected: Int,
    height: Int,
    select: (Int) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        destinations.forEachIndexed { index, destination ->
            ShareIconTile(l(destination.title), destination.image, selected == index, height = height) {
                select(index)
            }
        }
    }
}

@Composable
private fun ShareIconTile(
    label: String,
    image: Int,
    selected: Boolean,
    height: Int,
    large: Boolean = false,
    select: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    val highlight = when {
        selected -> .20f
        hovered || focused -> .13f
        else -> 0f
    }
    Column(
        Modifier.size(if (large) 112.dp else 84.dp, height.dp)
            .clip(RoundedCornerShape(if (large) 20.dp else 16.dp))
            .background(Color.White.copy(alpha = highlight))
            .selectable(selected, interactionSource = interaction, indication = ripple(), onClick = select)
            .padding(horizontal = if (large) 12.dp else 8.dp, vertical = if (large) 12.dp else 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Image(painterResource(image), null,
            Modifier.size(if (large) 88.dp else 52.dp).clip(CircleShape), contentScale = ContentScale.Crop)
        Text(label, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center, maxLines = 2)
    }
}

@Composable
private fun ShareOperation(label: String, image: Int, divider: Boolean = false, run: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(60.dp).clickable(role = Role.Button, onClick = run)) {
        Row(Modifier.fillMaxSize().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), fontSize = 17.sp, fontWeight = FontWeight.Medium)
            Image(painterResource(image), null, Modifier.size(28.dp))
        }
        if (divider) HorizontalDivider(Modifier.align(Alignment.BottomCenter), color = Color.White.copy(alpha = .16f))
    }
}

@Composable
private fun ShareIconList(l: Language, appearance: Appearance, close: () -> Unit) {
    var small by rememberSaveable { mutableStateOf(false) }
    var large by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.galleryWindow(appearance).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(l("Icon List Items", "图标列表项"), Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge)
            ShareHeaderButton("×", l("Close", "关闭"), close)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            ShareIconTile(l("Label", "标签"), R.drawable.share_person_1, small, height = 90) { small = !small }
            ShareIconTile(l("Label", "标签"), R.drawable.share_person_1, large, height = 134, large = true) { large = !large }
        }
    }
}
