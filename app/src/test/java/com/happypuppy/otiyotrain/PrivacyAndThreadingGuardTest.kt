package com.happypuppy.otiyotrain

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards Families Policy privacy copy (F9), TTS main-thread confinement (F7),
 * and AboutActivity parent-gate dialog lifecycle safety (F6).
 */
class PrivacyAndThreadingGuardTest {
    private fun resolveAppDir(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "proguard-rules.pro").exists()) cwd else File(cwd, "app")
    }

    private fun resolveRepoDir(): File = resolveAppDir().parentFile ?: File(".")

    @Test
    fun privacyPolicyAccuratelyDisclosesParentGatedPlayStoreLink() {
        val html = File(resolveRepoDir(), "docs/privacy.html").readText()
        assertFalse(
            "docs/privacy.html must not falsely claim there are no links that lead out of the game",
            html.contains("no links that lead out", ignoreCase = true),
        )
        assertTrue(
            "docs/privacy.html must disclose the parent gate protecting the Play Store link",
            html.contains("parent gate", ignoreCase = true) && html.contains("Google Play"),
        )
    }

    @Test
    fun androidLauncherMarshalsTtsToMainThreadAndClearsReadyOnDestroy() {
        val launcher = File(
            resolveAppDir(),
            "src/main/java/com/happypuppy/otiyotrain/AndroidLauncher.kt",
        ).readText()

        val speakerBlock = launcher.substringAfter("val speaker = WordSpeaker").substringBefore("val animationsOff")
        assertTrue(
            "WordSpeaker must marshal TTS calls onto the Android main thread via runOnUiThread",
            speakerBlock.contains("runOnUiThread") && speakerBlock.contains("!isDestroyed"),
        )

        val setRateIdx = launcher.indexOf("setSpeechRate")
        val readyAssignIdx = launcher.indexOf("hebrewReady = result")
        assertTrue(
            "setSpeechRate must run before hebrewReady is published",
            setRateIdx in 0 until readyAssignIdx,
        )

        val onDestroyBlock = launcher.substringAfter("override fun onDestroy()").substringBefore("private fun")
        val resetReadyIdx = onDestroyBlock.indexOf("hebrewReady = false")
        val shutdownIdx = onDestroyBlock.indexOf("tts?.shutdown()")
        assertTrue(
            "onDestroy must set hebrewReady = false before shutting down TTS",
            resetReadyIdx in 0 until shutdownIdx,
        )
    }

    @Test
    fun aboutActivityManagesParentGateDialogLifecycleAndScrollContainer() {
        val about = File(
            resolveAppDir(),
            "src/main/java/com/happypuppy/otiyotrain/AboutActivity.kt",
        ).readText()

        assertTrue(
            "AboutActivity must hold a reference to parentGateDialog for re-entry guard and teardown",
            about.contains("parentGateDialog"),
        )
        assertTrue(
            "AboutActivity must dismiss the parent gate dialog in onDestroy to avoid WindowLeaked",
            about.contains("override fun onDestroy()") && about.contains("parentGateDialog?.dismiss()"),
        )
        assertTrue(
            "AboutActivity must save parent gate state across configuration changes",
            about.contains("override fun onSaveInstanceState"),
        )
        assertTrue(
            "AboutActivity must wrap parent gate content in a ScrollView for 2.0x font scale",
            about.contains("ScrollView"),
        )
        assertFalse(
            "AboutActivity must not use unlocalized choice.toString() on buttons (SetTextI18n)",
            about.contains("button.text = choice.toString()"),
        )
    }
}
