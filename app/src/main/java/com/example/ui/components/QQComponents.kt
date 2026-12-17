package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.SessionState
import com.example.qqsdk.GatewayConnectionState
import com.example.qqsdk.HeartbeatStatus
import com.example.ui.theme.QQBlue
import com.example.ui.theme.QQBusyOrange
import com.example.ui.theme.QQChannelAccent
import com.example.ui.theme.QQCyanAccent
import com.example.ui.theme.QQOnlineGreen
import com.example.ui.theme.QQUnreadRed
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val avatarPalettes = listOf(
    listOf(Color(0xFF0099FF), Color(0xFF33D6FF)),
    listOf(Color(0xFF5865F2), Color(0xFF8C9EFF)),
    listOf(Color(0xFF00B894), Color(0xFF55EFC4)),
    listOf(Color(0xFFFF7675), Color(0xFFFAB1A0)),
    listOf(Color(0xFFFD9644), Color(0xFFFED330)),
    listOf(Color(0xFFA55EEA), Color(0xFFD1A3FF))
)

@Composable
fun QQAvatar(
    title: String,
    avatarUrl: String? = null,
    seed: Int = 0,
    size: Dp = 48.dp,
    isGroup: Boolean = false,
    isChannel: Boolean = false,
    isBot: Boolean = false,
    isOnline: Boolean? = null,
    useDefaultMascot: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = avatarPalettes[abs(seed) % avatarPalettes.size]
    val shape = if (isChannel) RoundedCornerShape(14.dp) else CircleShape

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(Brush.linearGradient(palette)),
            contentAlignment = Alignment.Center
        ) {
            when {
                !avatarUrl.isNullOrBlank() -> {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                useDefaultMascot -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_avatar_bot_default_1797516356440),
                        contentDescription = title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                isGroup -> {
                    Icon(
                        imageVector = Icons.Filled.Groups,
                        contentDescription = title,
                        tint = Color.White,
                        modifier = Modifier.size(size * 0.54f)
                    )
                }
                isChannel -> {
                    Icon(
                        imageVector = Icons.Filled.Tag,
                        contentDescription = title,
                        tint = Color.White,
                        modifier = Modifier.size(size * 0.54f)
                    )
                }
                isBot -> {
                    Icon(
                        imageVector = Icons.Filled.SmartToy,
                        contentDescription = title,
                        tint = Color.White,
                        modifier = Modifier.size(size * 0.52f)
                    )
                }
                else -> {
                    Text(
                        text = title.trim().take(1).uppercase().ifBlank { "Q" },
                        color = Color.White,
                        fontSize = (size.value * 0.40f).sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (isOnline == true) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 1.dp, y = 1.dp)
                    .size(size * 0.28f)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(QQOnlineGreen)
                )
            }
        }
    }
}

@Composable
fun QQTopBar(
    title: String,
    session: SessionState,
    connectionState: GatewayConnectionState,
    heartbeatStatus: HeartbeatStatus = HeartbeatStatus(),
    onAvatarClick: () -> Unit,
    onAddFriendClick: () -> Unit,
    onNewGroupClick: () -> Unit,
    onScanQrClick: () -> Unit,
    onOpenGatewayLogs: () -> Unit
) {
    var showPlusMenu by remember { mutableStateOf(false) }

    val statusDotColor = when (connectionState) {
        is GatewayConnectionState.Connected -> QQOnlineGreen
        is GatewayConnectionState.DemoMode -> QQCyanAccent
        is GatewayConnectionState.Connecting,
        is GatewayConnectionState.Reconnecting -> QQBusyOrange
        is GatewayConnectionState.Error -> QQUnreadRed
        GatewayConnectionState.Disconnected -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val rttBadge = if (heartbeatStatus.latencyMs >= 0L) " · ${heartbeatStatus.latencyMs}ms ♥" else ""
    val statusSubtext = when (connectionState) {
        is GatewayConnectionState.Connected -> "${session.onlineStatus} · API v2$rttBadge"
        is GatewayConnectionState.DemoMode -> "${session.onlineStatus} · 沙盒保活$rttBadge"
        is GatewayConnectionState.Connecting -> "网关连接中..."
        is GatewayConnectionState.Reconnecting -> "重连中 (#${heartbeatStatus.reconnectAttempts})..."
        is GatewayConnectionState.Error -> "连接异常"
        GatewayConnectionState.Disconnected -> "未连接"
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onAvatarClick)
                    .testTag("top_avatar_drawer_button"),
                contentAlignment = Alignment.Center
            ) {
                QQAvatar(
                    title = session.botName,
                    avatarUrl = session.botAvatar,
                    size = 36.dp,
                    useDefaultMascot = session.botAvatar.isNullOrBlank(),
                    isOnline = true
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(onClick = onOpenGatewayLogs)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(statusDotColor)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = statusSubtext,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { showPlusMenu = true },
                    modifier = Modifier.testTag("top_plus_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "快捷操作",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                DropdownMenu(
                    expanded = showPlusMenu,
                    onDismissRequest = { showPlusMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("发起/接入群聊") },
                        leadingIcon = { Icon(Icons.Filled.Groups, contentDescription = null) },
                        onClick = {
                            showPlusMenu = false
                            onNewGroupClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("添加好友 / 机器人") },
                        leadingIcon = { Icon(Icons.Filled.PersonAdd, contentDescription = null) },
                        onClick = {
                            showPlusMenu = false
                            onAddFriendClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("扫一扫") },
                        leadingIcon = { Icon(Icons.Filled.QrCodeScanner, contentDescription = null) },
                        onClick = {
                            showPlusMenu = false
                            onScanQrClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("API 网关日志") },
                        leadingIcon = { Icon(Icons.Filled.Terminal, contentDescription = null) },
                        onClick = {
                            showPlusMenu = false
                            onOpenGatewayLogs()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun QQSearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String = "搜索",
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = "搜索",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp
                    ),
                    cursorBrush = SolidColor(QQBlue),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QQDrawerContent(
    session: SessionState,
    connectionState: GatewayConnectionState,
    onStatusSelected: (String) -> Unit,
    onBioChanged: (String) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onOpenGatewayLogs: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onLogout: () -> Unit
) {
    var showEditBioDialog by remember { mutableStateOf(false) }
    val statusOptions = listOf("在线", "Q我吧", "离开", "忙碌", "隐身")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        // QQ Profile Banner Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_drawer_banner_1797516356389),
                contentDescription = "个性背景",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.15f),
                                Color.Black.copy(alpha = 0.55f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .statusBarsPadding()
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    QQAvatar(
                        title = session.botName,
                        avatarUrl = session.botAvatar,
                        size = 58.dp,
                        useDefaultMascot = session.botAvatar.isNullOrBlank(),
                        isOnline = true,
                        modifier = Modifier.border(2.dp, Color.White, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = session.botName,
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = QQBlue
                            ) {
                                Text(
                                    text = "BOT",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = "AppID: ${session.appId.ifBlank { "102099881" }}",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { showEditBioDialog = true }
                ) {
                    Text(
                        text = session.userBio,
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "编辑签名",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        // Online Status Chips
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "在线状态",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                statusOptions.forEach { st ->
                    val selected = session.onlineStatus == st
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) QQBlue.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .height(36.dp)
                            .clickable { onStatusSelected(st) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) QQOnlineGreen else MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = st,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) QQBlue else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Drawer Menu Items
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clickable(onClick = onOpenGatewayLogs)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Terminal, contentDescription = null, tint = QQBlue)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("WebSocket 网关与 API 日志", fontSize = 15.sp)
                Text(
                    text = when (connectionState) {
                        is GatewayConnectionState.Connected -> "已连接 · Session ${connectionState.sessionId.take(8)}"
                        is GatewayConnectionState.DemoMode -> "本地沙盒模拟模式"
                        else -> "查看实时事件日志"
                    },
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clickable(onClick = onOpenQrScanner)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = QQChannelAccent)
            Spacer(modifier = Modifier.width(14.dp))
            Text("扫一扫切换机器人凭证", fontSize = 15.sp)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.width(14.dp))
                Text("夜间深色模式", fontSize = 15.sp)
            }
            Switch(
                checked = session.darkTheme,
                onCheckedChange = onToggleDarkTheme,
                colors = SwitchDefaults.colors(checkedTrackColor = QQBlue)
            )
        }

        Spacer(modifier = Modifier.weight(1f))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clickable(onClick = onLogout)
                .padding(horizontal = 16.dp)
                .testTag("drawer_logout_button"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = QQUnreadRed)
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = "退出当前账号 / 切换登录",
                color = QQUnreadRed,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }

    if (showEditBioDialog) {
        var bioInput by remember { mutableStateOf(session.userBio) }
        AlertDialog(
            onDismissRequest = { showEditBioDialog = false },
            title = { Text("编辑个性签名") },
            text = {
                OutlinedTextField(
                    value = bioInput,
                    onValueChange = { bioInput = it },
                    label = { Text("个性签名") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onBioChanged(bioInput.trim())
                        showEditBioDialog = false
                    }
                ) {
                    Text("保存", color = QQBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditBioDialog = false }) {
                    Text("取消")
                }
            }
        )
    }
}

fun formatQQTime(timestamp: Long): String {
    val cal = Calendar.getInstance()
    val todayYear = cal.get(Calendar.YEAR)
    val todayDay = cal.get(Calendar.DAY_OF_YEAR)

    val msgCal = Calendar.getInstance().apply { timeInMillis = timestamp }
    val msgYear = msgCal.get(Calendar.YEAR)
    val msgDay = msgCal.get(Calendar.DAY_OF_YEAR)

    val hm = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
    return when {
        todayYear == msgYear && todayDay == msgDay -> hm
        todayYear == msgYear && todayDay - msgDay == 1 -> "昨天 $hm"
        else -> SimpleDateFormat("MM-dd", Locale.getDefault()).format(Date(timestamp))
    }
}
