package com.example.wallhabitclone

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class InstaGuardAccessibilityService : AccessibilityService() {

    private val instagramPackage = "com.instagram.android"

    // Prevent spamming BACK due to frequent accessibility events in Reels
    private var lastBackTime = 0L
    private val backCooldownMs = 1000L

    // DM-only mode: allow Reels only if we came from DMs recently
    private var lastDmSeenAtMs = 0L
    private val dmToReelsWindowMs = 6000L  // tweak if needed (4–10s typical)

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.packageName?.toString() != instagramPackage) return

        val sp = getSharedPreferences("settings_sp", MODE_PRIVATE)

        // Master toggle
        val reelsGuardEnabled = sp.getBoolean("reels_guard_enabled", true)
        if (!reelsGuardEnabled) return

        // DM-only toggle
        val dmOnlyEnabled = sp.getBoolean("dm_only_reels_enabled", false)

        val root = rootInActiveWindow ?: return

        // If we are in DMs: mark timestamp and do nothing
        if (isInDMs(root)) {
            lastDmSeenAtMs = System.currentTimeMillis()
            return
        }

        // Reels detected
        if (isInReels(root)) {
            // If DM-only is ON: allow ONLY if we were in DMs very recently
            if (dmOnlyEnabled) {
                val now = System.currentTimeMillis()
                val cameFromDm = (now - lastDmSeenAtMs) <= dmToReelsWindowMs
                if (cameFromDm) {
                    // Allow watching this Reels session (do nothing)
                    return
                }
                // Otherwise block
            }

            // Default blocking behavior (DM-only off OR not from DM)
            val now = System.currentTimeMillis()
            if (now - lastBackTime > backCooldownMs) {
                lastBackTime = now
                performGlobalAction(GLOBAL_ACTION_BACK)
            }
        }
    }

    override fun onInterrupt() {
        // No-op
    }

    private fun isInReels(root: AccessibilityNodeInfo): Boolean {
        return containsAnyText(
            root,
            listOf(
                "Reels",
                "Gefällt mir",
                "Kommentieren",
                "Teilen",
                "Like",
                "Comment",
                "Share"
            )
        )
    }

    private fun isInDMs(root: AccessibilityNodeInfo): Boolean {
        return containsAnyText(
            root,
            listOf(
                "Nachrichten",
                "Direct",
                "Chats",
                "Message",
                "Messages",
                "Inbox",
                "Chat"
            )
        )
    }

    private fun containsAnyText(root: AccessibilityNodeInfo, texts: List<String>): Boolean {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)

        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()

            val text = node.text?.toString()?.lowercase() ?: ""
            val desc = node.contentDescription?.toString()?.lowercase() ?: ""

            if (texts.any { needle ->
                    val n = needle.lowercase()
                    n in text || n in desc
                }) {
                return true
            }

            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }

        return false
    }
}