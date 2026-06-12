package com.example.fastingguardian.ui.screens.permissionguide

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavHostController
import com.example.fastingguardian.ui.theme.Green80
import com.example.fastingguardian.ui.theme.Orange80
import com.example.fastingguardian.util.PermissionHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionGuideScreen(
    navController: NavHostController
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasUsagePermission by remember {
        mutableStateOf(PermissionHelper.hasUsageStatsPermission(context))
    }
    var hasOverlayPermission by remember {
        mutableStateOf(PermissionHelper.canDrawOverlays(context))
    }
    var hasAccessibilityPermission by remember {
        mutableStateOf(PermissionHelper.hasAccessibilityServicePermission(context))
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasUsagePermission = PermissionHelper.hasUsageStatsPermission(context)
                hasOverlayPermission = PermissionHelper.canDrawOverlays(context)
                hasAccessibilityPermission =
                    PermissionHelper.hasAccessibilityServicePermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("权限管理") },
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 使用情况访问权限
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Icon(
                        Icons.Filled.Security,
                        contentDescription = null,
                        tint = if (hasUsagePermission) Green80 else Orange80
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "使用情况访问权限",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "为了在禁食期间提醒你避免打开外卖和购物App，禁食守护需要读取应用使用情况。\n\n" +
                            "本功能只用于判断你是否打开了被监控App，例如美团、饿了么、淘宝、京东。\n\n" +
                            "我们不会读取你的输入内容、聊天内容、商品内容或购物车内容。\n\n" +
                            "MVP版本中，相关判断在本机完成，不上传具体使用记录。\n\n" +
                            "你可以随时在系统设置中关闭该权限。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (hasUsagePermission) {
                        PermissionGrantedBadge()
                    } else {
                        Button(
                            onClick = { PermissionHelper.openUsageAccessSettings(context) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("我了解，去开启")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { navController.popBackStack() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("暂不开启")
                        }
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Icon(
                        Icons.Filled.Security,
                        contentDescription = null,
                        tint = if (hasAccessibilityPermission) Green80 else Orange80
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "前台应用监听",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "用于接收当前打开 App 的包名变化，解决小米等系统冻结后台轮询后第二次提醒延迟的问题。不会读取页面、输入或聊天内容。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (hasAccessibilityPermission) {
                        PermissionGrantedBadge()
                    } else {
                        Button(
                            onClick = { PermissionHelper.openAccessibilitySettings(context) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("我了解，去开启")
                        }
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Icon(
                        Icons.Filled.Shield,
                        contentDescription = null,
                        tint = if (hasOverlayPermission) Green80 else Orange80
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "悬浮窗权限",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "用于在禁食期间覆盖在淘宝、外卖等被监控 App 上方显示警告，并在你点击确认前拦截页面操作。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (hasOverlayPermission) {
                        PermissionGrantedBadge()
                    } else {
                        Button(
                            onClick = { PermissionHelper.openOverlaySettings(context) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("我了解，去开启")
                        }
                    }
                }
            }

            // 数据最小化说明
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Icon(
                        Icons.Filled.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "数据最小化",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "• 只采集实现功能所必需的数据\n" +
                            "• 只读取App包名，不读取App内部内容\n" +
                            "• 数据默认只保存在本地\n" +
                            "• 不上传云端\n" +
                            "• 不做账号体系\n" +
                            "• 不做第三方广告SDK",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionGrantedBadge() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Green80.copy(alpha = 0.1f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Filled.Check,
            contentDescription = null,
            tint = Green80,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            "权限已开启",
            color = Green80,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}
