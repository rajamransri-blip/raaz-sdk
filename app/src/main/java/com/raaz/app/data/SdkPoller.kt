package com.raaz.app.data

import android.content.Context
import com.raaz.sdk.RAAZSDK
import com.raaz.sdk.RaazConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class SdkUiState(
    val isRunning: Boolean = false,
    val localIp: String = "127.0.0.1",
    val port: Int = 8080,
    val localUrl: String = "http://127.0.0.1:8080",
    val uptime: String = "0m 0s",
    val clients: Int = 0,
    val requests: Int = 0,
    val version: String = "v1.0.0",
    val telegramStatus: String = "Stopped",
    val botUsername: String = "",
    val supabaseStatus: String = "Local Config Active",
    val logs: List<String> = emptyList(),
    val activityPoints: List<Int> = listOf(18, 26, 22, 35, 30, 46, 40, 58, 52, 68, 60, 74, 66, 78, 70, 82),
    val isPollingActive: Boolean = true,
    val serverReachable: Boolean = false
)

class SdkPoller(private val appContext: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pollJob: Job? = null

    private val _uiState = MutableStateFlow(SdkUiState())
    val uiState: StateFlow<SdkUiState> = _uiState.asStateFlow()

    @Volatile
    private var userPausedPolling = false

    @Volatile
    private var isAppInForeground = true

    fun onAppForeground() {
        isAppInForeground = true
        ensurePollingLoop()
    }

    fun onAppBackground() {
        isAppInForeground = false
        pollJob?.cancel()
        pollJob = null
    }

    fun toggleUserPolling() {
        userPausedPolling = !userPausedPolling
        _uiState.value = _uiState.value.copy(isPollingActive = !userPausedPolling)
        if (!userPausedPolling) {
            pollOnceAsync()
        }
    }

    fun pollOnceAsync() {
        scope.launch {
            collectSnapshot()
        }
    }

    fun startSdk() {
        RAAZSDK.start(appContext)
        scope.launch {
            delay(350)
            collectSnapshot()
        }
    }

    fun stopSdk() {
        RAAZSDK.stop(appContext)
        scope.launch {
            delay(350)
            collectSnapshot()
        }
    }

    fun restartSdk() {
        RAAZSDK.restart(appContext)
        scope.launch {
            delay(600)
            collectSnapshot()
        }
    }

    fun loadConfig(): RaazConfig = RAAZSDK.getConfig(appContext)

    fun saveConfigAndRestart(config: RaazConfig) {
        RAAZSDK.saveConfig(appContext, config)
        restartSdk()
    }

    fun clearLogs() {
        RAAZSDK.clearLogs()
        pollOnceAsync()
    }

    suspend fun fetchEndpointJson(endpointPath: String): String = withContext(Dispatchers.IO) {
        val port = RAAZSDK.getServerPort()
        val target = "http://127.0.0.1:$port$endpointPath"
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(target).openConnection() as HttpURLConnection).apply {
                connectTimeout = 2500
                readTimeout = 2500
                requestMethod = "GET"
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = BufferedReader(InputStreamReader(stream)).use { it.readText() }
            text.ifBlank { """{"http_code": $code, "message": "Empty response"}""" }
        } catch (e: Exception) {
            """{"error": "${e.message ?: "Server not running"}", "endpoint": "$endpointPath"}"""
        } finally {
            conn?.disconnect()
        }
    }

    private fun ensurePollingLoop() {
        if (pollJob?.isActive == true) return
        pollJob = scope.launch {
            while (isActive && isAppInForeground) {
                if (!userPausedPolling) {
                    collectSnapshot()
                }
                delay(1500L)
            }
        }
    }

    private fun collectSnapshot() {
        val running = RAAZSDK.isRunning()
        val port = RAAZSDK.getServerPort()
        val ip = RAAZSDK.getLocalIp()
        val url = RAAZSDK.getLocalUrl()
        val uptime = RAAZSDK.getUptimeFormatted()
        val clients = RAAZSDK.getConnectedClientsCount()
        val reqs = RAAZSDK.getTotalRequestsCount()
        val ver = "v${RAAZSDK.getVersion()}"
        val tgStatus = RAAZSDK.getTelegramStatus()
        val botUser = RAAZSDK.getBotUsername()
        val supa = RAAZSDK.getSupabaseStatus()
        val logs = RAAZSDK.getLogs(150)

        var activity = _uiState.value.activityPoints
        var reachable = false

        if (running) {
            val serverPoints = fetchLocalActivityPoints(port)
            if (serverPoints != null && serverPoints.size >= 4) {
                activity = serverPoints
                reachable = true
            } else {
                val nextVal = (25 + ((reqs * 13 + System.currentTimeMillis() / 1500) % 68).toInt()).coerceIn(15, 95)
                activity = (activity.drop(1) + nextVal)
            }
        }

        _uiState.value = SdkUiState(
            isRunning = running,
            localIp = ip,
            port = port,
            localUrl = url,
            uptime = uptime,
            clients = clients,
            requests = reqs,
            version = ver,
            telegramStatus = tgStatus,
            botUsername = botUser,
            supabaseStatus = supa,
            logs = logs,
            activityPoints = activity,
            isPollingActive = !userPausedPolling,
            serverReachable = reachable
        )
    }

    private fun fetchLocalActivityPoints(port: Int): List<Int>? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL("http://127.0.0.1:$port/api/status").openConnection() as HttpURLConnection).apply {
                connectTimeout = 900
                readTimeout = 900
            }
            if (conn.responseCode in 200..299) {
                val raw = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                val json = JSONObject(raw)
                val arr = json.optJSONArray("activity") ?: return null
                val list = ArrayList<Int>(arr.length())
                for (i in 0 until arr.length()) {
                    list.add(arr.optInt(i, 30).coerceIn(5, 100))
                }
                list
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    fun release() {
        pollJob?.cancel()
    }
}
