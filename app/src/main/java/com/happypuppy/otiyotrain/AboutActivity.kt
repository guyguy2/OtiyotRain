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
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.InputFilter
import android.text.InputType
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.happypuppy.otiyotrain.sim.ParentGateChallenge
import com.happypuppy.otiyotrain.sim.ParentGateOutcome
import com.happypuppy.otiyotrain.sim.ParentGateSession

/**
 * Privacy statement, credits, and studio colophon.
 * The external Play Store rating link is behind a parent gate for Families Policy compliance;
 * open-source licenses open locally in [LicensesActivity].
 */
class AboutActivity : Activity() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var parentGateDialog: AlertDialog? = null
    private var parentGateSession: ParentGateSession? = null
    private var parentGateInput: EditText? = null
    private var cooldownRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_about)
        findViewById<View>(R.id.about_back).setOnClickListener { finish() }
        findViewById<TextView>(R.id.about_version).text =
            getString(R.string.about_version, readFullVersionInfo())
        findViewById<View>(R.id.about_rate).setOnClickListener {
            showParentGate(ParentGateSession(), initialInput = "") { openPlayStore() }
        }
        findViewById<View>(R.id.about_open_licenses).setOnClickListener {
            startActivity(Intent(this, LicensesActivity::class.java))
        }

        if (savedInstanceState?.getBoolean(KEY_GATE_OPEN, false) == true) {
            val left = savedInstanceState.getInt(KEY_GATE_LEFT, 6)
            val right = savedInstanceState.getInt(KEY_GATE_RIGHT, 7)
            val wrongAttempts = savedInstanceState.getInt(KEY_GATE_WRONG_ATTEMPTS, 0)
            val remainingCooldown = savedInstanceState.getLong(KEY_GATE_COOLDOWN_REMAINING, 0L)
            val savedInput = savedInstanceState.getString(KEY_GATE_INPUT, "")
            val cooldownUntil = if (remainingCooldown > 0L) {
                SystemClock.uptimeMillis() + remainingCooldown
            } else {
                0L
            }
            val restored = ParentGateSession(
                initialChallenge = ParentGateChallenge.fromFactors(left, right),
                initialWrongAttempts = wrongAttempts,
                initialCooldownUntilMs = cooldownUntil,
            )
            showParentGate(restored, initialInput = savedInput) { openPlayStore() }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        val session = parentGateSession
        if (parentGateDialog?.isShowing == true && session != null) {
            outState.putBoolean(KEY_GATE_OPEN, true)
            outState.putInt(KEY_GATE_LEFT, session.challenge.left)
            outState.putInt(KEY_GATE_RIGHT, session.challenge.right)
            outState.putInt(KEY_GATE_WRONG_ATTEMPTS, session.wrongAttempts)
            outState.putLong(
                KEY_GATE_COOLDOWN_REMAINING,
                session.remainingCooldownMs(SystemClock.uptimeMillis()),
            )
            outState.putString(KEY_GATE_INPUT, parentGateInput?.text?.toString().orEmpty())
        }
    }

    override fun onDestroy() {
        cancelCooldownCallback()
        parentGateDialog?.setOnDismissListener(null)
        parentGateDialog?.dismiss()
        parentGateDialog = null
        parentGateSession = null
        parentGateInput = null
        super.onDestroy()
    }

    private fun cancelCooldownCallback() {
        cooldownRunnable?.let { mainHandler.removeCallbacks(it) }
        cooldownRunnable = null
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

    private fun showParentGate(
        session: ParentGateSession,
        initialInput: String,
        onPassed: () -> Unit,
    ) {
        if (parentGateDialog?.isShowing == true || isFinishing || isDestroyed) return
        parentGateSession = session

        val density = resources.displayMetrics.density
        val padH = (24f * density).toInt()
        val padV = (12f * density).toInt()
        val minButtonHeight = (48f * density).toInt()

        val scrollView = ScrollView(this).apply {
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
        }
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
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }

        val answerInput = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            imeOptions = EditorInfo.IME_ACTION_DONE
            filters = arrayOf(InputFilter.LengthFilter(3))
            setHint(R.string.parent_gate_answer_hint)
            textSize = 20f
            setTextColor(Color.parseColor("#2B2250"))
            minHeight = minButtonHeight
            setText(initialInput)
            setSelection(text.length)
        }
        parentGateInput = answerInput

        val submitButton = Button(this).apply {
            setText(R.string.parent_gate_submit)
            minHeight = minButtonHeight
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = (10f * density).toInt()
            }
        }

        val errorView = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.parseColor("#B00020"))
            setPadding(0, (8f * density).toInt(), 0, 0)
            visibility = View.GONE
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }

        container.addView(subtitle)
        container.addView(questionView)
        container.addView(answerInput)
        container.addView(submitButton)
        container.addView(errorView)
        scrollView.addView(container)

        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.parent_gate_title)
            .setView(scrollView)
            .setNegativeButton(R.string.parent_gate_cancel, null)
            .create()
        parentGateDialog = dialog

        fun bindChallenge() {
            val challenge = session.challenge
            questionView.text = getString(R.string.parent_gate_question, challenge.left, challenge.right)
        }

        fun applyCooldownUi(remainingMs: Long) {
            cancelCooldownCallback()
            if (remainingMs <= 0L) {
                submitButton.isEnabled = true
                answerInput.isEnabled = true
                return
            }
            submitButton.isEnabled = false
            answerInput.isEnabled = false
            val unlock = Runnable {
                cooldownRunnable = null
                if (!isFinishing && !isDestroyed && parentGateDialog?.isShowing == true) {
                    submitButton.isEnabled = true
                    answerInput.isEnabled = true
                    answerInput.requestFocus()
                }
            }
            cooldownRunnable = unlock
            mainHandler.postDelayed(unlock, remainingMs)
        }

        fun handleSubmit() {
            val now = SystemClock.uptimeMillis()
            when (val outcome = session.submit(answerInput.text.toString(), now)) {
                ParentGateOutcome.Passed -> {
                    dialog.dismiss()
                    onPassed()
                }
                ParentGateOutcome.InvalidInput -> {
                    errorView.text = getString(R.string.parent_gate_enter_number)
                    errorView.visibility = View.VISIBLE
                }
                is ParentGateOutcome.CoolingDown -> {
                    errorView.text = getString(R.string.parent_gate_wait)
                    errorView.visibility = View.VISIBLE
                    applyCooldownUi(outcome.remainingMs)
                }
                is ParentGateOutcome.Retry -> {
                    answerInput.setText("")
                    bindChallenge()
                    // Include the distinct new question so TalkBack polite live region re-announces on every miss.
                    errorView.text = getString(
                        R.string.parent_gate_wrong_retry,
                        outcome.nextChallenge.left,
                        outcome.nextChallenge.right,
                    )
                    errorView.visibility = View.VISIBLE
                    applyCooldownUi(outcome.cooldownUntilMs - now)
                }
                ParentGateOutcome.LockedOut -> {
                    dialog.dismiss()
                    Toast.makeText(this, R.string.parent_gate_locked_out, Toast.LENGTH_SHORT).show()
                }
            }
        }

        submitButton.setOnClickListener { handleSubmit() }
        answerInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                handleSubmit()
                true
            } else {
                false
            }
        }
        dialog.setOnDismissListener {
            cancelCooldownCallback()
            if (parentGateDialog === dialog) {
                parentGateDialog = null
                parentGateSession = null
                parentGateInput = null
            }
        }

        bindChallenge()
        val remaining = session.remainingCooldownMs(SystemClock.uptimeMillis())
        if (remaining > 0L) {
            errorView.text = getString(R.string.parent_gate_wait)
            errorView.visibility = View.VISIBLE
            applyCooldownUi(remaining)
        }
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

    private companion object {
        const val KEY_GATE_OPEN = "parent_gate_open"
        const val KEY_GATE_LEFT = "parent_gate_left"
        const val KEY_GATE_RIGHT = "parent_gate_right"
        const val KEY_GATE_WRONG_ATTEMPTS = "parent_gate_wrong_attempts"
        const val KEY_GATE_COOLDOWN_REMAINING = "parent_gate_cooldown_remaining"
        const val KEY_GATE_INPUT = "parent_gate_input"
    }
}
