package com.example.fastingguardian.ui.screens.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.fastingguardian.ui.navigation.Screen
import com.example.fastingguardian.util.PermissionHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavHostController,
    viewModel: SettingsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.toggleGuardEnabled(true)
        }
    }

    fun startGuardWithNotificationPermission() {
        if (!PermissionHelper.hasAccessibilityServicePermission(context)) {
            navController.navigate(Screen.PermissionGuide.route)
            return
        }

        if (!PermissionHelper.hasUsageStatsPermission(context)) {
            navController.navigate(Screen.PermissionGuide.route)
            return
        }

        if (!PermissionHelper.canDrawOverlays(context)) {
            PermissionHelper.openOverlaySettings(context)
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.toggleGuardEnabled(true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            // 守护服务
            SectionHeader("守护服务")

            SettingsSwitchItem(
                icon = Icons.Filled.Shield,
                title = "守护服务",
                subtitle = if (uiState.guardEnabled) "运行中" else "已关闭",
                checked = uiState.guardEnabled,
                onCheckedChange = { checked ->
                    if (checked) {
                        startGuardWithNotificationPermission()
                    } else {
                        navController.navigate(Screen.CloseGuard.route)
                    }
                }
            )

            SettingsClickItem(
                icon = Icons.Filled.Timer,
                title = "冷静期时长",
                subtitle = "${uiState.cooldownSeconds} 秒",
                onClick = { /* TODO: 弹出选择对话框 */ }
            )

            SettingsSwitchItem(
                icon = Icons.Filled.Notifications,
                title = "通知提醒",
                subtitle = "禁食期间打开风险App时通知",
                checked = uiState.notificationEnabled,
                onCheckedChange = { viewModel.setNotificationEnabled(it) }
            )

            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

            // 监督人密码
            SectionHeader("监督人密码")

            SettingsClickItem(
                icon = Icons.Filled.Lock,
                title = "监督人密码",
                subtitle = if (uiState.supervisorPasswordEnabled) "已开启" else "未开启",
                onClick = { navController.navigate(Screen.SupervisorPassword.route) }
            )

            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

            // 断食计划
            SectionHeader("断食计划")

            SettingsClickItem(
                icon = Icons.Filled.Fastfood,
                title = "断食计划设置",
                subtitle = "修改进食和禁食时间",
                onClick = { navController.navigate(Screen.FastingPlan.route) }
            )

            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

            // 隐私与权限
            SectionHeader("隐私与权限")

            SettingsClickItem(
                icon = Icons.Filled.Security,
                title = "权限管理",
                subtitle = "查看和管理App权限",
                onClick = { navController.navigate(Screen.PermissionGuide.route) }
            )

            SettingsClickItem(
                icon = Icons.Filled.PrivacyTip,
                title = "隐私说明",
                subtitle = "了解我们如何保护你的数据",
                onClick = { navController.navigate(Screen.PrivacyPolicy.route) }
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun SettingsSwitchItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsClickItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
        }
        IconButton(onClick = onClick) {
            Icon(Icons.Filled.ChevronRight, contentDescription = null)
        }
    }
}
