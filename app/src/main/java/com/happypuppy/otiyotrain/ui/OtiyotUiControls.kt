package com.happypuppy.otiyotrain.ui

/**
 * Pure-Kotlin control registry and layout geometry for Otiyot Rain icon-first buttons.
 * Zero libGDX or Android imports so JVM unit tests verify targets, gaps, and clearance.
 */
enum class OtiyotControlTier {
    ICON_ONLY,
    ICON_AND_LABEL,
}

data class OtiyotControlSpec(
    val id: String,
    val contentDescription: String,
    val tier: OtiyotControlTier,
    val minWidth: Float,
    val minHeight: Float,
)

data class OtiyotBounds(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
) {
    val right: Float get() = x + width
    val top: Float get() = y + height
    val centerX: Float get() = x + width * 0.5f
    val centerY: Float get() = y + height * 0.5f

    fun overlaps(other: OtiyotBounds): Boolean =
        x < other.right && right > other.x && y < other.top && top > other.y
}

object OtiyotUiControls {
    const val MIN_TOUCH_TARGET = 48f
    const val MIN_GAP = 8f

    const val PAUSE_SIZE = 68f
    const val CLOSE_SIZE = 48f
    const val SETTINGS_CARD_WIDTH = 480f
    const val SETTINGS_CARD_HEIGHT = 780f
    const val SETTINGS_TITLE_OFFSET_FROM_TOP = 52f
    const val SETTINGS_CLOSE_INSET_RIGHT = 14f

    const val TITLE_SETTINGS_WIDTH = 186f
    const val TITLE_ABOUT_WIDTH = 164f
    const val TITLE_SECONDARY_HEIGHT = 66f
    const val TITLE_SECONDARY_GAP = 16f

    val ALL: List<OtiyotControlSpec> = listOf(
        OtiyotControlSpec(
            id = "hud_pause",
            contentDescription = "Pause game",
            tier = OtiyotControlTier.ICON_ONLY,
            minWidth = PAUSE_SIZE,
            minHeight = PAUSE_SIZE,
        ),
        OtiyotControlSpec(
            id = "title_settings",
            contentDescription = "Open settings",
            tier = OtiyotControlTier.ICON_AND_LABEL,
            minWidth = TITLE_SETTINGS_WIDTH,
            minHeight = TITLE_SECONDARY_HEIGHT,
        ),
        OtiyotControlSpec(
            id = "title_about",
            contentDescription = "About Otiyot Rain",
            tier = OtiyotControlTier.ICON_AND_LABEL,
            minWidth = TITLE_ABOUT_WIDTH,
            minHeight = TITLE_SECONDARY_HEIGHT,
        ),
        OtiyotControlSpec(
            id = "settings_close_x",
            contentDescription = "Close settings",
            tier = OtiyotControlTier.ICON_ONLY,
            minWidth = CLOSE_SIZE,
            minHeight = CLOSE_SIZE,
        ),
        OtiyotControlSpec(
            id = "settings_sound_toggle",
            contentDescription = "Toggle sound",
            tier = OtiyotControlTier.ICON_AND_LABEL,
            minWidth = 428f,
            minHeight = 68f,
        ),
        OtiyotControlSpec(
            id = "pause_sound_toggle",
            contentDescription = "Toggle sound",
            tier = OtiyotControlTier.ICON_AND_LABEL,
            minWidth = 300f,
            minHeight = 80f,
        ),
        OtiyotControlSpec(
            id = "pause_home",
            contentDescription = "Return home",
            tier = OtiyotControlTier.ICON_AND_LABEL,
            minWidth = 300f,
            minHeight = 80f,
        ),
        OtiyotControlSpec(
            id = "level_complete_home",
            contentDescription = "Return home",
            tier = OtiyotControlTier.ICON_AND_LABEL,
            minWidth = 300f,
            minHeight = 80f,
        ),
        OtiyotControlSpec(
            id = "activity_about_back",
            contentDescription = "Back to the game",
            tier = OtiyotControlTier.ICON_ONLY,
            minWidth = MIN_TOUCH_TARGET,
            minHeight = MIN_TOUCH_TARGET,
        ),
        OtiyotControlSpec(
            id = "activity_learn_back",
            contentDescription = "Back to the game",
            tier = OtiyotControlTier.ICON_ONLY,
            minWidth = MIN_TOUCH_TARGET,
            minHeight = MIN_TOUCH_TARGET,
        ),
        OtiyotControlSpec(
            id = "activity_licenses_back",
            contentDescription = "Back",
            tier = OtiyotControlTier.ICON_ONLY,
            minWidth = MIN_TOUCH_TARGET,
            minHeight = MIN_TOUCH_TARGET,
        ),
    )

    fun titleSettingsBounds(centerX: Float, y: Float): OtiyotBounds {
        val totalW = TITLE_SETTINGS_WIDTH + TITLE_SECONDARY_GAP + TITLE_ABOUT_WIDTH
        return OtiyotBounds(
            x = centerX - totalW * 0.5f,
            y = y,
            width = TITLE_SETTINGS_WIDTH,
            height = TITLE_SECONDARY_HEIGHT,
        )
    }

    fun titleAboutBounds(centerX: Float, y: Float): OtiyotBounds {
        val totalW = TITLE_SETTINGS_WIDTH + TITLE_SECONDARY_GAP + TITLE_ABOUT_WIDTH
        return OtiyotBounds(
            x = centerX - totalW * 0.5f + TITLE_SETTINGS_WIDTH + TITLE_SECONDARY_GAP,
            y = y,
            width = TITLE_ABOUT_WIDTH,
            height = TITLE_SECONDARY_HEIGHT,
        )
    }

    fun settingsCloseBounds(centerX: Float, cardTop: Float): OtiyotBounds {
        val cardRight = centerX + SETTINGS_CARD_WIDTH * 0.5f
        val cy = cardTop - SETTINGS_TITLE_OFFSET_FROM_TOP
        return OtiyotBounds(
            x = cardRight - SETTINGS_CLOSE_INSET_RIGHT - CLOSE_SIZE,
            y = cy - CLOSE_SIZE * 0.5f,
            width = CLOSE_SIZE,
            height = CLOSE_SIZE,
        )
    }

    /** Symmetric max width available for a centered Settings title without nearing the close X. */
    fun settingsTitleSymmetricWidth(centerX: Float, cardTop: Float): Float {
        val close = settingsCloseBounds(centerX, cardTop)
        val halfSpan = (close.x - MIN_GAP) - centerX
        return (halfSpan * 2f).coerceAtLeast(0f)
    }
}
