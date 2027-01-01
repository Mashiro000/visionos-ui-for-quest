package dev.questui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal enum class QuestEmojiCategory(
    val titleRes: Int,
    val emojis: List<String>,
) {
    RECENT(R.string.quest_emoji_cat_recent, emptyList()),
    KAOMOJI(R.string.quest_emoji_cat_kaomoji, emptyList()),
    SMILEYS(
        R.string.quest_emoji_cat_smileys,
        listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣", "😊", "😇",
            "🙂", "🙃", "😉", "😌", "😍", "🥰", "😘", "😗", "😙", "😚",
            "😋", "😛", "😝", "😜", "🤪", "🤨", "🧐", "🤓", "😎", "🤩",
            "🥳", "😏", "😒", "😞", "😔", "😟", "😕", "🙁", "☹️", "😣",
            "😖", "😫", "😩", "🥺", "😢", "😭", "😤", "😠", "😡", "🤬",
            "🤯", "😳", "🥵", "🥶", "😱", "😨", "😰", "😥", "😓", "🤗",
            "🤔", "🤭", "🤫", "🤥", "😶", "😐", "😑", "😬", "🙄", "😯",
            "😦", "😧", "😮", "😲", "🥱", "😴", "🤤", "😪", "😵", "🤐",
            "🥴", "🤢", "🤮", "🤧", "😷", "🤒", "🤕", "🤑", "🤠", "😈",
            "👻", "💀", "👽", "🤖", "💩", "👋", "🤚", "🖐️", "✋", "👌",
            "✌️", "🤞", "🤟", "🤘", "🤙", "👈", "👉", "👆", "👇", "👍",
            "👎", "✊", "👊", "👏", "🙌", "🫶", "🤝", "🙏", "💪", "🧠",
        ),
    ),
    ANIMALS(
        R.string.quest_emoji_cat_animals,
        listOf(
            "🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼", "🐨", "🐯",
            "🦁", "🐮", "🐷", "🐸", "🐵", "🙈", "🙉", "🙊", "🐔", "🐧",
            "🐦", "🐤", "🦆", "🦅", "🦉", "🦇", "🐺", "🐗", "🐴", "🦄",
            "🐝", "🐛", "🦋", "🐌", "🐞", "🐜", "🐢", "🐍", "🦎", "🦖",
            "🐙", "🦑", "🦐", "🦀", "🐡", "🐠", "🐟", "🐬", "🐳", "🐋",
            "🦈", "🐊", "🐘", "🦒", "🦓", "🦌", "🐕", "🐈", "🐓", "🦜",
            "🌵", "🎄", "🌲", "🌳", "🌴", "🌱", "🌿", "☘️", "🍀", "🍁",
            "🍂", "🍃", "🌺", "🌻", "🌹", "🌷", "🌼", "🌸", "💐", "🍄",
            "🌍", "🌕", "🌙", "⭐", "🌟", "✨", "⚡", "🔥", "🌈", "☀️",
            "☁️", "🌧️", "❄️", "💧", "🌊",
        ),
    ),
    FOOD(
        R.string.quest_emoji_cat_food,
        listOf(
            "🍏", "🍎", "🍐", "🍊", "🍋", "🍌", "🍉", "🍇", "🍓", "🫐",
            "🍈", "🍒", "🍑", "🥭", "🍍", "🥥", "🥝", "🍅", "🥑", "🥦",
            "🥬", "🥒", "🌶️", "🌽", "🥕", "🧄", "🧅", "🥔", "🍠", "🥐",
            "🍞", "🥖", "🧀", "🥚", "🍳", "🥞", "🧇", "🥓", "🥩", "🍗",
            "🍖", "🌭", "🍔", "🍟", "🍕", "🥪", "🌮", "🌯", "🥗", "🍝",
            "🍜", "🍲", "🍛", "🍣", "🍱", "🥟", "🍤", "🍙", "🍚", "🍘",
            "🍥", "🥠", "🍢", "🍡", "🍧", "🍨", "🍦", "🥧", "🧁", "🍰",
            "🎂", "🍮", "🍭", "🍬", "🍫", "🍿", "🍩", "🍪", "☕", "🍵",
            "🧋", "🥤", "🧃", "🥛", "🍺", "🍻", "🥂", "🍷", "🥃", "🍸",
        ),
    ),
    ACTIVITY(
        R.string.quest_emoji_cat_activity,
        listOf(
            "⚽", "🏀", "🏈", "⚾", "🥎", "🎾", "🏐", "🏉", "🥏", "🎱",
            "🏓", "🏸", "🏒", "🏑", "🥍", "🏏", "🥅", "⛳", "🏹", "🎣",
            "🥊", "🥋", "🎽", "🛹", "🛼", "🛷", "⛸️", "🎿", "⛷️", "🏂",
            "🏋️", "🤸", "🚴", "🏊", "🧗", "🧘", "🏆", "🥇", "🥈", "🥉",
            "🏅", "🎖️", "🎫", "🎟️", "🎭", "🎨", "🎬", "🎤", "🎧", "🎼",
            "🎹", "🥁", "🎷", "🎺", "🎸", "🎻", "🎲", "♟️", "🎯", "🎳",
            "🎮", "🕹️", "🧩", "🎰",
        ),
    ),
    TRAVEL(
        R.string.quest_emoji_cat_travel,
        listOf(
            "🚗", "🚕", "🚙", "🚌", "🚎", "🏎️", "🚓", "🚑", "🚒", "🚐",
            "🛻", "🚚", "🚛", "🚜", "🦽", "🦼", "🛴", "🚲", "🛵", "🏍️",
            "🛺", "🚨", "🚔", "🚍", "🚘", "🚖", "🚡", "🚠", "🚟", "🚃",
            "🚋", "🚞", "🚝", "🚄", "🚅", "🚈", "🚂", "🚆", "🚇", "🚊",
            "🚉", "✈️", "🛫", "🛬", "🛩️", "🚀", "🛸", "🚁", "🛶", "⛵",
            "🚤", "🛥️", "🛳️", "⛴️", "🚢", "⚓", "⛽", "🚧", "🚦", "🚥",
            "🗺️", "🗿", "🗽", "🗼", "🏰", "🏯", "🏟️", "🎡", "🎢", "🎠",
            "⛲", "⛱️", "🏖️", "🏝️", "🏜️", "🌋", "⛰️", "🏔️", "🏕️", "🏠",
            "🏡", "🏢", "🏣", "🏥", "🏦", "🏨", "🏪", "🏫", "🏬", "🏭",
        ),
    ),
    OBJECTS(
        R.string.quest_emoji_cat_objects,
        listOf(
            "⌚", "📱", "💻", "⌨️", "🖥️", "🖨️", "🖱️", "🖲️", "💾", "💿",
            "📀", "📷", "📸", "📹", "🎥", "📞", "☎️", "📺", "📻", "🎙️",
            "⏰", "⏱️", "⏳", "📡", "🔋", "🔌", "💡", "🔦", "🕯️", "🧯",
            "💸", "💵", "💴", "💶", "💷", "💰", "💳", "💎", "⚖️", "🔧",
            "🔨", "🛠️", "⛏️", "🔩", "⚙️", "🧲", "🔫", "💣", "🔪", "⚔️",
            "🛡️", "💊", "🩹", "🩺", "🔬", "🔭", "🚪", "🛏️", "🛋️", "🪑",
            "🚿", "🛁", "🧴", "🧹", "🧺", "🧻", "🧼", "🧽", "🔑", "🗝️",
            "🔒", "🔓", "📦", "📫", "📝", "✏️", "✒️", "🖊️", "🖌️", "🖍️",
            "📅", "📆", "📋", "📁", "📂", "📰", "📓", "📖", "📚", "🔖",
            "🏷️", "📎", "📌", "📍", "✂️", "📏", "📐", "🗑️", "🎁", "🎈",
            "🎉", "🎊", "🎀", "🪞", "👓", "🕶️", "🥽",
        ),
    ),
    SYMBOLS(
        R.string.quest_emoji_cat_symbols,
        listOf(
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "🤎", "💔",
            "❣️", "💕", "💞", "💓", "💗", "💖", "💘", "💝", "💟", "☮️",
            "✝️", "☪️", "🕉️", "☸️", "✡️", "🔯", "🕎", "☯️", "☦️", "🛐",
            "⛎", "♈", "♉", "♊", "♋", "♌", "♍", "♎", "♏", "♐",
            "♑", "♒", "♓", "🆔", "⚛️", "☢️", "☣️", "📴", "📳", "🈶",
            "🈚", "🈸", "🈺", "🈷️", "✴️", "🆚", "💮", "🉐", "㊙️", "㊗️",
            "🈴", "🈵", "🈹", "🈲", "🅰️", "🅱️", "🆎", "🆑", "🅾️", "🆘",
            "❌", "⭕", "🛑", "⛔", "📛", "🚫", "💯", "💢", "♨️", "🚷",
            "🚯", "🚳", "🚱", "🔞", "📵", "🚭", "❗", "❕", "❓", "❔",
            "‼️", "⁉️", "🔅", "🔆", "〽️", "⚠️", "🚸", "🔱", "⚜️", "🔰",
            "♻️", "✅", "🈯", "💹", "❇️", "✳️", "❎", "🌐", "💠", "Ⓜ️",
            "🌀", "💤", "🏧", "🚾", "♿", "🅿️", "🛂", "🛃", "🛄", "🛅",
            "▶️", "⏩", "⏮️", "⏯️", "◀️", "⏪", "🔼", "🔽", "⏸️", "⏹️",
            "⏺️", "⏏️", "🎵", "🎶", "➕", "➖", "➗", "✖️", "♾️", "💲",
            "💱", "™️", "©️", "®️", "✔️", "☑️", "🔘", "🔴", "🟠", "🟡",
            "🟢", "🔵", "🟣", "⚫", "⚪", "🟤", "🔺", "🔻", "🔸", "🔹",
            "🔶", "🔷", "🔳", "🔲", "▪️", "▫️", "◾", "◽", "◼️", "◻️",
        ),
    ),
    FLAGS(
        R.string.quest_emoji_cat_flags,
        listOf(
            "🏁", "🚩", "🎌", "🏴", "🏳️", "🏳️‍🌈", "🏴‍☠️", "🇨🇳", "🇭🇰", "🇲🇴",
            "🇹🇼", "🇯🇵", "🇰🇷", "🇺🇸", "🇬🇧", "🇫🇷", "🇩🇪", "🇮🇹", "🇪🇸", "🇨🇦",
            "🇦🇺", "🇳🇿", "🇸🇬", "🇲🇾", "🇹🇭", "🇻🇳", "🇮🇳", "🇷🇺", "🇧🇷", "🇲🇽",
            "🇨🇭", "🇳🇱", "🇸🇪", "🇳🇴", "🇫🇮", "🇩🇰", "🇵🇱", "🇦🇹", "🇧🇪", "🇵🇹",
            "🇬🇷", "🇹🇷", "🇦🇪", "🇸🇦", "🇪🇬", "🇿🇦", "🇦🇷", "🇨🇱", "🇪🇺", "🇺🇳",
        ),
    ),
}

internal enum class QuestKaomojiCategory(
    val titleRes: Int,
    val items: List<String>,
) {
    BILIBILI(
        R.string.quest_kaomoji_cat_bilibili,
        listOf(
            "( ゜- ゜)つロ", "_(:з」∠)_", "（⌒▽⌒）", "（￣▽￣）", "⌓‿⌓", "(=・ω・=)",
            "(*°▽°*)八(*°▽°*)♪", "✿ヽ(°▽°)ノ✿", "(¦3【▓▓】", "눈_눈", "(ಡωಡ)", "_(≧∇≦」∠)_",
            "━━━∑(ﾟ□ﾟ*川━", "(｀・ω・´)", "(￣3￣)", "✧(≖ ◡ ≖✿)", "(･∀･)", "(〜￣△￣)〜",
            "→_→", "(°∀°)ﾉ", "╮(￣▽￣)╭", "( ´_ゝ｀)", "←_←", "(;¬_¬)",
            "(ﾟДﾟ≡ﾟдﾟ)!?", "( ´･･)ﾉ(._.`)", "Σ(ﾟдﾟ;)", "Σ( ￣□￣||)<", "(´；ω；`)", "（/TДT)/",
            "(^・ω・^)", "(｡･ω･｡)", "(●￣(ｴ)￣●)", "ε=ε=(ノ≧∇≦)ノ", "(´･_･`)", "(-_-#)",
            "（￣へ￣）", "(￣ε(#￣) Σ", "(╯°口°)╯(┴—┴", "ヽ(`Д´)ﾉ", "(\"▔□▔)/", "(º﹃º )",
            "(๑>؂<๑）", "｡ﾟ(ﾟ´Д｀)ﾟ｡", "(∂ω∂)", "(┯_┯)", "(・ω< )★", "( ๑ˊ•̥▵•)੭₎₎",
            "¥ㄟ(´･ᴗ･`)ノ¥", "Σ_(꒪ཀ꒪」∠)_", "٩(๛ ˘ ³˘)۶❤", "(๑‾᷅^‾᷅๑)",
        ),
    ),
    HAPPY(
        R.string.quest_kaomoji_cat_happy,
        listOf(
            "(^_^)", "(≧▽≦)", "(*^▽^*)", "(●'◡'●)", "ヽ(✿ﾟ▽ﾟ)ノ", "٩(ˊᗜˋ*)و",
            "ヾ(≧▽≦*)o", "(☆▽☆)", "(*´▽`*)", "(o゜▽゜)o☆", "(๑•̀ㅂ•́)و✧", "ヽ(^o^)丿",
            "(^▽^)", "(ﾉ◕ヮ◕)ﾉ*:･ﾟ✧", "(⌒‿⌒)", "o(*￣▽￣*)ブ", "(´▽`ʃ♡ƪ)", "(*￣︶￣)",
            "(^o^)/", "٩(๑˃̵ᴗ˂̵๑)۶", "(o^∀^o)", "ヽ(*・ω・)ﾉ", "(⌒ω⌒)", "(✧ω✧)",
            "(*≧ω≦*)", "ヽ(・∀・)ﾉ", "(✯◡✯)", "╰(▔∀▔)╯", "(´∀`)♡", "＼(＾▽＾)／",
            "(*^‿^*)", "(☆ω☆)", "(っ˘ω˘ς )", "(｡•̀ᴗ-)✧", "(o´▽`o)", "٩(◕‿◕｡)۶",
        ),
    ),
    CUTE(
        R.string.quest_kaomoji_cat_cute,
        listOf(
            "(｡･ω･｡)", "(◕‿◕✿)", "(づ｡◕‿‿◕｡)づ", "(ฅ´ω`ฅ)", "(◍•ᴗ•◍)", "OwO",
            "UwU", "(´･ω･`)", "(✿◡‿◡)", "(⁎⁍̴̛ᴗ⁍̴̛⁎)", "(つ✧ω✧)つ", "(=^･ω･^=)",
            "ʕ•ᴥ•ʔ", "(ᵔᴥᵔ)", "(๑˃̵ᴗ˂̵)و", "(*ฅ́˘ฅ̀*)♡", "(｡♥‿♥｡)", "ฅ^•ﻌ•^ฅ",
            "(๑╹ヮ╹๑)ﾉ", "(●´ω｀●)", "(・ω・)", "(｡•ㅅ•｡)♡", "(=^ ◡ ^=)", "(´,,•ω•,,)♡",
            "(✿◠‿◠)", "(◕ᴗ◕✿)", "(*^ω^*)", "(o･ω･o)", "(๑•́ ₃ •̀๑)", "(つ≧▽≦)つ",
            "ʕ •ᴥ•ʔ", "(ᵔ◡ᵔ)", "( ˘ ³˘)♥", "(｡･ω･｡)ﾉ♡", "(๑˃ᴗ˂)ﻭ", "(=^-ω-^=)",
        ),
    ),
    HELPLESS(
        R.string.quest_kaomoji_cat_helpless,
        listOf(
            "¯\\_(ツ)_/¯", "(¬_¬)", "(-_-;)", "(；′⌒`)", "(￣_￣|||)", "╮(╯▽╰)╭",
            "orz", "(-.-)", "(ー_ー)!!", "(눈_눈)", "(￣▽￣\")", "(´-ω-`)",
            "(・_・;)", "(;´д｀)", "┐(￣ヘ￣)┌", "(-_-メ)", "(-_-)zzz", "(。-`ω´-)",
            "(´_ゝ｀)", "╮(￣▽￣)╭", "(￣ω￣;)", "(；一_一)", "(¬､¬)", "(-_-|||)",
            "(￣～￣;)", "┐(︶▽︶)┌", "( ･_･)ﾉ", "(=_=)", "(._.)", "( ´-ω-` )",
            "(；￣Д￣)", "(￣▽￣*)ゞ", "(￣Д￣)ﾉ", "OTZ", "(；´∀｀)", "(~_~;)",
        ),
    ),
    SAD(
        R.string.quest_kaomoji_cat_sad,
        listOf(
            "(T_T)", "(；д；)", "QAQ", "(｡•́︿•̀｡)", "(つД`)", "(╥_╥)",
            "(っ °Д °;)っ", "(´;ω;`)", "(ToT)", "(ಥ﹏ಥ)", "(；へ：)", "(´；д；`)",
            "(｡ŏ_ŏ)", "(´･_･`)", "o(╥﹏╥)o", "(ノД`)・゜・。", "(っ˘̩╭╮˘̩)っ", "(;´༎ຶД༎ຶ`)",
            "｡ﾟ(ﾟ´Д｀)ﾟ｡", "(┯_┯)", "(´；ω；`)", "(｡•́_•̀｡)", "(´-﹏-`；)", "( p_q)",
            "( ; ω ; )", "(╥﹏╥)", "(个_个)", "(っ- ‸ – ς)", "(ノ_<。)", "(-̩̩̩-̩̩̩-̩̩̩-̩̩̩-̩̩̩___-̩̩̩-̩̩̩-̩̩̩-̩̩̩-̩̩̩)",
            "(；ω；)", "(´°̥̥̥̥̥̥̥̥ω°̥̥̥̥̥̥̥̥｀)", "(╯︵╰,)", "(>_<。)", "( ´•̥̥̥ω•̥̥̥` )", "(｡╯︵╰｡)",
        ),
    ),
    SURPRISED(
        R.string.quest_kaomoji_cat_surprised,
        listOf(
            "(⊙_⊙)", "(°ﾛ°٥)", "(ﾟДﾟ*)ﾉ", "∑(ﾟДﾟ)", "(O_O)", "Σ(°△°|||)",
            "(・o・)", "(°o°)", "w(ﾟДﾟ)w", "(⊙o⊙)", "Σ(っ °Д °;)っ", "(ﾟoﾟ;;",
            "ヽ(°〇°)ﾉ", "(ΩДΩ)", "(◎_◎;)", "(@_@)", "(°Д°)", "(゜-゜)",
            "(ﾟДﾟ≡ﾟдﾟ)!?", "Σ(ﾟдﾟ;)", "Σ( ￣□￣||)<", "(⊙_⊙;)", "(・◇・)", "∑(O_O;)",
            "(°ロ°)", "(o_O)", "(O_O;)", "(°□°;)", "Σ(°ロ°)", "w(°ｏ°)w",
            "(ﾟдﾟ)！", "(((;°▽°))", "(⊙x⊙;)", "(｡☉ ︵ ☉｡)", "(°◇°;)", "(・_・;)",
        ),
    ),
    ANGRY(
        R.string.quest_kaomoji_cat_angry,
        listOf(
            "(>_<)", "(╯°□°）╯︵ ┻━┻", "(╬▔皿▔)╯", "(｀ε´)", "(#`Д´)ﾉ", "(▼ヘ▼#)",
            "(`皿´)", "(ノ｀Д´)ノ", "(￣^￣)", "凸(｀0´)凸", "(；一_一)", "(╬☉д⊙)",
            "( ｀д´)", "(`へ´≠)", "(・`ω´・)", "ヽ(`Д´)ﾉ", "┻━┻ ︵ヽ(`Д´)ﾉ︵ ┻━┻", "(#｀皿´)",
            "(╬◣д◢)", "(ノ=_=)ノ┻━┻", "(-_-#)", "（￣へ￣）", "(╯°口°)╯(┴—┴", "┬—┬ノ( ' - 'ノ)",
            "(╬ಠ益ಠ)", "(҂` ﾛ ´)凸", "(ง •̀_•́)ง", "(`д´)", "(；｀Д´)", "o(>< )o",
            "(╬ Ò﹏Ó)", "(‡▼益▼)", "ヽ( `д´*)ノ", "(๑•̀д•́๑)", "(＃｀д´)ﾉ", "⊂彡☆))д´)",
        ),
    ),
    SHY(
        R.string.quest_kaomoji_cat_shy,
        listOf(
            "(*/ω＼*)", "(〃∀〃)", "(///▽///)", "(⁄ ⁄•⁄ω⁄•⁄ ⁄)", "(*ﾉωﾉ)", "(●´ω｀●)",
            "(*/▽＼*)", "(*∩_∩*)", "(〃ﾉωﾉ)", "(っω｀-。)", "(｡ﾉω＼｡)", "(´///ω///`)",
            "(*ﾟ∀ﾟ*)", "(灬ºωº灬)", "(〃'▽'〃)", "(*/。＼*)", "(*^▽^*)", "(//∇//)",
            "(つω`●)", "(*/∇＼*)", "(*´∀`*)", "(｡•́︿•̀｡)", "(〃ﾟ3ﾟ〃)", "(⁄ ⁄>⁄ ▽ ⁄<⁄ ⁄)",
            "(〃▽〃)", "(//▽//)", "(*ﾉ∀`*)", "(๑•́ ₃ •̀๑)", "(*/Д＼*)", "(*/ω＼)",
        ),
    ),
    ACTION(
        R.string.quest_kaomoji_cat_action,
        listOf(
            "(ノ°▽°)ノ", "∠( ᐛ 」∠)＿", "( •̀ ω •́ )✧", "(づ￣ ³￣)づ", "ヽ(･ω･´ﾒ)", "┏(＾0＾)┛",
            "╰(*°▽°*)╯", "ヾ(•ω•`)o", "(☞ﾟヮﾟ)☞", "☜(ﾟヮﾟ☜)", "(ง •̀_•́)ง", "ε=ε=ε=┏(゜ロ゜;)┛",
            "~(˘▾˘~)", "(~˘▾˘)~", "ヾ(￣▽￣)Bye~Bye~", "(/≧▽≦)/", "┗|｀O′|┛", "( ^_^)／",
            "_(:3 」∠)_", "ε=ε=ε=┌(;￣◇￣)┘", "( ～'ω')～", "(〜￣△￣)〜", "(°∀°)ﾉ", "(ゝ∀・)b",
            "( ゜- ゜)つロ 干杯~", "[]~(￣▽￣)~*", "( ´_ゝ｀)旦", "(¦3[▓▓]", "ヽ(○´∀`)ﾉ♪", "٩( ᐛ )و",
            "ヾ(ﾟ∀ﾟゞ)", "(づ｡◕‿‿◕｡)づ", "＼(￣▽￣)／", "(๑•̀ㅂ•́)و✧", "✧*｡٩(ˊᗜˋ*)و✧*｡", "ヽ(✿ﾟ▽ﾟ)ノ",
        ),
    ),
}

@Composable
internal fun QuestEmojiPanel(
    ratio: Float,
    verticalRatio: Float,
    returnText: String,
    returnLabel: String,
    deleteLabel: String,
    onInsertEmoji: (String) -> Unit,
    onDelete: () -> Unit,
    onReturnLetters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { QuestImeRecents.ensureLoaded(context) }

    var selectedCategory by rememberSaveable { mutableStateOf(QuestEmojiCategory.SMILEYS) }
    var selectedKaomojiCategory by rememberSaveable { mutableStateOf(QuestKaomojiCategory.BILIBILI) }
    val gridState = rememberLazyGridState()

    LaunchedEffect(selectedCategory, selectedKaomojiCategory) {
        gridState.scrollToItem(0)
    }

    val scale = minOf(ratio, verticalRatio)
    val isKaomoji = selectedCategory == QuestEmojiCategory.KAOMOJI

    val displayedItems = remember(
        selectedCategory,
        selectedKaomojiCategory,
        QuestImeRecents.emojis.toList(),
    ) {
        when (selectedCategory) {
            QuestEmojiCategory.RECENT -> QuestImeRecents.emojis.toList()
            QuestEmojiCategory.KAOMOJI -> selectedKaomojiCategory.items
            else -> selectedCategory.emojis
        }
    }

    Column(
        modifier
            .fillMaxWidth()
            .padding(top = 8.dp * verticalRatio, bottom = 8.dp * verticalRatio),
    ) {
        if (isKaomoji) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(28.dp * verticalRatio)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp * ratio),
                horizontalArrangement = Arrangement.spacedBy(6.dp * ratio),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QuestKaomojiCategory.entries.forEach { subCat ->
                    KaomojiSubCategoryTab(
                        label = stringResource(subCat.titleRes),
                        selected = selectedKaomojiCategory == subCat,
                        ratio = ratio,
                        verticalRatio = verticalRatio,
                        onClick = { selectedKaomojiCategory = subCat },
                    )
                }
            }
        } else {
            Text(
                text = stringResource(selectedCategory.titleRes),
                color = Color(0xEBFFFFFF),
                fontSize = (13.5f * scale).sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 20.dp * ratio, vertical = 2.dp * verticalRatio),
            )
        }
        Spacer(Modifier.height(6.dp * verticalRatio))
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            if (displayedItems.isEmpty()) {
                Text(
                    text = stringResource(R.string.quest_panel_recent_empty),
                    color = Color(0x8CFFFFFF),
                    fontSize = (13f * scale).sp,
                )
            } else if (isKaomoji) {
                KaomojiRows(
                    items = displayedItems,
                    ratio = ratio,
                    verticalRatio = verticalRatio,
                    onClick = { kaomoji ->
                        QuestImeRecents.recordEmoji(context, kaomoji)
                        onInsertEmoji(kaomoji)
                    },
                )
            } else {
                LazyHorizontalGrid(
                    rows = GridCells.Fixed(3),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp * ratio),
                    horizontalArrangement = Arrangement.spacedBy(4.dp * ratio),
                    verticalArrangement = Arrangement.spacedBy(4.dp * verticalRatio),
                ) {
                    items(displayedItems) { item ->
                        EmojiGridCell(
                            item = item,
                            ratio = ratio,
                            scale = scale,
                            onClick = {
                                QuestImeRecents.recordEmoji(context, item)
                                onInsertEmoji(item)
                            },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp * verticalRatio))
        Row(
            Modifier
                .fillMaxWidth()
                .height(38.dp * verticalRatio)
                .padding(horizontal = 16.dp * ratio),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            PanelReturnButton(
                text = returnText,
                label = returnLabel,
                ratio = ratio,
                verticalRatio = verticalRatio,
                onClick = onReturnLetters,
            )
            Row(
                Modifier.weight(1f).padding(horizontal = 4.dp * ratio),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QuestEmojiCategory.entries.forEach { category ->
                    EmojiCategoryTab(
                        category = category,
                        selected = selectedCategory == category,
                        ratio = ratio,
                        verticalRatio = verticalRatio,
                        onClick = { selectedCategory = category },
                    )
                }
            }
            PanelDeleteButton(
                label = deleteLabel,
                ratio = ratio,
                verticalRatio = verticalRatio,
                onDelete = onDelete,
            )
        }
    }
}

@Composable
private fun KaomojiSubCategoryTab(
    label: String,
    selected: Boolean,
    ratio: Float,
    verticalRatio: Float,
    onClick: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val hovered by interactions.collectIsHoveredAsState()
    val fill = when {
        pressed -> Color(0x45FFFFFF)
        selected -> Color(0x33FFFFFF)
        hovered -> Color(0x1EFFFFFF)
        else -> Color.Transparent
    }
    val scale = minOf(ratio, verticalRatio)
    Box(
        Modifier
            .fillMaxHeight()
            .clip(CircleShape)
            .background(fill)
            .questKeyGesture(
                interactionSource = interactions,
                enabled = true,
                label = label,
                allowScroll = true,
                onClick = onClick,
            )
            .semantics { if (selected) this.selected = true }
            .padding(horizontal = 11.dp * ratio),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else Color(0xB8FFFFFF),
            fontSize = (12.5f * scale).sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
        )
    }
}

@Composable
private fun KaomojiRows(
    items: List<String>,
    ratio: Float,
    verticalRatio: Float,
    onClick: (String) -> Unit,
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(items) { scrollState.scrollTo(0) }
    val rows = remember(items) {
        val rowCount = 3
        List(rowCount) { rowIndex ->
            items.filterIndexed { index, _ -> index % rowCount == rowIndex }
        }
    }
    val scale = minOf(ratio, verticalRatio)
    Box(
        Modifier
            .fillMaxSize()
            .horizontalScroll(scrollState)
            .padding(horizontal = 18.dp * ratio),
    ) {
        Column(
            Modifier.fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp * verticalRatio),
        ) {
            rows.forEach { rowItems ->
                Row(
                    Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp * ratio),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    rowItems.forEach { kaomoji ->
                        KaomojiChip(
                            text = kaomoji,
                            ratio = ratio,
                            scale = scale,
                            onClick = { onClick(kaomoji) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KaomojiChip(
    text: String,
    ratio: Float,
    scale: Float,
    onClick: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val hovered by interactions.collectIsHoveredAsState()
    val fill = when {
        pressed -> Color(0x52FFFFFF)
        hovered -> Color(0x2EFFFFFF)
        else -> Color(0x1CFFFFFF)
    }
    Box(
        Modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp * scale))
            .background(fill)
            .questKeyGesture(
                interactionSource = interactions,
                enabled = true,
                label = text,
                allowScroll = true,
                onClick = onClick,
            )
            .visionSpecularBorder(12.dp * scale, interactions)
            .padding(horizontal = 12.dp * ratio),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = (13.5f * scale).sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun EmojiGridCell(
    item: String,
    ratio: Float,
    scale: Float,
    onClick: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val hovered by interactions.collectIsHoveredAsState()
    val fill = when {
        pressed -> Color(0x45FFFFFF)
        hovered -> Color(0x24FFFFFF)
        else -> Color.Transparent
    }
    val isWideText = item.length > 2 && item.any { it.code in 0x20..0x7E }
    val cellWidth = if (isWideText) 88.dp * ratio else 48.dp * ratio
    Box(
        Modifier
            .width(cellWidth)
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp * scale))
            .background(fill)
            .questKeyGesture(
                interactionSource = interactions,
                enabled = true,
                label = item,
                allowScroll = true,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = item,
            color = Color.White,
            fontSize = ((if (isWideText) 12.5f else 24f) * scale).sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
private fun EmojiCategoryTab(
    category: QuestEmojiCategory,
    selected: Boolean,
    ratio: Float,
    verticalRatio: Float,
    onClick: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val hovered by interactions.collectIsHoveredAsState()
    val fill = when {
        pressed -> Color(0x45FFFFFF)
        selected -> Color(0x33FFFFFF)
        hovered -> Color(0x1EFFFFFF)
        else -> Color.Transparent
    }
    val scale = minOf(ratio, verticalRatio)
    val tabSize = 32.dp * scale
    val iconSize = 16.dp * scale
    val label = stringResource(category.titleRes)
    Box(
        Modifier
            .size(tabSize)
            .clip(CircleShape)
            .background(fill)
            .questKeyGesture(
                interactionSource = interactions,
                enabled = true,
                label = label,
                onClick = onClick,
            )
            .semantics { if (selected) this.selected = true },
        contentAlignment = Alignment.Center,
    ) {
        val tint = if (selected) Color.White else Color(0xB8FFFFFF)
        when (category) {
            QuestEmojiCategory.RECENT -> PanelClockGlyph(tint, iconSize)
            QuestEmojiCategory.KAOMOJI -> Text(
                text = "^_^",
                color = tint,
                fontSize = (9.5f * scale).sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            QuestEmojiCategory.SMILEYS -> SmileyGlyph(tint, iconSize)
            QuestEmojiCategory.ANIMALS -> BearGlyph(tint, iconSize)
            QuestEmojiCategory.FOOD -> FoodGlyph(tint, iconSize)
            QuestEmojiCategory.ACTIVITY -> BallGlyph(tint, iconSize)
            QuestEmojiCategory.TRAVEL -> TravelGlyph(tint, iconSize)
            QuestEmojiCategory.OBJECTS -> BulbGlyph(tint, iconSize)
            QuestEmojiCategory.SYMBOLS -> Text(
                text = "〒♪\n&%",
                color = tint,
                fontSize = (7.2f * scale).sp,
                lineHeight = (7.8f * scale).sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            QuestEmojiCategory.FLAGS -> FlagGlyph(tint, iconSize)
        }
    }
}

@Composable
private fun SmileyGlyph(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = 1.4.dp.toPx()
        val r = this.size.minDimension * 0.42f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        drawCircle(tint, radius = r, center = c, style = Stroke(width = w))
        drawCircle(tint, radius = r * 0.14f, center = Offset(c.x - r * 0.34f, c.y - r * 0.16f))
        drawCircle(tint, radius = r * 0.14f, center = Offset(c.x + r * 0.34f, c.y - r * 0.16f))
        drawArc(
            color = tint,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(c.x - r * 0.48f, c.y - r * 0.32f),
            size = Size(r * 0.96f, r * 0.84f),
            style = Stroke(width = w, cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun BearGlyph(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = 1.4.dp.toPx()
        val cx = this.size.width / 2f
        val cy = this.size.height * 0.56f
        val r = this.size.minDimension * 0.34f
        drawCircle(tint, radius = r * 0.42f, center = Offset(cx - r * 0.78f, cy - r * 0.72f), style = Stroke(width = w))
        drawCircle(tint, radius = r * 0.42f, center = Offset(cx + r * 0.78f, cy - r * 0.72f), style = Stroke(width = w))
        drawCircle(tint, radius = r, center = Offset(cx, cy), style = Stroke(width = w))
        drawCircle(tint, radius = r * 0.14f, center = Offset(cx - r * 0.34f, cy - r * 0.10f))
        drawCircle(tint, radius = r * 0.14f, center = Offset(cx + r * 0.34f, cy - r * 0.10f))
        drawCircle(tint, radius = r * 0.16f, center = Offset(cx, cy + r * 0.22f))
    }
}

@Composable
private fun FoodGlyph(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = 1.4.dp.toPx()
        val left = this.size.width * 0.14f
        val right = this.size.width * 0.86f
        val midY = this.size.height * 0.54f
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(left, this.size.height * 0.20f),
            size = Size(right - left, this.size.height * 0.56f),
            style = Stroke(width = w, cap = StrokeCap.Round),
        )
        drawLine(tint, Offset(left, midY), Offset(right, midY), strokeWidth = w, cap = StrokeCap.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(left + 1.dp.toPx(), midY + 2.2.dp.toPx()),
            size = Size(right - left - 2.dp.toPx(), this.size.height * 0.20f),
            cornerRadius = CornerRadius(2.dp.toPx()),
            style = Stroke(width = w),
        )
    }
}

@Composable
private fun BallGlyph(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = 1.4.dp.toPx()
        val r = this.size.minDimension * 0.42f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        drawCircle(tint, radius = r, center = c, style = Stroke(width = w))
        drawCircle(tint, radius = r * 0.26f, center = c, style = Stroke(width = w))
        drawLine(tint, Offset(c.x, c.y - r * 0.26f), Offset(c.x, c.y - r), strokeWidth = w)
        drawLine(tint, Offset(c.x - r * 0.24f, c.y + r * 0.14f), Offset(c.x - r * 0.86f, c.y + r * 0.48f), strokeWidth = w)
        drawLine(tint, Offset(c.x + r * 0.24f, c.y + r * 0.14f), Offset(c.x + r * 0.86f, c.y + r * 0.48f), strokeWidth = w)
    }
}

@Composable
private fun TravelGlyph(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = 1.4.dp.toPx()
        val sw = this.size.width
        val sh = this.size.height
        // Simple car outline
        drawRoundRect(
            color = tint,
            topLeft = Offset(sw * 0.12f, sh * 0.44f),
            size = Size(sw * 0.76f, sh * 0.30f),
            cornerRadius = CornerRadius(2.5.dp.toPx()),
            style = Stroke(width = w),
        )
        val roof = Path().apply {
            moveTo(sw * 0.24f, sh * 0.44f)
            lineTo(sw * 0.34f, sh * 0.22f)
            lineTo(sw * 0.66f, sh * 0.22f)
            lineTo(sw * 0.76f, sh * 0.44f)
        }
        drawPath(roof, tint, style = Stroke(width = w, join = StrokeJoin.Round))
        drawCircle(tint, radius = sw * 0.08f, center = Offset(sw * 0.28f, sh * 0.78f))
        drawCircle(tint, radius = sw * 0.08f, center = Offset(sw * 0.72f, sh * 0.78f))
    }
}

@Composable
private fun BulbGlyph(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = 1.4.dp.toPx()
        val cx = this.size.width / 2f
        val r = this.size.minDimension * 0.30f
        drawCircle(tint, radius = r, center = Offset(cx, this.size.height * 0.38f), style = Stroke(width = w))
        drawLine(
            tint,
            Offset(cx - r * 0.55f, this.size.height * 0.76f),
            Offset(cx + r * 0.55f, this.size.height * 0.76f),
            strokeWidth = w,
            cap = StrokeCap.Round,
        )
        drawLine(
            tint,
            Offset(cx - r * 0.38f, this.size.height * 0.88f),
            Offset(cx + r * 0.38f, this.size.height * 0.88f),
            strokeWidth = w,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun FlagGlyph(tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = 1.4.dp.toPx()
        val sw = this.size.width
        val sh = this.size.height
        drawLine(tint, Offset(sw * 0.26f, sh * 0.16f), Offset(sw * 0.26f, sh * 0.86f), strokeWidth = w, cap = StrokeCap.Round)
        val banner = Path().apply {
            moveTo(sw * 0.26f, sh * 0.18f)
            lineTo(sw * 0.80f, sh * 0.18f)
            lineTo(sw * 0.68f, sh * 0.38f)
            lineTo(sw * 0.80f, sh * 0.56f)
            lineTo(sw * 0.26f, sh * 0.56f)
        }
        drawPath(banner, tint, style = Stroke(width = w, join = StrokeJoin.Round))
    }
}
