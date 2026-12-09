package com.example.reelguard

import android.view.accessibility.AccessibilityNodeInfo

/**
 * Heuristic detection of Reels / Shorts screens using view ids and the selected tab.
 * Apps change these ids in updates -> tweak the lists below if detection stops working.
 */
object Detector {
    class Rule(val idKeys: List<String>, val tabKeys: List<String>, val wholeApp: Boolean = false)

    private val youtube = Rule(
        idKeys = listOf("reel_recycler", "reel_player_page_container", "reel_watch_fragment", "shorts_player"),
        tabKeys = listOf("shorts")
    )
    private val facebook = Rule(
        idKeys = listOf("reels_viewer", "reel_viewer", "fbreels", "reels_tab_content"),
        tabKeys = listOf("reels")
    )
    private val instagram = Rule(
        idKeys = listOf("clips_viewer", "clips_swipe", "clips_video_container", "reel_viewer"),
        tabKeys = listOf("reels", "clips")
    )
    private val snapchat = Rule(idKeys = listOf("spotlight"), tabKeys = listOf("spotlight"))
    private val tiktok = Rule(emptyList(), emptyList(), wholeApp = true)

    val rules: Map<String, Rule> = mapOf(
        "com.google.android.youtube" to youtube,
        "com.facebook.katana" to facebook,
        "com.facebook.lite" to facebook,
        "com.instagram.android" to instagram,
        "com.snapchat.android" to snapchat,
        "com.zhiliaoapp.musically" to tiktok,
        "com.ss.android.ugc.trill" to tiktok,
    )

    fun isReels(pkg: String, root: AccessibilityNodeInfo?): Boolean {
        val r = rules[pkg] ?: return false
        if (r.wholeApp) return true
        root ?: return false
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < 700) {
            val n = queue.removeFirst()
            visited++
            val id = n.viewIdResourceName?.lowercase()
            if (id != null && r.idKeys.any { id.contains(it) }) return true
            if (n.isSelected) {
                val t = (n.contentDescription ?: n.text)?.toString()?.lowercase().orEmpty()
                if (t.isNotEmpty() && r.tabKeys.any { t.contains(it) }) return true
            }
            for (i in 0 until n.childCount) n.getChild(i)?.let { queue.add(it) }
        }
        return false
    }
}
