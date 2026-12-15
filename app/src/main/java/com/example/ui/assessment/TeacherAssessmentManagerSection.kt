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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.Assessment
import com.example.domain.model.AssessmentAnswerKey
import com.example.domain.model.AssessmentAttempt
import com.example.domain.model.AttemptAuditEntry
import com.example.domain.model.ClassMember
import com.example.domain.model.ClassRoom
import com.example.domain.model.Question
import com.example.domain.model.QuestionType
import com.example.domain.model.SubmissionStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val optionLabels = listOf("A", "B", "C", "D", "E")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeacherAssessmentManagerSection(
    classes: List<ClassRoom>,
    selectedClass: ClassRoom?,
    classMembers: List<ClassMember>,
    assessment: Assessment,
    questions: List<Question>,
    answerKey: AssessmentAnswerKey?,
    attemptsForAssessment: List<AssessmentAttempt>,
    selectedAttempt: AssessmentAttempt?,
    auditLogs: List<AttemptAuditEntry>,
    isBusy: Boolean,
    onSelectClass: (String) -> Unit,
    onSeedPackages: () -> Unit,
    onSaveScheduleAndPolicy: (Boolean, Long?, Long?, Int, Boolean, Boolean) -> Unit,
    onSaveQuestionAndKey: (Question?, QuestionType, String, String, List<String>, String?, String, String?) -> Unit,
    onMoveQuestion: (String, Boolean) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onSelectAttemptForReview: (String) -> Unit,
    onGradeAndPublish: (AssessmentAttempt, Map<String, Int>, Map<String, String>, String, Boolean) -> Unit,
    onReopenRevision: (AssessmentAttempt, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var teacherSubTab by remember { mutableIntStateOf(0) }
    var editingQuestion by remember { mutableStateOf<Question?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Pemilih Kelas & Tombol Inisialisasi 4 Paket Asesmen Orisinal
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Kontrol Asesmen Kelas (Guru)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (classes.isEmpty()) {
                    Text(
                        text = "Anda belum memiliki kelas aktif. Buat kelas di tab Kelas terlebih dahulu agar soal & jadwal tersinkron ke Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        classes.forEach { cls ->
                            FilterChip(
                                selected = cls.id == selectedClass?.id,
                                onClick = { onSelectClass(cls.id) },
                                label = { Text("${cls.name} (${cls.studentCount} murid)") }
                            )
                        }
                    }
                    Button(
                        onClick = onSeedPackages,
                        enabled = !isBusy && selectedClass != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("seed_assessments_button")
                    ) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = "Siapkan paket soal", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (assessment.isDemoData) {
                                "Siapkan 4 Paket Asesmen Orisinal ke Kelas Ini"
                            } else {
                                "Reset / Sinkron Ulang 4 Paket Asesmen Orisinal"
                            }
                        )
                    }
                }
            }
        }

        TabRow(selectedTabIndex = teacherSubTab) {
            Tab(
                selected = teacherSubTab == 0,
                onClick = { teacherSubTab = 0 },
                text = { Text("Soal & Kunci") },
                modifier = Modifier.testTag("teacher_tab_questions")
            )
            Tab(
                selected = teacherSubTab == 1,
                onClick = { teacherSubTab = 1 },
                text = { Text("Jadwal") },
                modifier = Modifier.testTag("teacher_tab_schedule")
            )
            Tab(
                selected = teacherSubTab == 2,
                onClick = { teacherSubTab = 2 },
                text = { Text("Nilai & Audit (${attemptsForAssessment.size})") },
                modifier = Modifier.testTag("teacher_tab_grading")
            )
        }

        when (teacherSubTab) {
            0 -> TeacherQuestionsTab(
                assessment = assessment,
                questions = questions,
                answerKey = answerKey,
                isBusy = isBusy,
                onAddQuestion = { showCreateDialog = true },
                onEditQuestion = { editingQuestion = it },
                onMoveQuestion = onMoveQuestion,
                onDeleteQuestion = onDeleteQuestion
            )
            1 -> TeacherScheduleTab(
                assessment = assessment,
                isBusy = isBusy,
                onSaveSchedule = onSaveScheduleAndPolicy
            )
            2 -> TeacherGradingAndAuditTab(
                assessment = assessment,
                classMembers = classMembers,
                questions = questions,
                answerKey = answerKey,
                attempts = attemptsForAssessment,
                selectedAttempt = selectedAttempt,
                auditLogs = auditLogs,
                isBusy = isBusy,
                onSelectAttempt = onSelectAttemptForReview,
                onGradeAndPublish = onGradeAndPublish,
                onReopenRevision = onReopenRevision
            )
        }
    }

    if (showCreateDialog) {
        TeacherQuestionEditorDialog(
            existingQuestion = null,
            answerKey = answerKey,
            onDismiss = { showCreateDialog = false },
            onSave = onSaveQuestionAndKey
        )
    }

    editingQuestion?.let { q ->
        TeacherQuestionEditorDialog(
            existingQuestion = q,
            answerKey = answerKey,
            onDismiss = { editingQuestion = null },
            onSave = onSaveQuestionAndKey
        )
    }
}

@Composable
private fun TeacherQuestionsTab(
    assessment: Assessment,
    questions: List<Question>,
    answerKey: AssessmentAnswerKey?,
    isBusy: Boolean,
    onAddQuestion: () -> Unit,
    onEditQuestion: (Question) -> Unit,
    onMoveQuestion: (String, Boolean) -> Unit,
    onDeleteQuestion: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${assessment.title} (${questions.size} butir)",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "Target tipe ${assessment.type.labelId}: ${assessment.type.expectedMcCount} PG + ${assessment.type.expectedEssayCount} Uraian",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalButton(
                onClick = onAddQuestion,
                enabled = !isBusy && !assessment.isDemoData,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("add_question_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Tambah soal")
                Spacer(Modifier.width(4.dp))
                Text("Tambah Soal")
            }
        }

        questions.sortedBy { it.order }.forEachIndexed { idx, q ->
            val keyLetter = answerKey?.mcKeys?.get(q.id)
            val essayGuide = answerKey?.essayModelGuides?.get(q.id)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "#${q.order} • ${if (q.type == QuestionType.MULTIPLE_CHOICE) "Pilihan Ganda" else "Uraian (0–4)"}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row {
                            IconButton(
                                onClick = { onMoveQuestion(q.id, true) },
                                enabled = !isBusy && !assessment.isDemoData && idx > 0
                            ) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "Naikkan urutan")
                            }
                            IconButton(
                                onClick = { onMoveQuestion(q.id, false) },
                                enabled = !isBusy && !assessment.isDemoData && idx < questions.lastIndex
                            ) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "Turunkan urutan")
                            }
                            IconButton(
                                onClick = { onEditQuestion(q) },
                                enabled = !isBusy && !assessment.isDemoData
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit soal")
                            }
                            IconButton(
                                onClick = { onDeleteQuestion(q.id) },
                                enabled = !isBusy && !assessment.isDemoData
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus soal")
                            }
                        }
                    }
                    Text(text = q.prompt, style = MaterialTheme.typography.bodyMedium)
                    if (q.type == QuestionType.MULTIPLE_CHOICE) {
                        q.options.forEachIndexed { oIdx, optText ->
                            val letter = optionLabels.getOrElse(oIdx) { "?" }
                            val isKey = letter == keyLetter
                            Text(
                                text = "$letter. $optText" + if (isKey) "  [KUNCI GURU]" else "",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (isKey) FontWeight.Bold else FontWeight.Normal,
                                color = if (isKey) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        if (q.essayRubricText.isNotBlank()) {
                            Text(
                                text = "Rubrik 0–4: ${q.essayRubricText}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (!essayGuide.isNullOrBlank()) {
                            Text(
                                text = "Panduan Guru: $essayGuide",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeacherScheduleTab(
    assessment: Assessment,
    isBusy: Boolean,
    onSaveSchedule: (Boolean, Long?, Long?, Int, Boolean, Boolean) -> Unit
) {
    var published by remember(assessment.id, assessment.published) { mutableStateOf(assessment.published) }
    var timerEnabled by remember(assessment.id, assessment.timerEnabled) { mutableStateOf(assessment.timerEnabled) }
    var durationText by remember(assessment.id, assessment.durationMinutes) {
        mutableStateOf(assessment.durationMinutes.toString())
    }
    var allowRevision by remember(assessment.id, assessment.allowRevision) { mutableStateOf(assessment.allowRevision) }
    var openAtMillis by remember(assessment.id, assessment.openAtMillis) { mutableStateOf(assessment.openAtMillis) }
    var closeAtMillis by remember(assessment.id, assessment.closeAtMillis) { mutableStateOf(assessment.closeAtMillis) }

    val fmt = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID")) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Pengaturan Jadwal Buka/Tutup & Timer",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Terbitkan asesmen untuk murid", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = published, onCheckedChange = { published = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Aktifkan batas waktu pengerjaan", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = timerEnabled, onCheckedChange = { timerEnabled = it })
            }

            if (timerEnabled) {
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { ch -> durationText = ch.filter { it.isDigit() } },
                    label = { Text("Durasi Timer (menit)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Izinkan pembukaan revisi oleh guru", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = allowRevision, onCheckedChange = { allowRevision = it })
            }

            Text(
                text = "Jadwal Buka: ${openAtMillis?.let { fmt.format(Date(it)) } ?: "Langsung dibuka"}\n" +
                    "Jadwal Tutup: ${closeAtMillis?.let { fmt.format(Date(it)) } ?: "Tidak dibatasi"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    val now = System.currentTimeMillis()
                    openAtMillis = now - 60_000L
                    closeAtMillis = now + 7L * 24L * 3600_000L
                }) {
                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Buka 7 Hari")
                }
                OutlinedButton(onClick = {
                    val now = System.currentTimeMillis()
                    openAtMillis = now - 60_000L
                    closeAtMillis = now + 2L * 3600_000L
                }) {
                    Text("Buka 2 Jam")
                }
                OutlinedButton(onClick = {
                    openAtMillis = null
                    closeAtMillis = System.currentTimeMillis() - 60_000L
                }) {
                    Text("Tutup Sekarang")
                }
                OutlinedButton(onClick = {
                    openAtMillis = null
                    closeAtMillis = null
                }) {
                    Text("Reset Tanpa Batas")
                }
            }

            Button(
                onClick = {
                    onSaveSchedule(
                        published,
                        openAtMillis,
                        closeAtMillis,
                        durationText.toIntOrNull() ?: 30,
                        timerEnabled,
                        allowRevision
                    )
                },
                enabled = !isBusy && !assessment.isDemoData,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("save_schedule_button")
            ) {
                Text("Simpan Jadwal & Sinkron Peserta Kelas")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeacherGradingAndAuditTab(
    assessment: Assessment,
    classMembers: List<ClassMember>,
    questions: List<Question>,
    answerKey: AssessmentAnswerKey?,
    attempts: List<AssessmentAttempt>,
    selectedAttempt: AssessmentAttempt?,
    auditLogs: List<AttemptAuditEntry>,
    isBusy: Boolean,
    onSelectAttempt: (String) -> Unit,
    onGradeAndPublish: (AssessmentAttempt, Map<String, Int>, Map<String, String>, String, Boolean) -> Unit,
    onReopenRevision: (AssessmentAttempt, String) -> Unit
) {
    val students = classMembers.filter { it.role.name == "STUDENT" }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Ringkasan Pemantauan Peserta
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Pemantauan Peserta (${attempts.size} percobaan / ${students.size} murid)",
                    style = MaterialTheme.typography.titleSmall
                )
                if (students.isNotEmpty()) {
                    students.forEach { member ->
                        val att = attempts.firstOrNull { it.studentId == member.userId }
                        val statusLabel = when {
                            att == null -> "Belum memulai"
                            att.scorePublished -> "Terpublikasi (${att.totalScore})"
                            att.status == SubmissionStatus.GRADED -> "Dinilai (${att.totalScore}, Draf Guru)"
                            att.status == SubmissionStatus.SUBMITTED -> "Dikumpulkan (Siap dinilai)"
                            att.status == SubmissionStatus.NEEDS_REVISION -> "Menunggu revisi murid"
                            else -> "Sedang mengisi draf"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(member.displayName, style = MaterialTheme.typography.bodySmall)
                            if (att != null) {
                                FilterChip(
                                    selected = att.id == selectedAttempt?.id,
                                    onClick = { onSelectAttempt(att.id) },
                                    label = { Text(statusLabel) }
                                )
                            } else {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else if (attempts.isEmpty()) {
                    Text(
                        text = "Belum ada murid yang mengerjakan atau mengumpulkan asesmen ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        attempts.forEach { att ->
                            FilterChip(
                                selected = att.id == selectedAttempt?.id,
                                onClick = { onSelectAttempt(att.id) },
                                label = { Text("${att.studentName.ifBlank { att.studentId }} • ${att.status.labelId}") }
                            )
                        }
                    }
                }
            }
        }

        // Panel Penilaian Uraian 0-4 & Publikasi Skor + Jejak Audit
        if (selectedAttempt != null) {
            val essayQuestions = questions.filter { it.type == QuestionType.ESSAY }
            val mcQuestions = questions.filter { it.type == QuestionType.MULTIPLE_CHOICE }
            val rubricScores = remember(selectedAttempt.id, selectedAttempt.gradedAtMillis) {
                mutableStateMapOf<String, Int>().apply {
                    essayQuestions.forEach { eq ->
                        put(eq.id, selectedAttempt.essayRubricScores[eq.id] ?: 0)
                    }
                }
            }
            val essayFeedbacks = remember(selectedAttempt.id, selectedAttempt.gradedAtMillis) {
                mutableStateMapOf<String, String>().apply {
                    essayQuestions.forEach { eq ->
                        put(eq.id, selectedAttempt.essayFeedbacks[eq.id].orEmpty())
                    }
                }
            }
            var overallFeedback by remember(selectedAttempt.id, selectedAttempt.teacherFeedback) {
                mutableStateOf(selectedAttempt.teacherFeedback)
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Penilaian: ${selectedAttempt.studentName.ifBlank { selectedAttempt.studentId }}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Status: ${selectedAttempt.status.labelId} • PG Otomatis: ${selectedAttempt.mcAutoScore} (${selectedAttempt.mcCorrectCount}/${selectedAttempt.mcTotalQuestions} benar) • Total: ${selectedAttempt.totalScore}",
                        style = MaterialTheme.typography.labelMedium
                    )

                    if (mcQuestions.isNotEmpty()) {
                        Text("Ringkasan Jawaban PG (${mcQuestions.size} butir):", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            mcQuestions.forEachIndexed { idx, q ->
                                val ans = selectedAttempt.answers[q.id].orEmpty().ifBlank { "-" }
                                val expected = answerKey?.mcKeys?.get(q.id).orEmpty()
                                val isRight = expected.isNotBlank() && expected.equals(ans, ignoreCase = true)
                                Surface(
                                    color = if (isRight) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = "${idx + 1}:$ans${if (expected.isNotBlank()) "/$expected" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    essayQuestions.forEachIndexed { idx, eq ->
                        HorizontalDivider()
                        Text(
                            text = "Uraian ${idx + 1}: ${eq.prompt}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = selectedAttempt.answers[eq.id].orEmpty().ifBlank { "(Murid tidak mengisi jawaban uraian ini)" },
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Text("Skor Rubrik Guru (0–4):", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            (0..4).forEach { level ->
                                FilterChip(
                                    selected = (rubricScores[eq.id] ?: 0) == level,
                                    onClick = { rubricScores[eq.id] = level },
                                    label = { Text("$level") },
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("rubric_score_${eq.id}_$level")
                                )
                            }
                        }
                        OutlinedTextField(
                            value = essayFeedbacks[eq.id].orEmpty(),
                            onValueChange = { essayFeedbacks[eq.id] = it },
                            label = { Text("Catatan Uraian ${idx + 1}") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = overallFeedback,
                        onValueChange = { overallFeedback = it },
                        label = { Text("Umpan Balik Umum Guru") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onGradeAndPublish(
                                    selectedAttempt,
                                    rubricScores.toMap(),
                                    essayFeedbacks.toMap(),
                                    overallFeedback,
                                    false
                                )
                            },
                            enabled = !isBusy && !assessment.isDemoData,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("save_teacher_draft_grade_button")
                        ) {
                            Text("Hitung & Simpan Draf")
                        }
                        Button(
                            onClick = {
                                onGradeAndPublish(
                                    selectedAttempt,
                                    rubricScores.toMap(),
                                    essayFeedbacks.toMap(),
                                    overallFeedback,
                                    true
                                )
                            },
                            enabled = !isBusy && !assessment.isDemoData,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("publish_grade_button")
                        ) {
                            Icon(Icons.Default.Publish, contentDescription = "Publikasikan nilai", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Terbitkan Nilai")
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            onReopenRevision(
                                selectedAttempt,
                                overallFeedback.ifBlank { "Silakan perbaiki jawaban Anda sesuai arahan guru lalu kumpulkan kembali." }
                            )
                        },
                        enabled = !isBusy && !assessment.isDemoData,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("reopen_revision_button")
                    ) {
                        Icon(Icons.Default.LockOpen, contentDescription = "Buka revisi", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Buka Kesempatan Revisi Murid")
                    }

                    if (auditLogs.isNotEmpty()) {
                        HorizontalDivider()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.History, contentDescription = "Jejak audit", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Jejak Audit Penilaian (Abadi)", style = MaterialTheme.typography.titleSmall)
                        }
                        val fmt = SimpleDateFormat("dd MMM HH:mm:ss", Locale.forLanguageTag("id-ID"))
                        auditLogs.forEach { log ->
                            val timeLabel = if (log.timestampMillis > 0L) fmt.format(Date(log.timestampMillis)) else "Baru saja"
                            Text(
                                text = "• [$timeLabel] ${log.actorName} (${log.action}): ${log.details}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
