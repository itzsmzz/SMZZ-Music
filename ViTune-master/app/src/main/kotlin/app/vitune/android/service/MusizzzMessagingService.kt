package app.vitune.android.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import app.vitune.android.R
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Receives MUSIZZZ product announcements independently of the media playback
 * notification managed by PlayerService.
 *
 * Data messages may provide: title, body, category, and notification_id.
 * Supported categories: updates, tips, what's_new, announcements.
 */
class MusizzzMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.data["title"]
            ?: message.notification?.title
            ?: "MUSIZZZ"
        val body = message.data["body"]
            ?: message.notification?.body
            ?: return

        if (body.isBlank()) return

        val category = message.data["category"].orEmpty()
            .trim()
            .lowercase()
            .replace('-', '_')
        val (channelId, channelName) = when (category) {
            "updates", "update" -> CHANNEL_UPDATES to "MUSIZZZ Updates"
            "tips", "feature_tips" -> CHANNEL_TIPS to "MUSIZZZ Feature Tips"
            "whats_new", "whatsnew", "new_features" -> CHANNEL_WHATS_NEW to "What's New"
            else -> CHANNEL_ANNOUNCEMENTS to "MUSIZZZ Announcements"
        }

        ensureChannel(channelId, channelName)

        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                this,
                channelId.hashCode(),
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val notificationId = message.data["notification_id"]?.toIntOrNull()
            ?: message.messageId?.hashCode()
            ?: (title + body).hashCode()

        runCatching {
            NotificationManagerCompat.from(this).notify(notificationId, notification)
        }
    }

    private fun ensureChannel(channelId: String, channelName: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(channelId) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    channelId,
                    channelName,
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Product news and messages from MUSIZZZ"
                }
            )
        }
    }

    private companion object {
        const val CHANNEL_ANNOUNCEMENTS = "musizzz_announcements"
        const val CHANNEL_UPDATES = "musizzz_updates"
        const val CHANNEL_WHATS_NEW = "musizzz_whats_new"
        const val CHANNEL_TIPS = "musizzz_feature_tips"
    }
}
