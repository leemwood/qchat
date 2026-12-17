package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.ConversationEntity
import com.example.data.MessageEntity
import com.example.ui.components.QQAvatar
import com.example.ui.components.formatQQTime
import com.example.ui.theme.QQAdminCyan
import com.example.ui.theme.QQBlue
import com.example.ui.theme.QQBubbleIncomingDark
import com.example.ui.theme.QQBubbleIncomingLight
import com.example.ui.theme.QQChatCanvasDark
import com.example.ui.theme.QQChatCanvasLight
import com.example.ui.theme.QQOwnerGold
import com.example.ui.theme.QQUnreadRed
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(
    conversation: ConversationEntity?,
    messages: List<MessageEntity>,
    isDarkTheme: Boolean,
    botName: String,
    onBack: () -> Unit,
    onOpenDetail: () -> Unit,
    onSendMessage: (text: String, imageUri: String?, quoteSender: String?, quoteContent: String?) -> Unit,
    onSendMarkdownCard: () -> Unit,
    onRecallMessage: (MessageEntity) -> Unit,
    onDeleteMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val listState = rememberLazyListState()

    var inputText by remember { mutableStateOf("") }
    var quoteTarget by remember { mutableStateOf<MessageEntity?>(null) }
    var showEmojiPanel by remember { mutableStateOf(false) }
    var showPlusPanel by remember { mutableStateOf(false) }
    var selectedMessage by remember { mutableStateOf<MessageEntity?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onSendMessage(
                inputText.ifBlank { "[图片]" },
                uri.toString(),
                quoteTarget?.senderName,
                quoteTarget?.content
            )
            inputText = ""
            quoteTarget = null
            showPlusPanel = false
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val canvasBg = if (isDarkTheme) QQChatCanvasDark else QQChatCanvasLight
    val incomingBg = if (isDarkTheme) QQBubbleIncomingDark else QQBubbleIncomingLight

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
            .navigationBarsPadding()
            .imePadding()
    ) {
        // QQ Chat Top Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("chat_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回消息列表")
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = conversation?.title ?: "QQ 聊天",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = when (conversation?.type) {
                        "GROUP" -> "${conversation.memberCount}人 · QQ群聊 (OpenID: ${conversation.targetId})"
                        "CHANNEL" -> "QQ频道 · #子频道实时消息"
                        "C2C" -> "${conversation.subtitle.ifBlank { "在线" }} · 单聊 C2C"
                        else -> "在线"
                    }
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onOpenDetail,
                    modifier = Modifier.testTag("chat_detail_button")
                ) {
                    Icon(Icons.Filled.MoreHoriz, contentDescription = "聊天设置与群成员")
                }
            }
        }

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(messages, key = { _, m -> m.id }) { index, msg ->
                val showTimeHeader = index == 0 ||
                    (msg.timestamp - messages[index - 1].timestamp > 5 * 60 * 1000L)

                if (showTimeHeader) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = formatQQTime(msg.timestamp),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                QQMessageBubbleRow(
                    message = msg,
                    isGroupOrChannel = conversation?.type == "GROUP" || conversation?.type == "CHANNEL",
                    incomingBg = incomingBg,
                    onAvatarLongPress = { sender ->
                        if (!msg.isFromSelf) {
                            inputText = "$inputText@$sender "
                        }
                    },
                    onQuickCommandClick = { cmd ->
                        onSendMessage(cmd, null, null, null)
                    },
                    onLongPress = { selectedMessage = msg }
                )
            }
        }

        // Quote Reply Preview Strip
        AnimatedVisibility(visible = quoteTarget != null) {
            quoteTarget?.let { q ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(28.dp)
                                .background(QQBlue, RoundedCornerShape(2.dp))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "回复 ${q.senderName}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = QQBlue
                            )
                            Text(
                                text = q.content,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { quoteTarget = null }) {
                            Icon(Icons.Filled.Close, contentDescription = "取消引用", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // QQ Bottom Input Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            if (inputText.isEmpty()) {
                                Text(
                                    text = if (conversation?.type == "GROUP") {
                                        "发消息，试试 @$botName 或 /help"
                                    } else {
                                        "输入聊天内容..."
                                    },
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = inputText,
                                onValueChange = { inputText = it },
                                textStyle = TextStyle(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 15.sp
                                ),
                                cursorBrush = SolidColor(QQBlue),
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_message_input")
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            showEmojiPanel = !showEmojiPanel
                            if (showEmojiPanel) showPlusPanel = false
                        },
                        modifier = Modifier.testTag("chat_emoji_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mood,
                            contentDescription = "表情",
                            tint = if (showEmojiPanel) QQBlue else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (inputText.isBlank()) {
                        IconButton(
                            onClick = {
                                showPlusPanel = !showPlusPanel
                                if (showPlusPanel) showEmojiPanel = false
                            },
                            modifier = Modifier.testTag("chat_plus_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddCircleOutline,
                                contentDescription = "更多功能",
                                tint = if (showPlusPanel) QQBlue else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                onSendMessage(
                                    inputText.trim(),
                                    null,
                                    quoteTarget?.senderName,
                                    quoteTarget?.content
                                )
                                inputText = ""
                                quoteTarget = null
                            },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = QQBlue),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("chat_send_button")
                        ) {
                            Text("发送", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // QQ Emoji Grid Panel
                AnimatedVisibility(visible = showEmojiPanel) {
                    val emojis = listOf(
                        "😀", "😂", "🥹", "😍", "🥳", "😎", "🤔", "😭",
                        "👍", "👌", "🎉", "🔥", "❤️", "✨", "🤖", "🐧",
                        "🏓", "🚀", "💡", "📌", "🎵", "🌸", "☕", "🍻"
                    )
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        emojis.forEach { em ->
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { inputText += em },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = em, fontSize = 22.sp)
                            }
                        }
                    }
                }

                // QQ + Action Drawer
                AnimatedVisibility(visible = showPlusPanel) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        ChatToolButton(
                            icon = Icons.Filled.Image,
                            label = "相册图片",
                            tint = QQBlue,
                            onClick = {
                                imagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                        ChatToolButton(
                            icon = Icons.Filled.AlternateEmail,
                            label = "@机器人",
                            tint = QQAdminCyan,
                            onClick = {
                                inputText = "@$botName $inputText"
                                showPlusPanel = false
                            }
                        )
                        ChatToolButton(
                            icon = Icons.AutoMirrored.Filled.FormatListBulleted,
                            label = "/help",
                            tint = QQOwnerGold,
                            onClick = {
                                onSendMessage("/help", null, null, null)
                                showPlusPanel = false
                            }
                        )
                        ChatToolButton(
                            icon = Icons.Filled.SmartToy,
                            label = "MD卡片",
                            tint = MaterialTheme.colorScheme.tertiary,
                            onClick = {
                                onSendMarkdownCard()
                                showPlusPanel = false
                            }
                        )
                    }
                }
            }
        }
    }

    selectedMessage?.let { msg ->
        ModalBottomSheet(onDismissRequest = { selectedMessage = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clickable {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("QChat", msg.content))
                            Toast.makeText(context, "已复制消息", Toast.LENGTH_SHORT).show()
                            selectedMessage = null
                        }
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null)
                    Spacer(modifier = Modifier.width(14.dp))
                    Text("复制内容", fontSize = 15.sp)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clickable {
                            quoteTarget = msg
                            selectedMessage = null
                        }
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null, tint = QQBlue)
                    Spacer(modifier = Modifier.width(14.dp))
                    Text("引用回复", fontSize = 15.sp, color = QQBlue)
                }
                if (msg.isFromSelf) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clickable {
                                onRecallMessage(msg)
                                selectedMessage = null
                            }
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Undo, contentDescription = null, tint = QQOwnerGold)
                        Spacer(modifier = Modifier.width(14.dp))
                        Text("撤回消息 (Recall)", fontSize = 15.sp, color = QQOwnerGold)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clickable {
                            onDeleteMessage(msg.id)
                            selectedMessage = null
                        }
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = QQUnreadRed)
                    Spacer(modifier = Modifier.width(14.dp))
                    Text("删除消息", fontSize = 15.sp, color = QQUnreadRed)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun QQMessageBubbleRow(
    message: MessageEntity,
    isGroupOrChannel: Boolean,
    incomingBg: Color,
    onAvatarLongPress: (String) -> Unit,
    onQuickCommandClick: (String) -> Unit,
    onLongPress: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isFromSelf) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!message.isFromSelf) {
            QQAvatar(
                title = message.senderName,
                seed = abs(message.senderId.hashCode()),
                size = 40.dp,
                isBot = message.senderRole == "BOT",
                modifier = Modifier.combinedClickable(
                    onClick = { onAvatarLongPress(message.senderName) },
                    onLongClick = { onAvatarLongPress(message.senderName) }
                )
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            horizontalAlignment = if (message.isFromSelf) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            if (!message.isFromSelf && isGroupOrChannel) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 3.dp, start = 2.dp)
                ) {
                    if (message.senderRole.isNotBlank()) {
                        val badgeColor = when (message.senderRole) {
                            "群主" -> QQOwnerGold
                            "管理员" -> QQAdminCyan
                            else -> QQBlue
                        }
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = badgeColor,
                            modifier = Modifier.padding(end = 5.dp)
                        ) {
                            Text(
                                text = message.senderRole,
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        text = message.senderName,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.Bottom) {
                if (message.isFromSelf) {
                    when (message.status) {
                        "SENDING" -> CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier
                                .padding(end = 6.dp, bottom = 4.dp)
                                .size(14.dp)
                        )
                        "FAILED" -> Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = "发送失败",
                            tint = QQUnreadRed,
                            modifier = Modifier
                                .padding(end = 6.dp, bottom = 4.dp)
                                .size(16.dp)
                        )
                    }
                }

                val bubbleShape = if (message.isFromSelf) {
                    RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
                } else {
                    RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
                }

                Surface(
                    shape = bubbleShape,
                    color = if (message.isFromSelf) QQBlue else incomingBg,
                    tonalElevation = if (message.isFromSelf) 0.dp else 1.dp,
                    modifier = Modifier.combinedClickable(
                        onClick = {},
                        onLongClick = onLongPress
                    )
                ) {
                    Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)) {
                        if (!message.quoteContent.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (message.isFromSelf) {
                                    Color.White.copy(alpha = 0.18f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                modifier = Modifier.padding(bottom = 6.dp)
                            ) {
                                Text(
                                    text = "${message.quoteSender.orEmpty()}: ${message.quoteContent}",
                                    fontSize = 11.sp,
                                    color = if (message.isFromSelf) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (!message.imageUri.isNullOrBlank()) {
                            AsyncImage(
                                model = message.imageUri,
                                contentDescription = "聊天图片",
                                modifier = Modifier
                                    .widthIn(max = 220.dp)
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                            if (message.content != "[图片]") {
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }

                        if (message.imageUri == null || message.content != "[图片]") {
                            val lines = message.content.lines()
                            val buttonRegex = Regex("\\[btn:([^\\]]+)]")
                            val commands = buttonRegex.findAll(message.content).map { it.groupValues[1] }.toList()
                            val bodyLines = lines.filterNot { it.trim().startsWith("[btn:") }
                            val cleanBody = bodyLines.joinToString("\n")
                                .replace("### ", "")
                                .replace("**", "")
                                .trim()

                            Text(
                                text = cleanBody.ifBlank { message.content },
                                color = if (message.isFromSelf) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontSize = 15.sp,
                                lineHeight = 20.sp
                            )

                            if (commands.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    commands.forEach { cmd ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (message.isFromSelf) {
                                                Color.White.copy(alpha = 0.22f)
                                            } else {
                                                QQBlue.copy(alpha = 0.12f)
                                            },
                                            modifier = Modifier.clickable { onQuickCommandClick(cmd) }
                                        ) {
                                            Text(
                                                text = cmd,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (message.isFromSelf) Color.White else QQBlue,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (message.isFromSelf) {
            Spacer(modifier = Modifier.width(8.dp))
            QQAvatar(
                title = message.senderName,
                size = 40.dp,
                useDefaultMascot = true
            )
        }
    }
}

@Composable
private fun ChatToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(24.dp))
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(text = label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
