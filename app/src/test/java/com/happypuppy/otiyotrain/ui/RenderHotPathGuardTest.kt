package com.happypuppy.otiyotrain.ui

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards GameRenderer against per-frame render() heap allocations (F1)
 * and synchronous lazy startup/word texture decoding on the GL thread (F2).
 */
class RenderHotPathGuardTest {
    private fun resolveAppDir(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "proguard-rules.pro").exists()) cwd else File(cwd, "app")
    }

    @Test
    fun gameRendererAvoidsPerFrameButtonAndCollectionAllocations() {
        val src = File(
            resolveAppDir(),
            "src/main/java/com/happypuppy/otiyotrain/ui/GameRenderer.kt",
        ).readText()

        assertTrue(
            "GameRenderer must use a pre-allocated buttonPool",
            src.contains("buttonPool = Array("),
        )
        assertFalse(
            "GameRenderer must not allocate Button(action, Rectangle(...)) per frame",
            src.contains("Button(action, Rectangle("),
        )
        assertFalse(
            "GameRenderer must not allocate levelActions via listOf/mapIndexed in drawSettings",
            src.contains("levelActions.mapIndexed"),
        )
        val renderBody = src.substringAfter("fun render(").substringBefore("private companion object")
        assertFalse(
            "GameRenderer must not call Alefbet.visualOrder inside drawTitle/drawStarsBanner/drawLevelComplete",
            renderBody.contains("Alefbet.visualOrder("),
        )
        assertFalse(
            "GameRenderer must not allocate Char.toString() inside drawWordPanel or letter()",
            renderBody.contains(".toString()"),
        )
    }

    @Test
    fun gameRendererPreloadsStartupTexturesAndPrefetchesWordPicturesAsynchronously() {
        val src = File(
            resolveAppDir(),
            "src/main/java/com/happypuppy/otiyotrain/ui/GameRenderer.kt",
        ).readText()

        assertTrue(
            "GameRenderer must preload puppyTexture in init",
            src.contains("puppyTexture = Texture("),
        )
        assertTrue(
            "GameRenderer must use AssetManager with explicit TextureLoader for async word picture loading",
            src.contains("AssetManager(") && src.contains("TextureLoader("),
        )
        assertTrue(
            "GameRenderer must expose prefetchPicture and stepAssetLoading",
            src.contains("fun prefetchPicture(") && src.contains("fun stepAssetLoading("),
        )
    }
}
