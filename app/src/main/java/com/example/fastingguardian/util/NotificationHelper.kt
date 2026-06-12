package com.example.fastingguardian.util

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.fastingguardian.FastingGuardianApp
import com.example.fastingguardian.MainActivity

object NotificationHelper {

    private const val GUARD_SERVICE_NOTIFICATION_ID = 1001
    private const val RISK_WARNING_NOTIFICATION_ID = 2001
    private const val PERMISSION_ALERT_NOTIFICATION_ID = 3001
    private const val SERVICE_INTERRUPTED_NOTIFICATION_ID = 4001
    private const val TAG = "NotificationHelper"

    /**
     * 创建守护服务常驻通知。
     */
    fun buildGuardServiceNotification(
        context: Context,
        fastingState: FastingState,
        timeRemaining: String
    ): Notification {
        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(context, FastingGuardianApp.CHANNEL_GUARD_SERVICE)
            .setSmallIcon(android.R.drawable.ic_lock_idle_low_battery) // TODO: 替换为自定义图标
            .setContentTitle("禁食守护运行中")
            .setContentText(
                if (fastingState == FastingState.FASTING) {
                    "当前处于禁食期，距离进食窗口还有 $timeRemaining"
                } else {
                    "当前处于进食期，距离禁食窗口还有 $timeRemaining"
                }
            )
            .setOngoing(true)
            .setContentIntent(openIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    /**
     * 发送风险提醒通知。
     */
    fun sendRiskWarningNotification(
        context: Context,
        appName: String,
        riskLevel: String,
        timeRemaining: String
    ): Boolean {
        if (!canPostNotifications(context)) {
            Log.w(TAG, "Skip risk warning notification: POST_NOTIFICATIONS not granted")
            return false
        }

        val manager = context.getSystemService(NotificationManager::class.java)

        // 按钮：我知道了
        val acknowledgeIntent = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_ACKNOWLEDGE
                putExtra(EXTRA_APP_NAME, appName)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // 按钮：打开禁食页
        val openFastingPageIntent = PendingIntent.getActivity(
            context,
            1,
            Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_NAVIGATE_TO, "warning_detail")
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // 按钮：记录一次冲动
        val recordCravingIntent = PendingIntent.getBroadcast(
            context,
            2,
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_RECORD_CRAVING
                putExtra(EXTRA_APP_NAME, appName)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val contentText = when (riskLevel) {
            "HIGH" -> "当前处于禁食期，这个App可能导致冲动点餐。建议立即退出。"
            "MEDIUM" -> "当前处于禁食期，这个App可能增加进食欲望。请确认是否真的需要打开。"
            else -> "当前处于禁食期，请注意保持计划。"
        }

        val notification = NotificationCompat.Builder(context, FastingGuardianApp.CHANNEL_RISK_WARNING)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("现在是禁食时间")
            .setContentText("你正在打开$appName。$contentText 距离进食窗口还有$timeRemaining。")
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText("你正在打开$appName。$contentText\n\n距离进食窗口还有$timeRemaining。先离开App，喝水或做10次深呼吸。"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .addAction(0, "我知道了", acknowledgeIntent)
            .addAction(0, "打开禁食页", openFastingPageIntent)
            .addAction(0, "记录一次冲动", recordCravingIntent)
            .build()

        manager.notify(RISK_WARNING_NOTIFICATION_ID, notification)
        return true
    }

    /**
     * 发送权限异常通知。
     */
    fun sendPermissionAlertNotification(context: Context) {
        if (!canPostNotifications(context)) {
            Log.w(TAG, "Skip permission alert notification: POST_NOTIFICATIONS not granted")
            return
        }

        val manager = context.getSystemService(NotificationManager::class.java)

        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_NAVIGATE_TO, "permission_guide")
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, FastingGuardianApp.CHANNEL_PERMISSION_ALERT)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("禁食守护需要重新开启权限")
            .setContentText("使用情况访问权限已关闭，守护无法检测外卖和购物App。")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .addAction(0, "去开启", openIntent)
            .build()

        manager.notify(PERMISSION_ALERT_NOTIFICATION_ID, notification)
    }

    /**
     * 发送服务中断提醒通知。
     */
    fun sendServiceInterruptedNotification(context: Context) {
        if (!canPostNotifications(context)) {
            Log.w(TAG, "Skip service interrupted notification: POST_NOTIFICATIONS not granted")
            return
        }

        val manager = context.getSystemService(NotificationManager::class.java)

        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, FastingGuardianApp.CHANNEL_SERVICE_INTERRUPTED)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("禁食守护可能已中断")
            .setContentText("为了继续守护禁食计划，请重新开启守护服务。")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .addAction(0, "重新开启", openIntent)
            .build()

        manager.notify(SERVICE_INTERRUPTED_NOTIFICATION_ID, notification)
    }

    /**
     * 取消所有风险提醒通知。
     */
    fun cancelRiskWarnings(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.cancel(RISK_WARNING_NOTIFICATION_ID)
    }

    // ---- Notification Action Receiver 常量 ----

    const val ACTION_ACKNOWLEDGE = "com.example.fastingguardian.ACTION_ACKNOWLEDGE"
    const val ACTION_RECORD_CRAVING = "com.example.fastingguardian.ACTION_RECORD_CRAVING"
    const val EXTRA_APP_NAME = "extra_app_name"

    private fun canPostNotifications(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
    }
}
