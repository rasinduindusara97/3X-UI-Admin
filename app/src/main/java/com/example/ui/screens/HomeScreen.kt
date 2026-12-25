package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.InboundClient
import com.example.data.util.FormatUtils
import com.example.ui.components.EarthHorizonBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.GlowingStatusRing
import com.example.ui.components.KpiStatCard
import com.example.ui.components.ProtocolBadge
import com.example.ui.components.QuickActionTile
import com.example.ui.components.StatusPill
import com.example.ui.components.TrafficDonutChart
import com.example.ui.components.TrafficSparkline
import com.example.ui.state.MainUiState
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElectricVioletContainer
import com.example.ui.theme.ElectricVioletLight
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonEmeraldContainer
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.PurpleGlow
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SkyBlueContainer
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun HomeScreen(
  state: MainUiState,
  onRefresh: () -> Unit,
  onAddUser: () -> Unit,
  onAddV2Ray: () -> Unit,
  onRestartXray: () -> Unit,
  onOpenLogs: () -> Unit,
  onNavigateToUsers: () -> Unit,
  onNavigateToInbounds: () -> Unit,
  onClientClick: (InboundClient) -> Unit,
  onLogout: () -> Unit,
) {
  val status = state.serverStatus
  val xrayHealthy = status?.isXrayRunning ?: state.inbounds.any { it.enable }
  val onlineList = state.allClients.filter { it.isOnline }.ifEmpty { state.allClients.take(5) }
  val previewPainterWave =
    if (LocalInspectionMode.current) painterResource(R.drawable.img_network_wave) else null

  val totalUsed = state.totalTrafficAll
  val totalQuota = state.totalQuotaAll
  val trafficFraction =
    when {
      totalQuota > 0L -> (totalUsed.toFloat() / totalQuota.toFloat()).coerceIn(0f, 1f)
      totalUsed > 0L -> {
        // Show down/up balance visually when quota is unlimited
        (state.totalTrafficDown.toFloat() / totalUsed.toFloat()).coerceIn(0.12f, 0.92f)
      }
      else -> 0f
    }
  val donutPercent =
    if (totalQuota > 0L) {
      "${((trafficFraction * 100).toInt()).coerceIn(0, 100)}%"
    } else if (totalUsed > 0L) {
      "∞"
    } else {
      "0%"
    }

  Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    EarthHorizonBanner(
      contentDescription = stringResource(R.string.cd_hero_globe),
      modifier = Modifier.fillMaxWidth().height(210.dp).align(Alignment.TopCenter),
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize().testTag("home_dashboard_list"),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Hero Greeting & Panel Status Chip
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
              text = stringResource(R.string.app_name),
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
              fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = state.connectedUrl.removePrefix("https://").removePrefix("http://"),
              style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
              color = TextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Surface(
            shape = RoundedCornerShape(24.dp),
            color = CardSurface.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.4f)),
            modifier = Modifier.testTag("refresh_chip"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(start = 12.dp, end = 2.dp),
            ) {
              Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(NeonEmerald))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (state.isRefreshing) "Sync" else "Live",
                style = MaterialTheme.typography.labelMedium,
                color = NeonEmerald,
                fontWeight = FontWeight.SemiBold,
              )
              IconButton(
                onClick = onRefresh,
                enabled = !state.isRefreshing,
                modifier = Modifier.testTag("refresh_button"),
              ) {
                if (state.isRefreshing) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = NeonEmerald,
                  )
                } else {
                  Icon(
                    Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.cd_refresh),
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }
      }

      // KPI 2x2 Grid
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            KpiStatCard(
              icon = Icons.Rounded.Group,
              iconTint = SkyBlue,
              iconBg = SkyBlueContainer,
              value = "${state.onlineUsersCount}",
              label = "Online Users",
              accentDotColor = if (state.onlineUsersCount > 0) NeonEmerald else null,
              modifier = Modifier.weight(1f).testTag("kpi_online_users"),
              onClick = onNavigateToUsers,
            )
            KpiStatCard(
              icon = Icons.Rounded.Dns,
              iconTint = NeonEmerald,
              iconBg = NeonEmeraldContainer,
              value = "${state.activeInboundsCount}/${state.inbounds.size}",
              label = "Active V2Ray",
              modifier = Modifier.weight(1f).testTag("kpi_active_inbounds"),
              onClick = onNavigateToInbounds,
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            KpiStatCard(
              icon = Icons.Rounded.SwapVert,
              iconTint = PurpleGlow,
              iconBg = PurpleContainer,
              value = FormatUtils.formatBytes(totalUsed),
              label = "Data Traffic",
              modifier = Modifier.weight(1f).testTag("kpi_total_traffic"),
            )
            KpiStatCard(
              icon = Icons.Rounded.Schedule,
              iconTint = AmberGlow,
              iconBg = AmberContainer,
              value = FormatUtils.formatUptime(status?.uptimeSeconds ?: 0L),
              label = "Server Uptime",
              modifier = Modifier.weight(1f).testTag("kpi_uptime"),
            )
          }
        }
      }

      // Central Glowing Status Card (mirrors attached reference centerpiece)
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(24.dp),
          color = CardSurface,
          border = BorderStroke(
            1.dp,
            if (xrayHealthy) NeonEmerald.copy(alpha = 0.35f) else AmberGlow.copy(alpha = 0.45f),
          ),
        ) {
          Box(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
              model = R.drawable.img_network_wave,
              contentDescription = stringResource(R.string.cd_network_wave),
              placeholder = previewPainterWave,
              error = previewPainterWave,
              contentScale = ContentScale.Crop,
              alpha = 0.36f,
              modifier = Modifier.matchParentSize(),
            )
            Column(
              modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp, horizontal = 18.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              GlowingStatusRing(isHealthy = xrayHealthy, ringSize = 114.dp)
              Spacer(modifier = Modifier.height(8.dp))
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = if (xrayHealthy) "Panel Connected" else "Xray Standby",
                  style = MaterialTheme.typography.headlineSmall,
                  color = if (xrayHealthy) NeonEmerald else AmberGlow,
                  fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                  imageVector = Icons.Rounded.Verified,
                  contentDescription = null,
                  tint = if (xrayHealthy) NeonEmerald else AmberGlow,
                  modifier = Modifier.size(20.dp),
                )
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text =
                  if (status?.xrayVersion?.isNotBlank() == true) {
                    "Xray Core v${status.xrayVersion} • ${state.allClients.size} total users"
                  } else {
                    "${state.allClients.size} users across ${state.inbounds.size} inbounds"
                  },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
              )

              Spacer(modifier = Modifier.height(14.dp))

              // Live telemetry pill
              Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF0A0D22).copy(alpha = 0.85f),
                border = BorderStroke(1.dp, CardBorder),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Memory, contentDescription = null, tint = SkyBlue, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                      text = "CPU ${status?.cpuPercent?.toInt() ?: 0}%",
                      style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                      color = MaterialTheme.colorScheme.onBackground,
                    )
                  }
                  Box(modifier = Modifier.width(1.dp).height(14.dp).background(CardBorder))
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                      text = FormatUtils.formatSpeed(state.currentSpeedBytesPerSec),
                      style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                      color = MaterialTheme.colorScheme.onBackground,
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(16.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Button(
                  onClick = onAddUser,
                  shape = RoundedCornerShape(24.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                  modifier =
                    Modifier.weight(1f)
                      .height(48.dp)
                      .background(
                        Brush.horizontalGradient(listOf(ElectricViolet, ElectricVioletLight)),
                        RoundedCornerShape(24.dp),
                      )
                      .testTag("hero_add_user_button"),
                ) {
                  Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Add User", color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                Surface(
                  shape = RoundedCornerShape(24.dp),
                  color = Color(0xFF1A2044),
                  border = BorderStroke(1.dp, CardBorder),
                  modifier = Modifier.height(48.dp).clip(RoundedCornerShape(24.dp)).clickable(onClick = onLogout).testTag("hero_disconnect_button"),
                ) {
                  Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 18.dp)) {
                    Text(
                      text = stringResource(R.string.action_logout),
                      style = MaterialTheme.typography.labelLarge,
                      color = TextSecondary,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Quick Actions Grid
      item {
        Column {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = SkyBlue, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Quick Actions",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            QuickActionTile(
              icon = Icons.Rounded.PersonAdd,
              iconColor = NeonEmerald,
              iconBg = NeonEmeraldContainer,
              label = "Add User",
              modifier = Modifier.weight(1f).testTag("quick_add_user"),
              onClick = onAddUser,
            )
            QuickActionTile(
              icon = Icons.Rounded.AddCircle,
              iconColor = SkyBlue,
              iconBg = SkyBlueContainer,
              label = "Add V2Ray",
              modifier = Modifier.weight(1f).testTag("quick_add_v2ray"),
              onClick = onAddV2Ray,
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            QuickActionTile(
              icon = Icons.Rounded.RestartAlt,
              iconColor = AmberGlow,
              iconBg = AmberContainer,
              label = "Restart Xray",
              modifier = Modifier.weight(1f).testTag("quick_restart_xray"),
              onClick = onRestartXray,
            )
            QuickActionTile(
              icon = Icons.Rounded.Description,
              iconColor = ElectricVioletLight,
              iconBg = ElectricVioletContainer,
              label = "View Logs",
              modifier = Modifier.weight(1f).testTag("quick_view_logs"),
              onClick = onOpenLogs,
            )
          }
        }
      }

      // Traffic Usage Donut + Live Sparkline
      item {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Traffic Usage",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
              )
              if (status != null && status.memTotal > 0L) {
                Text(
                  text = "RAM ${(status.memFraction * 100).toInt()}%",
                  style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                  color = SkyBlue,
                )
              }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              TrafficDonutChart(
                fraction = trafficFraction,
                centerText = donutPercent,
                size = 78.dp,
              )
              Spacer(modifier = Modifier.width(16.dp))
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text =
                    if (totalQuota > 0L) {
                      "${FormatUtils.formatBytes(totalUsed)} / ${FormatUtils.formatBytes(totalQuota)}"
                    } else {
                      "${FormatUtils.formatBytes(totalUsed)} used"
                    },
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onBackground,
                  fontWeight = FontWeight.Bold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = PurpleGlow, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                      text = FormatUtils.formatBytes(state.totalTrafficUp),
                      style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                      color = TextSecondary,
                    )
                  }
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                      text = FormatUtils.formatBytes(state.totalTrafficDown),
                      style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                      color = TextSecondary,
                    )
                  }
                }
              }
            }
            Spacer(modifier = Modifier.height(14.dp))
            TrafficSparkline(
              samples = state.trafficHistory,
              modifier = Modifier.fillMaxWidth().height(54.dp),
            )
            if (state.lastUpdatedMillis > 0L) {
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Last synced ${FormatUtils.formatTime(state.lastUpdatedMillis)}",
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
              )
            }
          }
        }
      }

      // Online Users / Recent Users Preview Header
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (state.onlineUsersCount > 0) "Online Users" else "Recent Users",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          TextButton(
            onClick = onNavigateToUsers,
            modifier = Modifier.testTag("view_all_users_button"),
          ) {
            Text("Manage all", color = ElectricVioletLight)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
              Icons.AutoMirrored.Rounded.ArrowForward,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
              tint = ElectricVioletLight,
            )
          }
        }
      }

      if (onlineList.isEmpty()) {
        item {
          GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                Icons.Rounded.Group,
                contentDescription = null,
                tint = TextTertiary,
                modifier = Modifier.size(34.dp),
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "No users found on this panel yet",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Tap Add V2Ray or Add User above to get started.",
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary,
              )
            }
          }
        }
      } else {
        items(onlineList, key = { "${it.inboundId}_${it.id}_${it.email}" }) { client ->
          GlassCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = { onClientClick(client) },
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier.size(40.dp)
                    .clip(CircleShape)
                    .background(
                      if (client.isOnline) NeonEmeraldContainer else ElectricVioletContainer
                    ),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = client.email.take(1).uppercase(),
                  style = MaterialTheme.typography.titleMedium,
                  color = if (client.isOnline) NeonEmerald else ElectricVioletLight,
                  fontWeight = FontWeight.Bold,
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = client.email,
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onBackground,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  ProtocolBadge(protocol = client.protocol)
                  Text(
                    text = FormatUtils.formatBytes(client.usedBytes),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = TextSecondary,
                  )
                }
              }
              StatusPill(
                text = if (client.isOnline) "Online" else if (client.enable) "Active" else "Off",
                color = if (client.isOnline) NeonEmerald else if (client.enable) SkyBlue else TextTertiary,
                backgroundColor =
                  if (client.isOnline) NeonEmeraldContainer else if (client.enable) SkyBlueContainer else Color(0xFF1B2040),
              )
            }
          }
        }
      }
    }
  }
}
