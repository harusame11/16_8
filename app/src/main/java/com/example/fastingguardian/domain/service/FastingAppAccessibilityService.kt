package com.example.fastingguardian.domain.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat

/**
 * Receives foreground window changes directly from Android.
 *
 * UsageStats polling remains as a fallback, but some OEMs freeze background
 * processes even while a foreground service is visible. Accessibility events
 * wake the process when the user actually enters another app.
 */
class FastingAppAccessibilityService : AccessibilityService() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastPackageName: String? = null
    private val resolveActiveWindow = Runnable {
        windows
            .firstOrNull { it.isActive }
            ?.root
            ?.packageName
            ?.toString()
            ?.takeIf { it.isNotBlank() }
            ?.let(::dispatchPackageChange)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null ||
            (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
                event.eventType != AccessibilityEvent.TYPE_WINDOWS_CHANGED)
        ) {
            return
        }

        event.packageName
            ?.toString()
            ?.takeIf { it.isNotBlank() }
            ?.let(::dispatchPackageChange)

        // WindowManager may still report the previous active window during the
        // callback. Resolve it again after the transition has settled.
        mainHandler.removeCallbacks(resolveActiveWindow)
        mainHandler.postDelayed(resolveActiveWindow, ACTIVE_WINDOW_SETTLE_MILLIS)
    }

    private fun dispatchPackageChange(packageName: String) {
        if (packageName == lastPackageName) return

        lastPackageName = packageName
        Log.d(TAG, "Active window changed: $packageName")

        val intent = Intent(this, GuardForegroundService::class.java).apply {
            action = GuardForegroundService.ACTION_FOREGROUND_APP_CHANGED
            putExtra(GuardForegroundService.EXTRA_FOREGROUND_PACKAGE, packageName)
        }
        ContextCompat.startForegroundService(this, intent)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d(TAG, "Accessibility foreground monitor connected")
    }

    override fun onInterrupt() = Unit

    private companion object {
        const val TAG = "FastingAccessibility"
        const val ACTIVE_WINDOW_SETTLE_MILLIS = 120L
    }
}
