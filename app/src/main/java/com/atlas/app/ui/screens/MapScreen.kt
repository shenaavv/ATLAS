package com.atlas.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.atlas.app.ui.GameViewModel
import com.atlas.app.ui.components.ChoiceRow
import com.atlas.app.ui.theme.Accent
import com.atlas.app.ui.theme.Amber
import com.atlas.app.ui.theme.Danger
import com.atlas.app.ui.theme.Ink
import com.atlas.app.ui.theme.Surface1
import com.atlas.app.ui.theme.Surface2
import com.atlas.app.ui.theme.TextPrimary
import com.atlas.app.ui.theme.TextSecondary
import com.atlas.app.util.Fmt
import com.atlas.app.util.Geo
import com.atlas.app.util.GeoPoint

@Composable
fun MapScreen(
    viewModel: GameViewModel,
    locationGranted: Boolean,
    onRequestPermissions: () -> Unit
) {
    val zones by viewModel.zones.collectAsStateWithLifecycle()
    val tracking by viewModel.tracking.collectAsStateWithLifecycle()
    val currentLocation by viewModel.currentLocation.collectAsStateWithLifecycle()

    var sport by remember { mutableStateOf("RUN") }
    var centered by remember { mutableStateOf(false) }

    val startTarget = currentLocation?.let { LatLng(it.lat, it.lng) } ?: LatLng(-6.2, 106.816666)
    val cameraPositionState = rememberCameraPositionState()

    LaunchedEffect(Unit) {
        cameraPositionState.move(CameraUpdateFactory.newLatLngZoom(startTarget, 16f))
    }

    LaunchedEffect(currentLocation) {
        val loc = currentLocation
        if (loc != null && !centered) {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(LatLng(loc.lat, loc.lng), 17f)
            )
            centered = true
        }
    }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (!locationGranted) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Surface1)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Filled.MyLocation, contentDescription = null, tint = Accent, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Izin lokasi dibutuhkan", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "ATLAS memakai GPS untuk merekam rute dan zona rebutan.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onRequestPermissions) { Text("Izinkan lokasi") }
                }
            } else {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraPositionState,
                    properties = MapProperties(isMyLocationEnabled = true),
                    uiSettings = MapUiSettings(
                        zoomControlsEnabled = false,
                        mapToolbarEnabled = false
                    )
                ) {
                    zones.forEach { zone ->
                        val center = LatLng(zone.lat, zone.lng)
                        Circle(
                            center = center,
                            radius = zone.radiusM.toDouble(),
                            fillColor = (if (zone.captured) Accent else Amber).copy(alpha = 0.18f),
                            strokeColor = if (zone.captured) Accent else Amber,
                            strokeWidth = 3f
                        )
                        val markerState = remember(zone.id) { MarkerState(position = center) }
                        Marker(
                            state = markerState,
                            title = zone.name,
                            snippet = if (zone.captured) "Sudah direbut" else "+${zone.rewardXp} XP • +${zone.rewardCoins} koin",
                            icon = BitmapDescriptorFactory.defaultMarker(
                                if (zone.captured) BitmapDescriptorFactory.HUE_GREEN
                                else BitmapDescriptorFactory.HUE_ORANGE
                            )
                        )
                    }

                    if (tracking.points.size > 1) {
                        Polyline(
                            points = tracking.points.map { LatLng(it.lat, it.lng) },
                            color = Accent,
                            width = 10f
                        )
                    }
                }
            }

            // Pesan capture / status
            tracking.message?.let { message ->
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(12.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Surface2
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(message, color = TextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f, false))
                        IconButton(onClick = { viewModel.clearMessage() }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = null, tint = TextSecondary)
                        }
                    }
                }
            }
        }

        // Panel kontrol
        Surface(color = Surface1, shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)) {
            Column(Modifier.padding(16.dp)) {
                if (tracking.active) {
                    Text("SESI ${tracking.type}", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MetricBlock("Jarak", Fmt.distance(tracking.distanceM))
                        MetricBlock("Waktu", Fmt.duration(tracking.durationSec))
                        MetricBlock("Pace", Fmt.pace(tracking.paceSecPerKm))
                        MetricBlock("Langkah", "${tracking.steps}")
                    }
                    Text(
                        "Sensor: guncangan ${tracking.shakeCount} • cahaya ${tracking.lightLux.toInt()} lux",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { viewModel.stopTracking() },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Danger, contentColor = Ink)
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Akhiri sesi", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Text("PILIH AKTIVITAS", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    ChoiceRow(
                        options = listOf(
                            "RUN" to "Lari",
                            "WALK" to "Jalan",
                            "CYCLE" to "Sepeda"
                        ),
                        selected = sport,
                        onSelect = { sport = it }
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { viewModel.startTracking(sport) },
                        enabled = locationGranted,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Ink)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Mulai merekam", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("Zona terdekat", color = TextSecondary, fontSize = 11.sp)
                val here = currentLocation
                val nearest = remember(zones, here) {
                    zones.filter { !it.captured }
                        .map { zone ->
                            val d = if (here == null) Double.MAX_VALUE
                            else Geo.distanceMeters(here, GeoPoint(zone.lat, zone.lng))
                            zone to d
                        }
                        .sortedBy { it.second }
                        .take(4)
                }
                LazyColumn(modifier = Modifier.height(96.dp)) {
                    if (nearest.isEmpty()) {
                        item {
                            Text(
                                "Semua zona di sekitarmu sudah dikuasai.",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                    items(nearest) { pair ->
                        val zone = pair.first
                        val distance = pair.second
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                zone.name,
                                color = TextPrimary,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.size(10.dp))
                            Text(
                                if (distance == Double.MAX_VALUE) "-" else Fmt.distance(distance),
                                color = Amber,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = onRequestPermissions,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Perbarui izin sensor & lokasi", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun MetricBlock(label: String, value: String) {
    Column {
        Text(label, color = TextSecondary, fontSize = 10.sp)
        Text(value, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}
