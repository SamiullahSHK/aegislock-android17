package com.aegislock.security.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.aegislock.security.ui.LockOverlayActivity

/**
 * Monitors foreground package transitions on Android 17 (API 37).
 * Immediately launches the hardware-backed LockOverlayActivity when a locked
 * package enters the foreground and hasn't been authenticated in the current session.
 */
class AppLockMonitorService : AccessibilityService() {

    private val lockedPackages = setOf(
        "com.whatsapp",
        "com.google.android.apps.photos",
        "com.android.settings",
        "com.google.android.gm"
    )
    private var lastAuthenticatedPackage: String? = null

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val packageName = event.packageName?.toString() ?: return

        // Ignore our own lock overlay and system UI
        if (packageName == applicationContext.packageName ||
            packageName == "com.android.systemui") {
            return
        }

        // Check if target app is in the locked vault list
        if (lockedPackages.contains(packageName) && packageName != lastAuthenticatedPackage) {
            val lockIntent = Intent(this, LockOverlayActivity::class.java).apply {
                putExtra("TARGET_PACKAGE", packageName)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
                )
            }
            startActivity(lockIntent)
        }
    }

    override fun onInterrupt() {}
}