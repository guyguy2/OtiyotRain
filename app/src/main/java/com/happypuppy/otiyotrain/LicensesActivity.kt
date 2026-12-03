package com.happypuppy.otiyotrain

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.TextView

/** Displays bundled third-party open-source license texts. */
class LicensesActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_licenses)
        findViewById<View>(R.id.licenses_back).setOnClickListener { finish() }
        findViewById<TextView>(R.id.licenses_text).text = Credits.LICENSE_FILES.joinToString("\n\n") { name ->
            assets.open("licenses/$name").bufferedReader().use { it.readText() }
        }
    }
}
