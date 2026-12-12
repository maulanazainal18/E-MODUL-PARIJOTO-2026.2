package com.example.ui.module

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.demo.DemoParijotoData
import com.example.ui.common.DemoDataBadge
import com.example.ui.common.PrimaryButton

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractiveMaterialScreen(
    initialUnitId: String,
    onContinueToPbl: () -> Unit,
    modifier: Modifier = Modifier
) {
    val units = DemoParijotoData.demoModule.learningUnits
    var selectedUnitId by remember(initialUnitId) {
        mutableStateOf(
            units.firstOrNull { it.id == initialUnitId }?.id ?: units.first().id
        )
    }
    val activeUnit = units.first { it.id == selectedUnitId }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Materi Digital Interaktif",
                    style = MaterialTheme.typography.headlineSmall
                )
                DemoDataBadge(label = "PLACEHOLDER TAHAP 1")
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                units.forEach { unit ->
                    FilterChip(
                        selected = unit.id == activeUnit.id,
                        onClick = { selectedUnitId = unit.id },
                        label = { Text("KP ${unit.activityNumber}") }
                    )
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = MaterialTheme.shapes.large
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = activeUnit.title,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = activeUnit.summary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        item {
            Text(
                text = "Peta Topik Pembelajaran",
                style = MaterialTheme.typography.titleMedium
            )
        }

        items(activeUnit.keyTopics) { topic ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = topic,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Slot konten interaktif (diagram, simulasi mikroklimat, dan teks berizin) akan dimuat setelah izin tertulis penulis dilengkapi pada Tahap 2.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Text(
                text = "Konsep Kunci Biologi & Etnosains",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                activeUnit.keyTerms.forEach { term ->
                    AssistChip(onClick = {}, label = { Text(term) })
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            PrimaryButton(
                text = "Masuk ke Alur 5 Fase PBL",
                onClick = onContinueToPbl,
                modifier = Modifier.fillMaxWidth(),
                testTag = "interactive_to_pbl_button"
            )
        }
    }
}
