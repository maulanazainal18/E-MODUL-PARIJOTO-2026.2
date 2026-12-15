package com.example.ui.pbl

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.demo.PblCurriculumCatalog
import com.example.domain.model.ActivitySubmission
import com.example.domain.model.PBLPhaseStatus
import com.example.domain.model.PBLPhaseType
import com.example.domain.model.PBLProgress
import com.example.domain.model.PblClassConfig
import com.example.domain.model.PblPrerequisiteMode
import com.example.domain.model.PblStateMachine
import com.example.ui.common.EmptyState
import com.example.ui.common.PrimaryButton

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeacherPblReviewSection(
    data: PblFlowUiData,
    isBusy: Boolean,
    onSelectClass: (String) -> Unit,
    onUpdatePrerequisiteMode: (PblPrerequisiteMode) -> Unit,
    onUpdateDatasetConfig: (datasetId: String, validated: Boolean) -> Unit,
    onReviewSubmission: (ActivitySubmission, approve: Boolean, feedback: String) -> Unit,
    onReviewPhaseDirectly: (PBLProgress, PBLPhaseType, approve: Boolean, comment: String) -> Unit
) {
    var phaseFilter by remember { mutableStateOf<PBLPhaseType?>(null) }
    val expandedSubmissions = remember { mutableStateMapOf<String, Boolean>() }
    val feedbackDrafts = remember { mutableStateMapOf<String, String>() }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (data.userClasses.isEmpty()) {
            EmptyState(
                title = "Belum Ada Kelas Terdaftar",
                message = "Buat kelas Biologi di tab Kelas terlebih dahulu agar aturan PBL dan hasil kerja murid terhubung ke guru."
            )
            return
        }

        // 1. Pilih Kelas
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("Kelas yang Dipantau", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(data.userClasses, key = { it.id }) { cls ->
                        FilterChip(
                            selected = cls.id == data.selectedClass?.id,
                            onClick = { onSelectClass(cls.id) },
                            label = { Text("${cls.name} (${cls.studentCount} murid)") }
                        )
                    }
                }
            }
        }

        // 2. Pengaturan Mesin Prasyarat & Dataset Fase 3 Tervalidasi Guru
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("teacher_pbl_config_card"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Rule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Aturan Prasyarat 5 Fase PBL",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = data.classConfig.prerequisiteMode.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PblPrerequisiteMode.entries.forEach { mode ->
                        FilterChip(
                            selected = data.classConfig.prerequisiteMode == mode,
                            enabled = !isBusy,
                            onClick = { onUpdatePrerequisiteMode(mode) },
                            label = { Text(mode.labelId) },
                            modifier = Modifier.testTag("teacher_prereq_${mode.name.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Dataset,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Pemilihan Dataset Fase 3 (Terpisah per Sumber)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Spacer(Modifier.height(6.dp))
                data.availableDatasets.forEach { ds ->
                    val isSelected = data.classConfig.activePhase3DatasetId == ds.id
                    Surface(
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(ds.title, style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "${ds.sourceSection} • ${ds.sourcePage}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = ds.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            if (ds.id == PblCurriculumCatalog.DATASET_EVALUASI_TERPISAH.id) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Validasi dataset evaluasi oleh guru",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Switch(
                                        checked = data.classConfig.evaluationDatasetValidated,
                                        enabled = !isBusy,
                                        onCheckedChange = { checked ->
                                            val targetId = if (checked) {
                                                data.classConfig.activePhase3DatasetId
                                            } else {
                                                PblCurriculumCatalog.DATASET_ELKM_AKTIVITAS_2.id
                                            }
                                            onUpdateDatasetConfig(targetId, checked)
                                        },
                                        modifier = Modifier.testTag("teacher_validate_eval_dataset_switch")
                                    )
                                }
                            }
                            FilterChip(
                                selected = isSelected,
                                enabled = !isBusy &&
                                    (ds.id != PblCurriculumCatalog.DATASET_EVALUASI_TERPISAH.id ||
                                        data.classConfig.evaluationDatasetValidated),
                                onClick = {
                                    onUpdateDatasetConfig(
                                        ds.id,
                                        data.classConfig.evaluationDatasetValidated
                                    )
                                },
                                label = {
                                    Text(if (isSelected) "Aktif Dipakai Kelas ✓" else "Gunakan Dataset Ini")
                                },
                                modifier = Modifier.testTag("teacher_select_dataset_${ds.id}")
                            )
                        }
                    }
                }
            }
        }

        // 3. Rekap Progres Per Fase & Per Kelompok
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Rekap Progres Per Fase (${data.classProgressList.size} murid tercatat)", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                PblStateMachine.orderedPhases.forEach { phase ->
                    val statuses = data.classProgressList.map {
                        it.phaseStatuses[phase] ?: PBLPhaseStatus.LOCKED
                    }
                    val approvedCount = statuses.count { it == PBLPhaseStatus.APPROVED }
                    val submittedCount = statuses.count { it == PBLPhaseStatus.SUBMITTED }
                    val revisionCount = statuses.count { it == PBLPhaseStatus.NEEDS_REVISION }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Fase ${phase.phaseNumber}: ${phase.shortTitle}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Disetujui $approvedCount • Menunggu $submittedCount • Revisi $revisionCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (data.classGroups.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(10.dp))
                    Text("Progres Per Kelompok (${data.classGroups.size})", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    data.classGroups.forEach { grp ->
                        val grpProgress = data.classProgressList.filter { it.studentId in grp.memberIds }
                        val avgPct = if (grpProgress.isEmpty()) 0 else grpProgress.map { it.completionPercent }.average().toInt()
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(grp.name, style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        text = "Ketua: ${grp.leaderName.ifBlank { "-" }} • ${grp.memberIds.size} anggota",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "$avgPct%",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Filter & Daftar Pengumpulan Murid untuk Ditinjau
        Text(
            text = "Tinjau Jawaban Murid & Kelompok (${data.submissions.size})",
            style = MaterialTheme.typography.titleMedium
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = phaseFilter == null,
                    onClick = { phaseFilter = null },
                    label = { Text("Semua Fase") }
                )
            }
            items(PblStateMachine.orderedPhases) { phase ->
                FilterChip(
                    selected = phaseFilter == phase,
                    onClick = { phaseFilter = phase },
                    label = { Text("Fase ${phase.phaseNumber}") }
                )
            }
        }

        val filteredSubmissions = data.submissions
            .filter { phaseFilter == null || it.phaseType == phaseFilter }
            .sortedByDescending { it.submittedAtMillis }

        if (filteredSubmissions.isEmpty()) {
            EmptyState(
                title = "Belum Ada Pengumpulan pada Filter Ini",
                message = "Jawaban draf atau kiriman murid pada fase terkait akan muncul di sini secara real-time."
            )
        } else {
            filteredSubmissions.forEach { sub ->
                val studentProgress = data.classProgressList.firstOrNull { it.studentId == sub.studentId }
                val studentLabel = studentProgress?.studentName?.ifBlank { sub.studentId }
                    ?: data.classMembers.firstOrNull { it.userId == sub.studentId }?.displayName
                    ?: sub.studentId
                val isExpanded = expandedSubmissions[sub.id] ?: false
                val draftComment = feedbackDrafts[sub.id] ?: sub.teacherFeedback.orEmpty()

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("teacher_submission_card_${sub.id}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$studentLabel • Fase ${sub.phaseType.phaseNumber}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = sub.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Status: ${sub.status.labelId}" +
                                        if (sub.workDurationSeconds > 0L) " • Durasi ${formatDurationMinutesSeconds(sub.workDurationSeconds)}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            IconButton(
                                onClick = { expandedSubmissions[sub.id] = !isExpanded },
                                modifier = Modifier.testTag("toggle_expand_sub_${sub.id}")
                            ) {
                                Icon(
                                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (isExpanded) "Tutup detail" else "Lihat detail"
                                )
                            }
                        }

                        if (isExpanded) {
                            Spacer(Modifier.height(8.dp))
                            HorizontalDivider()
                            Spacer(Modifier.height(8.dp))

                            if (!sub.datasetSourceSection.isNullOrBlank()) {
                                Text(
                                    text = "Dataset: ${sub.datasetSourceSection} (${sub.datasetSourcePage.orEmpty()})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                Spacer(Modifier.height(6.dp))
                            }

                            Text(
                                text = "Ringkasan: ${sub.contentSummary}",
                                style = MaterialTheme.typography.bodySmall
                            )

                            sub.structuredResponses.forEach { (key, value) ->
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${formatStructuredKeyLabel(key)}: $value",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (!sub.claimText.isNullOrBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text("Claim: ${sub.claimText}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            }
                            if (!sub.evidenceText.isNullOrBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text("Evidence: ${sub.evidenceText}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (!sub.reasoningText.isNullOrBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text("Reasoning: ${sub.reasoningText}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (!sub.presentationLink.isNullOrBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text("Tautan Presentasi: ${sub.presentationLink}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            if (!sub.evidenceStoragePath.isNullOrBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text("Lampiran Storage: ${sub.evidenceStoragePath}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }

                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = draftComment,
                                onValueChange = { feedbackDrafts[sub.id] = it },
                                label = { Text("Komentar / Masukan Guru") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("teacher_feedback_input_${sub.id}"),
                                minLines = 2
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onReviewSubmission(
                                            sub,
                                            false,
                                            draftComment.ifBlank { "Mohon lengkapi bagian yang masih kurang sesuai masukan guru." }
                                        )
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("teacher_return_revision_${sub.id}")
                                ) {
                                    Icon(Icons.Default.Replay, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Revisi")
                                }
                                PrimaryButton(
                                    text = "Setujui Fase",
                                    enabled = !isBusy,
                                    loading = isBusy,
                                    onClick = {
                                        onReviewSubmission(
                                            sub,
                                            true,
                                            draftComment.ifBlank { "Disetujui guru. Silakan lanjut ke fase berikutnya." }
                                        )
                                    },
                                    leadingIcon = Icons.Default.CheckCircle,
                                    modifier = Modifier.weight(1f),
                                    testTag = "teacher_approve_${sub.id}"
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Persetujuan Cepat Per Murid (untuk murid yang sedang berjalan / Fase 2 kesiapan)
        if (data.classProgressList.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Status Individual Murid (${data.classProgressList.size})",
                style = MaterialTheme.typography.titleMedium
            )
            data.classProgressList.forEach { prog ->
                val currentStatus = prog.phaseStatuses[prog.currentPhase] ?: PBLPhaseStatus.AVAILABLE
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = prog.studentName.ifBlank { prog.studentId },
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Kelompok: ${prog.groupName ?: "Belum ditetapkan"} • Progres ${prog.completionPercent}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Fase aktif: ${prog.currentPhase.phaseNumber}. ${prog.currentPhase.shortTitle} (${currentStatus.labelId})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            OutlinedButton(
                                enabled = !isBusy,
                                onClick = {
                                    onReviewPhaseDirectly(
                                        prog,
                                        prog.currentPhase,
                                        true,
                                        "Fase ${prog.currentPhase.phaseNumber} disetujui langsung oleh guru."
                                    )
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Setujui Fase ${prog.currentPhase.phaseNumber}")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatStructuredKeyLabel(key: String): String = when (key) {
    "problemIdentification" -> "Identifikasi Masalah"
    "initialQuestions" -> "Pertanyaan Awal"
    "initialHypothesis" -> "Hipotesis Awal"
    "memberRoles" -> "Pembagian Peran"
    "investigationQuestions" -> "Pertanyaan Penyelidikan"
    "neededInformation" -> "Informasi Dibutuhkan"
    "workPlan" -> "Rencana Kerja"
    "groupReadinessStatus" -> "Status Kesiapan"
    "canopyTrendAnalysis" -> "Tren Kanopi"
    "densityTrendAnalysis" -> "Tren Kepadatan"
    "humidityTrendAnalysis" -> "Tren Kelembapan"
    "causalPhysiologyAnalysis" -> "Sebab-Akibat Fotoinhibisi & Defisit Air"
    "evidenceValidityEvaluation" -> "Evaluasi Validitas Bukti"
    "collaborationNotes" -> "Catatan Kolaborasi"
    "synthesisSummary" -> "Sintesis Kelompok"
    "insightReflection" -> "Wawasan Paling Membuka Pandangan"
    "concreteStepReflection" -> "Langkah Konkret Konservasi"
    "realActionCommitment" -> "Komitmen Aksi Nyata"
    else -> key
}
