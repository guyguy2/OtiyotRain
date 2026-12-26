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
    /** Minimum touch target in Android dp for native views. */
    const val MIN_TOUCH_TARGET = 48f

    /**
     * Minimum touch target in libGDX world units so buttons stay >= 48dp on 360dp-wide phones
     * under ExtendViewport(540f, 960f): 48dp * 540wu / 360dp = 72wu.
     */
    const val MIN_TOUCH_TARGET_WU = 72f
    const val MIN_GAP = 8f

    const val PAUSE_SIZE = 72f
    const val CLOSE_SIZE = 72f
    const val SETTINGS_CARD_WIDTH = 480f
    const val SETTINGS_CARD_HEIGHT = 780f
    const val SETTINGS_TITLE_OFFSET_FROM_TOP = 52f
    const val SETTINGS_CLOSE_INSET_RIGHT = 14f
    const val SETTINGS_SOUND_WIDTH = 428f
    const val SETTINGS_SOUND_HEIGHT = 72f
    const val SETTINGS_SOUND_OFFSET_FROM_TOP = 170f
    const val SETTINGS_LEVEL_WIDTH = 428f
    const val SETTINGS_LEVEL_HEIGHT = 72f
    const val SETTINGS_LEVEL_TOP_OFFSET = 294f
    const val SETTINGS_LEVEL_STRIDE = 84f
    const val SETTINGS_DONE_WIDTH = 280f
    const val SETTINGS_DONE_HEIGHT = 78f
    const val SETTINGS_DONE_BOTTOM_OFFSET = 32f

    const val TITLE_SETTINGS_WIDTH = 186f
    const val TITLE_ABOUT_WIDTH = 164f
    const val TITLE_SECONDARY_HEIGHT = 72f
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
            minWidth = SETTINGS_SOUND_WIDTH,
            minHeight = SETTINGS_SOUND_HEIGHT,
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

    fun titleSettingsX(centerX: Float): Float {
        val totalW = TITLE_SETTINGS_WIDTH + TITLE_SECONDARY_GAP + TITLE_ABOUT_WIDTH
        return centerX - totalW * 0.5f
    }

    fun titleAboutX(centerX: Float): Float =
        titleSettingsX(centerX) + TITLE_SETTINGS_WIDTH + TITLE_SECONDARY_GAP

    fun settingsCloseX(centerX: Float): Float =
        centerX + SETTINGS_CARD_WIDTH * 0.5f - SETTINGS_CLOSE_INSET_RIGHT - CLOSE_SIZE

    fun settingsCloseY(cardTop: Float): Float =
        cardTop - SETTINGS_TITLE_OFFSET_FROM_TOP - CLOSE_SIZE * 0.5f

    fun titleSettingsBounds(centerX: Float, y: Float): OtiyotBounds = OtiyotBounds(
        x = titleSettingsX(centerX),
        y = y,
        width = TITLE_SETTINGS_WIDTH,
        height = TITLE_SECONDARY_HEIGHT,
    )

    fun titleAboutBounds(centerX: Float, y: Float): OtiyotBounds = OtiyotBounds(
        x = titleAboutX(centerX),
        y = y,
        width = TITLE_ABOUT_WIDTH,
        height = TITLE_SECONDARY_HEIGHT,
    )

    fun settingsCloseBounds(centerX: Float, cardTop: Float): OtiyotBounds = OtiyotBounds(
        x = settingsCloseX(centerX),
        y = settingsCloseY(cardTop),
        width = CLOSE_SIZE,
        height = CLOSE_SIZE,
    )

    fun settingsSoundBounds(centerX: Float, cardTop: Float): OtiyotBounds = OtiyotBounds(
        x = centerX - SETTINGS_SOUND_WIDTH * 0.5f,
        y = cardTop - SETTINGS_SOUND_OFFSET_FROM_TOP,
        width = SETTINGS_SOUND_WIDTH,
        height = SETTINGS_SOUND_HEIGHT,
    )

    fun settingsLevelBounds(centerX: Float, cardTop: Float, index: Int): OtiyotBounds = OtiyotBounds(
        x = centerX - SETTINGS_LEVEL_WIDTH * 0.5f,
        y = cardTop - SETTINGS_LEVEL_TOP_OFFSET - index * SETTINGS_LEVEL_STRIDE,
        width = SETTINGS_LEVEL_WIDTH,
        height = SETTINGS_LEVEL_HEIGHT,
    )

    fun settingsDoneBounds(centerX: Float, cardBottom: Float): OtiyotBounds = OtiyotBounds(
        x = centerX - SETTINGS_DONE_WIDTH * 0.5f,
        y = cardBottom + SETTINGS_DONE_BOTTOM_OFFSET,
        width = SETTINGS_DONE_WIDTH,
        height = SETTINGS_DONE_HEIGHT,
    )

    /** Symmetric max width available for a centered Settings title without nearing the close X. */
    fun settingsTitleSymmetricWidth(centerX: Float, cardTop: Float): Float {
        val close = settingsCloseBounds(centerX, cardTop)
        val halfSpan = (close.x - MIN_GAP) - centerX
        return (halfSpan * 2f).coerceAtLeast(0f)
    }
}
