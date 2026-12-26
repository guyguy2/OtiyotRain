package com.happypuppy.otiyotrain.ui

/**
 * Pure-Kotlin color palette tokens (RRGGBB hex) for Otiyot Rain.
 * Zero libGDX/Android imports so JVM tests verify WCAG 2.1 contrast ratios directly.
 */
object OtiyotPalette {
    const val SKY_TOP = "9ED8FF"
    const val SKY_BOTTOM = "E8F7FF"
    const val SPLASH_INK = "16243D"
    const val SPLASH_SUB_INK = "334155"
    const val SPLASH_DIVIDER = "38BDF8"
    const val SPLASH_BUBBLE_PINK = "FFC2D4"
    const val SPLASH_PROGRESS_FILL = "B45309"
    const val GRASS = "A8E08A"
    const val PANEL = "FFF4E0"
    const val CARD = "FFFFFF"
    const val SLOT = "F1E4FF"
    const val INK = "2B2250"
    const val MUTED = "8A7FB0"
    const val FILLED = "6A2FB8"
    const val PRIMARY = "C2306E"
    const val HINT = "FFE066"
    const val HINT_OUTLINE = "78350F"
    const val STAR = "FFC31F"
    const val STAR_OUTLINE = "78350F"
    const val UNEARNED_STAR_OUTLINE = MUTED
    const val WRONG = "B91C1C"
    const val BUBBLE_RIM = "FFFFFF"
    const val WHITE = "FFFFFF"

    val BUBBLE_COLORS: List<String> = listOf(
        "FFC2D4", "FFD9A8", "FFF1A6", "C9F2B4", "B8E4FF", "DCC8FF",
    )
}
