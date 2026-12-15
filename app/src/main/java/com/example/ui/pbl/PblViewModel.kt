package com.example.ui.pbl

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.demo.DemoParijotoData
import com.example.data.demo.PblCurriculumCatalog
import com.example.data.local.InMemoryDraftKeyValueStore
import com.example.data.local.LocalPblDraft
import com.example.data.local.OfflineDraftStore
import com.example.data.remote.unwrapFirestoreError
import com.example.data.repository.FirebaseStorageRepository
import com.example.domain.model.ActivitySubmission
import com.example.domain.model.ClassMember
import com.example.domain.model.ClassRoom
import com.example.domain.model.MicroclimateDataset
import com.example.domain.model.PBLPhase
import com.example.domain.model.PBLPhaseStatus
import com.example.domain.model.PBLPhaseType
import com.example.domain.model.PBLProgress
import com.example.domain.model.PblClassConfig
import com.example.domain.model.PblPrerequisiteMode
import com.example.domain.model.PblStateMachine
import com.example.domain.model.StudentReflection
import com.example.domain.model.StudyGroup
import com.example.domain.model.SubmissionStatus
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.domain.repository.PblRepository
import com.example.domain.repository.SchoolClassRepository
import com.example.domain.repository.StorageRepository
import com.example.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PblFlowUiData(
    val userClasses: List<ClassRoom>,
    val selectedClass: ClassRoom?,
    val classConfig: PblClassConfig,
    val activeDataset: MicroclimateDataset,
    val availableDatasets: List<MicroclimateDataset>,
    val phases: List<PBLPhase>,
    val progress: PBLProgress,
    val classProgressList: List<PBLProgress>,
    val classGroups: List<StudyGroup>,
    val classMembers: List<ClassMember>,
    val activeStudentGroup: StudyGroup?,
    val submissions: List<ActivitySubmission>,
    val isUsingDemoData: Boolean
)

@HiltViewModel
class PblViewModel @Inject constructor(
    private val pblRepository: PblRepository,
    private val schoolClassRepository: SchoolClassRepository,
    private val storageRepository: StorageRepository,
    private val offlineDraftStore: OfflineDraftStore
) : ViewModel() {

    constructor(
        pblRepository: PblRepository,
        schoolClassRepository: SchoolClassRepository,
        storageRepository: StorageRepository
    ) : this(
        pblRepository = pblRepository,
        schoolClassRepository = schoolClassRepository,
        storageRepository = storageRepository,
        offlineDraftStore = OfflineDraftStore(InMemoryDraftKeyValueStore())
    )

    private val activeUser = MutableStateFlow<User?>(null)
    private val selectedClassIdOverride = MutableStateFlow<String?>(null)

    private val _selectedPhase = MutableStateFlow(PBLPhaseType.ORIENTATION)
    val selectedPhase: StateFlow<PBLPhaseType> = _selectedPhase.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _pendingSyncCount = MutableStateFlow(0)
    val pendingSyncCount: StateFlow<Int> = _pendingSyncCount.asStateFlow()

    private val localDraftRevision = MutableStateFlow(0)

    private val _uploadedEvidenceByActivity = MutableStateFlow<Map<String, String>>(emptyMap())
    val uploadedEvidenceByActivity: StateFlow<Map<String, String>> =
        _uploadedEvidenceByActivity.asStateFlow()

    fun bindUser(user: User) {
        if (activeUser.value?.id != user.id) {
            activeUser.value = user
            selectedClassIdOverride.value = null
            _uploadedEvidenceByActivity.value = emptyMap()
            _pendingSyncCount.value = offlineDraftStore.getPendingPblDrafts(user.id).size
            localDraftRevision.value += 1
        }
    }

    fun reportUploadRejected(reason: String) {
        _actionMessage.value = reason
    }

    fun selectClass(classId: String) {
        selectedClassIdOverride.value = classId
    }

    fun selectPhase(phaseType: PBLPhaseType) {
        _selectedPhase.value = phaseType
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val userClassesFlow = activeUser.flatMapLatest { user ->
        if (user == null || user.id.isBlank()) {
            flowOf(emptyList())
        } else {
            schoolClassRepository.observeClasses(user.id, user.role)
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    if (root is CancellationException) throw root
                    emit(emptyList())
                }
        }
    }

    private val selectedClassFlow = combine(
        userClassesFlow,
        selectedClassIdOverride
    ) { classes, overrideId ->
        classes.firstOrNull { it.id == overrideId } ?: classes.firstOrNull()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val classConfigFlow = selectedClassFlow.flatMapLatest { cls ->
        if (cls == null) {
            flowOf<PblClassConfig?>(null)
        } else {
            pblRepository.observeClassConfig(cls.id)
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    if (root is CancellationException) throw root
                    emit(null)
                }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val classGroupsFlow = combine(activeUser, selectedClassFlow) { user, cls ->
        user to cls
    }.flatMapLatest { (user, cls) ->
        if (user == null || cls == null) {
            flowOf(emptyList())
        } else {
            schoolClassRepository.observeStudyGroups(cls.id, user.id, user.role)
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    if (root is CancellationException) throw root
                    emit(emptyList())
                }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val classMembersFlow = combine(activeUser, selectedClassFlow) { user, cls ->
        user to cls
    }.flatMapLatest { (user, cls) ->
        if (user == null || user.role != UserRole.TEACHER || cls == null) {
            flowOf(emptyList())
        } else {
            schoolClassRepository.observeClassMembers(cls.id, user.id, user.role)
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    if (root is CancellationException) throw root
                    emit(emptyList())
                }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val studentProgressFlow = activeUser.flatMapLatest { user ->
        if (user == null || user.role != UserRole.STUDENT) {
            flowOf(null)
        } else {
            pblRepository.observeStudentProgress(user.id, DemoParijotoData.demoModule.id)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val teacherProgressListFlow = combine(activeUser, selectedClassFlow) { user, cls ->
        user to cls
    }.flatMapLatest { (user, cls) ->
        if (user == null || user.role != UserRole.TEACHER || cls == null) {
            flowOf(emptyList())
        } else {
            pblRepository.observeTeacherClassProgress(user.id, cls.id)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val submissionsFlow = activeUser.flatMapLatest { user ->
        if (user == null) {
            flowOf(emptyList())
        } else {
            pblRepository.observeSubmissions(user.id, user.role, DemoParijotoData.demoModule.id)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<UiState<PblFlowUiData>> = activeUser.flatMapLatest { user ->
        if (user == null || user.id.isBlank()) {
            flowOf(UiState.Loading)
        } else {
            val baseClassFlow = combine(
                userClassesFlow,
                selectedClassFlow,
                classConfigFlow,
                classGroupsFlow,
                classMembersFlow
            ) { classes, selectedCls, rawConfig, groups, members ->
                BaseClassSnapshot(classes, selectedCls, rawConfig, groups, members)
            }

            combine(
                baseClassFlow,
                studentProgressFlow,
                teacherProgressListFlow,
                submissionsFlow,
                localDraftRevision
            ) { classSnap, liveStudentProgress, liveTeacherProgressList, allSubmissions, _ ->
                val selectedCls = classSnap.selectedClass
                val resolvedConfig = classSnap.rawConfig ?: PblClassConfig(
                    classId = selectedCls?.id.orEmpty(),
                    teacherId = selectedCls?.teacherId.orEmpty(),
                    moduleId = DemoParijotoData.demoModule.id,
                    prerequisiteMode = PblPrerequisiteMode.REQUIRE_TEACHER_APPROVAL,
                    activePhase3DatasetId = PblCurriculumCatalog.DATASET_ELKM_AKTIVITAS_2.id,
                    evaluationDatasetValidated = false
                )

                val availableDatasets = PblCurriculumCatalog.allPhase3Datasets.map { dataset ->
                    if (dataset.id == PblCurriculumCatalog.DATASET_EVALUASI_TERPISAH.id) {
                        dataset.copy(isValidatedByTeacher = resolvedConfig.evaluationDatasetValidated)
                    } else {
                        dataset
                    }
                }
                val activeDataset = availableDatasets.firstOrNull {
                    it.id == resolvedConfig.activePhase3DatasetId
                } ?: availableDatasets.first()

                val baseSubmissions = if (selectedCls != null) {
                    allSubmissions.filter { it.classId == selectedCls.id }
                } else {
                    allSubmissions
                }
                val pendingLocal = if (user.role == UserRole.STUDENT) {
                    offlineDraftStore.getPendingPblDrafts(user.id)
                        .filter { selectedCls == null || it.classId == selectedCls.id }
                } else emptyList()
                val classSubmissions = if (pendingLocal.isEmpty()) {
                    baseSubmissions
                } else {
                    val mergedByActivity = baseSubmissions.associateBy { it.activityId }.toMutableMap()
                    pendingLocal.forEach { draft ->
                        val remote = mergedByActivity[draft.activityId]
                        val phaseEnum = runCatching { PBLPhaseType.valueOf(draft.phaseTypeName) }
                            .getOrDefault(PBLPhaseType.ORIENTATION)
                        if (remote == null || remote.status != SubmissionStatus.GRADED) {
                            mergedByActivity[draft.activityId] = ActivitySubmission(
                                id = "${user.id}_${draft.moduleId}_${draft.activityId}",
                                studentId = user.id,
                                teacherId = selectedCls?.teacherId.orEmpty(),
                                groupId = remote?.groupId,
                                classId = draft.classId,
                                moduleId = draft.moduleId,
                                phaseType = phaseEnum,
                                activityId = draft.activityId,
                                title = draft.title,
                                contentSummary = draft.summary,
                                evidenceStoragePath = draft.evidenceStoragePath,
                                claimText = draft.claim,
                                evidenceText = draft.evidence,
                                reasoningText = draft.reasoning,
                                presentationLink = draft.presentationLink,
                                datasetId = draft.datasetId,
                                datasetSourceSection = draft.datasetSourceSection,
                                datasetSourcePage = draft.datasetSourcePage,
                                workDurationSeconds = draft.workDurationSeconds,
                                structuredResponses = draft.structuredResponses,
                                status = if (draft.submitRequested) SubmissionStatus.SUBMITTED else SubmissionStatus.DRAFT
                            )
                        }
                    }
                    mergedByActivity.values.toList()
                }

                val activeStudentGroup = if (user.role == UserRole.STUDENT) {
                    classSnap.groups.firstOrNull { user.id in it.memberIds }
                } else {
                    null
                }

                val isTeacherMode = user.role == UserRole.TEACHER
                val useDemo = !isTeacherMode && selectedCls == null && liveStudentProgress == null

                val effectiveProgress = if (isTeacherMode) {
                    val unlockedForTeacher = PblStateMachine.orderedPhases.associateWith {
                        PBLPhaseStatus.AVAILABLE
                    }
                    PBLProgress(
                        id = "${user.id}_preview",
                        studentId = user.id,
                        teacherId = user.id,
                        classId = selectedCls?.id.orEmpty(),
                        moduleId = DemoParijotoData.demoModule.id,
                        studentName = user.displayName,
                        currentPhase = _selectedPhase.value,
                        phaseStatuses = unlockedForTeacher,
                        completionPercent = 100,
                        isDemoData = false
                    )
                } else {
                    val baseProgress = liveStudentProgress ?: PBLProgress(
                        id = "${user.id}_${DemoParijotoData.demoModule.id}",
                        studentId = user.id,
                        teacherId = selectedCls?.teacherId.orEmpty(),
                        classId = selectedCls?.id.orEmpty(),
                        moduleId = DemoParijotoData.demoModule.id,
                        studentName = user.displayName,
                        groupId = activeStudentGroup?.id,
                        groupName = activeStudentGroup?.name,
                        currentPhase = PBLPhaseType.ORIENTATION,
                        phaseStatuses = PblStateMachine.initialStatuses(),
                        completionPercent = 0,
                        isDemoData = useDemo
                    )
                    val normalizedStatuses = PblStateMachine.recalculatePhaseStatuses(
                        rawStatuses = baseProgress.phaseStatuses,
                        prerequisiteMode = resolvedConfig.prerequisiteMode
                    )
                    baseProgress.copy(
                        phaseStatuses = normalizedStatuses,
                        completionPercent = PblStateMachine.calculateCompletionPercent(normalizedStatuses),
                        currentPhase = PblStateMachine.resolveCurrentPhase(normalizedStatuses),
                        isDemoData = useDemo
                    )
                }

                val phases = DemoParijotoData.demoPblPhases.map { phase ->
                    val status = effectiveProgress.phaseStatuses[phase.phaseType]
                        ?: if (phase.phaseType == PBLPhaseType.ORIENTATION) {
                            PBLPhaseStatus.AVAILABLE
                        } else {
                            PBLPhaseStatus.LOCKED
                        }
                    phase.copy(status = status, isDemoData = useDemo)
                }

                UiState.Success(
                    PblFlowUiData(
                        userClasses = classSnap.classes,
                        selectedClass = selectedCls,
                        classConfig = resolvedConfig,
                        activeDataset = activeDataset,
                        availableDatasets = availableDatasets,
                        phases = phases,
                        progress = effectiveProgress,
                        classProgressList = liveTeacherProgressList,
                        classGroups = classSnap.groups,
                        classMembers = classSnap.members,
                        activeStudentGroup = activeStudentGroup,
                        submissions = classSubmissions,
                        isUsingDemoData = useDemo
                    )
                ) as UiState<PblFlowUiData>
            }.catch { error ->
                val root = unwrapFirestoreError(error) ?: throw error
                if (root is CancellationException) throw root
                emit(UiState.Error(root.localizedMessage ?: "Gagal memuat alur 5 fase PBL."))
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    fun saveStudentPhaseWork(
        user: User,
        selectedClass: ClassRoom?,
        activeGroup: StudyGroup?,
        currentProgress: PBLProgress,
        prerequisiteMode: PblPrerequisiteMode,
        phaseType: PBLPhaseType,
        activityId: String,
        title: String,
        summary: String,
        claim: String? = null,
        evidence: String? = null,
        reasoning: String? = null,
        presentationLink: String? = null,
        evidenceStoragePath: String? = null,
        dataset: MicroclimateDataset? = null,
        workDurationSeconds: Long = 0L,
        structuredResponses: Map<String, String> = emptyMap(),
        submit: Boolean,
        phaseStatusOverride: PBLPhaseStatus? = null,
        reflectionData: Triple<String, String, String>? = null
    ) {
        if (user.role != UserRole.STUDENT) {
            _actionMessage.value = "Mode Guru hanya meninjau dan menyetujui pekerjaan murid."
            return
        }
        if (selectedClass == null || selectedClass.teacherId.isBlank()) {
            _actionMessage.value =
                "Gabung ke kelas Biologi terlebih dahulu melalui menu Kelas agar hasil PBL tersimpan ke guru."
            return
        }
        val currentPhaseStatus = currentProgress.phaseStatuses[phaseType] ?: PBLPhaseStatus.LOCKED
        if (currentPhaseStatus == PBLPhaseStatus.LOCKED) {
            _actionMessage.value =
                "Fase ${phaseType.phaseNumber} masih terkunci. Selesaikan fase sebelumnya sesuai aturan guru."
            return
        }

        viewModelScope.launch {
            _isBusy.value = true
            try {
                val moduleId = DemoParijotoData.demoModule.id
                val targetSubmissionStatus = if (submit) SubmissionStatus.SUBMITTED else SubmissionStatus.DRAFT
                val computedPhaseStatus = phaseStatusOverride ?: when {
                    currentPhaseStatus == PBLPhaseStatus.APPROVED -> PBLPhaseStatus.APPROVED
                    submit -> PBLPhaseStatus.SUBMITTED
                    else -> PBLPhaseStatus.IN_PROGRESS
                }

                val rawMap = currentProgress.phaseStatuses.toMutableMap()
                rawMap[phaseType] = computedPhaseStatus
                val recalculated = PblStateMachine.recalculatePhaseStatuses(rawMap, prerequisiteMode)
                val updatedProgress = currentProgress.copy(
                    id = "${user.id}_$moduleId",
                    studentId = user.id,
                    teacherId = selectedClass.teacherId,
                    classId = selectedClass.id,
                    moduleId = moduleId,
                    studentName = user.displayName,
                    groupId = activeGroup?.id ?: currentProgress.groupId,
                    groupName = activeGroup?.name ?: currentProgress.groupName,
                    phaseStatuses = recalculated,
                    completionPercent = PblStateMachine.calculateCompletionPercent(recalculated),
                    currentPhase = PblStateMachine.resolveCurrentPhase(recalculated),
                    isDemoData = false
                )

                val cleanResponses = structuredResponses
                    .mapValues { it.value.trim() }
                    .filterValues { it.isNotBlank() }

                val submission = ActivitySubmission(
                    id = "${user.id}_${moduleId}_$activityId",
                    studentId = user.id,
                    teacherId = selectedClass.teacherId,
                    groupId = activeGroup?.id ?: currentProgress.groupId,
                    classId = selectedClass.id,
                    moduleId = moduleId,
                    phaseType = phaseType,
                    activityId = activityId,
                    title = title.trim().ifBlank { "Aktivitas ${phaseType.shortTitle}" },
                    contentSummary = summary.trim().ifBlank {
                        "Pengerjaan ${phaseType.shortTitle} oleh ${user.displayName}"
                    },
                    evidenceStoragePath = evidenceStoragePath?.takeIf { it.isNotBlank() },
                    claimText = claim?.trim()?.takeIf { it.isNotBlank() },
                    evidenceText = evidence?.trim()?.takeIf { it.isNotBlank() },
                    reasoningText = reasoning?.trim()?.takeIf { it.isNotBlank() },
                    presentationLink = presentationLink?.trim()?.takeIf { it.isNotBlank() },
                    datasetId = dataset?.id,
                    datasetSourceSection = dataset?.sourceSection,
                    datasetSourcePage = dataset?.sourcePage,
                    workDurationSeconds = workDurationSeconds.coerceAtLeast(0L),
                    structuredResponses = cleanResponses,
                    status = targetSubmissionStatus
                )

                val reflection = if (submit && phaseType == PBLPhaseType.EVALUATION && reflectionData != null) {
                    val (synthesis, personal, commitment) = reflectionData
                    if (personal.isNotBlank() && commitment.isNotBlank()) {
                        StudentReflection(
                            id = "",
                            studentId = user.id,
                            teacherId = selectedClass.teacherId,
                            classId = selectedClass.id,
                            moduleId = moduleId,
                            synthesisSummary = synthesis.trim(),
                            personalReflection = personal.trim(),
                            realActionCommitment = commitment.trim()
                        )
                    } else null
                } else null

                val localDraft = LocalPblDraft(
                    userId = user.id,
                    classId = selectedClass.id,
                    moduleId = moduleId,
                    phaseTypeName = phaseType.name,
                    activityId = activityId,
                    title = submission.title,
                    summary = submission.contentSummary,
                    claim = submission.claimText,
                    evidence = submission.evidenceText,
                    reasoning = submission.reasoningText,
                    presentationLink = submission.presentationLink,
                    evidenceStoragePath = submission.evidenceStoragePath,
                    datasetId = submission.datasetId,
                    datasetSourceSection = submission.datasetSourceSection,
                    datasetSourcePage = submission.datasetSourcePage,
                    workDurationSeconds = submission.workDurationSeconds,
                    structuredResponses = cleanResponses,
                    submitRequested = submit,
                    reflectionSynthesis = reflection?.synthesisSummary,
                    reflectionPersonal = reflection?.personalReflection,
                    reflectionCommitment = reflection?.realActionCommitment,
                    updatedAtMillis = System.currentTimeMillis(),
                    pendingSync = true
                )
                offlineDraftStore.savePblDraft(localDraft)
                _pendingSyncCount.value = offlineDraftStore.getPendingPblDrafts(user.id).size
                localDraftRevision.value += 1

                val result = pblRepository.saveStudentPhaseWork(
                    progress = updatedProgress,
                    submission = submission,
                    reflection = reflection
                )
                _actionMessage.value = result.fold(
                    onSuccess = {
                        offlineDraftStore.markPblDraftSynced(user.id, activityId)
                        _pendingSyncCount.value = offlineDraftStore.getPendingPblDrafts(user.id).size
                        localDraftRevision.value += 1
                        if (submit) {
                            "Fase ${phaseType.phaseNumber} (${phaseType.shortTitle}) berhasil dikirim ke guru."
                        } else {
                            "Draf Fase ${phaseType.phaseNumber} berhasil disimpan."
                        }
                    },
                    onFailure = { err ->
                        "Draf Fase ${phaseType.phaseNumber} disimpan di perangkat dan menunggu sinkronisasi jaringan (${err.localizedMessage ?: "offline"})."
                    }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun savePhase4DualCer(
        user: User,
        selectedClass: ClassRoom?,
        activeGroup: StudyGroup?,
        currentProgress: PBLProgress,
        prerequisiteMode: PblPrerequisiteMode,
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
    ) {
        if (user.role != UserRole.STUDENT) {
            _actionMessage.value = "Mode Guru hanya meninjau dan menyetujui pekerjaan murid."
            return
        }
        if (selectedClass == null || selectedClass.teacherId.isBlank()) {
            _actionMessage.value =
                "Gabung ke kelas Biologi terlebih dahulu melalui menu Kelas agar hasil PBL tersimpan ke guru."
            return
        }
        val currentPhaseStatus = currentProgress.phaseStatuses[PBLPhaseType.PRESENTATION] ?: PBLPhaseStatus.LOCKED
        if (currentPhaseStatus == PBLPhaseStatus.LOCKED) {
            _actionMessage.value = "Fase 4 masih terkunci. Selesaikan Fase 3 terlebih dahulu."
            return
        }

        viewModelScope.launch {
            _isBusy.value = true
            try {
                val moduleId = DemoParijotoData.demoModule.id
                val subStatus = if (submit) SubmissionStatus.SUBMITTED else SubmissionStatus.DRAFT
                val phaseStatus = when {
                    currentPhaseStatus == PBLPhaseStatus.APPROVED -> PBLPhaseStatus.APPROVED
                    submit -> PBLPhaseStatus.SUBMITTED
                    else -> PBLPhaseStatus.IN_PROGRESS
                }

                val rawMap = currentProgress.phaseStatuses.toMutableMap()
                rawMap[PBLPhaseType.PRESENTATION] = phaseStatus
                val recalculated = PblStateMachine.recalculatePhaseStatuses(rawMap, prerequisiteMode)
                val updatedProgress = currentProgress.copy(
                    id = "${user.id}_$moduleId",
                    studentId = user.id,
                    teacherId = selectedClass.teacherId,
                    classId = selectedClass.id,
                    moduleId = moduleId,
                    studentName = user.displayName,
                    groupId = activeGroup?.id ?: currentProgress.groupId,
                    groupName = activeGroup?.name ?: currentProgress.groupName,
                    phaseStatuses = recalculated,
                    completionPercent = PblStateMachine.calculateCompletionPercent(recalculated),
                    currentPhase = PblStateMachine.resolveCurrentPhase(recalculated),
                    isDemoData = false
                )

                val cleanNotes = collaborationNotes.trim()
                val cleanLink = presentationLink.trim().takeIf { it.isNotBlank() }

                val cer1Submission = ActivitySubmission(
                    id = "${user.id}_${moduleId}_act_4_cer_etnosains",
                    studentId = user.id,
                    teacherId = selectedClass.teacherId,
                    groupId = activeGroup?.id ?: currentProgress.groupId,
                    classId = selectedClass.id,
                    moduleId = moduleId,
                    phaseType = PBLPhaseType.PRESENTATION,
                    activityId = "act_4_cer_etnosains",
                    title = "CER 1: Validasi Etnosains Parijoto",
                    contentSummary = cleanNotes.ifBlank {
                        "Argumentasi CER Validasi Etnosains tradisi Muria vs kajian ilmiah."
                    },
                    evidenceStoragePath = cer1EvidencePath?.takeIf { it.isNotBlank() },
                    claimText = cer1Claim.trim().takeIf { it.isNotBlank() },
                    evidenceText = cer1Evidence.trim().takeIf { it.isNotBlank() },
                    reasoningText = cer1Reasoning.trim().takeIf { it.isNotBlank() },
                    presentationLink = cleanLink,
                    structuredResponses = buildMap {
                        if (cleanNotes.isNotBlank()) put("collaborationNotes", cleanNotes)
                        put("cerCategory", "VALIDASI_ETNOSAINS")
                    },
                    status = subStatus
                )

                val cer2Submission = ActivitySubmission(
                    id = "${user.id}_${moduleId}_act_4_cer_konservasi",
                    studentId = user.id,
                    teacherId = selectedClass.teacherId,
                    groupId = activeGroup?.id ?: currentProgress.groupId,
                    classId = selectedClass.id,
                    moduleId = moduleId,
                    phaseType = PBLPhaseType.PRESENTATION,
                    activityId = "act_4_cer_konservasi",
                    title = "CER 2: Solusi Ekologi & Konservasi Parijoto",
                    contentSummary = cleanNotes.ifBlank {
                        "Argumentasi CER Solusi Ekologi, konservasi in-situ/ex-situ & Indikasi Geografis."
                    },
                    evidenceStoragePath = cer2EvidencePath?.takeIf { it.isNotBlank() },
                    claimText = cer2Claim.trim().takeIf { it.isNotBlank() },
                    evidenceText = cer2Evidence.trim().takeIf { it.isNotBlank() },
                    reasoningText = cer2Reasoning.trim().takeIf { it.isNotBlank() },
                    presentationLink = cleanLink,
                    structuredResponses = buildMap {
                        if (cleanNotes.isNotBlank()) put("collaborationNotes", cleanNotes)
                        put("cerCategory", "SOLUSI_KONSERVASI")
                    },
                    status = subStatus
                )

                val baseDraftTime = System.currentTimeMillis()
                offlineDraftStore.savePblDraft(
                    LocalPblDraft(
                        userId = user.id,
                        classId = selectedClass.id,
                        moduleId = moduleId,
                        phaseTypeName = PBLPhaseType.PRESENTATION.name,
                        activityId = cer1Submission.activityId,
                        title = cer1Submission.title,
                        summary = cer1Submission.contentSummary,
                        claim = cer1Submission.claimText,
                        evidence = cer1Submission.evidenceText,
                        reasoning = cer1Submission.reasoningText,
                        presentationLink = cer1Submission.presentationLink,
                        evidenceStoragePath = cer1Submission.evidenceStoragePath,
                        structuredResponses = cer1Submission.structuredResponses,
                        submitRequested = submit,
                        updatedAtMillis = baseDraftTime,
                        pendingSync = true
                    )
                )
                offlineDraftStore.savePblDraft(
                    LocalPblDraft(
                        userId = user.id,
                        classId = selectedClass.id,
                        moduleId = moduleId,
                        phaseTypeName = PBLPhaseType.PRESENTATION.name,
                        activityId = cer2Submission.activityId,
                        title = cer2Submission.title,
                        summary = cer2Submission.contentSummary,
                        claim = cer2Submission.claimText,
                        evidence = cer2Submission.evidenceText,
                        reasoning = cer2Submission.reasoningText,
                        presentationLink = cer2Submission.presentationLink,
                        evidenceStoragePath = cer2Submission.evidenceStoragePath,
                        structuredResponses = cer2Submission.structuredResponses,
                        submitRequested = submit,
                        updatedAtMillis = baseDraftTime,
                        pendingSync = true
                    )
                )
                _pendingSyncCount.value = offlineDraftStore.getPendingPblDrafts(user.id).size
                localDraftRevision.value += 1

                val r1 = pblRepository.saveStudentPhaseWork(updatedProgress, cer1Submission)
                if (r1.isFailure) {
                    _actionMessage.value = "CER 1 diamankan di perangkat dan menunggu koneksi: ${r1.exceptionOrNull()?.localizedMessage}"
                    return@launch
                }
                offlineDraftStore.markPblDraftSynced(user.id, cer1Submission.activityId)
                localDraftRevision.value += 1
                val r2 = pblRepository.saveStudentPhaseWork(updatedProgress, cer2Submission)
                _actionMessage.value = r2.fold(
                    onSuccess = {
                        offlineDraftStore.markPblDraftSynced(user.id, cer2Submission.activityId)
                        _pendingSyncCount.value = offlineDraftStore.getPendingPblDrafts(user.id).size
                        localDraftRevision.value += 1
                        if (submit) {
                            "CER 1 & CER 2 Fase 4 berhasil dikirim ke guru."
                        } else {
                            "Draf CER 1 & CER 2 Fase 4 berhasil disimpan."
                        }
                    },
                    onFailure = { err ->
                        _pendingSyncCount.value = offlineDraftStore.getPendingPblDrafts(user.id).size
                        localDraftRevision.value += 1
                        "CER 2 diamankan di perangkat dan menunggu koneksi: ${err.localizedMessage ?: "Periksa koneksi."}"
                    }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun syncPendingDrafts() {
        val user = activeUser.value ?: return
        val data = (uiState.value as? UiState.Success)?.data ?: return
        val selectedClass = data.selectedClass
        if (user.role != UserRole.STUDENT || selectedClass == null || selectedClass.teacherId.isBlank()) {
            _actionMessage.value = "Gabung ke kelas aktif sebelum menyinkronkan draf lokal."
            return
        }
        val pending = offlineDraftStore.getPendingPblDrafts(user.id)
        if (pending.isEmpty()) {
            _pendingSyncCount.value = 0
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            try {
                var synced = 0
                var lastErr: Throwable? = null
                for (draft in pending) {
                    val phaseType = runCatching { PBLPhaseType.valueOf(draft.phaseTypeName) }
                        .getOrDefault(PBLPhaseType.ORIENTATION)
                    val rawMap = data.progress.phaseStatuses.toMutableMap()
                    val currentStatus = rawMap[phaseType] ?: PBLPhaseStatus.AVAILABLE
                    if (currentStatus != PBLPhaseStatus.APPROVED && currentStatus != PBLPhaseStatus.LOCKED) {
                        rawMap[phaseType] = if (draft.submitRequested) PBLPhaseStatus.SUBMITTED else PBLPhaseStatus.IN_PROGRESS
                    }
                    val recalculated = PblStateMachine.recalculatePhaseStatuses(
                        rawMap,
                        data.classConfig.prerequisiteMode
                    )
                    val progress = data.progress.copy(
                        id = "${user.id}_${draft.moduleId}",
                        studentId = user.id,
                        teacherId = selectedClass.teacherId,
                        classId = selectedClass.id,
                        moduleId = draft.moduleId,
                        studentName = user.displayName,
                        groupId = data.activeStudentGroup?.id ?: data.progress.groupId,
                        groupName = data.activeStudentGroup?.name ?: data.progress.groupName,
                        phaseStatuses = recalculated,
                        completionPercent = PblStateMachine.calculateCompletionPercent(recalculated),
                        currentPhase = PblStateMachine.resolveCurrentPhase(recalculated),
                        isDemoData = false
                    )
                    val submission = ActivitySubmission(
                        id = "${user.id}_${draft.moduleId}_${draft.activityId}",
                        studentId = user.id,
                        teacherId = selectedClass.teacherId,
                        groupId = data.activeStudentGroup?.id ?: data.progress.groupId,
                        classId = selectedClass.id,
                        moduleId = draft.moduleId,
                        phaseType = phaseType,
                        activityId = draft.activityId,
                        title = draft.title,
                        contentSummary = draft.summary,
                        evidenceStoragePath = draft.evidenceStoragePath,
                        claimText = draft.claim,
                        evidenceText = draft.evidence,
                        reasoningText = draft.reasoning,
                        presentationLink = draft.presentationLink,
                        datasetId = draft.datasetId,
                        datasetSourceSection = draft.datasetSourceSection,
                        datasetSourcePage = draft.datasetSourcePage,
                        workDurationSeconds = draft.workDurationSeconds,
                        structuredResponses = draft.structuredResponses,
                        status = if (draft.submitRequested) SubmissionStatus.SUBMITTED else SubmissionStatus.DRAFT
                    )
                    val reflection = if (draft.submitRequested &&
                        phaseType == PBLPhaseType.EVALUATION &&
                        !draft.reflectionPersonal.isNullOrBlank() &&
                        !draft.reflectionCommitment.isNullOrBlank()
                    ) {
                        StudentReflection(
                            id = "",
                            studentId = user.id,
                            teacherId = selectedClass.teacherId,
                            classId = selectedClass.id,
                            moduleId = draft.moduleId,
                            synthesisSummary = draft.reflectionSynthesis.orEmpty(),
                            personalReflection = draft.reflectionPersonal,
                            realActionCommitment = draft.reflectionCommitment
                        )
                    } else null

                    val res = pblRepository.saveStudentPhaseWork(progress, submission, reflection)
                    if (res.isSuccess) {
                        offlineDraftStore.markPblDraftSynced(user.id, draft.activityId)
                        synced += 1
                    } else {
                        lastErr = res.exceptionOrNull()
                    }
                }
                _pendingSyncCount.value = offlineDraftStore.getPendingPblDrafts(user.id).size
                localDraftRevision.value += 1
                _actionMessage.value = if (lastErr == null) {
                    "$synced draf E-LKM lokal berhasil disinkronkan ke server."
                } else {
                    "$synced draf tersinkron, sisanya menunggu koneksi: ${lastErr.localizedMessage ?: "coba lagi"}"
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun uploadEvidenceBytes(
        user: User,
        selectedClass: ClassRoom?,
        activityId: String,
        bytes: ByteArray,
        fileName: String,
        contentType: String
    ) {
        if (selectedClass == null) {
            _actionMessage.value = "Gabung ke kelas terlebih dahulu sebelum mengunggah lampiran."
            return
        }
        val validationError = runCatching {
            FirebaseStorageRepository.validateImageUpload(bytes, contentType)
        }.exceptionOrNull()
        if (validationError != null) {
            _actionMessage.value = validationError.message ?: "Berkas lampiran tidak memenuhi syarat (maks 5 MB)."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                val path = "pbl_evidence/${selectedClass.id}/${user.id}/${activityId}_${System.currentTimeMillis()}_$safeName"
                val result = storageRepository.uploadPblEvidence(path, bytes, contentType)
                result.fold(
                    onSuccess = { savedPath ->
                        _uploadedEvidenceByActivity.value =
                            _uploadedEvidenceByActivity.value + (activityId to savedPath)
                        _actionMessage.value = "Lampiran bukti berhasil diunggah."
                    },
                    onFailure = { err ->
                        _actionMessage.value =
                            "Unggah file gagal (${err.localizedMessage ?: "Firebase Storage belum aktif"}). " +
                                "Anda tetap dapat menempelkan tautan presentasi/bukti."
                    }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun updatePrerequisiteMode(
        user: User,
        selectedClass: ClassRoom?,
        currentConfig: PblClassConfig,
        newMode: PblPrerequisiteMode
    ) {
        if (user.role != UserRole.TEACHER || selectedClass == null) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val updated = currentConfig.copy(
                    classId = selectedClass.id,
                    teacherId = user.id,
                    moduleId = DemoParijotoData.demoModule.id,
                    prerequisiteMode = newMode
                )
                val result = pblRepository.saveClassConfig(updated)
                _actionMessage.value = result.fold(
                    onSuccess = { "Aturan prasyarat kelas diperbarui ke: ${newMode.labelId}." },
                    onFailure = { err -> "Gagal memperbarui aturan prasyarat: ${err.localizedMessage}" }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun updatePhase3DatasetConfig(
        user: User,
        selectedClass: ClassRoom?,
        currentConfig: PblClassConfig,
        datasetId: String,
        evaluationValidated: Boolean
    ) {
        if (user.role != UserRole.TEACHER || selectedClass == null) return
        if (datasetId == PblCurriculumCatalog.DATASET_EVALUASI_TERPISAH.id && !evaluationValidated) {
            _actionMessage.value =
                "Validasi dataset evaluasi terlebih dahulu sebelum menjadikannya dataset aktif kelas."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val updated = currentConfig.copy(
                    classId = selectedClass.id,
                    teacherId = user.id,
                    moduleId = DemoParijotoData.demoModule.id,
                    activePhase3DatasetId = datasetId,
                    evaluationDatasetValidated = evaluationValidated
                )
                val result = pblRepository.saveClassConfig(updated)
                _actionMessage.value = result.fold(
                    onSuccess = {
                        val dsTitle = PblCurriculumCatalog.allPhase3Datasets
                            .firstOrNull { it.id == datasetId }?.title ?: datasetId
                        "Dataset Fase 3 kelas diatur ke: $dsTitle."
                    },
                    onFailure = { err -> "Gagal memperbarui dataset Fase 3: ${err.localizedMessage}" }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun reviewStudentSubmission(
        user: User,
        submission: ActivitySubmission,
        approve: Boolean,
        feedback: String,
        prerequisiteMode: PblPrerequisiteMode
    ) {
        if (user.role != UserRole.TEACHER) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val newSubStatus = if (approve) SubmissionStatus.GRADED else SubmissionStatus.NEEDS_REVISION
                val newPhaseStatus = if (approve) PBLPhaseStatus.APPROVED else PBLPhaseStatus.NEEDS_REVISION
                val result = pblRepository.reviewSubmissionAndPhase(
                    submission = submission,
                    newSubmissionStatus = newSubStatus,
                    newPhaseStatus = newPhaseStatus,
                    teacherFeedback = feedback,
                    prerequisiteMode = prerequisiteMode
                )
                _actionMessage.value = result.fold(
                    onSuccess = {
                        if (approve) {
                            "Fase ${submission.phaseType.phaseNumber} disetujui. Fase berikutnya otomatis terbuka."
                        } else {
                            "Pengumpulan dikembalikan ke murid untuk revisi."
                        }
                    },
                    onFailure = { err ->
                        "Gagal memproses tinjauan: ${err.localizedMessage ?: "Coba lagi."}"
                    }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun reviewPhaseDirectly(
        user: User,
        progress: PBLProgress,
        phaseType: PBLPhaseType,
        approve: Boolean,
        comment: String,
        prerequisiteMode: PblPrerequisiteMode
    ) {
        if (user.role != UserRole.TEACHER) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val newStatus = if (approve) PBLPhaseStatus.APPROVED else PBLPhaseStatus.NEEDS_REVISION
                val result = pblRepository.reviewPhaseDirectly(
                    progress = progress,
                    phaseType = phaseType,
                    newPhaseStatus = newStatus,
                    teacherComment = comment,
                    prerequisiteMode = prerequisiteMode
                )
                _actionMessage.value = result.fold(
                    onSuccess = {
                        if (approve) {
                            "Fase ${phaseType.phaseNumber} untuk ${progress.studentName.ifBlank { "murid" }} disetujui."
                        } else {
                            "Status revisi dikirim ke ${progress.studentName.ifBlank { "murid" }}."
                        }
                    },
                    onFailure = { err -> "Gagal memperbarui fase: ${err.localizedMessage}" }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }
}

private data class BaseClassSnapshot(
    val classes: List<ClassRoom>,
    val selectedClass: ClassRoom?,
    val rawConfig: PblClassConfig?,
    val groups: List<StudyGroup>,
    val members: List<ClassMember>
)
