package com.mo.saveme.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.mo.saveme.MainActivity
import com.mo.saveme.R
import com.mo.saveme.ui.AlertActivity
import com.mo.saveme.ui.QuickPanelActivity
import com.mo.saveme.ui.SosActivity

object Notifications {

    const val CHANNEL_GUARD = "guard"
    const val CHANNEL_ALERT = "alert"
    const val CHANNEL_GENERAL = "general"

    const val ID_GUARD = 1001
    const val ID_ALERT = 1002

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val guard = NotificationChannel(
            CHANNEL_GUARD,
            context.getString(R.string.channel_guard),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "إشعار ثابت فيه زرار استغاثة وزرار الخدمات القريبة"
            setShowBadge(false)
        }

        val alert = NotificationChannel(
            CHANNEL_ALERT,
            context.getString(R.string.channel_alert),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "تنبيه بيظهر على شاشة القفل في الحالات الطارئة"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 600, 300, 600)
            setBypassDnd(true)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        val general = NotificationChannel(
            CHANNEL_GENERAL,
            context.getString(R.string.channel_general),
            NotificationManager.IMPORTANCE_DEFAULT
        )

        manager.createNotificationChannels(listOf(guard, alert, general))
    }

    fun canPostNotifications(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** Android 14 lets the user switch off full-screen intents for non-calling apps. */
    fun canUseFullScreenIntent(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.canUseFullScreenIntent() ?: false
        } else {
            true
        }
    }

    private fun activity(context: Context, intent: Intent, requestCode: Int): PendingIntent =
        PendingIntent.getActivity(
            context,
            requestCode,
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    fun guardNotification(context: Context): android.app.Notification {
        val sos = activity(
            context,
            Intent(context, SosActivity::class.java).putExtra(SosActivity.EXTRA_NUMBER, ""),
            21
        )
        val services = activity(context, Intent(context, QuickPanelActivity::class.java), 22)
        val open = activity(context, Intent(context, MainActivity::class.java), 23)

        return NotificationCompat.Builder(context, CHANNEL_GUARD)
            .setSmallIcon(R.drawable.ic_sos_tile)
            .setContentTitle("Save Me جاهز")
            .setContentText("اضغط استغاثة، أو افتح الخدمات القريبة")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(open)
            .addAction(R.drawable.ic_sos_tile, "استغاثة", sos)
            .addAction(R.drawable.ic_sos_tile, "خدمات", services)
            .build()
    }

    fun alertNotification(context: Context, reason: String): android.app.Notification {
        val alert = activity(
            context,
            Intent(context, AlertActivity::class.java).putExtra(AlertActivity.EXTRA_REASON, reason),
            31
        )
        return NotificationCompat.Builder(context, CHANNEL_ALERT)
            .setSmallIcon(R.drawable.ic_sos_tile)
            .setContentTitle("محتاج مساعدة؟")
            .setContentText(reason)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setOngoing(false)
            .setFullScreenIntent(alert, true)
            .setContentIntent(alert)
            .build()
    }
}
