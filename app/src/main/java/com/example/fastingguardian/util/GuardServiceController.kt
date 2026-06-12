package com.example.fastingguardian.util

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.fastingguardian.domain.service.GuardForegroundService

object GuardServiceController {

    fun isRunning(): Boolean = GuardForegroundService.isRunning

    fun start(context: Context) {
        val appContext = context.applicationContext
        val intent = Intent(appContext, GuardForegroundService::class.java)
        ContextCompat.startForegroundService(appContext, intent)
    }

    fun stop(context: Context) {
        val appContext = context.applicationContext
        appContext.stopService(Intent(appContext, GuardForegroundService::class.java))
    }
}
