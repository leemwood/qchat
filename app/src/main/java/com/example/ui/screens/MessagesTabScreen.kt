package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ConversationEntity
import com.example.ui.components.QQAvatar
import com.example.ui.components.QQSearchPill
import com.example.ui.components.formatQQTime
import com.example.ui.theme.QQBlue
import com.example.ui.theme.QQMutedBadge
import com.example.ui.theme.QQPinnedBgDark
import com.example.ui.theme.QQPinnedBgLight
import com.example.ui.theme.QQUnreadRed

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MessagesTabScreen(
    conversations: List<ConversationEntity>,
    isDarkTheme: Boolean,
    onOpenConversation: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleMute: (String) -> Unit,
    onMarkRead: (String) -> Unit,
    onDeleteConversation: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") } // ALL, UNREAD, GROUP, C2C
    var contextTarget by remember { mutableStateOf<ConversationEntity?>(null) }

    val filtered = remember(conversations, searchQuery, filterMode) {
        conversations.filter { conv ->
            val matchQuery = searchQuery.isBlank() ||
                conv.title.contains(searchQuery, ignoreCase = true) ||
                conv.lastMessage.contains(searchQuery, ignoreCase = true)
            val matchType = when (filterMode) {
                "UNREAD" -> conv.unreadCount > 0
                "GROUP" -> conv.type == "GROUP"
                "C2C" -> conv.type == "C2C"
                else -> true
            }
            matchQuery && matchType
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            QQSearchPill(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "搜索消息、群聊、好友"
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                val chips = listOf(
                    "ALL" to "全部",
                    "UNREAD" to "未读",
                    "GROUP" to "群聊",
                    "C2C" to "单聊"
                )
                items(chips) { (key, label) ->
                    val selected = filterMode == key
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) QQBlue.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .height(34.dp)
                            .clickable { filterMode = key }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) QQBlue else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.ChatBubbleOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "暂无匹配会话",
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "点击右上角 + 发起群聊或从联系人中开启单聊",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(filtered, key = { it.id }) { conv ->
                    val rowBg = when {
                        conv.isPinned && isDarkTheme -> QQPinnedBgDark
                        conv.isPinned -> QQPinnedBgLight
                        else -> MaterialTheme.colorScheme.surface
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(rowBg)
                            .combinedClickable(
                                onClick = { onOpenConversation(conv.id) },
                                onLongClick = { contextTarget = conv }
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("conversation_item_${conv.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        QQAvatar(
                            title = conv.title,
                            avatarUrl = conv.avatarUrl,
                            seed = conv.avatarSeed,
                            size = 52.dp,
                            isGroup = conv.type == "GROUP",
                            isChannel = conv.type == "CHANNEL",
                            isOnline = if (conv.type == "C2C") true else null
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = conv.title,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (conv.isPinned) {
                                    Icon(
                                        imageVector = Icons.Filled.PushPin,
                                        contentDescription = "已置顶",
                                        tint = QQBlue.copy(alpha = 0.7f),
                                        modifier = Modifier
                                            .padding(horizontal = 4.dp)
                                            .size(13.dp)
                                    )
                                }
                                Text(
                                    text = formatQQTime(conv.lastTimestamp),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (conv.type == "GROUP" || conv.type == "CHANNEL") {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = if (conv.type == "GROUP") {
                                            QQBlue.copy(alpha = 0.12f)
                                        } else {
                                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
                                        },
                                        modifier = Modifier.padding(end = 6.dp)
                                    ) {
                                        Text(
                                            text = if (conv.type == "GROUP") "群" else "频道",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (conv.type == "GROUP") QQBlue else MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = conv.lastMessage,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (conv.isMuted) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsOff,
                                        contentDescription = "免打扰",
                                        tint = QQMutedBadge,
                                        modifier = Modifier
                                            .padding(start = 6.dp)
                                            .size(15.dp)
                                    )
                                }
                                if (conv.unreadCount > 0) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (conv.isMuted) QQMutedBadge else QQUnreadRed)
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (conv.unreadCount > 99) "99+" else conv.unreadCount.toString(),
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        modifier = Modifier.padding(start = 80.dp)
                    )
                }
            }
        }
    }

    contextTarget?.let { target ->
        ModalBottomSheet(onDismissRequest = { contextTarget = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = target.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SheetActionItem(
                    icon = Icons.Filled.PushPin,
                    label = if (target.isPinned) "取消置顶" else "置顶该聊天",
                    onClick = {
                        onTogglePin(target.id)
                        contextTarget = null
                    }
                )
                SheetActionItem(
                    icon = Icons.Filled.DoneAll,
                    label = "标为已读",
                    onClick = {
                        onMarkRead(target.id)
                        contextTarget = null
                    }
                )
                SheetActionItem(
                    icon = Icons.Filled.NotificationsOff,
                    label = if (target.isMuted) "关闭消息免打扰" else "开启消息免打扰",
                    onClick = {
                        onToggleMute(target.id)
                        contextTarget = null
                    }
                )
                SheetActionItem(
                    icon = Icons.Filled.DeleteOutline,
                    label = "删除该聊天",
                    tint = QQUnreadRed,
                    onClick = {
                        onDeleteConversation(target.id)
                        contextTarget = null
                    }
                )
            }
        }
    }
}

@Composable
private fun SheetActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(text = label, fontSize = 15.sp, color = tint)
    }
}
