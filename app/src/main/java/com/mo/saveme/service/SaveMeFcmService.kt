package com.mo.saveme.service

import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.mo.saveme.R

/**
 * Remote alerts (for example a family member asking for help). Silent until a
 * Firebase project is configured; the app never crashes without one.
 */
class SaveMeFcmService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        Log.i("SaveMeFcm", "token: $token")
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title ?: "Save Me"
        val body = message.notification?.body ?: message.data["body"] ?: "في تنبيه جديد"
        Notifications.ensureChannels(this)
        if (!Notifications.canPostNotifications(this)) return
        val notification = NotificationCompat.Builder(this, Notifications.CHANNEL_ALERT)
            .setSmallIcon(R.drawable.ic_sos_tile)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(this).notify(2001, notification)
        } catch (e: SecurityException) {
            Log.w("SaveMeFcm", "notification blocked")
        }
    }
}
