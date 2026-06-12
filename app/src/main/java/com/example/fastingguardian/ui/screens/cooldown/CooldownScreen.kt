package com.example.fastingguardian.ui.screens.cooldown

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.fastingguardian.ui.theme.FastingBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CooldownScreen(
    navController: NavHostController,
    viewModel: CooldownViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("冷静期") })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Filled.Timer,
                contentDescription = null,
                tint = FastingBlue,
                modifier = Modifier.height(64.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                if (uiState.isCompleted) "冷静期已完成" else "冷静期",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (!uiState.isCompleted) {
                // 倒计时圆环
                CircularProgressIndicator(
                    progress = { uiState.progress },
                    modifier = Modifier.height(120.dp),
                    strokeWidth = 8.dp
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    "${uiState.remainingSeconds} 秒",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = FastingBlue
                )
            } else {
                Text(
                    "你可以继续关闭守护了",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 鼓励文案轮播
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = androidx.compose.material3.CardDefaults.cardColors(
                    containerColor = FastingBlue.copy(alpha = 0.1f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        uiState.encouragementText,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                uiState.todayProgressText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 放弃关闭按钮
            OutlinedButton(
                onClick = {
                    viewModel.abandonCooldown()
                    navController.popBackStack()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("放弃关闭")
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 倒计时结束后显示继续按钮
            if (uiState.isCompleted) {
                Button(
                    onClick = {
                        viewModel.completeCooldown()
                        // 如果需要监督人密码，跳转到密码页
                        if (uiState.requiresSupervisorPassword) {
                            navController.navigate("supervisor_password")
                        } else {
                            viewModel.finalizeClose()
                            navController.popBackStack(route = "home", inclusive = false)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("继续关闭")
                }
            }
        }
    }
}
