package com.example.qqsdk

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AccessTokenRequest(
    val appId: String,
    val clientSecret: String
)

@JsonClass(generateAdapter = true)
data class AccessTokenResponse(
    @Json(name = "access_token") val accessToken: String = "",
    @Json(name = "expires_in") val expiresIn: Long = 7200L
)

@JsonClass(generateAdapter = true)
data class GatewayBotResponse(
    val url: String = "",
    val shards: Int = 1
)

@JsonClass(generateAdapter = true)
data class UserDto(
    val id: String = "",
    val username: String = "",
    val avatar: String? = null,
    val bot: Boolean? = null,
    @Json(name = "union_openid") val unionOpenid: String? = null,
    @Json(name = "union_user_account") val unionUserAccount: String? = null
)

@JsonClass(generateAdapter = true)
data class GuildDto(
    val id: String = "",
    val name: String = "",
    val icon: String? = null,
    val owner: Boolean? = null,
    @Json(name = "member_count") val memberCount: Int? = null,
    @Json(name = "max_members") val maxMembers: Int? = null,
    val description: String? = null,
    @Json(name = "joined_at") val joinedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class ChannelDto(
    val id: String = "",
    @Json(name = "guild_id") val guildId: String = "",
    val name: String = "",
    val type: Int = 0, // 0=text, 2=voice, 4=category, 5=live, 10005=app, 10007=forum
    @Json(name = "sub_type") val subType: Int = 0,
    val position: Int = 0,
    @Json(name = "parent_id") val parentId: String? = null
)

@JsonClass(generateAdapter = true)
data class CreateChannelRequest(
    val name: String,
    val type: Int = 0,
    @Json(name = "sub_type") val subType: Int = 0,
    val position: Int = 0,
    @Json(name = "parent_id") val parentId: String? = null
)

@JsonClass(generateAdapter = true)
data class GuildMemberDto(
    val user: UserDto? = null,
    val nick: String? = null,
    val roles: List<String>? = null,
    @Json(name = "joined_at") val joinedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class GuildRoleDto(
    val id: String = "",
    val name: String = "",
    val color: Long = 0L,
    val hoist: Int = 0,
    val number: Int = 0,
    @Json(name = "member_limit") val memberLimit: Int = 0
)

@JsonClass(generateAdapter = true)
data class GuildRolesResponse(
    @Json(name = "guild_id") val guildId: String = "",
    val roles: List<GuildRoleDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class CreateRoleRequest(
    val name: String,
    val color: Long = 0xFF0099FF,
    val hoist: Int = 1
)

@JsonClass(generateAdapter = true)
data class ChannelPermissionDto(
    @Json(name = "channel_id") val channelId: String = "",
    @Json(name = "user_id") val userId: String? = null,
    @Json(name = "role_id") val roleId: String? = null,
    val permissions: String = "0"
)

@JsonClass(generateAdapter = true)
data class UpdateChannelPermissionRequest(
    val add: String? = null,
    val remove: String? = null
)

@JsonClass(generateAdapter = true)
data class ChannelMessageDto(
    val id: String = "",
    @Json(name = "channel_id") val channelId: String = "",
    @Json(name = "guild_id") val guildId: String? = null,
    val content: String? = null,
    val timestamp: String? = null,
    val author: UserDto? = null
)

@JsonClass(generateAdapter = true)
data class MediaInfoDto(
    @Json(name = "file_info") val fileInfo: String
)

@JsonClass(generateAdapter = true)
data class MarkdownParamDto(
    val key: String,
    val values: List<String>
)

@JsonClass(generateAdapter = true)
data class MarkdownPayloadDto(
    val content: String? = null,
    @Json(name = "custom_template_id") val customTemplateId: String? = null,
    val params: List<MarkdownParamDto>? = null
)

@JsonClass(generateAdapter = true)
data class KeyboardButtonRenderDto(
    val label: String,
    @Json(name = "visited_label") val visitedLabel: String? = null,
    val style: Int = 1 // 0=gray, 1=blue
)

@JsonClass(generateAdapter = true)
data class KeyboardActionPermissionDto(
    val type: Int = 2 // 0=specified users, 1=admins, 2=all, 3=specified roles
)

@JsonClass(generateAdapter = true)
data class KeyboardButtonActionDto(
    val type: Int = 2, // 0=link, 1=callback, 2=command
    val permission: KeyboardActionPermissionDto = KeyboardActionPermissionDto(),
    val data: String = "",
    val enter: Boolean = false
)

@JsonClass(generateAdapter = true)
data class KeyboardButtonDto(
    val id: String? = null,
    @Json(name = "render_data") val renderData: KeyboardButtonRenderDto,
    val action: KeyboardButtonActionDto
)

@JsonClass(generateAdapter = true)
data class KeyboardRowDto(
    val buttons: List<KeyboardButtonDto>
)

@JsonClass(generateAdapter = true)
data class KeyboardContentDto(
    val rows: List<KeyboardRowDto>
)

@JsonClass(generateAdapter = true)
data class KeyboardPayloadDto(
    val id: String? = null,
    val content: KeyboardContentDto? = null
)

@JsonClass(generateAdapter = true)
data class ArkObjKvDto(
    val key: String,
    val value: String
)

@JsonClass(generateAdapter = true)
data class ArkObjDto(
    @Json(name = "obj_kv") val objKv: List<ArkObjKvDto>
)

@JsonClass(generateAdapter = true)
data class ArkKvDto(
    val key: String,
    val value: String? = null,
    val obj: List<ArkObjDto>? = null
)

@JsonClass(generateAdapter = true)
data class ArkPayloadDto(
    @Json(name = "template_id") val templateId: Int,
    val kv: List<ArkKvDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class EmbedFieldDto(
    val name: String
)

@JsonClass(generateAdapter = true)
data class EmbedThumbnailDto(
    val url: String
)

@JsonClass(generateAdapter = true)
data class EmbedPayloadDto(
    val title: String? = null,
    val prompt: String? = null,
    val thumbnail: EmbedThumbnailDto? = null,
    val fields: List<EmbedFieldDto>? = null
)

@JsonClass(generateAdapter = true)
data class SendV2MessageRequest(
    val content: String? = null,
    @Json(name = "msg_type") val msgType: Int = 0, // 0=text, 2=markdown, 3=ark, 4=embed, 7=media
    val markdown: MarkdownPayloadDto? = null,
    val keyboard: KeyboardPayloadDto? = null,
    val ark: ArkPayloadDto? = null,
    val media: MediaInfoDto? = null,
    @Json(name = "msg_id") val msgId: String? = null,
    @Json(name = "event_id") val eventId: String? = null,
    @Json(name = "msg_seq") val msgSeq: Int? = null
)

@JsonClass(generateAdapter = true)
data class SendV2MessageResponse(
    val id: String = "",
    val timestamp: String? = null
)

@JsonClass(generateAdapter = true)
data class UploadMediaRequest(
    @Json(name = "file_type") val fileType: Int, // 1=image, 2=video, 3=voice, 4=file
    val url: String,
    @Json(name = "srv_send_msg") val srvSendMsg: Boolean = false
)

@JsonClass(generateAdapter = true)
data class UploadMediaResponse(
    @Json(name = "file_uuid") val fileUuid: String = "",
    @Json(name = "file_info") val fileInfo: String = "",
    val ttl: Int = 0
)

@JsonClass(generateAdapter = true)
data class SendChannelMessageRequest(
    val content: String? = null,
    val markdown: MarkdownPayloadDto? = null,
    val keyboard: KeyboardPayloadDto? = null,
    val ark: ArkPayloadDto? = null,
    val embed: EmbedPayloadDto? = null,
    val image: String? = null,
    @Json(name = "msg_id") val msgId: String? = null,
    @Json(name = "event_id") val eventId: String? = null
)

@JsonClass(generateAdapter = true)
data class CreateDmRequest(
    @Json(name = "recipient_id") val recipientId: String,
    @Json(name = "source_guild_id") val sourceGuildId: String
)

@JsonClass(generateAdapter = true)
data class CreateDmResponse(
    @Json(name = "guild_id") val guildId: String = "",
    @Json(name = "channel_id") val channelId: String = "",
    @Json(name = "create_time") val createTime: String? = null
)

@JsonClass(generateAdapter = true)
data class CreateAnnounceRequest(
    @Json(name = "channel_id") val channelId: String? = null,
    @Json(name = "message_id") val messageId: String? = null
)

@JsonClass(generateAdapter = true)
data class AnnounceDto(
    @Json(name = "guild_id") val guildId: String = "",
    @Json(name = "channel_id") val channelId: String = "",
    @Json(name = "message_id") val messageId: String = ""
)

@JsonClass(generateAdapter = true)
data class ScheduleDto(
    val id: String = "",
    val name: String = "",
    val description: String? = null,
    @Json(name = "start_timestamp") val startTimestamp: String = "",
    @Json(name = "end_timestamp") val endTimestamp: String = "",
    @Json(name = "jump_channel_id") val jumpChannelId: String? = null,
    @Json(name = "remind_type") val remindType: String = "0"
)

@JsonClass(generateAdapter = true)
data class AudioControlRequest(
    @Json(name = "audio_url") val audioUrl: String? = null,
    val text: String? = null,
    val status: Int = 0 // 0=START, 1=PAUSE, 2=RESUME, 3=STOP
)

@JsonClass(generateAdapter = true)
data class InteractionResponseRequest(
    val code: Int = 0 // 0=success, 1=error, 2=frequency limit
)

data class HeartbeatStatus(
    val isKeepAliveActive: Boolean = false,
    val isForegroundServiceRunning: Boolean = false,
    val intervalMs: Long = 41250L,
    val lastSentAt: Long = 0L,
    val lastAckAt: Long = 0L,
    val latencyMs: Long = -1L,
    val heartbeatCount: Long = 0L,
    val missedAckCount: Int = 0,
    val reconnectAttempts: Int = 0,
    val lastSeq: Long = 0L,
    val sessionId: String = ""
)

sealed interface GatewayConnectionState {
    data object Disconnected : GatewayConnectionState
    data object Connecting : GatewayConnectionState
    data class Connected(val sessionId: String, val botName: String) : GatewayConnectionState
    data class DemoMode(val label: String = "本地沙盒体验") : GatewayConnectionState
    data class Reconnecting(val reason: String) : GatewayConnectionState
    data class Error(val message: String) : GatewayConnectionState
}

data class GatewayLogEntry(
    val id: Long = System.nanoTime(),
    val timestamp: Long = System.currentTimeMillis(),
    val direction: String, // "IN", "OUT", "SYS"
    val eventType: String,
    val summary: String
)

sealed interface QQGatewayEvent {
    data class Ready(val sessionId: String, val botUser: UserDto) : QQGatewayEvent
    data class HeartbeatAck(val seq: Long, val latencyMs: Long) : QQGatewayEvent
    data class C2CMessage(
        val msgId: String,
        val userOpenId: String,
        val content: String,
        val timestamp: String
    ) : QQGatewayEvent
    data class GroupAtMessage(
        val msgId: String,
        val groupOpenId: String,
        val authorOpenId: String,
        val content: String,
        val timestamp: String
    ) : QQGatewayEvent
    data class ChannelMessage(
        val msgId: String,
        val guildId: String,
        val channelId: String,
        val authorId: String,
        val authorName: String,
        val authorAvatar: String?,
        val content: String,
        val timestamp: String
    ) : QQGatewayEvent
    data class DirectMessage(
        val msgId: String,
        val guildId: String,
        val channelId: String,
        val authorId: String,
        val authorName: String,
        val content: String,
        val timestamp: String
    ) : QQGatewayEvent
    data class FriendAdded(val userOpenId: String) : QQGatewayEvent
    data class FriendDeleted(val userOpenId: String) : QQGatewayEvent
    data class GroupAdded(val groupOpenId: String) : QQGatewayEvent
    data class GroupRemoved(val groupOpenId: String) : QQGatewayEvent
    data class InteractionCreated(
        val interactionId: String,
        val scene: String,
        val chatType: Int,
        val buttonId: String
    ) : QQGatewayEvent
}
