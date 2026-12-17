package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.MainViewModel
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.GatewayLogsScreen
import com.example.ui.screens.HomeShellScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.QrScannerScreen
import com.example.ui.theme.QChatTheme

object QChatRoutes {
    const val LOGIN = "login"
    const val QR_SCANNER = "qr_scanner"
    const val HOME = "home"
    const val CHAT = "chat/{conversationId}"
    const val CHAT_DETAIL = "chat_detail/{conversationId}"
    const val GATEWAY_LOGS = "gateway_logs"

    fun chat(conversationId: String): String = "chat/${Uri.encode(conversationId)}"
    fun chatDetail(conversationId: String): String = "chat_detail/${Uri.encode(conversationId)}"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val session by viewModel.sessionState.collectAsStateWithLifecycle()
            val loginUiState by viewModel.loginUiState.collectAsStateWithLifecycle()
            val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
            val heartbeatStatus by viewModel.heartbeatStatus.collectAsStateWithLifecycle()
            val gatewayLogs by viewModel.gatewayLogs.collectAsStateWithLifecycle()
            val context = LocalContext.current

            LaunchedEffect(session.isLoggedIn, session.keepAliveEnabled) {
                if (session.isLoggedIn && session.keepAliveEnabled) {
                    runCatching { com.example.qqsdk.QQHeartbeatService.start(context) }
                }
            }

            QChatTheme(darkTheme = session.darkTheme) {
                val navController = rememberNavController()

                LaunchedEffect(session.isLoggedIn) {
                    val currentRoute = navController.currentDestination?.route
                    if (session.isLoggedIn && (currentRoute == QChatRoutes.LOGIN || currentRoute == QChatRoutes.QR_SCANNER)) {
                        navController.navigate(QChatRoutes.HOME) {
                            popUpTo(QChatRoutes.LOGIN) { inclusive = true }
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = if (session.isLoggedIn) QChatRoutes.HOME else QChatRoutes.LOGIN
                ) {
                    composable(QChatRoutes.LOGIN) {
                        LoginScreen(
                            initialAppId = session.appId,
                            initialAppSecret = session.appSecret,
                            initialSandbox = session.useSandbox,
                            uiState = loginUiState,
                            onLoginClick = { appId, secret, sandbox ->
                                viewModel.loginWithAppIdAndKey(appId, secret, sandbox) {
                                    navController.navigate(QChatRoutes.HOME) {
                                        popUpTo(QChatRoutes.LOGIN) { inclusive = true }
                                    }
                                }
                            },
                            onOpenQrScanner = {
                                navController.navigate(QChatRoutes.QR_SCANNER)
                            },
                            onDemoSandboxClick = {
                                viewModel.enterDemoSandbox {
                                    navController.navigate(QChatRoutes.HOME) {
                                        popUpTo(QChatRoutes.LOGIN) { inclusive = true }
                                    }
                                }
                            },
                            onClearError = { viewModel.clearLoginError() }
                        )
                    }

                    composable(QChatRoutes.QR_SCANNER) {
                        QrScannerScreen(
                            onBack = { navController.popBackStack() },
                            onCredentialsScanned = { creds ->
                                if (creds.appId == "102099881" && creds.appSecret == "demo-sandbox-session") {
                                    viewModel.enterDemoSandbox {
                                        navController.navigate(QChatRoutes.HOME) {
                                            popUpTo(QChatRoutes.LOGIN) { inclusive = true }
                                        }
                                    }
                                } else {
                                    viewModel.loginWithAppIdAndKey(
                                        appId = creds.appId,
                                        appSecret = creds.appSecret,
                                        sandbox = creds.sandbox
                                    ) {
                                        navController.navigate(QChatRoutes.HOME) {
                                            popUpTo(QChatRoutes.LOGIN) { inclusive = true }
                                        }
                                    }
                                }
                            },
                            onDemoQuickLogin = {
                                viewModel.enterDemoSandbox {
                                    navController.navigate(QChatRoutes.HOME) {
                                        popUpTo(QChatRoutes.LOGIN) { inclusive = true }
                                    }
                                }
                            }
                        )
                    }

                    composable(QChatRoutes.HOME) {
                        HomeShellScreen(
                            viewModel = viewModel,
                            onOpenChat = { convId ->
                                viewModel.markConversationRead(convId)
                                navController.navigate(QChatRoutes.chat(convId))
                            },
                            onOpenQrScanner = {
                                navController.navigate(QChatRoutes.QR_SCANNER)
                            },
                            onOpenGatewayLogs = {
                                navController.navigate(QChatRoutes.GATEWAY_LOGS)
                            },
                            onLogout = {
                                navController.navigate(QChatRoutes.LOGIN) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(
                        route = QChatRoutes.CHAT,
                        arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val encoded = backStackEntry.arguments?.getString("conversationId").orEmpty()
                        val convId = remember(encoded) { Uri.decode(encoded) }
                        val conv by viewModel.observeConversation(convId)
                            .collectAsStateWithLifecycle(initialValue = null)
                        val msgs by viewModel.observeMessages(convId)
                            .collectAsStateWithLifecycle(initialValue = emptyList())

                        LaunchedEffect(convId) {
                            viewModel.markConversationRead(convId)
                        }

                        ChatScreen(
                            conversation = conv,
                            messages = msgs,
                            isDarkTheme = session.darkTheme,
                            botName = session.botName,
                            onBack = { navController.popBackStack() },
                            onOpenDetail = { navController.navigate(QChatRoutes.chatDetail(convId)) },
                            onSendMessage = { text, imageUri, qSender, qContent ->
                                viewModel.sendMessage(convId, text, imageUri, qSender, qContent)
                            },
                            onSendMarkdownCard = { viewModel.sendMarkdownCard(convId) },
                            onRecallMessage = { msg -> viewModel.recallMessage(convId, msg) },
                            onDeleteMessage = { msgId -> viewModel.deleteMessage(msgId) }
                        )
                    }

                    composable(
                        route = QChatRoutes.CHAT_DETAIL,
                        arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val encoded = backStackEntry.arguments?.getString("conversationId").orEmpty()
                        val convId = remember(encoded) { Uri.decode(encoded) }
                        val conv by viewModel.observeConversation(convId)
                            .collectAsStateWithLifecycle(initialValue = null)

                        ChatDetailScreen(
                            conversation = conv,
                            onBack = { navController.popBackStack() },
                            onTogglePin = { viewModel.togglePinConversation(convId) },
                            onToggleMute = { viewModel.toggleMuteConversation(convId) },
                            onClearHistory = { viewModel.clearConversationMessages(convId) },
                            onDeleteConversation = {
                                viewModel.deleteConversation(convId)
                                navController.popBackStack(QChatRoutes.HOME, inclusive = false)
                            }
                        )
                    }

                    composable(QChatRoutes.GATEWAY_LOGS) {
                        GatewayLogsScreen(
                            connectionState = connectionState,
                            heartbeatStatus = heartbeatStatus,
                            logs = gatewayLogs,
                            onTriggerHeartbeat = { viewModel.triggerManualHeartbeat() },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
