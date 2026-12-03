package com.happypuppy.otiyotrain.sim

/** [hebrew] is in logical (reading) order; [id] names the picture asset. */
data class Word(val id: String, val hebrew: String)

object WordCatalog {
    val words: List<Word> = listOf(
        // 2 letters (12)
        Word("fish", "דג"), Word("bear", "דב"), Word("goat", "עז"), Word("tree", "עץ"),
        Word("heart", "לב"), Word("mountain", "הר"), Word("hand", "יד"), Word("tooth", "שן"),
        Word("fire", "אש"), Word("turtle", "צב"), Word("sea", "ים"), Word("nose", "אף"),
        // 3 letters (23)
        Word("dog", "כלב"), Word("house", "בית"), Word("flower", "פרח"), Word("moon", "ירח"),
        Word("sun", "שמש"), Word("milk", "חלב"), Word("bread", "לחם"), Word("elephant", "פיל"),
        Word("monkey", "קוף"), Word("horse", "סוס"), Word("carrot", "גזר"), Word("strawberry", "תות"),
        Word("cloud", "ענן"), Word("crown", "כתר"), Word("cow", "פרה"), Word("camel", "גמל"),
        Word("wolf", "זאב"), Word("snake", "נחש"), Word("juice", "מיץ"), Word("rocket", "טיל"),
        Word("rain", "גשם"), Word("book", "ספר"), Word("rainbow", "קשת"),
        // 4 letters (23)
        Word("cat", "חתול"), Word("rabbit", "ארנב"), Word("apple", "תפוח"), Word("lion", "אריה"),
        Word("banana", "בננה"), Word("star", "כוכב"), Word("butterfly", "פרפר"), Word("cake", "עוגה"),
        Word("fox", "שועל"), Word("shark", "כריש"), Word("zebra", "זברה"), Word("mouse", "עכבר"),
        Word("egg", "ביצה"), Word("pizza", "פיצה"), Word("sandwich", "כריך"), Word("smile", "חיוך"),
        Word("plane", "מטוס"), Word("train", "רכבת"), Word("ball", "כדור"), Word("balloon", "בלון"),
        Word("key", "מפתח"), Word("gift", "מתנה"), Word("hat", "כובע"),
        // 5 letters (17)
        Word("frog", "צפרדע"), Word("duck", "ברווז"), Word("icecream", "גלידה"), Word("spider", "עכביש"),
        Word("bee", "דבורה"), Word("owl", "ינשוף"), Word("bird", "ציפור"), Word("chick", "אפרוח"),
        Word("lemon", "לימון"), Word("cheese", "גבינה"), Word("watermelon", "אבטיח"), Word("grapes", "ענבים"),
        Word("bell", "פעמון"), Word("shirt", "חולצה"), Word("guitar", "גיטרה"), Word("robot", "רובוט"),
        Word("cactus", "קקטוס"),
    )
}

/** Metadata for one Hebrew letter shown on the learning screen. */
data class LetterInfo(
    val char: Char,
    val name: String,
    val sound: String,
    val hebrewName: String,
    val isFinal: Boolean = false,
)

object Alefbet {
    const val LETTERS = "אבגדהוזחטיכךלמםנןסעפףצץקרשת"

    val info: List<LetterInfo> = listOf(
        LetterInfo('א', "Alef", "silent (ah)", "אלף"),
        LetterInfo('ב', "Bet / Vet", "b / v", "בית"),
        LetterInfo('ג', "Gimel", "g (as in go)", "גימל"),
        LetterInfo('ד', "Dalet", "d", "דלת"),
        LetterInfo('ה', "He", "h", "הא"),
        LetterInfo('ו', "Vav", "v / o / oo", "וו"),
        LetterInfo('ז', "Zayin", "z", "זין"),
        LetterInfo('ח', "Chet", "ch (as in Bach)", "חית"),
        LetterInfo('ט', "Tet", "t", "טית"),
        LetterInfo('י', "Yod", "y / ee", "יוד"),
        LetterInfo('כ', "Kaf / Khaf", "k / kh", "כף"),
        LetterInfo('ך', "Final Khaf", "kh (end of word)", "כף סופית", isFinal = true),
        LetterInfo('ל', "Lamed", "l", "למד"),
        LetterInfo('מ', "Mem", "m", "מם"),
        LetterInfo('ם', "Final Mem", "m (end of word)", "מם סופית", isFinal = true),
        LetterInfo('נ', "Nun", "n", "נון"),
        LetterInfo('ן', "Final Nun", "n (end of word)", "נון סופית", isFinal = true),
        LetterInfo('ס', "Samekh", "s", "סמך"),
        LetterInfo('ע', "Ayin", "silent (ah)", "עין"),
        LetterInfo('פ', "Pe / Fe", "p / f", "פא"),
        LetterInfo('ף', "Final Fe", "f (end of word)", "פא סופית", isFinal = true),
        LetterInfo('צ', "Tsadi", "ts (as in cats)", "צדי"),
        LetterInfo('ץ', "Final Tsadi", "ts (end of word)", "צדי סופית", isFinal = true),
        LetterInfo('ק', "Kof", "k", "קוף"),
        LetterInfo('ר', "Resh", "r", "ריש"),
        LetterInfo('ש', "Shin / Sin", "sh / s", "שין"),
        LetterInfo('ת', "Tav", "t", "תו"),
    )

    private val finalPairs = listOf('כ' to 'ך', 'מ' to 'ם', 'נ' to 'ן', 'פ' to 'ף', 'צ' to 'ץ')

    private val lookalikeGroups = listOf("בכ", "דרךכ", "החת", "וזין", "גנ", "םס", "עצץ", "טמ", "פף")

    /** The other written form (regular or final) of [letter], if it has one. */
    fun otherForm(letter: Char): Char? = finalPairs.firstNotNullOfOrNull { (regular, final) ->
        when (letter) {
            regular -> final
            final -> regular
            else -> null
        }
    }

    fun lookalikes(letter: Char): Set<Char> =
        lookalikeGroups.filter { letter in it }.flatMap { it.toList() }.toSet() - letter

    /**
     * Left-to-right glyph order for a Hebrew-only string. libGDX has no bidi support, so this is
     * only valid for text made of Hebrew letters, spaces, and trailing punctuation (no digits).
     */
    fun visualOrder(hebrew: String): String = hebrew.reversed()
}

/** Bilingual praise text shown when a word or level is completed. */
data class Praise(val english: String, val hebrew: String) {
    companion object {
        const val LEVEL_COMPLETE_HEBREW = "שלב הושלם!"

        fun forStars(stars: Int): Praise = when (stars) {
            3 -> Praise("Perfect!", "מושלם!")
            2 -> Praise("Great job!", "כל הכבוד!")
            else -> Praise("You did it!", "הצלחת!")
        }
    }
}
