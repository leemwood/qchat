package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.NetworkPing
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.SessionState
import com.example.qqsdk.GatewayConnectionState
import com.example.qqsdk.GatewayLogEntry
import com.example.qqsdk.HeartbeatStatus
import com.example.ui.theme.QQBlue
import com.example.ui.theme.QQBusyOrange
import com.example.ui.theme.QQChannelAccent
import com.example.ui.theme.QQCyanAccent
import com.example.ui.theme.QQOnlineGreen
import com.example.ui.theme.QQOwnerGold
import com.example.ui.theme.QQUnreadRed

@Composable
fun MomentsTabScreen(
    session: SessionState,
    connectionState: GatewayConnectionState,
    heartbeatStatus: HeartbeatStatus,
    recentLogs: List<GatewayLogEntry>,
    onTriggerHeartbeat: () -> Unit,
    onToggleKeepAliveService: (Boolean) -> Unit,
    onNavigateToChannels: () -> Unit,
    onOpenGatewayLogs: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onNewGroupClick: () -> Unit
) {
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Even if notification permission is denied on Android 13+, start dataSync service cleanly
        onToggleKeepAliveService(true)
    }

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

        // Heartbeat Keep-Alive & Reconnect Telemetry Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (heartbeatStatus.isKeepAliveActive) QQOnlineGreen.copy(alpha = 0.14f)
                                    else QQBusyOrange.copy(alpha = 0.14f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = if (heartbeatStatus.isKeepAliveActive) QQOnlineGreen else QQBusyOrange,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "网关长连接心跳保活",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (heartbeatStatus.isKeepAliveActive) {
                                    "OP 1 / OP 11 心跳循环运行中"
                                } else {
                                    "等待建立心跳会话"
                                },
                                fontSize = 12.sp,
                                color = if (heartbeatStatus.isKeepAliveActive) QQOnlineGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = onTriggerHeartbeat,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = QQBlue),
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("moments_manual_heartbeat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NetworkPing,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("发送心跳", fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeartbeatMetricBox(
                        label = "累计心跳",
                        value = "${heartbeatStatus.heartbeatCount} 次",
                        modifier = Modifier.weight(1f)
                    )
                    HeartbeatMetricBox(
                        label = "RTT 延迟",
                        value = if (heartbeatStatus.latencyMs >= 0L) "${heartbeatStatus.latencyMs} ms" else "--",
                        modifier = Modifier.weight(1f)
                    )
                    HeartbeatMetricBox(
                        label = "心跳周期",
                        value = "${heartbeatStatus.intervalMs / 1000} s",
                        modifier = Modifier.weight(1f)
                    )
                    HeartbeatMetricBox(
                        label = "重连计数",
                        value = "${heartbeatStatus.reconnectAttempts}",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "后台常驻心跳保活服务",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "开启通知栏保活与断网自动重连 (dataSync)",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = session.keepAliveEnabled || heartbeatStatus.isForegroundServiceRunning,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (!granted) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onToggleKeepAliveService(true)
                                }
                            } else {
                                onToggleKeepAliveService(enable)
                            }
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = QQBlue),
                        modifier = Modifier.testTag("moments_keepalive_switch")
                    )
                }
            }
        }

        // QQ Bot API v2 Status Dashboard Card (aligned with qitry/qqbot-kit)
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
                        is GatewayConnectionState.Error -> QQUnreadRed
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                InfoLine(
                    icon = Icons.Filled.Dns,
                    title = "订阅 Intents",
                    value = "GROUP_AND_C2C | INTERACTION | GUILDS | PUBLIC_GUILD",
                    valueColor = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                InfoLine(
                    icon = Icons.Filled.SportsEsports,
                    title = "API v2 能力",
                    value = "单聊/群聊/频道 · 富媒体上传 · 消息撤回 · 互动响应",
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
private fun HeartbeatMetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
