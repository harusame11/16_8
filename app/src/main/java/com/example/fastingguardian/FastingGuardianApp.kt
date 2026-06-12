package com.example.fastingguardian

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.fastingguardian.data.local.db.AppDatabase
import com.example.fastingguardian.data.local.datastore.UserPreferences
import com.example.fastingguardian.data.repository.GuardRepository
import com.example.fastingguardian.data.repository.MonitoredAppRepository
import com.example.fastingguardian.data.repository.RiskEventRepository

class FastingGuardianApp : Application() {

    lateinit var database: AppDatabase
        private set

    lateinit var userPreferences: UserPreferences
        private set

    lateinit var monitoredAppRepository: MonitoredAppRepository
        private set

    lateinit var riskEventRepository: RiskEventRepository
        private set

    lateinit var guardRepository: GuardRepository
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this

        database = AppDatabase.create(this)
        userPreferences = UserPreferences(this)

        monitoredAppRepository = MonitoredAppRepository(database.monitoredAppDao())
        riskEventRepository = RiskEventRepository(database.riskEventDao())
        guardRepository = GuardRepository(
            database.guardEventDao(),
            database.cooldownEventDao(),
            userPreferences
        )

        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java)

        // 常驻通知渠道
        val guardChannel = NotificationChannel(
            CHANNEL_GUARD_SERVICE,
            "禁食守护服务",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "显示守护服务运行状态"
            setShowBadge(false)
        }

        // 风险提醒通知渠道
        val riskChannel = NotificationChannel(
            CHANNEL_RISK_WARNING,
            "禁食风险提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "在禁食期间打开外卖/购物App时提醒"
            setShowBadge(true)
        }

        // 权限异常通知渠道
        val permissionChannel = NotificationChannel(
            CHANNEL_PERMISSION_ALERT,
            "权限异常提醒",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "权限被关闭时提醒重新开启"
        }

        // 服务中断通知渠道
        val interruptedChannel = NotificationChannel(
            CHANNEL_SERVICE_INTERRUPTED,
            "服务中断提醒",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "守护服务异常中断时提醒"
        }

        manager.createNotificationChannels(
            listOf(guardChannel, riskChannel, permissionChannel, interruptedChannel)
        )
    }

    companion object {
        lateinit var instance: FastingGuardianApp
            private set

        const val CHANNEL_GUARD_SERVICE = "guard_service"
        const val CHANNEL_RISK_WARNING = "risk_warning"
        const val CHANNEL_PERMISSION_ALERT = "permission_alert"
        const val CHANNEL_SERVICE_INTERRUPTED = "service_interrupted"
    }
}
