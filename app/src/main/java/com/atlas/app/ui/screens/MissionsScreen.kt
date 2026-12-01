package com.atlas.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.atlas.app.data.Mission
import com.atlas.app.ui.GameViewModel
import com.atlas.app.ui.components.InfoCard
import com.atlas.app.ui.theme.Accent
import com.atlas.app.ui.theme.Amber
import com.atlas.app.ui.theme.Ink
import com.atlas.app.ui.theme.Surface3
import com.atlas.app.ui.theme.TextPrimary
import com.atlas.app.ui.theme.TextSecondary

@Composable
fun MissionsScreen(viewModel: GameViewModel) {
    val missions by viewModel.missions.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(Modifier.padding(top = 24.dp, bottom = 4.dp)) {
                Text("MISI HARIAN", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Selesaikan misi, kumpulkan XP",
                    color = TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Progres otomatis terisi dari sensor dan GPS.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        val active = missions.filter { !it.completed }
        val done = missions.filter { it.completed }
        val ready = done.filter { !it.claimed }

        if (ready.isNotEmpty()) {
            item {
                Text(
                    "${ready.size} misi siap diambil hadiahnya",
                    color = Amber,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        items(active) { mission ->
            MissionCard(mission = mission, onClaim = { viewModel.claimMission(mission) })
        }

        if (done.isNotEmpty()) {
            item {
                Text(
                    "Selesai",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            items(done) { mission ->
                MissionCard(mission = mission, onClaim = { viewModel.claimMission(mission) })
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun MissionCard(mission: Mission, onClaim: () -> Unit) {
    val fraction = if (mission.target > 0) {
        (mission.progress / mission.target).toFloat().coerceIn(0f, 1f)
    } else 0f

    InfoCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    mission.title,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(mission.description, color = TextSecondary, fontSize = 11.sp)
            }
            Text(
                if (mission.claimed) "✔" else "+${mission.rewardXp} XP",
                color = if (mission.claimed) TextSecondary else Amber,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier.fillMaxWidth().height(9.dp),
            color = if (mission.completed) Accent else Amber,
            trackColor = Surface3
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${mission.progress.toInt()} / ${mission.target.toInt()}",
                color = TextSecondary,
                fontSize = 11.sp,
                modifier = Modifier.weight(1f)
            )
            if (mission.completed && !mission.claimed) {
                Button(
                    onClick = onClaim,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Ink)
                ) {
                    Text("Ambil hadiah", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            } else if (mission.claimed) {
                Text("Hadiah diambil", color = TextSecondary, fontSize = 11.sp)
            }
        }
    }
}
