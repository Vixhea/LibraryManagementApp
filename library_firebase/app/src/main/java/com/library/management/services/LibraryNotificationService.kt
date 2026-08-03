package com.library.management.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.library.management.R
import com.library.management.activities.MainActivity

class LibraryNotificationService : FirebaseMessagingService() {

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val title = remoteMessage.notification?.title ?: remoteMessage.data["title"] ?: "Library"
        val body  = remoteMessage.notification?.body  ?: remoteMessage.data["body"]  ?: ""
        showNotification(this, title, body)
    }

    companion object {
        const val CHANNEL_ID   = "library_due_reminders"
        const val CHANNEL_NAME = "Due Date Reminders"

        fun createNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Notifications for book due dates and overdue alerts" }
                context.getSystemService(NotificationManager::class.java)
                    .createNotificationChannel(channel)
            }
        }

        fun showNotification(context: Context, title: String, body: String) {
            createNotificationChannel(context)
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            val pi = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val notif = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_app_icon)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            try {
                NotificationManagerCompat.from(context).notify(System.currentTimeMillis().toInt(), notif)
            } catch (e: SecurityException) { /* POST_NOTIFICATIONS not granted */ }
        }

        /** Call on resume to check due dates locally without needing FCM server */
        suspend fun checkDueDatesLocally(context: Context) {
            val repo = com.library.management.data.LibraryRepository.getInstance()
            val user = repo.getCurrentUser() ?: return
            if (!user.isStudent()) return
            val records = repo.getBorrowRecordsByUser(user.userId!!).filter { it.status == "BORROWED" }
            val twoDays = 2L * 24 * 60 * 60 * 1000
            records.forEach { record ->
                val timeLeft = record.expectedReturnDate - System.currentTimeMillis()
                when {
                    record.isOverdue() -> showNotification(
                        context,
                        "📚 Book Overdue!",
                        "\"${record.bookTitle}\" is overdue. Please return it to avoid fines."
                    )
                    timeLeft in 0..twoDays -> showNotification(
                        context,
                        "⏰ Book Due Soon",
                        "\"${record.bookTitle}\" is due on ${record.getExpectedReturnDateFormatted()}."
                    )
                }
            }
        }
    }
}