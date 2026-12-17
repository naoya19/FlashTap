package com.example.flashtap

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class FlashTapService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var clicks = 0

    private val tick = object : Runnable {
        override fun run() {
            val now = System.currentTimeMillis()
            val a = armed ?: return
            if (now > a.startAt + WINDOW_MS || clicks >= MAX_CLICKS) {
                armed = null
                return
            }
            if (now >= a.startAt) tapOnce(a.keywords)
            handler.postDelayed(this, if (now >= a.startAt) 40L else 5L)
        }
    }

    override fun onServiceConnected() {
        instance = this
    }

    override fun onDestroy() {
        instance = null
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    fun arm(startAt: Long, keywords: List<String>) {
        handler.removeCallbacks(tick)
        clicks = 0
        armed = Armed(startAt, keywords)
        handler.post(tick)
    }

    fun disarm() {
        armed = null
        handler.removeCallbacks(tick)
    }

    private fun tapOnce(keywords: List<String>) {
        val root = rootInActiveWindow ?: return
        for (k in keywords) {
            for (node in root.findAccessibilityNodeInfosByText(k)) {
                if (clickAncestor(node)) {
                    clicks++
                    return
                }
            }
        }
    }

    private fun clickAncestor(start: AccessibilityNodeInfo): Boolean {
        var n: AccessibilityNodeInfo? = start
        while (n != null) {
            if (n.isClickable && n.isEnabled) return n.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            n = n.parent
        }
        return false
    }

    class Armed(val startAt: Long, val keywords: List<String>)

    companion object {
        // shortcut: uses the phone clock, so sync it (Settings > automatic time) before use
        @Volatile var instance: FlashTapService? = null
        @Volatile var armed: Armed? = null
        const val WINDOW_MS = 20_000L  // stop trying 20s after the start time
        const val MAX_CLICKS = 6       // buy now, confirm, place order, with spare
    }
}
