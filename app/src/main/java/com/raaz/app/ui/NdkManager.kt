package com.raaz.app.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raaz.app.theme.NeonCard
import com.raaz.app.theme.RaazColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL

/** Optional package manager. Native compilation remains disabled until a project enables a CMake/NDK build. */
object NdkManager {
    const val PACKAGE_URL = "https://dl.google.com/android/repository/android-ndk-r26d-linux.zip"
    fun packageFile(context: Context) = File(context.filesDir, "ndk/ndk-package.zip")
    fun isInstalled(context: Context) = packageFile(context).exists() && packageFile(context).length() > 1024
    suspend fun download(context: Context): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val file = packageFile(context)
            file.parentFile?.mkdirs()
            URL(PACKAGE_URL).openStream().use { input -> file.outputStream().use { output -> input.copyTo(output) } }
            file
        }
    }
}

@Composable
fun NdkPanel() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var installed by remember { mutableStateOf(NdkManager.isInstalled(context)) }
    var downloading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Optional online package") }
    NeonCard(Modifier.fillMaxWidth(), cornerRadius = 10.dp, borderColor = RaazColors.IndigoBorder.copy(alpha = .5f), fillColors = listOf(RaazColors.CardDark, RaazColors.CardElevated)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(10.dp)) {
            Text("NDK support", color = RaazColors.CyanNeon, fontSize = 12.sp)
            Text(if (installed) "Package cached" else message, color = Color.White, fontSize = 10.sp)
            Text("Native compilation is optional and not enabled for normal Java builds.", color = RaazColors.TextMuted, fontSize = 9.sp)
            if (downloading) CircularProgressIndicator(color = RaazColors.CyanNeon)
            else Button(onClick = {
                downloading = true; message = "Downloading..."
                scope.launch {
                    val result = NdkManager.download(context)
                    installed = result.isSuccess
                    message = if (result.isSuccess) "Downloaded to app storage" else "Download failed; check network"
                    downloading = false
                }
            }, enabled = !installed) { Text(if (installed) "Installed" else "Install online", fontSize = 10.sp) }
        }
    }
}

