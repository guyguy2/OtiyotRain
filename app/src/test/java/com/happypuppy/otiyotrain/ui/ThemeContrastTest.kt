package com.happypuppy.otiyotrain.ui

import kotlin.math.pow
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies exact WCAG 2.1 contrast ratios for all Otiyot Rain text (>= 4.5:1)
 * and non-text UI indicators (>= 3.0:1) defined in [OtiyotPalette] (F5).
 */
class ThemeContrastTest {
    private fun channelLuminance(hexPair: String): Double {
        val c = hexPair.toInt(16) / 255.0
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun relativeLuminance(rrggbb: String): Double {
        val clean = rrggbb.removePrefix("#")
        val r = channelLuminance(clean.substring(0, 2))
        val g = channelLuminance(clean.substring(2, 4))
        val b = channelLuminance(clean.substring(4, 6))
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun contrastRatio(fgHex: String, bgHex: String): Double {
        val l1 = relativeLuminance(fgHex)
        val l2 = relativeLuminance(bgHex)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun assertContrast(label: String, fgHex: String, bgHex: String, minRatio: Double) {
        val ratio = contrastRatio(fgHex, bgHex)
        assertTrue(
            "$label (#$fgHex on #$bgHex) contrast %.2f:1 must be >= %.1f:1".format(ratio, minRatio),
            ratio >= minRatio,
        )
    }

    @Test
    fun textPairsMeetWcagAA() {
        assertContrast("INK on CARD", OtiyotPalette.INK, OtiyotPalette.CARD, 4.5)
        assertContrast("INK on SLOT", OtiyotPalette.INK, OtiyotPalette.SLOT, 4.5)
        assertContrast("INK on PANEL", OtiyotPalette.INK, OtiyotPalette.PANEL, 4.5)
        assertContrast("INK on HINT", OtiyotPalette.INK, OtiyotPalette.HINT, 4.5)
        assertContrast("FILLED on CARD", OtiyotPalette.FILLED, OtiyotPalette.CARD, 4.5)
        assertContrast("FILLED on SLOT", OtiyotPalette.FILLED, OtiyotPalette.SLOT, 4.5)
        assertContrast("WHITE on PRIMARY", OtiyotPalette.WHITE, OtiyotPalette.PRIMARY, 4.5)
        assertContrast("WHITE on FILLED", OtiyotPalette.WHITE, OtiyotPalette.FILLED, 4.5)
        assertContrast("SPLASH_INK on SKY_BOTTOM", OtiyotPalette.SPLASH_INK, OtiyotPalette.SKY_BOTTOM, 4.5)
        assertContrast("SPLASH_INK on SKY_TOP", OtiyotPalette.SPLASH_INK, OtiyotPalette.SKY_TOP, 4.5)
        assertContrast("SPLASH_SUB_INK on SKY_BOTTOM", OtiyotPalette.SPLASH_SUB_INK, OtiyotPalette.SKY_BOTTOM, 4.5)
        assertContrast("SPLASH_SUB_INK on SKY_TOP", OtiyotPalette.SPLASH_SUB_INK, OtiyotPalette.SKY_TOP, 4.5)
        for ((index, bubbleHex) in OtiyotPalette.BUBBLE_COLORS.withIndex()) {
            assertContrast("INK on BUBBLE[$index]", OtiyotPalette.INK, bubbleHex, 4.5)
        }
    }

    @Test
    fun nonTextIndicatorsMeetWcag3To1() {
        // Hint halo outer outline against sky gradient
        assertContrast("HINT_OUTLINE on SKY_TOP", OtiyotPalette.HINT_OUTLINE, OtiyotPalette.SKY_TOP, 3.0)
        assertContrast("HINT_OUTLINE on SKY_BOTTOM", OtiyotPalette.HINT_OUTLINE, OtiyotPalette.SKY_BOTTOM, 3.0)
        // Earned and unearned star outlines against white card
        assertContrast("STAR_OUTLINE on CARD", OtiyotPalette.STAR_OUTLINE, OtiyotPalette.CARD, 3.0)
        assertContrast("UNEARNED_STAR_OUTLINE on CARD", OtiyotPalette.UNEARNED_STAR_OUTLINE, OtiyotPalette.CARD, 3.0)
        // Wrong-tap rim against sky and muted speaker icon against SLOT
        assertContrast("WRONG on SKY_TOP", OtiyotPalette.WRONG, OtiyotPalette.SKY_TOP, 3.0)
        assertContrast("WRONG on SKY_BOTTOM", OtiyotPalette.WRONG, OtiyotPalette.SKY_BOTTOM, 3.0)
        assertContrast("WRONG on SLOT", OtiyotPalette.WRONG, OtiyotPalette.SLOT, 3.0)
        // Splash progress fill against white track and sky
        assertContrast("SPLASH_PROGRESS_FILL on CARD", OtiyotPalette.SPLASH_PROGRESS_FILL, OtiyotPalette.CARD, 3.0)
        assertContrast("SPLASH_PROGRESS_FILL on SKY_BOTTOM", OtiyotPalette.SPLASH_PROGRESS_FILL, OtiyotPalette.SKY_BOTTOM, 3.0)
        assertContrast("SPLASH_PROGRESS_FILL on SKY_TOP", OtiyotPalette.SPLASH_PROGRESS_FILL, OtiyotPalette.SKY_TOP, 3.0)
    }
}
