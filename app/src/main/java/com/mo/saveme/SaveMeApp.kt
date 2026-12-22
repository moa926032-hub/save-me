package com.mo.saveme

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.mo.saveme.service.Notifications
import org.maplibre.android.MapLibre

class SaveMeApp : Application() {

    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannels(this)
        try {
            MapLibre.getInstance(this)
        } catch (e: Exception) {
            Log.w("SaveMeApp", "MapLibre init failed: ${e.message}")
        }
        if (BuildConfig.FIREBASE_CONFIGURED) {
            try {
                FirebaseApp.initializeApp(this)
            } catch (e: Exception) {
                Log.w("SaveMeApp", "Firebase not initialised: ${e.message}")
            }
        }
    }
}
