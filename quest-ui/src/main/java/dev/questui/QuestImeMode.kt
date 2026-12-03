package dev.questui

internal enum class QuestImeMode(val schema: String?, val title: Int) {
    ENGLISH(null, R.string.quest_ime_english),
    ICE_PINYIN("quest_pinyin", R.string.quest_ime_ice_pinyin),
    BOPOMOFO("bopomofo", R.string.quest_ime_bopomofo),
    LUNA_PINYIN("luna_pinyin", R.string.quest_ime_luna_pinyin),
    TERRA_PINYIN("terra_pinyin_12345", R.string.quest_ime_terra_pinyin),
    CANGJIE("cangjie5", R.string.quest_ime_cangjie),
    QUICK("quick5", R.string.quest_ime_quick),
    STROKE("stroke", R.string.quest_ime_stroke),
    DOUBLE_PINYIN("double_pinyin", R.string.quest_ime_double),
    DOUBLE_FLYPY("double_pinyin_flypy", R.string.quest_ime_flypy),
    DOUBLE_ABC("double_pinyin_abc", R.string.quest_ime_double_abc),
    DOUBLE_MSPY("double_pinyin_mspy", R.string.quest_ime_double_mspy),
    DOUBLE_PYJJ("double_pinyin_pyjj", R.string.quest_ime_double_pyjj),
    DOUBLE_ST("double_pinyin_st", R.string.quest_ime_double_st),
    WUBI("wubi86", R.string.quest_ime_wubi),
}

// Standard Taiwan (Daqian) key map from Rime's bopomofo scheme.
private const val bopomofoKeys = "1qaz2wsxedcrfv5tgbyhnujm8ik,9ol.0p;/- 6347"
private const val bopomofoGlyphs = "ㄅㄆㄇㄈㄉㄊㄋㄌㄍㄎㄏㄐㄑㄒㄓㄔㄕㄖㄗㄘㄙㄧㄨㄩㄚㄛㄜㄝㄞㄟㄠㄡㄢㄣㄤㄥㄦˉˊˇˋ˙"

internal fun bopomofoGlyph(key: Char): Char =
    bopomofoGlyphs.getOrNull(bopomofoKeys.indexOf(key)) ?: key

internal fun bopomofoKey(glyph: Char): Char? =
    bopomofoKeys.getOrNull(bopomofoGlyphs.indexOf(glyph))
