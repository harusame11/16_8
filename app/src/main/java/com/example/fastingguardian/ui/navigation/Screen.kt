package com.example.fastingguardian.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(
    val route: String,
    val label: String = "",
    val icon: ImageVector? = null
) {
    data object Home : Screen("home", "首页", Icons.Filled.Home)
    data object FastingPlan : Screen("fasting_plan", "断食计划")
    data object MonitoredApps : Screen("monitored_apps", "监控App", Icons.Filled.Shield)
    data object TodayRecord : Screen("today_record", "今日记录", Icons.Filled.ListAlt)
    data object Settings : Screen("settings", "设置", Icons.Filled.Settings)
    data object PermissionGuide : Screen("permission_guide", "权限引导")
    data object PrivacyPolicy : Screen("privacy_policy", "隐私说明")
    data object WarningDetail : Screen("warning_detail", "禁食提醒")
    data object CloseGuard : Screen("close_guard", "关闭守护")
    data object Cooldown : Screen("cooldown", "冷静期")
    data object SupervisorPassword : Screen("supervisor_password", "监督人密码")

    companion object {
        val all: List<Screen>
            get() = listOf(Home, FastingPlan, MonitoredApps, TodayRecord, Settings)

        private val knownRoutes = setOf(
            "home",
            "fasting_plan",
            "monitored_apps",
            "today_record",
            "settings",
            "permission_guide",
            "privacy_policy",
            "warning_detail",
            "close_guard",
            "cooldown",
            "supervisor_password"
        )

        fun isKnownRoute(route: String): Boolean = route in knownRoutes
    }
}
