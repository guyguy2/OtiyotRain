package com.happypuppy.otiyotrain

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.happypuppy.otiyotrain.sim.ParentGateChallenge

/**
 * Privacy statement, credits, and studio colophon.
 * The external Play Store rating link is behind a parent gate for Families Policy compliance;
 * open-source licenses open locally in [LicensesActivity].
 */
class AboutActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_about)
        findViewById<View>(R.id.about_back).setOnClickListener { finish() }
        findViewById<TextView>(R.id.about_version).text =
            getString(R.string.about_version, readFullVersionInfo())
        findViewById<View>(R.id.about_rate).setOnClickListener {
            showParentGate { openPlayStore() }
        }
        findViewById<View>(R.id.about_open_licenses).setOnClickListener {
            startActivity(Intent(this, LicensesActivity::class.java))
        }
    }

    private fun readFullVersionInfo(): String {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0)
            }
            val versionName = info.versionName ?: "1.0.0"
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }
            "$versionName ($versionCode)"
        } catch (_: Exception) {
            "1.0.0 (1)"
        }
    }

    private fun showParentGate(onPassed: () -> Unit) {
        val density = resources.displayMetrics.density
        val padH = (24f * density).toInt()
        val padV = (12f * density).toInt()
        val minButtonHeight = (48f * density).toInt()
        var challenge = ParentGateChallenge.generate()

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padH, padV, padH, padV)
        }

        val subtitle = TextView(this).apply {
            setText(R.string.parent_gate_subtitle)
            textSize = 15f
            setTextColor(Color.parseColor("#2B2250"))
        }

        val questionView = TextView(this).apply {
            textSize = 24f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.parseColor("#2B2250"))
            setPadding(0, (10f * density).toInt(), 0, (12f * density).toInt())
        }

        val choicesRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val errorView = TextView(this).apply {
            setText(R.string.parent_gate_wrong)
            textSize = 13f
            setTextColor(Color.parseColor("#B00020"))
            setPadding(0, (8f * density).toInt(), 0, 0)
            visibility = View.GONE
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }

        val choiceButtons = List(3) { index ->
            Button(this).apply {
                minHeight = minButtonHeight
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (index > 0) marginStart = (8f * density).toInt()
                }
                choicesRow.addView(this)
            }
        }

        container.addView(subtitle)
        container.addView(questionView)
        container.addView(choicesRow)
        container.addView(errorView)

        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.parent_gate_title)
            .setView(container)
            .setNegativeButton(R.string.parent_gate_cancel, null)
            .create()

        fun bindChallenge() {
            questionView.text = getString(R.string.parent_gate_question, challenge.left, challenge.right)
            choiceButtons.forEachIndexed { index, button ->
                val choice = challenge.choices[index]
                button.text = choice.toString()
                button.setOnClickListener {
                    if (challenge.isCorrect(choice)) {
                        dialog.dismiss()
                        onPassed()
                    } else {
                        errorView.visibility = View.VISIBLE
                        challenge = ParentGateChallenge.generate()
                        bindChallenge()
                    }
                }
            }
        }

        bindChallenge()
        dialog.show()
    }

    private fun openPlayStore() {
        val marketIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=$packageName"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            startActivity(marketIntent)
        } catch (_: ActivityNotFoundException) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$packageName"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                startActivity(webIntent)
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(this, R.string.about_link_error, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
