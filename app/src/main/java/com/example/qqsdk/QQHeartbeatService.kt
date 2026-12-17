package com.example.qqsdk

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class QQHeartbeatService : Service() {

    companion object {
        private const val CHANNEL_ID = "qchat_gateway_heartbeat"
        private const val NOTIFICATION_ID = 1099

        fun start(context: Context) {
            val intent = Intent(context, QQHeartbeatService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, QQHeartbeatService::class.java))
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var monitorJob: Job? = null
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(
            NOTIFICATION_ID,
            buildNotification("QChat 心跳保活服务", "正在保持 QQ Bot 网关长连接...")
        )
        QQSdkProvider.client.setForegroundServiceRunning(true)
        registerNetworkMonitor()
        observeConnectionTelemetry()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    private fun observeConnectionTelemetry() {
        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            val sdk = QQSdkProvider.client
            combine(sdk.connectionState, sdk.heartbeatStatus) { conn, hb ->
                conn to hb
            }.collect { (conn, hb) ->
                val title = when (conn) {
                    is GatewayConnectionState.Connected -> "QQBot 在线 · ${conn.botName}"
                    is GatewayConnectionState.DemoMode -> "QChat 沙盒心跳保活运行中"
                    is GatewayConnectionState.Reconnecting -> "QQ 网关重连中..."
                    is GatewayConnectionState.Connecting -> "正在连接 QQ 网关..."
                    is GatewayConnectionState.Error -> "网关连接异常"
                    GatewayConnectionState.Disconnected -> "QQ 网关已断开"
                }
                val rttText = if (hb.latencyMs >= 0) "${hb.latencyMs}ms" else "--"
                val content = "心跳 #${hb.heartbeatCount} · 延迟 $rttText · 间隔 ${hb.intervalMs / 1000}s"
                val nm = getSystemService(NotificationManager::class.java)
                nm.notify(NOTIFICATION_ID, buildNotification(title, content))
            }
        }
    }

    private fun registerNetworkMonitor() {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        connectivityManager = cm
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                QQSdkProvider.client.onNetworkAvailable()
            }
        }
        networkCallback = callback
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching { cm.registerNetworkCallback(request, callback) }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "QQ 网关长连接保活",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "保持 QQ Bot WebSocket 心跳连接与实时消息推送"
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(title: String, content: String): Notification {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(content)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        QQSdkProvider.client.setForegroundServiceRunning(false)
        networkCallback?.let { cb ->
            runCatching { connectivityManager?.unregisterNetworkCallback(cb) }
        }
        monitorJob?.cancel()
        serviceScope.cancel()
    }
}
