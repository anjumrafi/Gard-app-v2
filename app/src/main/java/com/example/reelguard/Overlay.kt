package com.example.reelguard

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.CountDownTimer
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/** Full-screen countdown. Has NO close button and swallows Back/touches. */
class Overlay(private val svc: AccessibilityService, private val prefs: Prefs) {
    private val wm = svc.getSystemService(WindowManager::class.java)
    private var view: View? = null
    private var timer: CountDownTimer? = null

    val isShowing get() = view != null

    fun show() {
        if (view != null || !prefs.cooldownActive()) return

        val clock = TextView(svc).apply {
            textSize = 72f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
        }
        val msg = TextView(svc).apply {
            text = "Reels time is over.\nTake a break."
            textSize = 20f; setTextColor(0xFFBBBBBB.toInt()); gravity = Gravity.CENTER
            setPadding(0, 0, 0, 48)
        }
        val box = LinearLayout(svc).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            addView(msg); addView(clock)
        }
        val root = object : FrameLayout(svc) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean = true // swallow Back etc.
        }.apply {
            setBackgroundColor(0xFA000000.toInt())
            isClickable = true
            isFocusableInTouchMode = true
            addView(box, FrameLayout.LayoutParams(-1, -1))
        }

        val lp = WindowManager.LayoutParams(
            -1, -1,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.TRANSLUCENT
        )
        wm.addView(root, lp)
        root.requestFocus()
        view = root

        timer = object : CountDownTimer(prefs.remainingMs(), 1000) {
            override fun onTick(ms: Long) {
                val s = (ms / 1000).toInt()
                clock.text = String.format("%d:%02d", s / 60, s % 60)
            }
            override fun onFinish() = hide()
        }.start()
    }

    fun hide() {
        timer?.cancel(); timer = null
        view?.let { runCatching { wm.removeView(it) } }
        view = null
    }
}
