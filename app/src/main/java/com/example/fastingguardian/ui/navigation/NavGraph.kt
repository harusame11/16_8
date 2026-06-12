package com.example.fastingguardian.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.fastingguardian.ui.screens.closeguard.CloseGuardScreen
import com.example.fastingguardian.ui.screens.cooldown.CooldownScreen
import com.example.fastingguardian.ui.screens.fastingplan.FastingPlanScreen
import com.example.fastingguardian.ui.screens.home.HomeScreen
import com.example.fastingguardian.ui.screens.monitoredapps.MonitoredAppsScreen
import com.example.fastingguardian.ui.screens.permissionguide.PermissionGuideScreen
import com.example.fastingguardian.ui.screens.privacypolicy.PrivacyPolicyScreen
import com.example.fastingguardian.ui.screens.settings.SettingsScreen
import com.example.fastingguardian.ui.screens.supervisorpassword.SupervisorPasswordScreen
import com.example.fastingguardian.ui.screens.todayrecord.TodayRecordScreen
import com.example.fastingguardian.ui.screens.warningdetail.WarningDetailScreen

@Composable
fun NavGraph(
    navController: NavHostController = rememberNavController(),
    navigateToRoute: String? = null,
    onRouteConsumed: () -> Unit = {}
) {
    LaunchedEffect(navigateToRoute) {
        val route = navigateToRoute
        if (route != null) {
            if (Screen.isKnownRoute(route)) {
                navController.navigate(route) {
                    launchSingleTop = true
                }
            }
            onRouteConsumed()
        }
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Home.route
    ) {
        composable(Screen.Home.route) {
            HomeScreen(navController = navController)
        }
        composable(Screen.FastingPlan.route) {
            FastingPlanScreen(navController = navController)
        }
        composable(Screen.MonitoredApps.route) {
            MonitoredAppsScreen(navController = navController)
        }
        composable(Screen.TodayRecord.route) {
            TodayRecordScreen(navController = navController)
        }
        composable(Screen.Settings.route) {
            SettingsScreen(navController = navController)
        }
        composable(Screen.PermissionGuide.route) {
            PermissionGuideScreen(navController = navController)
        }
        composable(Screen.PrivacyPolicy.route) {
            PrivacyPolicyScreen(navController = navController)
        }
        composable(Screen.WarningDetail.route) {
            WarningDetailScreen(navController = navController)
        }
        composable(Screen.CloseGuard.route) {
            CloseGuardScreen(navController = navController)
        }
        composable(Screen.Cooldown.route) {
            CooldownScreen(navController = navController)
        }
        composable(Screen.SupervisorPassword.route) {
            SupervisorPasswordScreen(navController = navController)
        }
    }
}
