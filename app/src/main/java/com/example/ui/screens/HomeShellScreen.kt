package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MainViewModel
import com.example.ui.components.QQDrawerContent
import com.example.ui.components.QQTopBar
import com.example.ui.theme.QQBlue
import com.example.ui.theme.QQUnreadRed
import kotlinx.coroutines.launch

private data class QQTabItem(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

@Composable
fun HomeShellScreen(
    viewModel: MainViewModel,
    onOpenChat: (String) -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenGatewayLogs: () -> Unit,
    onLogout: () -> Unit
) {
    val session by viewModel.sessionState.collectAsStateWithLifecycle()
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val heartbeatStatus by viewModel.heartbeatStatus.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val friendGroups by viewModel.friendGroups.collectAsStateWithLifecycle()
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val guilds by viewModel.guilds.collectAsStateWithLifecycle()
    val logs by viewModel.gatewayLogs.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var showAddFriendDialog by remember { mutableStateOf(false) }
    var showNewGroupDialog by remember { mutableStateOf(false) }

    val totalUnread = remember(conversations) {
        conversations.filter { !it.isMuted }.sumOf { it.unreadCount }
    }

    val tabs = listOf(
        QQTabItem("消息", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, "tab_messages"),
        QQTabItem("频道", Icons.Filled.Tag, Icons.Outlined.Tag, "tab_channels"),
        QQTabItem("联系人", Icons.Filled.Contacts, Icons.Outlined.Contacts, "tab_contacts"),
        QQTabItem("动态", Icons.Filled.Explore, Icons.Outlined.Explore, "tab_moments")
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.fillMaxWidth(0.82f)) {
                QQDrawerContent(
                    session = session,
                    connectionState = connectionState,
                    onStatusSelected = { viewModel.updateOnlineStatus(it) },
                    onBioChanged = { viewModel.updateBio(it) },
                    onToggleDarkTheme = { viewModel.setDarkTheme(it) },
                    onOpenGatewayLogs = {
                        scope.launch { drawerState.close() }
                        onOpenGatewayLogs()
                    },
                    onOpenQrScanner = {
                        scope.launch { drawerState.close() }
                        onOpenQrScanner()
                    },
                    onLogout = {
                        scope.launch { drawerState.close() }
                        viewModel.logout(onLogout)
                    }
                )
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 680.dp

            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    QQTopBar(
                        title = tabs[selectedTab].title,
                        session = session,
                        connectionState = connectionState,
                        heartbeatStatus = heartbeatStatus,
                        onAvatarClick = { scope.launch { drawerState.open() } },
                        onAddFriendClick = { showAddFriendDialog = true },
                        onNewGroupClick = { showNewGroupDialog = true },
                        onScanQrClick = onOpenQrScanner,
                        onOpenGatewayLogs = onOpenGatewayLogs
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars,
                            tonalElevation = 3.dp
                        ) {
                            tabs.forEachIndexed { index, item ->
                                val selected = selectedTab == index
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { selectedTab = index },
                                    icon = {
                                        if (index == 0 && totalUnread > 0) {
                                            BadgedBox(
                                                badge = {
                                                    Badge(containerColor = QQUnreadRed) {
                                                        Text(
                                                            text = if (totalUnread > 99) "99+" else totalUnread.toString(),
                                                            fontSize = 10.sp
                                                        )
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = item.title
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.title
                                            )
                                        }
                                    },
                                    label = { Text(item.title, fontSize = 11.sp) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = QQBlue,
                                        selectedTextColor = QQBlue,
                                        indicatorColor = QQBlue.copy(alpha = 0.12f)
                                    ),
                                    modifier = Modifier.testTag(item.tag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            tabs.forEachIndexed { index, item ->
                                val selected = selectedTab == index
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { selectedTab = index },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.title
                                        )
                                    },
                                    label = { Text(item.title) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = QQBlue,
                                        selectedTextColor = QQBlue,
                                        indicatorColor = QQBlue.copy(alpha = 0.12f)
                                    ),
                                    modifier = Modifier.testTag(item.tag)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        when (selectedTab) {
                            0 -> MessagesTabScreen(
                                conversations = conversations,
                                isDarkTheme = session.darkTheme,
                                onOpenConversation = onOpenChat,
                                onTogglePin = { viewModel.togglePinConversation(it) },
                                onToggleMute = { viewModel.toggleMuteConversation(it) },
                                onMarkRead = { viewModel.markConversationRead(it) },
                                onDeleteConversation = { viewModel.deleteConversation(it) }
                            )
                            1 -> ChannelsTabScreen(
                                guilds = guilds,
                                viewModel = viewModel,
                                onOpenChannelChat = { guild, channel ->
                                    viewModel.openChannelChat(guild, channel, onOpenChat)
                                }
                            )
                            2 -> ContactsTabScreen(
                                friendGroups = friendGroups,
                                contacts = contacts,
                                groupConversations = conversations.filter { it.type == "GROUP" },
                                onToggleGroupExpanded = { viewModel.toggleGroupExpanded(it) },
                                onOpenContactChat = { contact ->
                                    viewModel.openC2CChat(contact, onOpenChat)
                                },
                                onOpenGroupChat = { grp -> onOpenChat(grp.id) },
                                onAddFriendClick = { showAddFriendDialog = true },
                                onNewGroupClick = { showNewGroupDialog = true },
                                onUpdateFriend = { c, remark, grpId, special ->
                                    viewModel.updateFriend(c, remark, grpId, special)
                                },
                                onDeleteFriend = { viewModel.deleteFriend(it) }
                            )
                            3 -> MomentsTabScreen(
                                session = session,
                                connectionState = connectionState,
                                heartbeatStatus = heartbeatStatus,
                                recentLogs = logs,
                                onTriggerHeartbeat = { viewModel.triggerManualHeartbeat() },
                                onToggleKeepAliveService = { viewModel.setKeepAliveService(it) },
                                onNavigateToChannels = { selectedTab = 1 },
                                onOpenGatewayLogs = onOpenGatewayLogs,
                                onOpenQrScanner = onOpenQrScanner,
                                onNewGroupClick = { showNewGroupDialog = true }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddFriendDialog) {
        var openId by remember { mutableStateOf("") }
        var nickname by remember { mutableStateOf("") }
        var remark by remember { mutableStateOf("") }
        var isBot by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddFriendDialog = false },
            title = { Text("添加 QQ 好友 / 机器人") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = openId,
                        onValueChange = { openId = it },
                        label = { Text("用户 OpenID / QQ号") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nickname,
                        onValueChange = { nickname = it },
                        label = { Text("好友昵称") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = remark,
                        onValueChange = { remark = it },
                        label = { Text("备注名 (可选)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("标记为机器人账号", fontSize = 14.sp)
                        Switch(
                            checked = isBot,
                            onCheckedChange = { isBot = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = QQBlue)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (openId.isNotBlank()) {
                            viewModel.addFriend(
                                openId = openId,
                                nickname = nickname,
                                remark = remark,
                                groupId = if (isBot) "grp_bots" else "grp_friends",
                                isBot = isBot
                            )
                            showAddFriendDialog = false
                        }
                    }
                ) {
                    Text("添加", color = QQBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddFriendDialog = false }) { Text("取消") }
            }
        )
    }

    if (showNewGroupDialog) {
        var groupOpenId by remember { mutableStateOf("") }
        var groupName by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showNewGroupDialog = false },
            title = { Text("新建 / 接入 QQ 群聊") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = groupOpenId,
                        onValueChange = { groupOpenId = it },
                        label = { Text("群 OpenID (group_openid)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it },
                        label = { Text("群聊名称") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (groupOpenId.isNotBlank()) {
                            viewModel.openGroupChat(groupOpenId, groupName) { convId ->
                                onOpenChat(convId)
                            }
                            showNewGroupDialog = false
                        }
                    }
                ) {
                    Text("创建并进入", color = QQBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewGroupDialog = false }) { Text("取消") }
            }
        )
    }
}
