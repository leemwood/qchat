package com.example.qqsdk

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface QQAuthApi {
    @POST("app/getAppAccessToken")
    suspend fun getAppAccessToken(@Body request: AccessTokenRequest): AccessTokenResponse
}

interface QQOpenApi {
    @GET("users/@me")
    suspend fun getBotMe(): UserDto

    @GET("gateway/bot")
    suspend fun getGatewayBot(): GatewayBotResponse

    @GET("users/@me/guilds")
    suspend fun getGuilds(
        @Query("limit") limit: Int = 50
    ): List<GuildDto>

    @GET("guilds/{guild_id}/channels")
    suspend fun getChannels(
        @Path("guild_id") guildId: String
    ): List<ChannelDto>

    @GET("channels/{channel_id}")
    suspend fun getChannel(
        @Path("channel_id") channelId: String
    ): ChannelDto

    @GET("guilds/{guild_id}/members")
    suspend fun getGuildMembers(
        @Path("guild_id") guildId: String,
        @Query("limit") limit: Int = 50
    ): List<GuildMemberDto>

    // C2C Single Chat Messages & Media & Recall
    @POST("v2/users/{openid}/messages")
    suspend fun sendC2CMessage(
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

    // Group Chat Messages & Media & Recall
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

    // Guild Channel Messages & Recall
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

    // Interaction Callback (Inline Keyboard / Button Click ACK)
    @PUT("interactions/{interaction_id}")
    suspend fun respondInteraction(
        @Path("interaction_id") interactionId: String,
        @Body body: InteractionResponseRequest
    ): Response<Unit>
}
