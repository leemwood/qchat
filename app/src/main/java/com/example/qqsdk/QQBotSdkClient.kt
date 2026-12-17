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

class QQBotSdkClient {

    companion object {
        private const val AUTH_BASE_URL = "https://bots.qq.com/"
        private const val PROD_API_URL = "https://api.sgroup.qq.com/"
        private const val SANDBOX_API_URL = "https://sandbox.api.sgroup.qq.com/"

        // Official QQ Bot Intents bitmask:
        // GUILDS (1<<0) | GUILD_MEMBERS (1<<1) | DIRECT_MESSAGE (1<<12) |
        // GROUP_AND_C2C_EVENT (1<<25) | PUBLIC_GUILD_MESSAGES (1<<30)
        private const val DEFAULT_INTENTS =
            (1 shl 0) or (1 shl 1) or (1 shl 12) or (1 shl 25) or (1 shl 30)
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

    private val msgSeqCounter = AtomicInteger(1)

    private var webSocket: WebSocket? = null
    private var heartbeatJob: Job? = null

    private val _connectionState =
        MutableStateFlow<GatewayConnectionState>(GatewayConnectionState.Disconnected)
    val connectionState: StateFlow<GatewayConnectionState> = _connectionState.asStateFlow()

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
        _logs.value = (listOf(entry) + _logs.value).take(120)
    }

    suspend fun authenticateAndConnect(
        appId: String,
        appSecret: String,
        sandbox: Boolean
    ): Result<UserDto> {
        return try {
            this.appId = appId.trim()
            this.appSecret = appSecret.trim()
            this.useSandbox = sandbox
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
            appendLog("IN", "GET /users/@me", "Bot: ${me.username} (${me.id})")

            val gatewayInfo = api.getGatewayBot()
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
        _connectionState.value = GatewayConnectionState.DemoMode(label)
        appendLog("SYS", "DEMO_MODE", "已进入本地沙盒体验模式，可预览全部 QQ 交互与指令回复")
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
                if (accessToken.isNotBlank()) {
                    _connectionState.value = GatewayConnectionState.Reconnecting(reason)
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                appendLog("SYS", "WS_CLOSED", "code=$code $reason")
                heartbeatJob?.cancel()
                if (code != 1000 && accessToken.isNotBlank()) {
                    _connectionState.value = GatewayConnectionState.Reconnecting("Closed $code")
                }
            }
        })
    }

    private fun handleGatewayPayload(ws: WebSocket, raw: String, botNameHint: String) {
        try {
            val json = JSONObject(raw)
            val op = json.optInt("op", -1)
            if (json.has("s") && !json.isNull("s")) {
                lastSeq = json.optLong("s")
            }
            val eventType = json.optString("t", "")
            val data = json.optJSONObject("d")

            when (op) {
                10 -> { // Hello
                    val interval = data?.optLong("heartbeat_interval", 41250L) ?: 41250L
                    appendLog("IN", "OP 10 HELLO", "heartbeat_interval=${interval}ms")
                    startHeartbeat(ws, interval)
                    if (!sessionId.isNullOrBlank() && lastSeq != null) {
                        sendResume(ws)
                    } else {
                        sendIdentify(ws)
                    }
                }
                11 -> { // Heartbeat ACK
                    appendLog("IN", "OP 11 HEARTBEAT_ACK", "seq=${lastSeq ?: 0}")
                }
                7 -> { // Reconnect
                    appendLog("IN", "OP 7 RECONNECT", "服务端请求重连")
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
                put("intents", DEFAULT_INTENTS)
                put("shard", JSONArray().apply {
                    put(0)
                    put(1)
                })
            })
        }
        ws.send(payload.toString())
        appendLog("OUT", "OP 2 IDENTIFY", "intents=0x${DEFAULT_INTENTS.toString(16)}")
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

    private fun startHeartbeat(ws: WebSocket, intervalMs: Long) {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            delay(intervalMs.coerceAtLeast(5000L))
            while (isActive) {
                val hb = JSONObject().apply {
                    put("op", 1)
                    put("d", lastSeq ?: JSONObject.NULL)
                }
                val ok = ws.send(hb.toString())
                appendLog("OUT", "OP 1 HEARTBEAT", "seq=${lastSeq ?: 0} ok=$ok")
                if (!ok) break
                delay(intervalMs.coerceAtLeast(5000L))
            }
        }
    }

    private fun handleDispatchEvent(type: String, data: JSONObject?, botNameHint: String) {
        if (data == null) return
        appendLog("IN", "OP 0 $type", data.toString().take(120))
        when (type) {
            "READY" -> {
                val sid = data.optString("session_id", "")
                val userObj = data.optJSONObject("user")
                val botUser = UserDto(
                    id = userObj?.optString("id", "") ?: "",
                    username = userObj?.optString("username", botNameHint) ?: botNameHint,
                    avatar = userObj?.optString("avatar")
                )
                sessionId = sid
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
            "GROUP_ADD_ROBOT" -> {
                val groupId = data.optString("group_openid", "")
                if (groupId.isNotBlank()) {
                    scope.launch { _events.emit(QQGatewayEvent.GroupAdded(groupId)) }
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

    fun disconnect() {
        heartbeatJob?.cancel()
        webSocket?.close(1000, "User logout")
        webSocket = null
        sessionId = null
        lastSeq = null
        accessToken = ""
        _connectionState.value = GatewayConnectionState.Disconnected
    }
}
