package com.raaz.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raaz.app.data.SdkUiState
import com.raaz.app.theme.NeonCard
import com.raaz.app.theme.RaazColors
import com.raaz.sdk.RaazConfig
import com.raaz.sdk.engine.ConfigEngine
import com.raaz.sdk.engine.UpdateManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    state: SdkUiState,
    initialConfig: RaazConfig,
    onSaveAndRestart: (RaazConfig) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var botToken by remember { mutableStateOf(initialConfig.telegramBotToken ?: "") }
    var authChats by remember { mutableStateOf(initialConfig.authorizedChatIds ?: "") }
    var serverPort by remember { mutableStateOf(initialConfig.serverPort.toString()) }
    var notifTitle by remember { mutableStateOf(initialConfig.notificationTitle ?: "RAAZ Always-On SDK") }
    var autoBoot by remember { mutableStateOf(initialConfig.autoStartOnBoot) }
    var supaUrl by remember { mutableStateOf(initialConfig.supabaseUrl ?: "") }
    var supaKey by remember { mutableStateOf(initialConfig.supabaseAnonKey ?: "") }
    var updateUrl by remember { mutableStateOf(initialConfig.updateManifestUrl ?: "") }
    var updateResult by remember { mutableStateOf<String?>(null) }

    val isIgnoringBattery = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val pm = context.getSystemService(PowerManager::class.java)
            pm?.isIgnoringBatteryOptimizations(context.packageName) == true
        } else true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Telegram Bot Control Card (Matches Image Panel 2)
        NeonCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = RaazColors.CyanNeon.copy(alpha = 0.6f),
            fillColors = listOf(Color(0xFF102446), Color(0xFF121233))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            tint = RaazColors.CyanNeon,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Telegram Bot Control",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (state.botUsername.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(RaazColors.CyanNeon.copy(alpha = 0.18f))
                                .clickable {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/${state.botUsername}"))
                                        )
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Open Bot", color = RaazColors.CyanNeon, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Rounded.OpenInNew, null, tint = RaazColors.CyanNeon, modifier = Modifier.size(13.dp))
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Status: ${state.telegramStatus}",
                    color = RaazColors.GreenSoft,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Commands: /start  /status  /config  /server  /update  /logs  /restart  /ping",
                    color = RaazColors.TextMuted,
                    fontSize = 11.sp
                )

                Spacer(Modifier.height(12.dp))
                RaazInputField("Telegram Bot Token (Pre-connected)", botToken) { botToken = it }
                Spacer(Modifier.height(10.dp))
                RaazInputField("Authorized Chat IDs (comma separated, blank = all)", authChats) { authChats = it }
            }
        }

        // Local Server & Always-On Boot Config
        NeonCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = RaazColors.PurpleNeon.copy(alpha = 0.55f)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Tune, null, tint = RaazColors.PurpleNeon, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Server & Boot Engine", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                RaazInputField(
                    label = "Local Server Port (1025 - 65534)",
                    value = serverPort,
                    keyboardType = KeyboardType.Number
                ) { serverPort = it.filter { ch -> ch.isDigit() } }
                Spacer(Modifier.height(10.dp))
                RaazInputField("Foreground Notification Title", notifTitle) { notifTitle = it }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto Start on Boot", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("Phone restart hote hi SDK + Server auto-launch", color = RaazColors.TextMuted, fontSize = 11.sp)
                    }
                    Switch(
                        checked = autoBoot,
                        onCheckedChange = { autoBoot = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = RaazColors.GreenNeon
                        )
                    )
                }
            }
        }

        // Supabase Remote Config & Auto Update
        NeonCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = RaazColors.IndigoBorder.copy(alpha = 0.6f)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Shield, null, tint = RaazColors.GreenNeon, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Supabase Remote Config & Update", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(4.dp))
                Text("Sync State: ${state.supabaseStatus}", color = RaazColors.TextSecondary, fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))
                RaazInputField("Supabase Project URL (optional)", supaUrl) { supaUrl = it }
                Spacer(Modifier.height(10.dp))
                RaazInputField("Supabase Anon Key (optional)", supaKey) { supaKey = it }
                Spacer(Modifier.height(10.dp))
                RaazInputField("Update Manifest JSON URL (optional)", updateUrl) { updateUrl = it }

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RaazColors.VioletGlow.copy(alpha = 0.3f))
                            .border(1.dp, RaazColors.PurpleNeon, RoundedCornerShape(10.dp))
                            .clickable {
                                ConfigEngine.syncRemoteConfigAsync(context)
                                Toast.makeText(context, "Supabase sync triggered", Toast.LENGTH_SHORT).show()
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Sync Supabase", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RaazColors.CyanNeon.copy(alpha = 0.2f))
                            .border(1.dp, RaazColors.CyanNeon, RoundedCornerShape(10.dp))
                            .clickable {
                                updateResult = "Checking update..."
                                scope.launch {
                                    updateResult = withContext(Dispatchers.IO) {
                                        UpdateManager.checkUpdateSync(context)
                                    }
                                }
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Check Update", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (updateResult != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = updateResult ?: "",
                        color = RaazColors.GreenSoft,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Always-On Background Reliability (Battery Optimization)
        NeonCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = RaazColors.AmberNeon.copy(alpha = 0.55f),
            fillColors = listOf(Color(0xFF2E2212), Color(0xFF1A130D))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            runCatching {
                                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                context.startActivity(intent)
                            }
                        }
                    }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Bolt, null, tint = RaazColors.AmberNeon, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isIgnoringBattery) "24x7 Unrestricted Background Active" else "Enable Unrestricted Background",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Tap to whitelist battery optimization so polling never sleeps",
                        color = Color(0xFFFDE68A),
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Save & Restart CTA
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(RaazColors.VioletGlow, RaazColors.PurpleNeon, RaazColors.CyanNeon)
                    )
                )
                .clickable {
                    val cfg = RaazConfig().apply {
                        telegramBotToken = botToken.trim()
                        authorizedChatIds = authChats.trim()
                        supabaseUrl = supaUrl.trim()
                        supabaseAnonKey = supaKey.trim()
                        updateManifestUrl = updateUrl.trim()
                        this.serverPort = serverPort.toIntOrNull()?.takeIf { it in 1025..65534 } ?: 8080
                        autoStartOnBoot = autoBoot
                        notificationTitle = notifTitle.ifBlank { "RAAZ Always-On SDK" }
                    }
                    onSaveAndRestart(cfg)
                    Toast.makeText(context, "Settings saved & SDK restarted!", Toast.LENGTH_SHORT).show()
                }
                .padding(vertical = 15.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Save Config & Restart SDK",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun RaazInputField(
    label: String,
    value: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 12.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = RaazColors.CyanNeon,
            unfocusedBorderColor = RaazColors.IndigoBorder.copy(alpha = 0.6f),
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedLabelColor = RaazColors.CyanNeon,
            unfocusedLabelColor = RaazColors.TextMuted,
            cursorColor = RaazColors.CyanNeon
        )
    )
}
