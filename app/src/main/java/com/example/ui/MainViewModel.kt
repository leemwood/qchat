package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.ChannelEntity
import com.example.data.ContactEntity
import com.example.data.ConversationEntity
import com.example.data.FriendGroupEntity
import com.example.data.GuildEntity
import com.example.data.MessageEntity
import com.example.data.QQRepository
import com.example.data.SessionPreferences
import com.example.data.SessionState
import com.example.qqsdk.GatewayConnectionState
import com.example.qqsdk.GatewayLogEntry
import com.example.qqsdk.HeartbeatStatus
import com.example.qqsdk.QQHeartbeatService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LoginUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = QQRepository(
        db = AppDatabase.getInstance(application),
        prefs = SessionPreferences(application)
    )

    val sessionState: StateFlow<SessionState> = repository.sessionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SessionState())

    val connectionState: StateFlow<GatewayConnectionState> = repository.connectionState
    val heartbeatStatus: StateFlow<HeartbeatStatus> = repository.heartbeatStatus
    val gatewayLogs: StateFlow<List<GatewayLogEntry>> = repository.gatewayLogs

    val conversations: StateFlow<List<ConversationEntity>> = repository.conversations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val friendGroups: StateFlow<List<FriendGroupEntity>> = repository.friendGroups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contacts: StateFlow<List<ContactEntity>> = repository.contacts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val guilds: StateFlow<List<GuildEntity>> = repository.guilds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _loginUiState = MutableStateFlow(LoginUiState())
    val loginUiState: StateFlow<LoginUiState> = _loginUiState.asStateFlow()

    fun clearLoginError() {
        _loginUiState.value = _loginUiState.value.copy(errorMessage = null)
    }

    fun loginWithAppIdAndKey(
        appId: String,
        appSecret: String,
        sandbox: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        if (appId.isBlank() || appSecret.isBlank()) {
            _loginUiState.value = LoginUiState(
                isLoading = false,
                errorMessage = "请输入完整的机器人 AppID 与 AppSecret / Key"
            )
            return
        }
        viewModelScope.launch {
            _loginUiState.value = LoginUiState(isLoading = true, errorMessage = null)
            val result = repository.loginWithAppCredentials(appId, appSecret, sandbox)
            result.onSuccess {
                _loginUiState.value = LoginUiState(isLoading = false, errorMessage = null)
                onSuccess()
            }.onFailure { e ->
                _loginUiState.value = LoginUiState(
                    isLoading = false,
                    errorMessage = "登录失败：${e.localizedMessage ?: "请检查 AppID/Key 或网络"}"
                )
            }
        }
    }

    fun enterDemoSandbox(onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _loginUiState.value = LoginUiState(isLoading = true)
            repository.enterDemoSandbox()
            _loginUiState.value = LoginUiState(isLoading = false)
            onSuccess()
        }
    }

    fun observeConversation(conversationId: String): Flow<ConversationEntity?> =
        repository.observeConversation(conversationId)

    fun observeMessages(conversationId: String): Flow<List<MessageEntity>> =
        repository.observeMessages(conversationId)

    fun observeChannelsForGuild(guildId: String): Flow<List<ChannelEntity>> =
        repository.observeChannelsForGuild(guildId)

    fun markConversationRead(conversationId: String) {
        viewModelScope.launch { repository.markConversationRead(conversationId) }
    }

    fun sendMessage(
        conversationId: String,
        text: String,
        imageUri: String? = null,
        quoteSender: String? = null,
        quoteContent: String? = null
    ) {
        viewModelScope.launch {
            repository.sendMessage(conversationId, text, imageUri, quoteSender, quoteContent)
        }
    }

    fun togglePinConversation(conversationId: String) {
        viewModelScope.launch { repository.togglePinConversation(conversationId) }
    }

    fun toggleMuteConversation(conversationId: String) {
        viewModelScope.launch { repository.toggleMuteConversation(conversationId) }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch { repository.deleteConversation(conversationId) }
    }

    fun clearConversationMessages(conversationId: String) {
        viewModelScope.launch { repository.clearConversationMessages(conversationId) }
    }

    fun deleteMessage(messageId: String) {
        viewModelScope.launch { repository.deleteMessage(messageId) }
    }

    fun recallMessage(conversationId: String, message: MessageEntity) {
        viewModelScope.launch { repository.recallMessage(conversationId, message) }
    }

    fun sendMarkdownCard(conversationId: String) {
        viewModelScope.launch { repository.sendMarkdownStatusCard(conversationId) }
    }

    fun triggerManualHeartbeat() {
        repository.triggerManualHeartbeat()
    }

    fun setKeepAliveService(enabled: Boolean) {
        viewModelScope.launch {
            repository.setKeepAliveEnabled(enabled)
            val ctx = getApplication<Application>()
            if (enabled) {
                QQHeartbeatService.start(ctx)
            } else {
                QQHeartbeatService.stop(ctx)
            }
        }
    }

    fun openC2CChat(contact: ContactEntity, onOpened: (String) -> Unit) {
        viewModelScope.launch {
            val id = repository.openOrCreateC2CChat(contact)
            onOpened(id)
        }
    }

    fun openGroupChat(groupOpenId: String, groupName: String, onOpened: (String) -> Unit) {
        viewModelScope.launch {
            val id = repository.openOrCreateGroupChat(groupOpenId, groupName)
            onOpened(id)
        }
    }

    fun openChannelChat(guild: GuildEntity, channel: ChannelEntity, onOpened: (String) -> Unit) {
        viewModelScope.launch {
            val id = repository.openOrCreateChannelChat(guild, channel)
            onOpened(id)
        }
    }

    fun toggleGroupExpanded(group: FriendGroupEntity) {
        viewModelScope.launch { repository.toggleGroupExpanded(group) }
    }

    fun addFriend(
        openId: String,
        nickname: String,
        remark: String,
        groupId: String,
        isBot: Boolean = false
    ) {
        viewModelScope.launch {
            repository.addFriend(openId, nickname, remark, groupId, isBot)
        }
    }

    fun updateFriend(
        contact: ContactEntity,
        newRemark: String,
        newGroupId: String,
        specialCare: Boolean
    ) {
        viewModelScope.launch {
            repository.updateFriendRemarkAndGroup(contact, newRemark, newGroupId, specialCare)
        }
    }

    fun deleteFriend(openId: String) {
        viewModelScope.launch { repository.deleteFriend(openId) }
    }

    fun syncGuilds() {
        viewModelScope.launch { repository.syncGuildsAndChannels() }
    }

    fun updateOnlineStatus(status: String) {
        viewModelScope.launch { repository.updateOnlineStatus(status) }
    }

    fun updateBio(bio: String) {
        viewModelScope.launch { repository.updateBio(bio) }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { repository.setDarkTheme(enabled) }
    }

    fun logout(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            QQHeartbeatService.stop(getApplication())
            repository.logout()
            onDone()
        }
    }
}
