package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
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
import com.example.data.model.InboundItem
import com.example.data.util.FormatUtils
import com.example.ui.components.GlassCard
import com.example.ui.components.ProtocolBadge
import com.example.ui.state.MainUiState
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElectricVioletLight
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun InboundsScreen(
  state: MainUiState,
  onSearchChange: (String) -> Unit,
  onRefresh: () -> Unit,
  onAddV2Ray: () -> Unit,
  onAddUserToInbound: (Int) -> Unit,
  onToggleInbound: (InboundItem, Boolean) -> Unit,
  onDeleteInbound: (InboundItem) -> Unit,
) {
  var pendingDelete by remember { mutableStateOf<InboundItem?>(null) }

  Scaffold(
    containerColor = MidnightBg,
    floatingActionButton = {
      FloatingActionButton(
        onClick = onAddV2Ray,
        containerColor = ElectricViolet,
        contentColor = Color.White,
        modifier = Modifier.padding(bottom = 76.dp).testTag("fab_add_v2ray"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.action_add_v2ray))
      }
    },
  ) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(top = innerPadding.calculateTopPadding())) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "V2Ray Inbounds",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "${state.activeInboundsCount} active • ${state.inbounds.size} total configs",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )
        }
        IconButton(onClick = onRefresh, modifier = Modifier.testTag("inbounds_refresh_button")) {
          Icon(
            Icons.Rounded.Refresh,
            contentDescription = stringResource(R.string.cd_refresh),
            tint = TextSecondary,
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      OutlinedTextField(
        value = state.inboundSearchQuery,
        onValueChange = onSearchChange,
        placeholder = { Text("Search remark, protocol, or port...", color = TextTertiary) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary) },
        trailingIcon = {
          if (state.inboundSearchQuery.isNotEmpty()) {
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
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("inbounds_search_input"),
      )

      Spacer(modifier = Modifier.height(12.dp))

      val items = state.filteredInbounds
      if (items.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.Dns, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(44.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text("No V2Ray inbounds found", style = MaterialTheme.typography.titleMedium, color = TextSecondary)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Tap + to create a VLESS, VMess, Trojan, or Shadowsocks inbound.", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize().testTag("inbounds_list"),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 140.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(items, key = { it.id }) { inbound ->
            InboundCard(
              inbound = inbound,
              onToggle = { enabled -> onToggleInbound(inbound, enabled) },
              onAddUser = { onAddUserToInbound(inbound.id) },
              onDelete = { pendingDelete = inbound },
            )
          }
        }
      }
    }
  }

  pendingDelete?.let { inbound ->
    AlertDialog(
      onDismissRequest = { pendingDelete = null },
      containerColor = CardSurfaceElevated,
      title = { Text("Delete V2Ray inbound?") },
      text = { Text("Delete '${inbound.remark}' (port ${inbound.port}) and all its ${inbound.clients.size} users?") },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteInbound(inbound)
            pendingDelete = null
          },
          modifier = Modifier.testTag("confirm_delete_inbound"),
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
}

@Composable
private fun InboundCard(
  inbound: InboundItem,
  onToggle: (Boolean) -> Unit,
  onAddUser: () -> Unit,
  onDelete: () -> Unit,
) {
  val fraction =
    if (inbound.total > 0L) (inbound.usedBytes.toFloat() / inbound.total.toFloat()).coerceIn(0f, 1f) else 0.1f

  GlassCard(
    modifier = Modifier.fillMaxWidth().testTag("inbound_card_${inbound.id}"),
    borderColor = if (inbound.enable) CardBorder else Color(0xFF2B2235),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = inbound.remark,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            ProtocolBadge(protocol = inbound.protocol)
            InfoTag(text = ":${inbound.port}")
            InfoTag(text = inbound.network.uppercase())
            if (inbound.security != "none") {
              InfoTag(text = inbound.security.uppercase(), textColor = NeonEmerald)
            }
          }
        }
        Switch(
          checked = inbound.enable,
          onCheckedChange = onToggle,
          colors = SwitchDefaults.colors(checkedTrackColor = NeonEmerald, checkedThumbColor = MidnightBg),
          modifier = Modifier.testTag("toggle_inbound_${inbound.id}"),
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
          text =
            if (inbound.total > 0L) {
              "${FormatUtils.formatBytes(inbound.usedBytes)} / ${FormatUtils.formatBytes(inbound.total)}"
            } else {
              "${FormatUtils.formatBytes(inbound.usedBytes)} used"
            },
          style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
          color = TextSecondary,
        )
        Text(
          text = "${inbound.onlineCount} online / ${inbound.clients.size} users",
          style = MaterialTheme.typography.labelSmall,
          color = if (inbound.onlineCount > 0) NeonEmerald else TextTertiary,
        )
      }
      Spacer(modifier = Modifier.height(6.dp))
      LinearProgressIndicator(
        progress = { fraction },
        color = if (inbound.enable) ElectricVioletLight else TextTertiary,
        trackColor = Color(0xFF232957),
        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
      )

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TextButton(onClick = onAddUser, modifier = Modifier.testTag("add_user_inbound_${inbound.id}")) {
          Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp), tint = SkyBlue)
          Spacer(modifier = Modifier.width(6.dp))
          Text("Add User", color = SkyBlue)
        }
        IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_inbound_${inbound.id}")) {
          Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.action_delete), tint = CoralError)
        }
      }
    }
  }
}

@Composable
private fun InfoTag(text: String, textColor: Color = TextSecondary) {
  Surface(
    shape = RoundedCornerShape(7.dp),
    color = Color(0xFF0E1128),
    border = BorderStroke(1.dp, CardBorder),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
      color = textColor,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
      maxLines = 1,
    )
  }
}
