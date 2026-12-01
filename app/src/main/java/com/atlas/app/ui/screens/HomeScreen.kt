package com.atlas.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.atlas.app.data.GameRepository
import com.atlas.app.ui.GameViewModel
import com.atlas.app.ui.components.InfoCard
import com.atlas.app.ui.components.SectionTitle
import com.atlas.app.ui.components.StatTile
import com.atlas.app.ui.theme.Accent
import com.atlas.app.ui.theme.Amber
import com.atlas.app.ui.theme.Ink
import com.atlas.app.ui.theme.Surface3
import com.atlas.app.ui.theme.TextPrimary
import com.atlas.app.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    viewModel: GameViewModel,
    onOpenHistory: () -> Unit,
    onOpenMap: () -> Unit
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val missions by viewModel.missions.collectAsStateWithLifecycle()
    val zones by viewModel.zones.collectAsStateWithLifecycle()
    val recommendation by viewModel.recommendation.collectAsStateWithLifecycle()
    val thinking by viewModel.thinking.collectAsStateWithLifecycle()

    val xp = profile?.xp ?: 0
    val level = profile?.level ?: GameRepository.levelFor(xp)
    val inLevel = GameRepository.xpIntoLevel(xp)
    val progress = inLevel.toFloat() / GameRepository.XP_PER_LEVEL

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 24.dp, bottom = 24.dp)
    ) {
        Text("ATLAS", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(
            "Hai, ${profile?.name ?: "Runner"} 👟",
            color = TextPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Setiap langkah adalah misi baru.",
            color = TextSecondary,
            fontSize = 13.sp
        )

        Spacer(Modifier.height(18.dp))

        // Kartu level
        InfoCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("LEVEL $level", color = Amber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "$inLevel / ${GameRepository.XP_PER_LEVEL} XP",
                        color = TextPrimary,
                        fontSize = 15.sp
                    )
                }
                Text("🪙 ${profile?.coins ?: 0}", color = TextPrimary, fontSize = 15.sp)
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
                color = Accent,
                trackColor = Surface3
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "🔥 Streak ${profile?.streakDays ?: 0} hari • ${profile?.totalActivities ?: 0} sesi selesai",
                color = TextSecondary,
                fontSize = 12.sp
            )
        }

        Spacer(Modifier.height(14.dp))

        // Tombol aksi
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onOpenMap,
                modifier = Modifier.weight(1f).height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Ink)
            ) {
                Icon(Icons.Filled.DirectionsRun, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.size(8.dp))
                Text("Mulai", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onOpenHistory,
                modifier = Modifier.weight(1f).height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.size(8.dp))
                Text("Riwayat")
            }
        }

        Spacer(Modifier.height(18.dp))

        // Statistik
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(
                label = "Total jarak",
                value = String.format("%.1f km", (profile?.totalDistanceM ?: 0.0) / 1000.0),
                modifier = Modifier.weight(1f)
            )
            StatTile(
                label = "Langkah",
                value = "${profile?.totalSteps ?: 0L}",
                modifier = Modifier.weight(1f)
            )
            StatTile(
                label = "Zona",
                value = "${zones.count { it.captured }}/${zones.size}",
                modifier = Modifier.weight(1f),
                accent = Amber
            )
        }

        Spacer(Modifier.height(18.dp))

        // Rekomendasi AI
        SectionTitle("Rekomendasi AI Coach")
        InfoCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Accent)
                Spacer(Modifier.size(8.dp))
                Text(
                    if (viewModel.aiReady) "Gemini siap membantu" else "Mode offline (tanpa API key)",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                recommendation ?: "Minta rencana latihan hari ini berdasarkan statistikmu.",
                color = TextPrimary,
                fontSize = 14.sp
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { viewModel.askRecommendation() },
                enabled = !thinking,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Ink)
            ) {
                if (thinking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Ink
                    )
                    Spacer(Modifier.size(8.dp))
                }
                Text(if (recommendation == null) "Minta saran" else "Perbarui saran")
            }
        }

        Spacer(Modifier.height(18.dp))

        // Misi ringkas
        SectionTitle("Misi aktif")
        val active = missions.filter { !it.completed }
        if (active.isEmpty()) {
            InfoCard {
                Text("Semua misi selesai. Kerja bagus! 🎉", color = TextPrimary, fontSize = 14.sp)
            }
        } else {
            active.take(3).forEach { mission ->
                InfoCard(modifier = Modifier.padding(bottom = 10.dp)) {
                    Text(mission.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (mission.progress / mission.target).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = Accent,
                        trackColor = Surface3
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${mission.progress.toInt()} / ${mission.target.toInt()} • +${mission.rewardXp} XP",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}
