package com.mo.saveme.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.mo.saveme.data.Place
import com.mo.saveme.data.NearbyRepo
import com.mo.saveme.data.Prefs
import com.mo.saveme.data.ServiceType
import com.mo.saveme.data.Services
import com.mo.saveme.service.GuardService
import com.mo.saveme.util.Intents
import com.mo.saveme.util.LocationHelper
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    prefs: Prefs,
    onOpenService: (ServiceType) -> Unit,
    onSos: () -> Unit,
    onQuickPanel: () -> Unit,
    onAssistant: () -> Unit,
    onSettings: () -> Unit,
    onTestAlert: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var coords by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var accuracy by remember { mutableStateOf<Float?>(null) }
    var locating by remember { mutableStateOf(true) }
    var locationNote by remember { mutableStateOf("بنحدد موقعك...") }
    var nearest by remember { mutableStateOf<Place?>(null) }
    var guardOn by remember { mutableStateOf(prefs.guardEnabled) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    fun refresh(force: Boolean) {
        scope.launch {
            locating = true
            val helper = LocationHelper(context)
            if (!helper.hasPermission()) {
                val cached = helper.cachedCoordinates()
                if (cached == null) {
                    locating = false
                    locationNote = "محتاجين إذن الموقع عشان نلاقي أقرب مكان ليك"
                    return@launch
                }
                coords = cached
                locationNote = "موقع محفوظ من آخر مرة"
            } else {
                val fix = helper.current()
                if (fix != null) {
                    coords = fix.latitude to fix.longitude
                    accuracy = fix.accuracy
                    locationNote = "موقعك الحالي"
                } else {
                    val cached = helper.cachedCoordinates()
                    if (cached != null) {
                        coords = cached
                        locationNote = "آخر موقع معروف"
                    } else {
                        locationNote = "مش قادرين نجيب الموقع دلوقتي"
                    }
                }
            }
            locating = false
            val point = coords ?: return@launch
            val result = NearbyRepo.nearby(
                context, Services.hospital, point.first, point.second, 8000, force
            )
            nearest = result.places.firstOrNull()
        }
    }

    LaunchedEffect(Unit) {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        if (fine != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.POST_NOTIFICATIONS,
                    Manifest.permission.CALL_PHONE
                )
            )
        }
        refresh(false)
    }

    val headerScale by remember {
        derivedStateOf { headerScaleFor(listState.firstVisibleItemScrollOffset) }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp)
                    .graphicsLayer {
                        scaleX = headerScale
                        scaleY = headerScale
                        alpha = 0.55f + 0.45f * headerScale
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
                    }
            ) {
                Text(
                    text = "Save Me",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "محتاج مساعدة؟ اختار الخدمة، وإحنا نوديك لأقرب مكان.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            EmergencyHeroCards(onCall = { Intents.dial(context, it) })
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(1),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(9.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(
                                    if (coords != null) Green else Amber
                                )
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = locationNote,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { refresh(true) }) {
                            Text(if (locating) "..." else "تحديث")
                        }
                    }
                    coords?.let { point ->
                        Text(
                            text = buildString {
                                append(String.format("%.5f, %.5f", point.first, point.second))
                                accuracy?.let { append("  •  دقة ±${it.toInt()} م") }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    nearest?.let { place ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "أقرب مستشفى: ${place.name} • ${com.mo.saveme.util.Geo.formatDistance(place.distanceMeters)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Row {
                            TextButton(onClick = { Intents.directions(context, place.lat, place.lon, place.name) }) {
                                Text("الاتجاهات")
                            }
                            TextButton(onClick = onQuickPanel) { Text("كل الخدمات") }
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = onSos,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .staggeredEntrance(2),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Filled.Bolt, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text("استغاثة", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onQuickPanel,
                    modifier = Modifier.weight(1f)
                ) { Text("خدمات سريعة") }
                OutlinedButton(
                    onClick = onTestAlert,
                    modifier = Modifier.weight(1f)
                ) { Text("تنبيه شاشة القفل") }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            SectionTitle("محتاج إيه؟")
        }

        val mainServices = Services.main
        mainServices.chunked(2).forEachIndexed { rowIndex, rowServices ->
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowServices.forEach { service ->
                        ServiceCard(
                            service = service,
                            onClick = { onOpenService(service) },
                            modifier = Modifier
                                .weight(1f)
                                .staggeredEntrance(3 + rowIndex)
                        )
                    }
                    if (rowServices.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        item {
            SectionTitle("مركز خدمة شبكتك")
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Services.networks.forEach { network ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenService(network) },
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = network.emoji, fontSize = 16.sp)
                            Text(
                                text = network.title,
                                style = MaterialTheme.typography.labelMedium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onAssistant() }
                    .staggeredEntrance(9),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "المساعد الذكي",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            "أعراض، إسعافات أولية، تصرف آمن في حادثة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        item {
            val running = guardOn
            InfoCard(
                title = if (running) "وضع الاستعداد شغال" else "وضع الاستعداد مقفول",
                body = if (running) {
                    "إشعار Save Me ظاهر على شاشة القفل، وفيه زرار استغاثة وزرار الخدمات."
                } else {
                    "شغّله عشان يفضل إشعار الاستغاثة ظاهر على شاشة القفل وانت مش فاتح التطبيق."
                },
                accent = if (running) Green else Amber,
                modifier = Modifier.staggeredEntrance(10),
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (running) {
                                    GuardService.stop(context)
                                    prefs.guardEnabled = false
                                    guardOn = false
                                } else {
                                    prefs.guardEnabled = true
                                    GuardService.start(context)
                                    guardOn = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (running) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text(if (running) "قفله" else "شغّله")
                        }
                        TextButton(onClick = onSettings) {
                            Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("إعدادات")
                        }
                    }
                }
            )
        }

        item {
            Text(
                text = "Save Me بيدلك على الأماكن وبيشرح، وهو مش جهة طوارئ ومش بديل عن مكالمة الإسعاف. الأرقام: إسعاف 123 • مطافئ 180 • شرطة 122.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp)
            )
        }
    }
}
