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
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.raaz.sdk.RAAZSDK

@Composable
fun HomeScreen(
    state: SdkUiState,
    onOpenIde: () -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLogs: () -> Unit,
    onToggleService: () -> Unit,
    onRestartService: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var mediaDialogMode by remember { mutableStateOf<String?>(null) }

    val statusBorder by animateColorAsState(
        targetValue = if (state.isRunning) RaazColors.GreenNeon.copy(alpha = 0.72f) else RaazColors.RedNeon.copy(alpha = 0.65f),
        label = "statusBorder"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Live Pills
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
                    text = if (state.isRunning) "Always-On Active" else "Offline",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                text = "SDK ${state.version}",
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

        Spacer(Modifier.height(12.dp))

        RaazCrownIcon(modifier = Modifier.size(84.dp))
        Text("RAAZ Studio", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
        Text("IDE Compiler • Local Server • Telegram Bot", color = RaazColors.CyanNeon, fontSize = 12.sp)

        Spacer(Modifier.height(16.dp))

        // Active Status Hero Card
        NeonCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            borderColor = statusBorder,
            fillColors = if (state.isRunning) listOf(Color(0xFF0E3034), Color(0xFF0B1F29))
            else listOf(Color(0xFF331424), Color(0xFF1F0D1A))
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
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (state.isRunning) "Server Running • Uptime ${state.uptime}" else "Tap Start to activate background server",
                            color = if (state.isRunning) RaazColors.GreenSoft else Color(0xFFFCA5A5),
                            fontSize = 12.5.sp
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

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
                    Icon(Icons.Rounded.ContentCopy, "Copy", tint = RaazColors.TextSecondary, modifier = Modifier.size(16.dp))
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Rounded.Send, null, tint = RaazColors.CyanNeon, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Bot: ${state.telegramStatus}", color = RaazColors.TextSecondary, fontSize = 12.sp)
                    }
                    Text(
                        text = if (state.compilerReady) "Compiler: READY" else "Compiler: Setup",
                        color = if (state.compilerReady) RaazColors.GreenSoft else RaazColors.AmberNeon,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (state.isRunning) RaazColors.RedNeon.copy(alpha = 0.22f) else RaazColors.GreenNeon.copy(alpha = 0.25f))
                            .border(1.dp, if (state.isRunning) RaazColors.RedNeon else RaazColors.GreenNeon, RoundedCornerShape(12.dp))
                            .clickable { onToggleService() }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.PowerSettingsNew, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (state.isRunning) "Stop" else "Start", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(RaazColors.VioletGlow.copy(alpha = 0.3f))
                            .border(1.dp, RaazColors.PurpleNeon, RoundedCornerShape(12.dp))
                            .clickable { onRestartService() }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Refresh, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Restart", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // 2x2 Feature Grid
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeGridTile(
                modifier = Modifier.weight(1f),
                title = "APK Studio",
                subtitle = "Create & Compile",
                icon = Icons.Rounded.Code,
                accent = RaazColors.GreenNeon,
                onClick = onOpenIde
            )
            HomeGridTile(
                modifier = Modifier.weight(1f),
                title = "Dashboard",
                subtitle = "Server & Files",
                icon = Icons.Rounded.GridView,
                accent = RaazColors.PurpleNeon,
                onClick = onOpenDashboard
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeGridTile(
                modifier = Modifier.weight(1f),
                title = "Bot & Config",
                subtitle = "Telegram Control",
                icon = Icons.Rounded.Settings,
                accent = RaazColors.CyanNeon,
                onClick = onOpenSettings
            )
            HomeGridTile(
                modifier = Modifier.weight(1f),
                title = "Live Logs",
                subtitle = "${state.logs.size} events",
                icon = Icons.Rounded.Terminal,
                accent = Color(0xFFC084FC),
                onClick = onOpenLogs
            )
        }

        Spacer(Modifier.height(14.dp))

        // Quick Media Player Launcher (Video URL / Image URL)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NeonCard(
                modifier = Modifier
                    .weight(1f)
                    .clickable { mediaDialogMode = "video" },
                cornerRadius = 14.dp,
                borderColor = RaazColors.CyanNeon.copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.Movie, null, tint = RaazColors.CyanNeon, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Play Video URL", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            NeonCard(
                modifier = Modifier
                    .weight(1f)
                    .clickable { mediaDialogMode = "image" },
                cornerRadius = 14.dp,
                borderColor = RaazColors.PurpleNeon.copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.Image, null, tint = RaazColors.PurpleNeon, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Show Image URL", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Bottom CTA Pill
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF4C1D95), Color(0xFF7C3AED), Color(0xFF0284C7))))
                .border(1.2.dp, Color(0xFFD8B4FE), RoundedCornerShape(18.dp))
                .clickable { onOpenIde() }
                .padding(vertical = 14.dp, horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Build Android APKs Directly On Phone", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                Text("Powered by raaz-sdk.aar • Java 8 + D8 + AAPT2", color = Color(0xFFE9D5FF), fontSize = 11.5.sp)
            }
        }
    }

    if (mediaDialogMode != null) {
        var urlInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { mediaDialogMode = null },
            containerColor = RaazColors.CardElevated,
            title = {
                Text(
                    if (mediaDialogMode == "video") "Play Video URL" else "Show Image URL",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("https://...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RaazColors.CyanNeon,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = urlInput.trim()
                    if (clean.isNotEmpty()) {
                        if (mediaDialogMode == "video") RAAZSDK.playVideo(context, clean, "RAAZ Video")
                        else RAAZSDK.showImage(context, clean, "RAAZ Image")
                    }
                    mediaDialogMode = null
                }) { Text("Launch", color = RaazColors.GreenSoft, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { mediaDialogMode = null }) { Text("Cancel", color = RaazColors.TextMuted) }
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
            .height(108.dp)
            .clickable { onClick() },
        cornerRadius = 18.dp,
        borderColor = accent.copy(alpha = 0.48f),
        fillColors = listOf(Color(0xFF1D1542), Color(0xFF120C2B))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.18f))
                    .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, title, tint = accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.height(7.dp))
            Text(title, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(subtitle, color = RaazColors.TextSecondary, fontSize = 11.sp, textAlign = TextAlign.Center)
        }
    }
}
