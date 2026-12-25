package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.BrandLogoImage
import com.example.ui.components.EarthHorizonBanner
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.WarningBanner
import com.example.ui.state.LoginFormState
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElectricVioletLight
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun LoginScreen(
  form: LoginFormState,
  onUrlChange: (String) -> Unit,
  onUsernameChange: (String) -> Unit,
  onPasswordChange: (String) -> Unit,
  onTwoFactorChange: (String) -> Unit,
  onRememberChange: (Boolean) -> Unit,
  onAllowSelfSignedChange: (Boolean) -> Unit,
  onLogin: () -> Unit,
) {
  var passwordVisible by rememberSaveable { mutableStateOf(false) }
  var showAdvanced by rememberSaveable { mutableStateOf(false) }
  val isPlainHttp = form.url.trim().startsWith("http://", ignoreCase = true)

  Box(modifier = Modifier.fillMaxSize().background(MidnightBg)) {
    // Top Earth Horizon decorative backdrop
    EarthHorizonBanner(
      contentDescription = stringResource(R.string.cd_hero_globe),
      modifier = Modifier.fillMaxWidth().height(270.dp).align(Alignment.TopCenter),
    )

    Column(
      modifier =
        Modifier.fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
          .imePadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Spacer(modifier = Modifier.height(16.dp))
      BrandLogoImage(
        size = 78.dp,
        contentDescription = stringResource(R.string.cd_app_logo),
      )
      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = stringResource(R.string.app_name),
        style = MaterialTheme.typography.displaySmall,
        color = MaterialTheme.colorScheme.onBackground,
        fontWeight = FontWeight.Bold,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = stringResource(R.string.login_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )

      Spacer(modifier = Modifier.height(28.dp))

      GlassCard(
        modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
        borderColor = ElectricViolet.copy(alpha = 0.45f),
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Text(
            text = stringResource(R.string.login_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Spacer(modifier = Modifier.height(18.dp))

          val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ElectricVioletLight,
            unfocusedBorderColor = CardBorder,
            focusedContainerColor = CardSurfaceElevated.copy(alpha = 0.65f),
            unfocusedContainerColor = CardSurfaceElevated.copy(alpha = 0.45f),
            focusedTextColor = MaterialTheme.colorScheme.onBackground,
            unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
            cursorColor = NeonEmerald,
          )

          OutlinedTextField(
            value = form.url,
            onValueChange = onUrlChange,
            label = { Text(stringResource(R.string.label_panel_url)) },
            placeholder = {
              Text(
                stringResource(R.string.hint_panel_url),
                color = TextTertiary,
                fontFamily = MonoFontFamily,
              )
            },
            leadingIcon = {
              Icon(Icons.Rounded.Dns, contentDescription = null, tint = ElectricVioletLight)
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth().testTag("panel_url_input"),
          )

          AnimatedVisibility(visible = isPlainHttp) {
            WarningBanner(
              text = stringResource(R.string.http_warning),
              modifier = Modifier.padding(top = 10.dp),
            )
          }

          Spacer(modifier = Modifier.height(14.dp))

          OutlinedTextField(
            value = form.username,
            onValueChange = onUsernameChange,
            label = { Text(stringResource(R.string.label_username)) },
            leadingIcon = {
              Icon(Icons.Rounded.Person, contentDescription = null, tint = ElectricVioletLight)
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth().testTag("username_input"),
          )

          Spacer(modifier = Modifier.height(14.dp))

          OutlinedTextField(
            value = form.password,
            onValueChange = onPasswordChange,
            label = { Text(stringResource(R.string.label_password)) },
            leadingIcon = {
              Icon(Icons.Rounded.Lock, contentDescription = null, tint = ElectricVioletLight)
            },
            trailingIcon = {
              IconButton(
                onClick = { passwordVisible = !passwordVisible },
                modifier = Modifier.testTag("toggle_password_visibility"),
              ) {
                Icon(
                  imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                  contentDescription = stringResource(R.string.cd_toggle_password),
                  tint = TextSecondary,
                )
              }
            },
            singleLine = true,
            visualTransformation =
              if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onLogin() }),
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth().testTag("password_input"),
          )

          Spacer(modifier = Modifier.height(8.dp))

          TextButton(
            onClick = { showAdvanced = !showAdvanced },
            modifier = Modifier.align(Alignment.End).testTag("toggle_advanced_login"),
          ) {
            Icon(
              Icons.Rounded.Security,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
              tint = ElectricVioletLight,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (showAdvanced) "Hide 2FA & SSL options" else "2FA / Self-signed SSL",
              color = ElectricVioletLight,
            )
          }

          AnimatedVisibility(visible = showAdvanced) {
            Column {
              OutlinedTextField(
                value = form.twoFactorCode,
                onValueChange = onTwoFactorChange,
                label = { Text(stringResource(R.string.label_two_factor)) },
                leadingIcon = {
                  Icon(Icons.Rounded.Key, contentDescription = null, tint = ElectricVioletLight)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("two_factor_input"),
              )
              Spacer(modifier = Modifier.height(10.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = stringResource(R.string.label_allow_self_signed),
                  style = MaterialTheme.typography.bodySmall,
                  color = TextSecondary,
                  modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Switch(
                  checked = form.allowSelfSignedSsl,
                  onCheckedChange = onAllowSelfSignedChange,
                  colors = SwitchDefaults.colors(checkedTrackColor = ElectricViolet),
                  modifier = Modifier.testTag("self_signed_switch"),
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.label_remember_session),
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
              modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            Switch(
              checked = form.rememberCredentials,
              onCheckedChange = onRememberChange,
              colors = SwitchDefaults.colors(checkedTrackColor = NeonEmerald, checkedThumbColor = MidnightBg),
              modifier = Modifier.testTag("remember_credentials_switch"),
            )
          }

          AnimatedVisibility(visible = form.errorMessage != null) {
            ErrorBanner(
              text = form.errorMessage.orEmpty(),
              modifier = Modifier.padding(top = 12.dp),
            )
          }

          Spacer(modifier = Modifier.height(18.dp))

          Button(
            onClick = onLogin,
            enabled = !form.isLoading,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            modifier =
              Modifier.fillMaxWidth()
                .height(54.dp)
                .background(
                  brush = Brush.horizontalGradient(listOf(ElectricViolet, ElectricVioletLight)),
                  shape = RoundedCornerShape(16.dp),
                )
                .testTag("login_button"),
          ) {
            if (form.isLoading) {
              CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.5.dp,
                color = Color.White,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = stringResource(R.string.status_connecting),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
              )
            } else {
              Text(
                text = stringResource(R.string.action_sign_in),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))
      Text(
        text = "Supports MHSanaei 3x-ui panels • Credentials encrypted with Android Keystore",
        style = MaterialTheme.typography.labelSmall,
        color = TextTertiary,
      )
    }
  }
}
