package com.example.fastingguardian.ui.screens.monitoredapps

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.fastingguardian.data.local.db.entity.MonitoredAppEntity
import com.example.fastingguardian.data.local.db.entity.RiskLevel
import com.example.fastingguardian.ui.theme.Green80
import com.example.fastingguardian.ui.theme.Orange80
import com.example.fastingguardian.ui.theme.RiskRed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonitoredAppsScreen(
    navController: NavHostController,
    viewModel: MonitoredAppsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val installedApps = withContext(Dispatchers.IO) {
            loadLaunchableApps(context.applicationContext)
        }
        viewModel.setInstalledApps(installedApps)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("被监控 App") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = "添加被监控 App")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = { viewModel.onSearchQueryChanged(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("搜索已监控 App") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true
            )

            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                RiskChip("高风险", RiskRed.copy(alpha = 0.2f))
                Spacer(modifier = Modifier.width(8.dp))
                RiskChip("中风险", Orange80.copy(alpha = 0.2f))
                Spacer(modifier = Modifier.width(8.dp))
                RiskChip("低风险", Green80.copy(alpha = 0.2f))
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize()
            ) {
                items(uiState.apps, key = { it.id }) { app ->
                    MonitoredAppItem(
                        app = app,
                        onToggleEnabled = { viewModel.toggleAppEnabled(app) },
                        onRemove = { viewModel.removeApp(app) },
                        onRiskLevelChange = { level -> viewModel.updateRiskLevel(app, level) }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddMonitoredAppDialog(
            apps = uiState.installedApps,
            searchQuery = uiState.installedSearchQuery,
            onSearchQueryChanged = viewModel::onInstalledSearchQueryChanged,
            onAddApp = { installedApp ->
                viewModel.addInstalledApp(installedApp)
                showAddDialog = false
            },
            onAddDefaults = {
                viewModel.addDefaultApps()
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }
}

@Composable
private fun AddMonitoredAppDialog(
    apps: List<InstalledAppInfo>,
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    onAddApp: (InstalledAppInfo) -> Unit,
    onAddDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加被监控 App") },
        text = {
            Column {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChanged,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("搜索手机里的 App") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .padding(top = 8.dp)
                ) {
                    items(apps, key = { it.packageName }) { app ->
                        InstalledAppRow(app = app, onClick = { onAddApp(app) })
                    }
                }

                if (apps.isEmpty()) {
                    Text(
                        text = "没有找到可添加的 App",
                        modifier = Modifier.padding(top = 12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭")
            }
        },
        dismissButton = {
            TextButton(onClick = onAddDefaults) {
                Text("添加默认列表")
            }
        }
    )
}

@Composable
private fun InstalledAppRow(
    app: InstalledAppInfo,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
    ) {
        Text(
            text = app.appName,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = app.packageName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RiskChip(label: String, color: Color) {
    Card(
        colors = CardDefaults.cardColors(containerColor = color)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun MonitoredAppItem(
    app: MonitoredAppEntity,
    onToggleEnabled: () -> Unit,
    onRemove: () -> Unit,
    onRiskLevelChange: (RiskLevel) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = app.enabled,
                onCheckedChange = { onToggleEnabled() }
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    app.appName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }
            FilterChip(
                selected = true,
                onClick = { expanded = true },
                label = { Text(riskLevelLabel(app.riskLevel)) }
            )
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(onClick = onRemove) {
                Icon(Icons.Filled.Delete, contentDescription = "移除", modifier = Modifier.size(20.dp))
            }

            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                RiskLevel.entries.forEach { level ->
                    DropdownMenuItem(
                        text = { Text(riskLevelLabel(level)) },
                        onClick = {
                            onRiskLevelChange(level)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

private fun riskLevelLabel(level: RiskLevel): String =
    when (level) {
        RiskLevel.HIGH -> "高风险"
        RiskLevel.MEDIUM -> "中风险"
        RiskLevel.LOW -> "低风险"
    }

private fun loadLaunchableApps(context: Context): List<InstalledAppInfo> {
    val packageManager = context.packageManager
    val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
    }

    val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.queryIntentActivities(
            launcherIntent,
            PackageManager.ResolveInfoFlags.of(0)
        )
    } else {
        @Suppress("DEPRECATION")
        packageManager.queryIntentActivities(launcherIntent, 0)
    }

    return resolveInfos
        .mapNotNull { resolveInfo ->
            val packageName = resolveInfo.activityInfo?.packageName ?: return@mapNotNull null
            if (packageName == context.packageName) return@mapNotNull null
            InstalledAppInfo(
                packageName = packageName,
                appName = resolveInfo.loadLabel(packageManager)?.toString().orEmpty()
                    .ifBlank { packageName }
            )
        }
        .distinctBy { it.packageName }
        .sortedWith(compareBy({ it.appName.lowercase() }, { it.packageName }))
}
