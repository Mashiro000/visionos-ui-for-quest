package dev.questui.sample

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import dev.questui.QuestTheme
import dev.questui.configureQuestGlass
import metavrx.layout.compose.SpatialScene

open class PanelActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val panel = Panel.entries.firstOrNull { it.name == intent.getStringExtra("panel") }
            ?: return finish()
        configureQuestGlass(blurRadiusPx = if (panel == Panel.HOME) 0 else 80)
        val preferences = getSharedPreferences("gallery", MODE_PRIVATE)
        setContent {
            val language = rememberAppLanguage(preferences)
            QuestTheme {
                SpatialScene {
                    ExamplePanel(
                        panel, language, rememberAppearance(preferences), ::finishAndRemoveTask,
                        copy = {
                            getSystemService(ClipboardManager::class.java).setPrimaryClip(
                                ClipData.newPlainText("Quest UI", language("Title", "标题")),
                            )
                        },
                        share = {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, language("Title", "标题"))
                            }
                            startActivity(Intent.createChooser(send, language("Share", "分享")))
                        },
                    )
                }
            }
        }
    }
}

class PlainTableExampleWindow : PanelActivity()

class HomeScreenExampleWindow : PanelActivity() {
    internal var onIconHoverEvent: ((MotionEvent) -> Unit)? = null

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_HOVER_ENTER, MotionEvent.ACTION_HOVER_MOVE, MotionEvent.ACTION_HOVER_EXIT ->
                onIconHoverEvent?.invoke(event)
        }
        return super.dispatchGenericMotionEvent(event)
    }
}
