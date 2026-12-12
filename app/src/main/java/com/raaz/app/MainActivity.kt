package com.raaz.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raaz.app.data.SdkPoller
import com.raaz.app.theme.RaazBackground
import com.raaz.app.theme.RaazColors
import com.raaz.app.theme.RaazTheme
import com.raaz.app.ui.AboutScreen
import com.raaz.app.ui.DashboardScreen
import com.raaz.app.ui.HomeScreen
import com.raaz.app.ui.LogsScreen
import com.raaz.app.ui.SettingsScreen
import com.raaz.sdk.RAAZSDK

private enum class RaazTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    DASHBOARD("Server", Icons.Rounded.GridView),
    SETTINGS("Bot", Icons.Rounded.Settings),
    LOGS("Logs", Icons.Rounded.Terminal),
    ABOUT("About", Icons.Rounded.Info)
}

class MainActivity : ComponentActivity() {
    private lateinit var poller: SdkPoller

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestNotificationPermission()

        // 2-Line Integration using raaz-sdk.aar
        RAAZSDK.initialize(this)
        if (!RAAZSDK.isRunning()) {
            RAAZSDK.start(this)
        }

        poller = SdkPoller(applicationContext)

        setContent {
            RaazTheme {
                RaazMainShell(
                    poller = poller,
                    onRequestNotifPermission = { requestNotificationPermission() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        poller.onAppForeground()
    }

    override fun onPause() {
        super.onPause()
        poller.onAppBackground()
    }

    override fun onDestroy() {
        poller.release()
        super.onDestroy()
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@Composable
private fun RaazMainShell(
    poller: SdkPoller,
    onRequestNotifPermission: () -> Unit
) {
    val state by poller.uiState.collectAsState()
    var currentTab by rememberSaveable { mutableStateOf(RaazTab.HOME) }

    RaazBackground {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                RaazBottomNav(
                    selected = currentTab,
                    onSelect = { currentTab = it }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(innerPadding)
            ) {
                when (currentTab) {
                    RaazTab.HOME -> HomeScreen(
                        state = state,
                        onOpenDashboard = { currentTab = RaazTab.DASHBOARD },
                        onOpenSettings = { currentTab = RaazTab.SETTINGS },
                        onOpenLogs = { currentTab = RaazTab.LOGS },
                        onOpenAbout = { currentTab = RaazTab.ABOUT },
                        onToggleService = {
                            if (state.isRunning) poller.stopSdk() else poller.startSdk()
                        },
                        onRestartService = { poller.restartSdk() }
                    )
                    RaazTab.DASHBOARD -> DashboardScreen(
                        state = state,
                        onFetchEndpoint = { path -> poller.fetchEndpointJson(path) }
                    )
                    RaazTab.SETTINGS -> SettingsScreen(
                        state = state,
                        initialConfig = poller.loadConfig(),
                        onSaveAndRestart = { cfg -> poller.saveConfigAndRestart(cfg) }
                    )
                    RaazTab.LOGS -> LogsScreen(
                        state = state,
                        onTogglePolling = { poller.toggleUserPolling() },
                        onClearLogs = { poller.clearLogs() }
                    )
                    RaazTab.ABOUT -> AboutScreen(
                        state = state,
                        onRequestNotificationPermission = onRequestNotifPermission
                    )
                }
            }
        }
    }
}

@Composable
private fun RaazBottomNav(
    selected: RaazTab,
    onSelect: (RaazTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF150D31).copy(alpha = 0.96f))
            .border(1.dp, RaazColors.PurpleNeon.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        RaazTab.entries.forEach { tab ->
            val active = tab == selected
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (active) RaazColors.PurpleNeon.copy(alpha = 0.22f) else Color.Transparent)
                    .clickable { onSelect(tab) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = if (active) RaazColors.CyanNeon else RaazColors.TextMuted,
                    modifier = Modifier.size(21.dp)
                )
                Text(
                    text = tab.label,
                    color = if (active) Color.White else RaazColors.TextMuted,
                    fontSize = 10.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}
