package com.example.fastingguardian.ui.screens.home

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.fastingguardian.ui.navigation.Screen
import com.example.fastingguardian.ui.theme.EatingAmber
import com.example.fastingguardian.ui.theme.FastingBlue
import com.example.fastingguardian.ui.theme.RiskRed
import com.example.fastingguardian.util.FastingState
import com.example.fastingguardian.util.PermissionHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavHostController,
    viewModel: HomeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.toggleGuard()
        }
    }

    fun startGuardWithNotificationPermission() {
        if (!PermissionHelper.hasAccessibilityServicePermission(context)) {
            PermissionHelper.openAccessibilitySettings(context)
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
            viewModel.toggleGuard()
        }
    }

    // 每次回到首页时刷新权限状态
    LaunchedEffect(Unit) {
        viewModel.refreshPermissions()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("禁食守护") },
                actions = {
                    IconButton(onClick = { navController.navigate(Screen.Settings.route) }) {
                        Icon(Icons.Filled.Settings, contentDescription = "设置")
                    }
                }
            )
        }
    ) { padding ->
        if (uiState.isLoading) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 权限未开启提示
                if (!uiState.hasUsageStatsPermission) {
                    PermissionWarningCard(
                        onOpenPermission = {
                            PermissionHelper.openUsageAccessSettings(context)
                        }
                    )
                }

                if (!uiState.hasOverlayPermission) {
                    OverlayPermissionWarningCard(
                        onOpenPermission = {
                            PermissionHelper.openOverlaySettings(context)
                        }
                    )
                }

                if (!uiState.hasAccessibilityPermission) {
                    AccessibilityPermissionWarningCard(
                        onOpenPermission = {
                            PermissionHelper.openAccessibilitySettings(context)
                        }
                    )
                }

                // 禁食期间守护关闭提示
                if (
                    uiState.fastingState == FastingState.FASTING &&
                    !uiState.guardEnabled &&
                    uiState.hasUsageStatsPermission &&
                    uiState.hasOverlayPermission
                ) {
                    GuardOffWarningCard(
                        onOpenGuard = { startGuardWithNotificationPermission() }
                    )
                }

                // 状态卡片 + 倒计时
                StatusCard(uiState = uiState)

                // 今日统计
                TodayStatsCard(uiState = uiState)

                // 守护按钮
                if (uiState.hasUsageStatsPermission) {
                    GuardButton(
                        guardEnabled = uiState.guardEnabled,
                        fastingState = uiState.fastingState,
                        onToggleGuard = {
                            if (uiState.guardEnabled) {
                                // 关闭守护 — 进入完整关闭流程
                                navController.navigate(Screen.CloseGuard.route)
                            } else {
                                // 开启守护
                                startGuardWithNotificationPermission()
                            }
                        }
                    )
                } else {
                    Button(
                        onClick = {
                            PermissionHelper.openUsageAccessSettings(context)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Security, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("去开启权限")
                    }
                }

                // 快捷入口
                QuickEntries(navController = navController)

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PermissionWarningCard(onOpenPermission: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = RiskRed.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = RiskRed)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "使用情况访问权限未开启",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = RiskRed
                )
                Text(
                    "无法检测外卖和购物App的使用情况",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            OutlinedButton(onClick = onOpenPermission) {
                Text("去开启")
            }
        }
    }
}

@Composable
private fun OverlayPermissionWarningCard(onOpenPermission: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = EatingAmber.copy(alpha = 0.14f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Warning,
                contentDescription = null,
                tint = EatingAmber,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("需要悬浮窗权限", fontWeight = FontWeight.Bold)
                Text(
                    "用于在淘宝和外卖 App 上方显示必须确认的禁食警告。",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            OutlinedButton(onClick = onOpenPermission) {
                Text("去开启")
            }
        }
    }
}

@Composable
private fun AccessibilityPermissionWarningCard(onOpenPermission: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = EatingAmber.copy(alpha = 0.14f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Security,
                contentDescription = null,
                tint = EatingAmber,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("需要前台应用监听", fontWeight = FontWeight.Bold)
                Text(
                    "用于在系统冻结后台进程时，仍能在每次打开被监控 App 时立即提醒。",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            OutlinedButton(onClick = onOpenPermission) {
                Text("去开启")
            }
        }
    }
}

@Composable
private fun GuardOffWarningCard(onOpenGuard: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = RiskRed.copy(alpha = 0.15f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Shield, contentDescription = null, tint = RiskRed, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "守护已关闭",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = RiskRed
                )
                Text(
                    "当前处于禁食期，建议立即重新开启守护。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Button(onClick = onOpenGuard) {
                Text("重新开启")
            }
        }
    }
}

@Composable
private fun StatusCard(uiState: HomeUiState) {
    Card(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        colors = CardDefaults.cardColors(
            containerColor = if (uiState.fastingState == FastingState.FASTING)
                FastingBlue.copy(alpha = 0.1f)
            else
                EatingAmber.copy(alpha = 0.15f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 状态标签
            Text(
                text = if (uiState.fastingState == FastingState.FASTING) "禁食中" else "进食中",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = if (uiState.fastingState == FastingState.FASTING) FastingBlue else EatingAmber
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "进食窗口 ${uiState.eatingWindowText}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 倒计时
            Text(
                text = uiState.timeRemainingText,
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = if (uiState.fastingState == FastingState.FASTING)
                    "距离进食窗口"
                else
                    "距离禁食窗口",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )

            if (uiState.guardEnabled) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (uiState.serviceRunning) Icons.Filled.Shield else Icons.Filled.Warning,
                        contentDescription = null,
                        tint = if (uiState.serviceRunning) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            RiskRed
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        if (uiState.serviceRunning) "守护运行正常" else "守护服务恢复中",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (uiState.serviceRunning) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            RiskRed
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayStatsCard(uiState: HomeUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "今日统计",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatItem(label = "风险打开", value = "${uiState.todayRiskCount}")
                StatItem(label = "关闭守护", value = "${uiState.todayCloseCount}")
                StatItem(label = "守护时长", value = "${uiState.todayGuardHours.toInt()}h")
                StatItem(
                    label = "今日目标",
                    value = if (uiState.todayGoalCompleted) "✓" else "-"
                )
            }
        }
    }
}

@Composable
private fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
    }
}

@Composable
private fun GuardButton(
    guardEnabled: Boolean,
    fastingState: FastingState,
    onToggleGuard: () -> Unit
) {
    if (guardEnabled) {
        OutlinedButton(
            onClick = onToggleGuard,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Shield, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("关闭守护")
        }
    } else {
        Button(
            onClick = onToggleGuard,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Shield, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("开启守护")
        }
    }
}

@Composable
private fun QuickEntries(navController: NavHostController) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column {
            QuickEntryItem(
                icon = Icons.Filled.Shield,
                title = "被监控App",
                subtitle = "管理需要监控的外卖和购物App",
                onClick = { navController.navigate(Screen.MonitoredApps.route) }
            )
            QuickEntryItem(
                icon = Icons.Filled.ListAlt,
                title = "今日记录",
                subtitle = "查看今日风险和守护记录",
                onClick = { navController.navigate(Screen.TodayRecord.route) }
            )
            QuickEntryItem(
                icon = Icons.Filled.Settings,
                title = "断食计划",
                subtitle = "设置每日进食和禁食时间",
                onClick = { navController.navigate(Screen.FastingPlan.route) }
            )
        }
    }
}

@Composable
private fun QuickEntryItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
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
