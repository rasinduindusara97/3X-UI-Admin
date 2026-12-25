package com.example.data.model

import androidx.compose.runtime.Immutable

enum class ProtocolType(val apiName: String, val displayName: String) {
  VLESS("vless", "VLESS"),
  VMESS("vmess", "VMess"),
  TROJAN("trojan", "Trojan"),
  SHADOWSOCKS("shadowsocks", "Shadowsocks");

  companion object {
    fun fromApi(raw: String): ProtocolType =
      entries.firstOrNull { it.apiName.equals(raw, ignoreCase = true) } ?: VLESS
  }
}

enum class NetworkType(val apiName: String, val displayName: String) {
  TCP("tcp", "TCP"),
  WS("ws", "WebSocket"),
  GRPC("grpc", "gRPC"),
  HTTP_UPGRADE("httpupgrade", "HTTPUpgrade")
}

enum class SecurityType(val apiName: String, val displayName: String) {
  NONE("none", "None"),
  TLS("tls", "TLS"),
  REALITY("reality", "REALITY")
}

@Immutable
data class SavedConnection(
  val url: String = "",
  val username: String = "",
  val password: String = "",
  val rememberCredentials: Boolean = true,
  val allowSelfSignedSsl: Boolean = false,
  val autoRefreshSeconds: Int = 15,
)

@Immutable
data class PanelCredentials(
  val rawUrl: String,
  val username: String,
  val password: String,
  val twoFactorCode: String = "",
  val allowSelfSignedSsl: Boolean = false,
  val rememberCredentials: Boolean = true,
)

@Immutable
data class InboundClient(
  val id: String, // UUID for vless/vmess, password for trojan/shadowsocks
  val email: String,
  val inboundId: Int,
  val inboundRemark: String,
  val protocol: ProtocolType,
  val port: Int,
  val enable: Boolean,
  val up: Long,
  val down: Long,
  val total: Long, // 0 means unlimited
  val expiryTime: Long, // 0 means unlimited, epoch millis
  val limitIp: Int,
  val reset: Int,
  val subId: String,
  val flow: String,
  val method: String = "",
  val isOnline: Boolean = false,
  val rawClientJson: String = "",
) {
  val usedBytes: Long get() = up + down
  val isExhausted: Boolean get() = total > 0 && usedBytes >= total
  val isExpired: Boolean get() = expiryTime > 0 && System.currentTimeMillis() > expiryTime
  val usageFraction: Float
    get() = if (total > 0) (usedBytes.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
}

@Immutable
data class InboundItem(
  val id: Int,
  val remark: String,
  val tag: String,
  val protocol: ProtocolType,
  val port: Int,
  val listen: String,
  val enable: Boolean,
  val up: Long,
  val down: Long,
  val total: Long,
  val expiryTime: Long,
  val network: String,
  val security: String,
  val settingsJson: String,
  val streamSettingsJson: String,
  val sniffingJson: String,
  val clients: List<InboundClient>,
) {
  val usedBytes: Long get() = up + down
  val onlineCount: Int get() = clients.count { it.isOnline }
}

@Immutable
data class ServerStatus(
  val cpuPercent: Double = 0.0,
  val memUsed: Long = 0L,
  val memTotal: Long = 0L,
  val diskUsed: Long = 0L,
  val diskTotal: Long = 0L,
  val uptimeSeconds: Long = 0L,
  val xrayState: String = "unknown",
  val xrayVersion: String = "",
  val netUpSpeed: Long = 0L,
  val netDownSpeed: Long = 0L,
  val netSentTotal: Long = 0L,
  val netRecvTotal: Long = 0L,
  val tcpCount: Int = 0,
  val udpCount: Int = 0,
) {
  val memFraction: Float
    get() = if (memTotal > 0) (memUsed.toFloat() / memTotal.toFloat()).coerceIn(0f, 1f) else 0f
  val diskFraction: Float
    get() = if (diskTotal > 0) (diskUsed.toFloat() / diskTotal.toFloat()).coerceIn(0f, 1f) else 0f
  val isXrayRunning: Boolean get() = xrayState.equals("running", ignoreCase = true)
}

@Immutable
data class TrafficSample(
  val timestampMillis: Long,
  val totalUpBytes: Long,
  val totalDownBytes: Long,
  val rateBytesPerSec: Long,
)

@Immutable
data class PanelLogEntry(
  val id: Long,
  val timestampMillis: Long,
  val level: LogLevel,
  val message: String,
)

enum class LogLevel { INFO, SUCCESS, WARNING, ERROR }

data class NewInboundRequest(
  val remark: String,
  val protocol: ProtocolType,
  val port: Int,
  val network: NetworkType,
  val security: SecurityType,
  val totalGb: Double,
  val expiryDays: Int,
  val wsPath: String = "/",
  val sni: String = "",
  val createDefaultClient: Boolean = true,
  val defaultClientEmail: String = "",
)

data class NewClientRequest(
  val inboundId: Int,
  val protocol: ProtocolType,
  val email: String,
  val totalGb: Double,
  val expiryDays: Int,
  val limitIp: Int,
  val enable: Boolean = true,
  val existingId: String? = null,
  val existingSubId: String? = null,
  val flow: String = "",
  val method: String = "2022-blake3-aes-128-gcm",
)

sealed interface PanelResult<out T> {
  data class Success<T>(val data: T, val message: String = "") : PanelResult<T>
  data class Error(val message: String, val isAuthError: Boolean = false) : PanelResult<Nothing>
}
