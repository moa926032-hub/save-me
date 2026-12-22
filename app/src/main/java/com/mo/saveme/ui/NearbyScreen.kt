package com.mo.saveme.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.mo.saveme.data.NearbyRepo
import com.mo.saveme.data.Place
import com.mo.saveme.data.SearchResult
import com.mo.saveme.data.ServiceType
import com.mo.saveme.util.Intents
import com.mo.saveme.util.LocationHelper
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

@Composable
fun NearbyScreen(
    service: ServiceType,
    onBack: () -> Unit,
    onAssistant: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var radius by remember { mutableStateOf(8000) }
    var result by remember { mutableStateOf(SearchResult(serviceId = service.id)) }
    var loading by remember { mutableStateOf(true) }
    var coords by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var note by remember { mutableStateOf("بندور حواليك...") }

    fun load(force: Boolean) {
        scope.launch {
            loading = true
            val helper = LocationHelper(context)
            val point = helper.coordinates()
            coords = point
            if (point == null) {
                loading = false
                note = "محتاجين إذن الموقع عشان نلاقي أقرب مكان. من الإعدادات فعّل إذن الموقع."
                return@launch
            }
            val found = NearbyRepo.nearby(context, service, point.first, point.second, radius, force)
            result = found
            loading = false
            note = when {
                found.error != null -> found.error!!
                found.offline -> "مفيش نت — دي آخر نتيجة محفوظة لنفس المنطقة"
                found.fromCache -> "نتيجة محفوظة من آخر بحث"
                else -> "من OpenStreetMap"
            }
        }
    }

    LaunchedEffect(service.id, radius) { load(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع")
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "${service.emoji} أقرب ${service.title}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        service.emergencyNumber?.let { number ->
            item {
                Button(
                    onClick = { Intents.call(context, number) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .staggeredEntrance(1),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("اتصل بـ $number دلوقتي", fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(2000 to "٢ كم", 5000 to "٥ كم", 10000 to "١٠ كم", 25000 to "٢٥ كم").forEach { (meters, label) ->
                    FilterChip(
                        selected = radius == meters,
                        onClick = { radius = meters },
                        label = { Text(label) }
                    )
                }
            }
        }

        item {
            val point = coords
            if (point != null) {
                Column {
                    OsmMap(
                        center = point,
                        places = result.places,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    )
                    Text(
                        text = "© OpenStreetMap contributors — خرائط مجانية بدون مفتاح",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        if (loading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        itemsIndexed(result.places) { index, place ->
            PlaceCard(
                place = place,
                onCall = { Intents.dial(context, it) },
                onDirections = { Intents.directions(context, place.lat, place.lon, place.name) },
                modifier = Modifier.staggeredEntrance(index)
            )
        }

        if (!loading && result.places.isEmpty()) {
            item {
                InfoCard(
                    title = "مفيش نتايج قريبة",
                    body = "جرّب تكبّر نطاق البحث، أو اسأل المساعد الذكي وهو يساعدك تحدد الخدمة الصح."
                )
            }
        }

        item {
            Button(
                onClick = onAssistant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Text(
                    "مش متأكد إيه اللي محتاجه؟ اسأل المساعد",
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

private const val OSM_STYLE = """
{
  "version": 8,
  "name": "SaveMe OSM",
  "sources": {
    "osm": {
      "type": "raster",
      "tiles": ["https://tile.openstreetmap.org/{z}/{x}/{y}.png"],
      "tileSize": 256,
      "minzoom": 0,
      "maxzoom": 19,
      "attribution": "© OpenStreetMap contributors"
    }
  },
  "layers": [
    { "id": "background", "type": "background", "paint": { "background-color": "#101014" } },
    { "id": "osm", "type": "raster", "source": "osm" }
  ]
}
"""

@Composable
private fun OsmMap(
    center: Pair<Double, Double>,
    places: List<Place>,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var mapView by remember { mutableStateOf<MapView?>(null) }
    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            MapLibre.getInstance(ctx)
            MapView(ctx).apply {
                onCreate(null)
                mapView = this
                getMapAsync { map ->
                    mapLibreMap = map
                    map.cameraPosition = CameraPosition.Builder()
                        .target(LatLng(center.first, center.second))
                        .zoom(13.5)
                        .build()
                    map.setStyle(Style.Builder().fromJson(OSM_STYLE)) { style ->
                        drawPins(style, center, places)
                    }
                }
            }
        }
    )

    LaunchedEffect(places, center, mapLibreMap) {
        val map = mapLibreMap ?: return@LaunchedEffect
        map.getStyle { style -> drawPins(style, center, places) }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView?.onStart()
                Lifecycle.Event.ON_RESUME -> mapView?.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView?.onPause()
                Lifecycle.Event.ON_STOP -> mapView?.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView?.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

private fun drawPins(style: Style, center: Pair<Double, Double>, places: List<Place>) {
    try {
        val features = mutableListOf<Feature>()
        features.add(Feature.fromGeometry(Point.fromLngLat(center.second, center.first)))
        places.take(30).forEach { place ->
            features.add(Feature.fromGeometry(Point.fromLngLat(place.lon, place.lat)))
        }
        val collection = FeatureCollection.fromFeatures(features)

        val existing = style.getSource("saveme-pins") as? GeoJsonSource
        if (existing != null) {
            existing.setGeoJson(collection)
            return
        }
        style.addSource(GeoJsonSource("saveme-pins", collection))
        style.addLayer(
            CircleLayer("saveme-pins-layer", "saveme-pins").withProperties(
                PropertyFactory.circleRadius(7f),
                PropertyFactory.circleColor("#FF4D4F"),
                PropertyFactory.circleStrokeWidth(2f),
                PropertyFactory.circleStrokeColor("#FFFFFF")
            )
        )
    } catch (e: Exception) {
        // a missing pin layer must never take the screen down
    }
}
