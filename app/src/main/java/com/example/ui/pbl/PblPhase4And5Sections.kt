package com.example.ui.pbl

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.ActivitySubmission
import com.example.domain.model.PBLPhaseStatus
import com.example.domain.model.StudyGroup
import com.example.ui.common.PrimaryButton
import com.example.ui.common.SecondaryButton

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PblPhase4PresentationSection(
    phaseStatus: PBLPhaseStatus,
    activeGroup: StudyGroup?,
    cer1Submission: ActivitySubmission?,
    cer2Submission: ActivitySubmission?,
    uploadedPaths: Map<String, String>,
    isBusy: Boolean,
    isTeacherPreview: Boolean,
    onUploadAttachment: (activityId: String, bytes: ByteArray, fileName: String, contentType: String) -> Unit,
    onUploadRejected: (reason: String) -> Unit = {},
    onSaveOrSubmitDualCer: (
        cer1Claim: String,
        cer1Evidence: String,
        cer1Reasoning: String,
        cer1EvidencePath: String?,
        cer2Claim: String,
        cer2Evidence: String,
        cer2Reasoning: String,
        cer2EvidencePath: String?,
        presentationLink: String,
        collaborationNotes: String,
        submit: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    var activeCerTab by remember { mutableIntStateOf(0) }

    var cer1Claim by remember(cer1Submission?.id, cer1Submission?.submittedAtMillis) {
        mutableStateOf(cer1Submission?.claimText.orEmpty())
    }
    var cer1Evidence by remember(cer1Submission?.id, cer1Submission?.submittedAtMillis) {
        mutableStateOf(cer1Submission?.evidenceText.orEmpty())
    }
    var cer1Reasoning by remember(cer1Submission?.id, cer1Submission?.submittedAtMillis) {
        mutableStateOf(cer1Submission?.reasoningText.orEmpty())
    }
    var cer2Claim by remember(cer2Submission?.id, cer2Submission?.submittedAtMillis) {
        mutableStateOf(cer2Submission?.claimText.orEmpty())
    }
    var cer2Evidence by remember(cer2Submission?.id, cer2Submission?.submittedAtMillis) {
        mutableStateOf(cer2Submission?.evidenceText.orEmpty())
    }
    var cer2Reasoning by remember(cer2Submission?.id, cer2Submission?.submittedAtMillis) {
        mutableStateOf(cer2Submission?.reasoningText.orEmpty())
    }
    var presentationLink by remember(
        cer1Submission?.id,
        cer2Submission?.id,
        cer1Submission?.submittedAtMillis,
        cer2Submission?.submittedAtMillis
    ) {
        mutableStateOf(
            cer2Submission?.presentationLink ?: cer1Submission?.presentationLink.orEmpty()
        )
    }
    var collaborationNotes by remember(
        cer1Submission?.id,
        cer2Submission?.id,
        cer1Submission?.submittedAtMillis,
        cer2Submission?.submittedAtMillis
    ) {
        mutableStateOf(
            cer1Submission?.structuredResponses?.get("collaborationNotes")
                ?: cer2Submission?.structuredResponses?.get("collaborationNotes")
                ?: ""
        )
    }

    val cer1EvidencePath = uploadedPaths["act_4_cer_etnosains"] ?: cer1Submission?.evidenceStoragePath
    val cer2EvidencePath = uploadedPaths["act_4_cer_konservasi"] ?: cer2Submission?.evidenceStoragePath

    val activeActivityId = if (activeCerTab == 0) "act_4_cer_etnosains" else "act_4_cer_konservasi"
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val bytes = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            if (bytes == null || bytes.isEmpty()) {
                onUploadRejected("Berkas gambar tidak dapat dibaca atau berukuran kosong.")
                return@rememberLauncherForActivityResult
            }
            if (bytes.size > 5 * 1024 * 1024) {
                onUploadRejected("Ukuran gambar lampiran melebihi batas 5 MB. Kompres gambar lalu unggah ulang.")
                return@rememberLauncherForActivityResult
            }
            val mime = (context.contentResolver.getType(uri) ?: "image/jpeg").lowercase()
            if (!mime.startsWith("image/")) {
                onUploadRejected("Format berkas tidak didukung. Pilih gambar JPG, PNG, atau WebP.")
                return@rememberLauncherForActivityResult
            }
            val ext = when {
                mime.contains("png") -> "png"
                mime.contains("webp") -> "webp"
                else -> "jpg"
            }
            onUploadAttachment(
                activeActivityId,
                bytes,
                "${activeActivityId}.$ext",
                mime
            )
        }
    }

    val isEditable = !isTeacherPreview &&
        phaseStatus != PBLPhaseStatus.LOCKED &&
        phaseStatus != PBLPhaseStatus.APPROVED

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RevisionFeedbackCard(
            phaseStatus = phaseStatus,
            feedback = cer1Submission?.teacherFeedback ?: cer2Submission?.teacherFeedback
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Groups,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Kolaborasi Karya & Presentasi CER (${activeGroup?.name ?: "Individu/Kelompok"})",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Susun dua lembar argumentasi Claim–Evidence–Reasoning (CER) yang terpisah: " +
                        "CER 1 memvalidasi pengetahuan lokal secara objektif tanpa klaim medis berlebihan, " +
                        "sedangkan CER 2 merumuskan solusi ekologi & konservasi in-situ/ex-situ.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = activeCerTab == 0,
                onClick = { activeCerTab = 0 },
                label = {
                    val done = cer1Claim.isNotBlank() && cer1Evidence.isNotBlank() && cer1Reasoning.isNotBlank()
                    Text(if (done) "CER 1: Validasi Etnosains ✓" else "CER 1: Validasi Etnosains")
                },
                modifier = Modifier.testTag("phase4_tab_cer1")
            )
            FilterChip(
                selected = activeCerTab == 1,
                onClick = { activeCerTab = 1 },
                label = {
                    val done = cer2Claim.isNotBlank() && cer2Evidence.isNotBlank() && cer2Reasoning.isNotBlank()
                    Text(if (done) "CER 2: Solusi Konservasi ✓" else "CER 2: Solusi Konservasi")
                },
                modifier = Modifier.testTag("phase4_tab_cer2")
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                if (activeCerTab == 0) {
                    Text(
                        text = "Lembar CER 1 — Validasi Etnosains Parijoto",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Bandingkan tradisi mitoni/mapati masyarakat Muria dengan data senyawa bioaktif (β-sitosterol, flavonoid, saponin, tanin) secara ilmiah dan proporsional.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = cer1Claim,
                        onValueChange = { cer1Claim = it },
                        enabled = isEditable,
                        label = { Text("Claim CER 1 (Pernyataan Ilmiah Validasi Etnosains)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("phase4_cer1_claim_input"),
                        minLines = 2
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = cer1Evidence,
                        onValueChange = { cer1Evidence = it },
                        enabled = isEditable,
                        label = { Text("Evidence CER 1 (Bukti Fitokimia & Fakta Budaya Muria)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("phase4_cer1_evidence_input"),
                        minLines = 2
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = cer1Reasoning,
                        onValueChange = { cer1Reasoning = it },
                        enabled = isEditable,
                        label = { Text("Reasoning CER 1 (Penalaran Ilmiah & Batasan Klaim)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("phase4_cer1_reasoning_input"),
                        minLines = 3
                    )
                } else {
                    Text(
                        text = "Lembar CER 2 — Solusi Ekologi & Konservasi Parijoto",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Gunakan hasil analisis mikroklimat (kanopi, kelembapan, fotoinhibisi, defisit air), konservasi in-situ/ex-situ (kultur jaringan/totipotensi), Indikasi Geografis, dan ornitokori.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = cer2Claim,
                        onValueChange = { cer2Claim = it },
                        enabled = isEditable,
                        label = { Text("Claim CER 2 (Rekomendasi Solusi Konservasi)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("phase4_cer2_claim_input"),
                        minLines = 2
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = cer2Evidence,
                        onValueChange = { cer2Evidence = it },
                        enabled = isEditable,
                        label = { Text("Evidence CER 2 (Bukti Data Kanopi & Ekofisiologi)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("phase4_cer2_evidence_input"),
                        minLines = 2
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = cer2Reasoning,
                        onValueChange = { cer2Reasoning = it },
                        enabled = isEditable,
                        label = { Text("Reasoning CER 2 (Mekanisme Biologi & Dampak Pelestarian)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("phase4_cer2_reasoning_input"),
                        minLines = 3
                    )
                }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = collaborationNotes,
                    onValueChange = { collaborationNotes = it },
                    enabled = isEditable,
                    label = { Text("Catatan Kolaborasi Kelompok") },
                    placeholder = { Text("Ringkas kontribusi diskusi anggota saat menyusun CER & karya...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase4_collaboration_notes_input"),
                    minLines = 2
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = presentationLink,
                    onValueChange = { presentationLink = it },
                    enabled = isEditable,
                    label = { Text("Tautan Presentasi / Poster Kampanye Digital (Opsional)") },
                    placeholder = { Text("https://... (tautan Canva, Google Slides, atau Drive)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase4_presentation_link_input")
                )

                Spacer(Modifier.height(10.dp))
                val activePath = if (activeCerTab == 0) cer1EvidencePath else cer2EvidencePath
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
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
                                    imageVector = if (activePath.isNullOrBlank()) Icons.Default.AttachFile else Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (activePath.isNullOrBlank()) {
                                        "Belum ada lampiran gambar untuk ${if (activeCerTab == 0) "CER 1" else "CER 2"}"
                                    } else {
                                        "Lampiran tersimpan: ${activePath.substringAfterLast('/')}"
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        if (isEditable) {
                            Spacer(Modifier.height(8.dp))
                            SecondaryButton(
                                text = "Pilih Gambar Bukti (${if (activeCerTab == 0) "CER 1" else "CER 2"})",
                                enabled = !isBusy,
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                leadingIcon = Icons.Default.UploadFile,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "phase4_upload_attachment_button"
                            )
                        }
                    }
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
                                onSaveOrSubmitDualCer(
                                    cer1Claim,
                                    cer1Evidence,
                                    cer1Reasoning,
                                    cer1EvidencePath,
                                    cer2Claim,
                                    cer2Evidence,
                                    cer2Reasoning,
                                    cer2EvidencePath,
                                    presentationLink,
                                    collaborationNotes,
                                    false
                                )
                            },
                            leadingIcon = Icons.Default.Save,
                            modifier = Modifier.weight(1f),
                            testTag = "phase4_save_draft_button"
                        )
                        val bothFilled = cer1Claim.isNotBlank() && cer1Evidence.isNotBlank() &&
                            cer1Reasoning.isNotBlank() && cer2Claim.isNotBlank() &&
                            cer2Evidence.isNotBlank() && cer2Reasoning.isNotBlank()
                        PrimaryButton(
                            text = "Kirim CER 1 & 2",
                            enabled = isEditable && !isBusy && bothFilled,
                            loading = isBusy,
                            onClick = {
                                onSaveOrSubmitDualCer(
                                    cer1Claim,
                                    cer1Evidence,
                                    cer1Reasoning,
                                    cer1EvidencePath,
                                    cer2Claim,
                                    cer2Evidence,
                                    cer2Reasoning,
                                    cer2EvidencePath,
                                    presentationLink,
                                    collaborationNotes,
                                    true
                                )
                            },
                            leadingIcon = Icons.AutoMirrored.Filled.Send,
                            modifier = Modifier.weight(1f),
                            testTag = "phase4_submit_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PblPhase5EvaluationSection(
    phaseStatus: PBLPhaseStatus,
    existingSubmission: ActivitySubmission?,
    isBusy: Boolean,
    isTeacherPreview: Boolean,
    onSaveOrSubmit: (
        synthesisSummary: String,
        insightReflection: String,
        concreteStepReflection: String,
        realActionCommitment: String,
        submit: Boolean
    ) -> Unit
) {
    val saved = existingSubmission?.structuredResponses.orEmpty()
    var synthesisSummary by remember(existingSubmission?.id, existingSubmission?.submittedAtMillis) {
        mutableStateOf(saved["synthesisSummary"] ?: existingSubmission?.contentSummary.orEmpty())
    }
    var insightReflection by remember(existingSubmission?.id, existingSubmission?.submittedAtMillis) {
        mutableStateOf(saved["insightReflection"].orEmpty())
    }
    var concreteStepReflection by remember(existingSubmission?.id, existingSubmission?.submittedAtMillis) {
        mutableStateOf(saved["concreteStepReflection"].orEmpty())
    }
    var realActionCommitment by remember(existingSubmission?.id, existingSubmission?.submittedAtMillis) {
        mutableStateOf(saved["realActionCommitment"].orEmpty())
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
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "BAGIAN A • KESIMPULAN AKHIR (SINTESIS KELOMPOK)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Bagaimana pengetahuan lokal dan Biologi modern dapat mendukung pelestarian ekosistem Hutan Muria?",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = synthesisSummary,
                    onValueChange = { synthesisSummary = it },
                    enabled = isEditable,
                    label = { Text("Sintesis Kelompok Pengetahuan Lokal & Biologi Modern") },
                    placeholder = { Text("Integrasikan nilai budaya Muria, bukti fitokimia, data mikroklimat, serta strategi in-situ & ex-situ...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase5_synthesis_input"),
                    minLines = 3
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "BAGIAN B • REFLEKSI INDIVIDU & KOMITMEN AKSI",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = insightReflection,
                    onValueChange = { insightReflection = it },
                    enabled = isEditable,
                    label = { Text("1. Fakta atau wawasan apa yang paling membuka cara pandangmu?") },
                    placeholder = { Text("Tuliskan temuan ekofisiologi, fitokimia, atau etnosains yang paling bermakna bagi dirimu...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase5_insight_input"),
                    minLines = 2
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = concreteStepReflection,
                    onValueChange = { concreteStepReflection = it },
                    enabled = isEditable,
                    label = { Text("2. Langkah konkret apa yang dapat kamu lakukan untuk mendukung pelestarian alam?") },
                    placeholder = { Text("Contoh: tidak membeli bibit hasil cabutan liar, ikut kampanye edukasi pelestarian lereng Muria...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase5_concrete_step_input"),
                    minLines = 2
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = realActionCommitment,
                    onValueChange = { realActionCommitment = it },
                    enabled = isEditable,
                    label = { Text("3. Pernyataan Komitmen Aksi Nyata Pribadi") },
                    placeholder = { Text("Saya berkomitmen untuk...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase5_commitment_input"),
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
                                    synthesisSummary,
                                    insightReflection,
                                    concreteStepReflection,
                                    realActionCommitment,
                                    false
                                )
                            },
                            leadingIcon = Icons.Default.Save,
                            modifier = Modifier.weight(1f),
                            testTag = "phase5_save_draft_button"
                        )
                        PrimaryButton(
                            text = "Kirim Evaluasi Akhir",
                            enabled = isEditable && !isBusy &&
                                synthesisSummary.isNotBlank() &&
                                insightReflection.isNotBlank() &&
                                concreteStepReflection.isNotBlank() &&
                                realActionCommitment.isNotBlank(),
                            loading = isBusy,
                            onClick = {
                                onSaveOrSubmit(
                                    synthesisSummary,
                                    insightReflection,
                                    concreteStepReflection,
                                    realActionCommitment,
                                    true
                                )
                            },
                            leadingIcon = Icons.AutoMirrored.Filled.Send,
                            modifier = Modifier.weight(1f),
                            testTag = "phase5_submit_button"
                        )
                    }
                }
            }
        }
    }
}
