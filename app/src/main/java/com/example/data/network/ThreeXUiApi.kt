package com.example.data.network

import android.annotation.SuppressLint
import android.net.Uri
import android.util.Base64
import com.example.data.model.InboundClient
import com.example.data.model.InboundItem
import com.example.data.model.NewClientRequest
import com.example.data.model.NewInboundRequest
import com.example.data.model.NetworkType
import com.example.data.model.PanelCredentials
import com.example.data.model.PanelResult
import com.example.data.model.ProtocolType
import com.example.data.model.SecurityType
import com.example.data.model.ServerStatus
import com.example.data.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLException
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

class ThreeXUiApi {

  private class InMemoryCookieJar : CookieJar {
    private val store = ConcurrentHashMap<String, MutableList<Cookie>>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
      val list = store.getOrPut(url.host) { mutableListOf() }
      synchronized(list) {
        cookies.forEach { incoming ->
          list.removeAll { it.name == incoming.name && it.path == incoming.path }
          if (incoming.expiresAt > System.currentTimeMillis()) {
            list.add(incoming)
          }
        }
      }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
      val list = store[url.host] ?: return emptyList()
      synchronized(list) {
        val now = System.currentTimeMillis()
        list.removeAll { it.expiresAt <= now }
        return list.toList()
      }
    }

    fun clear() = store.clear()
  }

  private val cookieJar = InMemoryCookieJar()
  private var client: OkHttpClient = buildClient(allowSelfSigned = false)
  private var baseUrl: String = ""
  private var panelHost: String = ""

  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
  private val secureRandom = SecureRandom()

  fun currentBaseUrl(): String = baseUrl
  fun currentHost(): String = panelHost

  fun normalizeBaseUrl(raw: String): PanelResult<String> {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return PanelResult.Error("Enter your 3x-ui panel URL.")
    if (trimmed.any { it.isWhitespace() || it.code < 0x20 }) {
      return PanelResult.Error("Panel URL contains invalid characters.")
    }
    if (!trimmed.startsWith("http://", ignoreCase = true) && !trimmed.startsWith("https://", ignoreCase = true)) {
      return PanelResult.Error("URL must start with http:// or https://")
    }
    val parsed = trimmed.toHttpUrlOrNull() ?: return PanelResult.Error("Invalid URL format.")
    if (parsed.host.isBlank()) return PanelResult.Error("Panel host is missing.")
    if (parsed.scheme != "http" && parsed.scheme != "https") {
      return PanelResult.Error("Only HTTP and HTTPS URLs are supported.")
    }

    var clean = trimmed.trimEnd('/')
    // Strip accidental trailing /panel or /login segments so API paths align properly
    val lower = clean.lowercase()
    if (lower.endsWith("/panel/inbounds")) {
      clean = clean.dropLast("/panel/inbounds".length)
    } else if (lower.endsWith("/panel")) {
      clean = clean.dropLast("/panel".length)
    } else if (lower.endsWith("/login")) {
      clean = clean.dropLast("/login".length)
    }
    clean = clean.trimEnd('/')
    return PanelResult.Success(clean)
  }

  @SuppressLint("CustomX509TrustManager", "TrustAllX509TrustManager")
  private fun buildClient(allowSelfSigned: Boolean): OkHttpClient {
    val builder =
      OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .followRedirects(false)

    if (allowSelfSigned) {
      val trustAll =
        arrayOf<TrustManager>(
          object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) = Unit
            override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) = Unit
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
          }
        )
      val sslContext = SSLContext.getInstance("TLS")
      sslContext.init(null, trustAll, SecureRandom())
      builder.sslSocketFactory(sslContext.socketFactory, trustAll[0] as X509TrustManager)
      builder.hostnameVerifier { _, _ -> true }
    }
    return builder.build()
  }

  fun clearSession() {
    cookieJar.clear()
    baseUrl = ""
    panelHost = ""
  }

  suspend fun login(credentials: PanelCredentials): PanelResult<String> = withContext(Dispatchers.IO) {
    val normalized = normalizeBaseUrl(credentials.rawUrl)
    if (normalized is PanelResult.Error) return@withContext normalized
    val targetBase = (normalized as PanelResult.Success).data

    if (credentials.username.isBlank() || credentials.password.isBlank()) {
      return@withContext PanelResult.Error("Enter both username and password.")
    }

    cookieJar.clear()
    client = buildClient(allowSelfSigned = credentials.allowSelfSignedSsl)
    baseUrl = targetBase
    panelHost = targetBase.toHttpUrlOrNull()?.host.orEmpty()

    val formBuilder =
      FormBody.Builder()
        .add("username", credentials.username.trim())
        .add("password", credentials.password)
    if (credentials.twoFactorCode.isNotBlank()) {
      formBuilder.add("twoFactorCode", credentials.twoFactorCode.trim())
    }

    val request =
      Request.Builder()
        .url("$baseUrl/login")
        .header("X-Requested-With", "XMLHttpRequest")
        .header("Accept", "application/json")
        .post(formBuilder.build())
        .build()

    try {
      client.newCall(request).execute().use { response ->
        val bodyText = response.body?.string().orEmpty()
        if (response.code == 404) {
          return@withContext PanelResult.Error(
            "Login endpoint not found (404). Check the panel base path in your URL."
          )
        }
        if (response.code in 300..399) {
          val location = response.header("Location").orEmpty()
          if (location.contains("panel", ignoreCase = true)) {
            return@withContext PanelResult.Success(targetBase, "Connected to panel")
          }
          return@withContext PanelResult.Error("Panel redirected unexpectedly to: $location")
        }
        if (!response.isSuccessful) {
          return@withContext PanelResult.Error(
            "HTTP ${response.code}: Unable to reach panel login."
          )
        }

        val json = runCatching { JSONObject(bodyText) }.getOrNull()
        if (json != null) {
          val success = json.optBoolean("success", false)
          val msg = json.optString("msg", "")
          return@withContext if (success) {
            PanelResult.Success(targetBase, msg.ifBlank { "Connected to 3x-ui panel" })
          } else {
            PanelResult.Error(msg.ifBlank { "Invalid username, password, or 2FA code." }, isAuthError = true)
          }
        }
        PanelResult.Error("Unexpected response from server. Verify your 3x-ui URL.")
      }
    } catch (e: Exception) {
      PanelResult.Error(friendlyNetworkError(e))
    }
  }

  suspend fun fetchOnlineEmails(): PanelResult<Set<String>> = withContext(Dispatchers.IO) {
    if (baseUrl.isBlank()) return@withContext PanelResult.Error("Not connected.", isAuthError = true)
    val request =
      Request.Builder()
        .url("$baseUrl/panel/api/inbounds/onlines")
        .header("X-Requested-With", "XMLHttpRequest")
        .header("Accept", "application/json")
        .post("{}".toRequestBody(jsonMediaType))
        .build()

    try {
      client.newCall(request).execute().use { response ->
        if (response.code == 401 || response.code == 403 || response.code in 300..399) {
          return@withContext PanelResult.Error("Session expired.", isAuthError = true)
        }
        val body = response.body?.string().orEmpty()
        val json = runCatching { JSONObject(body) }.getOrNull() ?: return@withContext PanelResult.Success(emptySet())
        if (!json.optBoolean("success", false)) return@withContext PanelResult.Success(emptySet())
        val arr = json.optJSONArray("obj") ?: return@withContext PanelResult.Success(emptySet())
        val result = mutableSetOf<String>()
        for (i in 0 until arr.length()) {
          val email = arr.optString(i).trim()
          if (email.isNotEmpty()) result.add(email)
        }
        PanelResult.Success(result)
      }
    } catch (e: Exception) {
      PanelResult.Success(emptySet())
    }
  }

  suspend fun fetchServerStatus(): PanelResult<ServerStatus> = withContext(Dispatchers.IO) {
    if (baseUrl.isBlank()) return@withContext PanelResult.Error("Not connected.", isAuthError = true)
    val request =
      Request.Builder()
        .url("$baseUrl/panel/api/server/status")
        .header("X-Requested-With", "XMLHttpRequest")
        .header("Accept", "application/json")
        .get()
        .build()

    try {
      client.newCall(request).execute().use { response ->
        if (response.code == 401 || response.code == 403) {
          return@withContext PanelResult.Error("Session expired.", isAuthError = true)
        }
        if (!response.isSuccessful) return@withContext PanelResult.Error("Server status unavailable.")
        val body = response.body?.string().orEmpty()
        val root = runCatching { JSONObject(body) }.getOrNull()
          ?: return@withContext PanelResult.Error("Invalid status payload.")
        if (!root.optBoolean("success", false)) {
          return@withContext PanelResult.Error(root.optString("msg", "Status unavailable."))
        }
        val obj = root.optJSONObject("obj") ?: return@withContext PanelResult.Error("Empty status.")
        val mem = obj.optJSONObject("mem")
        val disk = obj.optJSONObject("disk")
        val netTraffic = obj.optJSONObject("netTraffic")
        val netIO = obj.optJSONObject("netIO")
        val xray = obj.optJSONObject("xray")
        PanelResult.Success(
          ServerStatus(
            cpuPercent = obj.optDouble("cpu", 0.0).coerceIn(0.0, 100.0),
            memUsed = mem?.optLong("current", 0L) ?: 0L,
            memTotal = mem?.optLong("total", 0L) ?: 0L,
            diskUsed = disk?.optLong("current", 0L) ?: 0L,
            diskTotal = disk?.optLong("total", 0L) ?: 0L,
            uptimeSeconds = obj.optLong("uptime", 0L),
            xrayState = xray?.optString("state", "unknown") ?: "unknown",
            xrayVersion = xray?.optString("version", "") ?: "",
            netUpSpeed = netIO?.optLong("up", 0L) ?: 0L,
            netDownSpeed = netIO?.optLong("down", 0L) ?: 0L,
            netSentTotal = netTraffic?.optLong("sent", 0L) ?: 0L,
            netRecvTotal = netTraffic?.optLong("recv", 0L) ?: 0L,
            tcpCount = obj.optInt("tcpCount", 0),
            udpCount = obj.optInt("udpCount", 0),
          )
        )
      }
    } catch (e: Exception) {
      PanelResult.Error(friendlyNetworkError(e))
    }
  }

  suspend fun fetchInbounds(onlineEmails: Set<String>): PanelResult<List<InboundItem>> =
    withContext(Dispatchers.IO) {
      if (baseUrl.isBlank()) return@withContext PanelResult.Error("Not connected.", isAuthError = true)
      val request =
        Request.Builder()
          .url("$baseUrl/panel/api/inbounds/list")
          .header("X-Requested-With", "XMLHttpRequest")
          .header("Accept", "application/json")
          .get()
          .build()

      try {
        client.newCall(request).execute().use { response ->
          if (response.code == 401 || response.code == 403 || response.code in 300..399) {
            return@withContext PanelResult.Error("Session expired. Please log in again.", isAuthError = true)
          }
          if (!response.isSuccessful) {
            return@withContext PanelResult.Error("HTTP ${response.code}: Failed to load inbounds.")
          }
          val body = response.body?.string().orEmpty()
          val root = runCatching { JSONObject(body) }.getOrNull()
            ?: return@withContext PanelResult.Error("Session expired or invalid response.", isAuthError = true)
          if (!root.optBoolean("success", false)) {
            return@withContext PanelResult.Error(root.optString("msg", "Failed to load inbounds."))
          }
          val listArr = root.optJSONArray("obj") ?: JSONArray()
          val inbounds = mutableListOf<InboundItem>()
          for (i in 0 until listArr.length()) {
            val obj = listArr.optJSONObject(i) ?: continue
            inbounds.add(parseInbound(obj, onlineEmails))
          }
          PanelResult.Success(inbounds)
        }
      } catch (e: Exception) {
        PanelResult.Error(friendlyNetworkError(e))
      }
    }

  private fun parseInbound(obj: JSONObject, onlineEmails: Set<String>): InboundItem {
    val inboundId = obj.optInt("id", 0)
    val protocol = ProtocolType.fromApi(obj.optString("protocol", "vless"))
    val port = obj.optInt("port", 0)
    val remark = obj.optString("remark", "").ifBlank { "${protocol.displayName}-$port" }
    val settingsStr = obj.optString("settings", "{}")
    val streamStr = obj.optString("streamSettings", "{}")
    val sniffingStr = obj.optString("sniffing", "{}")

    val streamJson = runCatching { JSONObject(streamStr) }.getOrNull()
    val network = streamJson?.optString("network", "tcp").orEmpty().ifBlank { "tcp" }
    val security = streamJson?.optString("security", "none").orEmpty().ifBlank { "none" }

    // Index client stats by email
    val statsByEmail = mutableMapOf<String, JSONObject>()
    val statsArr = obj.optJSONArray("clientStats")
    if (statsArr != null) {
      for (i in 0 until statsArr.length()) {
        val st = statsArr.optJSONObject(i) ?: continue
        val em = st.optString("email", "")
        if (em.isNotEmpty()) statsByEmail[em] = st
      }
    }

    val clients = mutableListOf<InboundClient>()
    val settingsJson = runCatching { JSONObject(settingsStr) }.getOrNull()
    val clientsArr = settingsJson?.optJSONArray("clients")
    if (clientsArr != null) {
      for (i in 0 until clientsArr.length()) {
        val cObj = clientsArr.optJSONObject(i) ?: continue
        val email = cObj.optString("email", "").ifBlank { "client_${i + 1}" }
        val stat = statsByEmail[email]
        val clientId =
          when (protocol) {
            ProtocolType.TROJAN, ProtocolType.SHADOWSOCKS ->
              cObj.optString("password").ifBlank { cObj.optString("id", UUID.randomUUID().toString()) }
            else -> cObj.optString("id").ifBlank { UUID.randomUUID().toString() }
          }
        clients.add(
          InboundClient(
            id = clientId,
            email = email,
            inboundId = inboundId,
            inboundRemark = remark,
            protocol = protocol,
            port = port,
            enable = stat?.optBoolean("enable", cObj.optBoolean("enable", true))
              ?: cObj.optBoolean("enable", true),
            up = stat?.optLong("up", 0L) ?: 0L,
            down = stat?.optLong("down", 0L) ?: 0L,
            total = cObj.optLong("totalGB", stat?.optLong("total", 0L) ?: 0L),
            expiryTime = cObj.optLong("expiryTime", stat?.optLong("expiryTime", 0L) ?: 0L),
            limitIp = cObj.optInt("limitIp", 0),
            reset = cObj.optInt("reset", 0),
            subId = cObj.optString("subId", ""),
            flow = cObj.optString("flow", ""),
            method = cObj.optString("method", ""),
            isOnline = onlineEmails.contains(email),
            rawClientJson = cObj.toString(),
          )
        )
      }
    }

    return InboundItem(
      id = inboundId,
      remark = remark,
      tag = obj.optString("tag", "inbound-$port"),
      protocol = protocol,
      port = port,
      listen = obj.optString("listen", ""),
      enable = obj.optBoolean("enable", true),
      up = obj.optLong("up", 0L),
      down = obj.optLong("down", 0L),
      total = obj.optLong("total", 0L),
      expiryTime = obj.optLong("expiryTime", 0L),
      network = network,
      security = security,
      settingsJson = settingsStr,
      streamSettingsJson = streamStr,
      sniffingJson = sniffingStr,
      clients = clients,
    )
  }

  suspend fun addClient(req: NewClientRequest): PanelResult<Unit> = withContext(Dispatchers.IO) {
    val clientJson = buildClientJson(req)
    val payload =
      JSONObject().apply {
        put("id", req.inboundId)
        put("settings", JSONObject().put("clients", JSONArray().put(clientJson)).toString())
      }
    postJson("/panel/api/inbounds/addClient", payload, "User added successfully")
  }

  suspend fun updateClient(req: NewClientRequest): PanelResult<Unit> = withContext(Dispatchers.IO) {
    val clientId = req.existingId ?: return@withContext PanelResult.Error("Missing client identifier.")
    val clientJson = buildClientJson(req)
    val payload =
      JSONObject().apply {
        put("id", req.inboundId)
        put("settings", JSONObject().put("clients", JSONArray().put(clientJson)).toString())
      }
    val encodedId = Uri.encode(clientId)
    postJson("/panel/api/inbounds/updateClient/$encodedId", payload, "User updated")
  }

  suspend fun deleteClient(inboundId: Int, clientId: String): PanelResult<Unit> =
    withContext(Dispatchers.IO) {
      val encodedId = Uri.encode(clientId)
      postJson("/panel/api/inbounds/$inboundId/delClient/$encodedId", JSONObject(), "User deleted")
    }

  suspend fun resetClientTraffic(inboundId: Int, email: String): PanelResult<Unit> =
    withContext(Dispatchers.IO) {
      val encodedEmail = Uri.encode(email)
      postJson(
        "/panel/api/inbounds/$inboundId/resetClientTraffic/$encodedEmail",
        JSONObject(),
        "Traffic reset for $email",
      )
    }

  suspend fun resetAllTraffics(): PanelResult<Unit> = withContext(Dispatchers.IO) {
    postJson("/panel/api/inbounds/resetAllTraffics", JSONObject(), "All traffic counters reset")
  }

  suspend fun addInbound(req: NewInboundRequest): PanelResult<Unit> = withContext(Dispatchers.IO) {
    val clientsArr = JSONArray()
    if (req.createDefaultClient) {
      val email = req.defaultClientEmail.trim().ifBlank { "${req.remark.trim().lowercase().replace(" ", "_")}_user1" }
      clientsArr.put(
        buildClientJson(
          NewClientRequest(
            inboundId = 0,
            protocol = req.protocol,
            email = email,
            totalGb = req.totalGb,
            expiryDays = req.expiryDays,
            limitIp = 0,
            enable = true,
          )
        )
      )
    }

    val settingsObj =
      when (req.protocol) {
        ProtocolType.VLESS ->
          JSONObject()
            .put("clients", clientsArr)
            .put("decryption", "none")
            .put("fallbacks", JSONArray())
        ProtocolType.VMESS -> JSONObject().put("clients", clientsArr)
        ProtocolType.TROJAN ->
          JSONObject()
            .put("clients", clientsArr)
            .put("fallbacks", JSONArray())
        ProtocolType.SHADOWSOCKS ->
          JSONObject()
            .put("method", "2022-blake3-aes-128-gcm")
            .put("password", generateRandomBase64(16))
            .put("network", "tcp,udp")
            .put("clients", clientsArr)
      }

    val streamObj =
      JSONObject().apply {
        put("network", req.network.apiName)
        put("security", req.security.apiName)
        when (req.network) {
          NetworkType.TCP -> put("tcpSettings", JSONObject().put("acceptProxyProtocol", false))
          NetworkType.WS ->
            put(
              "wsSettings",
              JSONObject()
                .put("acceptProxyProtocol", false)
                .put("path", req.wsPath.ifBlank { "/" })
                .put("host", req.sni.trim()),
            )
          NetworkType.GRPC ->
            put(
              "grpcSettings",
              JSONObject()
                .put("serviceName", req.wsPath.trim().trimStart('/').ifBlank { "grpc" })
                .put("multiMode", false),
            )
          NetworkType.HTTP_UPGRADE ->
            put(
              "httpupgradeSettings",
              JSONObject()
                .put("path", req.wsPath.ifBlank { "/" })
                .put("host", req.sni.trim()),
            )
        }
        if (req.security == SecurityType.TLS) {
          put(
            "tlsSettings",
            JSONObject()
              .put("serverName", req.sni.trim())
              .put("alpn", JSONArray().put("h2").put("http/1.1")),
          )
        } else if (req.security == SecurityType.REALITY) {
          val sniValue = req.sni.trim().ifBlank { "www.microsoft.com" }
          put(
            "realitySettings",
            JSONObject()
              .put("show", false)
              .put("dest", "$sniValue:443")
              .put("serverNames", JSONArray().put(sniValue))
              .put("shortIds", JSONArray().put(generateShortId())),
          )
        }
      }

    val sniffingObj =
      JSONObject()
        .put("enabled", true)
        .put("destOverride", JSONArray().put("http").put("tls").put("quic").put("fakedns"))

    val payload =
      JSONObject().apply {
        put("up", 0)
        put("down", 0)
        put("total", FormatUtils.gbToBytes(req.totalGb))
        put("remark", req.remark.trim())
        put("enable", true)
        put("expiryTime", FormatUtils.daysFromNowMillis(req.expiryDays))
        put("listen", "")
        put("port", req.port)
        put("protocol", req.protocol.apiName)
        put("settings", settingsObj.toString())
        put("streamSettings", streamObj.toString())
        put("sniffing", sniffingObj.toString())
      }

    postJson("/panel/api/inbounds/add", payload, "V2Ray inbound created")
  }

  suspend fun toggleInboundEnabled(inbound: InboundItem, enable: Boolean): PanelResult<Unit> =
    withContext(Dispatchers.IO) {
      val payload =
        JSONObject().apply {
          put("up", inbound.up)
          put("down", inbound.down)
          put("total", inbound.total)
          put("remark", inbound.remark)
          put("enable", enable)
          put("expiryTime", inbound.expiryTime)
          put("listen", inbound.listen)
          put("port", inbound.port)
          put("protocol", inbound.protocol.apiName)
          put("settings", inbound.settingsJson)
          put("streamSettings", inbound.streamSettingsJson)
          put("sniffing", inbound.sniffingJson)
        }
      val label = if (enable) "Inbound enabled" else "Inbound disabled"
      postJson("/panel/api/inbounds/update/${inbound.id}", payload, label)
    }

  suspend fun deleteInbound(inboundId: Int): PanelResult<Unit> = withContext(Dispatchers.IO) {
    postJson("/panel/api/inbounds/del/$inboundId", JSONObject(), "Inbound deleted")
  }

  suspend fun restartXray(): PanelResult<Unit> = withContext(Dispatchers.IO) {
    postJson("/panel/api/server/restartXrayService", JSONObject(), "Xray service restarted")
  }

  private fun postJson(path: String, payload: JSONObject, defaultSuccessMsg: String): PanelResult<Unit> {
    if (baseUrl.isBlank()) return PanelResult.Error("Not connected.", isAuthError = true)
    val request =
      Request.Builder()
        .url("$baseUrl$path")
        .header("X-Requested-With", "XMLHttpRequest")
        .header("Accept", "application/json")
        .post(payload.toString().toRequestBody(jsonMediaType))
        .build()

    return try {
      client.newCall(request).execute().use { response ->
        if (response.code == 401 || response.code == 403 || response.code in 300..399) {
          return PanelResult.Error("Session expired. Please sign in again.", isAuthError = true)
        }
        val body = response.body?.string().orEmpty()
        val json = runCatching { JSONObject(body) }.getOrNull()
        if (!response.isSuccessful) {
          return PanelResult.Error(
            json?.optString("msg")?.takeIf { it.isNotBlank() } ?: "HTTP ${response.code}: Request failed."
          )
        }
        if (json == null) {
          return PanelResult.Success(Unit, defaultSuccessMsg)
        }
        val ok = json.optBoolean("success", false)
        val msg = json.optString("msg", "")
        if (ok) {
          PanelResult.Success(Unit, msg.ifBlank { defaultSuccessMsg })
        } else {
          PanelResult.Error(msg.ifBlank { "Operation failed on panel." })
        }
      }
    } catch (e: Exception) {
      PanelResult.Error(friendlyNetworkError(e))
    }
  }

  private fun buildClientJson(req: NewClientRequest): JSONObject {
    val totalBytes = FormatUtils.gbToBytes(req.totalGb)
    val expiryMillis = FormatUtils.daysFromNowMillis(req.expiryDays)
    val subId = req.existingSubId?.takeIf { it.isNotBlank() } ?: generateSubId()

    return JSONObject().apply {
      when (req.protocol) {
        ProtocolType.VLESS -> {
          put("id", req.existingId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString())
          put("flow", req.flow)
        }
        ProtocolType.VMESS -> {
          put("id", req.existingId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString())
        }
        ProtocolType.TROJAN -> {
          put("password", req.existingId?.takeIf { it.isNotBlank() } ?: generatePassword(12))
        }
        ProtocolType.SHADOWSOCKS -> {
          val method = req.method.ifBlank { "2022-blake3-aes-128-gcm" }
          put("method", method)
          put(
            "password",
            req.existingId?.takeIf { it.isNotBlank() }
              ?: if (method.contains("2022")) generateRandomBase64(16) else generatePassword(16),
          )
        }
      }
      put("email", req.email.trim())
      put("limitIp", req.limitIp.coerceAtLeast(0))
      put("totalGB", totalBytes)
      put("expiryTime", expiryMillis)
      put("enable", req.enable)
      put("tgId", "")
      put("subId", subId)
      put("reset", 0)
    }
  }

  fun buildShareLink(inbound: InboundItem, client: InboundClient): String {
    val host = panelHost.ifBlank { "your-server.com" }
    val stream = runCatching { JSONObject(inbound.streamSettingsJson) }.getOrNull()
    val net = inbound.network
    val sec = inbound.security
    val remarkEnc = Uri.encode("${inbound.remark}-${client.email}")

    val wsPath = stream?.optJSONObject("wsSettings")?.optString("path").orEmpty()
    val wsHost = stream?.optJSONObject("wsSettings")?.optString("host").orEmpty()
    val grpcService = stream?.optJSONObject("grpcSettings")?.optString("serviceName").orEmpty()
    val tlsSni =
      stream?.optJSONObject("tlsSettings")?.optString("serverName").orEmpty()
        .ifBlank { stream?.optJSONObject("realitySettings")?.optJSONArray("serverNames")?.optString(0).orEmpty() }
    val realityPbk =
      stream?.optJSONObject("realitySettings")?.optJSONObject("settings")?.optString("publicKey").orEmpty()
    val realitySid =
      stream?.optJSONObject("realitySettings")?.optJSONArray("shortIds")?.optString(0).orEmpty()

    return when (inbound.protocol) {
      ProtocolType.VLESS -> {
        val params = mutableListOf("type=$net", "security=$sec")
        if (client.flow.isNotBlank()) params.add("flow=${Uri.encode(client.flow)}")
        if (wsPath.isNotBlank()) params.add("path=${Uri.encode(wsPath)}")
        if (wsHost.isNotBlank()) params.add("host=${Uri.encode(wsHost)}")
        if (grpcService.isNotBlank()) params.add("serviceName=${Uri.encode(grpcService)}")
        if (tlsSni.isNotBlank()) params.add("sni=${Uri.encode(tlsSni)}")
        if (realityPbk.isNotBlank()) params.add("pbk=${Uri.encode(realityPbk)}")
        if (realitySid.isNotBlank()) params.add("sid=${Uri.encode(realitySid)}")
        "vless://${client.id}@$host:${inbound.port}?${params.joinToString("&")}#$remarkEnc"
      }
      ProtocolType.VMESS -> {
        val vmessJson =
          JSONObject().apply {
            put("v", "2")
            put("ps", "${inbound.remark}-${client.email}")
            put("add", host)
            put("port", inbound.port.toString())
            put("id", client.id)
            put("aid", "0")
            put("net", net)
            put("type", "none")
            put("host", wsHost.ifBlank { tlsSni })
            put("path", wsPath.ifBlank { grpcService })
            put("tls", if (sec == "tls") "tls" else "")
            if (tlsSni.isNotBlank()) put("sni", tlsSni)
          }
        val encoded = Base64.encodeToString(vmessJson.toString().toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        "vmess://$encoded"
      }
      ProtocolType.TROJAN -> {
        val params = mutableListOf("type=$net", "security=$sec")
        if (wsPath.isNotBlank()) params.add("path=${Uri.encode(wsPath)}")
        if (tlsSni.isNotBlank()) params.add("sni=${Uri.encode(tlsSni)}")
        "trojan://${Uri.encode(client.id)}@$host:${inbound.port}?${params.joinToString("&")}#$remarkEnc"
      }
      ProtocolType.SHADOWSOCKS -> {
        val method = client.method.ifBlank { "aes-256-gcm" }
        val userInfo = Base64.encodeToString("$method:${client.id}".toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        "ss://$userInfo@$host:${inbound.port}#$remarkEnc"
      }
    }
  }

  private fun generatePassword(length: Int): String {
    val chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
    return buildString {
      repeat(length) { append(chars[secureRandom.nextInt(chars.length)]) }
    }
  }

  private fun generateSubId(): String = generatePassword(16).lowercase()

  private fun generateShortId(): String {
    val bytes = ByteArray(4)
    secureRandom.nextBytes(bytes)
    return bytes.joinToString("") { "%02x".format(it) }
  }

  private fun generateRandomBase64(lengthBytes: Int): String {
    val bytes = ByteArray(lengthBytes)
    secureRandom.nextBytes(bytes)
    return Base64.encodeToString(bytes, Base64.NO_WRAP)
  }

  private fun friendlyNetworkError(e: Exception): String =
    when (e) {
      is UnknownHostException -> "Host not found. Check your panel URL and internet connection."
      is SocketTimeoutException -> "Connection timed out. Verify panel port and firewall."
      is SSLException -> "SSL certificate verification failed. Enable 'Allow self-signed SSL' if needed."
      is IOException -> "Network error: ${e.message ?: "Unable to connect to panel."}"
      else -> e.message ?: "Unexpected connection error."
    }
}
