package com.example.ui.assessment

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.model.AttitudeIndicator
import com.example.domain.model.AttitudeObservation
import com.example.domain.model.AttitudeScale
import com.example.domain.model.ClassMember
import com.example.domain.model.DigitalProject
import com.example.domain.model.SkillAspect
import com.example.domain.model.SkillAssessment
import com.example.domain.model.Stage7ScoringEngine
import com.example.domain.model.UserRole
import com.example.ui.common.PrimaryButton
import com.example.ui.common.SecondaryButton

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeacherSkillAndAttitudeSection(
    classMembers: List<ClassMember>,
    skillAssessments: List<SkillAssessment>,
    attitudeObservations: List<AttitudeObservation>,
    isBusy: Boolean,
    onSaveSkillAssessment: (
        studentId: String,
        studentName: String,
        inquiryScore: Int,
        inquiryNote: String,
        conservationSolutionScore: Int,
        conservationSolutionNote: String,
        synthesisConclusionScore: Int,
        synthesisConclusionNote: String,
        overallFeedback: String,
        publish: Boolean
    ) -> Unit,
    onSaveAttitudeObservation: (
        studentId: String,
        studentName: String,
        collaborationScore: Int,
        collaborationNote: String,
        natureEthicsFaithScore: Int,
        natureEthicsFaithNote: String,
        observationNote: String,
        publish: Boolean
    ) -> Unit
) {
    val students = remember(classMembers) { classMembers.filter { it.role == UserRole.STUDENT } }
    var selectedStudentId by remember(students) {
        mutableStateOf(students.firstOrNull()?.userId.orEmpty())
    }
    val selectedMember = students.firstOrNull { it.userId == selectedStudentId } ?: students.firstOrNull()
    val currentStudentId = selectedMember?.userId.orEmpty()
    val currentStudentName = selectedMember?.displayName ?: selectedMember?.email.orEmpty()

    val existingSkill = skillAssessments.firstOrNull { it.studentId == currentStudentId }
    val existingAttitude = attitudeObservations.firstOrNull { it.studentId == currentStudentId }

    var inquiryScore by remember(currentStudentId, existingSkill?.updatedAtMillis) {
        mutableIntStateOf(existingSkill?.inquiryScore ?: 3)
    }
    var inquiryNote by remember(currentStudentId, existingSkill?.updatedAtMillis) {
        mutableStateOf(existingSkill?.inquiryNote.orEmpty())
    }
    var solutionScore by remember(currentStudentId, existingSkill?.updatedAtMillis) {
        mutableIntStateOf(existingSkill?.conservationSolutionScore ?: 3)
    }
    var solutionNote by remember(currentStudentId, existingSkill?.updatedAtMillis) {
        mutableStateOf(existingSkill?.conservationSolutionNote.orEmpty())
    }
    var synthesisScore by remember(currentStudentId, existingSkill?.updatedAtMillis) {
        mutableIntStateOf(existingSkill?.synthesisConclusionScore ?: 3)
    }
    var synthesisNote by remember(currentStudentId, existingSkill?.updatedAtMillis) {
        mutableStateOf(existingSkill?.synthesisConclusionNote.orEmpty())
    }
    var skillFeedback by remember(currentStudentId, existingSkill?.updatedAtMillis) {
        mutableStateOf(existingSkill?.feedback.orEmpty())
    }
    var skillPublished by remember(currentStudentId, existingSkill?.updatedAtMillis) {
        mutableStateOf(existingSkill?.published ?: true)
    }

    var collaborationScore by remember(currentStudentId, existingAttitude?.updatedAtMillis) {
        mutableIntStateOf(existingAttitude?.collaborationScore ?: 3)
    }
    var collaborationNote by remember(currentStudentId, existingAttitude?.updatedAtMillis) {
        mutableStateOf(existingAttitude?.collaborationNote.orEmpty())
    }
    var natureFaithScore by remember(currentStudentId, existingAttitude?.updatedAtMillis) {
        mutableIntStateOf(existingAttitude?.natureEthicsFaithScore ?: 3)
    }
    var natureFaithNote by remember(currentStudentId, existingAttitude?.updatedAtMillis) {
        mutableStateOf(existingAttitude?.natureEthicsFaithNote.orEmpty())
    }
    var attitudeGeneralNote by remember(currentStudentId, existingAttitude?.updatedAtMillis) {
        mutableStateOf(existingAttitude?.observationNote.orEmpty())
    }

    val liveRawTotal = inquiryScore + solutionScore + synthesisScore
    val liveSkillPercent = Stage7ScoringEngine.computeSkillScorePercent(
        inquiryScore,
        solutionScore,
        synthesisScore
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (students.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Text(
                    text = "Belum ada murid bergabung di kelas terpilih. Arahkan murid untuk bergabung menggunakan kode kelas terlebih dahulu.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(16.dp)
                )
            }
            return
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Pilih Murid yang Dinilai", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                students.forEach { member ->
                    FilterChip(
                        selected = member.userId == currentStudentId,
                        onClick = { selectedStudentId = member.userId },
                        label = { Text(member.displayName.ifBlank { member.email }) },
                        modifier = Modifier.testTag("select_student_eval_${member.userId}")
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Psychology, contentDescription = "Penilaian Keterampilan", tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Penilaian Keterampilan: $currentStudentName",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                SkillAspectEditor(
                    aspect = SkillAspect.INQUIRY_SKILL,
                    selectedScore = inquiryScore,
                    note = inquiryNote,
                    onScoreChange = { inquiryScore = it },
                    onNoteChange = { inquiryNote = it },
                    tagPrefix = "skill_inquiry"
                )
                SkillAspectEditor(
                    aspect = SkillAspect.CONSERVATION_SOLUTION,
                    selectedScore = solutionScore,
                    note = solutionNote,
                    onScoreChange = { solutionScore = it },
                    onNoteChange = { solutionNote = it },
                    tagPrefix = "skill_solution"
                )
                SkillAspectEditor(
                    aspect = SkillAspect.SYNTHESIS_CONCLUSION,
                    selectedScore = synthesisScore,
                    note = synthesisNote,
                    onScoreChange = { synthesisScore = it },
                    onNoteChange = { synthesisNote = it },
                    tagPrefix = "skill_synthesis"
                )

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Rumus (Skor Perolehan / 12) × 100 = ($liveRawTotal / 12) × 100 = $liveSkillPercent",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                OutlinedTextField(
                    value = skillFeedback,
                    onValueChange = { skillFeedback = it },
                    label = { Text("Catatan Umpan Balik Umum Keterampilan") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("skill_general_feedback_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Publikasikan ke murid", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = skillPublished,
                        onCheckedChange = { skillPublished = it },
                        modifier = Modifier.testTag("skill_publish_switch")
                    )
                }

                PrimaryButton(
                    text = "Simpan Penilaian Keterampilan",
                    leadingIcon = Icons.Default.Save,
                    enabled = !isBusy,
                    onClick = {
                        onSaveSkillAssessment(
                            currentStudentId, currentStudentName,
                            inquiryScore, inquiryNote,
                            solutionScore, solutionNote,
                            synthesisScore, synthesisNote,
                            skillFeedback, skillPublished
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_skill_assessment_button")
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Favorite, contentDescription = "Observasi Sikap", tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Observasi Sikap: $currentStudentName",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = "Murid hanya dapat melihat hasil observasi sikap setelah Anda memublikasikannya.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                AttitudeAspectEditor(
                    indicator = AttitudeIndicator.COLLABORATION,
                    selectedScore = collaborationScore,
                    note = collaborationNote,
                    onScoreChange = { collaborationScore = it },
                    onNoteChange = { collaborationNote = it },
                    tagPrefix = "attitude_collab"
                )
                AttitudeAspectEditor(
                    indicator = AttitudeIndicator.FAITH_AND_PIETY_NATURE_ETHICS,
                    selectedScore = natureFaithScore,
                    note = natureFaithNote,
                    onScoreChange = { natureFaithScore = it },
                    onNoteChange = { natureFaithNote = it },
                    tagPrefix = "attitude_faith"
                )

                OutlinedTextField(
                    value = attitudeGeneralNote,
                    onValueChange = { attitudeGeneralNote = it },
                    label = { Text("Catatan Observasi Guru") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("attitude_general_note_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SecondaryButton(
                        text = "Simpan Draf",
                        leadingIcon = Icons.Default.Save,
                        enabled = !isBusy,
                        onClick = {
                            onSaveAttitudeObservation(
                                currentStudentId, currentStudentName,
                                collaborationScore, collaborationNote,
                                natureFaithScore, natureFaithNote,
                                attitudeGeneralNote, false
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("save_attitude_draft_button")
                    )
                    PrimaryButton(
                        text = "Publikasikan",
                        leadingIcon = Icons.Default.Publish,
                        enabled = !isBusy,
                        onClick = {
                            onSaveAttitudeObservation(
                                currentStudentId, currentStudentName,
                                collaborationScore, collaborationNote,
                                natureFaithScore, natureFaithNote,
                                attitudeGeneralNote, true
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("publish_attitude_button")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkillAspectEditor(
    aspect: SkillAspect,
    selectedScore: Int,
    note: String,
    onScoreChange: (Int) -> Unit,
    onNoteChange: (String) -> Unit,
    tagPrefix: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(aspect.title, style = MaterialTheme.typography.titleSmall)
        Text(
            text = aspect.descriptor,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..4).forEach { value ->
                FilterChip(
                    selected = selectedScore == value,
                    onClick = { onScoreChange(value) },
                    label = { Text("Skor $value") },
                    modifier = Modifier.testTag("${tagPrefix}_score_$value")
                )
            }
        }
        OutlinedTextField(
            value = note,
            onValueChange = onNoteChange,
            label = { Text("Catatan Aspek ${aspect.title}") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("${tagPrefix}_note_input")
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AttitudeAspectEditor(
    indicator: AttitudeIndicator,
    selectedScore: Int,
    note: String,
    onScoreChange: (Int) -> Unit,
    onNoteChange: (String) -> Unit,
    tagPrefix: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(indicator.title, style = MaterialTheme.typography.titleSmall)
        Text(
            text = indicator.descriptor,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AttitudeScale.entries.forEach { scale ->
                FilterChip(
                    selected = selectedScore == scale.score,
                    onClick = { onScoreChange(scale.score) },
                    label = { Text("${scale.score} • ${scale.labelId}") },
                    modifier = Modifier.testTag("${tagPrefix}_scale_${scale.score}")
                )
            }
        }
        OutlinedTextField(
            value = note,
            onValueChange = onNoteChange,
            label = { Text("Catatan ${indicator.title}") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("${tagPrefix}_note_input")
        )
    }
}

@Composable
fun TeacherDigitalProjectReviewSection(
    digitalProjects: List<DigitalProject>,
    isBusy: Boolean,
    onReviewProject: (
        project: DigitalProject,
        requestRevision: Boolean,
        score: Int?,
        publishScore: Boolean,
        feedback: String
    ) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (digitalProjects.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Text(
                    text = "Belum ada murid di kelas ini yang mengumpulkan draf atau proyek kampanye digital.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(16.dp)
                )
            }
            return
        }

        digitalProjects.forEach { proj ->
            var scoreInput by remember(proj.id, proj.score) { mutableStateOf(proj.score?.toString().orEmpty()) }
            var feedbackInput by remember(proj.id, proj.teacherFeedback) { mutableStateOf(proj.teacherFeedback) }
            var publishSwitch by remember(proj.id, proj.scorePublished) { mutableStateOf(proj.scorePublished) }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Campaign, contentDescription = "Kampanye Murid", tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${proj.studentName.ifBlank { proj.studentId }} — ${proj.title.ifBlank { "Tanpa Judul" }}",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = proj.status.labelId,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text("Permasalahan: ${proj.problemStatement.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                    Text("Claim: ${proj.claimText.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                    Text("Evidence: ${proj.evidenceText.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                    Text("Reasoning: ${proj.reasoningText.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                    Text("Ajakan & Caption: ${proj.callToAction} | ${proj.captionText}", style = MaterialTheme.typography.labelSmall)
                    Text("Media (${proj.mediaType}): ${proj.storagePath ?: proj.externalLink ?: "Belum dilampirkan"}", style = MaterialTheme.typography.labelSmall)
                    Text("Referensi: ${proj.referenceSources.ifBlank { "-" }}", style = MaterialTheme.typography.labelSmall)

                    if (proj.revisionHistory.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(6.dp))
                            Text("Riwayat Revisi (${proj.revisionHistory.size})", style = MaterialTheme.typography.labelMedium)
                        }
                        proj.revisionHistory.forEach { rev ->
                            Text(
                                text = "• v${rev.version} (${rev.actorName}): ${rev.actionLabel}" +
                                    if (rev.note.isNotBlank()) " — ${rev.note}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = scoreInput,
                        onValueChange = { raw -> scoreInput = raw.filter { it.isDigit() }.take(3) },
                        label = { Text("Skor Proyek (0–100)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("project_score_input_${proj.studentId}")
                    )
                    OutlinedTextField(
                        value = feedbackInput,
                        onValueChange = { feedbackInput = it },
                        label = { Text("Umpan Balik / Catatan Revisi Guru") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("project_feedback_input_${proj.studentId}")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Publikasikan skor proyek ke murid", style = MaterialTheme.typography.bodySmall)
                        Switch(
                            checked = publishSwitch,
                            onCheckedChange = { publishSwitch = it },
                            modifier = Modifier.testTag("project_publish_switch_${proj.studentId}")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SecondaryButton(
                            text = "Minta Revisi",
                            leadingIcon = Icons.Default.Replay,
                            enabled = !isBusy,
                            onClick = { onReviewProject(proj, true, null, false, feedbackInput) },
                            modifier = Modifier.weight(1f).testTag("project_reopen_button_${proj.studentId}")
                        )
                        PrimaryButton(
                            text = "Nilai Proyek",
                            leadingIcon = Icons.Default.Save,
                            enabled = !isBusy,
                            onClick = {
                                val parsed = scoreInput.toIntOrNull()?.coerceIn(0, 100)
                                onReviewProject(proj, false, parsed, publishSwitch, feedbackInput)
                            },
                            modifier = Modifier.weight(1f).testTag("project_grade_button_${proj.studentId}")
                        )
                    }
                }
            }
        }
    }
}
