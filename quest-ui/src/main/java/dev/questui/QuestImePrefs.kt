package dev.questui

import android.content.Context
import android.content.SharedPreferences

/**
 * Shared preference keys and defaults for Quest UI IME.
 * Stored in `quest_ui_ime` so the IME service and OmniQuest's tool settings stay in sync live.
 */
object QuestImePrefs {
    const val PREFS_NAME = "quest_ui_ime"

    const val KEY_INPUT_MODE = "input_mode"
    const val KEY_LAST_CHINESE = "last_chinese"
    const val KEY_TRADITIONAL = "traditional"
    const val KEY_CN_PUNCTUATION = "cn_punctuation"
    const val KEY_SPACE_COMMIT_FIRST = "space_commit_first"
    const val KEY_ENTER_COMMITS_RAW = "enter_commits_raw"
    const val KEY_CANDIDATE_BATCH_SIZE = "candidate_batch_size"
    const val KEY_QUICK_NUMBER_ROW = "quick_number_row"
    const val KEY_AUTO_RESET_SHIFT = "auto_reset_shift"
    const val KEY_EMAIL_SUGGESTIONS = "email_suggestions"
    const val KEY_CLIPBOARD_HISTORY = "clipboard_history_enabled"
    const val KEY_LETTER_LAYOUT = "letter_layout"
    const val KEY_HOVER_HAPTICS = "hover_haptics_enabled"
    const val KEY_HARDWARE_CANDIDATE_ONLY = "hardware_candidate_only"

    const val KEY_SOUND_ENABLED = "key_sound_enabled"
    const val KEY_SOUND_VOLUME = "key_sound_volume"
    const val KEY_SOUND_STYLE = "key_sound_style"

    const val DEFAULT_CN_PUNCTUATION = true
    const val DEFAULT_SPACE_COMMIT_FIRST = true
    const val DEFAULT_ENTER_COMMITS_RAW = true
    const val DEFAULT_CANDIDATE_BATCH_SIZE = 24
    const val DEFAULT_QUICK_NUMBER_ROW = true
    const val DEFAULT_AUTO_RESET_SHIFT = true
    const val DEFAULT_EMAIL_SUGGESTIONS = true
    const val DEFAULT_CLIPBOARD_HISTORY = true
    const val DEFAULT_LETTER_LAYOUT = "QWERTY"
    const val DEFAULT_HOVER_HAPTICS = true
    const val DEFAULT_HARDWARE_CANDIDATE_ONLY = false

    const val DEFAULT_SOUND_ENABLED = true
    const val DEFAULT_SOUND_VOLUME = 0.7f
    const val DEFAULT_SOUND_STYLE = "CRISP"

    val CANDIDATE_BATCH_OPTIONS = listOf(12, 24, 36, 48)
    val LETTER_LAYOUT_OPTIONS = listOf("QWERTY", "QWERTZ", "AZERTY")

    fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun resetToDefaults(context: Context) {
        prefs(context).edit()
            .putString(KEY_INPUT_MODE, "ICE_PINYIN")
            .putString(KEY_LAST_CHINESE, "ICE_PINYIN")
            .putBoolean("chinese", true)
            .putBoolean(KEY_TRADITIONAL, false)
            .putBoolean(KEY_CN_PUNCTUATION, DEFAULT_CN_PUNCTUATION)
            .putBoolean(KEY_SPACE_COMMIT_FIRST, DEFAULT_SPACE_COMMIT_FIRST)
            .putBoolean(KEY_ENTER_COMMITS_RAW, DEFAULT_ENTER_COMMITS_RAW)
            .putInt(KEY_CANDIDATE_BATCH_SIZE, DEFAULT_CANDIDATE_BATCH_SIZE)
            .putBoolean(KEY_QUICK_NUMBER_ROW, DEFAULT_QUICK_NUMBER_ROW)
            .putBoolean(KEY_AUTO_RESET_SHIFT, DEFAULT_AUTO_RESET_SHIFT)
            .putBoolean(KEY_EMAIL_SUGGESTIONS, DEFAULT_EMAIL_SUGGESTIONS)
            .putBoolean(KEY_CLIPBOARD_HISTORY, DEFAULT_CLIPBOARD_HISTORY)
            .putString(KEY_LETTER_LAYOUT, DEFAULT_LETTER_LAYOUT)
            .putBoolean(KEY_HOVER_HAPTICS, DEFAULT_HOVER_HAPTICS)
            .putBoolean(KEY_HARDWARE_CANDIDATE_ONLY, DEFAULT_HARDWARE_CANDIDATE_ONLY)
            .putBoolean(KEY_SOUND_ENABLED, DEFAULT_SOUND_ENABLED)
            .putFloat(KEY_SOUND_VOLUME, DEFAULT_SOUND_VOLUME)
            .putString(KEY_SOUND_STYLE, DEFAULT_SOUND_STYLE)
            .apply()
    }
}
