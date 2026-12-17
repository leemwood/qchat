package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "qchat_session")

data class SessionState(
    val isLoggedIn: Boolean = false,
    val isDemoMode: Boolean = false,
    val appId: String = "",
    val appSecret: String = "",
    val useSandbox: Boolean = false,
    val botId: String = "",
    val botName: String = "QQBot 助手",
    val botAvatar: String? = null,
    val onlineStatus: String = "在线",
    val userBio: String = "QQ Bot API v2 · 随时响应每一条消息",
    val darkTheme: Boolean = false,
    val keepAliveEnabled: Boolean = false
)

class SessionPreferences(private val context: Context) {

    private object Keys {
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val IS_DEMO_MODE = booleanPreferencesKey("is_demo_mode")
        val APP_ID = stringPreferencesKey("app_id")
        val APP_SECRET = stringPreferencesKey("app_secret")
        val USE_SANDBOX = booleanPreferencesKey("use_sandbox")
        val BOT_ID = stringPreferencesKey("bot_id")
        val BOT_NAME = stringPreferencesKey("bot_name")
        val BOT_AVATAR = stringPreferencesKey("bot_avatar")
        val ONLINE_STATUS = stringPreferencesKey("online_status")
        val USER_BIO = stringPreferencesKey("user_bio")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val KEEP_ALIVE_ENABLED = booleanPreferencesKey("keep_alive_enabled")
    }

    val sessionFlow: Flow<SessionState> = context.dataStore.data.map { prefs ->
        SessionState(
            isLoggedIn = prefs[Keys.IS_LOGGED_IN] ?: false,
            isDemoMode = prefs[Keys.IS_DEMO_MODE] ?: false,
            appId = prefs[Keys.APP_ID] ?: "",
            appSecret = prefs[Keys.APP_SECRET] ?: "",
            useSandbox = prefs[Keys.USE_SANDBOX] ?: false,
            botId = prefs[Keys.BOT_ID] ?: "",
            botName = prefs[Keys.BOT_NAME] ?: "QQBot 助手",
            botAvatar = prefs[Keys.BOT_AVATAR],
            onlineStatus = prefs[Keys.ONLINE_STATUS] ?: "在线",
            userBio = prefs[Keys.USER_BIO] ?: "QQ Bot API v2 · 随时响应每一条消息",
            darkTheme = prefs[Keys.DARK_THEME] ?: false,
            keepAliveEnabled = prefs[Keys.KEEP_ALIVE_ENABLED] ?: false
        )
    }

    suspend fun saveLoginSession(
        appId: String,
        appSecret: String,
        useSandbox: Boolean,
        isDemoMode: Boolean,
        botId: String,
        botName: String,
        botAvatar: String?
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_LOGGED_IN] = true
            prefs[Keys.IS_DEMO_MODE] = isDemoMode
            prefs[Keys.APP_ID] = appId
            prefs[Keys.APP_SECRET] = appSecret
            prefs[Keys.USE_SANDBOX] = useSandbox
            prefs[Keys.BOT_ID] = botId
            prefs[Keys.BOT_NAME] = botName
            if (botAvatar != null) prefs[Keys.BOT_AVATAR] = botAvatar else prefs.remove(Keys.BOT_AVATAR)
        }
    }

    suspend fun updateOnlineStatus(status: String) {
        context.dataStore.edit { it[Keys.ONLINE_STATUS] = status }
    }

    suspend fun updateBio(bio: String) {
        context.dataStore.edit { it[Keys.USER_BIO] = bio }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setKeepAliveEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_ALIVE_ENABLED] = enabled }
    }

    suspend fun clearSessionKeepCredentials() {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_LOGGED_IN] = false
            prefs[Keys.IS_DEMO_MODE] = false
            prefs[Keys.KEEP_ALIVE_ENABLED] = false
        }
    }
}
