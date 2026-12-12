package com.raaz.app.ui

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raaz.app.data.SdkUiState
import com.raaz.app.theme.NeonCard
import com.raaz.app.theme.RaazColors
import com.raaz.app.theme.RaazCrownIcon

@Composable
fun HomeScreen(
    state: SdkUiState,
    onOpenDashboard: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenAbout: () -> Unit,
    onToggleService: () -> Unit,
    onRestartService: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showQuickSnippet by remember { mutableStateOf(false) }

    val statusBorder by animateColorAsState(
        targetValue = if (state.isRunning) RaazColors.GreenNeon.copy(alpha = 0.7f) else RaazColors.RedNeon.copy(alpha = 0.65f),
        label = "statusBorder"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Live Status Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(RaazColors.CardElevated.copy(alpha = 0.85f))
                    .border(1.dp, RaazColors.PurpleNeon.copy(alpha = 0.4f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (state.isRunning) RaazColors.GreenNeon else RaazColors.RedNeon)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = if (state.isRunning) "Always-On Active" else "Service Offline",
                    color = RaazColors.TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                text = state.version,
                color = RaazColors.CyanNeon,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(RaazColors.CyanNeon.copy(alpha = 0.14f))
                    .border(1.dp, RaazColors.CyanNeon.copy(alpha = 0.35f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        Spacer(Modifier.height(14.dp))

        // Center Glowing Crown + MyApp Header (Matches Image Panel 1)
        RaazCrownIcon(modifier = Modifier.size(88.dp))

        Text(
            text = "MyApp",
            color = RaazColors.TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "RAAZ Always-On SDK • Local Server + Telegram",
            color = RaazColors.CyanNeon,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(Modifier.height(18.dp))

        // Active Status Hero Card (Matches Image Panel 1 Emerald Card)
        NeonCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            borderColor = statusBorder,
            fillColors = if (state.isRunning) {
                listOf(Color(0xFF0E3034), Color(0xFF0B1F29))
            } else {
                listOf(Color(0xFF331424), Color(0xFF1F0D1A))
            }
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (state.isRunning) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                        contentDescription = null,
                        tint = if (state.isRunning) RaazColors.GreenNeon else RaazColors.RedNeon,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.isRunning) "RAAZ SDK Active" else "RAAZ SDK Stopped",
                            color = RaazColors.TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (state.isRunning) "Server Running • Uptime ${state.uptime}" else "Tap Start to activate background server",
                            color = if (state.isRunning) RaazColors.GreenSoft else Color(0xFFFCA5A5),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Local IP Copy Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.35f))
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                        .clickable {
                            clipboard.setText(AnnotatedString(state.localUrl))
                            Toast.makeText(context, "Copied ${state.localUrl}", Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${state.localIp}:${state.port}",
                        color = RaazColors.CyanNeon,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy",
                        tint = RaazColors.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Telegram Live Status Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            tint = RaazColors.CyanNeon,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Bot: ${state.telegramStatus}",
                            color = RaazColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = "Clients: ${state.clients}",
                        color = RaazColors.GreenSoft,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(12.dp))

                // Start/Stop + Restart Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (state.isRunning) RaazColors.RedNeon.copy(alpha = 0.22f)
                                else RaazColors.GreenNeon.copy(alpha = 0.25f)
                            )
                            .border(
                                1.dp,
                                if (state.isRunning) RaazColors.RedNeon else RaazColors.GreenNeon,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onToggleService() }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (state.isRunning) "Stop" else "Start",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(RaazColors.VioletGlow.copy(alpha = 0.28f))
                            .border(1.dp, RaazColors.PurpleNeon, RoundedCornerShape(12.dp))
                            .clickable { onRestartService() }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Restart",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // 2x2 Neon Feature Cards (Matches Image Panel 1 Grid)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HomeGridTile(
                modifier = Modifier.weight(1f),
                title = "Dashboard",
                subtitle = "LAN :${state.port}",
                icon = Icons.Rounded.GridView,
                accent = RaazColors.PurpleNeon,
                onClick = onOpenDashboard
            )
            HomeGridTile(
                modifier = Modifier.weight(1f),
                title = "Settings",
                subtitle = "Bot & Cloud",
                icon = Icons.Rounded.Settings,
                accent = RaazColors.CyanNeon,
                onClick = onOpenSettings
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HomeGridTile(
                modifier = Modifier.weight(1f),
                title = "Logs",
                subtitle = "${state.logs.size} events",
                icon = Icons.Rounded.Terminal,
                accent = RaazColors.GreenNeon,
                onClick = onOpenLogs
            )
            HomeGridTile(
                modifier = Modifier.weight(1f),
                title = "About",
                subtitle = "Guide & Arch",
                icon = Icons.Rounded.Info,
                accent = Color(0xFFC084FC),
                onClick = onOpenAbout
            )
        }

        Spacer(Modifier.height(18.dp))

        // Glowing Bottom Pill Banner (Matches Image Panel 1 Footer)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF4C1D95), Color(0xFF7C3AED), Color(0xFF3B82F6))
                    )
                )
                .border(1.2.dp, Color(0xFFD8B4FE), RoundedCornerShape(18.dp))
                .clickable { showQuickSnippet = true }
                .padding(vertical = 15.dp, horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "One Line Integration",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "with raaz-sdk.aar Dependency",
                    color = Color(0xFFE9D5FF),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showQuickSnippet) {
        val snippet = """
            // 1. Add raaz-sdk.aar in app/libs/
            implementation files('libs/raaz-sdk.aar')

            // 2. Initialize & Start in MainActivity
            RAAZSDK.initialize(this)
            RAAZSDK.start(this)
        """.trimIndent()
        AlertDialog(
            onDismissRequest = { showQuickSnippet = false },
            containerColor = RaazColors.CardElevated,
            title = {
                Text("One Line Integration", color = Color.White, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    text = snippet,
                    color = RaazColors.GreenSoft,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(snippet))
                    Toast.makeText(context, "Snippet copied!", Toast.LENGTH_SHORT).show()
                    showQuickSnippet = false
                }) {
                    Text("Copy Code", color = RaazColors.CyanNeon, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuickSnippet = false }) {
                    Text("Close", color = RaazColors.TextMuted)
                }
            }
        )
    }
}

@Composable
private fun HomeGridTile(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    NeonCard(
        modifier = modifier
            .height(114.dp)
            .clickable { onClick() },
        cornerRadius = 18.dp,
        borderColor = accent.copy(alpha = 0.48f),
        fillColors = listOf(Color(0xFF1D1542), Color(0xFF120C2B))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.18f))
                    .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                color = RaazColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                color = RaazColors.TextSecondary,
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
