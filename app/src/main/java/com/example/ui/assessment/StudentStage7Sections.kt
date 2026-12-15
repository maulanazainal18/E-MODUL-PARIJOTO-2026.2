package com.example.ui.assessment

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
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.UploadFile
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AttitudeIndicator
import com.example.domain.model.AttitudeObservation
import com.example.domain.model.AttitudeScale
import com.example.domain.model.DigitalProject
import com.example.domain.model.GradeWeightConfig
import com.example.domain.model.SkillAspect
import com.example.domain.model.SkillAssessment
import com.example.domain.model.Stage7ScoringEngine
import com.example.domain.model.StudentReflection
import com.example.domain.model.SubmissionStatus
import com.example.ui.common.PrimaryButton
import com.example.ui.common.SecondaryButton

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentSkillAndAttitudeSection(
    skillAssessment: SkillAssessment?,
    attitudeObservation: AttitudeObservation?
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = "Penilaian Keterampilan",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Penilaian Keterampilan (Skala 1–4)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = "Rumus nilai resmi: (Skor perolehan / 12) × 100",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (skillAssessment == null || !skillAssessment.published) {
                    Text(
                        text = "Menunggu penilaian dan publikasi nilai keterampilan dari guru.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Skor Perolehan: ${skillAssessment.totalRawScore}/12 • Nilai Akhir Keterampilan: ${skillAssessment.averageScore}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    SkillAspectRow(
                        aspect = SkillAspect.INQUIRY_SKILL,
                        score = skillAssessment.inquiryScore,
                        note = skillAssessment.inquiryNote
                    )
                    SkillAspectRow(
                        aspect = SkillAspect.CONSERVATION_SOLUTION,
                        score = skillAssessment.conservationSolutionScore,
                        note = skillAssessment.conservationSolutionNote
                    )
                    SkillAspectRow(
                        aspect = SkillAspect.SYNTHESIS_CONCLUSION,
                        score = skillAssessment.synthesisConclusionScore,
                        note = skillAssessment.synthesisConclusionNote
                    )
                    if (skillAssessment.feedback.isNotBlank()) {
                        Text(
                            text = "Catatan Umum Guru: ${skillAssessment.feedback}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Observasi Sikap",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Observasi Sikap (Skala 1–4)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = "4 = Selalu • 3 = Sering • 2 = Kadang-kadang • 1 = Tidak Pernah",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (attitudeObservation == null || !attitudeObservation.published) {
                    Text(
                        text = "Hasil observasi sikap guru hanya dapat dilihat setelah dipublikasikan oleh guru.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val colScale = AttitudeScale.fromScore(attitudeObservation.collaborationScore)
                    val faithScale = AttitudeScale.fromScore(attitudeObservation.natureEthicsFaithScore)
                    Text(
                        text = "• ${AttitudeIndicator.COLLABORATION.title}: ${colScale.score}/4 (${colScale.labelId})",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    if (attitudeObservation.collaborationNote.isNotBlank()) {
                        Text(
                            text = "  Catatan: ${attitudeObservation.collaborationNote}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "• ${AttitudeIndicator.FAITH_AND_PIETY_NATURE_ETHICS.title}: ${faithScale.score}/4 (${faithScale.labelId})",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    if (attitudeObservation.natureEthicsFaithNote.isNotBlank()) {
                        Text(
                            text = "  Catatan: ${attitudeObservation.natureEthicsFaithNote}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (attitudeObservation.observationNote.isNotBlank()) {
                        Text(
                            text = "Catatan Observasi Guru: ${attitudeObservation.observationNote}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SkillAspectRow(aspect: SkillAspect, score: Int, note: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "• ${aspect.title}: $score/4",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = "  Indikator: ${aspect.descriptor}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (note.isNotBlank()) {
            Text(
                text = "  Catatan Guru: $note",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun StudentCampaignAndReflectionSection(
    project: DigitalProject?,
    reflection: StudentReflection?,
    uploadedCampaignPath: String?,
    hasClassJoined: Boolean,
    isBusy: Boolean,
    onUploadMedia: (bytes: ByteArray, ext: String, mime: String) -> Unit,
    onUploadRejected: (reason: String) -> Unit = {},
    onSaveOrSubmitProject: (
        title: String,
        problemStatement: String,
        claimText: String,
        evidenceText: String,
        reasoningText: String,
        callToAction: String,
        captionText: String,
        mediaType: String,
        storagePath: String?,
        externalLink: String?,
        referenceSources: String,
        submit: Boolean
    ) -> Unit,
    onSubmitReflection: (
        synthesisSummary: String,
        newUnderstanding: String,
        actionCommitment: String
    ) -> Unit
) {
    val context = LocalContext.current

    var title by remember(project?.id, project?.updatedAtMillis) { mutableStateOf(project?.title.orEmpty()) }
    var problemStatement by remember(project?.id, project?.updatedAtMillis) { mutableStateOf(project?.problemStatement.orEmpty()) }
    var claimText by remember(project?.id, project?.updatedAtMillis) { mutableStateOf(project?.claimText.orEmpty()) }
    var evidenceText by remember(project?.id, project?.updatedAtMillis) { mutableStateOf(project?.evidenceText.orEmpty()) }
    var reasoningText by remember(project?.id, project?.updatedAtMillis) { mutableStateOf(project?.reasoningText.orEmpty()) }
    var callToAction by remember(project?.id, project?.updatedAtMillis) { mutableStateOf(project?.callToAction.orEmpty()) }
    var captionText by remember(project?.id, project?.updatedAtMillis) { mutableStateOf(project?.captionText.orEmpty()) }
    var mediaType by remember(project?.id, project?.updatedAtMillis) {
        mutableStateOf(project?.mediaType ?: "Poster / Infografis Digital")
    }
    var externalLink by remember(project?.id, project?.updatedAtMillis) { mutableStateOf(project?.externalLink.orEmpty()) }
    var referenceSources by remember(project?.id, project?.updatedAtMillis) { mutableStateOf(project?.referenceSources.orEmpty()) }

    val effectiveStoragePath = uploadedCampaignPath ?: project?.storagePath
    val canEditProject = hasClassJoined &&
        (project == null || project.status == SubmissionStatus.DRAFT || project.status == SubmissionStatus.NEEDS_REVISION)

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val bytes = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            if (bytes == null || bytes.isEmpty()) {
                onUploadRejected("Berkas media poster tidak dapat dibaca atau kosong.")
                return@rememberLauncherForActivityResult
            }
            if (bytes.size > 5 * 1024 * 1024) {
                onUploadRejected("Ukuran poster kampanye melebihi batas 5 MB. Kompres gambar lalu unggah ulang.")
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
            onUploadMedia(bytes, ext, mime)
        }
    }

    var synthesisSummary by remember(reflection?.id, reflection?.submittedAtMillis) {
        mutableStateOf(reflection?.synthesisSummary.orEmpty())
    }
    var newUnderstanding by remember(reflection?.id, reflection?.submittedAtMillis) {
        mutableStateOf(reflection?.personalReflection.orEmpty())
    }
    var actionCommitment by remember(reflection?.id, reflection?.submittedAtMillis) {
        mutableStateOf(reflection?.realActionCommitment.orEmpty())
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (!hasClassJoined) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Gabung ke kelas aktif terlebih dahulu pada tab Kelas agar draf proyek kampanye dan refleksi Anda tersimpan.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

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
                        Icon(
                            imageVector = Icons.Default.Campaign,
                            contentDescription = "Proyek Kampanye Digital",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Proyek Kampanye Digital Parijoto",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = project?.status?.labelId ?: "Belum Dibuat",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (project?.teacherFeedback?.isNotBlank() == true) {
                    Surface(
                        color = if (project.status == SubmissionStatus.NEEDS_REVISION) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Umpan Balik Guru: ${project.teacherFeedback}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (project?.scorePublished == true && project.score != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Nilai Proyek Kampanye: ${project.score}/100",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    enabled = canEditProject && !isBusy,
                    label = { Text("Judul Kampanye") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_title_input")
                )
                OutlinedTextField(
                    value = problemStatement,
                    onValueChange = { problemStatement = it },
                    enabled = canEditProject && !isBusy,
                    label = { Text("Permasalahan Konservasi Parijoto") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_problem_input")
                )
                OutlinedTextField(
                    value = claimText,
                    onValueChange = { claimText = it },
                    enabled = canEditProject && !isBusy,
                    label = { Text("Claim (Pernyataan Solusi)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_claim_input")
                )
                OutlinedTextField(
                    value = evidenceText,
                    onValueChange = { evidenceText = it },
                    enabled = canEditProject && !isBusy,
                    label = { Text("Evidence (Bukti Ilmiah & Data Muria)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_evidence_input")
                )
                OutlinedTextField(
                    value = reasoningText,
                    onValueChange = { reasoningText = it },
                    enabled = canEditProject && !isBusy,
                    label = { Text("Reasoning (Penalaran Ekofisiologi & Etnosains)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_reasoning_input")
                )
                OutlinedTextField(
                    value = callToAction,
                    onValueChange = { callToAction = it },
                    enabled = canEditProject && !isBusy,
                    label = { Text("Pesan Ajakan Kampanye") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_cta_input")
                )
                OutlinedTextField(
                    value = captionText,
                    onValueChange = { captionText = it },
                    enabled = canEditProject && !isBusy,
                    label = { Text("Caption Media Sosial / Kampanye") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_caption_input")
                )

                Text(
                    text = "Poster atau Media Digital",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SecondaryButton(
                        text = if (effectiveStoragePath.isNullOrBlank()) "Unggah Poster/Gambar" else "Ganti Poster/Gambar",
                        leadingIcon = Icons.Default.UploadFile,
                        enabled = canEditProject && !isBusy,
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("campaign_upload_media_button")
                    )
                }
                if (!effectiveStoragePath.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AttachFile,
                            contentDescription = "Lampiran Media",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Berkas terunggah: ${effectiveStoragePath.substringAfterLast('/')}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                OutlinedTextField(
                    value = mediaType,
                    onValueChange = { mediaType = it },
                    enabled = canEditProject && !isBusy,
                    label = { Text("Jenis Media Digital (Poster / Video Pendek / Infografis)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = externalLink,
                    onValueChange = { externalLink = it },
                    enabled = canEditProject && !isBusy,
                    label = { Text("Tautan Media Digital (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_link_input")
                )
                OutlinedTextField(
                    value = referenceSources,
                    onValueChange = { referenceSources = it },
                    enabled = canEditProject && !isBusy,
                    label = { Text("Sumber Referensi Ilmiah") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_sources_input")
                )

                if (canEditProject) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SecondaryButton(
                            text = "Simpan Draf",
                            leadingIcon = Icons.Default.Save,
                            enabled = !isBusy,
                            onClick = {
                                onSaveOrSubmitProject(
                                    title, problemStatement, claimText, evidenceText, reasoningText,
                                    callToAction, captionText, mediaType, effectiveStoragePath,
                                    externalLink, referenceSources, false
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("campaign_save_draft_button")
                        )
                        PrimaryButton(
                            text = if (project?.status == SubmissionStatus.NEEDS_REVISION) "Kirim Revisi" else "Kirim Proyek",
                            leadingIcon = Icons.AutoMirrored.Filled.Send,
                            enabled = !isBusy,
                            onClick = {
                                onSaveOrSubmitProject(
                                    title, problemStatement, claimText, evidenceText, reasoningText,
                                    callToAction, captionText, mediaType, effectiveStoragePath,
                                    externalLink, referenceSources, true
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("campaign_submit_button")
                        )
                    }
                }

                if (project != null && project.revisionHistory.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "Riwayat Revisi",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Riwayat Revisi Proyek", style = MaterialTheme.typography.labelLarge)
                    }
                    project.revisionHistory.forEach { rev ->
                        Text(
                            text = "• v${rev.version} (${rev.actorName.ifBlank { rev.actorRole.name }}): ${rev.actionLabel}" +
                                if (rev.note.isNotBlank()) " — ${rev.note}" else "",
                            style = MaterialTheme.typography.labelSmall,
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
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Refleksi Individu",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Refleksi Individu & Komitmen Konservasi",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedTextField(
                    value = synthesisSummary,
                    onValueChange = { synthesisSummary = it },
                    enabled = hasClassJoined && !isBusy,
                    label = { Text("Keterkaitan Etnosains Muria & Bukti Ekologi") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("reflection_synthesis_input")
                )
                OutlinedTextField(
                    value = newUnderstanding,
                    onValueChange = { newUnderstanding = it },
                    enabled = hasClassJoined && !isBusy,
                    label = { Text("Pemahaman Baru yang Diperoleh") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("reflection_understanding_input")
                )
                OutlinedTextField(
                    value = actionCommitment,
                    onValueChange = { actionCommitment = it },
                    enabled = hasClassJoined && !isBusy,
                    label = { Text("Komitmen Tindakan Nyata untuk Konservasi") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("reflection_commitment_input")
                )
                PrimaryButton(
                    text = if (reflection == null) "Simpan Refleksi Individu" else "Perbarui Refleksi Individu",
                    leadingIcon = Icons.Default.Save,
                    enabled = hasClassJoined && !isBusy,
                    onClick = {
                        onSubmitReflection(synthesisSummary, newUnderstanding, actionCommitment)
                    },
                    modifier = Modifier.fillMaxWidth().testTag("reflection_save_button")
                )
            }
        }
    }
}

@Composable
fun StudentRecapSummarySection(
    recap: StudentRecapRow?,
    weightConfig: GradeWeightConfig?
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Rekap Penilaian Belajar Anda",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            if (recap == null) {
                Text(
                    text = "Data rekap akan tampil setelah Anda bergabung di kelas aktif.",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                Text(
                    text = "Pengetahuan • Pre-Test: ${recap.preTestScore ?: "-"} | Latihan 1: ${recap.activity1Score ?: "-"} | Latihan 2: ${recap.activity2Score ?: "-"} | Post-Test: ${recap.postTestScore ?: "-"}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Keterampilan ((skor/12)×100): ${recap.skillAssessment?.averageScore?.toString() ?: "Belum dinilai"}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Observasi Sikap: ${
                        recap.attitudeObservation?.let {
                            "Kolaborasi ${it.collaborationScore}/4 (${AttitudeScale.fromScore(it.collaborationScore).labelId}), Akhlak Alam ${it.natureEthicsFaithScore}/4 (${AttitudeScale.fromScore(it.natureEthicsFaithScore).labelId})"
                        } ?: "Belum dipublikasikan guru"
                    }",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Status CER Fase 4: ${recap.cerStatusLabel}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Proyek Kampanye Digital: ${recap.digitalProject?.status?.labelId ?: "Belum dibuat"}" +
                        if (recap.digitalProject?.scorePublished == true && recap.digitalProject.score != null) {
                            " (Nilai: ${recap.digitalProject.score})"
                        } else "",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Refleksi Individu: ${if (recap.reflection != null) "Tersimpan" else "Belum diisi"}",
                    style = MaterialTheme.typography.bodySmall
                )
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Nilai Akhir: ${recap.finalGradeStatusLabel}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (weightConfig != null && weightConfig.isValidConfiguration()) {
                            Text(
                                text = "Bobot Kelas: Pengetahuan ${weightConfig.knowledgeWeightPercent}% • Keterampilan ${weightConfig.skillWeightPercent}% • Proyek ${weightConfig.projectWeightPercent}% • Sikap ${weightConfig.attitudeWeightPercent}%",
                                style = MaterialTheme.typography.labelSmall
                            )
                        } else {
                            Text(
                                text = "Bobot nilai gabungan belum ditentukan oleh guru kelas.",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}
