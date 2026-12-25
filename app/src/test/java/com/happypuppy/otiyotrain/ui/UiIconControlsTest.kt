package com.happypuppy.otiyotrain.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiIconControlsTest {
    @Test
    fun allRegisteredControlsHaveUniqueIdsDescriptionsAndAccessibleTouchTargets() {
        val ids = OtiyotUiControls.ALL.map { it.id }
        assertEquals("Control IDs must be unique", ids.size, ids.toSet().size)

        for (spec in OtiyotUiControls.ALL) {
            assertTrue("${spec.id} must have non-blank description", spec.contentDescription.isNotBlank())
            assertTrue(
                "${spec.id} width ${spec.minWidth} must be >= ${OtiyotUiControls.MIN_TOUCH_TARGET}",
                spec.minWidth >= OtiyotUiControls.MIN_TOUCH_TARGET,
            )
            assertTrue(
                "${spec.id} height ${spec.minHeight} must be >= ${OtiyotUiControls.MIN_TOUCH_TARGET}",
                spec.minHeight >= OtiyotUiControls.MIN_TOUCH_TARGET,
            )
        }
    }

    @Test
    fun titleSecondaryButtonsHaveAdequateGapAndNoOverlap() {
        val settings = OtiyotUiControls.titleSettingsBounds(centerX = 270f, y = 100f)
        val about = OtiyotUiControls.titleAboutBounds(centerX = 270f, y = 100f)
        assertFalse("Settings and About must not overlap", settings.overlaps(about))
        val gap = about.x - settings.right
        assertTrue("Gap between Settings and About ($gap) must be >= 8", gap >= OtiyotUiControls.MIN_GAP)
        assertTrue("Title buttons must stay within 540w frame", settings.x >= 0f && about.right <= 540f)
    }

    @Test
    fun settingsCloseButtonStaysInsideCardWithSymmetricTitleClearance() {
        val centerX = 270f
        val cardTop = 870f
        val close = OtiyotUiControls.settingsCloseBounds(centerX, cardTop)
        val cardRight = centerX + OtiyotUiControls.SETTINGS_CARD_WIDTH * 0.5f

        assertTrue("Close button width >= 48", close.width >= OtiyotUiControls.MIN_TOUCH_TARGET)
        assertTrue("Close button height >= 48", close.height >= OtiyotUiControls.MIN_TOUCH_TARGET)
        assertTrue("Close button must sit inside card top/right", close.right <= cardRight && close.top <= cardTop)
        val titleWidth = OtiyotUiControls.settingsTitleSymmetricWidth(centerX, cardTop)
        assertTrue("Settings title clearance ($titleWidth) must be generous", titleWidth >= 280f)
    }
}
