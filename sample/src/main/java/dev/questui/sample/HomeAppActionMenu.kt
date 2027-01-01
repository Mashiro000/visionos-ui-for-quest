package dev.questui.sample

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.questui.QuestMenuDepthSubpage
import dev.questui.QuestMenuDivider
import dev.questui.QuestMenuRow
import dev.questui.QuestMenuSurface
import dev.questui.questPopoverGlassFinish
import dev.questui.rememberQuestPopoverHazeStyle
import kotlinx.coroutines.launch

internal enum class HomeAppWindowPreset(
    val id: String,
    val enLabel: String,
    val zhLabel: String,
    val enSubtitle: String,
    val zhSubtitle: String,
    val widthDp: Int?,
    val heightDp: Int?,
) {
    DEFAULT("default", "System default", "系统默认", "Use app & Horizon OS default size", "按应用与 Horizon OS 默认尺寸打开", null, null),
    PHONE("phone", "Phone portrait", "手机竖屏", "540 × 960 (9:16)", "540 × 960（9:16 便携）", 540, 960),
    PORTRAIT_16_9("portrait_16_9", "16:9 Portrait", "16:9 竖屏", "720 × 1280", "720 × 1280（大号竖屏）", 720, 1280),
    LANDSCAPE_16_9_SMALL("land_16_9_sm", "16:9 Landscape · S", "16:9 横屏 · 小", "960 × 540", "960 × 540", 960, 540),
    LANDSCAPE_16_9_MEDIUM("land_16_9_md", "16:9 Landscape · M", "16:9 横屏 · 中", "1280 × 720", "1280 × 720", 1280, 720),
    LANDSCAPE_16_9_LARGE("land_16_9_lg", "16:9 Landscape · XL", "16:9 横屏 · 超大", "1600 × 900", "1600 × 900", 1600, 900),
    STANDARD_4_3("standard_4_3", "4:3 Standard", "4:3 标准", "1024 × 768", "1024 × 768", 1024, 768),
    ULTRAWIDE_21_9("ultrawide_21_9", "21:9 Ultrawide", "21:9 超宽", "1470 × 630", "1470 × 630", 1470, 630);

    fun label(l: Language): String = l(enLabel, zhLabel)
    fun subtitle(l: Language): String = l(enSubtitle, zhSubtitle)

    companion object {
        fun fromId(id: String?): HomeAppWindowPreset =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

internal object HomeAppPrefs {
    private const val PREFS_NAME = "questui_home_app_prefs"
    private const val KEY_FAVORITES = "favorite_packages"
    private const val PREFIX_WINDOW_PRESET = "window_preset_"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isFavorite(context: Context, packageName: String): Boolean =
        prefs(context).getStringSet(KEY_FAVORITES, emptySet()).orEmpty().contains(packageName)

    fun toggleFavorite(context: Context, packageName: String): Boolean {
        val sp = prefs(context)
        val current = sp.getStringSet(KEY_FAVORITES, emptySet()).orEmpty().toMutableSet()
        val nowFav = if (packageName in current) {
            current.remove(packageName)
            false
        } else {
            current.add(packageName)
            true
        }
        sp.edit().putStringSet(KEY_FAVORITES, current).apply()
        return nowFav
    }

    fun getWindowPreset(context: Context, packageName: String): HomeAppWindowPreset =
        HomeAppWindowPreset.fromId(prefs(context).getString(PREFIX_WINDOW_PRESET + packageName, null))

    fun setWindowPreset(context: Context, packageName: String, preset: HomeAppWindowPreset) {
        prefs(context).edit().putString(PREFIX_WINDOW_PRESET + packageName, preset.id).apply()
    }
}

internal fun launchAppWithPreset(
    context: Context,
    app: LaunchableApp,
    preset: HomeAppWindowPreset = HomeAppPrefs.getWindowPreset(context, app.component.packageName),
) {
    if (preset == HomeAppWindowPreset.DEFAULT || preset.widthDp == null || preset.heightDp == null || app.immersive) {
        app.launch(context)
        return
    }
    val density = context.resources.displayMetrics.density
    val wPx = (preset.widthDp * density).toInt()
    val hPx = (preset.heightDp * density).toInt()
    val bounds = Rect(0, 0, wPx, hPx)
    val intent = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
        component = app.component
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    }
    val options = ActivityOptions.makeBasic().apply {
        setLaunchBounds(bounds)
    }
    runCatching {
        context.startActivity(intent, options.toBundle())
    }.onFailure {
        app.launch(context)
    }
}

internal fun openAppDetailsSettings(context: Context, packageName: String) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

@Composable
internal fun HomeMoreBadge(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(Color(0xFFC8CDD6).copy(alpha = 0.86f))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.MoreHoriz,
            contentDescription = "More actions",
            tint = Color(0xFF1F232A),
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
internal fun HomeAppActionMenuOverlay(
    l: Language,
    app: LaunchableApp,
    hazeState: HazeState?,
    canUninstall: Boolean,
    isFavorite: Boolean,
    currentPreset: HomeAppWindowPreset,
    onOpenAppInfo: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSelectWindowPreset: (HomeAppWindowPreset, Boolean) -> Unit,
    onUninstall: () -> Unit,
    onDismiss: () -> Unit,
) {
    var inSizeMenu by remember(app.component) { mutableStateOf(false) }
    val scaleAnim = remember { Animatable(0.86f) }
    val alphaAnim = remember { Animatable(0f) }
    val popoverHazeStyle = rememberQuestPopoverHazeStyle()

    LaunchedEffect(app.component) {
        launch {
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
            )
        }
        launch { alphaAnim.animateTo(1f, tween(200, easing = FastOutSlowInEasing)) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.24f * alphaAnim.value.coerceIn(0f, 1f)))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        val menuShape = RoundedCornerShape(26.dp)
        val curAlpha = alphaAnim.value.coerceIn(0f, 1f)
        QuestMenuSurface(
            hazeState = hazeState,
            hazeAlpha = curAlpha,
            cornerRadius = 26.dp,
            drawOwnBackdrop = false,
            drawOwnHaze = false,
            animateContentSize = false,
            maxHeight = 560.dp,
            modifier = Modifier
                .width(328.dp)
                .graphicsLayer {
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                    alpha = curAlpha
                    transformOrigin = TransformOrigin(0.5f, 0.35f)
                    shadowElevation = 28.dp.toPx() * curAlpha
                    shape = menuShape
                    clip = false
                }
                .shadow(24.dp, menuShape, ambientColor = Color.Black.copy(alpha = 0.45f), spotColor = Color.Black.copy(alpha = 0.55f))
                .clip(menuShape)
                .then(
                    if (hazeState != null) {
                        Modifier.hazeEffect(state = hazeState, style = popoverHazeStyle) {
                            alpha = curAlpha
                        }
                    } else Modifier,
                )
                .background(Color(0xEB1A1D26), menuShape)
                .questPopoverGlassFinish(cornerRadius = 26.dp, alpha = curAlpha)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            QuestMenuDepthSubpage(
                inSubpage = inSizeMenu,
                subpageContent = {
                    Column(Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) { inSizeMenu = false }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = l("Back", "返回"),
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = l("Window size (tap to launch)", "窗口大小（点击立即按此尺寸打开）"),
                                color = Color.White.copy(alpha = 0.94f),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        QuestMenuDivider()
                        Spacer(Modifier.height(2.dp))
                        HomeAppWindowPreset.entries.forEach { preset ->
                            val selected = preset == currentPreset
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) Color(0x2E0A84FF) else Color.Transparent)
                                    .clickable(role = Role.Button) {
                                        onSelectWindowPreset(preset, true)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                WindowPresetThumbnail(preset = preset, selected = selected)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp),
                                ) {
                                    Text(
                                        text = preset.label(l),
                                        color = Color.White.copy(alpha = 0.96f),
                                        fontSize = 14.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = preset.subtitle(l),
                                        color = Color.White.copy(alpha = 0.62f),
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color(0xFF4DA3FF),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                mainContent = {
                    Column(Modifier.fillMaxWidth()) {
                        Text(
                            text = app.label,
                            color = Color.White.copy(alpha = 0.96f),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        )
                        QuestMenuDivider()
                        QuestMenuRow(
                            label = l("App Info", "应用信息"),
                            leadingIcon = Icons.Rounded.Info,
                            onClick = {
                                onOpenAppInfo()
                                onDismiss()
                            },
                        )
                        QuestMenuRow(
                            label = if (isFavorite) l("Remove Favorite", "取消收藏") else l("Favorite", "收藏"),
                            leadingIcon = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            onClick = {
                                onToggleFavorite()
                                onDismiss()
                            },
                        )
                        QuestMenuRow(
                            label = l("Window Size", "窗口大小"),
                            subtitle = currentPreset.label(l),
                            leadingIcon = Icons.Rounded.AspectRatio,
                            showChevron = true,
                            onClick = { inSizeMenu = true },
                        )
                        if (canUninstall) {
                            QuestMenuDivider()
                            QuestMenuRow(
                                label = l("Uninstall", "卸载"),
                                leadingIcon = Icons.Rounded.DeleteOutline,
                                destructive = true,
                                onClick = {
                                    onUninstall()
                                    onDismiss()
                                },
                            )
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun WindowPresetThumbnail(
    preset: HomeAppWindowPreset,
    selected: Boolean,
) {
    val maxW = 1600f
    val maxH = 1280f
    val strokeColor = if (selected) Color(0xFF5FB0FF) else Color.White.copy(alpha = 0.72f)
    val fillColor = if (selected) Color(0x550A84FF) else Color.White.copy(alpha = 0.14f)
    Box(
        modifier = Modifier
            .width(42.dp)
            .height(30.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val padX = 3.dp.toPx()
            val padY = 2.dp.toPx()
            val availW = size.width - padX * 2
            val availH = size.height - padY * 2
            val isDefault = preset.widthDp == null || preset.heightDp == null
            val rawW = (preset.widthDp ?: 1120).toFloat()
            val rawH = (preset.heightDp ?: 700).toFloat()
            val scale = minOf(availW / maxW, availH / maxH)
            val rectW = (rawW * scale).coerceAtLeast(10.dp.toPx())
            val rectH = (rawH * scale).coerceAtLeast(8.dp.toPx())
            val left = (size.width - rectW) / 2f
            val top = (size.height - rectH) / 2f
            val cr = CornerRadius(3.dp.toPx(), 3.dp.toPx())

            drawRoundRect(
                color = fillColor,
                topLeft = Offset(left, top),
                size = Size(rectW, rectH),
                cornerRadius = cr,
            )
            drawRoundRect(
                color = strokeColor,
                topLeft = Offset(left, top),
                size = Size(rectW, rectH),
                cornerRadius = cr,
                style = Stroke(
                    width = 1.4.dp.toPx(),
                    pathEffect = if (isDefault) PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f) else null,
                ),
            )
        }
    }
}
