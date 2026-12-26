package io.reader.messages.notification

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.reader.messages.MainActivity
import io.reader.messages.R
import io.reader.messages.data.model.SmsMessage

/** Shows a system notification for each new SMS. Tapping it opens the app. */
class SmsNotifier(private val context: Context) {

    private val notificationManager = NotificationManagerCompat.from(context)

    /** Notifications must belong to a channel. Safe to call on every app start. */
    fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notification_channel_description)
        }
        notificationManager.createNotificationChannel(channel)
    }

    // The areNotificationsEnabled() check below covers the POST_NOTIFICATIONS permission.
    @SuppressLint("MissingPermission")
    fun showNewMessage(message: SmsMessage) {
        // False when the user denied the notification permission or switched notifications off.
        if (!notificationManager.areNotificationsEnabled()) return

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(message.sender.ifBlank { context.getString(R.string.unknown_sender) })
            .setContentText(message.body)
            // Lets a long message expand to show its full text.
            .setStyle(NotificationCompat.BigTextStyle().bigText(message.body))
            .setWhen(message.timestamp)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent())
            .setAutoCancel(true)
            .build()

        // A different id per message, so a new one does not replace the previous one.
        notificationManager.notify(message.hashCode(), notification)
    }

    private fun openAppIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            // Bring the existing screen to the front instead of opening a second copy.
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private companion object {
        const val CHANNEL_ID = "new_messages"
    }
}
