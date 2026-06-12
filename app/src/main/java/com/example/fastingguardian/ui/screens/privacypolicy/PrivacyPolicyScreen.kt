package com.example.fastingguardian.ui.screens.privacypolicy

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPolicyScreen(
    navController: NavHostController
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("隐私说明") },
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
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Icon(
                Icons.Filled.PrivacyTip,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.height(48.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                "数据最小化原则",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                "禁食守护 App 遵循数据最小化原则，只采集实现功能所必需的数据。",
                style = MaterialTheme.typography.bodyLarge
            )

            Spacer(modifier = Modifier.height(16.dp))

            SectionCard(
                title = "我们会采集的数据",
                items = listOf(
                    "当前打开 App 的包名（用于判断是否为被监控 App）",
                    "风险 App 打开事件（时间、App 名称、风险等级）",
                    "守护开启/关闭事件",
                    "用户断食设置（进食/禁食时间）",
                    "用户本地统计数据"
                )
            )

            SectionCard(
                title = "我们明确不采集的数据",
                items = listOf(
                    "输入内容（键盘输入、搜索内容等）",
                    "聊天内容（微信、QQ 等）",
                    "商品内容（商品详情、价格等）",
                    "购物车内容",
                    "支付信息",
                    "联系人",
                    "精确定位",
                    "相册",
                    "麦克风",
                    "摄像头"
                )
            )

            SectionCard(
                title = "数据存储",
                items = listOf(
                    "MVP 版本数据默认只保存在本地",
                    "不上传云端",
                    "不做账号体系",
                    "不做第三方广告 SDK",
                    "后续如果增加云同步，将重新设计隐私政策和用户授权流程"
                )
            )

            SectionCard(
                title = "用户权利",
                items = listOf(
                    "你可以随时关闭守护服务",
                    "你可以删除本地记录",
                    "你可以移除被监控 App",
                    "你可以关闭使用情况访问权限",
                    "你可以卸载 App",
                    "本产品不会试图阻止你做这些操作"
                )
            )
        }
    }
}

@Composable
private fun SectionCard(title: String, items: List<String>) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            items.forEach { item ->
                Text(
                    "• $item",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }
    }
}
