package com.atlas.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atlas.app.AtlasApp
import com.atlas.app.ui.components.InfoCard
import com.atlas.app.ui.components.SectionTitle
import com.atlas.app.ui.theme.Accent
import com.atlas.app.ui.theme.Amber
import com.atlas.app.ui.theme.Surface3
import com.atlas.app.ui.theme.TextPrimary
import com.atlas.app.ui.theme.TextSecondary

/**
 * Dashboard sensor: menampilkan pembacaan langsung dari 5 sensor.
 * Halaman ini membuktikan implementasi sensor berjalan real-time.
 */
@Composable
fun SensorsScreen() {
    val context = LocalContext.current
    val hub = remember { (context.applicationContext as AtlasApp).sensors }
    val tracker = remember { (context.applicationContext as AtlasApp).locationTracker }

    // Flow disimpan dengan remember supaya listener sensor tidak didaftar ulang setiap recomposition.
    val stepsFlow = remember { hub.rawSteps() }
    val accelFlow = remember { hub.accelerationMagnitude() }
    val lightFlow = remember { hub.lightLux() }
    val azimuthFlow = remember { hub.azimuth() }
    val locationFlow = remember { tracker.locationUpdates() }

    val steps by stepsFlow.collectAsState(initial = 0f)
    val accel by accelFlow.collectAsState(initial = 0f)
    val light by lightFlow.collectAsState(initial = 0f)
    val azimuth by azimuthFlow.collectAsState(initial = 0f)
    val location by locationFlow.collectAsState(initial = null)

    val arah = when {
        azimuth < 22.5f || azimuth >= 337.5f -> "Utara"
        azimuth < 67.5f -> "Timur Laut"
        azimuth < 112.5f -> "Timur"
        azimuth < 157.5f -> "Tenggara"
        azimuth < 202.5f -> "Selatan"
        azimuth < 247.5f -> "Barat Daya"
        azimuth < 292.5f -> "Barat"
        else -> "Barat Laut"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 24.dp, bottom = 24.dp)
    ) {
        Text("SENSOR LIVE", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(
            "Data mentah dari perangkat",
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Text(hub.sensorReport(), color = TextSecondary, fontSize = 11.sp)

        Spacer(Modifier.height(16.dp))

        SectionTitle("1 • GPS (FusedLocationProvider)")
        InfoCard {
            if (location == null) {
                Text("Menunggu sinyal GPS…", color = TextSecondary, fontSize = 13.sp)
            } else {
                val loc = location!!
                Text(
                    "Lat %.6f • Lng %.6f".format(loc.latitude, loc.longitude),
                    color = TextPrimary,
                    fontSize = 14.sp
                )
                Text(
                    "Akurasi ±${loc.accuracy.toInt()} m • Kecepatan ${"%.1f".format(loc.speed * 3.6f)} km/j",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Mengecek zona rebutan di sekitar posisimu…",
                    color = Accent,
                    fontSize = 11.sp
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        SectionTitle("2 • Step Counter (pedometer)")
        InfoCard {
            Text("${steps.toInt()} langkah", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(
                "Akumulatif sejak perangkat menyala.",
                color = TextSecondary,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { ((steps % 10000f) / 10000f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = Accent,
                trackColor = Surface3
            )
        }

        Spacer(Modifier.height(14.dp))
        SectionTitle("3 • Akselerometer (guncangan)")
        InfoCard {
            Text("%.2f m/s²".format(accel), color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(
                "Memantau intensitas gerak; dipakai untuk mendeteksi guncangan saat sesi berjalan.",
                color = TextSecondary,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (accel / 30f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = Amber,
                trackColor = Surface3
            )
        }

        Spacer(Modifier.height(14.dp))
        SectionTitle("4 • Sensor Cahaya")
        InfoCard {
            Text("${light.toInt()} lux", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(
                when {
                    light < 20 -> "Gelap — pakai pakaian reflektif."
                    light < 500 -> "Cahaya redup, nyaman untuk lari."
                    else -> "Terang — jangan lupa tabir surya."
                },
                color = Accent,
                fontSize = 12.sp
            )
        }

        Spacer(Modifier.height(14.dp))
        SectionTitle("5 • Kompas (rotation vector)")
        InfoCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("%.0f°".format(azimuth), color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(arah, color = Amber, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Text(
                "Arah hadap perangkat dipakai untuk orientasi peta.",
                color = TextSecondary,
                fontSize = 11.sp
            )
        }

        Spacer(Modifier.height(20.dp))
    }
}
