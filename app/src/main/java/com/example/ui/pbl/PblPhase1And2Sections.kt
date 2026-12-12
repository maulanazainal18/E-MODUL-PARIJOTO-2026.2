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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.domain.model.PBLPhase
import com.example.domain.model.PBLPhaseStatus
import com.example.domain.model.PBLPhaseType
import com.example.domain.model.StudyGroup
import com.example.ui.common.PrimaryButton
import com.example.ui.common.SecondaryButton
import kotlinx.coroutines.delay

@Composable
fun OpenRelatedMaterialCard(
    phaseType: PBLPhaseType,
    onOpenRelatedMaterial: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val (chapterId, chapterLabel) = when (phaseType) {
        PBLPhaseType.ORIENTATION -> "bab_10_kp1" to "Kegiatan Pembelajaran 1: Etnosains Parijoto"
        PBLPhaseType.ORGANIZATION -> "bab_07_petunjuk" to "Petunjuk Penggunaan & Rencana Penyelidikan"
        PBLPhaseType.INVESTIGATION -> "bab_11_kp2" to "Kegiatan Pembelajaran 2: Konservasi & Ekofisiologi"
        PBLPhaseType.PRESENTATION -> "bab_09_peta_konsep" to "Peta Konsep & Sintesis Fitokimia-Konservasi"
        PBLPhaseType.EVALUATION -> "bab_12_rangkuman" to "Rangkuman & Refleksi Pelestarian Muria"
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Akses Materi Terkait Selalu Terbuka",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Referensi dianjurkan: $chapterLabel. Materi pembelajaran tidak pernah dikunci.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(Modifier.height(10.dp))
            SecondaryButton(
                text = "Buka Materi Terkait",
                onClick = { onOpenRelatedMaterial(chapterId) },
                leadingIcon = Icons.AutoMirrored.Filled.MenuBook,
                modifier = Modifier.fillMaxWidth(),
                testTag = "open_related_material_${phaseType.phaseNumber}"
            )
        }
    }
}

@Composable
fun LockedPhaseNoticeCard(
    phase: PBLPhase,
    prerequisiteLabel: String,
    onOpenRelatedMaterial: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("locked_phase_card_${phase.order}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Fase terkunci",
                    tint = MaterialTheme.colorScheme.secondary
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Fase ${phase.order} (${phase.phaseType.shortTitle}) Belum Terbuka",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Aturan kelas saat ini: $prerequisiteLabel. Selesaikan fase ${phase.order - 1} terlebih dahulu untuk membuka formulir pengerjaan fase ini.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            OpenRelatedMaterialCard(
                phaseType = phase.phaseType,
                onOpenRelatedMaterial = onOpenRelatedMaterial
            )
        }
    }
}

@Composable
fun RevisionFeedbackCard(
    phaseStatus: PBLPhaseStatus,
    feedback: String?
) {
    if (feedback.isNullOrBlank()) return
    val isRevision = phaseStatus == PBLPhaseStatus.NEEDS_REVISION
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isRevision) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.primaryContainer
            }
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.EditNote,
                    contentDescription = null,
                    tint = if (isRevision) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isRevision) "Catatan Revisi Guru" else "Umpan Balik Guru",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isRevision) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = feedback,
                style = MaterialTheme.typography.bodySmall,
                color = if (isRevision) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                }
            )
        }
    }
}

@Composable
fun PblPhase1OrientationSection(
    phaseStatus: PBLPhaseStatus,
    existingSubmission: ActivitySubmission?,
    isBusy: Boolean,
    isTeacherPreview: Boolean,
    onSaveOrSubmit: (
        problemIdentification: String,
        initialQuestions: String,
        initialHypothesis: String,
        durationSeconds: Long,
        submit: Boolean
    ) -> Unit
) {
    val savedResponses = existingSubmission?.structuredResponses.orEmpty()
    var problemIdentification by remember(existingSubmission?.id, existingSubmission?.submittedAtMillis) {
        mutableStateOf(savedResponses["problemIdentification"] ?: existingSubmission?.contentSummary.orEmpty())
    }
    var initialQuestions by remember(existingSubmission?.id, existingSubmission?.submittedAtMillis) {
        mutableStateOf(savedResponses["initialQuestions"].orEmpty())
    }
    var initialHypothesis by remember(existingSubmission?.id, existingSubmission?.submittedAtMillis) {
        mutableStateOf(savedResponses["initialHypothesis"].orEmpty())
    }
    var elapsedSeconds by remember(existingSubmission?.id) {
        mutableLongStateOf(existingSubmission?.workDurationSeconds ?: 0L)
    }

    val isEditable = !isTeacherPreview &&
        phaseStatus != PBLPhaseStatus.LOCKED &&
        phaseStatus != PBLPhaseStatus.APPROVED

    LaunchedEffect(isEditable, existingSubmission?.id) {
        while (isEditable) {
            delay(1000L)
            elapsedSeconds += 1L
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RevisionFeedbackCard(phaseStatus = phaseStatus, feedback = existingSubmission?.teacherFeedback)

        NarrativePromptCard(
            badge = "NARASI ETNOSAINS PARIJOTO",
            title = "Medinilla speciosa di Lereng Pegunungan Muria",
            body = PblCurriculumCatalog.PHASE1_ETHNOSCIENCE_NARRATIVE
        )
        NarrativePromptCard(
            badge = "FENOMENA TRADISI LOKAL",
            title = "Tradisi Mitoni & Mapati Masyarakat Muria",
            body = PblCurriculumCatalog.PHASE1_MURIA_PHENOMENON
        )
        NarrativePromptCard(
            badge = "DILEMA ILMIAH",
            title = "Pengetahuan Lokal vs Pembuktian Ilmiah",
            body = PblCurriculumCatalog.PHASE1_SCIENTIFIC_DILEMMA
        )
        NarrativePromptCard(
            badge = "PEMANTIK KONSERVASI",
            title = "Bioprospeksi, Paradoks Konservasi & Mikroklimat",
            body = "${PblCurriculumCatalog.PHASE1_CONSERVATION_TRIGGER}\n\nPertanyaan Pemantik: ${PblCurriculumCatalog.PHASE1_GUIDING_QUESTION}"
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Lembar Jawaban Awal Individu (Fase 1)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccessTime,
                                contentDescription = "Waktu pengerjaan",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = formatDurationMinutesSeconds(elapsedSeconds),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = problemIdentification,
                    onValueChange = { problemIdentification = it },
                    enabled = isEditable,
                    label = { Text("1. Identifikasi Masalah Etnosains & Konservasi") },
                    placeholder = { Text("Rumuskan masalah utama terkait tradisi Muria, bukti ilmiah, dan kelestarian Parijoto...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase1_problem_identification_input"),
                    minLines = 3
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = initialQuestions,
                    onValueChange = { initialQuestions = it },
                    enabled = isEditable,
                    label = { Text("2. Pertanyaan Awal yang Ingin Diselidiki") },
                    placeholder = { Text("Tuliskan minimal 2 pertanyaan kritis tentang kandungan bioaktif dan faktor mikroklimat...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase1_initial_questions_input"),
                    minLines = 2
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = initialHypothesis,
                    onValueChange = { initialHypothesis = it },
                    enabled = isEditable,
                    label = { Text("3. Dugaan / Hipotesis Awal") },
                    placeholder = { Text("Tuliskan hipotesis sementara hubungan penutupan kanopi, cekaman lingkungan, dan tradisi lokal...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase1_initial_hypothesis_input"),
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
                                    problemIdentification,
                                    initialQuestions,
                                    initialHypothesis,
                                    elapsedSeconds,
                                    false
                                )
                            },
                            leadingIcon = Icons.Default.Save,
                            modifier = Modifier.weight(1f),
                            testTag = "phase1_save_draft_button"
                        )
                        PrimaryButton(
                            text = "Kirim Fase 1",
                            enabled = isEditable && !isBusy &&
                                problemIdentification.isNotBlank() &&
                                initialQuestions.isNotBlank() &&
                                initialHypothesis.isNotBlank(),
                            loading = isBusy,
                            onClick = {
                                onSaveOrSubmit(
                                    problemIdentification,
                                    initialQuestions,
                                    initialHypothesis,
                                    elapsedSeconds,
                                    true
                                )
                            },
                            leadingIcon = Icons.AutoMirrored.Filled.Send,
                            modifier = Modifier.weight(1f),
                            testTag = "phase1_submit_button"
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PblPhase2OrganizationSection(
    phaseStatus: PBLPhaseStatus,
    activeGroup: StudyGroup?,
    existingSubmission: ActivitySubmission?,
    isBusy: Boolean,
    isTeacherPreview: Boolean,
    onSaveOrSubmit: (
        memberRoles: String,
        investigationQuestions: String,
        neededInformation: String,
        workPlan: String,
        readinessStatus: String,
        submit: Boolean
    ) -> Unit
) {
    val saved = existingSubmission?.structuredResponses.orEmpty()
    val roleSelections = remember(existingSubmission?.id, activeGroup?.id) {
        mutableStateMapOf<String, String>()
    }
    var memberRolesSummary by remember(existingSubmission?.id, existingSubmission?.submittedAtMillis) {
        mutableStateOf(saved["memberRoles"].orEmpty())
    }
    var investigationQuestions by remember(existingSubmission?.id, existingSubmission?.submittedAtMillis) {
        mutableStateOf(saved["investigationQuestions"].orEmpty())
    }
    var neededInformation by remember(existingSubmission?.id, existingSubmission?.submittedAtMillis) {
        mutableStateOf(saved["neededInformation"].orEmpty())
    }
    var workPlan by remember(existingSubmission?.id, existingSubmission?.submittedAtMillis) {
        mutableStateOf(saved["workPlan"].orEmpty())
    }
    var readinessLabel by remember(existingSubmission?.id, existingSubmission?.submittedAtMillis) {
        mutableStateOf(saved["groupReadinessStatus"] ?: "SIAP_DISETUJUI_GURU")
    }

    val isEditable = !isTeacherPreview &&
        phaseStatus != PBLPhaseStatus.LOCKED &&
        phaseStatus != PBLPhaseStatus.APPROVED

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RevisionFeedbackCard(phaseStatus = phaseStatus, feedback = existingSubmission?.teacherFeedback)

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = activeGroup?.name ?: "Kelompok Belajar PBL",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = "Persetujuan Guru: ${phaseStatus.labelId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                if (activeGroup != null) {
                    Text(
                        text = "Fokus Topik: ${activeGroup.topicFocus.ifBlank { "Etnosains & Konservasi Parijoto" }}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Ketua Kelompok: ${activeGroup.leaderName.ifBlank { "-" }} • Anggota: ${activeGroup.memberNames.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (activeGroup.memberNames.isNotEmpty() && isEditable) {
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Pilih Peran Cepat Anggota Kelompok:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        activeGroup.memberNames.forEach { memberName ->
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = memberName,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PblCurriculumCatalog.defaultGroupRoleOptions.forEach { roleOpt ->
                                    val selected = roleSelections[memberName] == roleOpt
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            roleSelections[memberName] = roleOpt
                                            memberRolesSummary = activeGroup.memberNames.joinToString("; ") { name ->
                                                val chosen = roleSelections[name] ?: "Belum dipilih"
                                                "$name: $chosen"
                                            }
                                        },
                                        label = { Text(roleOpt, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Anda belum dipetakan ke kelompok oleh guru, namun Anda tetap dapat menyusun pembagian peran dan rencana penyelidikan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
                    text = "Pengorganisasian Rencana Penyelidikan (Fase 2)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = memberRolesSummary,
                    onValueChange = { memberRolesSummary = it },
                    enabled = isEditable,
                    label = { Text("1. Pembagian Peran Anggota Kelompok") },
                    placeholder = { Text("Contoh: Alya - Koordinator & CER Etnosains; Bagas - Analis Data Mikroklimat...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase2_member_roles_input"),
                    minLines = 2
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = investigationQuestions,
                    onValueChange = { investigationQuestions = it },
                    enabled = isEditable,
                    label = { Text("2. Pertanyaan Penyelidikan Kelompok") },
                    placeholder = { Text("Tuliskan pertanyaan penyelidikan tentang senyawa fitokimia & tren mikroklimat Muria...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase2_questions_input"),
                    minLines = 2
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = neededInformation,
                    onValueChange = { neededInformation = it },
                    enabled = isEditable,
                    label = { Text("3. Daftar Informasi & Sumber Ilmiah yang Dibutuhkan") },
                    placeholder = { Text("Contoh: Data tutupan kanopi & kepadatan Parijoto, mekanisme fotoinhibisi, literatur kultur jaringan...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase2_needed_info_input"),
                    minLines = 2
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = workPlan,
                    onValueChange = { workPlan = it },
                    enabled = isEditable,
                    label = { Text("4. Rencana Kerja & Langkah Penyelidikan") },
                    placeholder = { Text("Susun urutan langkah kerja kelompok beserta target waktunya...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase2_work_plan_input"),
                    minLines = 2
                )

                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Status Kesiapan Kelompok:",
                    style = MaterialTheme.typography.labelMedium
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = readinessLabel == "DALAM_PERSIAPAN",
                        enabled = isEditable,
                        onClick = { readinessLabel = "DALAM_PERSIAPAN" },
                        label = { Text("Masih Persiapan") }
                    )
                    FilterChip(
                        selected = readinessLabel == "SIAP_DISETUJUI_GURU",
                        enabled = isEditable,
                        onClick = { readinessLabel = "SIAP_DISETUJUI_GURU" },
                        label = { Text("Siap Penyelidikan (Ajukan Guru)") }
                    )
                }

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
                                    memberRolesSummary,
                                    investigationQuestions,
                                    neededInformation,
                                    workPlan,
                                    readinessLabel,
                                    false
                                )
                            },
                            leadingIcon = Icons.Default.Save,
                            modifier = Modifier.weight(1f),
                            testTag = "phase2_save_draft_button"
                        )
                        PrimaryButton(
                            text = "Kirim Fase 2",
                            enabled = isEditable && !isBusy &&
                                memberRolesSummary.isNotBlank() &&
                                investigationQuestions.isNotBlank() &&
                                neededInformation.isNotBlank() &&
                                workPlan.isNotBlank(),
                            loading = isBusy,
                            onClick = {
                                onSaveOrSubmit(
                                    memberRolesSummary,
                                    investigationQuestions,
                                    neededInformation,
                                    workPlan,
                                    "SIAP_DISETUJUI_GURU",
                                    true
                                )
                            },
                            leadingIcon = Icons.AutoMirrored.Filled.Send,
                            modifier = Modifier.weight(1f),
                            testTag = "phase2_submit_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NarrativePromptCard(
    badge: String,
    title: String,
    body: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

fun formatDurationMinutesSeconds(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val min = safe / 60L
    val sec = safe % 60L
    return "%02d:%02d".format(min, sec)
}
