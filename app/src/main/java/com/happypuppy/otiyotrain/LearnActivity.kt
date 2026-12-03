package com.happypuppy.otiyotrain

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.happypuppy.otiyotrain.sim.Alefbet
import java.util.Locale

/** Reference screen showing every Hebrew letter in print, script (ktav), and English pronunciation. */
class LearnActivity : Activity() {
    private var tts: TextToSpeech? = null
    private var hebrewReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_learn)
        findViewById<View>(R.id.learn_back).setOnClickListener { finish() }

        val soundOn = intent.getBooleanExtra(EXTRA_SOUND_ON, true)
        if (soundOn) {
            tts = TextToSpeech(applicationContext) { status ->
                val engine = tts
                if (status == TextToSpeech.SUCCESS && engine != null) {
                    val result = engine.setLanguage(Locale.forLanguageTag("he-IL"))
                    hebrewReady = result >= TextToSpeech.LANG_AVAILABLE
                    engine.setSpeechRate(0.8f)
                }
            }
        }

        val printTypeface = Typeface.createFromAsset(assets, "fonts/print.ttf")
        val cursiveTypeface = Typeface.createFromAsset(assets, "fonts/cursive.ttf")
        val density = resources.displayMetrics.density
        val list = findViewById<LinearLayout>(R.id.learn_list)
        val inflater = LayoutInflater.from(this)

        for (item in Alefbet.info) {
            val row = inflater.inflate(R.layout.item_letter, list, false)
            row.background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 18f * density
                setStroke((1f * density).toInt().coerceAtLeast(1), Color.parseColor("#E6DAF5"))
            }

            val printView = row.findViewById<TextView>(R.id.letter_print)
            val scriptView = row.findViewById<TextView>(R.id.letter_script)
            val nameView = row.findViewById<TextView>(R.id.letter_name)
            val soundView = row.findViewById<TextView>(R.id.letter_sound)

            printView.typeface = printTypeface
            printView.text = item.char.toString()

            scriptView.typeface = cursiveTypeface
            scriptView.text = item.char.toString()
            scriptView.background = GradientDrawable().apply {
                setColor(Color.parseColor("#F1E4FF"))
                cornerRadius = 14f * density
            }

            nameView.text = item.name
            soundView.text = getString(R.string.learn_sound_prefix, item.sound)
            row.contentDescription = getString(R.string.learn_row_desc, item.name, item.sound)
            row.setOnClickListener {
                if (soundOn && hebrewReady) {
                    tts?.speak(item.hebrewName, TextToSpeech.QUEUE_FLUSH, null, "letter_${item.char}")
                }
            }

            list.addView(row)
        }
    }

    override fun onDestroy() {
        tts?.shutdown()
        tts = null
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_SOUND_ON = "sound_on"

        fun intent(context: Context, soundOn: Boolean): Intent =
            Intent(context, LearnActivity::class.java).putExtra(EXTRA_SOUND_ON, soundOn)
    }
}
