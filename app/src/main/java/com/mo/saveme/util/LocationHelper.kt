package com.mo.saveme.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.mo.saveme.data.Prefs
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class LocationHelper(private val context: Context) {

    private val client = LocationServices.getFusedLocationProviderClient(context)
    private val prefs = Prefs(context)

    fun hasPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    fun hasBackgroundPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_BACKGROUND_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun lastKnown(): Location? {
        if (!hasPermission()) return null
        return try {
            client.lastLocation.await()
        } catch (e: Exception) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun current(): Location? {
        if (!hasPermission()) return null
        val fromSystem = withTimeoutOrNull(4000) {
            try {
                client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token).await()
            } catch (e: Exception) {
                null
            }
        }
        val fresh = fromSystem ?: lastKnown()
        fresh?.let { remember(it) }
        return fresh
    }

    fun remember(location: Location) {
        prefs.lastLat = location.latitude
        prefs.lastLon = location.longitude
        prefs.lastAccuracy = location.accuracy
        prefs.lastFixTime = System.currentTimeMillis()
    }

    /** Coordinates that are good enough to search from: live fix first, then the last one we stored. */
    suspend fun coordinates(): Pair<Double, Double>? {
        val live = current()
        if (live != null) return live.latitude to live.longitude
        if (prefs.hasLastFix) return prefs.lastLat to prefs.lastLon
        return null
    }

    fun cachedCoordinates(): Pair<Double, Double>? =
        if (prefs.hasLastFix) prefs.lastLat to prefs.lastLon else null
}
