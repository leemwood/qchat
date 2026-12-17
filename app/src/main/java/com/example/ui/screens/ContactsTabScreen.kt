package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ContactEntity
import com.example.data.ConversationEntity
import com.example.data.FriendGroupEntity
import com.example.ui.components.QQAvatar
import com.example.ui.components.QQSearchPill
import com.example.ui.theme.QQBlue
import com.example.ui.theme.QQUnreadRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsTabScreen(
    friendGroups: List<FriendGroupEntity>,
    contacts: List<ContactEntity>,
    groupConversations: List<ConversationEntity>,
    onToggleGroupExpanded: (FriendGroupEntity) -> Unit,
    onOpenContactChat: (ContactEntity) -> Unit,
    onOpenGroupChat: (ConversationEntity) -> Unit,
    onAddFriendClick: () -> Unit,
    onNewGroupClick: () -> Unit,
    onUpdateFriend: (ContactEntity, String, String, Boolean) -> Unit,
    onDeleteFriend: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var subTab by remember { mutableIntStateOf(0) } // 0: 分组, 1: 好友, 2: 群聊, 3: 机器人
    var selectedContact by remember { mutableStateOf<ContactEntity?>(null) }
    var showEditContactDialog by remember { mutableStateOf<ContactEntity?>(null) }

    val filteredContacts = remember(contacts, searchQuery) {
        contacts.filter {
            searchQuery.isBlank() ||
                it.nickname.contains(searchQuery, true) ||
                it.remark.contains(searchQuery, true) ||
                it.openId.contains(searchQuery, true)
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
                placeholder = "搜索好友、备注、OpenID、群聊"
            )
        }

        // Top QQ Entries: 新朋友 / 添加好友 & 群通知 / 新建群聊
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clickable(onClick = onAddFriendClick)
                .padding(horizontal = 16.dp)
                .testTag("contacts_add_friend_row"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = QQBlue, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text("添加 QQ 好友 / 机器人 OpenID", fontSize = 15.sp, modifier = Modifier.weight(1f))
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clickable(onClick = onNewGroupClick)
                .padding(horizontal = 16.dp)
                .testTag("contacts_add_group_row"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Groups, contentDescription = null, tint = QQBlue, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text("新建 / 接入 QQ 群聊会话", fontSize = 15.sp, modifier = Modifier.weight(1f))
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        HorizontalDivider(thickness = 6.dp, color = MaterialTheme.colorScheme.background)

        // Sub-Tabs: 分组 | 好友 | 群聊 | 机器人
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            listOf("分组", "好友", "群聊", "机器人").forEachIndexed { idx, label ->
                val selected = subTab == idx
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { subTab = idx }
                        .padding(vertical = 4.dp)
                        .testTag("contacts_subtab_$idx")
                ) {
                    Text(
                        text = label,
                        fontSize = 15.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) QQBlue else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (selected) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height(3.dp)
                                .background(QQBlue, RoundedCornerShape(2.dp))
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            when (subTab) {
                0 -> { // Expandable Friend Groups
                    friendGroups.forEach { group ->
                        val members = filteredContacts.filter {
                            if (group.id == "grp_special") it.isSpecialCare || it.groupId == group.id
                            else it.groupId == group.id
                        }
                        val onlineCount = members.count { it.isOnline }
                        item(key = "grp_${group.id}") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clickable { onToggleGroupExpanded(group) }
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (group.isExpanded) {
                                        Icons.Filled.ExpandMore
                                    } else {
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = group.name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "$onlineCount/${members.size}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        item(key = "grp_items_${group.id}") {
                            AnimatedVisibility(visible = group.isExpanded) {
                                Column {
                                    members.forEach { contact ->
                                        ContactRowItem(
                                            contact = contact,
                                            onClick = { selectedContact = contact }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> { // All Friends Flat
                    items(filteredContacts, key = { it.openId }) { contact ->
                        ContactRowItem(
                            contact = contact,
                            onClick = { selectedContact = contact }
                        )
                    }
                }
                2 -> { // Groups
                    val filteredGroups = groupConversations.filter {
                        searchQuery.isBlank() || it.title.contains(searchQuery, true) || it.targetId.contains(searchQuery, true)
                    }
                    items(filteredGroups, key = { it.id }) { grp ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenGroupChat(grp) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            QQAvatar(
                                title = grp.title,
                                seed = grp.avatarSeed,
                                size = 46.dp,
                                isGroup = true
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(grp.title, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    text = "群 OpenID: ${grp.targetId} · ${grp.memberCount}人",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            modifier = Modifier.padding(start = 74.dp)
                        )
                    }
                }
                3 -> { // Bots
                    val bots = filteredContacts.filter { it.isBot }
                    items(bots, key = { it.openId }) { bot ->
                        ContactRowItem(
                            contact = bot,
                            onClick = { selectedContact = bot }
                        )
                    }
                }
            }
        }
    }

    // Friend Profile Bottom Sheet
    selectedContact?.let { contact ->
        ModalBottomSheet(onDismissRequest = { selectedContact = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    QQAvatar(
                        title = contact.remark.ifBlank { contact.nickname },
                        avatarUrl = contact.avatarUrl,
                        seed = contact.avatarSeed,
                        size = 64.dp,
                        isBot = contact.isBot,
                        isOnline = contact.isOnline
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = contact.remark.ifBlank { contact.nickname },
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (contact.isSpecialCare) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = "特别关心",
                                    tint = QQUnreadRed,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        if (contact.remark.isNotBlank()) {
                            Text(
                                text = "昵称：${contact.nickname}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "OpenID：${contact.openId}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "个性签名：${contact.signature}",
                        fontSize = 13.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            showEditContactDialog = contact
                            selectedContact = null
                        },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("设置备注与分组")
                    }
                    Button(
                        onClick = {
                            val c = contact
                            selectedContact = null
                            onOpenContactChat(c)
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = QQBlue),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("friend_send_message_button")
                    ) {
                        Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("发消息")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                TextButton(
                    onClick = {
                        onDeleteFriend(contact.openId)
                        selectedContact = null
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = QQUnreadRed, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("删除好友", color = QQUnreadRed)
                }
            }
        }
    }

    showEditContactDialog?.let { contact ->
        var remark by remember { mutableStateOf(contact.remark) }
        var groupId by remember { mutableStateOf(contact.groupId) }
        var specialCare by remember { mutableStateOf(contact.isSpecialCare) }

        AlertDialog(
            onDismissRequest = { showEditContactDialog = null },
            title = { Text("管理好友 · ${contact.nickname}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = remark,
                        onValueChange = { remark = it },
                        label = { Text("备注名") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("选择分组：", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    friendGroups.filter { it.id != "grp_special" }.forEach { grp ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { groupId = grp.id }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (groupId == grp.id) QQBlue.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = grp.name,
                                    color = if (groupId == grp.id) QQBlue else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (groupId == grp.id) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("设为特别关心", fontSize = 14.sp)
                        Switch(
                            checked = specialCare,
                            onCheckedChange = { specialCare = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = QQBlue)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateFriend(contact, remark, groupId, specialCare)
                        showEditContactDialog = null
                    }
                ) {
                    Text("保存", color = QQBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditContactDialog = null }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun ContactRowItem(
    contact: ContactEntity,
    onClick: () -> Unit
) {
    val displayName = contact.remark.ifBlank { contact.nickname }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        QQAvatar(
            title = displayName,
            avatarUrl = contact.avatarUrl,
            seed = contact.avatarSeed,
            size = 44.dp,
            isBot = contact.isBot,
            isOnline = contact.isOnline
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = displayName,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (contact.isBot) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(shape = RoundedCornerShape(4.dp), color = QQBlue) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Icon(
                                Icons.Filled.SmartToy,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("BOT", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "[${contact.statusLabel}] ${contact.signature}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
        modifier = Modifier.padding(start = 72.dp)
    )
}
