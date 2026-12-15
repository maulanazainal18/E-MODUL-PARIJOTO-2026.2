package com.example.ui.assessment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.model.AttitudeScale
import com.example.domain.model.GradeWeightConfig
import com.example.ui.common.PrimaryButton
import com.example.ui.common.SecondaryButton

@Composable
fun TeacherRecapAndWeightSection(
    weightConfig: GradeWeightConfig?,
    recapRows: List<StudentRecapRow>,
    isBusy: Boolean,
    onSaveWeightConfig: (knowledge: Int, skill: Int, project: Int, attitude: Int) -> Unit,
    onSaveStudentRecapNote: (recap: StudentRecapRow, teacherNote: String) -> Unit,
    onExportCsvReport: () -> Unit = {}
) {
    var knowledgeWeight by remember(weightConfig?.updatedAtMillis) {
        mutableStateOf(if (weightConfig?.isConfigured == true) weightConfig.knowledgeWeightPercent.toString() else "")
    }
    var skillWeight by remember(weightConfig?.updatedAtMillis) {
        mutableStateOf(if (weightConfig?.isConfigured == true) weightConfig.skillWeightPercent.toString() else "")
    }
    var projectWeight by remember(weightConfig?.updatedAtMillis) {
        mutableStateOf(if (weightConfig?.isConfigured == true) weightConfig.projectWeightPercent.toString() else "")
    }
    var attitudeWeight by remember(weightConfig?.updatedAtMillis) {
        mutableStateOf(if (weightConfig?.isConfigured == true) weightConfig.attitudeWeightPercent.toString() else "")
    }

    val kVal = knowledgeWeight.toIntOrNull() ?: 0
    val sVal = skillWeight.toIntOrNull() ?: 0
    val pVal = projectWeight.toIntOrNull() ?: 0
    val aVal = attitudeWeight.toIntOrNull() ?: 0
    val totalPercent = kVal + sVal + pVal + aVal

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Tune, contentDescription = "Konfigurasi Bobot", tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Konfigurasi Bobot Nilai Akhir",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Surface(
                        color = if (weightConfig?.isValidConfiguration() == true) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer
                        },
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = if (weightConfig?.isValidConfiguration() == true) "Ditetapkan (100%)" else "Belum Ditentukan",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = "Dokumen sumber tidak menetapkan bobot baku nilai akhir. Tetapkan persentase tiap komponen (total wajib 100%) atau biarkan berstatus belum ditentukan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = knowledgeWeight,
                        onValueChange = { v -> knowledgeWeight = v.filter { it.isDigit() }.take(3) },
                        label = { Text("Pengetahuan %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("weight_knowledge_input")
                    )
                    OutlinedTextField(
                        value = skillWeight,
                        onValueChange = { v -> skillWeight = v.filter { it.isDigit() }.take(3) },
                        label = { Text("Keterampilan %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("weight_skill_input")
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = projectWeight,
                        onValueChange = { v -> projectWeight = v.filter { it.isDigit() }.take(3) },
                        label = { Text("Kampanye %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("weight_project_input")
                    )
                    OutlinedTextField(
                        value = attitudeWeight,
                        onValueChange = { v -> attitudeWeight = v.filter { it.isDigit() }.take(3) },
                        label = { Text("Sikap %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("weight_attitude_input")
                    )
                }

                Text(
                    text = "Total Bobot Saat Ini: $totalPercent% ${if (totalPercent == 100) "(Valid)" else "(Harus 100%)"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (totalPercent == 100) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )

                PrimaryButton(
                    text = "Simpan Bobot Nilai Akhir",
                    leadingIcon = Icons.Default.Save,
                    enabled = !isBusy && totalPercent == 100,
                    onClick = { onSaveWeightConfig(kVal, sVal, pVal, aVal) },
                    modifier = Modifier.fillMaxWidth().testTag("save_weight_config_button")
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Assessment, contentDescription = "Rekap Kelas", tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Rekap Pembelajaran & Penilaian Murid (${recapRows.size})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        SecondaryButton(
            text = "Ekspor Laporan Kelas (CSV)",
            leadingIcon = Icons.Default.Download,
            enabled = !isBusy,
            onClick = onExportCsvReport,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("export_class_report_button")
        )

        if (recapRows.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Text(
                    text = "Belum ada data murid pada kelas yang dipilih.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            recapRows.forEach { row ->
                var noteInput by remember(row.studentId) { mutableStateOf("") }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = row.studentName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Pengetahuan • Pre: ${row.preTestScore ?: "-"} | Lat 1: ${row.activity1Score ?: "-"} | Lat 2: ${row.activity2Score ?: "-"} | Post: ${row.postTestScore ?: "-"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Nilai Keterampilan: ${
                                row.skillAssessment?.let {
                                    "${it.averageScore} (Skor ${it.totalRawScore}/12)" +
                                        if (it.published) " [Terpublikasi]" else " [Draf]"
                                } ?: "Belum dinilai"
                            }",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Observasi Sikap: ${
                                row.attitudeObservation?.let {
                                    "Kolaborasi ${it.collaborationScore}/4 (${AttitudeScale.fromScore(it.collaborationScore).labelId}), " +
                                        "Akhlak Alam ${it.natureEthicsFaithScore}/4 (${AttitudeScale.fromScore(it.natureEthicsFaithScore).labelId}) " +
                                        if (it.published) "[Terpublikasi]" else "[Draf Tersembunyi]"
                                } ?: "Belum diobservasi"
                            }",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Status CER: ${row.cerStatusLabel}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Status Kampanye Digital: ${
                                row.digitalProject?.let { proj ->
                                    "${proj.status.labelId} — ${proj.title.ifBlank { "Tanpa Judul" }}" +
                                        if (proj.score != null) " (Skor: ${proj.score})" else ""
                                } ?: "Belum dikerjakan"
                            }",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Refleksi Murid: ${
                                row.reflection?.let { ref ->
                                    "Tersimpan — \"${ref.personalReflection.take(80)}\" | Komitmen: \"${ref.realActionCommitment.take(80)}\""
                                } ?: "Belum mengisi refleksi"
                            }",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (row.revisionHistorySummary.isNotEmpty()) {
                            Text(
                                text = "Riwayat Revisi (${row.revisionHistorySummary.size}):",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            row.revisionHistorySummary.take(5).forEach { entry ->
                                Text(
                                    text = "  • $entry",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Text(
                                text = "Riwayat Revisi: Tidak ada revisi",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Nilai Akhir: ${row.finalGradeStatusLabel}",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(8.dp)
                            )
                        }

                        Spacer(Modifier.height(2.dp))
                        OutlinedTextField(
                            value = noteInput,
                            onValueChange = { noteInput = it },
                            label = { Text("Catatan Rekap Guru (opsional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("recap_note_input_${row.studentId}")
                        )
                        PrimaryButton(
                            text = "Simpan Rekap Murid",
                            leadingIcon = Icons.Default.Save,
                            enabled = !isBusy,
                            onClick = { onSaveStudentRecapNote(row, noteInput) },
                            modifier = Modifier.fillMaxWidth().testTag("save_recap_button_${row.studentId}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TeacherReflectionsListCard(
    reflections: List<com.example.domain.model.StudentReflection>,
    classMembers: List<com.example.domain.model.ClassMember>
) {
    val nameById = remember(classMembers) {
        classMembers.associate { it.userId to it.displayName.ifBlank { it.email } }
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Refleksi Individu & Komitmen Konservasi Murid (${reflections.size})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            if (reflections.isEmpty()) {
                Text(
                    text = "Belum ada murid yang mengirim refleksi individu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                reflections.forEach { ref ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = nameById[ref.studentId] ?: ref.studentId,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (ref.synthesisSummary.isNotBlank()) {
                            Text("Sintesis: ${ref.synthesisSummary}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("Pemahaman Baru: ${ref.personalReflection}", style = MaterialTheme.typography.bodySmall)
                        Text("Komitmen Nyata: ${ref.realActionCommitment}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
