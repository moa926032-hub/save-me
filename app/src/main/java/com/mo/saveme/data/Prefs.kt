package com.mo.saveme.data

import android.content.Context
import com.mo.saveme.BuildConfig
import java.util.UUID

class Prefs(context: Context) {

    private val sp = context.applicationContext.getSharedPreferences("saveme", Context.MODE_PRIVATE)

    var groqKey: String
        get() = sp.getString("groq_key", "")?.takeIf { it.isNotBlank() } ?: BuildConfig.GROQ_API_KEY
        set(value) = sp.edit().putString("groq_key", value.trim()).apply()

    val hasOwnGroqKey: Boolean
        get() = !sp.getString("groq_key", "").isNullOrBlank()

    var guardEnabled: Boolean
        get() = sp.getBoolean("guard_enabled", false)
        set(value) = sp.edit().putBoolean("guard_enabled", value).apply()

    var onboardingDone: Boolean
        get() = sp.getBoolean("onboarding_done", false)
        set(value) = sp.edit().putBoolean("onboarding_done", value).apply()

    var crashDetection: Boolean
        get() = sp.getBoolean("crash_detection", false)
        set(value) = sp.edit().putBoolean("crash_detection", value).apply()

    var fullName: String
        get() = sp.getString("full_name", "") ?: ""
        set(value) = sp.edit().putString("full_name", value.trim()).apply()

    var bloodType: String
        get() = sp.getString("blood_type", "") ?: ""
        set(value) = sp.edit().putString("blood_type", value.trim()).apply()

    var allergies: String
        get() = sp.getString("allergies", "") ?: ""
        set(value) = sp.edit().putString("allergies", value.trim()).apply()

    var conditions: String
        get() = sp.getString("conditions", "") ?: ""
        set(value) = sp.edit().putString("conditions", value.trim()).apply()

    var autoSmsOnSos: Boolean
        get() = sp.getBoolean("auto_sms_sos", false)
        set(value) = sp.edit().putBoolean("auto_sms_sos", value).apply()

    var sosNumber: String
        get() = sp.getString("sos_number", "123") ?: "123"
        set(value) = sp.edit().putString("sos_number", value.trim()).apply()

    var trustedContact: String
        get() = sp.getString("trusted_contact", "") ?: ""
        set(value) = sp.edit().putString("trusted_contact", value.trim()).apply()

    var lastLat: Double
        get() = sp.getFloat("last_lat", 0f).toDouble()
        set(value) = sp.edit().putFloat("last_lat", value.toFloat()).apply()

    var lastLon: Double
        get() = sp.getFloat("last_lon", 0f).toDouble()
        set(value) = sp.edit().putFloat("last_lon", value.toFloat()).apply()

    var lastAccuracy: Float
        get() = sp.getFloat("last_acc", -1f)
        set(value) = sp.edit().putFloat("last_acc", value).apply()

    var lastFixTime: Long
        get() = sp.getLong("last_fix", 0L)
        set(value) = sp.edit().putLong("last_fix", value).apply()

    val hasLastFix: Boolean
        get() = lastFixTime > 0L

    val deviceId: String
        get() {
            val existing = sp.getString("device_id", null)
            if (existing != null) return existing
            val fresh = UUID.randomUUID().toString().take(12)
            sp.edit().putString("device_id", fresh).apply()
            return fresh
        }

    fun cacheFor(serviceId: String): String? = sp.getString("cache_$serviceId", null)

    fun cacheMeta(serviceId: String): Triple<Long, Double, Double>? {
        val ts = sp.getLong("cache_ts_$serviceId", 0L)
        if (ts == 0L) return null
        val lat = sp.getFloat("cache_lat_$serviceId", 0f).toDouble()
        val lon = sp.getFloat("cache_lon_$serviceId", 0f).toDouble()
        return Triple(ts, lat, lon)
    }

    fun saveCache(serviceId: String, json: String, lat: Double, lon: Double) {
        sp.edit()
            .putString("cache_$serviceId", json)
            .putLong("cache_ts_$serviceId", System.currentTimeMillis())
            .putFloat("cache_lat_$serviceId", lat.toFloat())
            .putFloat("cache_lon_$serviceId", lon.toFloat())
            .apply()
    }
}
