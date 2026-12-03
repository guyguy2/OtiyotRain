package com.happypuppy.otiyotrain

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.TextView

/** Privacy statement and credits. Deliberately has no links, so nothing leads a child out of the app. */
class AboutActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_about)
        findViewById<View>(R.id.about_back).setOnClickListener { finish() }
        findViewById<TextView>(R.id.about_version).text =
            getString(R.string.about_version, packageManager.getPackageInfo(packageName, 0).versionName)
        findViewById<TextView>(R.id.about_licenses).text = Credits.LICENSE_FILES.joinToString("\n\n") { name ->
            assets.open("licenses/$name").bufferedReader().use { it.readText() }
        }
    }
}
