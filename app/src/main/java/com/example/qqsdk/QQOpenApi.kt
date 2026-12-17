package com.example.qqsdk

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface QQAuthApi {
    @POST("app/getAppAccessToken")
    suspend fun getAppAccessToken(@Body request: AccessTokenRequest): AccessTokenResponse
}

/**
 * Official QQ Bot Open Platform API v2 REST interface
 * Ref: https://bot.q.qq.com/wiki/develop/api-v2/server-inter/message/overview.html
 */
interface QQOpenApi {
    // Bot & Gateway
    @GET("users/@me")
    suspend fun getBotMe(): UserDto

    @GET("gateway")
    suspend fun getGateway(): GatewayBotResponse

    @GET("gateway/bot")
    suspend fun getGatewayBot(): GatewayBotResponse

    @GET("v2/users/{openid}/info")
    suspend fun getC2CUserInfo(
        @Path("openid") openId: String
    ): UserDto

    // Guilds & Channels
    @GET("users/@me/guilds")
    suspend fun getGuilds(
        @Query("limit") limit: Int = 50
    ): List<GuildDto>

    @GET("guilds/{guild_id}")
    suspend fun getGuild(
        @Path("guild_id") guildId: String
    ): GuildDto

    @GET("guilds/{guild_id}/channels")
    suspend fun getChannels(
        @Path("guild_id") guildId: String
    ): List<ChannelDto>

    @POST("guilds/{guild_id}/channels")
    suspend fun createChannel(
        @Path("guild_id") guildId: String,
        @Body body: CreateChannelRequest
    ): ChannelDto

    @GET("channels/{channel_id}")
    suspend fun getChannel(
        @Path("channel_id") channelId: String
    ): ChannelDto

    @PATCH("channels/{channel_id}")
    suspend fun updateChannel(
        @Path("channel_id") channelId: String,
        @Body body: CreateChannelRequest
    ): ChannelDto

    @DELETE("channels/{channel_id}")
    suspend fun deleteChannel(
        @Path("channel_id") channelId: String
    ): Response<Unit>

    // Guild Members & Roles & Permissions
    @GET("guilds/{guild_id}/members")
    suspend fun getGuildMembers(
        @Path("guild_id") guildId: String,
        @Query("limit") limit: Int = 50
    ): List<GuildMemberDto>

    @GET("guilds/{guild_id}/roles")
    suspend fun getGuildRoles(
        @Path("guild_id") guildId: String
    ): GuildRolesResponse

    @POST("guilds/{guild_id}/roles")
    suspend fun createGuildRole(
        @Path("guild_id") guildId: String,
        @Body body: CreateRoleRequest
    ): GuildRoleDto

    @PUT("guilds/{guild_id}/members/{user_id}/roles/{role_id}")
    suspend fun addMemberRole(
        @Path("guild_id") guildId: String,
        @Path("user_id") userId: String,
        @Path("role_id") roleId: String
    ): Response<Unit>

    @DELETE("guilds/{guild_id}/members/{user_id}/roles/{role_id}")
    suspend fun removeMemberRole(
        @Path("guild_id") guildId: String,
        @Path("user_id") userId: String,
        @Path("role_id") roleId: String
    ): Response<Unit>

    @GET("channels/{channel_id}/members/{user_id}/permissions")
    suspend fun getChannelMemberPermissions(
        @Path("channel_id") channelId: String,
        @Path("user_id") userId: String
    ): ChannelPermissionDto

    @PUT("channels/{channel_id}/members/{user_id}/permissions")
    suspend fun updateChannelMemberPermissions(
        @Path("channel_id") channelId: String,
        @Path("user_id") userId: String,
        @Body body: UpdateChannelPermissionRequest
    ): Response<Unit>

    // C2C Single Chat Messages, Media Upload & Recall
    @POST("v2/users/{openid}/messages")
    suspend fun sendC2CMessage(
        @Path("openid") openId: String,
        @Body body: SendV2MessageRequest
    ): SendV2MessageResponse

    @POST("v2/users/{openid}/stream_messages")
    suspend fun sendC2CStreamMessage(
        @Path("openid") openId: String,
        @Body body: SendV2MessageRequest
    ): SendV2MessageResponse

    @POST("v2/users/{openid}/files")
    suspend fun uploadC2CMedia(
        @Path("openid") openId: String,
        @Body body: UploadMediaRequest
    ): UploadMediaResponse

    @DELETE("v2/users/{openid}/messages/{message_id}")
    suspend fun recallC2CMessage(
        @Path("openid") openId: String,
        @Path("message_id") messageId: String
    ): Response<Unit>

    // Group Chat Messages, Media Upload & Recall
    @POST("v2/groups/{group_openid}/messages")
    suspend fun sendGroupMessage(
        @Path("group_openid") groupOpenId: String,
        @Body body: SendV2MessageRequest
    ): SendV2MessageResponse

    @POST("v2/groups/{group_openid}/files")
    suspend fun uploadGroupMedia(
        @Path("group_openid") groupOpenId: String,
        @Body body: UploadMediaRequest
    ): UploadMediaResponse

    @DELETE("v2/groups/{group_openid}/messages/{message_id}")
    suspend fun recallGroupMessage(
        @Path("group_openid") groupOpenId: String,
        @Path("message_id") messageId: String
    ): Response<Unit>

    // Guild Channel Messages, Pins, Reactions & Recall
    @GET("channels/{channel_id}/messages/{message_id}")
    suspend fun getChannelMessage(
        @Path("channel_id") channelId: String,
        @Path("message_id") messageId: String
    ): ChannelMessageDto

    @POST("channels/{channel_id}/messages")
    suspend fun sendChannelMessage(
        @Path("channel_id") channelId: String,
        @Body body: SendChannelMessageRequest
    ): ChannelMessageDto

    @DELETE("channels/{channel_id}/messages/{message_id}")
    suspend fun recallChannelMessage(
        @Path("channel_id") channelId: String,
        @Path("message_id") messageId: String,
        @Query("hidetip") hideTip: Boolean = false
    ): Response<Unit>

    @PUT("channels/{channel_id}/messages/{message_id}/reactions/{type}/{id}")
    suspend fun addMessageReaction(
        @Path("channel_id") channelId: String,
        @Path("message_id") messageId: String,
        @Path("type") emojiType: Int,
        @Path("id") emojiId: String
    ): Response<Unit>

    @DELETE("channels/{channel_id}/messages/{message_id}/reactions/{type}/{id}")
    suspend fun removeMessageReaction(
        @Path("channel_id") channelId: String,
        @Path("message_id") messageId: String,
        @Path("type") emojiType: Int,
        @Path("id") emojiId: String
    ): Response<Unit>

    @PUT("channels/{channel_id}/pins/{message_id}")
    suspend fun pinChannelMessage(
        @Path("channel_id") channelId: String,
        @Path("message_id") messageId: String
    ): Response<Unit>

    @DELETE("channels/{channel_id}/pins/{message_id}")
    suspend fun unpinChannelMessage(
        @Path("channel_id") channelId: String,
        @Path("message_id") messageId: String
    ): Response<Unit>

    // Channel Direct Messages (DMS)
    @POST("users/@me/dms")
    suspend fun createDirectMessage(
        @Body body: CreateDmRequest
    ): CreateDmResponse

    @POST("dms/{guild_id}/messages")
    suspend fun sendDirectMessage(
        @Path("guild_id") guildId: String,
        @Body body: SendChannelMessageRequest
    ): ChannelMessageDto

    @DELETE("dms/{guild_id}/messages/{message_id}")
    suspend fun recallDirectMessage(
        @Path("guild_id") guildId: String,
        @Path("message_id") messageId: String,
        @Query("hidetip") hideTip: Boolean = false
    ): Response<Unit>

    // Guild Announces, Schedules & Audio/Mic
    @POST("guilds/{guild_id}/announces")
    suspend fun createAnnounce(
        @Path("guild_id") guildId: String,
        @Body body: CreateAnnounceRequest
    ): AnnounceDto

    @DELETE("guilds/{guild_id}/announces/{message_id}")
    suspend fun deleteAnnounce(
        @Path("guild_id") guildId: String,
        @Path("message_id") messageId: String
    ): Response<Unit>

    @GET("channels/{channel_id}/schedules")
    suspend fun getSchedules(
        @Path("channel_id") channelId: String
    ): List<ScheduleDto>

    @POST("channels/{channel_id}/schedules")
    suspend fun createSchedule(
        @Path("channel_id") channelId: String,
        @Body body: ScheduleDto
    ): ScheduleDto

    @POST("channels/{channel_id}/audio")
    suspend fun controlAudio(
        @Path("channel_id") channelId: String,
        @Body body: AudioControlRequest
    ): Response<Unit>

    @PUT("channels/{channel_id}/mic")
    suspend fun botMicOn(
        @Path("channel_id") channelId: String
    ): Response<Unit>

    @DELETE("channels/{channel_id}/mic")
    suspend fun botMicOff(
        @Path("channel_id") channelId: String
    ): Response<Unit>

    // Interaction Callback (Inline Keyboard / Button Click ACK)
    @PUT("interactions/{interaction_id}")
    suspend fun respondInteraction(
        @Path("interaction_id") interactionId: String,
        @Body body: InteractionResponseRequest
    ): Response<Unit>
}
