package com.example.ui.pbl

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.ActivitySubmission
import com.example.domain.model.MicroclimateDataPoint
import com.example.domain.model.MicroclimateDataset
import com.example.domain.model.PBLPhaseStatus
import com.example.ui.common.PrimaryButton
import com.example.ui.common.SecondaryButton

@Composable
fun PblPhase3InvestigationSection(
    phaseStatus: PBLPhaseStatus,
    activeDataset: MicroclimateDataset,
    existingSubmission: ActivitySubmission?,
    isBusy: Boolean,
    isTeacherPreview: Boolean,
    onSaveOrSubmit: (
        canopyTrend: String,
        densityTrend: String,
        humidityTrend: String,
        causalPhysiology: String,
        evidenceValidity: String,
        submit: Boolean
    ) -> Unit
) {
    val saved = existingSubmission?.structuredResponses.orEmpty()
    var canopyTrend by remember(existingSubmission?.id, existingSubmission?.submittedAtMillis) {
        mutableStateOf(saved["canopyTrendAnalysis"].orEmpty())
    }
    var densityTrend by remember(existingSubmission?.id, existingSubmission?.submittedAtMillis) {
        mutableStateOf(saved["densityTrendAnalysis"].orEmpty())
    }
    var humidityTrend by remember(existingSubmission?.id, existingSubmission?.submittedAtMillis) {
        mutableStateOf(saved["humidityTrendAnalysis"].orEmpty())
    }
    var causalPhysiology by remember(existingSubmission?.id, existingSubmission?.submittedAtMillis) {
        mutableStateOf(saved["causalPhysiologyAnalysis"].orEmpty())
    }
    var evidenceValidity by remember(existingSubmission?.id, existingSubmission?.submittedAtMillis) {
        mutableStateOf(saved["evidenceValidityEvaluation"].orEmpty())
    }
    var selectedRowIndex by remember(activeDataset.id) { mutableIntStateOf(0) }

    val isEditable = !isTeacherPreview &&
        phaseStatus != PBLPhaseStatus.LOCKED &&
        phaseStatus != PBLPhaseStatus.APPROVED

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RevisionFeedbackCard(phaseStatus = phaseStatus, feedback = existingSubmission?.teacherFeedback)

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("phase3_dataset_card"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Analytics,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = activeDataset.title,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Surface(
                        color = if (activeDataset.isValidatedByTeacher) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (activeDataset.isValidatedByTeacher) {
                                    Icons.Default.CheckCircle
                                } else {
                                    Icons.Default.WarningAmber
                                },
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = if (activeDataset.isValidatedByTeacher) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                }
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (activeDataset.isValidatedByTeacher) "Aktif Tervalidasi" else "Menunggu Validasi Guru",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (activeDataset.isValidatedByTeacher) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Sumber: ${activeDataset.sourceSection} • ${activeDataset.sourcePage}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = activeDataset.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(12.dp))
                InteractiveMicroclimateTable(
                    rows = activeDataset.rows,
                    selectedIndex = selectedRowIndex,
                    onSelectRow = { selectedRowIndex = it }
                )

                val selectedRow = activeDataset.rows.getOrNull(selectedRowIndex)
                if (selectedRow != null) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Catatan ${selectedRow.yearLabel}: ${selectedRow.note}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (activeDataset.rows.any { it.canopyCoverHa != null }) {
                    Spacer(Modifier.height(12.dp))
                    MicroclimateTrendChart(rows = activeDataset.rows)
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Analisis Data Kuantitatif & Validitas Bukti Ilmiah",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = canopyTrend,
                    onValueChange = { canopyTrend = it },
                    enabled = isEditable,
                    label = { Text("1. Interpretasi Tren Tutupan Kanopi (ha)") },
                    placeholder = { Text("Hitung selisih dan jelaskan tren perubahan tutupan kanopi tahun 2019–2023...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase3_canopy_trend_input"),
                    minLines = 2
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = densityTrend,
                    onValueChange = { densityTrend = it },
                    enabled = isEditable,
                    label = { Text("2. Interpretasi Kepadatan Parijoto Liar (rumpun/ha)") },
                    placeholder = { Text("Jelaskan laju penurunan populasi Parijoto liar seiring menyusutnya kanopi...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase3_density_trend_input"),
                    minLines = 2
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = humidityTrend,
                    onValueChange = { humidityTrend = it },
                    enabled = isEditable,
                    label = { Text("3. Interpretasi Tren Kelembapan Udara (%)") },
                    placeholder = { Text("Jelaskan keterkaitan hilangnya kanopi dengan penurunan kelembapan udara mikroklimat...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase3_humidity_trend_input"),
                    minLines = 2
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = causalPhysiology,
                    onValueChange = { causalPhysiology = it },
                    enabled = isEditable,
                    label = { Text("4. Hubungan Sebab-Akibat: Fotoinhibisi & Cekaman Defisit Air") },
                    placeholder = { Text("Uraikan dampak cahaya berlebih (fotoinhibisi), transpirasi berlebih, penurunan turgor, plasmolisis & desikasi pada Parijoto...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase3_causal_physiology_input"),
                    minLines = 3
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = evidenceValidity,
                    onValueChange = { evidenceValidity = it },
                    enabled = isEditable,
                    label = { Text("5. Evaluasi Kekuatan & Validitas Bukti Ilmiah") },
                    placeholder = { Text("Nilai kekuatan bukti data kuantitatif dibandingkan klaim empiris/tradisi tanpa kontrol variabel...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase3_evidence_validity_input"),
                    minLines = 2
                )

                if (!isTeacherPreview) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SecondaryButton(
                            text = "Simpan Draf",
                            enabled = isEditable && !isBusy,
                            onClick = {
                                onSaveOrSubmit(
                                    canopyTrend,
                                    densityTrend,
                                    humidityTrend,
                                    causalPhysiology,
                                    evidenceValidity,
                                    false
                                )
                            },
                            leadingIcon = Icons.Default.Save,
                            modifier = Modifier.weight(1f),
                            testTag = "phase3_save_draft_button"
                        )
                        PrimaryButton(
                            text = "Kirim Fase 3",
                            enabled = isEditable && !isBusy &&
                                canopyTrend.isNotBlank() &&
                                densityTrend.isNotBlank() &&
                                humidityTrend.isNotBlank() &&
                                causalPhysiology.isNotBlank() &&
                                evidenceValidity.isNotBlank(),
                            loading = isBusy,
                            onClick = {
                                onSaveOrSubmit(
                                    canopyTrend,
                                    densityTrend,
                                    humidityTrend,
                                    causalPhysiology,
                                    evidenceValidity,
                                    true
                                )
                            },
                            leadingIcon = Icons.AutoMirrored.Filled.Send,
                            modifier = Modifier.weight(1f),
                            testTag = "phase3_submit_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveMicroclimateTable(
    rows: List<MicroclimateDataPoint>,
    selectedIndex: Int,
    onSelectRow: (Int) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Tahun", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("Kanopi (ha)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                Text("Kepadatan (/ha)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1.1f))
                Text("Kelembapan (%)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1.1f))
            }
            HorizontalDivider()
            rows.forEachIndexed { index, row ->
                val isSelected = index == selectedIndex
                Surface(
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectRow(index) }
                        .testTag("phase3_table_row_$index")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = row.yearLabel,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = row.canopyCoverHa?.toInt()?.toString() ?: "Menunggu",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = row.wildParijotoDensityPerHa?.toInt()?.toString() ?: "Menunggu",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1.1f)
                        )
                        Text(
                            text = row.airHumidityPercent?.let { "${it.toInt()}%" } ?: "Menunggu",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1.1f)
                        )
                    }
                }
                if (index < rows.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@Composable
private fun MicroclimateTrendChart(rows: List<MicroclimateDataPoint>) {
    val canopyColor = MaterialTheme.colorScheme.primary
    val densityColor = MaterialTheme.colorScheme.tertiary
    val humidityColor = MaterialTheme.colorScheme.secondary

    val maxCanopy = (rows.mapNotNull { it.canopyCoverHa }.maxOrNull() ?: 500.0).coerceAtLeast(1.0)
    val maxDensity = (rows.mapNotNull { it.wildParijotoDensityPerHa }.maxOrNull() ?: 150.0).coerceAtLeast(1.0)

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Grafik Tren Penurunan Mikroklimat & Kepadatan Parijoto",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            val groupCount = rows.size.coerceAtLeast(1)
            val groupWidth = size.width / groupCount
            val barWidth = (groupWidth / 5f).coerceAtMost(24.dp.toPx())
            val maxBarHeight = size.height - 12.dp.toPx()

            rows.forEachIndexed { idx, point ->
                val centerX = groupWidth * idx + groupWidth / 2f
                val canopyRatio = ((point.canopyCoverHa ?: 0.0) / maxCanopy).toFloat().coerceIn(0f, 1f)
                val densityRatio = ((point.wildParijotoDensityPerHa ?: 0.0) / maxDensity).toFloat().coerceIn(0f, 1f)
                val humidityRatio = ((point.airHumidityPercent ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f)

                val ratios = listOf(
                    canopyRatio to canopyColor,
                    densityRatio to densityColor,
                    humidityRatio to humidityColor
                )
                ratios.forEachIndexed { bIdx, (ratio, color) ->
                    val barH = maxBarHeight * ratio
                    val x = centerX + (bIdx - 1.5f) * (barWidth + 4.dp.toPx())
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, size.height - barH),
                        size = Size(barWidth, barH.coerceAtLeast(4f)),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            rows.forEach { point ->
                Text(
                    text = point.yearLabel,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LegendDot(color = canopyColor, label = "Kanopi")
            LegendDot(color = densityColor, label = "Kepadatan")
            LegendDot(color = humidityColor, label = "Kelembapan")
        }
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            color = color,
            shape = RoundedCornerShape(50),
            modifier = Modifier.size(10.dp)
        ) {}
        Spacer(Modifier.width(4.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall)
    }
}
