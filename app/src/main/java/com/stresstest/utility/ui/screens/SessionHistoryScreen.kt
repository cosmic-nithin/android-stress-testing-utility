package com.stresstest.utility.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stresstest.utility.data.model.SessionHistoryItem
import com.stresstest.utility.ui.theme.AccentCyan
import com.stresstest.utility.ui.theme.AccentOrange
import com.stresstest.utility.ui.theme.DarkBackground
import com.stresstest.utility.ui.theme.SurfaceBorder
import com.stresstest.utility.ui.theme.SurfaceDark
import com.stresstest.utility.ui.theme.TextPrimary
import com.stresstest.utility.ui.theme.TextSecondary
import com.stresstest.utility.ui.viewmodel.StressViewModel
import java.util.Locale

@Composable
fun SessionHistoryScreen(
    viewModel: StressViewModel
) {
    val historyItems by viewModel.historyItems.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.refreshHistory()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "LOG HISTORY",
                style = androidx.compose.material3.MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = { viewModel.refreshHistory() }) {
                Icon(imageVector = Icons.Default.Refresh, contentDescription = "Refresh", tint = AccentCyan)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (historyItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No saved stress session logs found.",
                    fontFamily = FontFamily.Monospace,
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(historyItems, key = { it.fileName }) { item ->
                    HistoryItemCard(
                        item = item,
                        onShare = { viewModel.shareLogFile(item.file) },
                        onDelete = { viewModel.deleteLogFile(item.file) }
                    )
                }
            }
        }
    }
}

@Composable
fun HistoryItemCard(
    item: SessionHistoryItem,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val kbSize = item.fileSizeBytes / 1024.0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceDark, RoundedCornerShape(12.dp))
            .border(1.dp, SurfaceBorder, RoundedCornerShape(12.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = Icons.Default.Description, contentDescription = null, tint = AccentCyan)
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.fileName,
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "${item.dateFormatted} • ${item.durationFormatted}",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Default,
                    color = TextSecondary
                )
            }
            IconButton(onClick = onShare) {
                Icon(imageVector = Icons.Default.Share, contentDescription = "Share", tint = AccentCyan)
            }
            IconButton(onClick = onDelete) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = AccentOrange)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Bat: ${item.startBatteryPct}% → ${item.endBatteryPct}%",
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = TextSecondary
            )
            Text(
                text = String.format(Locale.US, "Temp: %.1f°C → %.1f°C", item.startTempC, item.endTempC),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = TextSecondary
            )
            Text(
                text = String.format(Locale.US, "%.1f KB", kbSize),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = TextSecondary
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Modules: ${item.modulesSummary}",
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = AccentCyan
        )
    }
}
