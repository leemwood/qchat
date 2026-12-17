package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SessionState
import com.example.qqsdk.GatewayConnectionState
import com.example.qqsdk.GatewayLogEntry
import com.example.ui.theme.QQBlue
import com.example.ui.theme.QQBusyOrange
import com.example.ui.theme.QQChannelAccent
import com.example.ui.theme.QQCyanAccent
import com.example.ui.theme.QQOnlineGreen
import com.example.ui.theme.QQOwnerGold

@Composable
fun MomentsTabScreen(
    session: SessionState,
    connectionState: GatewayConnectionState,
    recentLogs: List<GatewayLogEntry>,
    onNavigateToChannels: () -> Unit,
    onOpenGatewayLogs: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onNewGroupClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // QQ Space & Quick Discovery Grid
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "好友动态与常用入口",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    QuickTile(
                        icon = Icons.Filled.AutoAwesome,
                        label = "好友动态",
                        tint = QQOwnerGold,
                        onClick = onNavigateToChannels
                    )
                    QuickTile(
                        icon = Icons.Filled.Explore,
                        label = "频道广场",
                        tint = QQChannelAccent,
                        onClick = onNavigateToChannels
                    )
                    QuickTile(
                        icon = Icons.Filled.Groups,
                        label = "接入群聊",
                        tint = QQBlue,
                        onClick = onNewGroupClick
                    )
                    QuickTile(
                        icon = Icons.Filled.QrCodeScanner,
                        label = "扫一扫",
                        tint = QQOnlineGreen,
                        onClick = onOpenQrScanner
                    )
                }
            }
        }

        // QQ Bot API v2 Status Dashboard Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(QQBlue.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.SmartToy, contentDescription = null, tint = QQBlue)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "QQ 官方机器人 SDK 状态",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "AppID: ${session.appId.ifBlank { "未配置" }} · ${if (session.useSandbox) "沙箱网关" else "正式网关"}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(12.dp))

                InfoLine(
                    icon = Icons.Filled.Hub,
                    title = "WebSocket 网关",
                    value = when (connectionState) {
                        is GatewayConnectionState.Connected -> "已连接 (${connectionState.botName})"
                        is GatewayConnectionState.DemoMode -> "本地沙盒模拟模式"
                        is GatewayConnectionState.Connecting -> "握手连接中..."
                        is GatewayConnectionState.Reconnecting -> "重连中: ${connectionState.reason}"
                        is GatewayConnectionState.Error -> "连接异常"
                        GatewayConnectionState.Disconnected -> "未连接"
                    },
                    valueColor = when (connectionState) {
                        is GatewayConnectionState.Connected -> QQOnlineGreen
                        is GatewayConnectionState.DemoMode -> QQCyanAccent
                        is GatewayConnectionState.Reconnecting -> QQBusyOrange
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                InfoLine(
                    icon = Icons.Filled.Dns,
                    title = "订阅 Intents",
                    value = "GROUP_AND_C2C | GUILDS | PUBLIC_GUILD_MESSAGES",
                    valueColor = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                InfoLine(
                    icon = Icons.Filled.SportsEsports,
                    title = "支持消息能力",
                    value = "单聊 C2C · 群聊 @Bot · 频道子频道 · 引用回复",
                    valueColor = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Gateway Inspector Entry
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenGatewayLogs)
                .testTag("moments_gateway_logs_card")
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Terminal, contentDescription = null, tint = QQBlue)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "实时 API 与 WebSocket 网关日志",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "已记录 ${recentLogs.size} 条协议帧与 REST 调用",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun InfoLine(
    icon: ImageVector,
    title: String,
    value: String,
    valueColor: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = "$title：", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = valueColor)
    }
}
