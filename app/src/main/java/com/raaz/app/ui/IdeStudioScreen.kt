package com.raaz.app.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.SmartButton
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.ToggleOn
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ArrowDropDownCircle
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raaz.app.data.SdkUiState
import com.raaz.app.codegen.DesignerGenerationResult
import com.raaz.app.codegen.DesignerJavaGenerator
import com.raaz.app.codegen.DesignerWidgetSpec
import com.raaz.app.theme.NeonCard
import com.raaz.app.theme.RaazColors
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Blocks
import com.composables.icons.lucide.Folder
import com.composables.icons.lucide.House
import com.composables.icons.lucide.Package
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Settings2
import com.composables.icons.lucide.Wrench
import com.raaz.sdk.RAAZSDK
import com.raaz.sdk.compiler.ApkCompilerEngine
import com.raaz.sdk.compiler.ToolchainManager
import com.raaz.sdk.engine.StorageManager
import com.raaz.sdk.engine.UpdateManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

private enum class WorkspaceTab(val label: String) {
    FILES("Files"),
    DESIGN("Design"),
    BLOCKS("Blocks"),
    EDITOR("Editor"),
    CONSOLE("Build Log")
}

private enum class AppTemplate(val title: String, val desc: String) {
    NEON_DARK("Neon Dark App", "Dark UI + Interactive Button"),
    MATERIAL_FORM("Material Form", "Name, email and submit form"),
    TODO("Todo List", "Add and complete tasks"),
    LANDING("Landing Page", "Hero card with call to action"),
    WEBVIEW("WebView App", "Load any website as APK"),
    COUNTER("Counter App", "Click counter + reset UI"),
    NATIVE_BRIDGE("Native Bridge", "Java app ready for optional NDK code")
}


private data class DesignerWidget(
    val id: String,
    val type: String,
    val label: String,
    val x: Float,
    val y: Float,
    val widthDp: Int = -2,
    val heightDp: Int = -2,
    val textSizeSp: Float = 18f,
    val textColor: String = "#1E1B4B",
    val backgroundColor: String = "#E0E7FF",
    val contentDescription: String = "",
    val paddingDp: Int = 4,
    val visible: Boolean = true
)

private data class DesignerPaletteItem(val type: String, val icon: ImageVector)

private val designerPalette = listOf(
    DesignerPaletteItem("TextView", Icons.Rounded.TextFields),
    DesignerPaletteItem("Button", Icons.Rounded.SmartButton),
    DesignerPaletteItem("ImageView", Icons.Rounded.Image),
    DesignerPaletteItem("EditText", Icons.Rounded.Edit),
    DesignerPaletteItem("LinearLayout", Icons.Rounded.ViewColumn),
    DesignerPaletteItem("ScrollView", Icons.Rounded.SwapVert),
    DesignerPaletteItem("CheckBox", Icons.Rounded.CheckBox),
    DesignerPaletteItem("RadioButton", Icons.Rounded.RadioButtonChecked),
    DesignerPaletteItem("Switch", Icons.Rounded.ToggleOn),
    DesignerPaletteItem("ProgressBar", Icons.Rounded.Cached),
    DesignerPaletteItem("SeekBar", Icons.Rounded.Tune),
    DesignerPaletteItem("Spinner", Icons.Rounded.ArrowDropDownCircle)
)

private fun designerColor(value: String, fallback: Color): Color =
    runCatching { Color(android.graphics.Color.parseColor(value)) }.getOrDefault(fallback)

private fun defaultDesignerWidth(type: String): Int = when (type) {
    "ImageView" -> 64
    "LinearLayout", "ScrollView" -> 120
    else -> -2
}

private fun defaultDesignerHeight(type: String): Int = when (type) {
    "ImageView" -> 64
    "LinearLayout", "ScrollView" -> 72
    else -> -2
}

@Composable
private fun DesignerWidgetPreview(widget: DesignerWidget) {
    val textColor = designerColor(widget.textColor, Color(0xFF1E1B4B))
    val background = designerColor(widget.backgroundColor, Color(0xFFE0E7FF))
    val compactText = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
    when (widget.type) {
        "TextView" -> Text(widget.label, color = textColor, fontSize = widget.textSizeSp.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = compactText)
        "Button" -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.SmartButton, contentDescription = null, tint = textColor, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(widget.label, color = textColor, fontSize = widget.textSizeSp.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        "ImageView" -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.fillMaxSize()) {
            Icon(Icons.Rounded.Image, contentDescription = widget.label, tint = textColor, modifier = Modifier.size(28.dp))
            Text(widget.label, color = textColor, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        "EditText" -> Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Edit, contentDescription = null, tint = textColor.copy(alpha = .7f), modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(widget.label, color = textColor.copy(alpha = .75f), fontSize = widget.textSizeSp.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        "LinearLayout" -> Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.ViewColumn, contentDescription = null, tint = textColor, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(widget.label, color = textColor, fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        "ScrollView" -> Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.SwapVert, contentDescription = null, tint = textColor, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(widget.label, color = textColor, fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        "CheckBox" -> Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CheckBox, contentDescription = null, tint = textColor, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(4.dp))
            Text(widget.label, color = textColor, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        "RadioButton" -> Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.RadioButtonChecked, contentDescription = null, tint = textColor, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(4.dp))
            Text(widget.label, color = textColor, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        "Switch" -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text(widget.label, color = textColor, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            Icon(Icons.Rounded.ToggleOn, contentDescription = null, tint = textColor, modifier = Modifier.size(19.dp))
        }
        "ProgressBar" -> Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(widget.label, color = textColor, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(textColor.copy(alpha = .25f))) {
                Box(Modifier.fillMaxWidth(.6f).height(5.dp).clip(CircleShape).background(textColor))
            }
        }
        "SeekBar" -> Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(widget.label, color = textColor, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(textColor.copy(alpha = .25f))) {
                Box(Modifier.fillMaxWidth(.5f).height(5.dp).clip(CircleShape).background(textColor))
            }
        }
        "Spinner" -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text(widget.label, color = textColor, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            Icon(Icons.Rounded.ArrowDropDownCircle, contentDescription = null, tint = textColor, modifier = Modifier.size(18.dp))
        }
        else -> Text(widget.label, color = textColor, fontSize = widget.textSizeSp.sp)
    }
}

@Composable
private fun VisualDesignerPanel(projectDir: File, onSourceGenerated: (File, String) -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val widgets = remember(projectDir.absolutePath) { mutableStateListOf<DesignerWidget>() }
    var panel by remember { mutableStateOf("View") }
    var dragType by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var selectedId by remember(projectDir.absolutePath) { mutableStateOf<String?>(null) }
    var loaded by remember(projectDir.absolutePath) { mutableStateOf(false) }

    LaunchedEffect(projectDir.absolutePath) {
        val loadedWidgets = withContext(Dispatchers.IO) {
            runCatching {
                val file = File(projectDir, ".raaz/design.json")
                val array = if (file.exists()) JSONArray(file.readText()) else JSONArray()
                (0 until array.length()).mapNotNull { index ->
                    val item = array.optJSONObject(index) ?: return@mapNotNull null
                    val type = item.optString("type", "TextView")
                    val usesDp = item.optString("positionUnit") == "dp"
                    DesignerWidget(
                        id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
                        type = type,
                        label = item.optString("label", type),
                        x = (item.optDouble("x", 18.0).toFloat() / if (usesDp) 1f else density).coerceIn(0f, 2000f),
                        y = (item.optDouble("y", 70.0).toFloat() / if (usesDp) 1f else density).coerceIn(0f, 3000f),
                        widthDp = item.optInt("widthDp", defaultDesignerWidth(type)),
                        heightDp = item.optInt("heightDp", defaultDesignerHeight(type)),
                        textSizeSp = item.optDouble("textSizeSp", 18.0).toFloat(),
                        textColor = item.optString("textColor", "#1E1B4B"),
                        backgroundColor = item.optString("backgroundColor", "#E0E7FF"),
                        contentDescription = item.optString("contentDescription", ""),
                        paddingDp = item.optInt("paddingDp", 4).coerceIn(0, 128),
                        visible = item.optBoolean("visible", true)
                    )
                }
            }.getOrDefault(emptyList())
        }
        widgets.clear()
        widgets.addAll(loadedWidgets)
        loaded = true
    }

    LaunchedEffect(widgets.toList(), loaded) {
        if (loaded) {
            val serialized = JSONArray().apply {
                widgets.forEach { item ->
                    put(JSONObject()
                        .put("id", item.id)
                        .put("type", item.type)
                        .put("label", item.label)
                        .put("x", item.x)
                        .put("y", item.y)
                        .put("positionUnit", "dp")
                        .put("widthDp", item.widthDp)
                        .put("heightDp", item.heightDp)
                        .put("textSizeSp", item.textSizeSp)
                        .put("textColor", item.textColor)
                        .put("backgroundColor", item.backgroundColor)
                        .put("contentDescription", item.contentDescription)
                        .put("paddingDp", item.paddingDp)
                        .put("visible", item.visible))
                }
            }.toString(2)
            withContext(Dispatchers.IO) {
                runCatching {
                    File(projectDir, ".raaz").mkdirs()
                    File(projectDir, ".raaz/design.json").writeText(serialized)
                }
            }
        }
    }

    fun addWidget(type: String, x: Float = 18f, y: Float = 70f) {
        val defaultLabel = when (type) {
            "EditText" -> "Enter text"
            "ImageView" -> "Image"
            "LinearLayout" -> "Vertical layout"
            "ScrollView" -> "Scroll container"
            else -> type
        }
        val newWidget = DesignerWidget(
            id = UUID.randomUUID().toString(),
            type = type,
            label = defaultLabel,
            x = x.coerceIn(4f, 155f),
            y = y.coerceIn(60f, 390f),
            widthDp = defaultDesignerWidth(type),
            heightDp = defaultDesignerHeight(type)
        )
        widgets.add(newWidget)
        selectedId = newWidget.id
    }

    fun updateWidget(widgetId: String, transform: (DesignerWidget) -> DesignerWidget) {
        val index = widgets.indexOfFirst { it.id == widgetId }
        if (index >= 0) widgets[index] = transform(widgets[index])
    }

    val selectedWidget = widgets.firstOrNull { it.id == selectedId }
    Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp).verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Visual Designer", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Text("Local canvas · changes save to .raaz/design.json", color = RaazColors.TextMuted, fontSize = 11.sp)
            }
            TextButton(onClick = {
                val result = DesignerJavaGenerator.generate(
                    readPackageFromManifest(projectDir),
                    widgets.map {
                        DesignerWidgetSpec(
                            id = it.id,
                            type = it.type,
                            label = it.label,
                            x = it.x,
                            y = it.y,
                            widthDp = it.widthDp,
                            heightDp = it.heightDp,
                            textSizeSp = it.textSizeSp,
                            textColor = it.textColor,
                            backgroundColor = it.backgroundColor,
                            contentDescription = it.contentDescription,
                            paddingDp = it.paddingDp,
                            visible = it.visible
                        )
                    }
                )
                when (result) {
                    is DesignerGenerationResult.Success -> {
                        val target = findFirstFileByName(projectDir, "MainActivity.java")
                            ?: File(projectDir, "src/${readPackageFromManifest(projectDir).replace('.', '/')}/MainActivity.java")
                        onSourceGenerated(target, result.source)
                    }
                    is DesignerGenerationResult.Failure -> Toast.makeText(
                        context,
                        result.errors.joinToString(" "),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }) {
                Text("Generate Java", color = RaazColors.CyanNeon, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            listOf("View", "Events", "Logic", "Drawables", "NDK").forEach { name ->
                Box(
                    Modifier.clip(RoundedCornerShape(50)).background(if (panel == name) RaazColors.VioletGlow else RaazColors.CardDark)
                        .clickable { panel = name }.padding(horizontal = 11.dp, vertical = 7.dp)
                ) { Text(name, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (panel == "NDK") {
            NdkPanel()
        } else if (panel != "View") {
            NeonCard(Modifier.fillMaxWidth(), borderColor = RaazColors.AmberNeon.copy(alpha = .55f)) {
                Column(Modifier.padding(14.dp)) {
                    Text("${panel} editing is not connected yet", color = Color.White, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text("This section is shown as unavailable until a real generator is implemented.", color = RaazColors.TextMuted, fontSize = 12.sp)
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().height(390.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.width(92.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Widgets", color = RaazColors.CyanNeon, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    designerPalette.forEach { paletteItem ->
                        Box(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(RaazColors.CardElevated)
                                .pointerInput(paletteItem.type) {
                                    detectDragGestures(
                                        onDragStart = { dragType = paletteItem.type; dragOffset = Offset.Zero },
                                        onDrag = { _, amount -> dragOffset += Offset(amount.x / density, amount.y / density) },
                                        onDragEnd = { addWidget(paletteItem.type, 18f + dragOffset.x, 70f + dragOffset.y); dragType = null },
                                        onDragCancel = { dragType = null }
                                    )
                                }
                                .clickable { addWidget(paletteItem.type, 18f, 70f + widgets.size * 38f) }
                                .padding(horizontal = 5.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Icon(paletteItem.icon, contentDescription = paletteItem.type, tint = RaazColors.CyanNeon, modifier = Modifier.size(19.dp))
                                Text(paletteItem.type, color = Color.White, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                Box(
                    Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(14.dp)).background(Color(0xFF090B12))
                        .border(1.dp, RaazColors.CyanNeon.copy(alpha = .55f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(Modifier.padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(projectDir.name, color = RaazColors.TextMuted, fontSize = 10.sp)
                        Box(
                            Modifier.padding(top = 7.dp).widthIn(min = 150.dp, max = 205.dp).height(360.dp)
                                .clip(RoundedCornerShape(18.dp)).background(Color(0xFFF8FAFC))
                                .border(3.dp, Color(0xFF475569), RoundedCornerShape(18.dp))
                        ) {
                            Text("Preview", color = Color(0xFF64748B), modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp), fontSize = 11.sp)
                            widgets.filter { it.visible }.forEach { item ->
                                var widgetModifier = Modifier.offset(x = item.x.dp, y = item.y.dp)
                                if (item.widthDp > 0) widgetModifier = widgetModifier.width(item.widthDp.dp)
                                if (item.heightDp > 0) widgetModifier = widgetModifier.height(item.heightDp.dp)
                                Box(
                                    widgetModifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(designerColor(item.backgroundColor, Color(0xFFE0E7FF)))
                                        .border(if (item.id == selectedId) 1.dp else 0.dp, if (item.id == selectedId) Color(0xFF7C3AED) else Color.Transparent, RoundedCornerShape(5.dp))
                                        .pointerInput(item.id) {
                                            detectDragGestures(
                                                onDragStart = { selectedId = item.id },
                                                onDrag = { _, amount ->
                                                    val index = widgets.indexOfFirst { it.id == item.id }
                                                    if (index >= 0) {
                                                        val current = widgets[index]
                                                        widgets[index] = current.copy(
                                                            x = (current.x + amount.x / density).coerceIn(4f, 155f),
                                                            y = (current.y + amount.y / density).coerceIn(60f, 390f)
                                                        )
                                                    }
                                                }
                                            )
                                        }
                                        .clickable { selectedId = item.id }
                                        .padding(horizontal = 7.dp, vertical = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(Modifier.padding(item.paddingDp.dp)) { DesignerWidgetPreview(item) }
                                }
                            }
                            if (widgets.isEmpty()) Text("Tap a widget to place it", color = Color(0xFF64748B), modifier = Modifier.align(Alignment.Center), fontSize = 12.sp)
                        }
                    }
                }
            }
            selectedWidget?.let { widget ->
                Spacer(Modifier.height(8.dp))
                Text("Properties · ${widget.type} · ${widget.id.take(8)}", color = RaazColors.TextSecondary, fontSize = 10.sp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = widget.label,
                        onValueChange = { value -> updateWidget(widget.id) { it.copy(label = value) } },
                        modifier = Modifier.weight(1f),
                        label = { Text(if (widget.type == "EditText") "Hint text" else "Text / label") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = RaazColors.CyanNeon, unfocusedBorderColor = RaazColors.IndigoBorder)
                    )
                    IconButton(onClick = { widgets.removeAll { it.id == widget.id }; selectedId = null }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete selected widget", tint = RaazColors.RedNeon)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = widget.widthDp.toString(),
                        onValueChange = { it.toIntOrNull()?.takeIf { value -> value == -2 || value in 1..2000 }?.let { value -> updateWidget(widget.id) { current -> current.copy(widthDp = value) } } },
                        modifier = Modifier.weight(1f), label = { Text("Width dp") }, singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = RaazColors.CyanNeon, unfocusedBorderColor = RaazColors.IndigoBorder)
                    )
                    OutlinedTextField(
                        value = widget.heightDp.toString(),
                        onValueChange = { it.toIntOrNull()?.takeIf { value -> value == -2 || value in 1..2000 }?.let { value -> updateWidget(widget.id) { current -> current.copy(heightDp = value) } } },
                        modifier = Modifier.weight(1f), label = { Text("Height dp") }, singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = RaazColors.CyanNeon, unfocusedBorderColor = RaazColors.IndigoBorder)
                    )
                    TextButton(onClick = { updateWidget(widget.id) { it.copy(widthDp = -2, heightDp = -2) } }) { Text("Wrap", color = RaazColors.CyanNeon, fontSize = 11.sp) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = widget.textSizeSp.toString(),
                        onValueChange = { it.toFloatOrNull()?.let { value -> updateWidget(widget.id) { current -> current.copy(textSizeSp = value) } } },
                        modifier = Modifier.weight(.65f), label = { Text("Text sp") }, singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = RaazColors.CyanNeon, unfocusedBorderColor = RaazColors.IndigoBorder)
                    )
                    OutlinedTextField(
                        value = widget.textColor,
                        onValueChange = { value -> updateWidget(widget.id) { it.copy(textColor = value) } },
                        modifier = Modifier.weight(1f), label = { Text("Text #HEX") }, singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = RaazColors.CyanNeon, unfocusedBorderColor = RaazColors.IndigoBorder)
                    )
                    OutlinedTextField(
                        value = widget.backgroundColor,
                        onValueChange = { value -> updateWidget(widget.id) { it.copy(backgroundColor = value) } },
                        modifier = Modifier.weight(1f), label = { Text("Fill #HEX") }, singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = RaazColors.CyanNeon, unfocusedBorderColor = RaazColors.IndigoBorder)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = widget.contentDescription,
                        onValueChange = { value -> updateWidget(widget.id) { it.copy(contentDescription = value) } },
                        modifier = Modifier.weight(1f), label = { Text("Accessibility description") }, singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = RaazColors.CyanNeon, unfocusedBorderColor = RaazColors.IndigoBorder)
                    )
                    OutlinedTextField(
                        value = widget.paddingDp.toString(),
                        onValueChange = { it.toIntOrNull()?.takeIf { value -> value in 0..128 }?.let { value -> updateWidget(widget.id) { current -> current.copy(paddingDp = value) } } },
                        modifier = Modifier.width(105.dp), label = { Text("Padding dp") }, singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = RaazColors.CyanNeon, unfocusedBorderColor = RaazColors.IndigoBorder)
                    )
                    TextButton(onClick = { updateWidget(widget.id) { it.copy(visible = !it.visible) } }) {
                        Text(if (widget.visible) "Visible" else "Hidden", color = if (widget.visible) RaazColors.CyanNeon else RaazColors.AmberNeon, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun IdeStudioScreen(
    state: SdkUiState,
    onRefreshSdk: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var refreshTick by remember { mutableIntStateOf(0) }
    var selectedProject by remember { mutableStateOf<File?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var projectToDelete by remember { mutableStateOf<File?>(null) }
    var showToolchainDialog by remember { mutableStateOf(false) }
    var toolchainMsg by remember { mutableStateOf("") }
    var isSettingUpToolchain by remember { mutableStateOf(false) }

    val projects = remember(refreshTick) {
        val root = StorageManager.getProjectsDir(context)
        root.listFiles()?.filter { it.isDirectory }?.sortedByDescending { it.lastModified() } ?: emptyList()
    }

    if (selectedProject != null && selectedProject!!.exists()) {
        ProjectWorkspaceView(
            projectDir = selectedProject!!,
            compilerReady = state.compilerReady,
            onBack = {
                selectedProject = null
                refreshTick++
            },
            onRequestSetupToolchain = {
                toolchainMsg = ToolchainManager.getStatusReport(context)
                showToolchainDialog = true
            }
        )
    } else {
        var homeSection by remember { mutableStateOf("Home") }
        Column(Modifier.fillMaxSize()) {
            if (homeSection == "Home") {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Top IDE Header + Create App CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "RAAZ IDE",
                        color = Color.White,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Native Android workspace · Local projects · On-device build",
                        color = RaazColors.CyanNeon,
                        fontSize = 11.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.horizontalGradient(listOf(RaazColors.VioletGlow, RaazColors.CyanNeon)))
                        .clickable { showCreateDialog = true }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New App", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            NeonCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                borderColor = RaazColors.CyanNeon.copy(alpha = .45f),
                fillColors = listOf(Color(0xFF12389C), Color(0xFF26106C))
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Create Your App", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Design, edit, build", color = RaazColors.CyanNeon, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Canvas preview · source files · local projects", color = Color.White.copy(alpha = .86f), fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FeaturePill("Templates")
                        FeaturePill("Canvas preview")
                        FeaturePill("Local storage")
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "Your Android Projects (${projects.size})",
                color = RaazColors.TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            if (projects.isEmpty()) {
                NeonCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = RaazColors.IndigoBorder.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.Android, null, tint = RaazColors.GreenNeon, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("No Projects Yet", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Create a local Android project, edit its files, explore the visual canvas, and build when the on-device toolchain is ready.",
                            color = RaazColors.TextMuted,
                            fontSize = 12.sp
                        )
                        Spacer(Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(RaazColors.VioletGlow)
                                .clickable { showCreateDialog = true }
                                .padding(horizontal = 20.dp, vertical = 11.dp)
                        ) {
                            Text("Create First Android App", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(projects, key = { it.absolutePath }) { proj ->
                        val pkgName = remember(proj.absolutePath, refreshTick) { readPackageFromManifest(proj) }
                        NeonCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedProject = proj },
                            cornerRadius = 16.dp,
                            borderColor = RaazColors.PurpleNeon.copy(alpha = 0.48f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(RaazColors.GreenNeon.copy(alpha = 0.16f))
                                        .border(1.dp, RaazColors.GreenNeon.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Android, null, tint = RaazColors.GreenNeon, modifier = Modifier.size(26.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = proj.name,
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = pkgName,
                                        color = RaazColors.CyanNeon,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { projectToDelete = proj }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = RaazColors.RedNeon)
                                }
                            }
                        }
                    }
                }
            }
        }
            } else {
                HomeUtilityScreen(
                    section = homeSection,
                    projects = projects,
                    compilerReady = state.compilerReady,
                    onNewProject = { showCreateDialog = true },
                    onOpenProject = { selectedProject = it },
                    onSetupCompiler = { showToolchainDialog = true }
                )
            }
            HomeBottomNavigation(active = homeSection, onSelect = { homeSection = it })
        }
    }

    // Create New Project Dialog (AIDE / Sketchware Style)
    if (showCreateDialog) {
        CreateProjectDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { appName, pkgName, template, webUrl ->
                showCreateDialog = false
                scope.launch {
                    val proj = withContext(Dispatchers.IO) {
                        createProjectWithTemplate(context, appName, pkgName, template, webUrl)
                    }
                    refreshTick++
                    selectedProject = proj
                    Toast.makeText(context, "Project '$appName' created!", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    projectToDelete?.let { project ->
        AlertDialog(
            onDismissRequest = { projectToDelete = null },
            containerColor = RaazColors.CardElevated,
            title = { Text("Delete ${project.name}?", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text("This permanently removes the local project folder from this device.", color = RaazColors.TextMuted) },
            confirmButton = {
                TextButton(onClick = {
                    val deleted = project.deleteRecursively()
                    projectToDelete = null
                    refreshTick++
                    Toast.makeText(context, if (deleted) "Project deleted" else "Could not delete project", Toast.LENGTH_SHORT).show()
                }) { Text("Delete", color = RaazColors.RedNeon, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { projectToDelete = null }) { Text("Cancel", color = RaazColors.TextMuted) }
            }
        )
    }

    // Toolchain Status & Download Dialog
    if (showToolchainDialog) {
        AlertDialog(
            onDismissRequest = { if (!isSettingUpToolchain) showToolchainDialog = false },
            containerColor = RaazColors.CardElevated,
            title = {
                Text("On-Device APK Toolchain", color = Color.White, fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text(
                        text = toolchainMsg.ifBlank { ToolchainManager.getStatusReport(context) },
                        color = RaazColors.GreenSoft,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp
                    )
                    if (isSettingUpToolchain) {
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = RaazColors.CyanNeon, strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Preparing bundled offline compiler…", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isSettingUpToolchain,
                    onClick = {
                        isSettingUpToolchain = true
                        toolchainMsg = "Installing bundled offline compiler..."
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                RAAZSDK.setupCompiler(context, "")
                            }
                            toolchainMsg = result
                            isSettingUpToolchain = false
                            onRefreshSdk()
                        }
                    }
                ) {
                    Text(
                        "Use Bundled Compiler",
                        color = RaazColors.CyanNeon,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isSettingUpToolchain,
                    onClick = { showToolchainDialog = false }
                ) {
                    Text("Close", color = RaazColors.TextMuted)
                }
            }
        )
    }
}


@Composable
private fun FeaturePill(label: String) {
    Box(Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = .12f)).padding(horizontal = 8.dp, vertical = 5.dp)) { Text(label, color = Color.White, fontSize = 9.sp) }
}

@Composable
private fun HomeBottomNavigation(active: String, onSelect: (String) -> Unit) {
    val destinations = listOf(
        "Home" to Lucide.House,
        "Projects" to Lucide.Folder,
        "Library" to Lucide.Package,
        "Tools" to Lucide.Wrench,
        "Settings" to Lucide.Settings2
    )
    NavigationBar(containerColor = Color(0xFF0A0718)) {
        destinations.forEach { (label, icon) ->
            NavigationBarItem(
                selected = active == label,
                onClick = { onSelect(label) },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = RaazColors.CyanNeon,
                    selectedTextColor = Color.White,
                    indicatorColor = RaazColors.VioletGlow.copy(alpha = 0.34f),
                    unselectedIconColor = RaazColors.TextMuted,
                    unselectedTextColor = RaazColors.TextMuted
                )
            )
        }
    }
}

@Composable
private fun HomeUtilityScreen(
    section: String,
    projects: List<File>,
    compilerReady: Boolean,
    onNewProject: () -> Unit,
    onOpenProject: (File) -> Unit,
    onSetupCompiler: () -> Unit
) {
    val context = LocalContext.current
    var projectQuery by remember { mutableStateOf("") }
    var projectSort by remember { mutableStateOf("Recent") }
    var libraryTab by remember { mutableStateOf("Widgets") }
    var libraryQuery by remember { mutableStateOf("") }
    var selectedWidget by remember { mutableStateOf<String?>(null) }
    val visibleProjects = remember(projects, projectQuery, projectSort) {
        val filtered = projects.filter { it.name.contains(projectQuery.trim(), ignoreCase = true) }
        when (projectSort) {
            "Name" -> filtered.sortedBy { it.name.lowercase() }
            else -> filtered.sortedByDescending { it.lastModified() }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(section, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                when (section) {
                    "Projects" -> "Your local Android projects · ${projects.size} total"
                    "Library" -> "Offline starter catalog · capabilities clearly marked"
                    "Tools" -> "Device-aware build and project utilities"
                    else -> "App identity and device preferences"
                },
                color = RaazColors.TextMuted,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(14.dp))
            when (section) {
                "Projects" -> {
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(RaazColors.VioletGlow).clickable { onNewProject() }
                            .padding(14.dp)
                    ) { Text("＋  New Project", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = projectQuery,
                        onValueChange = { projectQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        leadingIcon = { Icon(Lucide.Search, contentDescription = null, tint = RaazColors.CyanNeon) },
                        placeholder = { Text("Search projects", color = RaazColors.TextMuted) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = RaazColors.CyanNeon,
                            unfocusedBorderColor = RaazColors.IndigoBorder
                        )
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Recent", "Name").forEach { option ->
                            Box(
                                Modifier.clip(RoundedCornerShape(50))
                                    .background(if (projectSort == option) RaazColors.VioletGlow else RaazColors.CardDark)
                                    .clickable { projectSort = option }
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            ) { Text("Sort: $option", color = Color.White, fontSize = 11.sp) }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (visibleProjects.isEmpty()) {
                        NeonCard(Modifier.fillMaxWidth(), borderColor = RaazColors.IndigoBorder.copy(alpha = .55f)) {
                            Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Lucide.Folder, contentDescription = null, tint = RaazColors.CyanNeon, modifier = Modifier.size(34.dp))
                                Spacer(Modifier.height(8.dp))
                                Text(if (projects.isEmpty()) "No projects yet" else "No matching projects", color = Color.White, fontWeight = FontWeight.Bold)
                                Text(if (projects.isEmpty()) "Create a local project to start building." else "Try a different project name.", color = RaazColors.TextMuted, fontSize = 12.sp)
                            }
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(visibleProjects, key = { it.absolutePath }) { project ->
                                NeonCard(
                                    Modifier.fillMaxWidth().clickable { onOpenProject(project) },
                                    cornerRadius = 14.dp,
                                    borderColor = RaazColors.IndigoBorder.copy(alpha = .6f)
                                ) {
                                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Lucide.Folder, contentDescription = null, tint = RaazColors.CyanNeon, modifier = Modifier.size(26.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(project.name, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("Local project · tap to open workspace", color = RaazColors.TextMuted, fontSize = 11.sp)
                                        }
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Open project", tint = RaazColors.TextSecondary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                "Library" -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf("Widgets", "Templates", "Blocks").forEach { tab ->
                            Box(
                                Modifier.clip(RoundedCornerShape(50))
                                    .background(if (libraryTab == tab) RaazColors.VioletGlow else RaazColors.CardDark)
                                    .clickable { libraryTab = tab; selectedWidget = null }
                                    .padding(horizontal = 13.dp, vertical = 8.dp)
                            ) { Text(tab, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    when (libraryTab) {
                        "Widgets" -> {
                            OutlinedTextField(
                                value = libraryQuery,
                                onValueChange = { libraryQuery = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                leadingIcon = { Icon(Lucide.Search, contentDescription = null, tint = RaazColors.CyanNeon) },
                                placeholder = { Text("Search starter widgets", color = RaazColors.TextMuted) },
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = RaazColors.CyanNeon, unfocusedBorderColor = RaazColors.IndigoBorder)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text("6 widget types in the current visual-canvas palette", color = RaazColors.TextMuted, fontSize = 11.sp)
                            val widgets = listOf("TextView", "Button", "ImageView", "EditText", "LinearLayout", "ScrollView")
                                .filter { it.contains(libraryQuery.trim(), ignoreCase = true) }
                            Spacer(Modifier.height(6.dp))
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                items(widgets) { widget ->
                                    NeonCard(Modifier.fillMaxWidth().clickable { selectedWidget = if (selectedWidget == widget) null else widget }, cornerRadius = 12.dp) {
                                        Column(Modifier.padding(12.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Lucide.Blocks, contentDescription = null, tint = RaazColors.CyanNeon, modifier = Modifier.size(20.dp))
                                                Spacer(Modifier.width(9.dp))
                                                Text(widget, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                                Text("Canvas", color = RaazColors.CyanNeon, fontSize = 10.sp)
                                            }
                                            if (selectedWidget == widget) {
                                                Spacer(Modifier.height(7.dp))
                                                Text("Available in the current designer palette. Designer-to-generated-app synchronization is still under development; this item is not advertised as a production code generator yet.", color = RaazColors.TextMuted, fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        "Templates" -> {
                            Text("Seven project templates are bundled locally. Create Project opens the existing template selector.", color = RaazColors.TextMuted, fontSize = 12.sp)
                            Spacer(Modifier.height(10.dp))
                            listOf("Neon Dark App", "Material Form", "Todo List", "Landing Page", "WebView App", "Counter App", "Native Bridge").forEach { template ->
                                NeonCard(Modifier.fillMaxWidth().padding(bottom = 7.dp), cornerRadius = 12.dp) {
                                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Lucide.Package, contentDescription = null, tint = RaazColors.PurpleNeon, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(9.dp))
                                        Text(template, color = Color.White, modifier = Modifier.weight(1f), fontSize = 13.sp)
                                        Text("Included", color = RaazColors.GreenSoft, fontSize = 10.sp)
                                    }
                                }
                            }
                            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(RaazColors.VioletGlow).clickable { onNewProject() }.padding(12.dp), contentAlignment = Alignment.Center) {
                                Text("Create from a template", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                        else -> {
                            NeonCard(Modifier.fillMaxWidth(), borderColor = RaazColors.AmberNeon.copy(alpha = .55f)) {
                                Column(Modifier.padding(16.dp)) {
                                    Text("Block workspace is experimental", color = Color.White, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(6.dp))
                                    Text("The current block canvas is not yet connected to validated code generation. It is intentionally not presented as a working program generator.", color = RaazColors.TextMuted, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
                "Tools" -> {
                    val toolchainStatus = remember(compilerReady) { ToolchainManager.getStatusReport(context) }
                    NeonCard(
                        Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        borderColor = if (compilerReady) RaazColors.GreenNeon.copy(alpha = .6f) else RaazColors.AmberNeon.copy(alpha = .6f)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Build, contentDescription = null, tint = if (compilerReady) RaazColors.GreenNeon else RaazColors.AmberNeon, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(9.dp))
                                Column {
                                    Text("On-device APK toolchain", color = Color.White, fontWeight = FontWeight.Bold)
                                    Text(if (compilerReady) "Detected ready" else "Not ready / checking", color = if (compilerReady) RaazColors.GreenSoft else RaazColors.AmberNeon, fontSize = 11.sp)
                                }
                            }
                            Spacer(Modifier.height(9.dp))
                            Text(toolchainStatus, color = RaazColors.TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            Spacer(Modifier.height(12.dp))
                            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(RaazColors.VioletGlow).clickable { onSetupCompiler() }.padding(11.dp), contentAlignment = Alignment.Center) {
                                Text("Manage / inspect toolchain", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    val projectBytes = projects.sumOf { project -> project.walkTopDown().filter { it.isFile }.sumOf { it.length() } }
                    NeonCard(Modifier.fillMaxWidth(), cornerRadius = 14.dp) {
                        Column(Modifier.padding(14.dp)) {
                            Text("Local workspace", color = Color.White, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text("${projects.size} projects · ${StorageManager.formatSize(projectBytes)} in project files", color = RaazColors.TextSecondary, fontSize = 12.sp)
                            Text("Projects stay in app-private storage on this device.", color = RaazColors.TextMuted, fontSize = 11.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (projects.isNotEmpty()) {
                        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(RaazColors.CardElevated).clickable { onOpenProject(projects.maxByOrNull { it.lastModified() }!!) }.padding(12.dp)) {
                            Text("Open most recently changed project", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        }
                    }
                }
                else -> {
                    NeonCard(Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Text("RAAZ IDE", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                            Text("Build Your App Your Way.", color = RaazColors.CyanNeon, fontSize = 13.sp)
                            Text("Application ID: com.raaz.ide", color = RaazColors.TextSecondary, fontSize = 12.sp)
                            Text("Native Android · Kotlin · Jetpack Compose · Material 3 · min SDK 24", color = RaazColors.TextMuted, fontSize = 11.sp)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(RaazColors.CardElevated)
                            .clickable {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
                                }
                            }.padding(13.dp)
                    ) { Text("Open Android app settings", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp) }
                }
            }
        }
    }
}

@Composable
private fun BlocksPanel(projectName: String) {
    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Logic blocks · $projectName", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        NeonCard(Modifier.fillMaxWidth(), borderColor = RaazColors.AmberNeon.copy(alpha = .55f)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Lucide.Blocks, contentDescription = null, tint = RaazColors.CyanNeon, modifier = Modifier.size(28.dp))
                Text("Block execution is not enabled yet", color = Color.White, fontWeight = FontWeight.Bold)
                Text(
                    "The block-to-Java generator and saved event connections are the next Sketchware-style milestone. No sample blocks are shown as runnable until they generate real code.",
                    color = RaazColors.TextMuted,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun ProjectWorkspaceView(
    projectDir: File,
    compilerReady: Boolean,
    onBack: () -> Unit,
    onRequestSetupToolchain: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(WorkspaceTab.DESIGN) }
    var currentDir by remember(projectDir.absolutePath) { mutableStateOf(projectDir) }
    var dirTick by remember { mutableIntStateOf(0) }

    var openedFile by remember(projectDir.absolutePath) { mutableStateOf<File?>(null) }
    var editorText by remember { mutableStateOf("") }
    var isDirty by remember { mutableStateOf(false) }

    var isBuilding by remember { mutableStateOf(false) }
    var buildLog by remember { mutableStateOf("Tap 'BUILD APK' to compile this project on your device.\nPipeline: aapt2 -> ecj (Java 8) -> d8 -> apksigner (V1+V2)") }
    var lastBuiltApk by remember { mutableStateOf<File?>(null) }

    var showNewFileDialog by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var pendingGeneratedSource by remember { mutableStateOf<Pair<File, String>?>(null) }

    // Auto-open MainActivity.java into editor state so Editor tab is never empty
    LaunchedEffect(projectDir.absolutePath) {
        val mainJava = findFirstFileByName(projectDir, "MainActivity.java")
        if (mainJava != null && mainJava.exists()) {
            openedFile = mainJava
            editorText = runCatching { mainJava.readText() }.getOrDefault("")
            isDirty = false
        }
    }

    val filesInDir = remember(currentDir.absolutePath, dirTick) {
        currentDir.listFiles()
            ?.filter { it.name != "build" }
            ?.sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() })
            ?: emptyList()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top IDE Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF140B30))
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = projectDir.name,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = openedFile?.name?.let { it + if (isDirty) " •" else "" } ?: "Workspace",
                    color = RaazColors.CyanNeon,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Save Button (when editing)
            if (openedFile != null && isDirty) {
                IconButton(onClick = {
                    runCatching {
                        openedFile!!.writeText(editorText)
                        isDirty = false
                        Toast.makeText(context, "Saved ${openedFile!!.name}", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Icon(Icons.Rounded.Save, contentDescription = "Save", tint = RaazColors.AmberNeon)
                }
            }

            // BUILD APK Glowing Button
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isBuilding) Brush.horizontalGradient(listOf(Color(0xFF475569), Color(0xFF64748B)))
                        else Brush.horizontalGradient(listOf(Color(0xFF15803D), Color(0xFF22C55E)))
                    )
                    .clickable(enabled = !isBuilding) {
                        if (!compilerReady) {
                            onRequestSetupToolchain()
                            return@clickable
                        }
                        // Auto-save active file before build
                        if (openedFile != null && isDirty) {
                            runCatching {
                                openedFile!!.writeText(editorText)
                                isDirty = false
                            }
                        }
                        activeTab = WorkspaceTab.CONSOLE
                        isBuilding = true
                        lastBuiltApk = null
                        buildLog = "Starting on-device build for ${projectDir.name}...\nRunning aapt2 -> ecj -> d8 -> apksigner...\n"
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                RAAZSDK.compileProject(context, projectDir)
                            }
                            isBuilding = false
                            buildLog = result.log
                            if (result.success && result.signedApk != null) {
                                lastBuiltApk = result.signedApk
                                Toast.makeText(context, "APK Compiled Successfully!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Build Failed — check Console", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isBuilding) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isBuilding) "Building" else "BUILD APK",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // Sub-Tab Switcher (Files | Editor | Build Log)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WorkspaceTab.entries.forEach { tab ->
                val active = tab == activeTab
                Box(
                    modifier = Modifier
                        .widthIn(min = 78.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) RaazColors.VioletGlow else RaazColors.CardDark)
                        .border(
                            1.dp,
                            if (active) RaazColors.CyanNeon else RaazColors.IndigoBorder.copy(alpha = 0.4f),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { activeTab = tab }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Tab Content Area
        when (activeTab) {
            WorkspaceTab.FILES -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp)
                ) {
                    // Breadcrumb + New File / Folder Controls
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(RaazColors.CardElevated)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            enabled = currentDir.absolutePath != projectDir.absolutePath,
                            onClick = {
                                val parent = currentDir.parentFile
                                if (parent != null && parent.absolutePath.startsWith(projectDir.absolutePath)) {
                                    currentDir = parent
                                }
                            }
                        ) {
                            Icon(
                                Icons.Rounded.ArrowUpward,
                                contentDescription = "Up",
                                tint = if (currentDir.absolutePath != projectDir.absolutePath) RaazColors.CyanNeon else RaazColors.TextMuted
                            )
                        }
                        val relPath = currentDir.absolutePath.removePrefix(projectDir.absolutePath).ifEmpty { "/" }
                        Text(
                            text = relPath,
                            color = RaazColors.TextPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { showNewFileDialog = true }) {
                            Icon(Icons.Rounded.NoteAdd, contentDescription = "New File", tint = RaazColors.GreenSoft)
                        }
                        IconButton(onClick = { showNewFolderDialog = true }) {
                            Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New Folder", tint = RaazColors.AmberNeon)
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filesInDir, key = { it.absolutePath }) { f ->
                            NeonCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (f.isDirectory) {
                                            currentDir = f
                                        } else {
                                            openedFile = f
                                            editorText = runCatching { f.readText() }.getOrDefault("")
                                            isDirty = false
                                            activeTab = WorkspaceTab.EDITOR
                                        }
                                    },
                                cornerRadius = 14.dp,
                                borderColor = if (f.isDirectory) RaazColors.AmberNeon.copy(alpha = 0.4f) else RaazColors.IndigoBorder.copy(alpha = 0.5f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (f.isDirectory) Icons.Rounded.Folder else Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = if (f.isDirectory) RaazColors.AmberNeon else RaazColors.CyanNeon,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(f.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = if (f.isDirectory) "Folder" else StorageManager.formatSize(f.length()),
                                            color = RaazColors.TextMuted,
                                            fontSize = 11.sp
                                        )
                                    }
                                    IconButton(onClick = {
                                        f.deleteRecursively()
                                        dirTick++
                                    }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = RaazColors.RedNeon.copy(alpha = 0.85f), modifier = Modifier.size(19.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            WorkspaceTab.DESIGN -> {
                VisualDesignerPanel(projectDir) { sourceFile, source ->
                    pendingGeneratedSource = sourceFile to source
                }
            }

            WorkspaceTab.BLOCKS -> {
                BlocksPanel(projectDir.name)
            }

            WorkspaceTab.EDITOR -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp)
                ) {
                    if (openedFile == null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Select any .java or .xml file from Files tab to edit", color = RaazColors.TextMuted)
                        }
                    } else {
                        // Quick Code Snippets Strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val snippets = listOf(
                                "Save" to "__SAVE__",
                                "+ Toast" to "\n        Toast.makeText(this, \"Hello from RAAZ!\", Toast.LENGTH_SHORT).show();\n",
                                "+ Button" to "\n        Button btn = new Button(this);\n        btn.setText(\"Click Me\");\n        root.addView(btn);\n",
                                "+ WebView" to "\n        android.webkit.WebView wv = new android.webkit.WebView(this);\n        wv.getSettings().setJavaScriptEnabled(true);\n        wv.loadUrl(\"https://google.com\");\n        setContentView(wv);\n"
                            )
                            snippets.forEach { (label, code) ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (code == "__SAVE__") RaazColors.GreenNeon.copy(alpha = 0.25f) else RaazColors.CardElevated)
                                        .border(
                                            1.dp,
                                            if (code == "__SAVE__") RaazColors.GreenNeon else RaazColors.PurpleNeon.copy(alpha = 0.5f),
                                            RoundedCornerShape(50)
                                        )
                                        .clickable {
                                            if (code == "__SAVE__") {
                                                runCatching {
                                                    openedFile!!.writeText(editorText)
                                                    isDirty = false
                                                    Toast.makeText(context, "Saved ${openedFile!!.name}", Toast.LENGTH_SHORT).show()
                                                }
                                            } else {
                                                editorText += code
                                                isDirty = true
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        // Dark Monospace Code Editor
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF070412))
                                .border(1.dp, RaazColors.PurpleNeon.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState())
                                .padding(12.dp)
                        ) {
                            BasicTextField(
                                value = editorText,
                                onValueChange = {
                                    editorText = it
                                    isDirty = true
                                },
                                textStyle = TextStyle(
                                    color = Color(0xFFE2E8F0),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.5.sp,
                                    lineHeight = 19.sp
                                ),
                                cursorBrush = SolidColor(RaazColors.CyanNeon),
                                modifier = Modifier
                                    .widthIn(min = 340.dp)
                                    .defaultMinSize(minHeight = 420.dp)
                            )
                        }
                    }
                }
            }

            WorkspaceTab.CONSOLE -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    if (lastBuiltApk != null && lastBuiltApk!!.exists()) {
                        NeonCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = RaazColors.GreenNeon,
                            fillColors = listOf(Color(0xFF0E352B), Color(0xFF09221F))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val msg = UpdateManager.installApk(context, lastBuiltApk)
                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.InstallMobile, null, tint = RaazColors.GreenNeon, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Install Signed APK", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(
                                        "${lastBuiltApk!!.name} • ${StorageManager.formatSize(lastBuiltApk!!.length())}",
                                        color = RaazColors.GreenSoft,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF070412))
                            .border(1.dp, RaazColors.GreenNeon.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp)
                    ) {
                        Text(
                            text = buildLog,
                            color = RaazColors.GreenSoft,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }
    }

    // New File Dialog
    if (showNewFileDialog) {
        var fileName by remember { mutableStateOf("Helper.java") }
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            containerColor = RaazColors.CardElevated,
            title = { Text("Create New File", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    label = { Text("File Name (e.g. SecondActivity.java)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RaazColors.CyanNeon,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = StorageManager.sanitizeFileName(fileName)
                    val f = File(currentDir, clean)
                    runCatching {
                        if (!f.exists()) f.createNewFile()
                        dirTick++
                        openedFile = f
                        editorText = f.readText()
                        isDirty = false
                        activeTab = WorkspaceTab.EDITOR
                    }
                    showNewFileDialog = false
                }) { Text("Create", color = RaazColors.CyanNeon, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showNewFileDialog = false }) { Text("Cancel", color = RaazColors.TextMuted) }
            }
        )
    }

    // New Folder Dialog
    if (showNewFolderDialog) {
        var folderName by remember { mutableStateOf("utils") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            containerColor = RaazColors.CardElevated,
            title = { Text("Create New Folder", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text("Folder Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RaazColors.CyanNeon,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    File(currentDir, StorageManager.sanitizeFileName(folderName)).mkdirs()
                    dirTick++
                    showNewFolderDialog = false
                }) { Text("Create", color = RaazColors.CyanNeon, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel", color = RaazColors.TextMuted) }
            }
        )
    }

    pendingGeneratedSource?.let { (sourceFile, source) ->
        AlertDialog(
            onDismissRequest = { pendingGeneratedSource = null },
            containerColor = RaazColors.CardElevated,
            title = { Text("Generate Android Java?", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This writes the supported canvas widgets into ${sourceFile.name}. Existing source is backed up under .raaz/backups before replacement.",
                    color = RaazColors.TextMuted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    runCatching {
                        sourceFile.parentFile?.mkdirs()
                        if (sourceFile.exists()) {
                            if (openedFile?.absolutePath == sourceFile.absolutePath && isDirty) {
                                sourceFile.writeText(editorText)
                            }
                            val backupDir = File(projectDir, ".raaz/backups").apply { mkdirs() }
                            sourceFile.copyTo(File(backupDir, "MainActivity-${System.currentTimeMillis()}.java"))
                        }
                        sourceFile.writeText(source)
                        openedFile = sourceFile
                        editorText = source
                        isDirty = false
                        dirTick++
                        activeTab = WorkspaceTab.EDITOR
                    }.onSuccess {
                        Toast.makeText(context, "Generated MainActivity.java", Toast.LENGTH_SHORT).show()
                    }.onFailure { error ->
                        Toast.makeText(context, "Could not write generated source: ${error.message}", Toast.LENGTH_LONG).show()
                    }
                    pendingGeneratedSource = null
                }) { Text("Generate", color = RaazColors.CyanNeon, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingGeneratedSource = null }) { Text("Cancel", color = RaazColors.TextMuted) }
            }
        )
    }
}

@Composable
private fun CreateProjectDialog(
    onDismiss: () -> Unit,
    onCreate: (appName: String, pkgName: String, template: AppTemplate, webUrl: String) -> Unit
) {
    var appName by remember { mutableStateOf("MyRaazApp") }
    var pkgName by remember { mutableStateOf("com.raaz.myraazapp") }
    var pkgEditedManually by remember { mutableStateOf(false) }
    var selectedTemplate by remember { mutableStateOf(AppTemplate.NEON_DARK) }
    var webUrl by remember { mutableStateOf("https://google.com") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RaazColors.CardElevated,
        title = {
            Text("Create Android App", color = Color.White, fontWeight = FontWeight.ExtraBold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = appName,
                    onValueChange = {
                        appName = it
                        if (!pkgEditedManually) {
                            val slug = it.lowercase().replace(Regex("[^a-z0-9]"), "").ifEmpty { "myapp" }
                            pkgName = "com.raaz.$slug"
                        }
                    },
                    label = { Text("App Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RaazColors.CyanNeon,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                OutlinedTextField(
                    value = pkgName,
                    onValueChange = {
                        pkgEditedManually = true
                        pkgName = it
                    },
                    label = { Text("Package Name (e.g. com.raaz.myapp)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RaazColors.CyanNeon,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )

                Text("Choose Template:", color = RaazColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                AppTemplate.entries.forEach { tpl ->
                    val active = tpl == selectedTemplate
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) RaazColors.VioletGlow.copy(alpha = 0.35f) else RaazColors.CardDark)
                            .border(1.dp, if (active) RaazColors.CyanNeon else RaazColors.IndigoBorder.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            .clickable { selectedTemplate = tpl }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (active) RaazColors.GreenNeon else RaazColors.TextMuted)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(tpl.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(tpl.desc, color = RaazColors.TextMuted, fontSize = 11.sp)
                        }
                    }
                }

                if (selectedTemplate == AppTemplate.WEBVIEW) {
                    OutlinedTextField(
                        value = webUrl,
                        onValueChange = { webUrl = it },
                        label = { Text("Website URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RaazColors.CyanNeon,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onCreate(appName.ifBlank { "MyRaazApp" }, pkgName.ifBlank { "com.raaz.myapp" }, selectedTemplate, webUrl)
            }) {
                Text("Create Project", color = RaazColors.GreenSoft, fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = RaazColors.TextMuted)
            }
        }
    )
}

private fun createProjectWithTemplate(
    context: android.content.Context,
    appName: String,
    pkgName: String,
    template: AppTemplate,
    webUrl: String
): File {
    val cleanPkg = pkgName.trim().lowercase().let { if (it.contains(".")) it else "com.raaz.$it" }
    val projectDir = ApkCompilerEngine.createTemplateProject(context, appName, cleanPkg)
    val mainActivityFile = File(projectDir, "src/${cleanPkg.replace('.', '/')}/MainActivity.java")

    val customCode = when (template) {
        AppTemplate.NEON_DARK -> """
            package $cleanPkg;

            import android.app.Activity;
            import android.graphics.Color;
            import android.graphics.Typeface;
            import android.graphics.drawable.GradientDrawable;
            import android.os.Bundle;
            import android.view.Gravity;
            import android.view.View;
            import android.widget.Button;
            import android.widget.LinearLayout;
            import android.widget.TextView;
            import android.widget.Toast;

            public class MainActivity extends Activity {
                @Override
                protected void onCreate(Bundle savedInstanceState) {
                    super.onCreate(savedInstanceState);
                    LinearLayout root = new LinearLayout(this);
                    root.setOrientation(LinearLayout.VERTICAL);
                    root.setGravity(Gravity.CENTER);
                    root.setBackgroundColor(Color.parseColor("#0B061A"));
                    root.setPadding(56, 56, 56, 56);

                    TextView title = new TextView(this);
                    title.setText("$appName");
                    title.setTextColor(Color.parseColor("#38BDF8"));
                    title.setTextSize(30);
                    title.setTypeface(null, Typeface.BOLD);
                    title.setGravity(Gravity.CENTER);
                    root.addView(title);

                    TextView sub = new TextView(this);
                    sub.setText("Built directly on Android with RAAZ Studio IDE");
                    sub.setTextColor(Color.parseColor("#A5B4FC"));
                    sub.setTextSize(14);
                    sub.setGravity(Gravity.CENTER);
                    sub.setPadding(0, 18, 0, 40);
                    root.addView(sub);

                    Button btn = new Button(this);
                    btn.setText("Launch Action");
                    btn.setTextColor(Color.WHITE);
                    GradientDrawable bg = new GradientDrawable();
                    bg.setColor(Color.parseColor("#7C3AED"));
                    bg.setCornerRadius(28);
                    btn.setBackground(bg);
                    btn.setPadding(48, 24, 48, 24);
                    btn.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Toast.makeText(MainActivity.this, "$appName is Running!", Toast.LENGTH_SHORT).show();
                        }
                    });
                    root.addView(btn);
                    setContentView(root);
                }
            }
        """.trimIndent()

        AppTemplate.WEBVIEW -> """
            package $cleanPkg;

            import android.app.Activity;
            import android.os.Bundle;
            import android.webkit.WebSettings;
            import android.webkit.WebView;
            import android.webkit.WebViewClient;

            public class MainActivity extends Activity {
                private WebView webView;

                @Override
                protected void onCreate(Bundle savedInstanceState) {
                    super.onCreate(savedInstanceState);
                    webView = new WebView(this);
                    WebSettings ws = webView.getSettings();
                    ws.setJavaScriptEnabled(true);
                    ws.setDomStorageEnabled(true);
                    webView.setWebViewClient(new WebViewClient());
                    webView.loadUrl("${webUrl.ifBlank { "https://google.com" }}");
                    setContentView(webView);
                }

                @Override
                public void onBackPressed() {
                    if (webView != null && webView.canGoBack()) webView.goBack();
                    else super.onBackPressed();
                }
            }
        """.trimIndent()

        AppTemplate.MATERIAL_FORM -> """
            package $cleanPkg;
            import android.app.Activity;
            import android.os.Bundle;
            import android.graphics.Color;
            import android.view.Gravity;
            import android.widget.*;
            public class MainActivity extends Activity {
                public void onCreate(Bundle b) { super.onCreate(b);
                    LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(32,48,32,32);
                    TextView title = new TextView(this); title.setText("$appName"); title.setTextSize(26); title.setTextColor(Color.WHITE); root.addView(title);
                    EditText name = new EditText(this); name.setHint("Your name"); root.addView(name);
                    EditText email = new EditText(this); email.setHint("Email address"); root.addView(email);
                    Button submit = new Button(this); submit.setText("Submit"); root.addView(submit);
                    submit.setOnClickListener(v -> Toast.makeText(this, "Thanks " + name.getText(), Toast.LENGTH_SHORT).show());
                    root.setBackgroundColor(Color.rgb(18,12,42)); setContentView(root);
                }
            }
        """.trimIndent()
        AppTemplate.TODO -> """
            package $cleanPkg;
            import android.app.Activity;
            import android.os.Bundle;
            import android.graphics.Color;
            import android.widget.*;
            public class MainActivity extends Activity {
                public void onCreate(Bundle b) { super.onCreate(b);
                    LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(24,40,24,24);
                    TextView title = new TextView(this); title.setText("$appName"); title.setTextSize(25); root.addView(title);
                    EditText input = new EditText(this); input.setHint("New task"); root.addView(input);
                    Button add = new Button(this); add.setText("Add task"); root.addView(add);
                    LinearLayout list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL); root.addView(list);
                    add.setOnClickListener(v -> { CheckBox task = new CheckBox(this); task.setText(input.getText().toString()); list.addView(task); input.setText(""); });
                    root.setBackgroundColor(Color.WHITE); setContentView(root);
                }
            }
        """.trimIndent()
        AppTemplate.LANDING -> """
            package $cleanPkg;
            import android.app.Activity;
            import android.os.Bundle;
            import android.graphics.Color;
            import android.view.Gravity;
            import android.widget.*;
            public class MainActivity extends Activity {
                public void onCreate(Bundle b) { super.onCreate(b);
                    LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setGravity(Gravity.CENTER); root.setPadding(32,32,32,32);
                    TextView hero = new TextView(this); hero.setText("$appName\nBuild something people love."); hero.setTextSize(27); hero.setTextColor(Color.WHITE); hero.setGravity(Gravity.CENTER); root.addView(hero);
                    Button start = new Button(this); start.setText("Get started"); root.addView(start);
                    start.setOnClickListener(v -> Toast.makeText(this, "Welcome!", Toast.LENGTH_SHORT).show());
                    root.setBackgroundColor(Color.rgb(20,10,54)); setContentView(root);
                }
            }
        """.trimIndent()
        AppTemplate.NATIVE_BRIDGE -> """
            package $cleanPkg;
            import android.app.Activity;
            import android.os.Bundle;
            import android.widget.*;
            public class MainActivity extends Activity {
                public void onCreate(Bundle b) { super.onCreate(b); TextView t = new TextView(this); t.setText("$appName\nNative bridge ready\nAdd C/C++ code with the optional NDK package."); t.setTextSize(20); t.setPadding(28,60,28,28); setContentView(t); }
            }
        """.trimIndent()

        AppTemplate.COUNTER -> """
            package $cleanPkg;

            import android.app.Activity;
            import android.graphics.Color;
            import android.graphics.Typeface;
            import android.os.Bundle;
            import android.view.Gravity;
            import android.view.View;
            import android.widget.Button;
            import android.widget.LinearLayout;
            import android.widget.TextView;

            public class MainActivity extends Activity {
                private int count = 0;

                @Override
                protected void onCreate(Bundle savedInstanceState) {
                    super.onCreate(savedInstanceState);
                    LinearLayout root = new LinearLayout(this);
                    root.setOrientation(LinearLayout.VERTICAL);
                    root.setGravity(Gravity.CENTER);
                    root.setBackgroundColor(Color.parseColor("#0B061A"));
                    root.setPadding(48, 48, 48, 48);

                    TextView header = new TextView(this);
                    header.setText("$appName");
                    header.setTextColor(Color.parseColor("#A855F7"));
                    header.setTextSize(24);
                    header.setTypeface(null, Typeface.BOLD);
                    root.addView(header);

                    final TextView counterView = new TextView(this);
                    counterView.setText("0");
                    counterView.setTextColor(Color.parseColor("#4ADE80"));
                    counterView.setTextSize(64);
                    counterView.setTypeface(null, Typeface.BOLD);
                    counterView.setPadding(0, 32, 0, 32);
                    root.addView(counterView);

                    Button plusBtn = new Button(this);
                    plusBtn.setText("+ Tap Count");
                    plusBtn.setTextColor(Color.WHITE);
                    plusBtn.setBackgroundColor(Color.parseColor("#16A34A"));
                    plusBtn.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            count++;
                            counterView.setText(String.valueOf(count));
                        }
                    });
                    root.addView(plusBtn);
                    setContentView(root);
                }
            }
        """.trimIndent()
    }

    mainActivityFile.writeText(customCode)
    return projectDir
}

private fun readPackageFromManifest(projectDir: File): String {
    val m = File(projectDir, "AndroidManifest.xml")
    if (!m.exists()) return "com.raaz.app"
    val text = runCatching { m.readText() }.getOrDefault("")
    val match = Regex("package\\s*=\\s*\"([^\"]+)\"").find(text)
    return match?.groupValues?.getOrNull(1) ?: "com.raaz.app"
}

private fun findFirstFileByName(dir: File, targetName: String): File? {
    dir.listFiles()?.forEach { f ->
        if (f.isDirectory && f.name != "build") {
            val found = findFirstFileByName(f, targetName)
            if (found != null) return found
        } else if (f.isFile && f.name == targetName) {
            return f
        }
    }
    return null
}
