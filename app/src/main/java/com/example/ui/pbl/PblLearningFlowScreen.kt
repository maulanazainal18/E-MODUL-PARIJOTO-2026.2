package com.example.ui.pbl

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.PBLPhaseStatus
import com.example.domain.model.PBLPhaseType
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.ui.common.DemoDataBadge
import com.example.ui.common.ErrorState
import com.example.ui.common.LoadingState
import com.example.ui.common.PBLPhaseCard
import com.example.ui.common.ProgressIndicator
import com.example.ui.common.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PblLearningFlowScreen(
    user: User,
    onOpenRelatedMaterial: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: PblViewModel = hiltViewModel()
) {
    LaunchedEffect(user.id) {
        viewModel.bindUser(user)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedPhaseType by viewModel.selectedPhase.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()
    val uploadedPaths by viewModel.uploadedEvidenceByActivity.collectAsStateWithLifecycle()

    var teacherModeTab by remember(user.id) { mutableIntStateOf(0) }

    when (val current = state) {
        is UiState.Loading -> LoadingState("Memuat alur 5 fase PBL...", modifier)
        is UiState.Error -> ErrorState(message = current.message, modifier = modifier)
        is UiState.Empty -> Unit
        is UiState.Success -> {
            val data = current.data
            val activePhase = data.phases.firstOrNull { it.phaseType == selectedPhaseType }
                ?: data.phases.first()
            val isTeacher = user.role == UserRole.TEACHER
            val isTeacherPreview = isTeacher && teacherModeTab == 1

            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .testTag("pbl_learning_flow_screen"),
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
                                text = "Mesin Pembelajaran 5 Fase PBL",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = if (data.selectedClass != null) {
                                    "Kelas ${data.selectedClass.name} • Prasyarat: ${data.classConfig.prerequisiteMode.labelId}"
                                } else {
                                    "Problem Based Learning • Etnosains Parijoto Muria"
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

                if (!actionMessage.isNullOrBlank()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pbl_action_message_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = actionMessage!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { viewModel.clearMessage() }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Tutup pesan"
                                    )
                                }
                            }
                        }
                    }
                }

                if (!isTeacher && pendingSyncCount > 0) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pbl_pending_sync_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$pendingSyncCount draf E-LKM tersimpan lokal menunggu sinkronisasi ke guru.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = { viewModel.syncPendingDrafts() },
                                    enabled = !isBusy,
                                    modifier = Modifier.testTag("pbl_sync_pending_button")
                                ) {
                                    Text("Sinkronkan")
                                }
                            }
                        }
                    }
                }

                if (isTeacher) {
                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = teacherModeTab == 0,
                                onClick = { teacherModeTab = 0 },
                                label = { Text("Dashboard Review Guru") },
                                modifier = Modifier.testTag("teacher_tab_review")
                            )
                            FilterChip(
                                selected = teacherModeTab == 1,
                                onClick = { teacherModeTab = 1 },
                                label = { Text("Pratinjau 5 Fase Murid") },
                                modifier = Modifier.testTag("teacher_tab_preview")
                            )
                        }
                    }
                }

                if (isTeacher && teacherModeTab == 0) {
                    item {
                        TeacherPblReviewSection(
                            data = data,
                            isBusy = isBusy,
                            onSelectClass = { viewModel.selectClass(it) },
                            onUpdatePrerequisiteMode = { mode ->
                                viewModel.updatePrerequisiteMode(
                                    user = user,
                                    selectedClass = data.selectedClass,
                                    currentConfig = data.classConfig,
                                    newMode = mode
                                )
                            },
                            onUpdateDatasetConfig = { datasetId, validated ->
                                viewModel.updatePhase3DatasetConfig(
                                    user = user,
                                    selectedClass = data.selectedClass,
                                    currentConfig = data.classConfig,
                                    datasetId = datasetId,
                                    evaluationValidated = validated
                                )
                            },
                            onReviewSubmission = { sub, approve, feedback ->
                                viewModel.reviewStudentSubmission(
                                    user = user,
                                    submission = sub,
                                    approve = approve,
                                    feedback = feedback,
                                    prerequisiteMode = data.classConfig.prerequisiteMode
                                )
                            },
                            onReviewPhaseDirectly = { prog, phase, approve, comment ->
                                viewModel.reviewPhaseDirectly(
                                    user = user,
                                    progress = prog,
                                    phaseType = phase,
                                    approve = approve,
                                    comment = comment,
                                    prerequisiteMode = data.classConfig.prerequisiteMode
                                )
                            }
                        )
                    }
                } else {
                    if (!isTeacher && data.userClasses.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "Anda belum bergabung ke kelas. Buka tab Kelas dan masukkan kode kelas dari guru agar jawaban 5 fase PBL tersimpan.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    } else if (!isTeacher && data.userClasses.size > 1) {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(data.userClasses, key = { it.id }) { cls ->
                                    FilterChip(
                                        selected = cls.id == data.selectedClass?.id,
                                        onClick = { viewModel.selectClass(cls.id) },
                                        label = { Text(cls.name) }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        ProgressIndicator(
                            label = "Progres Keseluruhan 5 Fase PBL",
                            progressPercent = data.progress.completionPercent,
                            subtitle = "Fase aktif saat ini: ${data.progress.currentPhase.title}" +
                                if (!data.progress.teacherComment.isNullOrBlank()) {
                                    "\nCatatan guru: ${data.progress.teacherComment}"
                                } else ""
                        )
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(data.phases, key = { it.id }) { phase ->
                                val isLocked = !isTeacherPreview && phase.status == PBLPhaseStatus.LOCKED
                                FilterChip(
                                    selected = phase.phaseType == selectedPhaseType,
                                    onClick = { viewModel.selectPhase(phase.phaseType) },
                                    leadingIcon = if (isLocked) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = "Terkunci"
                                            )
                                        }
                                    } else null,
                                    label = {
                                        Text("Fase ${phase.order}: ${phase.phaseType.shortTitle} (${phase.status.labelId})")
                                    },
                                    modifier = Modifier.testTag("pbl_phase_chip_${phase.order}")
                                )
                            }
                        }
                    }

                    item {
                        PBLPhaseCard(
                            phase = activePhase,
                            onClick = {}
                        )
                    }

                    item {
                        OpenRelatedMaterialCard(
                            phaseType = activePhase.phaseType,
                            onOpenRelatedMaterial = onOpenRelatedMaterial
                        )
                    }

                    item {
                        if (!isTeacherPreview && activePhase.status == PBLPhaseStatus.LOCKED) {
                            LockedPhaseNoticeCard(
                                phase = activePhase,
                                prerequisiteLabel = data.classConfig.prerequisiteMode.labelId,
                                onOpenRelatedMaterial = onOpenRelatedMaterial
                            )
                        } else {
                            when (activePhase.phaseType) {
                                PBLPhaseType.ORIENTATION -> {
                                    val sub = data.submissions.firstOrNull {
                                        it.phaseType == PBLPhaseType.ORIENTATION
                                    }
                                    PblPhase1OrientationSection(
                                        phaseStatus = activePhase.status,
                                        existingSubmission = sub,
                                        isBusy = isBusy,
                                        isTeacherPreview = isTeacherPreview,
                                        onSaveOrSubmit = { probId, initQ, initHyp, duration, submit ->
                                            viewModel.saveStudentPhaseWork(
                                                user = user,
                                                selectedClass = data.selectedClass,
                                                activeGroup = data.activeStudentGroup,
                                                currentProgress = data.progress,
                                                prerequisiteMode = data.classConfig.prerequisiteMode,
                                                phaseType = PBLPhaseType.ORIENTATION,
                                                activityId = "act_1_1",
                                                title = "Orientasi Masalah Etnosains Parijoto",
                                                summary = probId,
                                                workDurationSeconds = duration,
                                                structuredResponses = mapOf(
                                                    "problemIdentification" to probId,
                                                    "initialQuestions" to initQ,
                                                    "initialHypothesis" to initHyp
                                                ),
                                                submit = submit
                                            )
                                        }
                                    )
                                }

                                PBLPhaseType.ORGANIZATION -> {
                                    val sub = data.submissions.firstOrNull {
                                        it.phaseType == PBLPhaseType.ORGANIZATION
                                    }
                                    PblPhase2OrganizationSection(
                                        phaseStatus = activePhase.status,
                                        activeGroup = data.activeStudentGroup,
                                        existingSubmission = sub,
                                        isBusy = isBusy,
                                        isTeacherPreview = isTeacherPreview,
                                        onSaveOrSubmit = { roles, q, needed, plan, readiness, submit ->
                                            viewModel.saveStudentPhaseWork(
                                                user = user,
                                                selectedClass = data.selectedClass,
                                                activeGroup = data.activeStudentGroup,
                                                currentProgress = data.progress,
                                                prerequisiteMode = data.classConfig.prerequisiteMode,
                                                phaseType = PBLPhaseType.ORGANIZATION,
                                                activityId = "act_2_1",
                                                title = "Rencana Penyelidikan Kelompok",
                                                summary = plan,
                                                structuredResponses = mapOf(
                                                    "memberRoles" to roles,
                                                    "investigationQuestions" to q,
                                                    "neededInformation" to needed,
                                                    "workPlan" to plan,
                                                    "groupReadinessStatus" to readiness
                                                ),
                                                submit = submit
                                            )
                                        }
                                    )
                                }

                                PBLPhaseType.INVESTIGATION -> {
                                    val sub = data.submissions.firstOrNull {
                                        it.phaseType == PBLPhaseType.INVESTIGATION
                                    }
                                    PblPhase3InvestigationSection(
                                        phaseStatus = activePhase.status,
                                        activeDataset = data.activeDataset,
                                        existingSubmission = sub,
                                        isBusy = isBusy,
                                        isTeacherPreview = isTeacherPreview,
                                        onSaveOrSubmit = { canopy, density, humidity, causal, validity, submit ->
                                            viewModel.saveStudentPhaseWork(
                                                user = user,
                                                selectedClass = data.selectedClass,
                                                activeGroup = data.activeStudentGroup,
                                                currentProgress = data.progress,
                                                prerequisiteMode = data.classConfig.prerequisiteMode,
                                                phaseType = PBLPhaseType.INVESTIGATION,
                                                activityId = "act_3_1",
                                                title = "Penyelidikan Data Mikroklimat & Ekofisiologi",
                                                summary = causal,
                                                dataset = data.activeDataset,
                                                structuredResponses = mapOf(
                                                    "canopyTrendAnalysis" to canopy,
                                                    "densityTrendAnalysis" to density,
                                                    "humidityTrendAnalysis" to humidity,
                                                    "causalPhysiologyAnalysis" to causal,
                                                    "evidenceValidityEvaluation" to validity
                                                ),
                                                submit = submit
                                            )
                                        }
                                    )
                                }

                                PBLPhaseType.PRESENTATION -> {
                                    val cer1 = data.submissions.firstOrNull {
                                        it.activityId == "act_4_cer_etnosains"
                                    }
                                    val cer2 = data.submissions.firstOrNull {
                                        it.activityId == "act_4_cer_konservasi"
                                    }
                                    PblPhase4PresentationSection(
                                        phaseStatus = activePhase.status,
                                        activeGroup = data.activeStudentGroup,
                                        cer1Submission = cer1,
                                        cer2Submission = cer2,
                                        uploadedPaths = uploadedPaths,
                                        isBusy = isBusy,
                                        isTeacherPreview = isTeacherPreview,
                                        onUploadAttachment = { activityId, bytes, fileName, mime ->
                                            viewModel.uploadEvidenceBytes(
                                                user = user,
                                                selectedClass = data.selectedClass,
                                                activityId = activityId,
                                                bytes = bytes,
                                                fileName = fileName,
                                                contentType = mime
                                            )
                                        },
                                        onUploadRejected = viewModel::reportUploadRejected,
                                        onSaveOrSubmitDualCer = { c1, e1, r1, p1, c2, e2, r2, p2, link, notes, submit ->
                                            viewModel.savePhase4DualCer(
                                                user = user,
                                                selectedClass = data.selectedClass,
                                                activeGroup = data.activeStudentGroup,
                                                currentProgress = data.progress,
                                                prerequisiteMode = data.classConfig.prerequisiteMode,
                                                cer1Claim = c1,
                                                cer1Evidence = e1,
                                                cer1Reasoning = r1,
                                                cer1EvidencePath = p1,
                                                cer2Claim = c2,
                                                cer2Evidence = e2,
                                                cer2Reasoning = r2,
                                                cer2EvidencePath = p2,
                                                presentationLink = link,
                                                collaborationNotes = notes,
                                                submit = submit
                                            )
                                        }
                                    )
                                }

                                PBLPhaseType.EVALUATION -> {
                                    val sub = data.submissions.firstOrNull {
                                        it.phaseType == PBLPhaseType.EVALUATION
                                    }
                                    PblPhase5EvaluationSection(
                                        phaseStatus = activePhase.status,
                                        existingSubmission = sub,
                                        isBusy = isBusy,
                                        isTeacherPreview = isTeacherPreview,
                                        onSaveOrSubmit = { synthesis, insight, concreteStep, commitment, submit ->
                                            val personalCombined = buildString {
                                                append("Wawasan utama: ").append(insight.trim())
                                                append("\nLangkah konkret: ").append(concreteStep.trim())
                                            }
                                            viewModel.saveStudentPhaseWork(
                                                user = user,
                                                selectedClass = data.selectedClass,
                                                activeGroup = data.activeStudentGroup,
                                                currentProgress = data.progress,
                                                prerequisiteMode = data.classConfig.prerequisiteMode,
                                                phaseType = PBLPhaseType.EVALUATION,
                                                activityId = "act_5_1",
                                                title = "Kesimpulan Akhir & Refleksi Pelestarian Muria",
                                                summary = synthesis,
                                                structuredResponses = mapOf(
                                                    "synthesisSummary" to synthesis,
                                                    "insightReflection" to insight,
                                                    "concreteStepReflection" to concreteStep,
                                                    "realActionCommitment" to commitment
                                                ),
                                                submit = submit,
                                                reflectionData = Triple(
                                                    synthesis,
                                                    personalCombined,
                                                    commitment
                                                )
                                            )
                                        }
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
