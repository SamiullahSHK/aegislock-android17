package com.aegislock.security.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.aegislock.security.camera.IntruderCameraCapture

class LockOverlayActivity : AppCompatActivity() {

    private lateinit var cameraCapture: IntruderCameraCapture
    private var failedAttempts = 0
    private val masterPin = "1234"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Allow this Activity to appear over the system Lock Screen (Android 17 Keyguard)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        cameraCapture = IntruderCameraCapture(this)

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), 101)
        }

        val isDeviceScreenLock = intent.getBooleanExtra("IS_DEVICE_SCREEN_LOCK", false)
        val targetPkg = intent.getStringExtra("TARGET_PACKAGE")
            ?: if (isDeviceScreenLock) "DEVICE_SCREEN_LOCK" else "Vault"

        // If triggered automatically by DeviceAdminReceiver on wrong system lockscreen PIN
        if (intent.getBooleanExtra("AUTO_CAPTURE_INTRUDER", false)) {
            cameraCapture.captureIntruderPhoto(this, targetPkg, "SYSTEM_KEYGUARD_FAIL") {
                finish()
            }
            return
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(64, 120, 64, 64)
        }

        val headerLabel = if (isDeviceScreenLock) {
            "AegisLock Screen Lock • Unlock Phone"
        } else {
            "AegisLock App Guard • Protected: " + targetPkg
        }

        val title = TextView(this).apply {
            text = headerLabel
            textSize = 20f
        }
        val pinInput = EditText(this).apply {
            hint = "Enter 4-Digit PIN (Default: 1234)"
        }
        val unlockBtn = Button(this).apply {
            text = if (isDeviceScreenLock) "Unlock Phone Screen" else "Unlock Protected App"
            setOnClickListener {
                val entered = pinInput.text.toString()
                if (entered == masterPin) {
                    finish()
                } else {
                    failedAttempts++
                    pinInput.text.clear()
                    // Only show a standard invalid PIN message so the intruder is never alerted
                    Toast.makeText(context, "Invalid PIN. Please try again.", Toast.LENGTH_SHORT).show()
                    // Silently capture and store the front-camera photo in internal vault storage
                    cameraCapture.captureIntruderPhoto(this@LockOverlayActivity, targetPkg, entered) { _ ->
                        // Saved silently in background without any UI notification
                    }
                }
            }
        }

        layout.addView(title)
        layout.addView(pinInput)
        layout.addView(unlockBtn)
        setContentView(layout)
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraCapture.shutdown()
    }
}