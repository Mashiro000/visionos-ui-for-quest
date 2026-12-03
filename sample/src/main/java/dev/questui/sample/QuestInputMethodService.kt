package dev.questui.sample

import android.content.Context
import androidx.compose.runtime.Composable
import dev.questui.QuestInputMethodService as LibraryInputMethodService
import dev.questui.QuestKeyboardLabels

class QuestInputMethodService : LibraryInputMethodService() {
    @Composable
    override fun keyboardLabels(): QuestKeyboardLabels =
        keyboardLabels(rememberAppLanguage(getSharedPreferences("gallery", Context.MODE_PRIVATE)))

    override fun englishSuggestions(text: String): List<String> = suggestions(text)
}
