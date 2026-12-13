package com.raaz.app.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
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
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raaz.app.data.SdkUiState
import com.raaz.app.theme.NeonCard
import com.raaz.app.theme.RaazColors
import com.raaz.sdk.RAAZSDK
import com.raaz.sdk.compiler.ApkCompilerEngine
import com.raaz.sdk.compiler.ToolchainManager
import com.raaz.sdk.engine.StorageManager
import com.raaz.sdk.engine.UpdateManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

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


private data class DesignerWidget(val type: String, val x: Float, val y: Float)

@Composable
private fun VisualDesignerPanel(projectName: String) {
    val widgets = remember { mutableStateListOf<DesignerWidget>() }
    var panel by remember { mutableStateOf("View") }
    var dragType by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    val palette = listOf("TextView", "Button", "ImageView", "EditText", "LinearLayout", "ScrollView")
    Column(Modifier.fillMaxSize().padding(horizontal = 10.dp)) {
        Text("Visual Designer", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        Text("Tap to place or drag a widget into the preview", color = RaazColors.TextMuted, fontSize = 11.sp)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Column(Modifier.width(92.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Widgets", color = RaazColors.CyanNeon, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                palette.forEach { type ->
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(RaazColors.CardElevated)
                        .pointerInput(type) { detectDragGestures(onDragStart = { dragType = type; dragOffset = Offset.Zero }, onDrag = { change, amount -> dragOffset += amount }, onDragEnd = { widgets.add(DesignerWidget(type, (18 + dragOffset.x).coerceIn(4f, 155f), (50 + dragOffset.y).coerceIn(25f, 500f))); dragType = null }, onDragCancel = { dragType = null }) }
                        .clickable { widgets.add(DesignerWidget(type, 18f, 50f + widgets.size * 42f)) }.padding(7.dp), contentAlignment = Alignment.Center) {
                        Text(type, color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Box(Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(14.dp)).background(Color(0xFF090B12)).border(1.dp, RaazColors.CyanNeon.copy(alpha = .55f), RoundedCornerShape(14.dp)), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(projectName, color = RaazColors.TextMuted, fontSize = 10.sp)
                    Box(Modifier.padding(top = 7.dp).widthIn(min = 150.dp, max = 205.dp).height(520.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFFF8FAFC)).border(3.dp, Color(0xFF475569), RoundedCornerShape(18.dp))) {
                        Text("Preview", color = Color(0xFF64748B), modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp), fontSize = 11.sp)
                        widgets.forEach { item -> Box(Modifier.offset { IntOffset(item.x.roundToInt(), item.y.roundToInt()) }.clip(RoundedCornerShape(5.dp)).background(Color(0xFFE0E7FF)).padding(horizontal = 7.dp, vertical = 5.dp)) { Text(item.type, color = Color(0xFF1E1B4B), fontSize = 10.sp) } }
                        if (widgets.isEmpty()) Text("Drop widgets here", color = Color(0xFF94A3B8), modifier = Modifier.align(Alignment.Center), fontSize = 12.sp)
                    }
                }
            }
            Column(Modifier.width(105.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("Events", "View", "Logic", "Drawables", "NDK").forEach { name -> Text(name, color = if (panel == name) RaazColors.CyanNeon else RaazColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { panel = name }.padding(vertical = 4.dp)) }
                if (panel == "NDK") NdkPanel() else NeonCard(Modifier.fillMaxWidth(), cornerRadius = 9.dp, borderColor = RaazColors.IndigoBorder.copy(alpha = .5f), fillColors = listOf(RaazColors.CardDark, RaazColors.CardElevated)) { Text(when (panel) { "Events" -> "onClick\nonCreate\nonResume"; "Logic" -> "When clicked\nshow message\nset text"; "Drawables" -> "Colors\nShapes\nIcons"; else -> "width\nheight\npadding\ntext" }, color = Color.White, fontSize = 10.sp, lineHeight = 15.sp) }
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
                scope.launch(Dispatchers.IO) {
                    RAAZSDK.setupCompiler(context, "")
                    onRefreshSdk()
                }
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
                        text = "RAAZ Studio IDE",
                        color = Color.White,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "On-Device APK Compiler (aapt2 + ecj + d8 + apksigner)",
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
                    Text("Visually & Easily", color = RaazColors.CyanNeon, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Drag • Drop • Build", color = Color.White.copy(alpha = .86f), fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FeaturePill("Offline compiler")
                        FeaturePill("Material 3")
                        FeaturePill("Blocks + Code")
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
                            "Tap '+ New App' to set App Name & Package Name, edit Java/XML files, and build signed APKs directly on your phone!",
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
                                IconButton(onClick = {
                                    proj.deleteRecursively()
                                    refreshTick++
                                    Toast.makeText(context, "Deleted ${proj.name}", Toast.LENGTH_SHORT).show()
                                }) {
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
                    onNewProject = { showCreateDialog = true },
                    onOpenProject = { selectedProject = it }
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
    Row(Modifier.fillMaxWidth().background(Color(0xFF0A0718)).padding(horizontal = 8.dp, vertical = 7.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        listOf("Home" to Icons.Rounded.Android, "Projects" to Icons.Rounded.Folder, "Build" to Icons.Rounded.Build, "Settings" to Icons.Rounded.Terminal).forEach { (label, icon) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onSelect(label) }.padding(horizontal = 9.dp)) {
                Icon(icon, null, tint = if (active == label) RaazColors.CyanNeon else RaazColors.TextMuted, modifier = Modifier.size(20.dp))
                Text(label, color = if (active == label) Color.White else RaazColors.TextMuted, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun HomeUtilityScreen(section: String, projects: List<File>, onNewProject: () -> Unit, onOpenProject: (File) -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp)) {
        Text(section, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
        Text(when (section) { "Projects" -> "All your Android projects"; "Build" -> "One-click offline APK pipeline"; else -> "Tune your RAAZ IDE experience" }, color = RaazColors.TextMuted, fontSize = 12.sp)
        Spacer(Modifier.height(14.dp))
        when (section) {
            "Projects" -> {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(RaazColors.VioletGlow).clickable { onNewProject() }.padding(14.dp)) { Text("＋  New Project", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                Spacer(Modifier.height(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) { items(projects, key = { it.absolutePath }) { proj -> NeonCard(Modifier.fillMaxWidth().clickable { onOpenProject(proj) }, cornerRadius = 14.dp, borderColor = RaazColors.IndigoBorder.copy(alpha = .6f)) { Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Android, null, tint = RaazColors.GreenNeon, modifier = Modifier.size(28.dp)); Spacer(Modifier.width(10.dp)); Column { Text(proj.name, color = Color.White, fontWeight = FontWeight.Bold); Text("Tap to open workspace", color = RaazColors.TextMuted, fontSize = 11.sp) } } } } }
            }
            "Build" -> {
                NeonCard(Modifier.fillMaxWidth(), cornerRadius = 18.dp, borderColor = RaazColors.GreenNeon.copy(alpha = .6f), fillColors = listOf(Color(0xFF10392E), Color(0xFF0B1E20))) { Column(Modifier.padding(18.dp)) { Icon(Icons.Rounded.Build, null, tint = RaazColors.GreenNeon, modifier = Modifier.size(42.dp)); Spacer(Modifier.height(8.dp)); Text("Build Successful", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold); Text("aapt2 → ecj → d8 → apksigner", color = RaazColors.GreenSoft, fontSize = 12.sp); Spacer(Modifier.height(12.dp)); Text("Open a project and press BUILD APK to generate a signed APK.", color = Color.White.copy(alpha = .8f), fontSize = 12.sp) } }
            }
            else -> {
                listOf("Material 3 dark theme", "Auto-save editor files", "Live preview enabled", "Bundled offline compiler", "Optional online NDK").forEach { item -> NeonCard(Modifier.fillMaxWidth().padding(vertical = 4.dp), cornerRadius = 12.dp, borderColor = RaazColors.IndigoBorder.copy(alpha = .5f)) { Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.CheckCircle, null, tint = RaazColors.GreenNeon, modifier = Modifier.size(21.dp)); Spacer(Modifier.width(10.dp)); Text(item, color = Color.White, fontSize = 13.sp) } } }
            }
        }
    }
}

@Composable
private fun BlocksPanel(projectName: String) {
    val blocks = remember { mutableStateListOf("when App starts", "set TextView1 text to", "if isOnline()", "show Toast") }
    val colors = listOf(RaazColors.PurpleNeon, RaazColors.VioletGlow, RaazColors.CyanNeon, RaazColors.GreenNeon, RaazColors.AmberNeon)
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Text("Blocks · $projectName", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        Text("Tap a block to add it to your logic canvas", color = RaazColors.TextMuted, fontSize = 11.sp)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.width(86.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) { listOf("Logic", "Loops", "Math", "Text", "Lists", "Variables", "Functions", "UI", "Events").forEachIndexed { i, item -> Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(colors[i % colors.size].copy(alpha=.8f)).clickable { blocks.add(item) }.padding(8.dp)) { Text(item, color = Color.White, fontSize = 10.sp) } } }
            Column(Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(14.dp)).background(Color(0xFF0C0A18)).padding(10.dp)) { Text("Logic canvas", color = RaazColors.CyanNeon, fontWeight = FontWeight.Bold, fontSize = 12.sp); Spacer(Modifier.height(8.dp)); blocks.forEachIndexed { i, block -> Box(Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(7.dp)).background(colors[i % colors.size]).padding(10.dp)) { Text(block, color = Color.White, fontSize = 12.sp) } }; Spacer(Modifier.weight(1f)); Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(RaazColors.GreenNeon).clickable { }.padding(12.dp), contentAlignment = Alignment.Center) { Text("▶  Run Blocks", color = Color.White, fontWeight = FontWeight.Bold) } }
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

    var activeTab by remember { mutableStateOf(WorkspaceTab.FILES) }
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
                VisualDesignerPanel(projectDir.name)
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


