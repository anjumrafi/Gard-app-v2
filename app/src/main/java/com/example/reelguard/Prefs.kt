package com.example.reelguard

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class Prefs(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("reelguard", Context.MODE_PRIVATE)

    var cooldownMin: Int
        get() = sp.getInt("cd", 5)
        set(v) = sp.edit().putInt("cd", v.coerceIn(1, 240)).apply()

    /** Seconds of continuous reel watching allowed before lock (0 = instant). */
    var graceSec: Int
        get() = sp.getInt("grace", 0)
        set(v) = sp.edit().putInt("grace", v.coerceIn(0, 120)).apply()

    /** true = whole phone locked during countdown; false = only the monitored apps are blocked. */
    var fullLock: Boolean
        get() = sp.getBoolean("full", true)
        set(v) = sp.edit().putBoolean("full", v).apply()

    var cooldownEnd: Long
        get() = sp.getLong("end", 0L)
        set(v) = sp.edit().putLong("end", v).apply()

    fun cooldownActive() = System.currentTimeMillis() < cooldownEnd
    fun remainingMs() = (cooldownEnd - System.currentTimeMillis()).coerceAtLeast(0)

    fun appEnabled(id: String) = sp.getBoolean("app_$id", true)
    fun setAppEnabled(id: String, v: Boolean) = sp.edit().putBoolean("app_$id", v).apply()

    private fun today() = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
    fun triggersToday(): Int = if (sp.getString("day", "") == today()) sp.getInt("count", 0) else 0
    fun addTrigger() {
        val n = triggersToday() + 1
        sp.edit().putString("day", today()).putInt("count", n).apply()
    }
}

data class MonitoredApp(val id: String, val label: String, val packages: List<String>)

val APPS = listOf(
    MonitoredApp("yt", "YouTube (Shorts)", listOf("com.google.android.youtube")),
    MonitoredApp("fb", "Facebook (Reels)", listOf("com.facebook.katana", "com.facebook.lite")),
    MonitoredApp("ig", "Instagram (Reels)", listOf("com.instagram.android")),
    MonitoredApp("tt", "TikTok (whole app)", listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")),
    MonitoredApp("sc", "Snapchat (Spotlight)", listOf("com.snapchat.android")),
)
