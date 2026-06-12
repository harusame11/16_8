package com.example.fastingguardian.util

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.fastingguardian.FastingGuardianApp
import com.example.fastingguardian.data.local.db.entity.UserAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 处理通知中的按钮点击事件。
 */
class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as FastingGuardianApp
        val appName = intent.getStringExtra(NotificationHelper.EXTRA_APP_NAME).orEmpty()
        val manager = context.getSystemService(NotificationManager::class.java)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    NotificationHelper.ACTION_ACKNOWLEDGE -> {
                        manager.cancel(RISK_WARNING_NOTIFICATION_ID)
                        app.riskEventRepository.updateLatestUserActionByAppName(
                            appName = appName,
                            action = UserAction.ACKNOWLEDGED,
                            note = "用户确认了禁食提醒"
                        )
                    }

                    NotificationHelper.ACTION_RECORD_CRAVING -> {
                        manager.cancel(RISK_WARNING_NOTIFICATION_ID)
                        app.riskEventRepository.recordCraving(
                            packageName = "",
                            appName = appName
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        const val RISK_WARNING_NOTIFICATION_ID = 2001
    }
}
