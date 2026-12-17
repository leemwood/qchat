package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String, // e.g. c2c_<openId>, group_<groupOpenId>, channel_<channelId>
    val type: String, // C2C, GROUP, CHANNEL, DM
    val targetId: String,
    val title: String,
    val subtitle: String = "",
    val avatarUrl: String? = null,
    val avatarSeed: Int = 0,
    val lastMessage: String = "",
    val lastTimestamp: Long = System.currentTimeMillis(),
    val unreadCount: Int = 0,
    val isPinned: Boolean = false,
    val isMuted: Boolean = false,
    val lastIncomingMsgId: String? = null,
    val memberCount: Int = 0
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val senderId: String,
    val senderName: String,
    val senderRole: String = "", // "", "群主", "管理员", "BOT"
    val isFromSelf: Boolean,
    val content: String,
    val imageUri: String? = null,
    val quoteSender: String? = null,
    val quoteContent: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "SENT", // SENDING, SENT, FAILED
    val serverMsgId: String? = null
)

@Entity(tableName = "friend_groups")
data class FriendGroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sortOrder: Int = 0,
    val isExpanded: Boolean = true
)

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey val openId: String,
    val nickname: String,
    val remark: String = "",
    val signature: String = "这个人很懒，什么都没有留下",
    val statusLabel: String = "在线",
    val isOnline: Boolean = true,
    val groupId: String = "grp_friends",
    val isSpecialCare: Boolean = false,
    val isBot: Boolean = false,
    val avatarUrl: String? = null,
    val avatarSeed: Int = 0
)

@Entity(tableName = "guilds")
data class GuildEntity(
    @PrimaryKey val id: String,
    val name: String,
    val iconUrl: String? = null,
    val memberCount: Int = 0,
    val description: String = "",
    val isOwner: Boolean = false
)

@Entity(tableName = "channels")
data class ChannelEntity(
    @PrimaryKey val id: String,
    val guildId: String,
    val name: String,
    val type: Int = 0, // 0=Text, 2=Voice, 4=Category, 5=Live, 10007=Forum
    val position: Int = 0,
    val unreadCount: Int = 0
)
