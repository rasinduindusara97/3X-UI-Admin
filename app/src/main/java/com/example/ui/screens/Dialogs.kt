package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.InboundClient
import com.example.data.model.InboundItem
import com.example.data.model.LogLevel
import com.example.data.model.NetworkType
import com.example.data.model.NewClientRequest
import com.example.data.model.NewInboundRequest
import com.example.data.model.PanelLogEntry
import com.example.data.model.ProtocolType
import com.example.data.model.SecurityType
import com.example.data.util.FormatUtils
import com.example.ui.components.ErrorBanner
import com.example.ui.state.ShareLinkPreview
import com.example.ui.theme.AmberGlow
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
import java.util.Locale
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditUserDialog(
  inbounds: List<InboundItem>,
  preselectedInboundId: Int?,
  editingClient: InboundClient?,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onSubmit: (NewClientRequest, Boolean) -> Unit,
) {
  val isEdit = editingClient != null
  var selectedInbound by remember {
    mutableStateOf(
      inbounds.firstOrNull { it.id == (editingClient?.inboundId ?: preselectedInboundId) }
        ?: inbounds.firstOrNull()
    )
  }
  var dropdownExpanded by remember { mutableStateOf(false) }

  var email by remember { mutableStateOf(editingClient?.email ?: "user_${Random.nextInt(100, 999)}") }
  var totalGbText by remember {
    mutableStateOf(
      if (editingClient != null && editingClient.total > 0L) {
        String.format(Locale.US, "%.1f", FormatUtils.bytesToGb(editingClient.total))
      } else {
        "0"
      }
    )
  }
  var expiryDaysText by remember {
    mutableStateOf(
      if (editingClient != null && editingClient.expiryTime > System.currentTimeMillis()) {
        (((editingClient.expiryTime - System.currentTimeMillis()) / 86_400_000L) + 1).toString()
      } else {
        "30"
      }
    )
  }
  var limitIpText by remember { mutableStateOf(editingClient?.limitIp?.toString() ?: "0") }
  var enabled by remember { mutableStateOf(editingClient?.enable ?: true) }
  var validationError by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = CardSurfaceElevated,
    title = {
      Text(
        text = if (isEdit) "Edit User" else "Add New User",
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        val fieldColors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = ElectricVioletLight,
          unfocusedBorderColor = CardBorder,
          focusedContainerColor = CardSurface,
          unfocusedContainerColor = CardSurface,
        )

        if (!isEdit && inbounds.isNotEmpty()) {
          ExposedDropdownMenuBox(
            expanded = dropdownExpanded,
            onExpandedChange = { dropdownExpanded = it },
          ) {
            OutlinedTextField(
              value = selectedInbound?.let { "${it.remark} (${it.protocol.displayName} :${it.port})" }.orEmpty(),
              onValueChange = {},
              readOnly = true,
              label = { Text("V2Ray Inbound") },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
              colors = fieldColors,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth().menuAnchor(),
            )
            ExposedDropdownMenu(
              expanded = dropdownExpanded,
              onDismissRequest = { dropdownExpanded = false },
              modifier = Modifier.background(CardSurface),
            ) {
              inbounds.forEach { inbound ->
                DropdownMenuItem(
                  text = { Text("${inbound.remark} (${inbound.protocol.displayName} :${inbound.port})") },
                  onClick = {
                    selectedInbound = inbound
                    dropdownExpanded = false
                  },
                )
              }
            }
          }
        }

        OutlinedTextField(
          value = email,
          onValueChange = { email = it; validationError = null },
          label = { Text("User Email / Name") },
          singleLine = true,
          colors = fieldColors,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("user_email_input"),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = totalGbText,
            onValueChange = { totalGbText = it },
            label = { Text("Limit GB (0=∞)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            colors = fieldColors,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).testTag("user_limit_gb_input"),
          )
          OutlinedTextField(
            value = expiryDaysText,
            onValueChange = { expiryDaysText = it },
            label = { Text("Days (0=∞)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = fieldColors,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).testTag("user_expiry_days_input"),
          )
        }

        OutlinedTextField(
          value = limitIpText,
          onValueChange = { limitIpText = it },
          label = { Text("Max IP Devices (0 = unlimited)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          colors = fieldColors,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("user_limit_ip_input"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Enable account immediately", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
          Switch(
            checked = enabled,
            onCheckedChange = { enabled = it },
            colors = SwitchDefaults.colors(checkedTrackColor = NeonEmerald, checkedThumbColor = MidnightBg),
          )
        }

        validationError?.let { ErrorBanner(it) }
      }
    },
    confirmButton = {
      Button(
        enabled = !isBusy && selectedInbound != null,
        colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet, contentColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        onClick = {
          val target = selectedInbound ?: return@Button
          if (email.trim().isEmpty()) {
            validationError = "Enter a user name or email."
            return@Button
          }
          val gb = totalGbText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
          val days = expiryDaysText.toIntOrNull()?.coerceAtLeast(0) ?: 0
          val limitIp = limitIpText.toIntOrNull()?.coerceAtLeast(0) ?: 0
          onSubmit(
            NewClientRequest(
              inboundId = target.id,
              protocol = target.protocol,
              email = email.trim(),
              totalGb = gb,
              expiryDays = days,
              limitIp = limitIp,
              enable = enabled,
              existingId = editingClient?.id,
              existingSubId = editingClient?.subId,
              flow = editingClient?.flow.orEmpty(),
              method = editingClient?.method?.ifBlank { "2022-blake3-aes-128-gcm" } ?: "2022-blake3-aes-128-gcm",
            ),
            isEdit,
          )
        },
        modifier = Modifier.testTag("submit_user_button"),
      ) {
        Text(if (isEdit) stringResource(R.string.action_save) else stringResource(R.string.action_create))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.action_cancel), color = TextSecondary)
      }
    },
  )
}

@Composable
fun AddV2RayInboundDialog(
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onSubmit: (NewInboundRequest) -> Unit,
) {
  var remark by remember { mutableStateOf("V2Ray-${Random.nextInt(10, 99)}") }
  var portText by remember { mutableStateOf(Random.nextInt(10000, 50000).toString()) }
  var protocol by remember { mutableStateOf(ProtocolType.VLESS) }
  var network by remember { mutableStateOf(NetworkType.WS) }
  var security by remember { mutableStateOf(SecurityType.NONE) }
  var wsPath by remember { mutableStateOf("/") }
  var sni by remember { mutableStateOf("") }
  var totalGbText by remember { mutableStateOf("0") }
  var expiryDaysText by remember { mutableStateOf("30") }
  var addDefaultClient by remember { mutableStateOf(true) }
  var defaultEmail by remember { mutableStateOf("client_${Random.nextInt(100, 999)}") }
  var validationError by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = CardSurfaceElevated,
    title = { Text("Add V2Ray Inbound", fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        val fieldColors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = ElectricVioletLight,
          unfocusedBorderColor = CardBorder,
          focusedContainerColor = CardSurface,
          unfocusedContainerColor = CardSurface,
        )

        OutlinedTextField(
          value = remark,
          onValueChange = { remark = it; validationError = null },
          label = { Text("Remark / Name") },
          singleLine = true,
          colors = fieldColors,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("inbound_remark_input"),
        )

        Column {
          Text("Protocol", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
          Spacer(modifier = Modifier.height(4.dp))
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            ProtocolType.entries.forEach { p ->
              FilterChip(
                selected = protocol == p,
                onClick = { protocol = p },
                label = { Text(p.displayName) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = ElectricViolet,
                  selectedLabelColor = Color.White,
                ),
              )
            }
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = portText,
            onValueChange = { portText = it; validationError = null },
            label = { Text("Port") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = fieldColors,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).testTag("inbound_port_input"),
          )
          OutlinedTextField(
            value = totalGbText,
            onValueChange = { totalGbText = it },
            label = { Text("Total GB") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            colors = fieldColors,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f),
          )
        }

        Column {
          Text("Transport", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
          Spacer(modifier = Modifier.height(4.dp))
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            NetworkType.entries.forEach { net ->
              FilterChip(
                selected = network == net,
                onClick = { network = net },
                label = { Text(net.displayName) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = ElectricViolet,
                  selectedLabelColor = Color.White,
                ),
              )
            }
          }
        }

        Column {
          Text("Security", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
          Spacer(modifier = Modifier.height(4.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SecurityType.entries.forEach { sec ->
              FilterChip(
                selected = security == sec,
                onClick = { security = sec },
                label = { Text(sec.displayName) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = NeonEmerald,
                  selectedLabelColor = MidnightBg,
                ),
              )
            }
          }
        }

        if (network == NetworkType.WS || network == NetworkType.HTTP_UPGRADE || network == NetworkType.GRPC) {
          OutlinedTextField(
            value = wsPath,
            onValueChange = { wsPath = it },
            label = { Text(if (network == NetworkType.GRPC) "gRPC Service Name" else "Path") },
            singleLine = true,
            colors = fieldColors,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          )
        }

        if (security != SecurityType.NONE || network == NetworkType.WS) {
          OutlinedTextField(
            value = sni,
            onValueChange = { sni = it },
            label = { Text(if (security == SecurityType.REALITY) "SNI (e.g. www.microsoft.com)" else "Host / SNI (Optional)") },
            singleLine = true,
            colors = fieldColors,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          )
        }

        OutlinedTextField(
          value = expiryDaysText,
          onValueChange = { expiryDaysText = it },
          label = { Text("Expiry Days (0 = unlimited)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          colors = fieldColors,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Create initial user", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
          Switch(
            checked = addDefaultClient,
            onCheckedChange = { addDefaultClient = it },
            colors = SwitchDefaults.colors(checkedTrackColor = NeonEmerald, checkedThumbColor = MidnightBg),
          )
        }

        if (addDefaultClient) {
          OutlinedTextField(
            value = defaultEmail,
            onValueChange = { defaultEmail = it },
            label = { Text("Initial User Email") },
            singleLine = true,
            colors = fieldColors,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          )
        }

        validationError?.let { ErrorBanner(it) }
      }
    },
    confirmButton = {
      Button(
        enabled = !isBusy,
        colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet, contentColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        onClick = {
          val port = portText.toIntOrNull()
          if (remark.trim().isEmpty()) {
            validationError = "Enter an inbound remark name."
            return@Button
          }
          if (port == null || port !in 1..65535) {
            validationError = "Port must be between 1 and 65535."
            return@Button
          }
          onSubmit(
            NewInboundRequest(
              remark = remark.trim(),
              protocol = protocol,
              port = port,
              network = network,
              security = security,
              totalGb = totalGbText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
              expiryDays = expiryDaysText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
              wsPath = wsPath.trim(),
              sni = sni.trim(),
              createDefaultClient = addDefaultClient,
              defaultClientEmail = defaultEmail.trim(),
            )
          )
        },
        modifier = Modifier.testTag("submit_inbound_button"),
      ) {
        Text(stringResource(R.string.action_create))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.action_cancel), color = TextSecondary)
      }
    },
  )
}

@Composable
fun ShareLinkDialog(
  preview: ShareLinkPreview,
  onCopy: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = CardSurfaceElevated,
    title = { Text(preview.title, fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Copy this V2Ray configuration URI to import into v2rayNG, Hiddify, or Shadowrocket:", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MidnightBg,
          border = BorderStroke(1.dp, CardBorder),
        ) {
          Text(
            text = preview.link,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
            color = NeonEmerald,
            modifier = Modifier.padding(12.dp),
          )
        }
      }
    },
    confirmButton = {
      Button(
        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = MidnightBg),
        onClick = { onCopy(preview.link) },
        modifier = Modifier.testTag("copy_share_link_button"),
      ) {
        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Copy Link", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Close", color = TextSecondary) }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityLogsSheet(
  logs: List<PanelLogEntry>,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = CardSurface,
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Activity Logs", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        IconButton(onClick = onDismiss) {
          Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close), tint = TextSecondary)
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
      if (logs.isEmpty()) {
        Text("No logs recorded in this session yet.", color = TextSecondary, modifier = Modifier.padding(vertical = 24.dp))
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().height(340.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(logs, key = { it.id }) { entry ->
            val color = when (entry.level) {
              LogLevel.SUCCESS -> NeonEmerald
              LogLevel.ERROR -> CoralError
              LogLevel.WARNING -> AmberGlow
              LogLevel.INFO -> SkyBlue
            }
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(10.dp),
              color = MidnightBg,
              border = BorderStroke(1.dp, CardBorder),
            ) {
              Column(modifier = Modifier.padding(10.dp)) {
                Text(
                  text = "${FormatUtils.formatTime(entry.timestampMillis)}  •  ${entry.level.name}",
                  style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                  color = color,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = entry.message,
                  style = MaterialTheme.typography.bodySmall,
                  color = TextSecondary,
                )
              }
            }
          }
        }
      }
      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}
