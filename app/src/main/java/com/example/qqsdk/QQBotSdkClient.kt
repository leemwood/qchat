package com.example.qqsdk

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.min

class QQBotSdkClient {

    companion object {
        private const val AUTH_BASE_URL = "https://bots.qq.com/"
        private const val PROD_API_URL = "https://api.sgroup.qq.com/"
        private const val SANDBOX_API_URL = "https://sandbox.api.sgroup.qq.com/"

        // Official QQ Bot Intents bitmask (aligned with qqbot-kit & QQ Bot API v2):
        // GUILDS (1<<0) | GUILD_MEMBERS (1<<1) | DIRECT_MESSAGE (1<<12) |
        // GROUP_AND_C2C_EVENT (1<<25) | INTERACTION (1<<26) | PUBLIC_GUILD_MESSAGES (1<<30)
        private const val FULL_INTENTS =
            (1 shl 0) or (1 shl 1) or (1 shl 12) or (1 shl 25) or (1 shl 26) or (1 shl 30)

        // Fallback intents when a bot only has Group/C2C + Public Guild permissions enabled
        private const val BASIC_INTENTS =
            (1 shl 0) or (1 shl 12) or (1 shl 25) or (1 shl 30)

        private const val DEMO_HEARTBEAT_INTERVAL_MS = 15_000L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    @Volatile
    private var appId: String = ""

    @Volatile
    private var appSecret: String = ""

    @Volatile
    private var accessToken: String = ""

    @Volatile
    private var tokenExpiresAtMs: Long = 0L

    @Volatile
    private var useSandbox: Boolean = false

    @Volatile
    private var sessionId: String? = null

    @Volatile
    private var lastSeq: Long? = null

    @Volatile
    private var lastGatewayUrl: String = ""

    @Volatile
    private var lastBotNameHint: String = "QQBot"

    @Volatile
    private var intentionalDisconnect: Boolean = false

    @Volatile
    private var isDemoModeActive: Boolean = false

    @Volatile
    private var currentIntents: Int = FULL_INTENTS

    private val msgSeqCounter = AtomicInteger(1)

    private var webSocket: WebSocket? = null
    private var heartbeatJob: Job? = null
    private var reconnectJob: Job? = null
    private var demoHeartbeatJob: Job? = null

    private val _connectionState =
        MutableStateFlow<GatewayConnectionState>(GatewayConnectionState.Disconnected)
    val connectionState: StateFlow<GatewayConnectionState> = _connectionState.asStateFlow()

    private val _heartbeatStatus = MutableStateFlow(HeartbeatStatus())
    val heartbeatStatus: StateFlow<HeartbeatStatus> = _heartbeatStatus.asStateFlow()

    private val _events = MutableSharedFlow<QQGatewayEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<QQGatewayEvent> = _events.asSharedFlow()

    private val _logs = MutableStateFlow<List<GatewayLogEntry>>(emptyList())
    val logs: StateFlow<List<GatewayLogEntry>> = _logs.asStateFlow()

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .pingInterval(25, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val reqBuilder = chain.request().newBuilder()
                    .header("Content-Type", "application/json")
                if (accessToken.isNotBlank()) {
                    reqBuilder.header("Authorization", "QQBot $accessToken")
                }
                if (appId.isNotBlank()) {
                    reqBuilder.header("X-Union-Appid", appId)
                }
                chain.proceed(reqBuilder.build())
            }
            .addInterceptor(logging)
            .build()
    }

    private val authApi: QQAuthApi by lazy {
        Retrofit.Builder()
            .baseUrl(AUTH_BASE_URL)
            .client(
                OkHttpClient.Builder()
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(15, TimeUnit.SECONDS)
                    .build()
            )
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(QQAuthApi::class.java)
    }

    private fun openApi(): QQOpenApi {
        val baseUrl = if (useSandbox) SANDBOX_API_URL else PROD_API_URL
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(QQOpenApi::class.java)
    }

    fun appendLog(direction: String, eventType: String, summary: String) {
        val entry = GatewayLogEntry(
            direction = direction,
            eventType = eventType,
            summary = summary
        )
        _logs.value = (listOf(entry) + _logs.value).take(150)
    }

    fun setForegroundServiceRunning(running: Boolean) {
        _heartbeatStatus.update { it.copy(isForegroundServiceRunning = running) }
    }

    suspend fun authenticateAndConnect(
        appId: String,
        appSecret: String,
        sandbox: Boolean
    ): Result<UserDto> {
        return try {
            intentionalDisconnect = false
            isDemoModeActive = false
            demoHeartbeatJob?.cancel()
            reconnectJob?.cancel()

            this.appId = appId.trim()
            this.appSecret = appSecret.trim()
            this.useSandbox = sandbox
            this.currentIntents = FULL_INTENTS
            _connectionState.value = GatewayConnectionState.Connecting

            appendLog(
                "OUT",
                "getAppAccessToken",
                "POST bots.qq.com/app/getAppAccessToken (appId=${this.appId}, sandbox=$sandbox)"
            )
            val tokenResp = authApi.getAppAccessToken(
                AccessTokenRequest(appId = this.appId, clientSecret = this.appSecret)
            )
            if (tokenResp.accessToken.isBlank()) {
                throw IllegalStateException("未获取到有效的 AccessToken，请检查 AppID 与 AppSecret")
            }
            this.accessToken = tokenResp.accessToken
            this.tokenExpiresAtMs = System.currentTimeMillis() + (tokenResp.expiresIn * 1000L)
            appendLog(
                "IN",
                "AccessToken",
                "获取成功，有效期 ${tokenResp.expiresIn}s"
            )

            val api = openApi()
            val me = api.getBotMe()
            this.lastBotNameHint = me.username
            appendLog("IN", "GET /users/@me", "Bot: ${me.username} (${me.id})")

            val gatewayInfo = api.getGatewayBot()
            this.lastGatewayUrl = gatewayInfo.url
            appendLog("IN", "GET /gateway/bot", "WSS: ${gatewayInfo.url}")

            if (gatewayInfo.url.isNotBlank()) {
                connectWebSocket(gatewayInfo.url, me.username)
            } else {
                _connectionState.value = GatewayConnectionState.Connected("rest-only", me.username)
            }
            Result.success(me)
        } catch (e: Exception) {
            val msg = e.localizedMessage ?: "连接 QQ Bot 开放平台失败"
            appendLog("SYS", "AUTH_ERROR", msg)
            _connectionState.value = GatewayConnectionState.Error(msg)
            Result.failure(e)
        }
    }

    fun setDemoModeState(label: String = "本地沙盒体验") {
        disconnect()
        intentionalDisconnect = false
        isDemoModeActive = true
        _connectionState.value = GatewayConnectionState.DemoMode(label)
        appendLog("SYS", "DEMO_MODE", "已进入本地沙盒体验模式，已启动 15s 心跳保活事件循环")
        startDemoHeartbeatLoop()
    }

    private fun startDemoHeartbeatLoop() {
        demoHeartbeatJob?.cancel()
        _heartbeatStatus.update {
            it.copy(
                isKeepAliveActive = true,
                intervalMs = DEMO_HEARTBEAT_INTERVAL_MS,
                sessionId = "demo-sandbox-session"
            )
        }
        demoHeartbeatJob = scope.launch {
            emitDemoHeartbeat()
            while (isActive && isDemoModeActive) {
                delay(DEMO_HEARTBEAT_INTERVAL_MS)
                if (!isActive || !isDemoModeActive) break
                emitDemoHeartbeat()
            }
        }
    }

    private suspend fun emitDemoHeartbeat() {
        val sentAt = System.currentTimeMillis()
        val nextSeq = (_heartbeatStatus.value.lastSeq + 1L).coerceAtLeast(1L)
        _heartbeatStatus.update { it.copy(lastSentAt = sentAt, lastSeq = nextSeq) }
        appendLog("OUT", "OP 1 HEARTBEAT", "seq=$nextSeq (沙盒保活心跳)")
        delay(24)
        val ackAt = System.currentTimeMillis()
        val latency = (ackAt - sentAt).coerceAtLeast(1L)
        _heartbeatStatus.update {
            it.copy(
                isKeepAliveActive = true,
                lastAckAt = ackAt,
                latencyMs = latency,
                heartbeatCount = it.heartbeatCount + 1L,
                missedAckCount = 0
            )
        }
        appendLog("IN", "OP 11 HEARTBEAT_ACK", "seq=$nextSeq rtt=${latency}ms")
        _events.emit(QQGatewayEvent.HeartbeatAck(nextSeq, latency))
    }

    fun triggerManualHeartbeat() {
        scope.launch {
            if (isDemoModeActive) {
                emitDemoHeartbeat()
                return@launch
            }
            val ws = webSocket
            if (ws != null) {
                sendHeartbeatFrame(ws, isManual = true)
            } else if (appId.isNotBlank() && appSecret.isNotBlank()) {
                appendLog("SYS", "MANUAL_RECONNECT", "连接已断开，正在尝试重新建立网关连接...")
                scheduleReconnect(immediate = true, reason = "手动重连")
            }
        }
    }

    fun onNetworkAvailable() {
        if (intentionalDisconnect || isDemoModeActive) return
        val state = _connectionState.value
        if (state is GatewayConnectionState.Reconnecting || state is GatewayConnectionState.Error) {
            if (appId.isNotBlank() && appSecret.isNotBlank()) {
                appendLog("SYS", "NETWORK_RECOVERY", "检测到网络恢复，立即重连 QQ 网关")
                scheduleReconnect(immediate = true, reason = "网络恢复")
            }
        }
    }

    private suspend fun ensureFreshToken() {
        if (appId.isBlank() || appSecret.isBlank()) return
        if (System.currentTimeMillis() >= tokenExpiresAtMs - 120_000L) {
            runCatching {
                val resp = authApi.getAppAccessToken(AccessTokenRequest(appId, appSecret))
                if (resp.accessToken.isNotBlank()) {
                    accessToken = resp.accessToken
                    tokenExpiresAtMs = System.currentTimeMillis() + resp.expiresIn * 1000L
                    appendLog("SYS", "TOKEN_REFRESH", "AccessToken 已自动续期")
                }
            }
        }
    }

    private fun connectWebSocket(url: String, botNameHint: String) {
        webSocket?.close(1000, "Reconnect")
        heartbeatJob?.cancel()

        val request = Request.Builder().url(url).build()
        webSocket = okHttpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                appendLog("SYS", "WS_OPEN", "WebSocket 链路已建立")
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleGatewayPayload(webSocket, text, botNameHint)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                val reason = t.localizedMessage ?: "WebSocket 连接中断"
                appendLog("SYS", "WS_FAILURE", reason)
                heartbeatJob?.cancel()
                _heartbeatStatus.update { it.copy(isKeepAliveActive = false) }
                if (!intentionalDisconnect && accessToken.isNotBlank()) {
                    _connectionState.value = GatewayConnectionState.Reconnecting(reason)
                    scheduleReconnect(immediate = false, reason = reason)
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                appendLog("SYS", "WS_CLOSED", "code=$code $reason")
                heartbeatJob?.cancel()
                _heartbeatStatus.update { it.copy(isKeepAliveActive = false) }
                // Code 4008/4009/4914 etc: fallback intents if FULL_INTENTS was rejected
                if (code in listOf(4008, 4009, 4900, 4914) && currentIntents != BASIC_INTENTS) {
                    currentIntents = BASIC_INTENTS
                    appendLog("SYS", "INTENTS_FALLBACK", "检测到部分 Intent 未授权，降级为基础 Intents 重试")
                }
                if (!intentionalDisconnect && code != 1000 && accessToken.isNotBlank()) {
                    _connectionState.value = GatewayConnectionState.Reconnecting("Closed $code")
                    scheduleReconnect(immediate = code == 4000 || code == 4001, reason = "code=$code")
                }
            }
        })
    }

    private fun scheduleReconnect(immediate: Boolean, reason: String) {
        if (intentionalDisconnect || isDemoModeActive) return
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            val attempt = _heartbeatStatus.value.reconnectAttempts + 1
            _heartbeatStatus.update { it.copy(reconnectAttempts = attempt) }
            val delayMs = if (immediate) 800L else min(30_000L, 2_000L * (1L shl min(attempt - 1, 4)))
            appendLog("SYS", "AUTO_RECONNECT", "第 $attempt 次重连计划 (${delayMs}ms 后) · $reason")
            delay(delayMs)
            if (intentionalDisconnect || isDemoModeActive) return@launch

            runCatching {
                ensureFreshToken()
                val wsUrl = lastGatewayUrl.ifBlank { openApi().getGatewayBot().url }
                lastGatewayUrl = wsUrl
                if (wsUrl.isNotBlank()) {
                    connectWebSocket(wsUrl, lastBotNameHint)
                }
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "重连失败"
                appendLog("SYS", "RECONNECT_ERROR", msg)
                _connectionState.value = GatewayConnectionState.Reconnecting(msg)
                scheduleReconnect(immediate = false, reason = msg)
            }
        }
    }

    private fun handleGatewayPayload(ws: WebSocket, raw: String, botNameHint: String) {
        try {
            val json = JSONObject(raw)
            val op = json.optInt("op", -1)
            if (json.has("s") && !json.isNull("s")) {
                val seqVal = json.optLong("s")
                lastSeq = seqVal
                _heartbeatStatus.update { it.copy(lastSeq = seqVal) }
            }
            val eventType = json.optString("t", "")
            val data = json.optJSONObject("d")

            when (op) {
                10 -> { // Hello
                    val interval = data?.optLong("heartbeat_interval", 41250L) ?: 41250L
                    appendLog("IN", "OP 10 HELLO", "heartbeat_interval=${interval}ms")
                    _heartbeatStatus.update {
                        it.copy(
                            isKeepAliveActive = true,
                            intervalMs = interval,
                            missedAckCount = 0,
                            reconnectAttempts = 0
                        )
                    }
                    startHeartbeat(ws, interval)
                    if (!sessionId.isNullOrBlank() && lastSeq != null) {
                        sendResume(ws)
                    } else {
                        sendIdentify(ws)
                    }
                }
                11 -> { // Heartbeat ACK
                    val now = System.currentTimeMillis()
                    val sentAt = _heartbeatStatus.value.lastSentAt
                    val latency = if (sentAt > 0L) (now - sentAt).coerceAtLeast(1L) else 0L
                    val seqVal = lastSeq ?: 0L
                    _heartbeatStatus.update {
                        it.copy(
                            isKeepAliveActive = true,
                            lastAckAt = now,
                            latencyMs = latency,
                            heartbeatCount = it.heartbeatCount + 1L,
                            missedAckCount = 0
                        )
                    }
                    appendLog("IN", "OP 11 HEARTBEAT_ACK", "seq=$seqVal rtt=${latency}ms")
                    scope.launch { _events.emit(QQGatewayEvent.HeartbeatAck(seqVal, latency)) }
                }
                7 -> { // Reconnect
                    appendLog("IN", "OP 7 RECONNECT", "服务端请求重连并恢复会话")
                    ws.close(4000, "Server requested reconnect")
                }
                9 -> { // Invalid Session
                    appendLog("IN", "OP 9 INVALID_SESSION", "会话失效，重新 Identify")
                    sessionId = null
                    lastSeq = null
                    sendIdentify(ws)
                }
                0 -> { // Dispatch
                    handleDispatchEvent(eventType, data, botNameHint)
                }
            }
        } catch (e: Exception) {
            appendLog("SYS", "PARSE_ERROR", e.localizedMessage ?: "Payload parse failed")
        }
    }

    private fun sendIdentify(ws: WebSocket) {
        val payload = JSONObject().apply {
            put("op", 2)
            put("d", JSONObject().apply {
                put("token", "QQBot $accessToken")
                put("intents", currentIntents)
                put("shard", JSONArray().apply {
                    put(0)
                    put(1)
                })
            })
        }
        ws.send(payload.toString())
        appendLog("OUT", "OP 2 IDENTIFY", "intents=0x${currentIntents.toString(16)}")
    }

    private fun sendResume(ws: WebSocket) {
        val payload = JSONObject().apply {
            put("op", 6)
            put("d", JSONObject().apply {
                put("token", "QQBot $accessToken")
                put("session_id", sessionId)
                put("seq", lastSeq ?: 0)
            })
        }
        ws.send(payload.toString())
        appendLog("OUT", "OP 6 RESUME", "session=$sessionId seq=$lastSeq")
    }

    private fun sendHeartbeatFrame(ws: WebSocket, isManual: Boolean = false): Boolean {
        val current = _heartbeatStatus.value
        // If previous heartbeat wasn't ACKed within interval (and not first heartbeat)
        val missed = if (current.lastSentAt > current.lastAckAt && current.lastSentAt > 0L) {
            current.missedAckCount + 1
        } else {
            0
        }
        if (missed >= 2 && !isManual) {
            appendLog("SYS", "ZOMBIE_CONNECTION", "连续 $missed 次心跳未响应 ACK，主动重连恢复会话")
            ws.close(4001, "Heartbeat ACK timeout")
            return false
        }
        val sentAt = System.currentTimeMillis()
        val hb = JSONObject().apply {
            put("op", 1)
            put("d", lastSeq ?: JSONObject.NULL)
        }
        val ok = ws.send(hb.toString())
        _heartbeatStatus.update {
            it.copy(lastSentAt = sentAt, missedAckCount = missed)
        }
        val tag = if (isManual) "(手动心跳)" else ""
        appendLog("OUT", "OP 1 HEARTBEAT", "seq=${lastSeq ?: 0} ok=$ok $tag".trim())
        return ok
    }

    private fun startHeartbeat(ws: WebSocket, intervalMs: Long) {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            // Send first heartbeat after a short jittered delay (10% of interval, max 3s) for instant RTT telemetry
            delay(min(3000L, (intervalMs * 0.1).toLong().coerceAtLeast(1000L)))
            while (isActive) {
                if (!sendHeartbeatFrame(ws)) break
                delay(intervalMs.coerceAtLeast(5000L))
            }
        }
    }

    private fun handleDispatchEvent(type: String, data: JSONObject?, botNameHint: String) {
        if (data == null) return
        appendLog("IN", "OP 0 $type", data.toString().take(140))
        when (type) {
            "READY", "RESUMED" -> {
                val sid = data.optString("session_id", sessionId.orEmpty())
                val userObj = data.optJSONObject("user")
                val botUser = UserDto(
                    id = userObj?.optString("id", "") ?: "",
                    username = userObj?.optString("username", botNameHint) ?: botNameHint,
                    avatar = userObj?.optString("avatar")
                )
                sessionId = sid
                _heartbeatStatus.update {
                    it.copy(isKeepAliveActive = true, sessionId = sid, reconnectAttempts = 0)
                }
                _connectionState.value = GatewayConnectionState.Connected(sid, botUser.username)
                scope.launch { _events.emit(QQGatewayEvent.Ready(sid, botUser)) }
            }
            "C2C_MESSAGE_CREATE" -> {
                val author = data.optJSONObject("author")
                val openId = author?.optString("user_openid")
                    ?: author?.optString("id")
                    ?: ""
                val msg = QQGatewayEvent.C2CMessage(
                    msgId = data.optString("id", ""),
                    userOpenId = openId,
                    content = data.optString("content", ""),
                    timestamp = data.optString("timestamp", "")
                )
                scope.launch { _events.emit(msg) }
            }
            "GROUP_AT_MESSAGE_CREATE" -> {
                val author = data.optJSONObject("author")
                val msg = QQGatewayEvent.GroupAtMessage(
                    msgId = data.optString("id", ""),
                    groupOpenId = data.optString("group_openid", ""),
                    authorOpenId = author?.optString("member_openid")
                        ?: author?.optString("id")
                        ?: "",
                    content = data.optString("content", ""),
                    timestamp = data.optString("timestamp", "")
                )
                scope.launch { _events.emit(msg) }
            }
            "AT_MESSAGE_CREATE", "MESSAGE_CREATE" -> {
                val author = data.optJSONObject("author")
                val msg = QQGatewayEvent.ChannelMessage(
                    msgId = data.optString("id", ""),
                    guildId = data.optString("guild_id", ""),
                    channelId = data.optString("channel_id", ""),
                    authorId = author?.optString("id", "") ?: "",
                    authorName = author?.optString("username", "频道成员") ?: "频道成员",
                    authorAvatar = author?.optString("avatar"),
                    content = data.optString("content", ""),
                    timestamp = data.optString("timestamp", "")
                )
                scope.launch { _events.emit(msg) }
            }
            "DIRECT_MESSAGE_CREATE" -> {
                val author = data.optJSONObject("author")
                val msg = QQGatewayEvent.DirectMessage(
                    msgId = data.optString("id", ""),
                    guildId = data.optString("guild_id", ""),
                    channelId = data.optString("channel_id", ""),
                    authorId = author?.optString("id", "") ?: "",
                    authorName = author?.optString("username", "频道好友") ?: "频道好友",
                    content = data.optString("content", ""),
                    timestamp = data.optString("timestamp", "")
                )
                scope.launch { _events.emit(msg) }
            }
            "FRIEND_ADD" -> {
                val openId = data.optString("openid", "")
                if (openId.isNotBlank()) {
                    scope.launch { _events.emit(QQGatewayEvent.FriendAdded(openId)) }
                }
            }
            "FRIEND_DEL" -> {
                val openId = data.optString("openid", "")
                if (openId.isNotBlank()) {
                    scope.launch { _events.emit(QQGatewayEvent.FriendDeleted(openId)) }
                }
            }
            "GROUP_ADD_ROBOT" -> {
                val groupId = data.optString("group_openid", "")
                if (groupId.isNotBlank()) {
                    scope.launch { _events.emit(QQGatewayEvent.GroupAdded(groupId)) }
                }
            }
            "GROUP_DEL_ROBOT" -> {
                val groupId = data.optString("group_openid", "")
                if (groupId.isNotBlank()) {
                    scope.launch { _events.emit(QQGatewayEvent.GroupRemoved(groupId)) }
                }
            }
            "INTERACTION_CREATE" -> {
                val interactionId = data.optString("id", "")
                val scene = data.optString("scene", "")
                val chatType = data.optInt("chat_type", 0)
                val resolved = data.optJSONObject("data")?.optJSONObject("resolved")
                val buttonId = resolved?.optString("button_id", "") ?: ""
                if (interactionId.isNotBlank()) {
                    scope.launch {
                        // Automatically ACK interaction within 3s per qqbot-kit / QQ Bot API v2 spec
                        runCatching { openApi().respondInteraction(interactionId, InteractionResponseRequest(0)) }
                        _events.emit(QQGatewayEvent.InteractionCreated(interactionId, scene, chatType, buttonId))
                    }
                }
            }
        }
    }

    suspend fun fetchGuilds(): Result<List<GuildDto>> = runCatching {
        ensureFreshToken()
        openApi().getGuilds().also {
            appendLog("IN", "GET /users/@me/guilds", "加载 ${it.size} 个频道")
        }
    }

    suspend fun fetchChannels(guildId: String): Result<List<ChannelDto>> = runCatching {
        ensureFreshToken()
        openApi().getChannels(guildId).also {
            appendLog("IN", "GET /guilds/$guildId/channels", "加载 ${it.size} 个子频道")
        }
    }

    suspend fun fetchGuildMembers(guildId: String): Result<List<GuildMemberDto>> = runCatching {
        ensureFreshToken()
        openApi().getGuildMembers(guildId)
    }

    suspend fun sendC2CMessage(
        openId: String,
        content: String,
        replyMsgId: String? = null
    ): Result<SendV2MessageResponse> = runCatching {
        ensureFreshToken()
        val seq = msgSeqCounter.getAndIncrement()
        appendLog("OUT", "POST /v2/users/$openId/messages", content.take(60))
        openApi().sendC2CMessage(
            openId = openId,
            body = SendV2MessageRequest(
                content = content,
                msgType = 0,
                msgId = replyMsgId,
                msgSeq = seq
            )
        )
    }

    suspend fun sendGroupMessage(
        groupOpenId: String,
        content: String,
        replyMsgId: String? = null
    ): Result<SendV2MessageResponse> = runCatching {
        ensureFreshToken()
        val seq = msgSeqCounter.getAndIncrement()
        appendLog("OUT", "POST /v2/groups/$groupOpenId/messages", content.take(60))
        openApi().sendGroupMessage(
            groupOpenId = groupOpenId,
            body = SendV2MessageRequest(
                content = content,
                msgType = 0,
                msgId = replyMsgId,
                msgSeq = seq
            )
        )
    }

    suspend fun sendChannelMessage(
        channelId: String,
        content: String,
        replyMsgId: String? = null
    ): Result<ChannelMessageDto> = runCatching {
        ensureFreshToken()
        appendLog("OUT", "POST /channels/$channelId/messages", content.take(60))
        openApi().sendChannelMessage(
            channelId = channelId,
            body = SendChannelMessageRequest(content = content, msgId = replyMsgId)
        )
    }

    suspend fun sendC2CMarkdown(
        openId: String,
        markdownContent: String,
        keyboard: KeyboardPayloadDto? = null,
        replyMsgId: String? = null
    ): Result<SendV2MessageResponse> = runCatching {
        ensureFreshToken()
        val seq = msgSeqCounter.getAndIncrement()
        appendLog("OUT", "POST /v2/users/$openId/messages (Markdown)", markdownContent.take(60))
        openApi().sendC2CMessage(
            openId = openId,
            body = SendV2MessageRequest(
                msgType = 2,
                markdown = MarkdownPayloadDto(content = markdownContent),
                keyboard = keyboard,
                msgId = replyMsgId,
                msgSeq = seq
            )
        )
    }

    suspend fun sendGroupMarkdown(
        groupOpenId: String,
        markdownContent: String,
        keyboard: KeyboardPayloadDto? = null,
        replyMsgId: String? = null
    ): Result<SendV2MessageResponse> = runCatching {
        ensureFreshToken()
        val seq = msgSeqCounter.getAndIncrement()
        appendLog("OUT", "POST /v2/groups/$groupOpenId/messages (Markdown)", markdownContent.take(60))
        openApi().sendGroupMessage(
            groupOpenId = groupOpenId,
            body = SendV2MessageRequest(
                msgType = 2,
                markdown = MarkdownPayloadDto(content = markdownContent),
                keyboard = keyboard,
                msgId = replyMsgId,
                msgSeq = seq
            )
        )
    }

    suspend fun sendChannelMarkdown(
        channelId: String,
        markdownContent: String,
        keyboard: KeyboardPayloadDto? = null,
        replyMsgId: String? = null
    ): Result<ChannelMessageDto> = runCatching {
        ensureFreshToken()
        appendLog("OUT", "POST /channels/$channelId/messages (Markdown)", markdownContent.take(60))
        openApi().sendChannelMessage(
            channelId = channelId,
            body = SendChannelMessageRequest(
                markdown = MarkdownPayloadDto(content = markdownContent),
                keyboard = keyboard,
                msgId = replyMsgId
            )
        )
    }

    suspend fun sendDirectMessage(
        guildId: String,
        content: String,
        replyMsgId: String? = null
    ): Result<ChannelMessageDto> = runCatching {
        ensureFreshToken()
        appendLog("OUT", "POST /dms/$guildId/messages", content.take(60))
        openApi().sendDirectMessage(
            guildId = guildId,
            body = SendChannelMessageRequest(content = content, msgId = replyMsgId)
        )
    }

    suspend fun addChannelReaction(
        channelId: String,
        messageId: String,
        emojiType: Int = 1,
        emojiId: String = "4"
    ): Result<Unit> = runCatching {
        ensureFreshToken()
        appendLog("OUT", "PUT /channels/$channelId/messages/$messageId/reactions/$emojiType/$emojiId", "表态")
        val resp = openApi().addMessageReaction(channelId, messageId, emojiType, emojiId)
        if (!resp.isSuccessful) error("表态失败 (${resp.code()})")
    }

    suspend fun pinChannelMessage(channelId: String, messageId: String): Result<Unit> = runCatching {
        ensureFreshToken()
        appendLog("OUT", "PUT /channels/$channelId/pins/$messageId", "设为精华消息")
        val resp = openApi().pinChannelMessage(channelId, messageId)
        if (!resp.isSuccessful) error("置顶精华失败 (${resp.code()})")
    }

    suspend fun fetchGuildRoles(guildId: String): Result<List<GuildRoleDto>> = runCatching {
        ensureFreshToken()
        openApi().getGuildRoles(guildId).roles
    }

    suspend fun recallC2CMessage(openId: String, messageId: String): Result<Unit> = runCatching {
        ensureFreshToken()
        appendLog("OUT", "DELETE /v2/users/$openId/messages/$messageId", "撤回单聊消息")
        val resp = openApi().recallC2CMessage(openId, messageId)
        if (!resp.isSuccessful) error("撤回失败 (${resp.code()})")
    }

    suspend fun recallGroupMessage(groupOpenId: String, messageId: String): Result<Unit> = runCatching {
        ensureFreshToken()
        appendLog("OUT", "DELETE /v2/groups/$groupOpenId/messages/$messageId", "撤回群消息")
        val resp = openApi().recallGroupMessage(groupOpenId, messageId)
        if (!resp.isSuccessful) error("撤回失败 (${resp.code()})")
    }

    suspend fun recallChannelMessage(channelId: String, messageId: String): Result<Unit> = runCatching {
        ensureFreshToken()
        appendLog("OUT", "DELETE /channels/$channelId/messages/$messageId", "撤回频道消息")
        val resp = openApi().recallChannelMessage(channelId, messageId)
        if (!resp.isSuccessful) error("撤回失败 (${resp.code()})")
    }

    suspend fun uploadAndSendC2CMedia(
        openId: String,
        fileType: Int,
        mediaUrl: String,
        replyMsgId: String? = null
    ): Result<SendV2MessageResponse> = runCatching {
        ensureFreshToken()
        val api = openApi()
        val uploaded = api.uploadC2CMedia(openId, UploadMediaRequest(fileType, mediaUrl, false))
        val seq = msgSeqCounter.getAndIncrement()
        appendLog("OUT", "POST /v2/users/$openId/files+messages", "file_type=$fileType")
        api.sendC2CMessage(
            openId = openId,
            body = SendV2MessageRequest(
                msgType = 7,
                media = MediaInfoDto(uploaded.fileInfo),
                msgId = replyMsgId,
                msgSeq = seq
            )
        )
    }

    suspend fun uploadAndSendGroupMedia(
        groupOpenId: String,
        fileType: Int,
        mediaUrl: String,
        replyMsgId: String? = null
    ): Result<SendV2MessageResponse> = runCatching {
        ensureFreshToken()
        val api = openApi()
        val uploaded = api.uploadGroupMedia(groupOpenId, UploadMediaRequest(fileType, mediaUrl, false))
        val seq = msgSeqCounter.getAndIncrement()
        appendLog("OUT", "POST /v2/groups/$groupOpenId/files+messages", "file_type=$fileType")
        api.sendGroupMessage(
            groupOpenId = groupOpenId,
            body = SendV2MessageRequest(
                msgType = 7,
                media = MediaInfoDto(uploaded.fileInfo),
                msgId = replyMsgId,
                msgSeq = seq
            )
        )
    }

    fun disconnect() {
        intentionalDisconnect = true
        isDemoModeActive = false
        heartbeatJob?.cancel()
        reconnectJob?.cancel()
        demoHeartbeatJob?.cancel()
        webSocket?.close(1000, "User logout")
        webSocket = null
        sessionId = null
        lastSeq = null
        lastGatewayUrl = ""
        accessToken = ""
        _heartbeatStatus.value = HeartbeatStatus()
        _connectionState.value = GatewayConnectionState.Disconnected
    }
}
