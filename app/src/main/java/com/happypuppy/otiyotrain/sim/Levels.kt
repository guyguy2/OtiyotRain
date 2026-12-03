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
            fallSpeed = minOf(75f + 12f * (n - 1), 150f),
            maxBubbles = minOf(4 + n / 2, 6),
            distractorCount = minOf(1 + n, 6),
            useLookalikes = n >= 4,
        )
    }
}
