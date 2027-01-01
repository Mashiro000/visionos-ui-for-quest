package dev.questui.sample

import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.questui.QuestSlider
import dev.questui.QuestToggle
import kotlin.math.roundToInt

private const val MANIFEST_SNIPPET = """<activity
    android:name=".MainActivity"
    android:theme="@style/QuestWindow">
    <meta-data
        android:name="com.oculus.vrshell.supports_blend_effects"
        android:value="true" />
    <meta-data
        android:name="com.oculus.vrshell.supports_panel_shading"
        android:value="true" />
</activity>"""

private const val ACTIVITY_SNIPPET = """override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureQuestGlass(blurRadiusPx = 80)
    setContent {
        QuestTheme {
            val bg = baseTint.copy(
                alpha = if (blurEnabled) windowOpacity else 1f
            )
            Box(Modifier.fillMaxSize().background(bg)) {
                // Your content
            }
        }
    }
}"""

@Composable
internal fun WindowBlurGallery(
    l: Language,
    appearance: Appearance,
    preferences: SharedPreferences,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Interactive live toggle card
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        l("Single-window background blur", "Quest 单窗口背景模糊"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        if (appearance.windowBlurEnabled) {
                            l(
                                "Blur ON · Root window uses translucent tint (${appearance.windowOpacity}% alpha) so Horizon OS background blur shows through.",
                                "模糊已开启 · 窗口根视图使用半透明底色（不透明度 ${appearance.windowOpacity}%），透出 Horizon OS 系统单窗口背景模糊。",
                            )
                        } else {
                            l(
                                "Blur OFF · Root window is filled with a 100% opaque base color over the blur layer.",
                                "模糊已关闭 · 由于 Horizon OS 窗口模糊开启后无法自由动态关闭，此处在模糊层上方填充 100% 完全不透明底色进行遮挡。",
                            )
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )
                }
                QuestToggle(
                    checked = appearance.windowBlurEnabled,
                    onCheckedChange = { enabled ->
                        preferences.edit().putBoolean(WINDOW_BLUR_ENABLED, enabled).apply()
                    },
                )
            }

            if (appearance.windowBlurEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            l("Glass tint opacity", "玻璃底色不透明度"),
                            Modifier.weight(1f),
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.88f),
                        )
                        Text("${appearance.windowOpacity}%", fontSize = 14.sp)
                    }
                    QuestSlider(
                        value = appearance.windowOpacity.toFloat(),
                        onValueChange = {
                            preferences.edit().putInt("windowOpacity", it.roundToInt()).apply()
                        },
                        valueRange = 0f..100f,
                    )
                }
            }
        }

        // Implementation guide
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                l("How Quest Single-Window Blur Works", "Quest 单窗口模糊实现原理"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                l(
                    "1. Declare Horizon OS blend/shading metadata in AndroidManifest.xml and use a translucent Activity theme (android:windowIsTranslucent = true).",
                    "1. 在 AndroidManifest.xml 的 Activity 中声明 Horizon OS 合成元数据，并配合透明主题（android:windowIsTranslucent = true）：",
                ),
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.80f),
            )
            CodeCard(MANIFEST_SNIPPET)
            Text(
                l(
                    "2. Call configureQuestGlass(blurRadiusPx = 80) in onCreate() to enable PixelFormat.TRANSLUCENT and window.setBackgroundBlurRadius(80). To turn blur off at runtime, draw an opaque background (alpha = 1f) on top.",
                    "2. 在 onCreate() 中调用 configureQuestGlass(blurRadiusPx = 80) 设置窗口半透明与 setBackgroundBlurRadius(80)。运行时关闭模糊，只需在根视图填充 alpha = 1f 的完全不透明底色即可：",
                ),
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.80f),
            )
            CodeCard(ACTIVITY_SNIPPET)
        }
    }
}

@Composable
private fun CodeCard(code: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.34f))
            .padding(14.dp),
    ) {
        Text(
            text = code,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = Color(0xFFE6EDF3),
        )
    }
}
