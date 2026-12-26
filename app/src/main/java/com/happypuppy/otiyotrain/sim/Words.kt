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

/**
 * Metadata for one Hebrew letter shown on the learning screen.
 * [hebrewName] is passed to `he-IL` TTS and uses nikkud plus phonetic Hebrew spellings
 * to avoid homograph mispronunciations (for example, `אלף` -> elef, `בית` -> bayit,
 * `דלת` -> delet, `למד` -> lamad, `סמך` -> samakh).
 */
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
        LetterInfo('א', "Alef", "silent (ah)", "אָלֶף"),
        LetterInfo('ב', "Bet / Vet", "b / v", "בֵּט"),
        LetterInfo('ג', "Gimel", "g (as in go)", "גִּימֶל"),
        LetterInfo('ד', "Dalet", "d", "דָּאלֶת"),
        LetterInfo('ה', "He", "h", "הֵיי"),
        LetterInfo('ו', "Vav", "v / o / oo", "וָו"),
        LetterInfo('ז', "Zayin", "z", "זַיִן"),
        LetterInfo('ח', "Chet", "ch (as in Bach)", "חֵת"),
        LetterInfo('ט', "Tet", "t", "טֵת"),
        LetterInfo('י', "Yod", "y / ee", "יוֹד"),
        LetterInfo('כ', "Kaf / Khaf", "k / kh", "כַּף"),
        LetterInfo('ך', "Final Khaf", "kh (end of word)", "כַף סוֹפִית", isFinal = true),
        LetterInfo('ל', "Lamed", "l", "לָמֶד"),
        LetterInfo('מ', "Mem", "m", "מֵם"),
        LetterInfo('ם', "Final Mem", "m (end of word)", "מֵם סוֹפִית", isFinal = true),
        LetterInfo('נ', "Nun", "n", "נוּן"),
        LetterInfo('ן', "Final Nun", "n (end of word)", "נוּן סוֹפִית", isFinal = true),
        LetterInfo('ס', "Samekh", "s", "סָאמֶךְ"),
        LetterInfo('ע', "Ayin", "silent (ah)", "עַיִן"),
        LetterInfo('פ', "Pe / Fe", "p / f", "פֵּיי"),
        LetterInfo('ף', "Final Fe", "f (end of word)", "פֵיי סוֹפִית", isFinal = true),
        LetterInfo('צ', "Tsadi", "ts (as in cats)", "צָאדִי"),
        LetterInfo('ץ', "Final Tsadi", "ts (end of word)", "צָאדִי סוֹפִית", isFinal = true),
        LetterInfo('ק', "Kof", "k", "קוֹף"),
        LetterInfo('ר', "Resh", "r", "רֵיישׁ"),
        LetterInfo('ש', "Shin / Sin", "sh / s", "שִׁין"),
        LetterInfo('ת', "Tav", "t", "תָּו"),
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

        private val THREE_STARS = Praise("Perfect!", "מושלם!")
        private val TWO_STARS = Praise("Great job!", "כל הכבוד!")
        private val ONE_STAR = Praise("You did it!", "הצלחת!")

        fun forStars(stars: Int): Praise = when (stars) {
            3 -> THREE_STARS
            2 -> TWO_STARS
            else -> ONE_STAR
        }
    }
}
