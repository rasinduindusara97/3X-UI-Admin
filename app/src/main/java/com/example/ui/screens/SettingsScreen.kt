package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.util.FormatUtils
import com.example.ui.components.BrandLogoImage
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.state.MainUiState
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElectricVioletLight
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonEmeraldContainer
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun SettingsScreen(
  state: MainUiState,
  onSetRefreshInterval: (Int) -> Unit,
  onRestartXray: () -> Unit,
  onResetAllTraffics: () -> Unit,
  onOpenLogs: () -> Unit,
  onForgetPassword: () -> Unit,
  onLogout: () -> Unit,
) {
  var confirmResetAll by remember { mutableStateOf(false) }
  var confirmRestart by remember { mutableStateOf(false) }
  val status = state.serverStatus

  LazyColumn(
    modifier = Modifier.fillMaxSize().background(MidnightBg).testTag("settings_list"),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text(
        text = "Panel Settings",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        fontWeight = FontWeight.Bold,
      )
    }

    // Connected Panel Info
    item {
      GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          BrandLogoImage(size = 52.dp, contentDescription = stringResource(R.string.cd_app_logo))
          Spacer(modifier = Modifier.width(14.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.app_name),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = state.connectedUrl,
              style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
              color = TextSecondary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            StatusPill(
              text = if (status?.isXrayRunning == true) "Xray Running" else "Connected",
              color = NeonEmerald,
              backgroundColor = NeonEmeraldContainer,
            )
          }
        }
      }
    }

    // Server Hardware Telemetry
    if (status != null) {
      item {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.Memory, contentDescription = null, tint = SkyBlue, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Server Resources", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            }
            ResourceBar("CPU Usage", "${status.cpuPercent.toInt()}%", (status.cpuPercent / 100.0).toFloat(), SkyBlue)
            ResourceBar(
              "Memory (RAM)",
              "${FormatUtils.formatBytes(status.memUsed)} / ${FormatUtils.formatBytes(status.memTotal)}",
              status.memFraction,
              ElectricVioletLight,
            )
            if (status.diskTotal > 0L) {
              ResourceBar(
                "Disk Storage",
                "${FormatUtils.formatBytes(status.diskUsed)} / ${FormatUtils.formatBytes(status.diskTotal)}",
                status.diskFraction,
                NeonEmerald,
              )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("TCP: ${status.tcpCount}  •  UDP: ${status.udpCount}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = TextSecondary)
              if (status.xrayVersion.isNotBlank()) {
                Text("Xray v${status.xrayVersion}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = TextTertiary)
              }
            }
          }
        }
      }
    }

    // Auto Refresh Interval
    item {
      GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Timer, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Auto-Refresh Interval", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
          }
          Spacer(modifier = Modifier.height(10.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0 to "Off", 10 to "10s", 15 to "15s", 30 to "30s", 60 to "60s").forEach { (sec, label) ->
              val selected = state.autoRefreshSeconds == sec
              FilterChip(
                selected = selected,
                onClick = { onSetRefreshInterval(sec) },
                label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = ElectricViolet,
                  selectedLabelColor = Color.White,
                  containerColor = CardSurfaceElevated,
                  labelColor = TextSecondary,
                ),
                border = FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = selected,
                  borderColor = CardBorder,
                  selectedBorderColor = ElectricVioletLight,
                ),
                modifier = Modifier.testTag("refresh_interval_$sec"),
              )
            }
          }
        }
      }
    }

    // Panel Controls
    item {
      GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Storage, contentDescription = null, tint = ElectricVioletLight, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Panel Controls", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
          }

          OutlinedButton(
            onClick = onOpenLogs,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_view_logs"),
          ) {
            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp), tint = SkyBlue)
            Spacer(modifier = Modifier.width(8.dp))
            Text("View Activity Logs", color = MaterialTheme.colorScheme.onBackground)
          }

          OutlinedButton(
            onClick = { confirmRestart = true },
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, AmberGlow.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_restart_xray"),
          ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp), tint = AmberGlow)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Restart Xray Core", color = AmberGlow)
          }

          OutlinedButton(
            onClick = { confirmResetAll = true },
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, CoralError.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_reset_all"),
          ) {
            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp), tint = CoralError)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Reset All Traffic Counters", color = CoralError)
          }
        }
      }
    }

    // Security & Session
    item {
      GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Security & Session", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
          }
          Text(
            text = "Session cookies remain in memory only and are wiped on disconnect. Remembered passwords are encrypted via Android Keystore.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )
          OutlinedButton(
            onClick = onForgetPassword,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_forget_password"),
          ) {
            Text("Clear Saved Password", color = TextSecondary)
          }
          Button(
            onClick = onLogout,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CoralContainer, contentColor = CoralError),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_logout_button"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.action_logout), fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }

  if (confirmRestart) {
    AlertDialog(
      onDismissRequest = { confirmRestart = false },
      containerColor = CardSurfaceElevated,
      title = { Text("Restart Xray Core?") },
      text = { Text("Active proxy connections may briefly reconnect while Xray restarts.") },
      confirmButton = {
        TextButton(onClick = { confirmRestart = false; onRestartXray() }) {
          Text("Restart", color = AmberGlow, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmRestart = false }) { Text(stringResource(R.string.action_cancel), color = TextSecondary) }
      },
    )
  }

  if (confirmResetAll) {
    AlertDialog(
      onDismissRequest = { confirmResetAll = false },
      containerColor = CardSurfaceElevated,
      title = { Text("Reset all traffic counters?") },
      text = { Text("This sets upload and download counters to zero for every inbound and client on the panel.") },
      confirmButton = {
        TextButton(onClick = { confirmResetAll = false; onResetAllTraffics() }) {
          Text("Reset All", color = CoralError, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmResetAll = false }) { Text(stringResource(R.string.action_cancel), color = TextSecondary) }
      },
    )
  }
}

@Composable
private fun ResourceBar(label: String, valueText: String, fraction: Float, color: Color) {
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
      Text(valueText, style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.onBackground)
    }
    LinearProgressIndicator(
      progress = { fraction.coerceIn(0f, 1f) },
      color = color,
      trackColor = Color(0xFF232957),
      modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
    )
  }
}
