package com.example.data.repository

import android.content.Context
import com.example.data.model.InboundClient
import com.example.data.model.InboundItem
import com.example.data.model.LogLevel
import com.example.data.model.NewClientRequest
import com.example.data.model.NewInboundRequest
import com.example.data.model.PanelCredentials
import com.example.data.model.PanelLogEntry
import com.example.data.model.PanelResult
import com.example.data.model.SavedConnection
import com.example.data.model.ServerStatus
import com.example.data.model.TrafficSample
import com.example.data.network.ThreeXUiApi
import com.example.data.storage.PreferencesStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

data class PanelSnapshot(
  val inbounds: List<InboundItem>,
  val onlineEmails: Set<String>,
  val serverStatus: ServerStatus?,
  val trafficHistory: List<TrafficSample>,
)

class PanelRepository(context: Context) {
  private val api = ThreeXUiApi()
  private val prefs = PreferencesStore(context.applicationContext)

  private val logCounter = AtomicLong(1L)
  private val _logs = MutableStateFlow<List<PanelLogEntry>>(emptyList())
  val logs: StateFlow<List<PanelLogEntry>> = _logs.asStateFlow()

  private val trafficSamples = mutableListOf<TrafficSample>()

  val savedConnection: Flow<SavedConnection> = prefs.savedConnection

  fun activeUrl(): String = api.currentBaseUrl()

  fun addLog(level: LogLevel, message: String) {
    val entry =
      PanelLogEntry(
        id = logCounter.getAndIncrement(),
        timestampMillis = System.currentTimeMillis(),
        level = level,
        message = message,
      )
    _logs.value = (listOf(entry) + _logs.value).take(60)
  }

  suspend fun login(credentials: PanelCredentials): PanelResult<String> {
    addLog(LogLevel.INFO, "Connecting to ${credentials.rawUrl.trim()}")
    val result = api.login(credentials)
    when (result) {
      is PanelResult.Success -> {
        prefs.saveConnection(
          url = result.data,
          username = credentials.username,
          password = credentials.password,
          remember = credentials.rememberCredentials,
          allowSelfSigned = credentials.allowSelfSignedSsl,
        )
        trafficSamples.clear()
        addLog(LogLevel.SUCCESS, "Logged in to ${result.data}")
      }
      is PanelResult.Error -> {
        addLog(LogLevel.ERROR, "Login failed: ${result.message}")
      }
    }
    return result
  }

  suspend fun refreshSnapshot(): PanelResult<PanelSnapshot> {
    val onlineRes = api.fetchOnlineEmails()
    if (onlineRes is PanelResult.Error && onlineRes.isAuthError) {
      addLog(LogLevel.WARNING, "Session expired while checking online users")
      return onlineRes
    }
    val onlineEmails = (onlineRes as? PanelResult.Success)?.data ?: emptySet()

    val inboundsRes = api.fetchInbounds(onlineEmails)
    if (inboundsRes is PanelResult.Error) {
      addLog(LogLevel.ERROR, inboundsRes.message)
      return inboundsRes
    }
    val inbounds = (inboundsRes as PanelResult.Success).data

    val statusRes = api.fetchServerStatus()
    val status = (statusRes as? PanelResult.Success)?.data

    // Record real traffic telemetry sample
    val now = System.currentTimeMillis()
    val totalUp = inbounds.sumOf { it.up }
    val totalDown = inbounds.sumOf { it.down }
    val last = trafficSamples.lastOrNull()
    val rate =
      if (status != null && (status.netUpSpeed > 0 || status.netDownSpeed > 0)) {
        status.netUpSpeed + status.netDownSpeed
      } else if (last != null) {
        val dtSec = ((now - last.timestampMillis) / 1000.0).coerceAtLeast(1.0)
        val dBytes = ((totalUp + totalDown) - (last.totalUpBytes + last.totalDownBytes)).coerceAtLeast(0L)
        (dBytes / dtSec).toLong()
      } else {
        0L
      }
    trafficSamples.add(TrafficSample(now, totalUp, totalDown, rate))
    if (trafficSamples.size > 24) {
      trafficSamples.removeAt(0)
    }

    return PanelResult.Success(
      PanelSnapshot(
        inbounds = inbounds,
        onlineEmails = onlineEmails,
        serverStatus = status,
        trafficHistory = trafficSamples.toList(),
      )
    )
  }

  suspend fun addClient(req: NewClientRequest): PanelResult<Unit> {
    val res = api.addClient(req)
    logAction("Add user '${req.email}'", res)
    return res
  }

  suspend fun updateClient(req: NewClientRequest): PanelResult<Unit> {
    val res = api.updateClient(req)
    logAction("Update user '${req.email}'", res)
    return res
  }

  suspend fun toggleClientEnabled(inbound: InboundItem, client: InboundClient, enable: Boolean): PanelResult<Unit> {
    val totalGb = com.example.data.util.FormatUtils.bytesToGb(client.total)
    val remainingDays =
      if (client.expiryTime > System.currentTimeMillis()) {
        (((client.expiryTime - System.currentTimeMillis()) / 86_400_000L) + 1).toInt()
      } else {
        0
      }
    val req =
      NewClientRequest(
        inboundId = inbound.id,
        protocol = inbound.protocol,
        email = client.email,
        totalGb = totalGb,
        expiryDays = remainingDays,
        limitIp = client.limitIp,
        enable = enable,
        existingId = client.id,
        existingSubId = client.subId,
        flow = client.flow,
        method = client.method.ifBlank { "2022-blake3-aes-128-gcm" },
      )
    val res = api.updateClient(req)
    logAction("${if (enable) "Enable" else "Disable"} '${client.email}'", res)
    return res
  }

  suspend fun deleteClient(inboundId: Int, clientId: String, email: String): PanelResult<Unit> {
    val res = api.deleteClient(inboundId, clientId)
    logAction("Delete user '$email'", res)
    return res
  }

  suspend fun resetClientTraffic(inboundId: Int, email: String): PanelResult<Unit> {
    val res = api.resetClientTraffic(inboundId, email)
    logAction("Reset traffic for '$email'", res)
    return res
  }

  suspend fun resetAllTraffics(): PanelResult<Unit> {
    val res = api.resetAllTraffics()
    logAction("Reset all panel traffics", res)
    return res
  }

  suspend fun addInbound(req: NewInboundRequest): PanelResult<Unit> {
    val res = api.addInbound(req)
    logAction("Create ${req.protocol.displayName} inbound '${req.remark}'", res)
    return res
  }

  suspend fun toggleInboundEnabled(inbound: InboundItem, enable: Boolean): PanelResult<Unit> {
    val res = api.toggleInboundEnabled(inbound, enable)
    logAction("${if (enable) "Enable" else "Disable"} inbound '${inbound.remark}'", res)
    return res
  }

  suspend fun deleteInbound(inbound: InboundItem): PanelResult<Unit> {
    val res = api.deleteInbound(inbound.id)
    logAction("Delete inbound '${inbound.remark}'", res)
    return res
  }

  suspend fun restartXray(): PanelResult<Unit> {
    val res = api.restartXray()
    logAction("Restart Xray core", res)
    return res
  }

  suspend fun setAutoRefreshSeconds(seconds: Int) {
    prefs.updateAutoRefreshSeconds(seconds)
  }

  suspend fun forgetSavedPassword() {
    prefs.clearSavedPassword()
    addLog(LogLevel.INFO, "Saved credentials cleared")
  }

  fun buildShareLink(inbound: InboundItem, client: InboundClient): String =
    api.buildShareLink(inbound, client)

  fun logout() {
    api.clearSession()
    trafficSamples.clear()
    addLog(LogLevel.INFO, "Disconnected from panel")
  }

  private fun logAction(label: String, res: PanelResult<Unit>) {
    when (res) {
      is PanelResult.Success -> addLog(LogLevel.SUCCESS, "$label: ${res.message}")
      is PanelResult.Error -> addLog(LogLevel.ERROR, "$label failed: ${res.message}")
    }
  }
}
