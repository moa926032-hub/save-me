package com.mo.saveme.data

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.mo.saveme.BuildConfig

/**
 * Optional cloud log of SOS events. Does nothing until a Firebase project is
 * configured (google-services.json + BuildConfig.FIREBASE_CONFIGURED).
 */
object CloudSync {

    private const val TAG = "CloudSync"

    fun available(context: Context): Boolean {
        if (!BuildConfig.FIREBASE_CONFIGURED) return false
        return try {
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (e: Exception) {
            false
        }
    }

    fun logEvent(context: Context, type: String, extra: Map<String, Any?> = emptyMap()) {
        if (!available(context)) return
        try {
            val prefs = Prefs(context)
            val payload = HashMap<String, Any?>()
            payload["type"] = type
            payload["deviceId"] = prefs.deviceId
            payload["createdAt"] = System.currentTimeMillis()
            if (prefs.hasLastFix) {
                payload["lat"] = prefs.lastLat
                payload["lon"] = prefs.lastLon
                payload["accuracy"] = prefs.lastAccuracy
                payload["fixTime"] = prefs.lastFixTime
            }
            extra.forEach { (key, value) -> if (value != null) payload[key] = value }

            FirebaseFirestore.getInstance()
                .collection("devices")
                .document(prefs.deviceId)
                .collection("events")
                .add(payload)
                .addOnFailureListener { e -> Log.w(TAG, "event not saved: ${e.message}") }
        } catch (e: Exception) {
            Log.w(TAG, "cloud log skipped: ${e.message}")
        }
    }
}
