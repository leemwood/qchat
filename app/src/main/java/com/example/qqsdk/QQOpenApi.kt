package com.example.qqsdk

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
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

    @GET("guilds/{guild_id}/members")
    suspend fun getGuildMembers(
        @Path("guild_id") guildId: String,
        @Query("limit") limit: Int = 50
    ): List<GuildMemberDto>

    @POST("v2/users/{openid}/messages")
    suspend fun sendC2CMessage(
        @Path("openid") openId: String,
        @Body body: SendV2MessageRequest
    ): SendV2MessageResponse

    @POST("v2/groups/{group_openid}/messages")
    suspend fun sendGroupMessage(
        @Path("group_openid") groupOpenId: String,
        @Body body: SendV2MessageRequest
    ): SendV2MessageResponse

    @POST("channels/{channel_id}/messages")
    suspend fun sendChannelMessage(
        @Path("channel_id") channelId: String,
        @Body body: SendChannelMessageRequest
    ): ChannelMessageDto

    @POST("users/@me/dms")
    suspend fun createDirectMessage(
        @Body body: CreateDmRequest
    ): CreateDmResponse

    @POST("dms/{guild_id}/messages")
    suspend fun sendDirectMessage(
        @Path("guild_id") guildId: String,
        @Body body: SendChannelMessageRequest
    ): ChannelMessageDto
}
