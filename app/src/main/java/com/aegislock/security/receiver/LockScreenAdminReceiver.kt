package com.aegislock.security.receiver

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.UserHandle
import android.util.Log
import com.aegislock.security.ui.LockOverlayActivity

/**
 * 1. Captures system-wide lockscreen failed attempts (when someone tries to unlock
 *    the phone itself with a wrong PIN, Pattern, or Password).
 * 2. Listens for ACTION_SCREEN_OFF so AegisLock can also present a full-screen
 *    custom Keyguard Screen Lock overlay on phone wake.
 */
class LockScreenAdminReceiver : DeviceAdminReceiver() {

    override fun onPasswordFailed(context: Context, intent: Intent, user: UserHandle) {
        super.onPasswordFailed(context, intent, user)

        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val failedAttempts = dpm.currentFailedPasswordAttempts

        Log.w("AegisLock", "System Lockscreen failed attempt #${failedAttempts}")

        if (failedAttempts >= 1) {
            val captureIntent = Intent(context, LockOverlayActivity::class.java).apply {
                putExtra("AUTO_CAPTURE_INTRUDER", true)
                putExtra("IS_DEVICE_SCREEN_LOCK", true)
                putExtra("TARGET_PACKAGE", "DEVICE_SCREEN_LOCK")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            context.startActivity(captureIntent)
        }
    }

    override fun onPasswordSucceeded(context: Context, intent: Intent, user: UserHandle) {
        super.onPasswordSucceeded(context, intent, user)
        Log.i("AegisLock", "Device screen unlocked successfully by owner.")
    }
}

/**
 * BroadcastReceiver registered by the foreground service to trigger the AegisLock
 * Custom Screen Lock whenever the user turns off the screen or wakes the device.
 */
class ScreenOffLockReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_SCREEN_OFF) {
            val screenLockIntent = Intent(context, LockOverlayActivity::class.java).apply {
                putExtra("IS_DEVICE_SCREEN_LOCK", true)
                putExtra("TARGET_PACKAGE", "DEVICE_SCREEN_LOCK")
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
                )
            }
            context.startActivity(screenLockIntent)
        }
    }
}