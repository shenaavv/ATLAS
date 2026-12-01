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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.atlas.app.data.ActivityRecord
import com.atlas.app.ui.GameViewModel
import com.atlas.app.ui.components.InfoCard
import com.atlas.app.ui.theme.Accent
import com.atlas.app.ui.theme.Amber
import com.atlas.app.ui.theme.TextPrimary
import com.atlas.app.ui.theme.TextSecondary
import com.atlas.app.util.Fmt

@Composable
fun HistoryScreen(viewModel: GameViewModel, onBack: () -> Unit) {
    val activities by viewModel.activities.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TextPrimary)
            }
            Column {
                Text("Riwayat Aktivitas", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("${activities.size} sesi tersimpan", color = TextSecondary, fontSize = 11.sp)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (activities.isEmpty()) {
                item {
                    InfoCard {
                        Text(
                            "Belum ada sesi. Tekan Mulai di halaman Peta untuk merekam aktivitas pertamamu.",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
            items(activities) { record ->
                ActivityCard(record)
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun ActivityCard(record: ActivityRecord) {
    val pace = if (record.distanceM > 0) record.durationSec / (record.distanceM / 1000.0) else 0.0
    InfoCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                when (record.type) {
                    "RUN" -> "🏃 Lari"
                    "CYCLE" -> "🚴 Sepeda"
                    else -> "🚶 Jalan"
                },
                color = Accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.size(8.dp))
            Text(Fmt.timeAgo(record.startTime), color = TextSecondary, fontSize = 11.sp)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            Fmt.distance(record.distanceM),
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "${Fmt.duration(record.durationSec)} • pace ${Fmt.pace(pace)} • ${record.calories} kkal",
            color = TextSecondary,
            fontSize = 12.sp
        )
        Text(
            "${record.steps} langkah • +${record.xpEarned} XP • +${record.coinsEarned} koin",
            color = Amber,
            fontSize = 12.sp
        )
    }
}
