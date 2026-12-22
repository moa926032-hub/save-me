package com.mo.saveme.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mo.saveme.data.Prefs

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        if (!Prefs(context).guardEnabled) return
        try {
            GuardService.start(context)
        } catch (e: Exception) {
            // Android may refuse a foreground start right after boot; the user can tap the app.
        }
    }
}
