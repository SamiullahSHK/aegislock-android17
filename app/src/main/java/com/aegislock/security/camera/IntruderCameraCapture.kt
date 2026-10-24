package com.aegislock.security.camera

import android.content.Context
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Android 17 (API 37) Compliant Silent Front-Camera Intruder Capture.
 * Captures a front-facing photo without rendering a visible viewfinder preview
 * when an unauthorized user enters an invalid PIN/Pattern on the Lock Overlay.
 */
class IntruderCameraCapture(private val context: Context) {

    private val cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    fun captureIntruderPhoto(
        lifecycleOwner: LifecycleOwner,
        targetPackage: String,
        failedPinAttempt: String,
        onSaved: (File) -> Unit
    ) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()

                // Configure low-latency capture without flash or shutter sound
                val imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setFlashMode(ImageCapture.FLASH_MODE_OFF)
                    .build()

                val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA

                // Unbind existing use cases and bind ONLY ImageCapture (no Preview surface)
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    imageCapture
                )

                // Create secure internal storage file
                val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
                    .format(System.currentTimeMillis())
                val vaultDir = File(context.filesDir, "intruder_vault").apply { mkdirs() }
                val photoFile = File(vaultDir, "INTRUDER_${timestamp}_${targetPackage}.jpg")

                val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

                // Trigger capture after brief sensor auto-exposure warmup (250ms)
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    imageCapture.takePicture(
                        outputOptions,
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                Log.i("AegisLock", "Intruder selfie saved: ${photoFile.absolutePath}")
                                cameraProvider.unbindAll()
                                onSaved(photoFile)
                            }

                            override fun onError(exc: ImageCaptureException) {
                                Log.e("AegisLock", "Intruder capture failed: ${exc.message}", exc)
                                cameraProvider.unbindAll()
                            }
                        }
                    )
                }, 250L)

            } catch (e: Exception) {
                Log.e("AegisLock", "CameraX initialization error", e)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun shutdown() {
        cameraExecutor.shutdown()
    }
}