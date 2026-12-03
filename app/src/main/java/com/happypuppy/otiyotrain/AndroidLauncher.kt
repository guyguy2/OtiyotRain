package com.happypuppy.otiyotrain

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.util.Log
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration
import java.util.Locale

class AndroidLauncher : AndroidApplication() {
    private var tts: TextToSpeech? = null
    private var hebrewReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(applicationContext) { status ->
            val engine = tts
            if (status == TextToSpeech.SUCCESS && engine != null) {
                // Stays silent when the device has no Hebrew voice.
                val result = engine.setLanguage(Locale.forLanguageTag("he-IL"))
                hebrewReady = result >= TextToSpeech.LANG_AVAILABLE
                Log.i("OtiyotRain", "Hebrew TTS setLanguage result=$result")
                engine.setSpeechRate(0.8f)
            }
        }
        val speaker = WordSpeaker { word ->
            if (hebrewReady) tts?.speak(word, TextToSpeech.QUEUE_FLUSH, null, "word")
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
        initialize(OtiyotRainGame(speaker, animationsOff, openAbout, openLearn), config)
    }

    override fun onDestroy() {
        tts?.shutdown()
        tts = null
        super.onDestroy()
    }
}
