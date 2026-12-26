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

    @Test
    fun libgdxControlsMeet48dpPhysicalTargetOn360dpPhone() {
        // ExtendViewport(540f, 960f) maps 540 wu to 360 dp -> 1 wu = 0.667 dp -> 48 dp requires 72 wu.
        val minWuFor48dpOn360dp = 48f * 540f / 360f
        val libgdxControls = OtiyotUiControls.ALL.filterNot { it.id.startsWith("activity_") }
        assertTrue("Expected libGDX controls in registry", libgdxControls.isNotEmpty())
        for (spec in libgdxControls) {
            assertTrue(
                "${spec.id} width ${spec.minWidth} wu must be >= $minWuFor48dpOn360dp wu (48dp on 360dp phone)",
                spec.minWidth >= minWuFor48dpOn360dp,
            )
            assertTrue(
                "${spec.id} height ${spec.minHeight} wu must be >= $minWuFor48dpOn360dp wu (48dp on 360dp phone)",
                spec.minHeight >= minWuFor48dpOn360dp,
            )
        }
    }

    @Test
    fun settingsControlsDoNotOverlapAndStayInsideCard() {
        val centerX = 270f
        val cardBottom = 90f
        val cardTop = cardBottom + OtiyotUiControls.SETTINGS_CARD_HEIGHT
        val cardLeft = centerX - OtiyotUiControls.SETTINGS_CARD_WIDTH * 0.5f
        val cardRight = centerX + OtiyotUiControls.SETTINGS_CARD_WIDTH * 0.5f

        val targets = buildList {
            add("close" to OtiyotUiControls.settingsCloseBounds(centerX, cardTop))
            add("sound" to OtiyotUiControls.settingsSoundBounds(centerX, cardTop))
            for (i in 0 until 5) {
                add("level_${i + 1}" to OtiyotUiControls.settingsLevelBounds(centerX, cardTop, i))
            }
            add("done" to OtiyotUiControls.settingsDoneBounds(centerX, cardBottom))
        }

        for ((name, rect) in targets) {
            assertTrue("$name width >= 72 wu", rect.width >= OtiyotUiControls.MIN_TOUCH_TARGET_WU)
            assertTrue("$name height >= 72 wu", rect.height >= OtiyotUiControls.MIN_TOUCH_TARGET_WU)
            assertTrue(
                "$name must fit inside Settings card",
                rect.x >= cardLeft && rect.right <= cardRight && rect.y >= cardBottom && rect.top <= cardTop,
            )
        }

        for (i in targets.indices) {
            for (j in i + 1 until targets.size) {
                val (nameA, rectA) = targets[i]
                val (nameB, rectB) = targets[j]
                assertFalse("$nameA and $nameB must not overlap", rectA.overlaps(rectB))
            }
        }
    }
}
