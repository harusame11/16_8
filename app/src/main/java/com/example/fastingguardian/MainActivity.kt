package com.example.fastingguardian

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.fastingguardian.ui.navigation.NavGraph
import com.example.fastingguardian.ui.theme.FastingGuardianTheme

class MainActivity : ComponentActivity() {
    private var pendingNavigationRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingNavigationRoute = intent.routeExtra()
        setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides this) {
                FastingGuardianTheme {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        NavGraph(
                            navigateToRoute = pendingNavigationRoute,
                            onRouteConsumed = { pendingNavigationRoute = null }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingNavigationRoute = intent.routeExtra()
    }

    private fun Intent?.routeExtra(): String? = this?.getStringExtra(EXTRA_NAVIGATE_TO)

    companion object {
        const val EXTRA_NAVIGATE_TO = "navigate_to"
    }
}
