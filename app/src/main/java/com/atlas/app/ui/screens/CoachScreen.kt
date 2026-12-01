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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.atlas.app.ui.CoachViewModel
import com.atlas.app.ui.theme.Accent
import com.atlas.app.ui.theme.Ink
import com.atlas.app.ui.theme.Surface2
import com.atlas.app.ui.theme.Surface3
import com.atlas.app.ui.theme.TextPrimary
import com.atlas.app.ui.theme.TextSecondary

@Composable
fun CoachScreen(viewModel: CoachViewModel = viewModel()) {
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text("AI COACH", color = Accent, fontSize = 12.sp)
            Text(
                "Tanya apa saja, Coach tahu statistikmu",
                color = TextPrimary,
                fontSize = 20.sp
            )
            if (!viewModel.aiReady) {
                Text(
                    "GEMINI_API_KEY belum diisi — jawaban memakai mode offline.",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages) { message ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 300.dp)
                            .background(
                                color = if (message.fromUser) Accent else Surface2,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .padding(12.dp)
                    ) {
                        Text(
                            text = message.text,
                            color = if (message.fromUser) Ink else TextPrimary,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        // Saran cepat
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                onClick = { viewModel.suggestion("Buat rencana latihan hari ini") },
                label = { Text("Rencana hari ini", fontSize = 11.sp) }
            )
            AssistChip(
                onClick = { viewModel.suggestion("Zona mana yang sebaiknya saya rebut dulu?") },
                label = { Text("Zona terdekat", fontSize = 11.sp) }
            )
            AssistChip(
                onClick = { viewModel.suggestion("Tips memperbaiki pace lari saya") },
                label = { Text("Perbaiki pace", fontSize = 11.sp) }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Tanya Coach…", color = TextSecondary, fontSize = 13.sp) },
                shape = RoundedCornerShape(18.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Surface3,
                    unfocusedContainerColor = Surface3,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = Accent
                )
            )
            Spacer(Modifier.size(8.dp))
            IconButton(
                onClick = {
                    viewModel.send(input)
                    input = ""
                },
                enabled = !busy && input.isNotBlank()
            ) {
                Icon(
                    Icons.Filled.Send,
                    contentDescription = "Kirim",
                    tint = if (!busy && input.isNotBlank()) Accent else TextSecondary
                )
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}
