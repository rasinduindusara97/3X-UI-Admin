package com.example.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.InboundClient
import com.example.data.model.InboundItem
import com.example.data.model.NewClientRequest
import com.example.data.model.NewInboundRequest
import com.example.data.model.PanelCredentials
import com.example.data.model.PanelLogEntry
import com.example.data.model.PanelResult
import com.example.data.model.ServerStatus
import com.example.data.model.TrafficSample
import com.example.data.repository.PanelRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AppTab { HOME, USERS, INBOUNDS, SETTINGS }

enum class UserFilter(val label: String) {
  ALL("All"),
  ONLINE("Online"),
  ACTIVE("Active"),
  DISABLED("Disabled"),
  EXHAUSTED("Exhausted"),
}

data class LoginFormState(
  val url: String = "",
  val username: String = "",
  val password: String = "",
  val twoFactorCode: String = "",
  val rememberCredentials: Boolean = true,
  val allowSelfSignedSsl: Boolean = false,
  val isLoading: Boolean = false,
  val errorMessage: String? = null,
)

data class ShareLinkPreview(
  val title: String,
  val link: String,
)

data class MainUiState(
  val isAuthenticated: Boolean = false,
  val connectedUrl: String = "",
  val activeTab: AppTab = AppTab.HOME,
  val loginForm: LoginFormState = LoginFormState(),
  val isRefreshing: Boolean = false,
  val isPerformingAction: Boolean = false,
  val lastUpdatedMillis: Long = 0L,
  val inbounds: List<InboundItem> = emptyList(),
  val onlineEmails: Set<String> = emptySet(),
  val serverStatus: ServerStatus? = null,
  val trafficHistory: List<TrafficSample> = emptyList(),
  val logs: List<PanelLogEntry> = emptyList(),
  val autoRefreshSeconds: Int = 15,
  val userSearchQuery: String = "",
  val userFilter: UserFilter = UserFilter.ALL,
  val inboundSearchQuery: String = "",
  val showAddUserDialog: Boolean = false,
  val preselectedInboundIdForUser: Int? = null,
  val editingClient: InboundClient? = null,
  val showAddInboundDialog: Boolean = false,
  val showLogsSheet: Boolean = false,
  val shareLinkPreview: ShareLinkPreview? = null,
) {
  val allClients: List<InboundClient>
    get() = inbounds.flatMap { it.clients }

  val totalTrafficUp: Long
    get() = inbounds.sumOf { it.up }

  val totalTrafficDown: Long
    get() = inbounds.sumOf { it.down }

  val totalTrafficAll: Long
    get() = totalTrafficUp + totalTrafficDown

  val totalQuotaAll: Long
    get() = inbounds.sumOf { inbound ->
      if (inbound.total > 0L) inbound.total else inbound.clients.sumOf { it.total }
    }

  val activeInboundsCount: Int
    get() = inbounds.count { it.enable }

  val onlineUsersCount: Int
    get() = maxOf(onlineEmails.size, allClients.count { it.isOnline })

  val currentSpeedBytesPerSec: Long
    get() = serverStatus?.let { it.netUpSpeed + it.netDownSpeed }
      ?: trafficHistory.lastOrNull()?.rateBytesPerSec
      ?: 0L

  val filteredClients: List<InboundClient>
    get() {
      val q = userSearchQuery.trim().lowercase()
      return allClients
        .filter { client ->
          val matchesFilter =
            when (userFilter) {
              UserFilter.ALL -> true
              UserFilter.ONLINE -> client.isOnline
              UserFilter.ACTIVE -> client.enable && !client.isExhausted && !client.isExpired
              UserFilter.DISABLED -> !client.enable
              UserFilter.EXHAUSTED -> client.isExhausted || client.isExpired
            }
          val matchesQuery =
            q.isEmpty() ||
              client.email.lowercase().contains(q) ||
              client.inboundRemark.lowercase().contains(q) ||
              client.protocol.displayName.lowercase().contains(q)
          matchesFilter && matchesQuery
        }
        .sortedWith(compareByDescending<InboundClient> { it.isOnline }.thenBy { it.email.lowercase() })
    }

  val filteredInbounds: List<InboundItem>
    get() {
      val q = inboundSearchQuery.trim().lowercase()
      if (q.isEmpty()) return inbounds
      return inbounds.filter {
        it.remark.lowercase().contains(q) ||
          it.protocol.displayName.lowercase().contains(q) ||
          it.port.toString().contains(q)
      }
    }
}

sealed interface UiEvent {
  data class Message(val text: String, val isError: Boolean = false) : UiEvent
  data class CopyToClipboard(val label: String, val text: String) : UiEvent
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = PanelRepository(application)

  private val _uiState = MutableStateFlow(MainUiState())
  val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

  private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
  val events: SharedFlow<UiEvent> = _events.asSharedFlow()

  private var pollingJob: Job? = null

  init {
    viewModelScope.launch {
      val saved = repository.savedConnection.first()
      _uiState.update { state ->
        state.copy(
          autoRefreshSeconds = saved.autoRefreshSeconds,
          loginForm = state.loginForm.copy(
            url = saved.url,
            username = saved.username,
            password = saved.password,
            rememberCredentials = saved.rememberCredentials,
            allowSelfSignedSsl = saved.allowSelfSignedSsl,
          ),
        )
      }
    }

    viewModelScope.launch {
      repository.logs.collect { entries ->
        _uiState.update { it.copy(logs = entries) }
      }
    }
  }

  fun onUrlChange(value: String) {
    _uiState.update { it.copy(loginForm = it.loginForm.copy(url = value, errorMessage = null)) }
  }

  fun onUsernameChange(value: String) {
    _uiState.update { it.copy(loginForm = it.loginForm.copy(username = value, errorMessage = null)) }
  }

  fun onPasswordChange(value: String) {
    _uiState.update { it.copy(loginForm = it.loginForm.copy(password = value, errorMessage = null)) }
  }

  fun onTwoFactorChange(value: String) {
    _uiState.update { it.copy(loginForm = it.loginForm.copy(twoFactorCode = value, errorMessage = null)) }
  }

  fun onRememberChange(checked: Boolean) {
    _uiState.update { it.copy(loginForm = it.loginForm.copy(rememberCredentials = checked)) }
  }

  fun onAllowSelfSignedChange(checked: Boolean) {
    _uiState.update { it.copy(loginForm = it.loginForm.copy(allowSelfSignedSsl = checked)) }
  }

  fun login() {
    val form = _uiState.value.loginForm
    if (form.isLoading) return
    if (form.url.isBlank()) {
      _uiState.update { it.copy(loginForm = it.loginForm.copy(errorMessage = "Enter your 3x-ui panel URL.")) }
      return
    }
    if (form.username.isBlank() || form.password.isBlank()) {
      _uiState.update { it.copy(loginForm = it.loginForm.copy(errorMessage = "Enter both username and password.")) }
      return
    }

    viewModelScope.launch {
      _uiState.update { it.copy(loginForm = it.loginForm.copy(isLoading = true, errorMessage = null)) }
      val result =
        repository.login(
          PanelCredentials(
            rawUrl = form.url,
            username = form.username,
            password = form.password,
            twoFactorCode = form.twoFactorCode,
            allowSelfSignedSsl = form.allowSelfSignedSsl,
            rememberCredentials = form.rememberCredentials,
          )
        )
      when (result) {
        is PanelResult.Success -> {
          _uiState.update {
            it.copy(
              isAuthenticated = true,
              connectedUrl = result.data,
              activeTab = AppTab.HOME,
              loginForm = it.loginForm.copy(
                url = result.data,
                isLoading = false,
                errorMessage = null,
                twoFactorCode = "",
              ),
            )
          }
          refreshData()
          startPolling()
        }
        is PanelResult.Error -> {
          _uiState.update {
            it.copy(loginForm = it.loginForm.copy(isLoading = false, errorMessage = result.message))
          }
        }
      }
    }
  }

  fun logout() {
    pollingJob?.cancel()
    pollingJob = null
    repository.logout()
    _uiState.update { state ->
      state.copy(
        isAuthenticated = false,
        connectedUrl = "",
        activeTab = AppTab.HOME,
        inbounds = emptyList(),
        onlineEmails = emptySet(),
        serverStatus = null,
        trafficHistory = emptyList(),
        showAddUserDialog = false,
        showAddInboundDialog = false,
        editingClient = null,
        shareLinkPreview = null,
        showLogsSheet = false,
      )
    }
  }

  fun forgetSavedCredentials() {
    viewModelScope.launch {
      repository.forgetSavedPassword()
      _uiState.update {
        it.copy(loginForm = it.loginForm.copy(password = "", rememberCredentials = false))
      }
      _events.tryEmit(UiEvent.Message("Saved password cleared"))
    }
  }

  fun selectTab(tab: AppTab) {
    _uiState.update { it.copy(activeTab = tab) }
  }

  fun onUserSearchChange(query: String) {
    _uiState.update { it.copy(userSearchQuery = query) }
  }

  fun onUserFilterChange(filter: UserFilter) {
    _uiState.update { it.copy(userFilter = filter) }
  }

  fun onInboundSearchChange(query: String) {
    _uiState.update { it.copy(inboundSearchQuery = query) }
  }

  fun openAddUserDialog(preselectedInboundId: Int? = null) {
    if (_uiState.value.inbounds.isEmpty()) {
      _events.tryEmit(UiEvent.Message("Create a V2Ray inbound first before adding users.", isError = true))
      _uiState.update { it.copy(showAddInboundDialog = true) }
      return
    }
    _uiState.update {
      it.copy(
        showAddUserDialog = true,
        editingClient = null,
        preselectedInboundIdForUser = preselectedInboundId ?: it.inbounds.firstOrNull()?.id,
      )
    }
  }

  fun openEditUserDialog(client: InboundClient) {
    _uiState.update {
      it.copy(
        showAddUserDialog = true,
        editingClient = client,
        preselectedInboundIdForUser = client.inboundId,
      )
    }
  }

  fun dismissUserDialog() {
    _uiState.update { it.copy(showAddUserDialog = false, editingClient = null) }
  }

  fun openAddInboundDialog() {
    _uiState.update { it.copy(showAddInboundDialog = true) }
  }

  fun dismissAddInboundDialog() {
    _uiState.update { it.copy(showAddInboundDialog = false) }
  }

  fun openLogsSheet() {
    _uiState.update { it.copy(showLogsSheet = true) }
  }

  fun dismissLogsSheet() {
    _uiState.update { it.copy(showLogsSheet = false) }
  }

  fun dismissShareLinkPreview() {
    _uiState.update { it.copy(shareLinkPreview = null) }
  }

  fun showShareLink(client: InboundClient) {
    val inbound = _uiState.value.inbounds.firstOrNull { it.id == client.inboundId } ?: return
    val link = repository.buildShareLink(inbound, client)
    _uiState.update {
      it.copy(shareLinkPreview = ShareLinkPreview(title = "${client.email} (${inbound.protocol.displayName})", link = link))
    }
  }

  fun copyShareLink(link: String) {
    _events.tryEmit(UiEvent.CopyToClipboard("V2Ray Config Link", link))
  }

  fun setAutoRefreshSeconds(seconds: Int) {
    viewModelScope.launch {
      repository.setAutoRefreshSeconds(seconds)
      _uiState.update { it.copy(autoRefreshSeconds = seconds) }
      startPolling()
      val label = if (seconds == 0) "Auto-refresh turned off" else "Auto-refresh set to ${seconds}s"
      _events.tryEmit(UiEvent.Message(label))
    }
  }

  fun refreshData(silent: Boolean = false) {
    if (!_uiState.value.isAuthenticated) return
    viewModelScope.launch {
      if (!silent) _uiState.update { it.copy(isRefreshing = true) }
      when (val res = repository.refreshSnapshot()) {
        is PanelResult.Success -> {
          val snap = res.data
          _uiState.update {
            it.copy(
              isRefreshing = false,
              lastUpdatedMillis = System.currentTimeMillis(),
              inbounds = snap.inbounds,
              onlineEmails = snap.onlineEmails,
              serverStatus = snap.serverStatus,
              trafficHistory = snap.trafficHistory,
            )
          }
        }
        is PanelResult.Error -> {
          _uiState.update { it.copy(isRefreshing = false) }
          if (res.isAuthError) {
            logout()
            _uiState.update {
              it.copy(loginForm = it.loginForm.copy(errorMessage = "Session expired. Please sign in again."))
            }
          } else if (!silent) {
            _events.tryEmit(UiEvent.Message(res.message, isError = true))
          }
        }
      }
    }
  }

  fun submitClient(req: NewClientRequest, isEdit: Boolean) {
    viewModelScope.launch {
      _uiState.update { it.copy(isPerformingAction = true) }
      val res = if (isEdit) repository.updateClient(req) else repository.addClient(req)
      handleActionResult(res) {
        _uiState.update { it.copy(showAddUserDialog = false, editingClient = null) }
      }
    }
  }

  fun toggleClientEnabled(client: InboundClient, enable: Boolean) {
    val inbound = _uiState.value.inbounds.firstOrNull { it.id == client.inboundId } ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isPerformingAction = true) }
      handleActionResult(repository.toggleClientEnabled(inbound, client, enable))
    }
  }

  fun resetClientTraffic(client: InboundClient) {
    viewModelScope.launch {
      _uiState.update { it.copy(isPerformingAction = true) }
      handleActionResult(repository.resetClientTraffic(client.inboundId, client.email))
    }
  }

  fun deleteClient(client: InboundClient) {
    viewModelScope.launch {
      _uiState.update { it.copy(isPerformingAction = true) }
      handleActionResult(repository.deleteClient(client.inboundId, client.id, client.email))
    }
  }

  fun createInbound(req: NewInboundRequest) {
    viewModelScope.launch {
      _uiState.update { it.copy(isPerformingAction = true) }
      handleActionResult(repository.addInbound(req)) {
        _uiState.update { it.copy(showAddInboundDialog = false) }
      }
    }
  }

  fun toggleInboundEnabled(inbound: InboundItem, enable: Boolean) {
    viewModelScope.launch {
      _uiState.update { it.copy(isPerformingAction = true) }
      handleActionResult(repository.toggleInboundEnabled(inbound, enable))
    }
  }

  fun deleteInbound(inbound: InboundItem) {
    viewModelScope.launch {
      _uiState.update { it.copy(isPerformingAction = true) }
      handleActionResult(repository.deleteInbound(inbound))
    }
  }

  fun resetAllTraffics() {
    viewModelScope.launch {
      _uiState.update { it.copy(isPerformingAction = true) }
      handleActionResult(repository.resetAllTraffics())
    }
  }

  fun restartXray() {
    viewModelScope.launch {
      _uiState.update { it.copy(isPerformingAction = true) }
      handleActionResult(repository.restartXray())
    }
  }

  private fun handleActionResult(res: PanelResult<Unit>, onSuccess: (() -> Unit)? = null) {
    _uiState.update { it.copy(isPerformingAction = false) }
    when (res) {
      is PanelResult.Success -> {
        onSuccess?.invoke()
        _events.tryEmit(UiEvent.Message(res.message.ifBlank { "Done" }))
        refreshData(silent = true)
      }
      is PanelResult.Error -> {
        if (res.isAuthError) {
          logout()
          _uiState.update {
            it.copy(loginForm = it.loginForm.copy(errorMessage = "Session expired. Please sign in again."))
          }
        } else {
          _events.tryEmit(UiEvent.Message(res.message, isError = true))
        }
      }
    }
  }

  private fun startPolling() {
    pollingJob?.cancel()
    val intervalSec = _uiState.value.autoRefreshSeconds
    if (intervalSec <= 0) return
    pollingJob =
      viewModelScope.launch {
        while (isActive && _uiState.value.isAuthenticated) {
          delay(intervalSec * 1000L)
          if (_uiState.value.isAuthenticated && !_uiState.value.isRefreshing) {
            refreshData(silent = true)
          }
        }
      }
  }

  override fun onCleared() {
    pollingJob?.cancel()
    super.onCleared()
  }
}
