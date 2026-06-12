package com.example.fastingguardian.util

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager

/**
 * Keeps the guard process perceptible on OEM systems that freeze foreground
 * service processes. The 1x1 overlay is invisible and cannot receive input.
 */
class GuardKeepAliveOverlayController(context: Context) {

    private val appContext = context.applicationContext
    private val windowManager =
        appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var overlayView: View? = null

    fun show() {
        if (!Settings.canDrawOverlays(appContext)) return

        mainHandler.post {
            if (overlayView != null || !Settings.canDrawOverlays(appContext)) return@post

            val view = View(appContext).apply {
                setBackgroundColor(Color.TRANSPARENT)
            }
            val params = WindowManager.LayoutParams(
                1,
                1,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                alpha = 0.01f
            }

            runCatching {
                windowManager.addView(view, params)
                overlayView = view
                Log.d(TAG, "Keep-alive overlay attached")
            }.onFailure { error ->
                Log.e(TAG, "Failed to attach keep-alive overlay", error)
            }
        }
    }

    fun close() {
        mainHandler.post {
            overlayView?.let { view ->
                runCatching { windowManager.removeView(view) }
            }
            overlayView = null
        }
    }

    private companion object {
        const val TAG = "GuardKeepAliveOverlay"
    }
}
