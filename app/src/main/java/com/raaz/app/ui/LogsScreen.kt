package com.raaz.app.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

@Composable
fun LogsScreen(
    state: SdkUiState,
    onTogglePolling: () -> Unit,
    onClearLogs: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedFilter by remember { mutableStateOf("ALL") }
    val filters = listOf("ALL", "SERVER", "TELEGRAM", "SERVICE", "CONFIG", "BOOT", "SDK")

    val filteredLogs = remember(state.logs, selectedFilter) {
        if (selectedFilter == "ALL") state.logs
        else state.logs.filter { it.contains("[$selectedFilter]", ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Top Live Control Bar
        NeonCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            borderColor = RaazColors.GreenNeon.copy(alpha = 0.5f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(if (state.isPollingActive) RaazColors.GreenNeon else RaazColors.AmberNeon)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.isPollingActive) "LIVE LOG MONITOR" else "POLLING PAUSED",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${filteredLogs.size} entries • auto-refresh 1.5s",
                        color = RaazColors.TextSecondary,
                        fontSize = 11.sp
                    )
                }

                IconButton(onClick = onTogglePolling) {
                    Icon(
                        imageVector = if (state.isPollingActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Pause/Resume",
                        tint = RaazColors.CyanNeon
                    )
                }
                IconButton(onClick = {
                    val text = filteredLogs.joinToString("\n")
                    clipboard.setText(AnnotatedString(text))
                    Toast.makeText(context, "Logs copied", Toast.LENGTH_SHORT).show()
                }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = RaazColors.TextSecondary)
                }
                IconButton(onClick = onClearLogs) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Clear", tint = RaazColors.RedNeon)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filters.forEach { tag ->
                val active = selectedFilter == tag
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (active) RaazColors.PurpleNeon else RaazColors.CardDark)
                        .border(
                            1.dp,
                            if (active) Color(0xFFE9D5FF) else RaazColors.IndigoBorder.copy(alpha = 0.5f),
                            RoundedCornerShape(50)
                        )
                        .clickable { selectedFilter = tag }
                        .padding(horizontal = 13.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = tag,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Dark Terminal Output Box
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF070412))
                .border(1.dp, RaazColors.GreenNeon.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                .padding(12.dp)
        ) {
            if (filteredLogs.isEmpty()) {
                Text(
                    text = "Waiting for live SDK events...",
                    color = RaazColors.TextMuted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredLogs) { line ->
                        val lineColor = when {
                            line.contains("[TELEGRAM]") -> RaazColors.CyanNeon
                            line.contains("[SERVER]") -> RaazColors.GreenSoft
                            line.contains("[SECURITY]") -> RaazColors.AmberNeon
                            line.contains("[BOOT]") -> Color(0xFFF472B6)
                            else -> Color(0xFFE2E8F0)
                        }
                        Text(
                            text = line,
                            color = lineColor,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}
