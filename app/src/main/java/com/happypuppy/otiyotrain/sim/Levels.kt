package com.happypuppy.otiyotrain.sim

data class LevelConfig(
    val level: Int,
    val wordLengths: IntRange,
    /** World units per second. */
    val fallSpeed: Float,
    val maxBubbles: Int,
    val distractorCount: Int,
    val useLookalikes: Boolean,
)

object Levels {
    const val WORDS_PER_LEVEL = 5
    const val SELECTABLE_COUNT = 5

    fun config(level: Int): LevelConfig {
        val n = level.coerceAtLeast(1)
        return LevelConfig(
            level = n,
            wordLengths = when (n) {
                1 -> 2..2
                2 -> 3..3
                3 -> 3..4
                4 -> 4..4
                else -> 4..5
            },
            fallSpeed = minOf(75f + 16f * (n - 1), 160f),
            maxBubbles = minOf(4 + n / 2, 6),
            distractorCount = minOf(1 + n, 6),
            useLookalikes = n >= 4,
        )
    }

    fun description(level: Int): String = when (level.coerceAtLeast(1)) {
        1 -> "2 letters, slow"
        2 -> "3 letters, gentle"
        3 -> "3-4 letters, medium"
        4 -> "4 letters, fast"
        else -> "4-5 letters, faster"
    }
}
