package com.raaz.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raaz.app.data.SdkUiState
import com.raaz.app.theme.NeonCard
import com.raaz.app.theme.RaazColors
import com.raaz.app.theme.RaazCrownIcon

@Composable
fun AboutScreen(
    state: SdkUiState,
    onRequestNotificationPermission: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val notifGranted = if (Build.VERSION.SDK_INT >= 33) {
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true

    val modules = listOf(
        "Service Engine", "Boot Manager", "Local Server", "Network Manager",
        "Telegram Client", "Config Engine", "Security Engine", "Update Manager"
    )

    val permissions = listOf(
        "INTERNET" to true,
        "ACCESS_NETWORK_STATE" to true,
        "RECEIVE_BOOT_COMPLETED" to true,
        "FOREGROUND_SERVICE" to true,
        "POST_NOTIFICATIONS" to notifGranted,
        "WAKE_LOCK" to true
    )

    val steps = listOf(
        "Add Dependency (raaz-sdk.aar)",
        "Initialize SDK (RAAZSDK.initialize(this))",
        "Start Service (RAAZSDK.start(this))",
        "Control via Telegram or Local Dashboard",
        "Enjoy 24x7 Always-On Background Power!"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Banner Header
        NeonCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = RaazColors.PurpleNeon.copy(alpha = 0.65f),
            fillColors = listOf(Color(0xFF28155B), Color(0xFF140B33))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RaazCrownIcon(modifier = Modifier.size(56.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("RAAZ Always-On SDK", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                    Text("\"Integrate Once... Get Power Forever!\"", color = RaazColors.AmberNeon, fontSize = 12.sp)
                    Text("Compiled via raaz-sdk.aar • ${state.version}", color = RaazColors.CyanNeon, fontSize = 11.sp)
                }
            }
        }

        // Panel 5: SDK Architecture
        NeonCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("SDK Architecture (Single AAR)", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                modules.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { mod ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF1D1847))
                                    .border(1.dp, RaazColors.CyanNeon.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                    .padding(vertical = 9.dp, horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(mod, color = RaazColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Panel 6: Required Permissions
        NeonCard(modifier = Modifier.fillMaxWidth(), borderColor = RaazColors.GreenNeon.copy(alpha = 0.5f)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Required Permissions (Auto-Merged)", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                permissions.forEach { (perm, granted) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (!granted) onRequestNotificationPermission()
                            }
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (granted) RaazColors.GreenNeon else RaazColors.AmberNeon,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = perm,
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (granted) "OK" else "TAP TO ALLOW",
                            color = if (granted) RaazColors.GreenSoft else RaazColors.AmberNeon,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Panel 7: 5-Step Integration Guide
        NeonCard(modifier = Modifier.fillMaxWidth(), borderColor = RaazColors.CyanNeon.copy(alpha = 0.5f)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.RocketLaunch, null, tint = RaazColors.CyanNeon, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("5-Step Integration Guide", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                steps.forEachIndexed { i, text ->
                    Row(
                        modifier = Modifier.padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(RaazColors.VioletGlow),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${i + 1}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(text, color = RaazColors.TextPrimary, fontSize = 13.sp)
                    }
                }

                Spacer(Modifier.height(10.dp))
                val code = "RAAZSDK.initialize(this)\nRAAZSDK.start(this)"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0A0618))
                        .border(1.dp, RaazColors.PurpleNeon.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .clickable {
                            clipboard.setText(AnnotatedString(code))
                            Toast.makeText(context, "Integration code copied!", Toast.LENGTH_SHORT).show()
                        }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Code, null, tint = RaazColors.GreenSoft, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(code, color = RaazColors.GreenSoft, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}
