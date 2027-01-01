package dev.questui.sample

import android.content.SharedPreferences
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.questui.QuestImeLicensesButton
import dev.questui.QuestSegmentedControl
import dev.questui.QuestSlider
import dev.questui.QuestToggle
import kotlin.math.roundToInt

private val DefaultWindowTint = Color(0xFF24201D)

private const val LANGUAGE_MODE = "languageMode"

private enum class LanguageMode(val label: Copy) {
    SYSTEM(Copy("Follow system", "跟随系统")),
    ENGLISH(Copy("English", "English")),
    CHINESE(Copy("简体中文", "简体中文")),
}

@Composable
private fun rememberLanguageMode(preferences: SharedPreferences): LanguageMode {
    fun read() = LanguageMode.entries.firstOrNull { it.name == preferences.getString(LANGUAGE_MODE, null) }
        ?: LanguageMode.SYSTEM
    var mode by remember(preferences) { mutableStateOf(read()) }
    DisposableEffect(preferences) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == LANGUAGE_MODE || key == null) mode = read()
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        mode = read()
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return mode
}

@Composable
internal fun rememberAppLanguage(preferences: SharedPreferences): Language {
    val systemLanguage = LocalConfiguration.current.locales[0].language
    return when (rememberLanguageMode(preferences)) {
        LanguageMode.SYSTEM -> if (systemLanguage == "zh") Language.ZH else Language.EN
        LanguageMode.ENGLISH -> Language.EN
        LanguageMode.CHINESE -> Language.ZH
    }
}

private const val MATCH_AMBIENT = "matchAmbientLight"
private const val WINDOW = "windowOpacity"
private const val CONTROLS = "floatingOpacity"
internal const val WINDOW_BLUR_ENABLED = "windowBlurEnabled"
internal const val TAB_BAR_SINK_WHEN_COLLAPSED = "tabBarSinkWhenCollapsed"

internal data class Appearance(
    val tint: Color,
    val ambientLightEnabled: Boolean,
    val hasAmbientSample: Boolean,
    val windowOpacity: Int,
    val floatingOpacity: Int,
    val windowBlurEnabled: Boolean = true,
    val tabBarSinkWhenCollapsed: Boolean = false,
) {
    /**
     * Horizon OS applies window-level blur once attached and does not dynamically detach it cleanly.
     * Turning blur off fills the root surface with a fully opaque base color (alpha = 1f) to occlude it.
     */
    val windowColor get() = tint.copy(alpha = if (windowBlurEnabled) windowOpacity / 100f else 1f)
    val floatingColor get() = tint.copy(alpha = floatingOpacity / 100f)
}

private data class AppearancePreferences(
    val matchAmbient: Boolean,
    val window: Int,
    val controls: Int,
    val windowBlur: Boolean,
    val tabBarSink: Boolean,
)

private fun SharedPreferences.appearance() = AppearancePreferences(
    getBoolean(MATCH_AMBIENT, false),
    getInt(WINDOW, 50).coerceIn(0, 100),
    getInt(CONTROLS, 95).coerceIn(0, 100),
    getBoolean(WINDOW_BLUR_ENABLED, true),
    getBoolean(TAB_BAR_SINK_WHEN_COLLAPSED, false),
)

@Composable
internal fun rememberAppearance(preferences: SharedPreferences): Appearance {
    var settings by remember(preferences) { mutableStateOf(preferences.appearance()) }
    DisposableEffect(preferences) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == MATCH_AMBIENT || key == WINDOW || key == CONTROLS ||
                key == WINDOW_BLUR_ENABLED || key == TAB_BAR_SINK_WHEN_COLLAPSED || key == null
            ) {
                settings = preferences.appearance()
            }
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        settings = preferences.appearance()
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val sampledTint = rememberAmbientLight(settings.matchAmbient)
    val tint by animateColorAsState(sampledTint ?: DefaultWindowTint, label = "Ambient tint")
    return Appearance(
        tint = tint,
        ambientLightEnabled = settings.matchAmbient,
        hasAmbientSample = sampledTint != null,
        windowOpacity = settings.window,
        floatingOpacity = settings.controls,
        windowBlurEnabled = settings.windowBlur,
        tabBarSinkWhenCollapsed = settings.tabBarSink,
    )
}

@Composable
internal fun AppearanceSettings(language: Language, appearance: Appearance, preferences: SharedPreferences) {
    var sharePlaySystemDialog by remember(preferences) {
        mutableStateOf(preferences.getBoolean(SHARE_PLAY_SYSTEM_DIALOG, false))
    }
    val languageMode = rememberLanguageMode(preferences)
    val context = LocalContext.current
    val supported = remember(context) { context.supportsAmbientLight() }
    var permissionDenied by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionDenied = !granted
        preferences.edit().putBoolean(MATCH_AMBIENT, granted).apply()
    }
    @Suppress("DEPRECATION")
    val version = remember(context) {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(16.dp).background(appearance.tint, CircleShape))
            Column(Modifier.weight(1f)) {
                Text(language("Ambient base tint", "环境光底色"), style = MaterialTheme.typography.titleMedium)
                Text(
                    when {
                        !supported -> language("Requires a supported Quest headset", "需要支持此功能的 Quest 头显")
                        permissionDenied -> language("Camera access is required", "需要透视摄像头权限")
                        appearance.ambientLightEnabled && !appearance.hasAmbientSample ->
                            language("Waiting for passthrough camera", "等待透视摄像头采样")
                        else -> language("Match the surrounding light", "自动匹配周围环境光")
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            QuestToggle(
                checked = appearance.ambientLightEnabled,
                enabled = supported,
                onCheckedChange = { enabled ->
                    if (enabled && context.checkSelfPermission(HEADSET_CAMERA) != PackageManager.PERMISSION_GRANTED) {
                        permission.launch(HEADSET_CAMERA)
                    } else {
                        permissionDenied = false
                        preferences.edit().putBoolean(MATCH_AMBIENT, enabled).apply()
                    }
                },
            )
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(language("Window background blur", "窗口背景模糊"),
                    style = MaterialTheme.typography.titleMedium)
                Text(
                    if (appearance.windowBlurEnabled) {
                        language(
                            "Translucent glass revealing Quest single-window background blur",
                            "开启时使用半透明底色透出 Quest 单窗口背景模糊",
                        )
                    } else {
                        language(
                            "Filled with a fully opaque base color to mask the system blur",
                            "关闭时覆盖完全不透明底色以遮挡系统模糊层",
                        )
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            QuestToggle(
                checked = appearance.windowBlurEnabled,
                onCheckedChange = { enabled ->
                    preferences.edit().putBoolean(WINDOW_BLUR_ENABLED, enabled).apply()
                },
            )
        }
        OpacitySlider(language("Main window opacity", "主窗口不透明度"), appearance.windowOpacity) {
            preferences.edit().putInt(WINDOW, it).apply()
        }
        OpacitySlider(language("Floating controls opacity", "悬浮控件不透明度"), appearance.floatingOpacity) {
            preferences.edit().putInt(CONTROLS, it).apply()
        }
        Surface(shape = MaterialTheme.shapes.medium, color = appearance.floatingColor) {
            Text(language("Floating controls preview", "悬浮控件预览"), Modifier.padding(12.dp))
        }
        HorizontalDivider()
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(language("Sink Tab Bar when collapsed", "TabBar 收起时下沉"),
                    style = MaterialTheme.typography.titleMedium)
                Text(
                    language(
                        "Place collapsed Tab Bar behind the main window and raise it on hover so it never blocks left-edge clicks",
                        "开启后收起态下沉到主窗口后方，手势悬停时自动上浮展开，避免遮挡主窗口左侧点击；关闭则保持原高度",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            QuestToggle(
                checked = appearance.tabBarSinkWhenCollapsed,
                onCheckedChange = { enabled ->
                    preferences.edit().putBoolean(TAB_BAR_SINK_WHEN_COLLAPSED, enabled).apply()
                },
            )
        }
        HorizontalDivider()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(language("SharePlay system popup", "SharePlay 系统悬浮窗"),
                    style = MaterialTheme.typography.titleMedium)
                Text(language("Temporarily hides other windows while open", "开启后，弹窗显示时会暂时隐藏其他窗口"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            QuestToggle(
                checked = sharePlaySystemDialog,
                onCheckedChange = { enabled ->
                    sharePlaySystemDialog = enabled
                    preferences.edit().putBoolean(SHARE_PLAY_SYSTEM_DIALOG, enabled).apply()
                },
            )
        }
        HorizontalDivider()
        Text(language("Language", "语言"), style = MaterialTheme.typography.titleMedium)
        QuestSegmentedControl(LanguageMode.entries.map { language(it.label) }, languageMode.ordinal, { index ->
            preferences.edit().putString(LANGUAGE_MODE, LanguageMode.entries[index].name).apply()
        })
        HorizontalDivider()
        Text(language("About", "关于"), style = MaterialTheme.typography.titleMedium)
        Text("Quest UI")
        Text(language("Version $version", "版本 $version"), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(language(
            "A Jetpack Compose component library and interactive gallery for 2D apps on Meta Quest.",
            "面向 Meta Quest 2D 应用的 Jetpack Compose 组件库与交互示例集。",
        ), color = MaterialTheme.colorScheme.onSurfaceVariant)
        QuestImeLicensesButton(chinese = language == Language.ZH)
    }
}

@Composable
private fun OpacitySlider(label: String, value: Int, onChange: (Int) -> Unit) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text("$value%")
        }
        QuestSlider(value.toFloat(), { onChange(it.roundToInt()) }, valueRange = 0f..100f)
    }
}

internal fun Modifier.galleryWindow(appearance: Appearance): Modifier =
    fillMaxSize().background(appearance.windowColor).systemBarsPadding()
