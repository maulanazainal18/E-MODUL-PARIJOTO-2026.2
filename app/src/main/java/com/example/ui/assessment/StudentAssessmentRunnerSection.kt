package com.example.ui.assessment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.Assessment
import com.example.domain.model.AssessmentAttempt
import com.example.domain.model.AttemptAuditEntry
import com.example.domain.model.Question
import com.example.domain.model.QuestionType
import com.example.domain.model.SubmissionStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val optionLabels = listOf("A", "B", "C", "D", "E")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentAssessmentRunnerSection(
    assessment: Assessment,
    questions: List<Question>,
    attempt: AssessmentAttempt?,
    auditLogs: List<AttemptAuditEntry>,
    draftAnswers: Map<String, String>,
    activeQuestionIndex: Int,
    remainingSeconds: Long?,
    autoSaveLabel: String,
    canEdit: Boolean,
    isBusy: Boolean,
    onSelectQuestionIndex: (Int) -> Unit,
    onUpdateAnswer: (String, String) -> Unit,
    onSaveDraftNow: () -> Unit,
    onSubmitFinal: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showConfirmSubmit by remember { mutableStateOf(false) }
    val safeIndex = activeQuestionIndex.coerceIn(0, (questions.size - 1).coerceAtLeast(0))
    val currentQuestion = questions.getOrNull(safeIndex)
    val answeredCount = questions.count { !draftAnswers[it.id].isNullOrBlank() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Petunjuk, Jadwal, dan Status
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = assessment.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = assessment.instructions,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(
                        onClick = {},
                        label = { Text("${questions.size} Soal ($answeredCount terjawab)") }
                    )
                    if (remainingSeconds != null && canEdit) {
                        val min = remainingSeconds / 60
                        val sec = remainingSeconds % 60
                        AssistChip(
                            onClick = {},
                            leadingIcon = { Icon(Icons.Default.Schedule, contentDescription = "Sisa waktu") },
                            label = { Text(String.format(Locale.getDefault(), "%02d:%02d", min, sec)) }
                        )
                    } else if (assessment.timerEnabled && assessment.durationMinutes > 0) {
                        AssistChip(
                            onClick = {},
                            leadingIcon = { Icon(Icons.Default.Schedule, contentDescription = "Durasi") },
                            label = { Text("${assessment.durationMinutes} menit") }
                        )
                    }
                    AssistChip(
                        onClick = {},
                        label = { Text(autoSaveLabel) }
                    )
                }

                val scheduleSummary = buildScheduleText(assessment)
                if (scheduleSummary.isNotBlank()) {
                    Text(
                        text = scheduleSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (!canEdit && attempt == null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = "Asesmen ditutup")
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Asesmen belum dibuka atau sudah melewati jadwal tutup.",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }

        // Status Pengumpulan & Publikasi Nilai Murid
        if (attempt != null && (attempt.status == SubmissionStatus.SUBMITTED || attempt.status == SubmissionStatus.GRADED)) {
            StudentAttemptStatusCard(
                attempt = attempt,
                questions = questions,
                auditLogs = auditLogs
            )
        } else if (attempt?.status == SubmissionStatus.NEEDS_REVISION) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Kesempatan Revisi Dibuka oleh Guru",
                        style = MaterialTheme.typography.titleSmall
                    )
                    if (attempt.teacherFeedback.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Catatan Guru: ${attempt.teacherFeedback}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        // Navigasi Nomor Soal (Terjawab vs Belum Terjawab)
        if (questions.isNotEmpty() && (canEdit || attempt == null || attempt.status == SubmissionStatus.DRAFT || attempt.status == SubmissionStatus.NEEDS_REVISION)) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Navigasi Nomor Soal",
                        style = MaterialTheme.typography.titleSmall
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        questions.forEachIndexed { idx, q ->
                            val isAnswered = !draftAnswers[q.id].isNullOrBlank()
                            val isCurrent = idx == safeIndex
                            val containerColor = when {
                                isCurrent -> MaterialTheme.colorScheme.primary
                                isAnswered -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                            val contentColor = when {
                                isCurrent -> MaterialTheme.colorScheme.onPrimary
                                isAnswered -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Surface(
                                onClick = { onSelectQuestionIndex(idx) },
                                color = containerColor,
                                contentColor = contentColor,
                                shape = MaterialTheme.shapes.small,
                                border = if (isCurrent) BorderStroke(2.dp, MaterialTheme.colorScheme.secondary) else null,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("question_nav_${idx + 1}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "Biru/Hijau Tua: sedang dibuka • Hijau Terang: terjawab • Abu-abu: belum terjawab",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Tampilan Butir Soal Aktif
        if (currentQuestion != null && (canEdit || attempt == null || attempt.status == SubmissionStatus.DRAFT || attempt.status == SubmissionStatus.NEEDS_REVISION)) {
            val currentAnswer = draftAnswers[currentQuestion.id].orEmpty()
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Soal ${safeIndex + 1} dari ${questions.size} (${if (currentQuestion.type == QuestionType.MULTIPLE_CHOICE) "Pilihan Ganda" else "Uraian"})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = currentQuestion.topicTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = currentQuestion.prompt,
                        style = MaterialTheme.typography.bodyLarge
                    )

                    if (currentQuestion.type == QuestionType.MULTIPLE_CHOICE) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            currentQuestion.options.forEachIndexed { optIdx, optText ->
                                val label = optionLabels.getOrElse(optIdx) { "?" }
                                val selected = currentAnswer.equals(label, ignoreCase = true)
                                Surface(
                                    onClick = { if (canEdit) onUpdateAnswer(currentQuestion.id, label) },
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("mc_option_${currentQuestion.id}_$label")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = selected,
                                            onClick = { if (canEdit) onUpdateAnswer(currentQuestion.id, label) },
                                            enabled = canEdit
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "$label. $optText",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        if (currentQuestion.essayRubricText.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Panduan Rubrik (0–4): ${currentQuestion.essayRubricText}",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        OutlinedTextField(
                            value = currentAnswer,
                            onValueChange = { if (canEdit) onUpdateAnswer(currentQuestion.id, it) },
                            enabled = canEdit,
                            label = { Text("Jawaban Uraian Anda") },
                            placeholder = { Text("Tuliskan penjelasan ilmiah Anda beserta alasan dan contoh...") },
                            minLines = 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("essay_input_${currentQuestion.id}")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onSelectQuestionIndex(safeIndex - 1) },
                            enabled = safeIndex > 0,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("prev_question_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Soal sebelumnya")
                            Spacer(Modifier.width(4.dp))
                            Text("Sebelumnya")
                        }
                        OutlinedButton(
                            onClick = { onSelectQuestionIndex(safeIndex + 1) },
                            enabled = safeIndex < questions.lastIndex,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("next_question_button")
                        ) {
                            Text("Berikutnya")
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Soal berikutnya")
                        }
                    }
                }
            }
        }

        // Aksi Simpan Draf & Kumpulkan Final
        if (canEdit && questions.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onSaveDraftNow,
                    enabled = !isBusy && !assessment.isDemoData,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("save_assessment_draft_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = "Simpan draf", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Simpan Draf")
                }
                Button(
                    onClick = { showConfirmSubmit = true },
                    enabled = !isBusy && !assessment.isDemoData,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("submit_assessment_final_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Kumpulkan final", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Kumpulkan Final")
                }
            }
        }
    }

    if (showConfirmSubmit) {
        val unansweredCount = (questions.size - answeredCount).coerceAtLeast(0)
        AlertDialog(
            onDismissRequest = { showConfirmSubmit = false },
            title = { Text("Konfirmasi Pengumpulan Final") },
            text = {
                Text(
                    buildString {
                        append("Anda telah menjawab $answeredCount dari ${questions.size} soal.")
                        if (unansweredCount > 0) {
                            append(" Masih ada $unansweredCount soal yang belum diisi.")
                        }
                        append("\n\nSetelah dikumpulkan, jawaban terkunci (1 percobaan) dan tidak dapat diubah kecuali guru membuka kesempatan revisi.")
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmSubmit = false
                        onSubmitFinal()
                    },
                    modifier = Modifier.testTag("confirm_submit_assessment_button")
                ) {
                    Text("Ya, Kumpulkan Final")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmSubmit = false }) {
                    Text("Periksa Lagi")
                }
            }
        )
    }
}

@Composable
private fun StudentAttemptStatusCard(
    attempt: AssessmentAttempt,
    questions: List<Question>,
    auditLogs: List<AttemptAuditEntry>
) {
    val essayQuestions = questions.filter { it.type == QuestionType.ESSAY }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (attempt.scorePublished) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            }
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (attempt.scorePublished) Icons.Default.CheckCircle else Icons.Default.VerifiedUser,
                    contentDescription = "Status asesmen"
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (attempt.scorePublished) {
                        "Nilai Resmi Telah Dipublikasikan"
                    } else {
                        "Jawaban Terkumpul • Menunggu Penilaian & Publikasi Guru"
                    },
                    style = MaterialTheme.typography.titleSmall
                )
            }

            if (!attempt.scorePublished) {
                Text(
                    text = "Jawaban final Anda terkunci pada sistem. Skor akan tampil di sini setelah guru menyelesaikan penilaian rubrik dan memublikasikan nilai.",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                Text(
                    text = "Nilai Akhir: ${attempt.totalScore}/100  •  PG: ${attempt.mcAutoScore} (${attempt.mcCorrectCount}/${attempt.mcTotalQuestions} benar)" +
                        if (essayQuestions.isNotEmpty()) "  •  Uraian: ${attempt.essayScore}/100" else "",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (attempt.teacherFeedback.isNotBlank()) {
                    Text(
                        text = "Umpan Balik Guru: ${attempt.teacherFeedback}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                essayQuestions.forEachIndexed { idx, eq ->
                    val score = attempt.essayRubricScores[eq.id] ?: 0
                    val fb = attempt.essayFeedbacks[eq.id].orEmpty()
                    Text(
                        text = "• Uraian ${idx + 1}: Skor Rubrik $score/4" + if (fb.isNotBlank()) " — $fb" else "",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            if (auditLogs.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Riwayat Status:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                auditLogs.take(4).forEach { log ->
                    Text(
                        text = "• ${formatShortTime(log.timestampMillis)} — ${log.details}",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

private fun buildScheduleText(assessment: Assessment): String {
    val fmt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))
    val open = assessment.openAtMillis?.let { fmt.format(Date(it)) } ?: "Sekarang"
    val close = assessment.closeAtMillis?.let { fmt.format(Date(it)) } ?: "Tanpa batas tutup"
    val pub = if (assessment.published) "Terpublikasi" else "Draf (Belum dibuka)"
    return "Status: $pub • Buka: $open • Tutup: $close"
}

private fun formatShortTime(millis: Long): String {
    if (millis <= 0L) return "Baru saja"
    val fmt = SimpleDateFormat("dd MMM HH:mm", Locale.forLanguageTag("id-ID"))
    return fmt.format(Date(millis))
}
