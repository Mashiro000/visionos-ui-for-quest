package dev.questui.sample

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.questui.QuestTheme
import dev.questui.configureQuestGlass

internal const val SHARE_PLAY_SYSTEM_DIALOG = "sharePlaySystemDialog"

internal enum class SharePlayWindowSize(
    val regular: Class<out SharePlayWindow>,
    val systemDialog: Class<out SharePlayWindow>,
) {
    SESSION(SharePlaySessionWindow::class.java, SharePlaySessionDialog::class.java),
    ACTIVITY(SharePlayActivityWindow::class.java, SharePlayActivityDialog::class.java),
    REQUEST(SharePlayRequestWindow::class.java, SharePlayRequestDialog::class.java),
    WIDE_REQUEST(SharePlayWideRequestWindow::class.java, SharePlayWideRequestDialog::class.java),
}

internal enum class SharePlayVariant(
    val label: Copy,
    val windowSize: SharePlayWindowSize,
) {
    SESSION(Copy("Session UI", "会话界面"), SharePlayWindowSize.SESSION),
    SYMBOL_ONE(Copy("Symbol + 1 Button", "图标与单按钮"), SharePlayWindowSize.ACTIVITY),
    APP_ONE(Copy("App Icon + 1 Button", "应用图标与单按钮"), SharePlayWindowSize.ACTIVITY),
    SYMBOL_TWO(Copy("Symbol + 2 Buttons", "图标与双按钮"), SharePlayWindowSize.ACTIVITY),
    APP_TWO(Copy("App Icon + 2 Buttons", "应用图标与双按钮"), SharePlayWindowSize.ACTIVITY),
    INVITE(Copy("FaceTime Invite", "FaceTime 邀请"), SharePlayWindowSize.REQUEST),
    TEXT(Copy("Text Only", "纯文字请求"), SharePlayWindowSize.REQUEST),
    IMAGE(Copy("Text + Image", "文字与图片"), SharePlayWindowSize.WIDE_REQUEST),
    ACTION(Copy("Text + Tertiary Action", "文字与额外操作"), SharePlayWindowSize.WIDE_REQUEST),
    SINGLE(Copy("Single Action", "单操作请求"), SharePlayWindowSize.WIDE_REQUEST),
}

@Composable
internal fun SharePlayGallery(language: Language, open: (SharePlayVariant) -> Unit) {
    LazyVerticalGrid(GridCells.Adaptive(180.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
        items(SharePlayVariant.entries) { variant ->
            Surface(onClick = { open(variant) }, shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = .08f)) {
                Box(Modifier.heightIn(min = 56.dp).padding(14.dp), contentAlignment = Alignment.CenterStart) {
                    Text(language(variant.label))
                }
            }
        }
    }
}

abstract class SharePlayWindow : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val variant = SharePlayVariant.entries.firstOrNull { it.name == intent.getStringExtra("sharePlay") }
            ?: return finish()
        configureQuestGlass()
        val preferences = getSharedPreferences("gallery", MODE_PRIVATE)
        setContent {
            QuestTheme {
                SharePlayContent(
                    variant,
                    rememberAppLanguage(preferences),
                    Modifier.galleryWindow(rememberAppearance(preferences)),
                    ::finishAndRemoveTask,
                )
            }
        }
    }
}

class SharePlaySessionWindow : SharePlayWindow()
class SharePlayActivityWindow : SharePlayWindow()
class SharePlayRequestWindow : SharePlayWindow()
class SharePlayWideRequestWindow : SharePlayWindow()

class SharePlaySessionDialog : SharePlayWindow()
class SharePlayActivityDialog : SharePlayWindow()
class SharePlayRequestDialog : SharePlayWindow()
class SharePlayWideRequestDialog : SharePlayWindow()

@Composable
private fun SharePlayContent(variant: SharePlayVariant, l: Language, modifier: Modifier, close: () -> Unit) {
    var muted by rememberSaveable { mutableStateOf(false) }
    var accessible by rememberSaveable { mutableStateOf(false) }
    val app = variant in listOf(SharePlayVariant.APP_ONE, SharePlayVariant.APP_TWO)
    val request = variant.ordinal >= SharePlayVariant.INVITE.ordinal
    val faceTime = !app && (!request || variant == SharePlayVariant.INVITE)
    val category = when {
        app -> l("Full Screen", "全屏")
        faceTime -> "FaceTime"
        else -> l("Request", "请求")
    }
    val detail = when (variant) {
        SharePlayVariant.SYMBOL_TWO -> "Jill Lin"
        SharePlayVariant.APP_ONE, SharePlayVariant.APP_TWO -> l("Mindfulness", "正念")
        SharePlayVariant.TEXT -> l("Default", "默认")
        SharePlayVariant.IMAGE, SharePlayVariant.ACTION -> l("With image", "带图片")
        SharePlayVariant.SINGLE -> l("Single Action", "单个操作")
        else -> "Monica Marie Velasquez"
    }

    Column(modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Row(Modifier.fillMaxWidth().height(52.dp), horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            val avatar = when {
                app -> R.drawable.shareplay_mindfulness
                variant == SharePlayVariant.SYMBOL_ONE || variant == SharePlayVariant.SYMBOL_TWO ->
                    R.drawable.shareplay_symbol
                variant == SharePlayVariant.SINGLE -> R.drawable.shareplay_single
                request && variant != SharePlayVariant.INVITE -> R.drawable.shareplay_request
                else -> R.drawable.shareplay_session
            }
            Image(painterResource(avatar), null, Modifier.size(52.dp), contentScale = ContentScale.Fit)
            Column(Modifier.weight(1f)) {
                Text(if (faceTime || app) detail else category, color = Color.White, fontSize = 17.sp,
                    lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
                Text(if (faceTime || app) category else detail, color = Color.White, fontSize = 15.sp,
                    lineHeight = 22.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            when (variant) {
                SharePlayVariant.SESSION -> SharePlayAction(l("Spatial", "空间"), Modifier.width(86.dp).height(52.dp),
                    selected = accessible, glyph = SharePlayGlyph.Spatial) { accessible = !accessible }
                SharePlayVariant.IMAGE -> Image(painterResource(R.drawable.shareplay_request_image), null,
                    Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                SharePlayVariant.ACTION -> Surface(onClick = { accessible = !accessible }, modifier = Modifier.size(44.dp),
                    shape = CircleShape, color = Color.Transparent) {
                    Image(painterResource(R.drawable.shareplay_tertiary_button),
                        contentDescription = l("More", "更多"), modifier = Modifier.fillMaxSize())
                }
                else -> if (!request) {
                    if (variant == SharePlayVariant.SYMBOL_TWO || variant == SharePlayVariant.APP_TWO) {
                        SharePlayAction(l("Access", "辅助"), Modifier.width(84.dp).height(52.dp),
                            selected = accessible, glyph = SharePlayGlyph.Access) { accessible = !accessible }
                        Spacer(Modifier.width(4.dp))
                    }
                    SharePlayAction(if (variant == SharePlayVariant.APP_ONE) l("Exit immersive", "退出沉浸") else l("End", "结束"),
                        Modifier.width(84.dp).height(52.dp),
                        glyph = if (variant == SharePlayVariant.APP_ONE) SharePlayGlyph.Exit else null, run = close)
                }
            }
        }
        if (request || variant == SharePlayVariant.SESSION) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(
                if (request) 20.dp else 17.dp)) {
                val height = if (request) 44.dp else 52.dp
                val cell = Modifier.weight(1f).height(height)
                when (variant) {
                    SharePlayVariant.SESSION -> {
                        SharePlayAction(l("Video", "视频"), cell, selected = accessible, fill = Color.White, glyph = SharePlayGlyph.Video) { accessible = !accessible }
                        SharePlayAction(if (muted) l("Unmute", "取消静音") else l("Mute", "静音"),
                            cell, selected = muted, glyph = SharePlayGlyph.Mute) { muted = !muted }
                        SharePlayAction(l("Session action", "会话操作"), cell, selected = accessible, glyph = SharePlayGlyph.Action) { accessible = !accessible }
                        SharePlayAction(l("Close", "关闭"), cell, fill = Color(0xFFFF4245),
                            glyph = SharePlayGlyph.Close, run = close)
                    }
                    SharePlayVariant.SINGLE -> SharePlayAction(l("Cancel", "取消"), cell, run = close)
                    else -> {
                        val invite = variant == SharePlayVariant.INVITE
                        SharePlayAction(if (invite) l("Dismiss", "关闭") else l("Decline", "拒绝"), cell,
                            fill = if (invite) Color(0xFFFF4245) else Color.White.copy(alpha = .08f), run = close)
                        SharePlayAction(if (invite) l("Join", "加入") else l("Accept", "接受"), cell,
                            fill = if (invite) Color(0xFF30D158) else Color.White.copy(alpha = .08f),
                            glyph = if (invite) SharePlayGlyph.Join else null, showLabel = invite, run = close)
                    }
                }
            }
        }
    }
}

private enum class SharePlayGlyph(val resource: Int, val width: Int, val height: Int) {
    Video(R.drawable.shareplay_glyph_video, 36, 24),
    Mute(R.drawable.shareplay_glyph_mute, 26, 24),
    Action(R.drawable.shareplay_glyph_session_action, 35, 23),
    Close(R.drawable.shareplay_glyph_close, 26, 24),
    Spatial(R.drawable.shareplay_glyph_spatial, 25, 29),
    Exit(R.drawable.shareplay_glyph_exit, 30, 24),
    Access(R.drawable.shareplay_glyph_access, 29, 24),
    Join(R.drawable.shareplay_glyph_join, 27, 24),
}

@Composable
private fun SharePlayAction(
    label: String,
    modifier: Modifier,
    selected: Boolean = false,
    fill: Color = Color.White.copy(alpha = if (selected) .25f else .08f),
    glyph: SharePlayGlyph? = null,
    showLabel: Boolean = glyph == null,
    run: () -> Unit,
) {
    Surface(onClick = run, modifier = modifier, shape = CircleShape, color = fill) {
        Box(contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (glyph != null) {
                    Image(painterResource(glyph.resource), contentDescription = if (showLabel) null else label,
                        modifier = Modifier.size(glyph.width.dp, glyph.height.dp))
                }
                if (showLabel) Text(label, color = Color.White, fontSize = 17.sp,
                    fontWeight = FontWeight.Medium, maxLines = 1)
            }
        }
    }
}
