package com.happypuppy.otiyotrain.ui

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards LearnActivity layouts against clipping Hebrew letters and column headers at 2.0x font scale (F4).
 */
class LearnLayoutFontScaleTest {
    private fun resolveAppDir(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "proguard-rules.pro").exists()) cwd else File(cwd, "app")
    }

    @Test
    fun itemLetterUsesWrapContentHeightAndWeightedWidthsFor2xFontScale() {
        val xml = File(resolveAppDir(), "src/main/res/layout/item_letter.xml").readText()
        assertFalse(
            "item_letter.xml must not lock sp-scaled letter boxes to fixed 64dp height",
            xml.contains("android:layout_height=\"64dp\""),
        )
        assertFalse(
            "item_letter.xml must not lock print column to fixed 64dp width",
            xml.contains("android:layout_width=\"64dp\""),
        )
        assertFalse(
            "item_letter.xml must not lock script column to fixed 68dp width",
            xml.contains("android:layout_width=\"68dp\""),
        )
        assertTrue(
            "item_letter.xml letter views should preserve minHeight for visual alignment",
            xml.contains("android:minHeight=\"64dp\""),
        )
    }

    @Test
    fun activityLearnHeadersUseWeightedWidthsInsteadOfFixedDpColumns() {
        val xml = File(resolveAppDir(), "src/main/res/layout/activity_learn.xml").readText()
        assertFalse(
            "activity_learn.xml Print header must not use fixed 64dp width",
            xml.contains("android:layout_width=\"64dp\""),
        )
        assertFalse(
            "activity_learn.xml Script header must not use fixed 68dp width",
            xml.contains("android:layout_width=\"68dp\""),
        )
    }
}
