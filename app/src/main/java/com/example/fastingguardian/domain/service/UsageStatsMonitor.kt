package com.example.fastingguardian.domain.service

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.util.Log

/**
 * Uses UsageStatsManager to detect the current foreground app package.
 * Only package names are read; no in-app content is inspected.
 */
class UsageStatsMonitor(private val context: Context) {

    data class ForegroundEvent(
        val packageName: String,
        val timestamp: Long
    )

    private val usageStatsManager: UsageStatsManager =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    fun getCurrentForegroundPackage(lookbackMillis: Long = 10_000L): String? {
        val now = System.currentTimeMillis()
        val beginTime = now - lookbackMillis

        return try {
            val events = usageStatsManager.queryEvents(beginTime, now)
            val event = UsageEvents.Event()
            var foregroundPackage: String? = null

            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                when (event.eventType) {
                    UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                        foregroundPackage = event.packageName
                    }

                    UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                        if (foregroundPackage == event.packageName) {
                            foregroundPackage = null
                        }
                    }

                    else -> {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            when (event.eventType) {
                                UsageEvents.Event.ACTIVITY_RESUMED -> {
                                    foregroundPackage = event.packageName
                                }

                                UsageEvents.Event.ACTIVITY_PAUSED -> {
                                    if (foregroundPackage == event.packageName) {
                                        foregroundPackage = null
                                    }
                                }
                            }
                        }
                    }
                }
            }

            foregroundPackage ?: getMostRecentlyUsedPackage(beginTime, now)
        } catch (e: SecurityException) {
            Log.w(TAG, "Usage stats permission is missing", e)
            null
        } catch (e: Exception) {
            Log.w(TAG, "Failed to query foreground package", e)
            null
        }
    }

    fun getForegroundEvents(
        afterTimestamp: Long,
        endTime: Long = System.currentTimeMillis()
    ): List<ForegroundEvent> {
        val beginTime = (afterTimestamp - EVENT_QUERY_OVERLAP_MILLIS).coerceAtLeast(0L)
        return try {
            val events = usageStatsManager.queryEvents(beginTime, endTime)
            val event = UsageEvents.Event()
            val foregroundEvents = mutableListOf<ForegroundEvent>()

            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val isForegroundEvent =
                    event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND ||
                        (
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
                            )
                if (
                    isForegroundEvent &&
                    event.timeStamp > afterTimestamp &&
                    event.packageName.isNotBlank()
                ) {
                    foregroundEvents += ForegroundEvent(event.packageName, event.timeStamp)
                }
            }
            foregroundEvents
        } catch (e: SecurityException) {
            Log.w(TAG, "Usage stats permission is missing", e)
            emptyList()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to query foreground events", e)
            emptyList()
        }
    }

    fun wasAppUsedRecently(packageName: String, lookbackMillis: Long = 10_000L): Boolean {
        val now = System.currentTimeMillis()
        val beginTime = now - lookbackMillis

        return try {
            usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                beginTime,
                now
            ).any { it.packageName == packageName && it.lastTimeUsed > 0 }
        } catch (e: Exception) {
            false
        }
    }

    private fun getMostRecentlyUsedPackage(beginTime: Long, endTime: Long): String? {
        return usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            beginTime,
            endTime
        )
            .filter { it.lastTimeUsed > 0 }
            .maxByOrNull { it.lastTimeUsed }
            ?.packageName
    }

    private companion object {
        const val TAG = "UsageStatsMonitor"
        const val EVENT_QUERY_OVERLAP_MILLIS = 2_000L
    }
}
