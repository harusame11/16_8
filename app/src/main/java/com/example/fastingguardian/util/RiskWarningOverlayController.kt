package com.example.fastingguardian.util

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

class RiskWarningOverlayController(context: Context) {

    private val appContext = context.applicationContext
    private val windowManager =
        appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val overlayHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var overlayView: View? = null

    fun show(
        appName: String,
        timeRemaining: String,
        onConfirmed: () -> Unit
    ): Boolean {
        if (!Settings.canDrawOverlays(appContext)) return false

        overlayHandler.post {
            if (overlayView != null || !Settings.canDrawOverlays(appContext)) return@post

            val root = createOverlayView(appName, timeRemaining) {
                hide()
                onConfirmed()
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
            }

            runCatching {
                windowManager.addView(root, params)
                overlayView = root
                Log.d(TAG, "Risk warning overlay attached")
            }.onFailure { error ->
                overlayView = null
                Log.e(TAG, "Failed to attach risk warning overlay", error)
            }
        }
        return true
    }

    fun hide() {
        overlayHandler.post {
            val view = overlayView ?: return@post
            runCatching { windowManager.removeView(view) }
                .onFailure { error -> Log.w(TAG, "Failed to remove risk warning overlay", error) }
            overlayView = null
            Log.d(TAG, "Risk warning overlay removed")
        }
    }

    fun close() {
        overlayHandler.post {
            overlayView?.let { view ->
                runCatching { windowManager.removeView(view) }
            }
            overlayView = null
        }
    }

    fun isShowing(): Boolean = overlayView != null

    private fun createOverlayView(
        appName: String,
        timeRemaining: String,
        onConfirmed: () -> Unit
    ): View {
        val root = FrameLayout(appContext).apply {
            setBackgroundColor(Color.argb(155, 0, 0, 0))
            isClickable = true
            isFocusable = true
        }

        val panel = LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(20))
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadii = floatArrayOf(
                    dp(18).toFloat(), dp(18).toFloat(),
                    dp(18).toFloat(), dp(18).toFloat(),
                    0f, 0f, 0f, 0f
                )
            }
            elevation = dp(12).toFloat()
        }

        panel.addView(TextView(appContext).apply {
            text = "现在是禁食时间"
            textSize = 22f
            setTextColor(Color.rgb(178, 42, 42))
            setTypeface(typeface, Typeface.BOLD)
        })
        panel.addView(TextView(appContext).apply {
            text = "你正在打开 $appName。距离进食窗口还有 $timeRemaining。"
            textSize = 16f
            setTextColor(Color.rgb(35, 35, 35))
            setPadding(0, dp(10), 0, dp(6))
        })
        panel.addView(TextView(appContext).apply {
            text = "请先确认你确实要继续浏览。关闭提示前，当前 App 无法操作。"
            textSize = 14f
            setTextColor(Color.rgb(95, 95, 95))
            setPadding(0, 0, 0, dp(16))
        })
        panel.addView(Button(appContext).apply {
            text = "我已了解，继续浏览"
            isAllCaps = false
            setTextColor(Color.WHITE)
            textSize = 16f
            background = GradientDrawable().apply {
                setColor(Color.rgb(190, 53, 53))
                cornerRadius = dp(8).toFloat()
            }
            setOnClickListener { onConfirmed() }
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(52)
        ))

        root.addView(panel, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM
        ))
        return root
    }

    private fun dp(value: Int): Int =
        (value * appContext.resources.displayMetrics.density).toInt()

    private companion object {
        const val TAG = "RiskWarningOverlay"
    }
}
