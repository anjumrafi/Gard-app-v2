package com.example.reelguard

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.accessibility.AccessibilityManager
import android.accessibilityservice.AccessibilityServiceInfo
import android.widget.*

class MainActivity : Activity() {
    private lateinit var prefs: Prefs
    private lateinit var status: TextView
    private lateinit var today: TextView

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        prefs = Prefs(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(48, 64, 48, 64)
        }
        setContentView(ScrollView(this).apply { addView(col) })

        fun label(t: String, size: Float = 16f) = TextView(this).apply {
            text = t; textSize = size; setPadding(0, 24, 0, 8)
        }

        col.addView(label("ReelGuard", 28f))
        status = label("")
        col.addView(status)
        col.addView(Button(this).apply {
            text = "1. Enable accessibility service"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        })
        col.addView(Button(this).apply {
            text = "If greyed out: App info > ⋮ > Allow restricted settings"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
            }
        })

        col.addView(label("Countdown (minutes)"))
        col.addView(numberField(prefs.cooldownMin) { prefs.cooldownMin = it })
        col.addView(label("Grace: seconds of reels allowed before lock (0 = instant)"))
        col.addView(numberField(prefs.graceSec) { prefs.graceSec = it })

        col.addView(Switch(this).apply {
            text = "Lock whole phone during countdown (off = block only reel apps)"
            isChecked = prefs.fullLock
            setOnCheckedChangeListener { _, v -> prefs.fullLock = v }
        })

        col.addView(label("Apps to monitor"))
        APPS.forEach { app ->
            col.addView(CheckBox(this).apply {
                text = app.label
                isChecked = prefs.appEnabled(app.id)
                setOnCheckedChangeListener { _, v -> prefs.setAppEnabled(app.id, v) }
            })
        }

        today = label("")
        col.addView(today)
        col.addView(Button(this).apply {
            text = "Test: start countdown now"
            setOnClickListener {
                prefs.cooldownEnd = System.currentTimeMillis() + prefs.cooldownMin * 60_000L
                Toast.makeText(context, "Countdown started - switch to another app", Toast.LENGTH_LONG).show()
            }
        })
    }

    private fun numberField(initial: Int, onChange: (Int) -> Unit) = EditText(this).apply {
        inputType = InputType.TYPE_CLASS_NUMBER
        setText(initial.toString())
        setOnFocusChangeListener { _, focused ->
            if (!focused) text.toString().toIntOrNull()?.let(onChange)
        }
    }

    override fun onPause() { super.onPause(); currentFocus?.clearFocus() }

    override fun onResume() {
        super.onResume()
        val am = getSystemService(AccessibilityManager::class.java)
        val on = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { it.resolveInfo.serviceInfo.packageName == packageName }
        status.text = if (on) "Status: ACTIVE ✅" else "Status: NOT enabled ❌"
        today.text = "Times triggered today: ${prefs.triggersToday()}"
    }
}
