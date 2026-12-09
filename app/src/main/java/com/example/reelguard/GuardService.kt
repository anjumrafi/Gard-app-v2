package com.example.reelguard

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class GuardService : AccessibilityService() {
    private lateinit var prefs: Prefs
    private lateinit var overlay: Overlay
    private var reelsSince = 0L
    private var lastCheck = 0L

    override fun onServiceConnected() {
        prefs = Prefs(this)
        overlay = Overlay(this, prefs)
        // Survives reboot / service restart: countdown is stored as an end timestamp.
        if (prefs.cooldownActive() && prefs.fullLock) overlay.show()
    }

    private fun monitoredPackages(): Set<String> =
        APPS.filter { prefs.appEnabled(it.id) }.flatMap { it.packages }.toSet()

    override fun onAccessibilityEvent(e: AccessibilityEvent) {
        val pkg = e.packageName?.toString() ?: return
        if (pkg == packageName) return
        val monitored = pkg in monitoredPackages()

        // ---- Cooldown running ----
        if (prefs.cooldownActive()) {
            if (monitored) {
                performGlobalAction(GLOBAL_ACTION_HOME)
                overlay.show()
            } else if (prefs.fullLock) {
                overlay.show()
            } else if (e.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
                overlay.hide() // non-strict mode: only block the reel apps
            }
            return
        }
        if (overlay.isShowing) overlay.hide()

        // ---- Watching for Reels ----
        if (!monitored) { reelsSince = 0; return }
        val now = System.currentTimeMillis()
        if (now - lastCheck < 400) return
        lastCheck = now

        if (Detector.isReels(pkg, rootInActiveWindow)) {
            if (reelsSince == 0L) reelsSince = now
            if (now - reelsSince >= prefs.graceSec * 1000L) trigger()
        } else {
            reelsSince = 0
        }
    }

    private fun trigger() {
        reelsSince = 0
        prefs.addTrigger()
        prefs.cooldownEnd = System.currentTimeMillis() + prefs.cooldownMin * 60_000L
        performGlobalAction(GLOBAL_ACTION_HOME) // closes the app's screen
        overlay.show()
    }

    override fun onInterrupt() {}
    override fun onDestroy() { if (::overlay.isInitialized) overlay.hide(); super.onDestroy() }
}
