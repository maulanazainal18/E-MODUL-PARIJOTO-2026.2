package com.example.ui.assessment

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.User
import com.example.domain.model.UserRole
import java.io.OutputStreamWriter
import com.example.ui.common.AssessmentCard
import com.example.ui.common.DemoDataBadge
import com.example.ui.common.ErrorState
import com.example.ui.common.LoadingState
import com.example.ui.common.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssessmentHomeScreen(
    user: User,
    modifier: Modifier = Modifier,
    viewModel: AssessmentViewModel = hiltViewModel()
) {
    LaunchedEffect(user.id, user.role) {
        viewModel.bindUser(user)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val activeQuestionIndex by viewModel.activeQuestionIndex.collectAsStateWithLifecycle()
    val draftAnswers by viewModel.draftAnswers.collectAsStateWithLifecycle()
    val remainingSeconds by viewModel.remainingSeconds.collectAsStateWithLifecycle()
    val autoSaveLabel by viewModel.autoSaveLabel.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()

    val context = LocalContext.current
    var pendingCsvPayload by remember { mutableStateOf<Pair<String, String>?>(null) }
    val csvCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        val payload = pendingCsvPayload
        pendingCsvPayload = null
        if (uri != null && payload != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    OutputStreamWriter(stream, Charsets.UTF_8).use { writer ->
                        writer.write(payload.second)
                    }
                } ?: error("Tidak dapat membuka berkas tujuan.")
            }.onSuccess {
                viewModel.logReportExported(payload.first)
            }.onFailure { err ->
                viewModel.reportActionError(
                    "Gagal menulis laporan CSV: ${err.localizedMessage ?: "Periksa ruang penyimpanan perangkat."}"
                )
            }
        }
    }

    var topTab by remember { mutableIntStateOf(0) }

    when (val current = state) {
        is UiState.Loading -> LoadingState("Memuat sistem asesmen E-Modul Parijoto...", modifier)
        is UiState.Error -> ErrorState(message = current.message, modifier = modifier)
        is UiState.Empty -> Unit
        is UiState.Success -> {
            val data = current.data
            val selectedAssessment = data.selectedAssessment
            val attemptsForSelected = if (selectedAssessment != null) {
                data.attempts.filter { it.assessmentId == selectedAssessment.id }
            } else emptyList()

            Column(modifier = modifier.fillMaxSize()) {
                ScrollableTabRow(selectedTabIndex = topTab, edgePadding = 12.dp) {
                    Tab(
                        selected = topTab == 0,
                        onClick = { topTab = 0 },
                        text = { Text("Pengetahuan") },
                        modifier = Modifier.testTag("assessment_knowledge_tab")
                    )
                    Tab(
                        selected = topTab == 1,
                        onClick = { topTab = 1 },
                        text = { Text("Keterampilan & Sikap") },
                        modifier = Modifier.testTag("assessment_skills_attitude_tab")
                    )
                    Tab(
                        selected = topTab == 2,
                        onClick = { topTab = 2 },
                        text = { Text("Proyek & Refleksi") },
                        modifier = Modifier.testTag("assessment_project_reflection_tab")
                    )
                    Tab(
                        selected = topTab == 3,
                        onClick = { topTab = 3 },
                        text = { Text("Rekap & Bobot") },
                        modifier = Modifier.testTag("assessment_recap_tab")
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (user.role == UserRole.TEACHER) {
                                        "Asesmen, Keterampilan & Rekap Guru"
                                    } else {
                                        "Asesmen & Proyek Parijoto"
                                    },
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Text(
                                    text = if (user.role == UserRole.TEACHER) {
                                        "Kelola soal, rubrik 1–4 keterampilan, observasi sikap, proyek kampanye, dan rekap kelas."
                                    } else {
                                        "Kerjakan tes pengetahuan, kampanye digital pelestarian Parijoto, dan refleksi individu."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (data.isUsingDemoData) {
                                DemoDataBadge()
                            }
                        }
                    }

                    if (user.role == UserRole.TEACHER && data.classes.isNotEmpty() && topTab != 0) {
                        item {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                data.classes.forEach { cls ->
                                    FilterChip(
                                        selected = cls.id == data.selectedClass?.id,
                                        onClick = { viewModel.selectClass(cls.id) },
                                        label = { Text("${cls.name} (${cls.classCode})") },
                                        modifier = Modifier.testTag("stage7_select_class_${cls.id}")
                                    )
                                }
                            }
                        }
                    }

                    actionMessage?.let { msg ->
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(msg, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    TextButton(onClick = viewModel::clearFeedbackMessages) { Text("Tutup") }
                                }
                            }
                        }
                    }

                    actionError?.let { err ->
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(err, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    TextButton(onClick = viewModel::clearFeedbackMessages) { Text("Tutup") }
                                }
                            }
                        }
                    }

                    if (user.role == UserRole.STUDENT && pendingSyncCount > 0) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("assessment_pending_sync_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$pendingSyncCount draf jawaban asesmen tersimpan lokal menunggu sinkronisasi.",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = viewModel::syncPendingAssessmentDrafts,
                                        enabled = !isBusy,
                                        modifier = Modifier.testTag("assessment_sync_pending_button")
                                    ) {
                                        Text("Sinkronkan")
                                    }
                                }
                            }
                        }
                    }

                    when (topTab) {
                        0 -> {
                            item {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    data.assessments.forEach { itemAssess ->
                                        FilterChip(
                                            selected = itemAssess.id == selectedAssessment?.id,
                                            onClick = { viewModel.selectAssessment(itemAssess.id) },
                                            label = {
                                                Text(
                                                    "${itemAssess.type.labelId} (${itemAssess.multipleChoiceCount} PG" +
                                                        if (itemAssess.essayCount > 0) " + ${itemAssess.essayCount} Uraian)" else ")"
                                                )
                                            },
                                            modifier = Modifier.testTag("select_assessment_${itemAssess.type.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            if (selectedAssessment != null) {
                                item {
                                    AssessmentCard(assessment = selectedAssessment, onClick = {})
                                }
                                item {
                                    if (user.role == UserRole.TEACHER) {
                                        TeacherAssessmentManagerSection(
                                            classes = data.classes,
                                            selectedClass = data.selectedClass,
                                            classMembers = data.classMembers,
                                            assessment = selectedAssessment,
                                            questions = data.questions,
                                            answerKey = data.teacherAnswerKey,
                                            attemptsForAssessment = attemptsForSelected,
                                            selectedAttempt = data.selectedAttemptForReview,
                                            auditLogs = data.attemptAuditLogs,
                                            isBusy = isBusy,
                                            onSelectClass = viewModel::selectClass,
                                            onSeedPackages = viewModel::seedOriginalAssessmentsForClass,
                                            onSaveScheduleAndPolicy = viewModel::saveScheduleAndPolicy,
                                            onSaveQuestionAndKey = viewModel::saveQuestionAndKey,
                                            onMoveQuestion = viewModel::moveQuestion,
                                            onDeleteQuestion = viewModel::deleteQuestion,
                                            onSelectAttemptForReview = viewModel::selectAttemptForReview,
                                            onGradeAndPublish = viewModel::gradeAndPublishAttempt,
                                            onReopenRevision = viewModel::reopenAttemptForRevision
                                        )
                                    } else {
                                        StudentAssessmentRunnerSection(
                                            assessment = selectedAssessment,
                                            questions = data.questions,
                                            attempt = data.studentAttemptForSelected,
                                            auditLogs = data.attemptAuditLogs,
                                            draftAnswers = draftAnswers,
                                            activeQuestionIndex = activeQuestionIndex,
                                            remainingSeconds = remainingSeconds,
                                            autoSaveLabel = autoSaveLabel,
                                            canEdit = viewModel.canStudentEdit(selectedAssessment, data.studentAttemptForSelected),
                                            isBusy = isBusy,
                                            onSelectQuestionIndex = { idx ->
                                                viewModel.selectQuestionIndex(idx, data.questions.size)
                                            },
                                            onUpdateAnswer = viewModel::updateStudentAnswer,
                                            onSaveDraftNow = viewModel::saveDraftNow,
                                            onSubmitFinal = viewModel::submitFinalAttempt
                                        )
                                    }
                                }
                            }
                        }

                        1 -> {
                            item {
                                if (user.role == UserRole.TEACHER) {
                                    TeacherSkillAndAttitudeSection(
                                        classMembers = data.classMembers,
                                        skillAssessments = data.skillAssessments,
                                        attitudeObservations = data.attitudeObservations,
                                        isBusy = isBusy,
                                        onSaveSkillAssessment = viewModel::saveSkillAssessment,
                                        onSaveAttitudeObservation = viewModel::saveAttitudeObservation
                                    )
                                } else {
                                    StudentSkillAndAttitudeSection(
                                        skillAssessment = data.skillAssessments.firstOrNull { it.studentId == user.id },
                                        attitudeObservation = data.attitudeObservations.firstOrNull { it.studentId == user.id }
                                    )
                                }
                            }

                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(
                                            text = "Rubrik Penilaian Uraian Pengetahuan (Skor 0–4)",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        data.rubricCriteria.forEach { criterion ->
                                            Text(
                                                text = "${criterion.label}: ${criterion.descriptor}",
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.padding(bottom = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            item {
                                if (user.role == UserRole.TEACHER) {
                                    TeacherDigitalProjectReviewSection(
                                        digitalProjects = data.digitalProjects,
                                        isBusy = isBusy,
                                        onReviewProject = viewModel::reviewDigitalProject
                                    )
                                } else {
                                    StudentCampaignAndReflectionSection(
                                        project = data.digitalProjects.firstOrNull { it.studentId == user.id },
                                        reflection = data.reflections.firstOrNull { it.studentId == user.id },
                                        uploadedCampaignPath = data.uploadedCampaignPath,
                                        hasClassJoined = data.selectedClass != null,
                                        isBusy = isBusy,
                                        onUploadMedia = viewModel::uploadCampaignMedia,
                                        onUploadRejected = viewModel::reportActionError,
                                        onSaveOrSubmitProject = viewModel::saveOrSubmitDigitalProject,
                                        onSubmitReflection = viewModel::submitIndividualReflection
                                    )
                                }
                            }
                            if (user.role == UserRole.TEACHER) {
                                item {
                                    TeacherReflectionsListCard(
                                        reflections = data.reflections,
                                        classMembers = data.classMembers
                                    )
                                }
                            }
                        }

                        else -> {
                            item {
                                if (user.role == UserRole.TEACHER) {
                                    TeacherRecapAndWeightSection(
                                        weightConfig = data.gradeWeightConfig,
                                        recapRows = data.classRecapRows,
                                        isBusy = isBusy,
                                        onSaveWeightConfig = viewModel::saveGradeWeightConfig,
                                        onSaveStudentRecapNote = viewModel::saveStudentRecapNote,
                                        onExportCsvReport = {
                                            val report = viewModel.buildClassCsvReport()
                                            if (report != null) {
                                                pendingCsvPayload = report
                                                csvCreateLauncher.launch(report.first)
                                            }
                                        }
                                    )
                                } else {
                                    StudentRecapSummarySection(
                                        recap = data.studentRecapRow,
                                        weightConfig = data.gradeWeightConfig
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

