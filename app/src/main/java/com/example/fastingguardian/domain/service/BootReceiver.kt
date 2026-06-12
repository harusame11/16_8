package com.example.fastingguardian.domain.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.fastingguardian.util.NotificationHelper

/**
 * 开机广播接收器。
 * 设备重启后提醒用户重新开启守护服务。
 */
class BootReceiver : BroadcastReceiver() {

    companion object {
        const val TAG = "BootReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.d(TAG, "Boot completed — reminding user to restart guard service")
            NotificationHelper.sendServiceInterruptedNotification(context)
        }
    }
}
