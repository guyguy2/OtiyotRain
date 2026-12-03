package com.happypuppy.otiyotrain.sim

/** [hebrew] is in logical (reading) order; [id] names the picture asset. */
data class Word(val id: String, val hebrew: String)

object WordCatalog {
    val words: List<Word> = listOf(
        Word("fish", "דג"), Word("bear", "דב"), Word("goat", "עז"), Word("tree", "עץ"),
        Word("heart", "לב"), Word("mountain", "הר"), Word("hand", "יד"), Word("tooth", "שן"),
        Word("fire", "אש"),
        Word("dog", "כלב"), Word("house", "בית"), Word("flower", "פרח"), Word("moon", "ירח"),
        Word("sun", "שמש"), Word("milk", "חלב"), Word("bread", "לחם"), Word("elephant", "פיל"),
        Word("monkey", "קוף"), Word("horse", "סוס"), Word("carrot", "גזר"), Word("strawberry", "תות"),
        Word("cloud", "ענן"), Word("crown", "כתר"),
        Word("cat", "חתול"), Word("rabbit", "ארנב"), Word("apple", "תפוח"), Word("lion", "אריה"),
        Word("banana", "בננה"), Word("star", "כוכב"), Word("butterfly", "פרפר"), Word("cake", "עוגה"),
        Word("frog", "צפרדע"), Word("duck", "ברווז"), Word("icecream", "גלידה"), Word("spider", "עכביש"),
    )
}

object Alefbet {
    const val LETTERS = "אבגדהוזחטיכךלמםנןסעפףצץקרשת"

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
     * only valid for text made of Hebrew letters and spaces.
     */
    fun visualOrder(hebrew: String): String = hebrew.reversed()
}
