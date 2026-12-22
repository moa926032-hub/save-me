package com.mo.saveme.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.BottomSheetScaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

@OptIn(ExperimentalMaterial3Api::class)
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
    var selected by remember { mutableStateOf<Place?>(null) }

    val scaffoldState = rememberBottomSheetScaffoldState()

    fun load(force: Boolean) {
        scope.launch {
            loading = true
            val helper = LocationHelper(context)
            val point = helper.coordinates()
            coords = point
            if (point == null) {
                loading = false
                note = "محتاجين إذن الموقع عشان نلاقي أقرب مكان"
                return@launch
            }
            val found = NearbyRepo.nearby(context, service, point.first, point.second, radius, force)
            result = found
            selected = found.places.firstOrNull()
            loading = false
            note = when {
                found.error != null -> found.error!!
                found.offline -> "مفيش نت — آخر نتيجة محفوظة"
                found.fromCache -> "نتيجة محفوظة من آخر بحث"
                else -> "OpenStreetMap • ${found.places.size} مكان"
            }
        }
    }

    LaunchedEffect(service.id, radius) { load(false) }

    Box(Modifier.fillMaxSize()) {
        val point = coords
        if (point != null) {
            OsmMap(
                center = point,
                places = result.places,
                selected = selected,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع")
                    }
                    Column(Modifier.padding(end = 8.dp)) {
                        Text(
                            text = "${service.emoji} ${service.title}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = note,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { load(true) }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "تحديث")
                    }
                }
            }
        }

        BottomSheetScaffold(
            scaffoldState = scaffoldState,
            sheetPeekHeight = 232.dp,
            containerColor = Color.Transparent,
            sheetContainerColor = MaterialTheme.colorScheme.surface,
            sheetContentColor = MaterialTheme.colorScheme.onSurface,
            sheetDragHandle = {
                Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .size(width = 44.dp, height = 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.outline)
                    )
                }
            },
            sheetContent = {
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (loading) "بندور..." else "أقرب ${result.places.size} مكان",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        service.emergencyNumber?.let { number ->
                            Button(
                                onClick = { Intents.call(context, number) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) { Text("اتصل $number") }
                        }
                    }

                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(2000 to "٢ كم", 5000 to "٥ كم", 10000 to "١٠ كم", 25000 to "٢٥ كم").forEach { (meters, label) ->
                            FilterChip(
                                selected = radius == meters,
                                onClick = { radius = meters },
                                label = { Text(label) }
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(result.places) { index, place ->
                            val cardScale = selectionScale(selected?.id == place.id)
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = cardScale
                                        scaleY = cardScale
                                    }
                            ) {
                                PlaceCard(
                                    place = place,
                                    onCall = { Intents.dial(context, it) },
                                    onDirections = { Intents.directions(context, place.lat, place.lon, place.name) },
                                    highlighted = selected?.id == place.id,
                                    onSelect = { selected = place },
                                    modifier = Modifier.staggeredEntrance(index, itemKey = place.id)
                                )
                            }
                        }

                        if (!loading && result.places.isEmpty()) {
                            item {
                                InfoCard(
                                    title = "مفيش نتايج قريبة",
                                    body = "جرّب تكبّر نطاق البحث، أو اسأل المساعد الذكي."
                                )
                            }
                        }

                        item {
                            Button(
                                onClick = onAssistant,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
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
            }
        ) {}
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
    { "id": "background", "type": "background", "paint": { "background-color": "#0F0F13" } },
    { "id": "osm", "type": "raster", "source": "osm" }
  ]
}
"""

@Composable
private fun OsmMap(
    center: Pair<Double, Double>,
    places: List<Place>,
    selected: Place?,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var mapView by remember { mutableStateOf<MapView?>(null) }
    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleLoaded by remember { mutableStateOf(false) }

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
                        prepareLayers(style)
                        styleLoaded = true
                    }
                }
            }
        }
    )

    // Pins drop in one by one once results arrive.
    LaunchedEffect(places, styleLoaded) {
        val map = mapLibreMap ?: return@LaunchedEffect
        if (!styleLoaded) return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect
        val source = style.getSource("saveme-pins") as? GeoJsonSource ?: return@LaunchedEffect
        val growing = mutableListOf<Feature>()
        places.take(30).forEach { place ->
            growing.add(Feature.fromGeometry(Point.fromLngLat(place.lon, place.lat)))
            source.setGeoJson(FeatureCollection.fromFeatures(growing.toList()))
            delay(70)
        }
    }

    // Route line to the selected place.
    LaunchedEffect(selected, styleLoaded) {
        val map = mapLibreMap ?: return@LaunchedEffect
        if (!styleLoaded) return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect
        val route = style.getSource("saveme-route") as? GeoJsonSource ?: return@LaunchedEffect
        val place = selected
        if (place == null) {
            route.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
            return@LaunchedEffect
        }
        val line = LineString.fromLngLats(
            listOf(Point.fromLngLat(center.second, center.first), Point.fromLngLat(place.lon, place.lat))
        )
        route.setGeoJson(Feature.fromGeometry(line))
        try {
            val bounds = LatLngBounds.Builder()
                .include(LatLng(center.first, center.second))
                .include(LatLng(place.lat, place.lon))
                .build()
            map.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 120))
        } catch (e: Exception) {
            // bounds can fail for a single point; the pin is already visible
        }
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

private fun prepareLayers(style: Style) {
    try {
        style.addSource(GeoJsonSource("saveme-pins", FeatureCollection.fromFeatures(emptyList())))
        style.addLayer(
            CircleLayer("saveme-pins-layer", "saveme-pins").withProperties(
                PropertyFactory.circleRadius(7f),
                PropertyFactory.circleColor("#FF4D4F"),
                PropertyFactory.circleStrokeWidth(2f),
                PropertyFactory.circleStrokeColor("#FFFFFF")
            )
        )
        style.addSource(GeoJsonSource("saveme-route", FeatureCollection.fromFeatures(emptyList())))
        style.addLayer(
            LineLayer("saveme-route-layer", "saveme-route").withProperties(
                PropertyFactory.lineColor("#FF4D4F"),
                PropertyFactory.lineWidth(4f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineOpacity(0.85f)
            )
        )
    } catch (e: Exception) {
        // a failed layer must never take the screen down
    }
}
