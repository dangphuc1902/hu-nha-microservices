package com.ptd.fpm_client.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.ptd.fpm_client.MainActivity
import com.ptd.fpm_client.R
import com.ptd.fpm_client.data.local.TokenManager
import com.ptd.fpm_client.di.NetworkModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * FpmMessagingService nhận thông báo từ Firebase Cloud Messaging.
 * Tự động đăng ký Token với Backend khi có Token mới.
 */
class FpmMessagingService : FirebaseMessagingService() {

    private val scope = CoroutineScope(Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        if (com.ptd.fpm_client.BuildConfig.DEBUG) Log.d("FCM", "New Token: ${token.take(8)}…")
        registerTokenToBackend(token)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        Log.d("FCM", "Message from: ${remoteMessage.from}")

        // Hiển thị thông báo cục bộ
        remoteMessage.notification?.let {
            showNotification(it.title ?: "Hũ Nhà", it.body ?: "")
        } ?: run {
            // Nếu là data message
            val title = remoteMessage.data["title"] ?: "Hũ Nhà"
            val body = remoteMessage.data["body"] ?: ""
            showNotification(title, body)
        }
    }

    private fun registerTokenToBackend(token: String) {
        scope.launch {
            try {
                NetworkModule.initialize(applicationContext)
                val tokenManager = TokenManager(applicationContext)
                val userIdStr = tokenManager.getUserId().first()
                if (userIdStr != null) {
                    val userId = userIdStr.toLong()
                    val deviceId = Build.MODEL // Demo device ID
                    
                    NetworkModule.remoteRepository.registerFcmToken(userId, deviceId, token)
                        .onSuccess { Log.i("FCM", "Token registered successfully for user $userId") }
                        .onFailure { Log.e("FCM", "Failed to register token: ${it.message}") }
                }
            } catch (e: Exception) {
                Log.e("FCM", "Error registering token", e)
            }
        }
    }

    private fun showNotification(title: String, message: String) {
        val channelId = "fpm_alerts"
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Thông báo Hũ Nhà", NotificationManager.IMPORTANCE_HIGH)
            manager.createNotificationChannel(channel)
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground) // Use default icon
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        manager.notify(System.currentTimeMillis().toInt(), notification)
    }
}
