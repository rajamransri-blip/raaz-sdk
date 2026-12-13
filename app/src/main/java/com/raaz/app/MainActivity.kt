package com.raaz.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.raaz.app.data.SdkPoller
import com.raaz.app.theme.RaazBackground
import com.raaz.app.theme.RaazTheme
import com.raaz.app.ui.IdeStudioScreen
import com.raaz.app.ui.OnboardingScreen
import com.raaz.sdk.RAAZSDK

class MainActivity : ComponentActivity() {
    private lateinit var poller: SdkPoller
    private val notifLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        RAAZSDK.initialize(this)
        if (!RAAZSDK.isRunning()) RAAZSDK.start(this)
        poller = SdkPoller(applicationContext)
        setContent { RaazTheme { RaazIdeShell(poller) } }
    }

    override fun onResume() { super.onResume(); if (::poller.isInitialized) poller.onAppForeground() }
    override fun onPause() { if (::poller.isInitialized) poller.onAppBackground(); super.onPause() }
    override fun onDestroy() { if (::poller.isInitialized) poller.release(); super.onDestroy() }
}

@Composable
private fun RaazIdeShell(poller: SdkPoller) {
    val state by poller.uiState.collectAsState()
    var onboarding by remember {
        mutableStateOf(!poller.appContext.getSharedPreferences("raaz_ide", 0).getBoolean("onboarding_done", false))
    }
    RaazBackground {
        Box(Modifier.fillMaxSize().statusBarsPadding()) {
            if (onboarding) {
                OnboardingScreen {
                    poller.appContext.getSharedPreferences("raaz_ide", 0).edit().putBoolean("onboarding_done", true).apply()
                    onboarding = false
                }
            } else {
                IdeStudioScreen(state = state, onRefreshSdk = { poller.pollOnceAsync() })
            }
        }
    }
}

