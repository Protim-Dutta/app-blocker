package com.appblocker.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import com.appblocker.data.BlockedAppsStore
import com.appblocker.ui.BlockOverlayActivity

class AppBlockerAccessibilityService : AccessibilityService() {

    private var lastBlockedPkg: String? = null
    private var lastLaunchElapsedMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        BlockedAppsStore.init(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val packageName = event.packageName?.toString() ?: return
        if (packageName == this.packageName) return
        if (packageName == "com.android.systemui") return

        BlockedAppsStore.init(this)
        val blockedSince = BlockedAppsStore.getBlockedSince(packageName) ?: return

        // Small debounce prevents rapid duplicate launches from consecutive window events
        val now = SystemClock.elapsedRealtime()
        if (packageName == lastBlockedPkg && now - lastLaunchElapsedMs < 350L) {
            return
        }
        lastBlockedPkg = packageName
        lastLaunchElapsedMs = now

        val overlayIntent = Intent(this, BlockOverlayActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_NO_HISTORY or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            )
            putExtra(BlockOverlayActivity.EXTRA_PACKAGE_NAME, packageName)
            putExtra(BlockOverlayActivity.EXTRA_BLOCKED_SINCE, blockedSince)
        }
        startActivity(overlayIntent)
    }

    override fun onInterrupt() {
        // No-op: service only reacts to window state changes.
    }
}
