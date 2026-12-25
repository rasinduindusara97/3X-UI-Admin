package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.BrandLogoImage
import com.example.ui.screens.ActivityLogsSheet
import com.example.ui.screens.AddEditUserDialog
import com.example.ui.screens.AddV2RayInboundDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InboundsScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShareLinkDialog
import com.example.ui.screens.UsersScreen
import com.example.ui.state.AppTab
import com.example.ui.state.MainUiState
import com.example.ui.state.MainViewModel
import com.example.ui.state.UiEvent
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThreeXUiTheme

private data class NavDestination(
  val tab: AppTab,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val Destinations = listOf(
  NavDestination(AppTab.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
  NavDestination(AppTab.USERS, "Users", Icons.Rounded.Group, Icons.Outlined.Group, "nav_users"),
  NavDestination(AppTab.INBOUNDS, "V2Ray", Icons.Rounded.Dns, Icons.Outlined.Dns, "nav_inbounds"),
  NavDestination(AppTab.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings"),
)

class MainActivity : ComponentActivity() {
  private val viewModel: MainViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )
    setContent {
      ThreeXUiTheme {
        ThreeXUiApp(viewModel = viewModel)
      }
    }
  }
}

@Composable
private fun ThreeXUiApp(viewModel: MainViewModel) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val context = LocalContext.current

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        is UiEvent.Message -> {
          snackbarHostState.showSnackbar(event.text)
        }
        is UiEvent.CopyToClipboard -> {
          val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
          cm?.setPrimaryClip(ClipData.newPlainText(event.label, event.text))
          snackbarHostState.showSnackbar("Share link copied to clipboard")
        }
      }
    }
  }

  if (!state.isAuthenticated) {
    Scaffold(
      containerColor = MidnightBg,
      snackbarHost = {
        SnackbarHost(snackbarHostState) { data ->
          Snackbar(
            snackbarData = data,
            containerColor = CardSurfaceElevated,
            contentColor = MaterialTheme.colorScheme.onBackground,
          )
        }
      },
    ) { _ ->
      LoginScreen(
        form = state.loginForm,
        onUrlChange = viewModel::onUrlChange,
        onUsernameChange = viewModel::onUsernameChange,
        onPasswordChange = viewModel::onPasswordChange,
        onTwoFactorChange = viewModel::onTwoFactorChange,
        onRememberChange = viewModel::onRememberChange,
        onAllowSelfSignedChange = viewModel::onAllowSelfSignedChange,
        onLogin = viewModel::login,
      )
    }
    return
  }

  // Return to Home when pressing back from secondary tabs
  BackHandler(enabled = state.activeTab != AppTab.HOME) {
    viewModel.selectTab(AppTab.HOME)
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MidnightBg)) {
    val useNavRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = MidnightBg,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      snackbarHost = {
        SnackbarHost(
          hostState = snackbarHostState,
          modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
        ) { data ->
          Snackbar(
            snackbarData = data,
            containerColor = CardSurfaceElevated,
            contentColor = MaterialTheme.colorScheme.onBackground,
            actionColor = NeonEmerald,
          )
        }
      },
      bottomBar = {
        if (!useNavRail) {
          NavigationBar(
            containerColor = MidnightSurface.copy(alpha = 0.96f),
            contentColor = MaterialTheme.colorScheme.onBackground,
            windowInsets = WindowInsets.navigationBars,
          ) {
            Destinations.forEach { dest ->
              val selected = state.activeTab == dest.tab
              NavigationBarItem(
                selected = selected,
                onClick = { viewModel.selectTab(dest.tab) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.label,
                  )
                },
                label = { Text(dest.label, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                  selectedIconColor = Color.White,
                  selectedTextColor = MaterialTheme.colorScheme.onBackground,
                  indicatorColor = ElectricViolet,
                  unselectedIconColor = TextSecondary,
                  unselectedTextColor = TextSecondary,
                ),
                modifier = Modifier.testTag(dest.testTag),
              )
            }
          }
        }
      },
    ) { _ ->
      Row(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        if (useNavRail) {
          NavigationRail(
            containerColor = MidnightSurface,
            header = {
              BrandLogoImage(
                size = 44.dp,
                contentDescription = "3X-UI Admin logo",
                modifier = Modifier.padding(vertical = 12.dp),
              )
            },
            modifier = Modifier.fillMaxHeight().windowInsetsPadding(WindowInsets.navigationBars),
          ) {
            Destinations.forEach { dest ->
              val selected = state.activeTab == dest.tab
              NavigationRailItem(
                selected = selected,
                onClick = { viewModel.selectTab(dest.tab) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.label,
                  )
                },
                label = { Text(dest.label) },
                colors = NavigationRailItemDefaults.colors(
                  selectedIconColor = Color.White,
                  selectedTextColor = MaterialTheme.colorScheme.onBackground,
                  indicatorColor = ElectricViolet,
                  unselectedIconColor = TextSecondary,
                  unselectedTextColor = TextSecondary,
                ),
                modifier = Modifier.testTag(dest.testTag),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
          ActiveTabContent(state = state, viewModel = viewModel)
        }
      }
    }
  }

  // Modal Dialogs & Sheets
  if (state.showAddUserDialog) {
    AddEditUserDialog(
      inbounds = state.inbounds,
      preselectedInboundId = state.preselectedInboundIdForUser,
      editingClient = state.editingClient,
      isBusy = state.isPerformingAction,
      onDismiss = viewModel::dismissUserDialog,
      onSubmit = viewModel::submitClient,
    )
  }

  if (state.showAddInboundDialog) {
    AddV2RayInboundDialog(
      isBusy = state.isPerformingAction,
      onDismiss = viewModel::dismissAddInboundDialog,
      onSubmit = viewModel::createInbound,
    )
  }

  if (state.showLogsSheet) {
    ActivityLogsSheet(
      logs = state.logs,
      onDismiss = viewModel::dismissLogsSheet,
    )
  }

  state.shareLinkPreview?.let { preview ->
    ShareLinkDialog(
      preview = preview,
      onCopy = { link ->
        viewModel.copyShareLink(link)
        viewModel.dismissShareLinkPreview()
      },
      onDismiss = viewModel::dismissShareLinkPreview,
    )
  }
}

@Composable
private fun ActiveTabContent(state: MainUiState, viewModel: MainViewModel) {
  when (state.activeTab) {
    AppTab.HOME -> {
      HomeScreen(
        state = state,
        onRefresh = { viewModel.refreshData(silent = false) },
        onAddUser = { viewModel.openAddUserDialog() },
        onAddV2Ray = viewModel::openAddInboundDialog,
        onRestartXray = viewModel::restartXray,
        onOpenLogs = viewModel::openLogsSheet,
        onNavigateToUsers = { viewModel.selectTab(AppTab.USERS) },
        onNavigateToInbounds = { viewModel.selectTab(AppTab.INBOUNDS) },
        onClientClick = viewModel::showShareLink,
        onLogout = viewModel::logout,
      )
    }
    AppTab.USERS -> {
      UsersScreen(
        state = state,
        onSearchChange = viewModel::onUserSearchChange,
        onFilterChange = viewModel::onUserFilterChange,
        onRefresh = { viewModel.refreshData(silent = false) },
        onAddUser = { viewModel.openAddUserDialog() },
        onEditUser = viewModel::openEditUserDialog,
        onToggleUser = viewModel::toggleClientEnabled,
        onResetTraffic = viewModel::resetClientTraffic,
        onDeleteUser = viewModel::deleteClient,
        onShowShareLink = viewModel::showShareLink,
      )
    }
    AppTab.INBOUNDS -> {
      InboundsScreen(
        state = state,
        onSearchChange = viewModel::onInboundSearchChange,
        onRefresh = { viewModel.refreshData(silent = false) },
        onAddV2Ray = viewModel::openAddInboundDialog,
        onAddUserToInbound = { inboundId -> viewModel.openAddUserDialog(inboundId) },
        onToggleInbound = viewModel::toggleInboundEnabled,
        onDeleteInbound = viewModel::deleteInbound,
      )
    }
    AppTab.SETTINGS -> {
      SettingsScreen(
        state = state,
        onSetRefreshInterval = viewModel::setAutoRefreshSeconds,
        onRestartXray = viewModel::restartXray,
        onResetAllTraffics = viewModel::resetAllTraffics,
        onOpenLogs = viewModel::openLogsSheet,
        onForgetPassword = viewModel::forgetSavedCredentials,
        onLogout = viewModel::logout,
      )
    }
  }
}
