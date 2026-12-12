package com.raaz.app.ui

import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.raaz.app.data.SdkUiState
import com.raaz.app.theme.NeonCard
import com.raaz.app.theme.RaazColors
import com.raaz.app.theme.RaazCrownIcon
import kotlinx.coroutines.launch

@Composable
fun DashboardScreen(
    state: SdkUiState,
    onFetchEndpoint: suspend (String) -> String
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var showWebView by remember { mutableStateOf(false) }
    var endpointTitle by remember { mutableStateOf<String?>(null) }
    var endpointBody by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        // Browser URL Bar (Matches Image Panel 3 Top Bar)
        NeonCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 14.dp,
            borderColor = RaazColors.CyanNeon.copy(alpha = 0.55f),
            fillColors = listOf(Color(0xFF1F1D4A), Color(0xFF141133))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        clipboard.setText(AnnotatedString(state.localUrl))
                        Toast.makeText(context, "URL copied!", Toast.LENGTH_SHORT).show()
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = RaazColors.CyanNeon,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = state.localUrl,
                    color = RaazColors.TextPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy",
                    tint = RaazColors.TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // RAAZ SDK Server Header Card
        NeonCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp,
            borderColor = RaazColors.PurpleNeon.copy(alpha = 0.65f),
            fillColors = listOf(Color(0xFF2B175E), Color(0xFF1B1040))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(RaazColors.PurpleNeon.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    RaazCrownIcon(modifier = Modifier.size(38.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "RAAZ SDK Server",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (state.isRunning) RaazColors.GreenNeon else RaazColors.RedNeon)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (state.isRunning) "Online • Live Polling (1.5s)" else "Offline",
                            color = if (state.isRunning) RaazColors.GreenSoft else Color(0xFFFCA5A5),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // 2x2 Metrics Grid (Exact match: Uptime, Port, Clients, Version)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Schedule,
                accent = RaazColors.CyanNeon,
                label = "Uptime",
                value = state.uptime
            )
            MetricTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Dns,
                accent = Color(0xFF60A5FA),
                label = "Port",
                value = state.port.toString()
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Group,
                accent = Color(0xFF818CF8),
                label = "Clients",
                value = state.clients.toString()
            )
            MetricTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Verified,
                accent = RaazColors.PurpleNeon,
                label = "Version",
                value = state.version
            )
        }

        Spacer(Modifier.height(16.dp))

        // Server Activity Live Graph Card (Matches Image Panel 3 Neon Green Wave)
        NeonCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            borderColor = RaazColors.IndigoBorder.copy(alpha = 0.65f)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Server Activity",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (state.isRunning) RaazColors.GreenNeon.copy(alpha = 0.2f)
                                else RaazColors.RedNeon.copy(alpha = 0.2f)
                            )
                            .border(
                                1.dp,
                                if (state.isRunning) RaazColors.GreenNeon else RaazColors.RedNeon,
                                RoundedCornerShape(50)
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (state.isRunning) RaazColors.GreenNeon else RaazColors.RedNeon,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (state.isRunning) "Active" else "Idle",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                LiveActivityChart(
                    points = state.activityPoints,
                    isRunning = state.isRunning,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(124.dp)
                )

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "API Endpoints (Tap to inspect live JSON)",
                    color = RaazColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("/api/status", "/api/config", "/api/logs").forEach { path ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF231D4F))
                                .border(1.dp, RaazColors.IndigoBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    endpointTitle = path
                                    endpointBody = "Fetching $path..."
                                    scope.launch {
                                        endpointBody = onFetchEndpoint(path)
                                    }
                                }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = path,
                                color = RaazColors.CyanNeon,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Bright Green Open Dashboard CTA (Matches Image Panel 3)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF15803D), Color(0xFF22C55E))
                            )
                        )
                        .clickable { showWebView = true }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Open Dashboard",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    // Endpoint Live JSON Inspector Dialog
    if (endpointTitle != null) {
        AlertDialog(
            onDismissRequest = { endpointTitle = null },
            containerColor = RaazColors.CardElevated,
            title = {
                Text(
                    text = "GET $endpointTitle",
                    color = RaazColors.CyanNeon,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF090514))
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    Text(
                        text = endpointBody,
                        color = RaazColors.GreenSoft,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(endpointBody))
                    Toast.makeText(context, "JSON copied", Toast.LENGTH_SHORT).show()
                }) {
                    Text("Copy JSON", color = RaazColors.CyanNeon, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { endpointTitle = null }) {
                    Text("Close", color = RaazColors.TextMuted)
                }
            }
        )
    }

    // Full-Screen In-App Local Server WebView Modal
    if (showWebView) {
        Dialog(
            onDismissRequest = { showWebView = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(RaazColors.BgTop)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(RaazColors.CardElevated)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.localUrl,
                        color = RaazColors.CyanNeon,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(state.localUrl)))
                        }
                    }) {
                        Text("Browser", color = RaazColors.GreenSoft, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { showWebView = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            webViewClient = WebViewClient()
                            loadUrl(state.localUrl)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun MetricTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    accent: Color,
    label: String,
    value: String
) {
    NeonCard(
        modifier = modifier,
        cornerRadius = 16.dp,
        borderColor = accent.copy(alpha = 0.45f),
        fillColors = listOf(Color(0xFF191C42), Color(0xFF111330))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(text = label, color = RaazColors.TextSecondary, fontSize = 12.sp)
                Text(
                    text = value,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun LiveActivityChart(
    points: List<Int>,
    isRunning: Boolean,
    modifier: Modifier = Modifier
) {
    val lineColor = if (isRunning) RaazColors.GreenNeon else RaazColors.TextMuted
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0B071C))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
            .padding(8.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (points.size < 2) return@Canvas
            val w = size.width
            val h = size.height
            val stepX = w / (points.size - 1)

            // Subtle horizontal grid lines
            for (g in 1..3) {
                val y = h * (g / 4f)
                drawLine(
                    color = Color.White.copy(alpha = 0.06f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f
                )
            }

            val linePath = Path()
            val fillPath = Path()

            points.forEachIndexed { idx, value ->
                val x = idx * stepX
                val norm = (value.coerceIn(5, 100) / 100f)
                val y = h - (norm * h * 0.85f) - h * 0.06f
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(w, h)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.36f), Color.Transparent)
                )
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Glowing nodes
            points.forEachIndexed { idx, value ->
                if (idx % 3 == 0 || idx == points.lastIndex) {
                    val x = idx * stepX
                    val y = h - ((value.coerceIn(5, 100) / 100f) * h * 0.85f) - h * 0.06f
                    drawCircle(color = lineColor.copy(alpha = 0.35f), radius = 10f, center = Offset(x, y))
                    drawCircle(color = Color.White, radius = 4f, center = Offset(x, y))
                }
            }
        }
    }
}
