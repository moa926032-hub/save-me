package com.mo.saveme.service

import android.Manifest
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.mo.saveme.data.CloudSync
import com.mo.saveme.data.Prefs
import com.mo.saveme.util.LocationHelper
import kotlin.math.sqrt

/**
 * Keeps the position fresh and the "Save Me" notification alive so one tap on the
 * lock screen gets the user to help. Also watches for a hard impact when the user
 * turns crash detection on.
 */
class GuardService : Service(), SensorEventListener {

    companion object {
        const val ACTION_START = "com.mo.saveme.START_GUARD"
        const val ACTION_STOP = "com.mo.saveme.STOP_GUARD"
        const val ACTION_ALERT = "com.mo.saveme.SHOW_ALERT"
        const val EXTRA_REASON = "reason"

        private const val TAG = "GuardService"

        fun start(context: Context) {
            val intent = Intent(context, GuardService::class.java).setAction(ACTION_START)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.startService(Intent(context, GuardService::class.java).setAction(ACTION_STOP))
        }

        fun alert(context: Context, reason: String) {
            val intent = Intent(context, GuardService::class.java)
                .setAction(ACTION_ALERT)
                .putExtra(EXTRA_REASON, reason)
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (e: Exception) {
                Log.w(TAG, "alert service start failed: ${e.message}")
            }
        }
    }

    private lateinit var fused: FusedLocationProviderClient
    private lateinit var prefs: Prefs
    private var locationCallback: LocationCallback? = null
    private var sensorManager: SensorManager? = null
    private var lastImpactAt = 0L

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        fused = LocationServices.getFusedLocationProviderClient(this)
        Notifications.ensureChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopEverything()
                return START_NOT_STICKY
            }
            ACTION_ALERT -> {
                startInForeground()
                showAlert(intent.getStringExtra(EXTRA_REASON) ?: "في حاجة حصلت وحواليك")
            }
            else -> startInForeground()
        }
        return START_STICKY
    }

    private fun startInForeground() {
        val notification = Notifications.guardNotification(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                Notifications.ID_GUARD,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(Notifications.ID_GUARD, notification)
        }
        startLocationUpdates()
        startImpactWatch()
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    private fun startLocationUpdates() {
        if (!hasLocationPermission() || locationCallback != null) return
        val request = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 60000L)
            .setMinUpdateIntervalMillis(30000L)
            .setMaxUpdateDelayMillis(120000L)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { onNewLocation(it) }
            }
        }
        locationCallback = callback
        try {
            fused.requestLocationUpdates(request, callback, Looper.getMainLooper())
            fused.lastLocation.addOnSuccessListener { location: Location? ->
                location?.let { onNewLocation(it) }
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "location permission missing")
        }
    }

    private fun onNewLocation(location: Location) {
        LocationHelper(this).remember(location)
    }

    private fun startImpactWatch() {
        if (!prefs.crashDetection || sensorManager != null) return
        val manager = getSystemService(SensorManager::class.java) ?: return
        val accelerometer = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        manager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL)
        sensorManager = manager
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val values = event?.values ?: return
        val magnitude = sqrt(
            values[0] * values[0] + values[1] * values[1] + values[2] * values[2]
        ) / SensorManager.GRAVITY_EARTH
        if (magnitude < 3.0f) return
        val now = System.currentTimeMillis()
        if (now - lastImpactAt < 45000L) return
        lastImpactAt = now
        showAlert("حسّينا بصدمة قوية. لو إنت بخير اضغط إلغاء.")
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun showAlert(reason: String) {
        val notification = Notifications.alertNotification(this, reason)
        if (Notifications.canPostNotifications(this)) {
            try {
                NotificationManagerCompat.from(this).notify(Notifications.ID_ALERT, notification)
            } catch (e: SecurityException) {
                Log.w(TAG, "notification blocked: ${e.message}")
            }
        }
        CloudSync.logEvent(this, "alert", mapOf("reason" to reason))
    }

    private fun stopEverything() {
        locationCallback?.let { fused.removeLocationUpdates(it) }
        locationCallback = null
        sensorManager?.unregisterListener(this)
        sensorManager = null
        prefs.guardEnabled = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        locationCallback?.let { fused.removeLocationUpdates(it) }
        locationCallback = null
        sensorManager?.unregisterListener(this)
        sensorManager = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
