package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.InboundClient
import com.example.data.util.FormatUtils
import com.example.ui.components.GlassCard
import com.example.ui.components.ProtocolBadge
import com.example.ui.components.StatusPill
import com.example.ui.state.MainUiState
import com.example.ui.state.UserFilter
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElectricVioletContainer
import com.example.ui.theme.ElectricVioletLight
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonEmeraldContainer
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SkyBlueContainer
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun UsersScreen(
  state: MainUiState,
  onSearchChange: (String) -> Unit,
  onFilterChange: (UserFilter) -> Unit,
  onRefresh: () -> Unit,
  onAddUser: () -> Unit,
  onEditUser: (InboundClient) -> Unit,
  onToggleUser: (InboundClient, Boolean) -> Unit,
  onResetTraffic: (InboundClient) -> Unit,
  onDeleteUser: (InboundClient) -> Unit,
  onShowShareLink: (InboundClient) -> Unit,
) {
  var pendingDelete by remember { mutableStateOf<InboundClient?>(null) }
  var pendingReset by remember { mutableStateOf<InboundClient?>(null) }

  Scaffold(
    containerColor = MidnightBg,
    floatingActionButton = {
      FloatingActionButton(
        onClick = onAddUser,
        containerColor = ElectricViolet,
        contentColor = Color.White,
        modifier = Modifier.padding(bottom = 76.dp).testTag("fab_add_user"),
      ) {
        Icon(Icons.Rounded.PersonAdd, contentDescription = stringResource(R.string.action_add_user))
      }
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier.fillMaxSize().padding(top = innerPadding.calculateTopPadding()),
    ) {
      // Top Header
      Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "User Management",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "${state.onlineUsersCount} online • ${state.allClients.size} total users",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )
        }
        IconButton(onClick = onRefresh, modifier = Modifier.testTag("users_refresh_button")) {
          Icon(
            Icons.Rounded.Refresh,
            contentDescription = stringResource(R.string.cd_refresh),
            tint = TextSecondary,
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Search Input
      OutlinedTextField(
        value = state.userSearchQuery,
        onValueChange = onSearchChange,
        placeholder = { Text("Search user, inbound, or protocol...", color = TextTertiary) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary) },
        trailingIcon = {
          if (state.userSearchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchChange("") }) {
              Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = TextSecondary)
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = ElectricVioletLight,
          unfocusedBorderColor = CardBorder,
          focusedContainerColor = CardSurface,
          unfocusedContainerColor = CardSurface,
        ),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("users_search_input"),
      )

      // Filter Chips
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        UserFilter.entries.forEach { filter ->
          val selected = state.userFilter == filter
          FilterChip(
            selected = selected,
            onClick = { onFilterChange(filter) },
            label = { Text(filter.label) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = ElectricViolet,
              selectedLabelColor = Color.White,
              containerColor = CardSurface,
              labelColor = TextSecondary,
            ),
            border = FilterChipDefaults.filterChipBorder(
              enabled = true,
              selected = selected,
              borderColor = CardBorder,
              selectedBorderColor = ElectricVioletLight,
            ),
            modifier = Modifier.testTag("filter_${filter.name.lowercase()}"),
          )
        }
      }

      val clients = state.filteredClients
      if (clients.isEmpty()) {
        Box(
          modifier = Modifier.fillMaxSize().padding(32.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.Group, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(44.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = if (state.allClients.isEmpty()) "No users created yet" else "No matching users",
              style = MaterialTheme.typography.titleMedium,
              color = TextSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Tap the + button to add a new client to an inbound.",
              style = MaterialTheme.typography.bodySmall,
              color = TextTertiary,
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize().testTag("users_list"),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 140.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(clients, key = { "${it.inboundId}_${it.id}_${it.email}" }) { client ->
            UserCard(
              client = client,
              onToggle = { enabled -> onToggleUser(client, enabled) },
              onShareLink = { onShowShareLink(client) },
              onEdit = { onEditUser(client) },
              onReset = { pendingReset = client },
              onDelete = { pendingDelete = client },
            )
          }
        }
      }
    }
  }

  pendingDelete?.let { client ->
    AlertDialog(
      onDismissRequest = { pendingDelete = null },
      containerColor = CardSurfaceElevated,
      title = { Text("Delete user?") },
      text = { Text("Remove '${client.email}' from '${client.inboundRemark}'? This cannot be undone.") },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteUser(client)
            pendingDelete = null
          },
          modifier = Modifier.testTag("confirm_delete_user"),
        ) {
          Text(stringResource(R.string.action_delete), color = CoralError, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDelete = null }) {
          Text(stringResource(R.string.action_cancel), color = TextSecondary)
        }
      },
    )
  }

  pendingReset?.let { client ->
    AlertDialog(
      onDismissRequest = { pendingReset = null },
      containerColor = CardSurfaceElevated,
      title = { Text("Reset user traffic?") },
      text = { Text("Clear upload and download counters for '${client.email}'?") },
      confirmButton = {
        TextButton(
          onClick = {
            onResetTraffic(client)
            pendingReset = null
          },
          modifier = Modifier.testTag("confirm_reset_user"),
        ) {
          Text(stringResource(R.string.action_reset_traffic), color = SkyBlue, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingReset = null }) {
          Text(stringResource(R.string.action_cancel), color = TextSecondary)
        }
      },
    )
  }
}

@Composable
private fun UserCard(
  client: InboundClient,
  onToggle: (Boolean) -> Unit,
  onShareLink: () -> Unit,
  onEdit: () -> Unit,
  onReset: () -> Unit,
  onDelete: () -> Unit,
) {
  val (statusText, statusColor, statusBg) =
    when {
      client.isOnline -> Triple("Online", NeonEmerald, NeonEmeraldContainer)
      !client.enable -> Triple("Disabled", TextTertiary, Color(0xFF1F2442))
      client.isExpired -> Triple("Expired", CoralError, CoralContainer)
      client.isExhausted -> Triple("Exhausted", CoralError, CoralContainer)
      else -> Triple("Active", SkyBlue, SkyBlueContainer)
    }

  GlassCard(
    modifier = Modifier.fillMaxWidth().testTag("user_card_${client.email}"),
    borderColor = if (client.isOnline) NeonEmerald.copy(alpha = 0.45f) else CardBorder,
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(42.dp)
              .clip(CircleShape)
              .background(if (client.isOnline) NeonEmeraldContainer else ElectricVioletContainer),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = client.email.take(1).uppercase(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (client.isOnline) NeonEmerald else ElectricVioletLight,
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = client.email,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onBackground,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            StatusPill(text = statusText, color = statusColor, backgroundColor = statusBg)
          }
          Spacer(modifier = Modifier.height(4.dp))
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ProtocolBadge(protocol = client.protocol)
            Text(
              text = "${client.inboundRemark} • :${client.port}",
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Switch(
          checked = client.enable,
          onCheckedChange = onToggle,
          colors = SwitchDefaults.colors(
            checkedTrackColor = NeonEmerald,
            checkedThumbColor = MidnightBg,
          ),
          modifier = Modifier.testTag("toggle_user_${client.email}"),
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Usage bar & expiry
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text =
            if (client.total > 0) {
              "${FormatUtils.formatBytes(client.usedBytes)} / ${FormatUtils.formatBytes(client.total)}"
            } else {
              "${FormatUtils.formatBytes(client.usedBytes)} / Unlimited"
            },
          style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
          color = TextSecondary,
        )
        Text(
          text = FormatUtils.formatExpiry(client.expiryTime),
          style = MaterialTheme.typography.labelSmall,
          color = if (client.isExpired) CoralError else TextTertiary,
        )
      }
      Spacer(modifier = Modifier.height(6.dp))
      LinearProgressIndicator(
        progress = { if (client.total > 0) client.usageFraction else 0.08f },
        color = if (client.isExhausted || client.isExpired) CoralError else if (client.isOnline) NeonEmerald else ElectricVioletLight,
        trackColor = Color(0xFF232957),
        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
      )

      Spacer(modifier = Modifier.height(8.dp))

      // Action buttons (all unsized IconButtons = 48.dp+ touch target!)
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0E1128),
        border = BorderStroke(1.dp, CardBorder.copy(alpha = 0.6f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(onClick = onShareLink, modifier = Modifier.testTag("share_user_${client.email}")) {
            Icon(Icons.Rounded.Link, contentDescription = stringResource(R.string.action_copy_link), tint = NeonEmerald, modifier = Modifier.size(20.dp))
          }
          IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_user_${client.email}")) {
            Icon(Icons.Rounded.Edit, contentDescription = "Edit user", tint = SkyBlue, modifier = Modifier.size(20.dp))
          }
          IconButton(onClick = onReset, modifier = Modifier.testTag("reset_user_${client.email}")) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = stringResource(R.string.action_reset_traffic), tint = ElectricVioletLight, modifier = Modifier.size(20.dp))
          }
          IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_user_${client.email}")) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.action_delete), tint = CoralError, modifier = Modifier.size(20.dp))
          }
        }
      }
    }
  }
}
