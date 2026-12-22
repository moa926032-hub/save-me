package com.mo.saveme.data

import android.content.Context
import android.util.Log
import com.mo.saveme.util.Geo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Finds nearby facilities from OpenStreetMap's Overpass API. No key, no billing.
 * Every answer is cached, so the last known area still works with no connection.
 */
object NearbyRepo {

    private const val TAG = "NearbyRepo"
    private const val OVERPASS_URL = "https://overpass-api.de/api/interpreter"
    private const val OVERPASS_FALLBACK = "https://overpass.kumi.systems/api/interpreter"
    private const val CACHE_TTL_MS = 10 * 60 * 1000L
    private const val CACHE_MAX_DISTANCE_M = 600.0

    suspend fun nearby(
        context: Context,
        service: ServiceType,
        lat: Double,
        lon: Double,
        radiusMeters: Int = 8000,
        forceRefresh: Boolean = false
    ): SearchResult = withContext(Dispatchers.IO) {
        val prefs = Prefs(context)

        if (!forceRefresh) {
            val cached = readCache(prefs, service.id, lat, lon)
            if (cached != null) return@withContext cached
        }

        val osm = try {
            fetchOverpass(service, lat, lon, radiusMeters)
        } catch (e: Exception) {
            Log.w(TAG, "Overpass failed: ${e.message}")
            null
        }

        if (osm != null) {
            saveCache(prefs, service.id, osm, lat, lon)
            SearchResult(places = osm, serviceId = service.id, source = "osm")
        } else {
            val stale = readCache(prefs, service.id, lat, lon, ignoreFreshness = true)
            if (stale != null) {
                stale.copy(offline = true)
            } else {
                SearchResult(
                    serviceId = service.id,
                    offline = true,
                    error = "مفيش نت ومفيش بيانات محفوظة للمنطقة دي"
                )
            }
        }
    }

    private fun saveCache(prefs: Prefs, serviceId: String, places: List<Place>, lat: Double, lon: Double) {
        val array = JSONArray()
        places.forEach { p ->
            array.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("lat", p.lat)
                    .put("lon", p.lon)
                    .put("address", p.address ?: JSONObject.NULL)
                    .put("phone", p.phone ?: JSONObject.NULL)
            )
        }
        prefs.saveCache(serviceId, array.toString(), lat, lon)
    }

    private fun readCache(
        prefs: Prefs,
        serviceId: String,
        lat: Double,
        lon: Double,
        ignoreFreshness: Boolean = false
    ): SearchResult? {
        val json = prefs.cacheFor(serviceId) ?: return null
        val meta = prefs.cacheMeta(serviceId) ?: return null
        val (ts, cacheLat, cacheLon) = meta
        val fresh = System.currentTimeMillis() - ts < CACHE_TTL_MS
        val close = Geo.distanceMeters(lat, lon, cacheLat, cacheLon) < CACHE_MAX_DISTANCE_M
        if (!ignoreFreshness && (!fresh || !close)) return null

        val places = parseCache(json, lat, lon)
        if (places.isEmpty()) return null
        return SearchResult(
            places = places,
            serviceId = serviceId,
            fromCache = !ignoreFreshness,
            source = "cache"
        )
    }

    private fun parseCache(json: String, lat: Double, lon: Double): List<Place> {
        return try {
            val array = JSONArray(json)
            (0 until array.length()).mapNotNull { i ->
                val o = array.getJSONObject(i)
                val plat = o.getDouble("lat")
                val plon = o.getDouble("lon")
                Place(
                    id = o.optString("id", "$plat,$plon"),
                    name = o.optString("name", "بدون اسم"),
                    lat = plat,
                    lon = plon,
                    address = o.optString("address").takeIf { it.isNotBlank() && it != "null" },
                    phone = o.optString("phone").takeIf { it.isNotBlank() && it != "null" },
                    distanceMeters = Geo.distanceMeters(lat, lon, plat, plon)
                )
            }.sortedBy { it.distanceMeters }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun fetchOverpass(
        service: ServiceType,
        lat: Double,
        lon: Double,
        radiusMeters: Int
    ): List<Place> {
        val selectors = service.overpassSelectors.joinToString("\n") {
            "$it(around:$radiusMeters,$lat,$lon);"
        }
        val query = "[out:json][timeout:25];(\n$selectors\n);out center tags 100;"

        return try {
            request(OVERPASS_URL, query)
        } catch (e: Exception) {
            Log.w(TAG, "primary mirror failed, trying fallback: ${e.message}")
            request(OVERPASS_FALLBACK, query)
        }.let { elements -> toPlaces(elements, service, lat, lon) }
    }

    private fun request(url: String, query: String): JSONArray {
        val body = "data=" + URLEncoder.encode(query, "UTF-8")
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.connectTimeout = 15000
        conn.readTimeout = 25000
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        conn.setRequestProperty("User-Agent", "SaveMe/1.0 (Android; emergency help app)")
        OutputStreamWriter(conn.outputStream, "UTF-8").use { it.write(body) }

        val code = conn.responseCode
        if (code !in 200..299) {
            conn.disconnect()
            throw IllegalStateException("Overpass HTTP $code")
        }
        val text = BufferedReader(InputStreamReader(conn.inputStream, "UTF-8")).use { it.readText() }
        conn.disconnect()
        return JSONObject(text).optJSONArray("elements") ?: JSONArray()
    }

    private fun toPlaces(
        elements: JSONArray,
        service: ServiceType,
        lat: Double,
        lon: Double
    ): List<Place> {
        val places = mutableListOf<Place>()
        for (i in 0 until elements.length()) {
            val element = elements.getJSONObject(i)
            val tags = element.optJSONObject("tags") ?: continue
            val plat = when {
                element.has("lat") -> element.getDouble("lat")
                element.has("center") -> element.getJSONObject("center").getDouble("lat")
                else -> continue
            }
            val plon = when {
                element.has("lon") -> element.getDouble("lon")
                element.has("center") -> element.getJSONObject("center").getDouble("lon")
                else -> continue
            }
            val name = tags.optString("name:ar")
                .ifBlank { tags.optString("name") }
                .ifBlank { tags.optString("brand") }
                .ifBlank { tags.optString("operator") }
                .ifBlank { tags.optString("amenity") }
                .ifBlank { "بدون اسم" }

            if (service.brandMatch.isNotEmpty()) {
                val haystack = listOf(
                    tags.optString("name"), tags.optString("name:ar"),
                    tags.optString("brand"), tags.optString("operator"),
                    tags.optString("brand:ar")
                ).joinToString(" ").lowercase()
                if (service.brandMatch.none { haystack.contains(it.lowercase()) }) continue
            }

            val address = listOf(
                tags.optString("addr:street"),
                tags.optString("addr:housenumber"),
                tags.optString("addr:city")
            ).filter { it.isNotBlank() }.joinToString("، ").takeIf { it.isNotBlank() }

            val phone = tags.optString("phone")
                .ifBlank { tags.optString("contact:phone") }
                .ifBlank { tags.optString("phone:mobile") }
                .takeIf { it.isNotBlank() }

            places.add(
                Place(
                    id = element.optString("id", "$plat,$plon"),
                    name = name,
                    lat = plat,
                    lon = plon,
                    address = address,
                    phone = phone,
                    distanceMeters = Geo.distanceMeters(lat, lon, plat, plon)
                )
            )
        }
        return places.sortedBy { it.distanceMeters }.take(40)
    }
}
