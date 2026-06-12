package com.example.fastingguardian.util

import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

object TimeCalculator {

    /**
     * 判断当前是否处于禁食期。
     *
     * @param currentTime 当前时间
     * @param eatingStart 进食开始时间 (HH:mm)
     * @param eatingEnd   进食结束时间 (HH:mm)
     * @return FastingState
     */
    fun calculateFastingState(
        currentTime: LocalTime,
        eatingStart: LocalTime,
        eatingEnd: LocalTime
    ): FastingState {
        return if (eatingStart.isBefore(eatingEnd)) {
            // 不跨天：eatingStart <= time < eatingEnd 为进食
            if (currentTime >= eatingStart && currentTime < eatingEnd) {
                FastingState.EATING
            } else {
                FastingState.FASTING
            }
        } else if (eatingStart.isAfter(eatingEnd)) {
            // 跨天：time >= eatingStart 或 time < eatingEnd 为进食
            if (currentTime >= eatingStart || currentTime < eatingEnd) {
                FastingState.EATING
            } else {
                FastingState.FASTING
            }
        } else {
            // eatingStart == eatingEnd，视为全时段禁食
            FastingState.FASTING
        }
    }

    /**
     * 计算距离下一状态切换的剩余时间（毫秒）。
     */
    fun calculateTimeRemaining(
        currentTime: LocalTime,
        eatingStart: LocalTime,
        eatingEnd: LocalTime,
        currentState: FastingState
    ): Long {
        val now = ZonedDateTime.now(ZoneId.systemDefault())
        return when (currentState) {
            FastingState.EATING -> {
                val eatingEndDate = if (eatingStart.isAfter(eatingEnd) && currentTime >= eatingStart) {
                    now.toLocalDate().plusDays(1)
                } else {
                    now.toLocalDate()
                }
                val eatingEndDateTime = ZonedDateTime.of(
                    eatingEndDate,
                    eatingEnd,
                    ZoneId.systemDefault()
                )
                ChronoUnit.MILLIS.between(now, eatingEndDateTime).coerceAtLeast(0)
            }
            FastingState.FASTING -> {
                val eatingStartToday = ZonedDateTime.of(
                    now.toLocalDate(),
                    eatingStart,
                    ZoneId.systemDefault()
                )
                val nextEatingStart = if (currentTime < eatingStart) {
                    eatingStartToday
                } else {
                    eatingStartToday.plusDays(1)
                }
                ChronoUnit.MILLIS.between(now, nextEatingStart).coerceAtLeast(0)
            }
        }
    }

    /**
     * 获取今天的开始和结束时间戳（毫秒）。
     */
    fun getTodayRange(): Pair<Long, Long> {
        val now = ZonedDateTime.now(ZoneId.systemDefault())
        val startOfDay = now.toLocalDate().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val endOfDay = now.toLocalDate().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        return Pair(startOfDay, endOfDay)
    }

    /**
     * 格式化毫秒时间为可读字符串。
     */
    fun formatTimeRemaining(millis: Long): String {
        if (millis <= 0) return "0 分钟"
        val totalMinutes = millis / 60_000
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours > 0 -> "${hours} 小时 ${minutes} 分钟"
            else -> "${minutes} 分钟"
        }
    }

    /**
     * 格式化毫秒时间为简短字符串。
     */
    fun formatTimeRemainingShort(millis: Long): String {
        if (millis <= 0) return "0m"
        val totalMinutes = millis / 60_000
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours > 0 -> "${hours}h ${minutes}m"
            else -> "${minutes}m"
        }
    }

    /**
     * 解析 HH:mm 为 LocalTime。
     */
    fun parseTime(timeString: String): LocalTime {
        return try {
            val parts = timeString.split(":")
            LocalTime.of(parts[0].toInt(), parts[1].toInt())
        } catch (e: Exception) {
            LocalTime.NOON
        }
    }
}

enum class FastingState {
    FASTING,
    EATING
}
