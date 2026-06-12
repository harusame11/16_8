package com.example.fastingguardian.ui.screens.supervisorpassword

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.fastingguardian.ui.navigation.Screen
import com.example.fastingguardian.ui.theme.RiskRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupervisorPasswordScreen(
    navController: NavHostController,
    viewModel: SupervisorPasswordViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var passwordVisible by remember { mutableStateOf(false) }
    var passwordInput by remember { mutableStateOf("") }
    val previousRoute = navController.previousBackStackEntry?.destination?.route

    LaunchedEffect(uiState.passwordVerified) {
        if (uiState.passwordVerified) {
            if (previousRoute == Screen.Cooldown.route) {
                viewModel.finalizeGuardCloseAfterVerification()
                navController.popBackStack(Screen.Home.route, inclusive = false)
            } else {
                navController.popBackStack()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("监督人密码") },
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
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Icon(
                Icons.Filled.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.height(48.dp)
            )

            Text(
                if (uiState.isSettingUp) "设置监督人密码" else "请输入监督人密码",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                "监督人密码用于在禁食期间关闭守护时增加额外验证。\n你可以将密码交给朋友或家人保管。",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )

            // 错误提示
            if (uiState.errorCount > 0) {
                Text(
                    "密码错误（${uiState.errorCount}/3）",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RiskRed,
                    fontWeight = FontWeight.Bold
                )
            }

            if (uiState.isLocked) {
                Text(
                    "已锁定 ${uiState.lockMinutes} 分钟",
                    style = MaterialTheme.typography.headlineMedium,
                    color = RiskRed,
                    fontWeight = FontWeight.Bold
                )
            } else {
                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = { passwordInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("密码") },
                    singleLine = true,
                    visualTransformation = if (passwordVisible) VisualTransformation.None
                        else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                if (passwordVisible) Icons.Filled.Visibility
                                else Icons.Filled.VisibilityOff,
                                contentDescription = null
                            )
                        }
                    }
                )

                Button(
                    onClick = {
                        viewModel.submitPassword(passwordInput)
                        passwordInput = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = passwordInput.isNotBlank() && !uiState.isLocked
                ) {
                    Text(if (uiState.isSettingUp) "设置密码" else "验证密码")
                }
            }
        }
    }
}
