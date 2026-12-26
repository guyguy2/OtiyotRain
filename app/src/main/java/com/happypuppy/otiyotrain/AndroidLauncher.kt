package com.happypuppy.otiyotrain

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.util.Log
import android.view.View
import android.view.WindowInsetsController
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration
import java.util.Locale

class AndroidLauncher : AndroidApplication() {
    private var tts: TextToSpeech? = null
    private var hebrewReady = false

    @Volatile
    private var firstFrameRendered = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        val splashStartMs = SystemClock.uptimeMillis()
        splashScreen.setKeepOnScreenCondition {
            !firstFrameRendered && (SystemClock.uptimeMillis() - splashStartMs) < SPLASH_MAX_HOLD_MS
        }
        super.onCreate(savedInstanceState)
        configureEdgeToEdgeSystemBars()
        tts = TextToSpeech(applicationContext) { status ->
            runOnUiThread {
                val engine = tts
                if (!isDestroyed && status == TextToSpeech.SUCCESS && engine != null) {
                    // Stays silent when the device has no Hebrew voice.
                    val result = engine.setLanguage(Locale.forLanguageTag("he-IL"))
                    engine.setSpeechRate(0.8f)
                    hebrewReady = result >= TextToSpeech.LANG_AVAILABLE
                    Log.i("OtiyotRain", "Hebrew TTS setLanguage result=$result")
                }
            }
        }
        val speaker = WordSpeaker { word ->
            runOnUiThread {
                if (!isDestroyed && hebrewReady) {
                    tts?.speak(word, TextToSpeech.QUEUE_FLUSH, null, "word")
                }
            }
        }
        val animationsOff =
            Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        val config = AndroidApplicationConfiguration().apply {
            useAccelerometer = false
            useCompass = false
            useImmersiveMode = true
            numSamples = 4
        }
        val openAbout = { runOnUiThread { startActivity(Intent(this, AboutActivity::class.java)) } }
        val openLearn: (Boolean) -> Unit = { soundOn ->
            runOnUiThread { startActivity(LearnActivity.intent(this, soundOn)) }
        }
        initialize(
            OtiyotRainGame(
                speaker = speaker,
                reducedMotion = animationsOff,
                openAbout = openAbout,
                openLearn = openLearn,
                onFirstFrameRendered = { firstFrameRendered = true },
            ),
            config,
        )
    }

    override fun onDestroy() {
        hebrewReady = false
        tts?.shutdown()
        tts = null
        super.onDestroy()
    }

    private fun configureEdgeToEdgeSystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            val lightBars = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            window.insetsController?.setSystemBarsAppearance(lightBars, lightBars)
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )
        }
    }

    private companion object {
        const val SPLASH_MAX_HOLD_MS = 1_200L
    }
}
