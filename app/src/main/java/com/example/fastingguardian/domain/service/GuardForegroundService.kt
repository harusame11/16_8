package com.example.fastingguardian.domain.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.fastingguardian.FastingGuardianApp
import com.example.fastingguardian.MainActivity
import com.example.fastingguardian.data.local.db.entity.MonitoredAppEntity
import com.example.fastingguardian.data.local.db.entity.RiskLevel
import com.example.fastingguardian.util.FastingState
import com.example.fastingguardian.util.GuardKeepAliveOverlayController
import com.example.fastingguardian.util.NotificationHelper
import com.example.fastingguardian.util.PermissionHelper
import com.example.fastingguardian.util.RiskWarningOverlayController
import com.example.fastingguardian.util.TimeCalculator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * 前台守护服务。
 * 在禁食期间持续检测用户是否打开外卖/购物类 App，发现后发送提醒通知。
 */
class GuardForegroundService : Service() {

    private var monitorThread: HandlerThread? = null
    private var monitorHandler: Handler? = null
    private var monitoring = false
    private lateinit var monitor: UsageStatsMonitor
    private lateinit var warningOverlay: RiskWarningOverlayController
    private lateinit var keepAliveOverlay: GuardKeepAliveOverlayController

    // 提醒冷却：packageName -> 上次提醒时间
    private val lastWarningTime = mutableMapOf<String, Long>()

    @Volatile
    private var acknowledgedPackage: String? = null

    private var lastForegroundEventTimestamp: Long = System.currentTimeMillis()
    private var lastObservedForegroundPackage: String? = null

    companion object {
        const val TAG = "GuardForegroundService"
        const val NOTIFICATION_ID = 1001
        const val ACTION_STOP = "com.example.fastingguardian.STOP_SERVICE"
        const val ACTION_OPEN = "com.example.fastingguardian.OPEN_APP"
        const val ACTION_FOREGROUND_APP_CHANGED =
            "com.example.fastingguardian.FOREGROUND_APP_CHANGED"
        const val EXTRA_FOREGROUND_PACKAGE = "foreground_package"

        @Volatile
        var isRunning: Boolean = false
            private set

        // 检测间隔（毫秒）
        const val INTERVAL_FASTING = 1_000L      // 禁食期：1 秒
        const val INTERVAL_EATING = 30_000L       // 进食期：30 秒
        const val INTERVAL_SCREEN_OFF = 30_000L   // 屏幕关闭：30 秒
        const val INTERVAL_POWER_SAVE = 15_000L   // 省电模式：15 秒

        // 提醒冷却（毫秒）
        const val COOLDOWN_DEFAULT = 5 * 60 * 1000L // 5 分钟
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        monitor = UsageStatsMonitor(this)
        warningOverlay = RiskWarningOverlayController(this)
        keepAliveOverlay = GuardKeepAliveOverlayController(this)
        Log.d(TAG, "Service created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                // 不直接停止，发送通知引导进入关闭流程
                val closeIntent = Intent(this, MainActivity::class.java).apply {
                    putExtra(MainActivity.EXTRA_NAVIGATE_TO, "close_guard")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(closeIntent)
                return START_NOT_STICKY
            }
        }

        if (intent?.action == ACTION_FOREGROUND_APP_CHANGED) {
            val guardEnabled = runCatching {
                val app = applicationContext as FastingGuardianApp
                runBlocking { app.guardRepository.settingsFlow.first().guardEnabled }
            }.getOrDefault(false)
            if (!guardEnabled) {
                stopSelf(startId)
                return START_NOT_STICKY
            }
        }

        val notification = buildGuardNotification()
        startForeground(NOTIFICATION_ID, notification)
        keepAliveOverlay.show()

        startMonitoring()
        if (intent?.action == ACTION_FOREGROUND_APP_CHANGED) {
            intent.getStringExtra(EXTRA_FOREGROUND_PACKAGE)
                ?.takeIf { it.isNotBlank() }
                ?.let(::requestImmediateCheck)
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stopMonitoring()
        warningOverlay.close()
        keepAliveOverlay.close()
        isRunning = false
        Log.d(TAG, "Service destroyed")
        super.onDestroy()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        // 最近任务划掉时记录
        runCatching {
            val app = applicationContext as FastingGuardianApp
            kotlinx.coroutines.runBlocking {
                app.guardRepository.recordGuardEvent(
                    eventType = com.example.fastingguardian.data.local.db.entity.GuardEventType.SERVICE_KILLED_SUSPECTED,
                    source = "task_removed"
                )
            }
        }
        // 不调用 stopSelf() — 让系统决定是否重启服务
    }

    private fun startMonitoring() {
        if (monitoring && monitorThread?.isAlive == true) return

        stopMonitoring()
        Log.d(TAG, "Starting foreground app monitor")
        monitoring = true
        monitorThread = HandlerThread("fasting-app-monitor").apply { start() }
        monitorHandler = Handler(requireNotNull(monitorThread).looper)

        val monitorTask = object : Runnable {
            override fun run() {
                if (!monitoring) return
                try {
                    runBlocking { performCheck() }
                } catch (error: Throwable) {
                    Log.e(TAG, "Monitor check failed", error)
                } finally {
                    if (monitoring) {
                        monitorHandler?.postDelayed(this, INTERVAL_FASTING)
                    }
                }
            }
        }
        monitorHandler?.post(monitorTask)
    }

    private fun requestImmediateCheck(packageName: String) {
        monitorHandler?.post {
            runCatching {
                runBlocking { performCheck(packageName) }
            }.onFailure { error ->
                Log.e(TAG, "Accessibility-triggered check failed for $packageName", error)
            }
        }
    }

    private suspend fun performCheck(foregroundPackageOverride: String? = null) {
        val app = applicationContext as FastingGuardianApp

        // Accessibility events do not need UsageStats permission. Polling still
        // uses it as a fallback when accessibility monitoring is unavailable.
        if (
            foregroundPackageOverride == null &&
            !PermissionHelper.hasUsageStatsPermission(this)
        ) {
            Log.w(TAG, "Usage stats permission missing; risk monitor skipped")
            // 权限已关闭，发通知提示
            NotificationHelper.sendPermissionAlertNotification(this)
            app.guardRepository.recordGuardEvent(
                eventType = com.example.fastingguardian.data.local.db.entity.GuardEventType.PERMISSION_MISSING
            )
            return
        }

        // 获取当前设置
        val settings = app.guardRepository.settingsFlow.first()
        if (!settings.guardEnabled) {
            Log.d(TAG, "Guard disabled in settings; stopping foreground service")
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }

        // 计算当前禁食状态
        val eatingStart = TimeCalculator.parseTime(settings.eatingStartTime)
        val eatingEnd = TimeCalculator.parseTime(settings.eatingEndTime)
        val currentTime = java.time.LocalTime.now()
        val fastingState = TimeCalculator.calculateFastingState(currentTime, eatingStart, eatingEnd)

        // 非禁食期，降低检测频率
        if (fastingState == FastingState.EATING) {
            Log.d(TAG, "Current time is inside eating window; risk monitor skipped")
            return
        }

        app.monitoredAppRepository.ensureDefaultApps()

        var monitoredApp: MonitoredAppEntity? = null
        var foregroundPackage: String
        var isNewForegroundSession: Boolean

        if (foregroundPackageOverride != null) {
            foregroundPackage = foregroundPackageOverride
            isNewForegroundSession = foregroundPackage != lastObservedForegroundPackage
            if (isNewForegroundSession) {
                lastObservedForegroundPackage = foregroundPackage
                Log.d(TAG, "Accessibility detected new session: $foregroundPackage")
            }
            monitoredApp =
                app.monitoredAppRepository.getEnabledByPackageName(foregroundPackage)
        } else {
            val foregroundEvents = monitor.getForegroundEvents(lastForegroundEventTimestamp)
            foregroundEvents.forEach { event ->
                lastForegroundEventTimestamp = maxOf(lastForegroundEventTimestamp, event.timestamp)
                if (event.packageName != lastObservedForegroundPackage) {
                    lastObservedForegroundPackage = event.packageName
                    Log.d(TAG, "Foreground session changed to ${event.packageName}")
                }
            }

            monitoredApp = foregroundEvents
                .asReversed()
                .firstNotNullOfOrNull { event ->
                    app.monitoredAppRepository.getEnabledByPackageName(event.packageName)
                }

            val eventPackage = monitoredApp?.packageName
            isNewForegroundSession = eventPackage != null

            if (eventPackage != null) {
                foregroundPackage = eventPackage
            } else {
                val polledPackage = monitor.getCurrentForegroundPackage() ?: return
                foregroundPackage = polledPackage

                if (lastObservedForegroundPackage == null) {
                    lastObservedForegroundPackage = polledPackage
                    return
                }

                if (polledPackage != lastObservedForegroundPackage) {
                    lastObservedForegroundPackage = polledPackage
                    isNewForegroundSession = true
                    Log.d(TAG, "Foreground polling detected new session: $polledPackage")
                }
            }
        }

        Log.d(TAG, "Foreground package during fasting: $foregroundPackage")

        if (
            acknowledgedPackage != null &&
            acknowledgedPackage != foregroundPackage
        ) {
            Log.d(TAG, "Confirmed app left foreground; next entry will warn again")
            acknowledgedPackage = null
        }

        if (!isNewForegroundSession) return

        // 检查是否在监控列表中
        if (monitoredApp == null) {
            monitoredApp = app.monitoredAppRepository.getEnabledByPackageName(foregroundPackage)
        }
        val matchedApp = monitoredApp
            ?: run {
                warningOverlay.hide()
                Log.d(TAG, "Foreground package is not monitored: $foregroundPackage")
                return
        }

        warningOverlay.hide()

        // 计算剩余时间
        val timeRemaining = TimeCalculator.formatTimeRemaining(
            TimeCalculator.calculateTimeRemaining(currentTime, eatingStart, eatingEnd, fastingState)
        )

        // 触发提醒
        val riskLevel = when (matchedApp.riskLevel) {
            RiskLevel.HIGH -> "HIGH"
            RiskLevel.MEDIUM -> "MEDIUM"
            RiskLevel.LOW -> "LOW"
        }

        val overlayShown = warningOverlay.show(
            appName = matchedApp.appName,
            timeRemaining = timeRemaining
        ) {
            acknowledgedPackage = foregroundPackage
            Log.d(TAG, "Risk warning acknowledged for $foregroundPackage")
        }

        val now = System.currentTimeMillis()
        if (!overlayShown) {
            val stillCoolingDown = lastWarningTime[foregroundPackage]?.let { lastTime ->
                now - lastTime < COOLDOWN_DEFAULT
            } ?: false
            if (stillCoolingDown) return
        }

        val notificationShown = if (!overlayShown && settings.notificationEnabled) {
            NotificationHelper.sendRiskWarningNotification(
                this,
                matchedApp.appName,
                riskLevel,
                timeRemaining
            )
        } else {
            false
        }
        val warningShown = overlayShown || notificationShown

        if (!warningShown) {
            Log.w(
                TAG,
                "Unable to show warning for $foregroundPackage; overlay permission or notifications unavailable"
            )
        } else {
            Log.d(
                TAG,
                "Risk warning shown for $foregroundPackage (overlay=$overlayShown, notification=$notificationShown)"
            )
        }

        if (!overlayShown) {
            lastWarningTime[foregroundPackage] = now
        }

        // 记录风险事件
        app.riskEventRepository.recordWarning(
            packageName = foregroundPackage,
            appName = matchedApp.appName,
            riskLevel = matchedApp.riskLevel,
            fastingState = true,
            warningShown = warningShown
        )

    }

    private fun stopMonitoring() {
        monitoring = false
        monitorHandler?.removeCallbacksAndMessages(null)
        monitorHandler = null
        monitorThread?.quitSafely()
        monitorThread = null
    }

    private fun buildGuardNotification(): Notification {
        val fastingState = try {
            val app = applicationContext as FastingGuardianApp
            val settings = kotlinx.coroutines.runBlocking { app.guardRepository.settingsFlow.first() }
            val eatingStart = TimeCalculator.parseTime(settings.eatingStartTime)
            val eatingEnd = TimeCalculator.parseTime(settings.eatingEndTime)
            val currentTime = java.time.LocalTime.now()
            TimeCalculator.calculateFastingState(currentTime, eatingStart, eatingEnd)
        } catch (e: Exception) {
            FastingState.FASTING
        }

        // 关闭按钮—不直接停止服务，跳转到关闭确认页
        val closeIntent = PendingIntent.getActivity(
            this,
            2,
            Intent(this, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_NAVIGATE_TO, "close_guard")
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, FastingGuardianApp.CHANNEL_GUARD_SERVICE)
            .setSmallIcon(android.R.drawable.ic_lock_idle_low_battery)
            .setContentTitle("禁食守护运行中")
            .setContentText("当前处于禁食期")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(
                PendingIntent.getActivity(
                    this, 0,
                    Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
            .addAction(
                0,
                "今日记录",
                PendingIntent.getActivity(
                    this, 1,
                    Intent(this, MainActivity::class.java).apply {
                        putExtra(MainActivity.EXTRA_NAVIGATE_TO, "today_record")
                    },
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
            .addAction(0, "关闭守护", closeIntent)
            .build()
    }
}
