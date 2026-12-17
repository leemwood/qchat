package com.example.data

import com.example.qqsdk.GatewayConnectionState
import com.example.qqsdk.GatewayLogEntry
import com.example.qqsdk.HeartbeatStatus
import com.example.qqsdk.KeyboardActionPermissionDto
import com.example.qqsdk.KeyboardButtonActionDto
import com.example.qqsdk.KeyboardButtonDto
import com.example.qqsdk.KeyboardButtonRenderDto
import com.example.qqsdk.KeyboardContentDto
import com.example.qqsdk.KeyboardPayloadDto
import com.example.qqsdk.KeyboardRowDto
import com.example.qqsdk.QQBotSdkClient
import com.example.qqsdk.QQGatewayEvent
import com.example.qqsdk.QQSdkProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.abs

class QQRepository(
    private val db: AppDatabase,
    private val prefs: SessionPreferences,
    private val sdkClient: QQBotSdkClient = QQSdkProvider.client
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val conversationDao = db.conversationDao()
    private val messageDao = db.messageDao()
    private val contactDao = db.contactDao()
    private val guildDao = db.guildDao()

    val sessionFlow: Flow<SessionState> = prefs.sessionFlow
    val connectionState: StateFlow<GatewayConnectionState> = sdkClient.connectionState
    val heartbeatStatus: StateFlow<HeartbeatStatus> = sdkClient.heartbeatStatus
    val gatewayLogs: StateFlow<List<GatewayLogEntry>> = sdkClient.logs

    val conversations: Flow<List<ConversationEntity>> = conversationDao.observeAll()
    val friendGroups: Flow<List<FriendGroupEntity>> = contactDao.observeGroups()
    val contacts: Flow<List<ContactEntity>> = contactDao.observeContacts()
    val guilds: Flow<List<GuildEntity>> = guildDao.observeGuilds()

    init {
        observeGatewayEvents()
        scope.launch {
            val session = prefs.sessionFlow.first()
            if (session.isLoggedIn) {
                if (session.isDemoMode) {
                    sdkClient.setDemoModeState()
                } else if (session.appId.isNotBlank() && session.appSecret.isNotBlank()) {
                    sdkClient.authenticateAndConnect(
                        appId = session.appId,
                        appSecret = session.appSecret,
                        sandbox = session.useSandbox
                    ).onSuccess {
                        syncGuildsAndChannels()
                    }
                }
            }
        }
    }

    fun observeConversation(conversationId: String): Flow<ConversationEntity?> =
        conversationDao.observeById(conversationId)

    fun observeMessages(conversationId: String): Flow<List<MessageEntity>> =
        messageDao.observeForConversation(conversationId)

    fun observeChannelsForGuild(guildId: String): Flow<List<ChannelEntity>> =
        guildDao.observeChannelsForGuild(guildId)

    private fun observeGatewayEvents() {
        scope.launch {
            sdkClient.events.collect { event ->
                when (event) {
                    is QQGatewayEvent.Ready -> {
                        syncGuildsAndChannels()
                    }
                    is QQGatewayEvent.C2CMessage -> {
                        val convId = "c2c_${event.userOpenId}"
                        val existing = conversationDao.getById(convId)
                        val title = existing?.title ?: "QQ用户 ${event.userOpenId.take(6)}"
                        conversationDao.upsert(
                            ConversationEntity(
                                id = convId,
                                type = "C2C",
                                targetId = event.userOpenId,
                                title = title,
                                subtitle = "QQ单聊 (C2C)",
                                avatarSeed = abs(event.userOpenId.hashCode()),
                                lastMessage = event.content,
                                lastTimestamp = System.currentTimeMillis(),
                                unreadCount = (existing?.unreadCount ?: 0) + 1,
                                isPinned = existing?.isPinned ?: false,
                                isMuted = existing?.isMuted ?: false,
                                lastIncomingMsgId = event.msgId
                            )
                        )
                        messageDao.upsert(
                            MessageEntity(
                                id = event.msgId.ifBlank { UUID.randomUUID().toString() },
                                conversationId = convId,
                                senderId = event.userOpenId,
                                senderName = title,
                                isFromSelf = false,
                                content = event.content,
                                timestamp = System.currentTimeMillis(),
                                serverMsgId = event.msgId
                            )
                        )
                    }
                    is QQGatewayEvent.GroupAtMessage -> {
                        val convId = "group_${event.groupOpenId}"
                        val existing = conversationDao.getById(convId)
                        val title = existing?.title ?: "QQ群 ${event.groupOpenId.take(6)}"
                        val senderName = "群成员 ${event.authorOpenId.take(5)}"
                        conversationDao.upsert(
                            ConversationEntity(
                                id = convId,
                                type = "GROUP",
                                targetId = event.groupOpenId,
                                title = title,
                                subtitle = "QQ群聊",
                                avatarSeed = abs(event.groupOpenId.hashCode()),
                                lastMessage = "$senderName: ${event.content}",
                                lastTimestamp = System.currentTimeMillis(),
                                unreadCount = (existing?.unreadCount ?: 0) + 1,
                                isPinned = existing?.isPinned ?: false,
                                isMuted = existing?.isMuted ?: false,
                                lastIncomingMsgId = event.msgId,
                                memberCount = existing?.memberCount ?: 32
                            )
                        )
                        messageDao.upsert(
                            MessageEntity(
                                id = event.msgId.ifBlank { UUID.randomUUID().toString() },
                                conversationId = convId,
                                senderId = event.authorOpenId,
                                senderName = senderName,
                                isFromSelf = false,
                                content = event.content,
                                timestamp = System.currentTimeMillis(),
                                serverMsgId = event.msgId
                            )
                        )
                    }
                    is QQGatewayEvent.ChannelMessage -> {
                        val convId = "channel_${event.channelId}"
                        val existing = conversationDao.getById(convId)
                        val title = existing?.title ?: "# 子频道 ${event.channelId.take(5)}"
                        conversationDao.upsert(
                            ConversationEntity(
                                id = convId,
                                type = "CHANNEL",
                                targetId = event.channelId,
                                title = title,
                                subtitle = "QQ频道",
                                avatarSeed = abs(event.channelId.hashCode()),
                                lastMessage = "${event.authorName}: ${event.content}",
                                lastTimestamp = System.currentTimeMillis(),
                                unreadCount = (existing?.unreadCount ?: 0) + 1,
                                isPinned = existing?.isPinned ?: false,
                                isMuted = existing?.isMuted ?: false,
                                lastIncomingMsgId = event.msgId
                            )
                        )
                        messageDao.upsert(
                            MessageEntity(
                                id = event.msgId.ifBlank { UUID.randomUUID().toString() },
                                conversationId = convId,
                                senderId = event.authorId,
                                senderName = event.authorName,
                                isFromSelf = false,
                                content = event.content,
                                timestamp = System.currentTimeMillis(),
                                serverMsgId = event.msgId
                            )
                        )
                    }
                    is QQGatewayEvent.DirectMessage -> {
                        val convId = "dm_${event.guildId}"
                        val existing = conversationDao.getById(convId)
                        conversationDao.upsert(
                            ConversationEntity(
                                id = convId,
                                type = "DM",
                                targetId = event.guildId,
                                title = event.authorName,
                                subtitle = "频道私信",
                                avatarSeed = abs(event.guildId.hashCode()),
                                lastMessage = event.content,
                                lastTimestamp = System.currentTimeMillis(),
                                unreadCount = (existing?.unreadCount ?: 0) + 1,
                                lastIncomingMsgId = event.msgId
                            )
                        )
                        messageDao.upsert(
                            MessageEntity(
                                id = event.msgId.ifBlank { UUID.randomUUID().toString() },
                                conversationId = convId,
                                senderId = event.authorId,
                                senderName = event.authorName,
                                isFromSelf = false,
                                content = event.content,
                                timestamp = System.currentTimeMillis(),
                                serverMsgId = event.msgId
                            )
                        )
                    }
                    is QQGatewayEvent.FriendAdded -> {
                        contactDao.upsertContact(
                            ContactEntity(
                                openId = event.userOpenId,
                                nickname = "新QQ好友 ${event.userOpenId.take(6)}",
                                groupId = "grp_friends",
                                isOnline = true,
                                statusLabel = "刚刚添加",
                                avatarSeed = abs(event.userOpenId.hashCode())
                            )
                        )
                    }
                    is QQGatewayEvent.FriendDeleted -> {
                        contactDao.deleteContact(event.userOpenId)
                    }
                    is QQGatewayEvent.GroupAdded -> {
                        val convId = "group_${event.groupOpenId}"
                        if (conversationDao.getById(convId) == null) {
                            conversationDao.upsert(
                                ConversationEntity(
                                    id = convId,
                                    type = "GROUP",
                                    targetId = event.groupOpenId,
                                    title = "新加入群聊 ${event.groupOpenId.take(6)}",
                                    subtitle = "QQ群聊",
                                    avatarSeed = abs(event.groupOpenId.hashCode()),
                                    lastMessage = "机器人已入群，发送 @机器人 开始互动",
                                    lastTimestamp = System.currentTimeMillis(),
                                    unreadCount = 1,
                                    memberCount = 16
                                )
                            )
                        }
                    }
                    is QQGatewayEvent.GroupRemoved -> {
                        conversationDao.deleteById("group_${event.groupOpenId}")
                    }
                    is QQGatewayEvent.HeartbeatAck,
                    is QQGatewayEvent.InteractionCreated -> Unit
                }
            }
        }
    }

    suspend fun loginWithAppCredentials(
        appId: String,
        appSecret: String,
        sandbox: Boolean
    ): Result<Unit> {
        val result = sdkClient.authenticateAndConnect(appId, appSecret, sandbox)
        return result.map { botUser ->
            prefs.saveLoginSession(
                appId = appId.trim(),
                appSecret = appSecret.trim(),
                useSandbox = sandbox,
                isDemoMode = false,
                botId = botUser.id,
                botName = botUser.username.ifBlank { "QQBot ${appId.takeLast(4)}" },
                botAvatar = botUser.avatar
            )
            ensureDefaultFriendGroups()
            syncGuildsAndChannels()
        }
    }

    suspend fun enterDemoSandbox(customLabel: String = "QChat 沙盒机器人") {
        sdkClient.setDemoModeState()
        prefs.saveLoginSession(
            appId = "102099881",
            appSecret = "demo-sandbox-session",
            useSandbox = true,
            isDemoMode = true,
            botId = "bot_102099881",
            botName = customLabel,
            botAvatar = null
        )
        seedDemoDataIfEmpty()
    }

    suspend fun syncGuildsAndChannels() {
        val session = prefs.sessionFlow.first()
        if (session.isDemoMode) return

        sdkClient.fetchGuilds().onSuccess { guildDtos ->
            val entities = guildDtos.map { g ->
                GuildEntity(
                    id = g.id,
                    name = g.name,
                    iconUrl = g.icon,
                    memberCount = g.memberCount ?: 0,
                    description = g.description ?: "QQ官方频道",
                    isOwner = g.owner == true
                )
            }
            guildDao.upsertGuilds(entities)
            guildDtos.forEach { g ->
                sdkClient.fetchChannels(g.id).onSuccess { chDtos ->
                    guildDao.upsertChannels(
                        chDtos.map { ch ->
                            ChannelEntity(
                                id = ch.id,
                                guildId = g.id,
                                name = ch.name,
                                type = ch.type,
                                position = ch.position
                            )
                        }
                    )
                }
            }
        }
    }

    suspend fun sendMessage(
        conversationId: String,
        text: String,
        imageUri: String? = null,
        quoteSender: String? = null,
        quoteContent: String? = null
    ) {
        val conv = conversationDao.getById(conversationId) ?: return
        val session = prefs.sessionFlow.first()
        val now = System.currentTimeMillis()
        val msgId = UUID.randomUUID().toString()
        val trimmed = text.ifBlank { if (imageUri != null) "[图片]" else "" }
        if (trimmed.isBlank()) return

        val pendingMsg = MessageEntity(
            id = msgId,
            conversationId = conversationId,
            senderId = session.botId.ifBlank { "self" },
            senderName = session.botName,
            senderRole = "BOT",
            isFromSelf = true,
            content = trimmed,
            imageUri = imageUri,
            quoteSender = quoteSender,
            quoteContent = quoteContent,
            timestamp = now,
            status = "SENDING"
        )
        messageDao.upsert(pendingMsg)
        conversationDao.upsert(
            conv.copy(
                lastMessage = trimmed,
                lastTimestamp = now,
                unreadCount = 0
            )
        )

        if (session.isDemoMode) {
            delay(220)
            messageDao.upsert(pendingMsg.copy(status = "SENT"))
            triggerDemoReplyIfAppropriate(conv, trimmed)
            return
        }

        val apiResult = when (conv.type) {
            "C2C" -> sdkClient.sendC2CMessage(
                openId = conv.targetId,
                content = trimmed,
                replyMsgId = conv.lastIncomingMsgId
            ).map { it.id }
            "GROUP" -> sdkClient.sendGroupMessage(
                groupOpenId = conv.targetId,
                content = trimmed,
                replyMsgId = conv.lastIncomingMsgId
            ).map { it.id }
            "CHANNEL" -> sdkClient.sendChannelMessage(
                channelId = conv.targetId,
                content = trimmed,
                replyMsgId = conv.lastIncomingMsgId
            ).map { it.id }
            "DM" -> sdkClient.sendDirectMessage(
                guildId = conv.targetId,
                content = trimmed,
                replyMsgId = conv.lastIncomingMsgId
            ).map { it.id }
            else -> Result.success(msgId)
        }

        apiResult.onSuccess { serverId ->
            messageDao.upsert(
                pendingMsg.copy(
                    status = "SENT",
                    serverMsgId = serverId.ifBlank { msgId }
                )
            )
        }.onFailure { err ->
            sdkClient.appendLog("SYS", "SEND_FAILED", err.localizedMessage ?: "发送失败")
            messageDao.upsert(pendingMsg.copy(status = "FAILED"))
        }
    }

    private fun triggerDemoReplyIfAppropriate(conv: ConversationEntity, sentText: String) {
        scope.launch {
            delay(650)
            val replyText = when {
                sentText.contains("/help", ignoreCase = true) ->
                    "🤖 可用指令列表：\n• /ping — 测试网关延迟\n• /status — 查看 Bot 运行状态\n• /info — 获取当前会话 OpenID"
                sentText.contains("/ping", ignoreCase = true) ->
                    "🏓 Pong! WebSocket 心跳正常，延迟 28ms"
                sentText.contains("/status", ignoreCase = true) ->
                    "✅ QQ Bot API v2 在线运行中\nIntents: GROUP_AND_C2C | GUILDS | PUBLIC_GUILD_MESSAGES"
                sentText.contains("/info", ignoreCase = true) ->
                    "📌 会话类型: ${conv.type}\nOpenID: ${conv.targetId}"
                conv.type == "GROUP" ->
                    "收到你的消息「$sentText」，群聊互动已同步！"
                conv.type == "CHANNEL" ->
                    "频道消息已收到 ✨ 输入 /help 可查看频道机器人常用指令。"
                else ->
                    "收到：「$sentText」👍 这是一条通过 QQ 聊天界面发出的消息。"
            }
            val responderName = when (conv.type) {
                "GROUP" -> "林小夕"
                "CHANNEL" -> "频道管理员 · 阿泽"
                else -> conv.title
            }
            val replyTime = System.currentTimeMillis()
            messageDao.upsert(
                MessageEntity(
                    id = UUID.randomUUID().toString(),
                    conversationId = conv.id,
                    senderId = "peer_${conv.targetId}",
                    senderName = responderName,
                    senderRole = if (conv.type == "GROUP") "管理员" else "",
                    isFromSelf = false,
                    content = replyText,
                    timestamp = replyTime,
                    status = "SENT"
                )
            )
            val latest = conversationDao.getById(conv.id) ?: conv
            conversationDao.upsert(
                latest.copy(
                    lastMessage = if (conv.type == "GROUP") "$responderName: $replyText" else replyText,
                    lastTimestamp = replyTime
                )
            )
        }
    }

    suspend fun openOrCreateC2CChat(contact: ContactEntity): String {
        val convId = "c2c_${contact.openId}"
        val existing = conversationDao.getById(convId)
        if (existing == null) {
            conversationDao.upsert(
                ConversationEntity(
                    id = convId,
                    type = "C2C",
                    targetId = contact.openId,
                    title = contact.remark.ifBlank { contact.nickname },
                    subtitle = contact.statusLabel,
                    avatarUrl = contact.avatarUrl,
                    avatarSeed = contact.avatarSeed,
                    lastMessage = "已开启单聊会话，发个消息打招呼吧",
                    lastTimestamp = System.currentTimeMillis(),
                    unreadCount = 0
                )
            )
        }
        return convId
    }

    suspend fun openOrCreateGroupChat(groupOpenId: String, groupName: String): String {
        val cleanId = groupOpenId.trim()
        val convId = "group_$cleanId"
        val existing = conversationDao.getById(convId)
        if (existing == null) {
            conversationDao.upsert(
                ConversationEntity(
                    id = convId,
                    type = "GROUP",
                    targetId = cleanId,
                    title = groupName.ifBlank { "QQ群 $cleanId" },
                    subtitle = "QQ群聊",
                    avatarSeed = abs(cleanId.hashCode()),
                    lastMessage = "已创建群聊会话，可向群 OpenID 发送消息",
                    lastTimestamp = System.currentTimeMillis(),
                    unreadCount = 0,
                    memberCount = 24
                )
            )
        }
        return convId
    }

    suspend fun openOrCreateChannelChat(guild: GuildEntity, channel: ChannelEntity): String {
        val convId = "channel_${channel.id}"
        val existing = conversationDao.getById(convId)
        if (existing == null) {
            conversationDao.upsert(
                ConversationEntity(
                    id = convId,
                    type = "CHANNEL",
                    targetId = channel.id,
                    title = "${guild.name} · #${channel.name}",
                    subtitle = "QQ频道子频道",
                    avatarSeed = abs(channel.id.hashCode()),
                    lastMessage = "欢迎来到 #${channel.name} 频道",
                    lastTimestamp = System.currentTimeMillis(),
                    unreadCount = 0
                )
            )
        }
        return convId
    }

    suspend fun markConversationRead(conversationId: String) {
        conversationDao.clearUnread(conversationId)
    }

    suspend fun togglePinConversation(conversationId: String) {
        val conv = conversationDao.getById(conversationId) ?: return
        conversationDao.setPinned(conversationId, !conv.isPinned)
    }

    suspend fun toggleMuteConversation(conversationId: String) {
        val conv = conversationDao.getById(conversationId) ?: return
        conversationDao.setMuted(conversationId, !conv.isMuted)
    }

    suspend fun deleteConversation(conversationId: String) {
        conversationDao.deleteById(conversationId)
    }

    suspend fun clearConversationMessages(conversationId: String) {
        messageDao.clearConversation(conversationId)
        val conv = conversationDao.getById(conversationId) ?: return
        conversationDao.upsert(conv.copy(lastMessage = "暂无聊天记录"))
    }

    suspend fun deleteMessage(messageId: String) {
        messageDao.deleteById(messageId)
    }

    suspend fun recallMessage(conversationId: String, message: MessageEntity) {
        val conv = conversationDao.getById(conversationId)
        val session = prefs.sessionFlow.first()
        val serverId = message.serverMsgId
        if (!session.isDemoMode && conv != null && !serverId.isNullOrBlank()) {
            when (conv.type) {
                "C2C" -> sdkClient.recallC2CMessage(conv.targetId, serverId)
                "GROUP" -> sdkClient.recallGroupMessage(conv.targetId, serverId)
                "CHANNEL" -> sdkClient.recallChannelMessage(conv.targetId, serverId)
            }
        }
        messageDao.upsert(
            message.copy(
                content = "[你撤回了一条消息]",
                imageUri = null,
                quoteContent = null
            )
        )
    }

    fun triggerManualHeartbeat() {
        sdkClient.triggerManualHeartbeat()
    }

    suspend fun sendMarkdownStatusCard(conversationId: String) {
        val conv = conversationDao.getById(conversationId) ?: return
        val session = prefs.sessionFlow.first()
        val hb = sdkClient.heartbeatStatus.value
        val rtt = if (hb.latencyMs >= 0L) "${hb.latencyMs}ms" else "24ms"
        val mdText = buildString {
            appendLine("### 🤖 ${session.botName} 运行卡片")
            appendLine("- **连接状态**：在线 · 心跳延迟 $rtt")
            appendLine("- **API 版本**：QQ Bot OpenAPI v2")
            appendLine("- **当前会话**：${conv.type} (${conv.targetId})")
            append("[btn:/help] [btn:/ping] [btn:/status]")
        }
        val now = System.currentTimeMillis()
        val msgId = UUID.randomUUID().toString()
        val msg = MessageEntity(
            id = msgId,
            conversationId = conversationId,
            senderId = session.botId.ifBlank { "self" },
            senderName = session.botName,
            senderRole = "BOT",
            isFromSelf = true,
            content = mdText,
            timestamp = now,
            status = "SENDING"
        )
        messageDao.upsert(msg)
        conversationDao.upsert(conv.copy(lastMessage = "[Markdown 卡片]", lastTimestamp = now))

        if (session.isDemoMode) {
            delay(180)
            messageDao.upsert(msg.copy(status = "SENT"))
            return
        }

        val keyboard = KeyboardPayloadDto(
            content = KeyboardContentDto(
                rows = listOf(
                    KeyboardRowDto(
                        buttons = listOf(
                            KeyboardButtonDto(
                                id = "btn_help",
                                renderData = KeyboardButtonRenderDto("查看指令 /help", style = 1),
                                action = KeyboardButtonActionDto(2, KeyboardActionPermissionDto(2), "/help", true)
                            ),
                            KeyboardButtonDto(
                                id = "btn_ping",
                                renderData = KeyboardButtonRenderDto("测速 /ping", style = 0),
                                action = KeyboardButtonActionDto(2, KeyboardActionPermissionDto(2), "/ping", true)
                            )
                        )
                    )
                )
            )
        )
        val res = when (conv.type) {
            "C2C" -> sdkClient.sendC2CMarkdown(conv.targetId, mdText, keyboard, conv.lastIncomingMsgId).map { it.id }
            "GROUP" -> sdkClient.sendGroupMarkdown(conv.targetId, mdText, keyboard, conv.lastIncomingMsgId).map { it.id }
            "CHANNEL" -> sdkClient.sendChannelMarkdown(conv.targetId, mdText, keyboard, conv.lastIncomingMsgId).map { it.id }
            else -> Result.success(msgId)
        }
        res.onSuccess { sid ->
            messageDao.upsert(msg.copy(status = "SENT", serverMsgId = sid.ifBlank { msgId }))
        }.onFailure {
            messageDao.upsert(msg.copy(status = "FAILED"))
        }
    }

    suspend fun setKeepAliveEnabled(enabled: Boolean) = prefs.setKeepAliveEnabled(enabled)

    suspend fun toggleGroupExpanded(group: FriendGroupEntity) {
        contactDao.setGroupExpanded(group.id, !group.isExpanded)
    }

    suspend fun addFriend(
        openId: String,
        nickname: String,
        remark: String,
        groupId: String,
        isBot: Boolean = false
    ) {
        val cleanId = openId.trim()
        if (cleanId.isBlank()) return
        contactDao.upsertContact(
            ContactEntity(
                openId = cleanId,
                nickname = nickname.ifBlank { "QQ好友 $cleanId" },
                remark = remark.trim(),
                groupId = groupId,
                isOnline = true,
                statusLabel = if (isBot) "机器人在线" else "手机在线",
                isBot = isBot,
                avatarSeed = abs(cleanId.hashCode())
            )
        )
    }

    suspend fun updateFriendRemarkAndGroup(
        contact: ContactEntity,
        newRemark: String,
        newGroupId: String,
        specialCare: Boolean
    ) {
        contactDao.updateContact(
            contact.copy(
                remark = newRemark.trim(),
                groupId = newGroupId,
                isSpecialCare = specialCare
            )
        )
        val convId = "c2c_${contact.openId}"
        conversationDao.getById(convId)?.let { conv ->
            conversationDao.upsert(
                conv.copy(title = newRemark.trim().ifBlank { contact.nickname })
            )
        }
    }

    suspend fun deleteFriend(openId: String) {
        contactDao.deleteContact(openId)
    }

    suspend fun updateOnlineStatus(status: String) = prefs.updateOnlineStatus(status)
    suspend fun updateBio(bio: String) = prefs.updateBio(bio)
    suspend fun setDarkTheme(enabled: Boolean) = prefs.setDarkTheme(enabled)

    suspend fun logout() {
        sdkClient.disconnect()
        prefs.clearSessionKeepCredentials()
    }

    private suspend fun ensureDefaultFriendGroups() {
        val current = contactDao.observeGroups().first()
        if (current.isEmpty()) {
            contactDao.upsertGroups(
                listOf(
                    FriendGroupEntity("grp_special", "特别关心", 0, true),
                    FriendGroupEntity("grp_friends", "我的好友", 1, true),
                    FriendGroupEntity("grp_dev", "开发协作", 2, true),
                    FriendGroupEntity("grp_bots", "官方机器人", 3, true)
                )
            )
        }
    }

    private suspend fun seedDemoDataIfEmpty() {
        ensureDefaultFriendGroups()
        val existingConvs = conversationDao.observeAll().first()
        if (existingConvs.isNotEmpty()) return

        val now = System.currentTimeMillis()
        contactDao.upsertContacts(
            listOf(
                ContactEntity(
                    openId = "user_linxiaoxi_01",
                    nickname = "林小夕",
                    remark = "小夕同学",
                    signature = "正在调试 QQ Bot API v2 的 WebSocket 心跳~",
                    statusLabel = "iPhone在线",
                    isOnline = true,
                    groupId = "grp_special",
                    isSpecialCare = true,
                    avatarSeed = 101
                ),
                ContactEntity(
                    openId = "user_chenmo_02",
                    nickname = "陈默",
                    remark = "前端架构-陈默",
                    signature = "Compose + Material 3 爱好者",
                    statusLabel = "WiFi在线",
                    isOnline = true,
                    groupId = "grp_dev",
                    avatarSeed = 202
                ),
                ContactEntity(
                    openId = "user_suyu_03",
                    nickname = "苏雨晴",
                    remark = "",
                    signature = "周末去拍樱花吧 🌸",
                    statusLabel = "5G在线",
                    isOnline = true,
                    groupId = "grp_friends",
                    avatarSeed = 303
                ),
                ContactEntity(
                    openId = "user_azhe_04",
                    nickname = "阿泽",
                    remark = "频道管理员阿泽",
                    signature = "频道每日打卡中...",
                    statusLabel = "离开",
                    isOnline = false,
                    groupId = "grp_friends",
                    avatarSeed = 404
                ),
                ContactEntity(
                    openId = "bot_helper_05",
                    nickname = "QBot 指令管家",
                    remark = "官方机器人示例",
                    signature = "支持 /help /ping /status /info",
                    statusLabel = "BOT 在线",
                    isOnline = true,
                    groupId = "grp_bots",
                    isBot = true,
                    avatarSeed = 505
                )
            )
        )

        conversationDao.upsertAll(
            listOf(
                ConversationEntity(
                    id = "group_908812345",
                    type = "GROUP",
                    targetId = "908812345",
                    title = "QQ机器人开发者交流群",
                    subtitle = "186人在线",
                    avatarSeed = 8801,
                    lastMessage = "林小夕: @QChat 沙盒机器人 试试 /status 查看网关状态",
                    lastTimestamp = now - 60_000L,
                    unreadCount = 3,
                    isPinned = true,
                    memberCount = 248
                ),
                ConversationEntity(
                    id = "c2c_user_linxiaoxi_01",
                    type = "C2C",
                    targetId = "user_linxiaoxi_01",
                    title = "小夕同学",
                    subtitle = "iPhone在线",
                    avatarSeed = 101,
                    lastMessage = "新版 QQBot v2 接口已经支持群聊与单聊啦！",
                    lastTimestamp = now - 300_000L,
                    unreadCount = 2
                ),
                ConversationEntity(
                    id = "group_775544332",
                    type = "GROUP",
                    targetId = "775544332",
                    title = "Kotlin & Compose 技术俱乐部",
                    subtitle = "64人在线",
                    avatarSeed = 8802,
                    lastMessage = "陈默: 大家看看这个仿QQ气泡的圆角效果怎么样",
                    lastTimestamp = now - 1_800_000L,
                    unreadCount = 0,
                    isMuted = true,
                    memberCount = 128
                ),
                ConversationEntity(
                    id = "c2c_bot_helper_05",
                    type = "C2C",
                    targetId = "bot_helper_05",
                    title = "QBot 指令管家",
                    subtitle = "官方机器人",
                    avatarSeed = 505,
                    lastMessage = "发送 /help 获取当前支持的机器人交互指令",
                    lastTimestamp = now - 3_600_000L,
                    unreadCount = 1
                ),
                ConversationEntity(
                    id = "channel_ch_general",
                    type = "CHANNEL",
                    targetId = "ch_general",
                    title = "QChat 极客社区 · #综合讨论区",
                    subtitle = "QQ频道",
                    avatarSeed = 9901,
                    lastMessage = "阿泽: 欢迎各位开发者加入官方频道！",
                    lastTimestamp = now - 7_200_000L,
                    unreadCount = 5
                )
            )
        )

        messageDao.upsertAll(
            listOf(
                MessageEntity(
                    id = UUID.randomUUID().toString(),
                    conversationId = "group_908812345",
                    senderId = "user_chenmo_02",
                    senderName = "陈默",
                    senderRole = "群主",
                    isFromSelf = false,
                    content = "欢迎大家体验 QQ Bot API v2 客户端，支持群聊 @机器人、单聊 C2C 以及 QQ 频道！",
                    timestamp = now - 600_000L
                ),
                MessageEntity(
                    id = UUID.randomUUID().toString(),
                    conversationId = "group_908812345",
                    senderId = "user_linxiaoxi_01",
                    senderName = "林小夕",
                    senderRole = "管理员",
                    isFromSelf = false,
                    content = "@QChat 沙盒机器人 试试 /status 查看网关状态",
                    timestamp = now - 60_000L
                ),
                MessageEntity(
                    id = UUID.randomUUID().toString(),
                    conversationId = "c2c_user_linxiaoxi_01",
                    senderId = "user_linxiaoxi_01",
                    senderName = "小夕同学",
                    isFromSelf = false,
                    content = "新版 QQBot v2 接口已经支持群聊与单聊啦！输入 /ping 可以测试响应速度~",
                    timestamp = now - 300_000L
                ),
                MessageEntity(
                    id = UUID.randomUUID().toString(),
                    conversationId = "channel_ch_general",
                    senderId = "user_azhe_04",
                    senderName = "阿泽",
                    senderRole = "管理员",
                    isFromSelf = false,
                    content = "欢迎各位开发者加入官方频道！这里可以同步接收频道消息推送。",
                    timestamp = now - 7_200_000L
                )
            )
        )

        guildDao.upsertGuilds(
            listOf(
                GuildEntity(
                    id = "guild_qchat_dev",
                    name = "QChat 极客社区",
                    memberCount = 1280,
                    description = "聚焦 QQ 机器人开发、Android Compose 与开源极客交流",
                    isOwner = true
                ),
                GuildEntity(
                    id = "guild_acg_club",
                    name = "次元星海频道",
                    memberCount = 642,
                    description = "二次元插画、游戏开黑与语音连麦大厅",
                    isOwner = false
                )
            )
        )

        guildDao.upsertChannels(
            listOf(
                ChannelEntity("ch_cat_1", "guild_qchat_dev", "官方大厅", type = 4, position = 0),
                ChannelEntity("ch_announce", "guild_qchat_dev", "公告与更新日志", type = 0, position = 1, unreadCount = 1),
                ChannelEntity("ch_general", "guild_qchat_dev", "综合讨论区", type = 0, position = 2, unreadCount = 5),
                ChannelEntity("ch_bot_debug", "guild_qchat_dev", "Bot-API调试台", type = 0, position = 3),
                ChannelEntity("ch_voice_1", "guild_qchat_dev", "代码结对语音频道", type = 2, position = 4),
                ChannelEntity("ch_cat_2", "guild_acg_club", "茶话与组队", type = 4, position = 0),
                ChannelEntity("ch_acg_chat", "guild_acg_club", "日常灌水区", type = 0, position = 1, unreadCount = 2),
                ChannelEntity("ch_acg_team", "guild_acg_club", "开黑大厅", type = 2, position = 2)
            )
        )
    }
}
