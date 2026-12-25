package com.example.data.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.SavedConnection
import com.example.data.security.CredentialVault
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.panelDataStore: DataStore<Preferences> by preferencesDataStore(name = "threexui_prefs")

class PreferencesStore(private val context: Context) {

  private object Keys {
    val PANEL_URL = stringPreferencesKey("panel_url")
    val USERNAME = stringPreferencesKey("username")
    val ENCRYPTED_PASSWORD = stringPreferencesKey("encrypted_password")
    val REMEMBER_CREDENTIALS = booleanPreferencesKey("remember_credentials")
    val ALLOW_SELF_SIGNED = booleanPreferencesKey("allow_self_signed")
    val AUTO_REFRESH_SECONDS = intPreferencesKey("auto_refresh_seconds")
  }

  val savedConnection: Flow<SavedConnection> =
    context.panelDataStore.data.map { prefs ->
      val remember = prefs[Keys.REMEMBER_CREDENTIALS] ?: true
      val encryptedPass = prefs[Keys.ENCRYPTED_PASSWORD].orEmpty()
      SavedConnection(
        url = prefs[Keys.PANEL_URL].orEmpty(),
        username = prefs[Keys.USERNAME].orEmpty(),
        password = if (remember) CredentialVault.decrypt(encryptedPass) else "",
        rememberCredentials = remember,
        allowSelfSignedSsl = prefs[Keys.ALLOW_SELF_SIGNED] ?: false,
        autoRefreshSeconds = (prefs[Keys.AUTO_REFRESH_SECONDS] ?: 15).coerceIn(0, 120),
      )
    }

  suspend fun saveConnection(
    url: String,
    username: String,
    password: String,
    remember: Boolean,
    allowSelfSigned: Boolean,
  ) {
    val encrypted = if (remember) CredentialVault.encrypt(password) else ""
    context.panelDataStore.edit { prefs ->
      prefs[Keys.PANEL_URL] = url.trim()
      prefs[Keys.USERNAME] = username.trim()
      prefs[Keys.REMEMBER_CREDENTIALS] = remember
      prefs[Keys.ALLOW_SELF_SIGNED] = allowSelfSigned
      if (remember && encrypted.isNotEmpty()) {
        prefs[Keys.ENCRYPTED_PASSWORD] = encrypted
      } else {
        prefs.remove(Keys.ENCRYPTED_PASSWORD)
      }
    }
  }

  suspend fun updateAutoRefreshSeconds(seconds: Int) {
    context.panelDataStore.edit { prefs ->
      prefs[Keys.AUTO_REFRESH_SECONDS] = seconds.coerceIn(0, 120)
    }
  }

  suspend fun clearSavedPassword() {
    context.panelDataStore.edit { prefs ->
      prefs.remove(Keys.ENCRYPTED_PASSWORD)
    }
  }
}
