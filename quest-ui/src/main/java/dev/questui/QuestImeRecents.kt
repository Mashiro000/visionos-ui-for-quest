package dev.questui

import android.content.Context
import androidx.compose.runtime.mutableStateListOf

internal object QuestImeRecents {
    private const val PREFS_NAME = "quest_ui_ime"
    private const val KEY_RECENT_EMOJIS = "recent_emojis_v1"
    private const val KEY_RECENT_SYMBOLS = "recent_symbols_v1"
    private const val SEPARATOR = "\u001F"
    private const val MAX_ITEMS = 30

    private var loaded = false

    val emojis = mutableStateListOf<String>()
    val symbols = mutableStateListOf<String>()

    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        loadList(prefs.getString(KEY_RECENT_EMOJIS, null), emojis)
        loadList(prefs.getString(KEY_RECENT_SYMBOLS, null), symbols)
    }

    fun recordEmoji(context: Context, item: String) {
        if (item.isEmpty()) return
        ensureLoaded(context)
        push(emojis, item)
        save(context, KEY_RECENT_EMOJIS, emojis)
    }

    fun recordSymbol(context: Context, item: String) {
        if (item.isEmpty()) return
        ensureLoaded(context)
        push(symbols, item)
        save(context, KEY_RECENT_SYMBOLS, symbols)
    }

    private fun loadList(raw: String?, target: MutableList<String>) {
        if (raw.isNullOrEmpty()) return
        target.clear()
        raw.split(SEPARATOR).asSequence().filter { it.isNotEmpty() }.take(MAX_ITEMS).forEach { target.add(it) }
    }

    private fun push(target: MutableList<String>, item: String) {
        target.remove(item)
        target.add(0, item)
        while (target.size > MAX_ITEMS) target.removeAt(target.lastIndex)
    }

    private fun save(context: Context, key: String, items: List<String>) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(key, items.joinToString(SEPARATOR)).apply()
    }
}
