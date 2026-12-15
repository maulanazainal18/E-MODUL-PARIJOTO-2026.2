package com.example.ui.assessment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.demo.DemoParijotoData
import com.example.data.demo.OriginalAssessmentBankCatalog
import com.example.data.local.InMemoryDraftKeyValueStore
import com.example.data.local.LocalAssessmentDraft
import com.example.data.local.OfflineDraftStore
import com.example.data.remote.unwrapFirestoreError
import com.example.data.repository.FirebaseStorageRepository
import com.example.domain.model.ActivitySubmission
import com.example.domain.model.Assessment
import com.example.domain.model.AssessmentAnswerKey
import com.example.domain.model.AssessmentAttempt
import com.example.domain.model.AttemptAuditEntry
import com.example.domain.model.AttitudeObservation
import com.example.domain.model.ClassMember
import com.example.domain.model.ClassRoom
import com.example.domain.model.DigitalProject
import com.example.domain.model.EssayRubricCriterion
import com.example.domain.model.Grade
import com.example.domain.model.GradeWeightConfig
import com.example.domain.model.Question
import com.example.domain.model.QuestionType
import com.example.domain.model.SkillAssessment
import com.example.domain.model.Stage7ScoringEngine
import com.example.domain.model.StudentReflection
import com.example.domain.model.SubmissionStatus
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.domain.repository.AssessmentRepository
import com.example.domain.repository.PblRepository
import com.example.domain.repository.SchoolClassRepository
import com.example.domain.repository.StorageRepository
import com.example.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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

data class AssessmentHomeData(
    val classes: List<ClassRoom>,
    val selectedClass: ClassRoom?,
    val classMembers: List<ClassMember>,
    val assessments: List<Assessment>,
    val selectedAssessment: Assessment?,
    val questions: List<Question>,
    val attempts: List<AssessmentAttempt>,
    val studentAttemptForSelected: AssessmentAttempt?,
    val selectedAttemptForReview: AssessmentAttempt?,
    val teacherAnswerKey: AssessmentAnswerKey?,
    val attemptAuditLogs: List<AttemptAuditEntry>,
    val rubricCriteria: List<EssayRubricCriterion>,
    val skillAssessments: List<SkillAssessment>,
    val attitudeObservations: List<AttitudeObservation>,
    val digitalProjects: List<DigitalProject>,
    val reflections: List<StudentReflection>,
    val cerSubmissions: List<ActivitySubmission>,
    val grades: List<Grade>,
    val gradeWeightConfig: GradeWeightConfig?,
    val classRecapRows: List<StudentRecapRow>,
    val studentRecapRow: StudentRecapRow?,
    val uploadedCampaignPath: String?,
    val isUsingDemoData: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AssessmentViewModel @Inject constructor(
    private val assessmentRepository: AssessmentRepository,
    private val schoolClassRepository: SchoolClassRepository,
    private val pblRepository: PblRepository,
    private val storageRepository: StorageRepository,
    private val offlineDraftStore: OfflineDraftStore
) : ViewModel() {

    constructor(
        assessmentRepository: AssessmentRepository,
        schoolClassRepository: SchoolClassRepository,
        pblRepository: PblRepository,
        storageRepository: StorageRepository
    ) : this(
        assessmentRepository = assessmentRepository,
        schoolClassRepository = schoolClassRepository,
        pblRepository = pblRepository,
        storageRepository = storageRepository,
        offlineDraftStore = OfflineDraftStore(InMemoryDraftKeyValueStore())
    )

    private val activeUser = MutableStateFlow<User?>(null)
    private val selectedClassId = MutableStateFlow<String?>(null)
    private val selectedAssessmentId = MutableStateFlow<String?>(null)
    private val selectedAttemptIdForReview = MutableStateFlow<String?>(null)
    private val uploadedCampaignStoragePath = MutableStateFlow<String?>(null)

    private val _activeQuestionIndex = MutableStateFlow(0)
    val activeQuestionIndex: StateFlow<Int> = _activeQuestionIndex.asStateFlow()

    private val _draftAnswers = MutableStateFlow<Map<String, String>>(emptyMap())
    val draftAnswers: StateFlow<Map<String, String>> = _draftAnswers.asStateFlow()

    private val _remainingSeconds = MutableStateFlow<Long?>(null)
    val remainingSeconds: StateFlow<Long?> = _remainingSeconds.asStateFlow()

    private val _autoSaveLabel = MutableStateFlow("Siap")
    val autoSaveLabel: StateFlow<String> = _autoSaveLabel.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _pendingSyncCount = MutableStateFlow(0)
    val pendingSyncCount: StateFlow<Int> = _pendingSyncCount.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private var autoSaveJob: Job? = null
    private var timerJob: Job? = null
    private var hydratedAttemptSignature: String? = null
    private var timerSignature: String? = null

    fun bindUser(user: User) {
        if (activeUser.value?.id != user.id || activeUser.value?.role != user.role) {
            activeUser.value = user
            hydratedAttemptSignature = null
            timerSignature = null
            _draftAnswers.value = emptyMap()
            _pendingSyncCount.value = offlineDraftStore.getPendingAssessmentDrafts(user.id).size
        }
    }

    fun reportActionError(message: String) {
        _actionError.value = message
    }

    fun selectClass(classId: String) {
        selectedClassId.value = classId
        selectedAssessmentId.value = null
        selectedAttemptIdForReview.value = null
    }

    fun selectAssessment(assessmentId: String) {
        if (selectedAssessmentId.value != assessmentId) {
            selectedAssessmentId.value = assessmentId
            selectedAttemptIdForReview.value = null
            _activeQuestionIndex.value = 0
            hydratedAttemptSignature = null
            timerSignature = null
        }
    }

    fun selectQuestionIndex(index: Int, maxCount: Int) {
        if (maxCount > 0) {
            _activeQuestionIndex.value = index.coerceIn(0, maxCount - 1)
        }
    }

    fun selectAttemptForReview(attemptId: String) {
        selectedAttemptIdForReview.value = attemptId
    }

    fun clearFeedbackMessages() {
        _actionMessage.value = null
        _actionError.value = null
    }

    private data class BaseUserBundle(
        val user: User,
        val classes: List<ClassRoom>,
        val assessments: List<Assessment>,
        val attempts: List<AssessmentAttempt>,
        val skills: List<SkillAssessment>,
        val attitudes: List<AttitudeObservation>,
        val projects: List<DigitalProject>,
        val reflections: List<StudentReflection>,
        val pblSubmissions: List<ActivitySubmission>,
        val grades: List<Grade>
    )

    val uiState: StateFlow<UiState<AssessmentHomeData>> = activeUser
        .flatMapLatest { user ->
            if (user == null || user.id.isBlank()) {
                flowOf(UiState.Loading)
            } else {
                val assessFlow = if (user.role == UserRole.TEACHER) {
                    assessmentRepository.observeTeacherAssessments(DemoParijotoData.demoModule.id, user.id)
                } else {
                    assessmentRepository.observeAssessments(DemoParijotoData.demoModule.id, user.id)
                }
                val baseFlow = combine(
                    schoolClassRepository.observeClasses(user.id, user.role),
                    assessFlow,
                    assessmentRepository.observeAttempts(user.id, user.role),
                    assessmentRepository.observeSkillAssessments(user.id, user.role),
                    assessmentRepository.observeAttitudeObservations(user.id, user.role),
                    assessmentRepository.observeDigitalProjects(user.id, user.role),
                    assessmentRepository.observeReflections(user.id, user.role),
                    pblRepository.observeSubmissions(user.id, user.role, DemoParijotoData.demoModule.id),
                    assessmentRepository.observeGrades(user.id, user.role)
                ) { values ->
                    @Suppress("UNCHECKED_CAST")
                    BaseUserBundle(
                        user = user,
                        classes = values[0] as List<ClassRoom>,
                        assessments = values[1] as List<Assessment>,
                        attempts = values[2] as List<AssessmentAttempt>,
                        skills = values[3] as List<SkillAssessment>,
                        attitudes = values[4] as List<AttitudeObservation>,
                        projects = values[5] as List<DigitalProject>,
                        reflections = values[6] as List<StudentReflection>,
                        pblSubmissions = values[7] as List<ActivitySubmission>,
                        grades = values[8] as List<Grade>
                    )
                }

                combine(
                    baseFlow,
                    selectedClassId,
                    selectedAssessmentId,
                    selectedAttemptIdForReview,
                    uploadedCampaignStoragePath
                ) { bundle, chosenClassId, chosenAssessId, chosenReviewAttemptId, uploadedPath ->
                    Penta(bundle, chosenClassId, chosenAssessId, chosenReviewAttemptId, uploadedPath)
                }.flatMapLatest { (bundle, chosenClassId, chosenAssessId, chosenReviewAttemptId, uploadedPath) ->
                    val currentClass = bundle.classes.firstOrNull { it.id == chosenClassId }
                        ?: bundle.classes.firstOrNull()
                    val classScopedAssessments = if (currentClass != null) {
                        bundle.assessments.filter { it.classId == currentClass.id || it.classId.isBlank() }
                    } else {
                        bundle.assessments
                    }
                    val effectiveAssessments = classScopedAssessments.ifEmpty {
                        OriginalAssessmentBankCatalog.defaultAssessmentPackages(
                            classId = currentClass?.id ?: DemoParijotoData.demoClasses.first().id,
                            teacherId = currentClass?.teacherId ?: bundle.user.id,
                            moduleId = DemoParijotoData.demoModule.id,
                            allowedUids = listOf(bundle.user.id)
                        ).map { it.copy(isDemoData = true) }
                    }
                    val isUsingDemo = classScopedAssessments.isEmpty()

                    val currentAssessment = effectiveAssessments.firstOrNull { it.id == chosenAssessId }
                        ?: effectiveAssessments.firstOrNull()

                    val membersFlow = if (currentClass != null && bundle.user.role == UserRole.TEACHER) {
                        schoolClassRepository.observeClassMembers(
                            classId = currentClass.id,
                            userId = bundle.user.id,
                            role = bundle.user.role
                        )
                    } else {
                        flowOf(emptyList())
                    }

                    val gradeConfigFlow = if (currentClass != null) {
                        assessmentRepository.observeGradeWeightConfig(currentClass.id)
                    } else {
                        flowOf(null)
                    }

                    val questionsFlow = when {
                        currentAssessment == null -> flowOf(emptyList())
                        currentAssessment.isDemoData -> flowOf(
                            OriginalAssessmentBankCatalog.originalQuestions(
                                assessmentId = currentAssessment.id,
                                type = currentAssessment.type,
                                teacherId = currentAssessment.teacherId,
                                allowedUids = currentAssessment.allowedUids
                            )
                        )
                        else -> assessmentRepository.observeQuestions(currentAssessment.id)
                    }

                    // KEAMANAN KETAT: Kunci jawaban HANYA diobservasi bila user.role == TEACHER dan dokumen live
                    val answerKeyFlow = if (
                        bundle.user.role == UserRole.TEACHER &&
                        currentAssessment != null &&
                        !currentAssessment.isDemoData
                    ) {
                        assessmentRepository.observeAnswerKeys(currentAssessment.id, bundle.user.id)
                    } else {
                        flowOf(null)
                    }

                    val assessmentAttempts = if (currentAssessment != null) {
                        bundle.attempts.filter { it.assessmentId == currentAssessment.id }
                    } else {
                        emptyList()
                    }
                    val studentAttempt = if (bundle.user.role == UserRole.STUDENT && currentAssessment != null) {
                        assessmentAttempts.firstOrNull { it.studentId == bundle.user.id }
                    } else null

                    val reviewAttempt = if (bundle.user.role == UserRole.TEACHER) {
                        assessmentAttempts.firstOrNull { it.id == chosenReviewAttemptId }
                            ?: assessmentAttempts.firstOrNull()
                    } else {
                        studentAttempt
                    }

                    val auditTargetId = reviewAttempt?.id.orEmpty()
                    val auditFlow = if (auditTargetId.isNotBlank() && !(reviewAttempt?.isDemoData ?: true)) {
                        assessmentRepository.observeAttemptAuditLogs(auditTargetId)
                    } else {
                        flowOf(emptyList())
                    }

                    combine(membersFlow, questionsFlow, answerKeyFlow, auditFlow, gradeConfigFlow) { members, questions, answerKey, audits, weightConfig ->
                        if (bundle.user.role == UserRole.STUDENT && currentAssessment != null) {
                            syncStudentDraftAndTimer(
                                assessment = currentAssessment,
                                attempt = studentAttempt,
                                questions = questions
                            )
                        }

                        val resolvedQuestions = questions.ifEmpty {
                            if (currentAssessment != null) {
                                OriginalAssessmentBankCatalog.originalQuestions(
                                    assessmentId = currentAssessment.id,
                                    type = currentAssessment.type,
                                    teacherId = currentAssessment.teacherId,
                                    allowedUids = currentAssessment.allowedUids
                                )
                            } else emptyList()
                        }

                        val classSkills = if (currentClass != null) {
                            bundle.skills.filter { it.classId == currentClass.id || it.classId.isBlank() }
                        } else bundle.skills
                        val classAttitudes = if (currentClass != null) {
                            bundle.attitudes.filter { it.classId == currentClass.id || it.classId.isBlank() }
                        } else bundle.attitudes
                        val visibleAttitudes = if (bundle.user.role == UserRole.STUDENT) {
                            classAttitudes.filter { it.published }
                        } else classAttitudes
                        val classProjects = if (currentClass != null) {
                            bundle.projects.filter { it.classId == currentClass.id || it.classId.isBlank() }
                        } else bundle.projects
                        val classReflections = if (currentClass != null) {
                            bundle.reflections.filter { it.classId == currentClass.id || it.classId.isBlank() }
                        } else bundle.reflections
                        val classGrades = if (currentClass != null) {
                            bundle.grades.filter { it.classId == currentClass.id || it.classId.isBlank() }
                        } else bundle.grades

                        val classRecap = if (bundle.user.role == UserRole.TEACHER) {
                            Stage7RecapBuilder.buildClassRecap(
                                members = members,
                                assessments = effectiveAssessments,
                                attempts = bundle.attempts,
                                skillAssessments = classSkills,
                                attitudeObservations = visibleAttitudes,
                                submissions = bundle.pblSubmissions,
                                digitalProjects = classProjects,
                                reflections = classReflections,
                                grades = classGrades,
                                weightConfig = weightConfig
                            )
                        } else emptyList()

                        val studentRecap = if (bundle.user.role == UserRole.STUDENT) {
                            Stage7RecapBuilder.buildStudentRecap(
                                studentId = bundle.user.id,
                                studentName = bundle.user.displayName,
                                assessments = effectiveAssessments,
                                attempts = bundle.attempts,
                                skillAssessment = classSkills.firstOrNull { it.studentId == bundle.user.id },
                                attitudeObservation = visibleAttitudes.firstOrNull { it.studentId == bundle.user.id },
                                submissions = bundle.pblSubmissions,
                                digitalProject = classProjects.firstOrNull { it.studentId == bundle.user.id },
                                reflection = classReflections.firstOrNull { it.studentId == bundle.user.id },
                                gradeRecord = classGrades.firstOrNull { it.studentId == bundle.user.id },
                                weightConfig = weightConfig,
                                viewerRole = UserRole.STUDENT
                            )
                        } else null

                        UiState.Success(
                            AssessmentHomeData(
                                classes = bundle.classes,
                                selectedClass = currentClass,
                                classMembers = members,
                                assessments = effectiveAssessments,
                                selectedAssessment = currentAssessment,
                                questions = resolvedQuestions,
                                attempts = bundle.attempts,
                                studentAttemptForSelected = studentAttempt,
                                selectedAttemptForReview = reviewAttempt,
                                teacherAnswerKey = if (bundle.user.role == UserRole.TEACHER) answerKey else null,
                                attemptAuditLogs = audits,
                                rubricCriteria = DemoParijotoData.demoEssayRubric,
                                skillAssessments = classSkills,
                                attitudeObservations = visibleAttitudes,
                                digitalProjects = classProjects,
                                reflections = classReflections,
                                cerSubmissions = bundle.pblSubmissions,
                                grades = classGrades,
                                gradeWeightConfig = weightConfig,
                                classRecapRows = classRecap,
                                studentRecapRow = studentRecap,
                                uploadedCampaignPath = uploadedPath,
                                isUsingDemoData = isUsingDemo
                            )
                        ) as UiState<AssessmentHomeData>
                    }
                }.catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    emit(UiState.Error(root.localizedMessage ?: "Gagal memuat sistem asesmen pengetahuan."))
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private data class Penta<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)

    private fun syncStudentDraftAndTimer(
        assessment: Assessment,
        attempt: AssessmentAttempt?,
        questions: List<Question>
    ) {
        val userId = activeUser.value?.id.orEmpty()
        val sig = "${assessment.id}|${attempt?.id}|${attempt?.status}|${attempt?.submittedAtMillis}"
        if (hydratedAttemptSignature != sig) {
            hydratedAttemptSignature = sig
            val localDraft = if (!assessment.isDemoData && userId.isNotBlank()) {
                offlineDraftStore.getAssessmentDraft(userId, assessment.id)
            } else null

            when {
                attempt?.status == SubmissionStatus.SUBMITTED || attempt?.status == SubmissionStatus.GRADED -> {
                    if (userId.isNotBlank()) {
                        offlineDraftStore.clearAssessmentDraft(userId, assessment.id)
                        _pendingSyncCount.value = offlineDraftStore.getPendingAssessmentDrafts(userId).size
                    }
                    _draftAnswers.value = attempt.answers
                    _autoSaveLabel.value = if (attempt.status == SubmissionStatus.SUBMITTED) {
                        "Terkumpul & terkunci"
                    } else if (attempt.scorePublished) {
                        "Sudah dinilai & terpublikasi"
                    } else {
                        "Sudah dinilai (menunggu publikasi)"
                    }
                }
                localDraft != null && (attempt == null || localDraft.pendingSync) -> {
                    val merged = (attempt?.answers ?: emptyMap()) + localDraft.answers
                    _draftAnswers.value = merged
                    _autoSaveLabel.value = "Draf lokal dipulihkan (${merged.size} jawaban)"
                }
                else -> {
                    _draftAnswers.value = attempt?.answers ?: emptyMap()
                    _autoSaveLabel.value = when (attempt?.status) {
                        SubmissionStatus.NEEDS_REVISION -> "Perlu revisi sesuai catatan guru"
                        SubmissionStatus.DRAFT -> "Draf tersimpan"
                        else -> "Belum dikerjakan"
                    }
                }
            }
        }

        val canEdit = canStudentEdit(assessment, attempt)
        val tSig = "${assessment.id}|$canEdit|${assessment.timerEnabled}|${assessment.durationMinutes}"
        if (timerSignature != tSig) {
            timerSignature = tSig
            timerJob?.cancel()
            if (canEdit && assessment.timerEnabled && assessment.durationMinutes > 0 && !assessment.isDemoData) {
                val startMs = attempt?.startedAtMillis?.takeIf { it > 0L } ?: System.currentTimeMillis()
                val totalSeconds = assessment.durationMinutes * 60L
                val elapsed = ((System.currentTimeMillis() - startMs) / 1000L).coerceAtLeast(0L)
                var remaining = (totalSeconds - elapsed).coerceAtLeast(0L)
                _remainingSeconds.value = remaining
                if (remaining > 0L) {
                    timerJob = viewModelScope.launch {
                        while (remaining > 0L) {
                            delay(1000L)
                            remaining -= 1L
                            _remainingSeconds.value = remaining
                        }
                        if (assessment.isCurrentlyOpen(System.currentTimeMillis()) && !assessment.isDemoData) {
                            submitFinalAttempt()
                        }
                    }
                }
            } else {
                _remainingSeconds.value = null
            }
        }
    }

    fun canStudentEdit(assessment: Assessment?, attempt: AssessmentAttempt?): Boolean {
        if (assessment == null) return false
        if (attempt != null) {
            if (attempt.status == SubmissionStatus.SUBMITTED || attempt.status == SubmissionStatus.GRADED) {
                return false
            }
            if (attempt.status == SubmissionStatus.NEEDS_REVISION && attempt.revisionAllowed) {
                return true
            }
        }
        return assessment.isCurrentlyOpen(System.currentTimeMillis())
    }

    fun updateStudentAnswer(questionId: String, answerValue: String) {
        val success = (uiState.value as? UiState.Success)?.data ?: return
        val user = activeUser.value ?: return
        val assessment = success.selectedAssessment ?: return
        if (user.role != UserRole.STUDENT || !canStudentEdit(assessment, success.studentAttemptForSelected)) {
            return
        }

        val updated = _draftAnswers.value.toMutableMap().apply {
            if (answerValue.isBlank()) remove(questionId) else put(questionId, answerValue)
        }
        _draftAnswers.value = updated

        if (assessment.isDemoData) {
            _autoSaveLabel.value = "Pratinjau lokal (${updated.size} terjawab) — tunggu guru menerbitkan ke kelas"
            return
        }

        offlineDraftStore.saveAssessmentDraft(
            LocalAssessmentDraft(
                userId = user.id,
                assessmentId = assessment.id,
                answers = updated,
                updatedAtMillis = System.currentTimeMillis(),
                pendingSync = true
            )
        )
        _pendingSyncCount.value = offlineDraftStore.getPendingAssessmentDrafts(user.id).size

        _autoSaveLabel.value = "Menyimpan draf otomatis..."
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(650L)
            persistStudentDraft(user, assessment, success.studentAttemptForSelected, updated)
        }
    }

    fun saveDraftNow() {
        val success = (uiState.value as? UiState.Success)?.data ?: return
        val user = activeUser.value ?: return
        val assessment = success.selectedAssessment ?: return
        if (assessment.isDemoData) {
            _actionError.value = "Asesmen ini masih dalam mode pratinjau. Guru perlu menyiapkan paket asesmen untuk kelas."
            return
        }
        offlineDraftStore.saveAssessmentDraft(
            LocalAssessmentDraft(
                userId = user.id,
                assessmentId = assessment.id,
                answers = _draftAnswers.value,
                updatedAtMillis = System.currentTimeMillis(),
                pendingSync = true
            )
        )
        _pendingSyncCount.value = offlineDraftStore.getPendingAssessmentDrafts(user.id).size
        autoSaveJob?.cancel()
        viewModelScope.launch {
            persistStudentDraft(user, assessment, success.studentAttemptForSelected, _draftAnswers.value)
        }
    }

    fun syncPendingAssessmentDrafts() {
        val success = (uiState.value as? UiState.Success)?.data ?: return
        val user = activeUser.value ?: return
        if (user.role != UserRole.STUDENT) return
        val pending = offlineDraftStore.getPendingAssessmentDrafts(user.id)
        if (pending.isEmpty()) {
            _pendingSyncCount.value = 0
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            try {
                var synced = 0
                for (draft in pending) {
                    val targetAssess = success.assessments.firstOrNull { it.id == draft.assessmentId && !it.isDemoData }
                        ?: continue
                    val existingAttempt = success.attempts.firstOrNull {
                        it.assessmentId == targetAssess.id && it.studentId == user.id
                    }
                    if (!canStudentEdit(targetAssess, existingAttempt)) continue
                    val draftAttempt = (existingAttempt ?: AssessmentAttempt(
                        id = "${user.id}_${targetAssess.id}",
                        assessmentId = targetAssess.id,
                        studentId = user.id,
                        studentName = user.displayName,
                        teacherId = targetAssess.teacherId,
                        classId = targetAssess.classId,
                        status = SubmissionStatus.DRAFT
                    )).copy(
                        studentName = user.displayName,
                        answers = draft.answers
                    )
                    if (assessmentRepository.saveAttemptDraft(targetAssess, draftAttempt, user.displayName).isSuccess) {
                        offlineDraftStore.markAssessmentDraftSynced(user.id, targetAssess.id)
                        synced += 1
                    }
                }
                _pendingSyncCount.value = offlineDraftStore.getPendingAssessmentDrafts(user.id).size
                if (synced > 0) {
                    _actionMessage.value = "$synced draf jawaban asesmen lokal berhasil disinkronkan."
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    private suspend fun persistStudentDraft(
        user: User,
        assessment: Assessment,
        existingAttempt: AssessmentAttempt?,
        answers: Map<String, String>
    ) {
        val draftAttempt = (existingAttempt ?: AssessmentAttempt(
            id = "${user.id}_${assessment.id}",
            assessmentId = assessment.id,
            studentId = user.id,
            studentName = user.displayName,
            teacherId = assessment.teacherId,
            classId = assessment.classId,
            status = SubmissionStatus.DRAFT
        )).copy(
            studentName = user.displayName,
            answers = answers
        )
        assessmentRepository.saveAttemptDraft(assessment, draftAttempt, user.displayName)
            .onSuccess {
                offlineDraftStore.markAssessmentDraftSynced(user.id, assessment.id)
                _pendingSyncCount.value = offlineDraftStore.getPendingAssessmentDrafts(user.id).size
                _autoSaveLabel.value = "Tersimpan otomatis (${answers.size} jawaban)"
            }
            .onFailure { err ->
                _autoSaveLabel.value = "Draf diamankan lokal — menunggu koneksi (${err.localizedMessage ?: "offline"})"
            }
    }

    fun submitFinalAttempt() {
        val success = (uiState.value as? UiState.Success)?.data ?: return
        val user = activeUser.value ?: return
        val assessment = success.selectedAssessment ?: return
        if (user.role != UserRole.STUDENT) return
        if (assessment.isDemoData) {
            _actionError.value = "Guru belum menerbitkan asesmen resmi ke kelas Anda."
            return
        }
        if (!canStudentEdit(assessment, success.studentAttemptForSelected)) {
            _actionError.value = "Asesmen sudah ditutup atau sudah dikumpulkan sebelumnya."
            return
        }

        autoSaveJob?.cancel()
        timerJob?.cancel()
        val finalAttempt = (success.studentAttemptForSelected ?: AssessmentAttempt(
            id = "${user.id}_${assessment.id}",
            assessmentId = assessment.id,
            studentId = user.id,
            studentName = user.displayName,
            teacherId = assessment.teacherId,
            classId = assessment.classId,
            status = SubmissionStatus.DRAFT
        )).copy(
            studentName = user.displayName,
            answers = _draftAnswers.value
        )

        viewModelScope.launch {
            _isBusy.value = true
            clearFeedbackMessages()
            try {
                assessmentRepository.submitFinalAttempt(assessment, finalAttempt, user.displayName)
                    .onSuccess {
                        offlineDraftStore.clearAssessmentDraft(user.id, assessment.id)
                        _pendingSyncCount.value = offlineDraftStore.getPendingAssessmentDrafts(user.id).size
                        _autoSaveLabel.value = "Terkumpul final"
                        _actionMessage.value = "Jawaban final berhasil dikumpulkan. Penilaian pilihan ganda diproses backend dan nilai akan muncul setelah dipublikasikan guru."
                    }
                    .onFailure { err ->
                        _actionError.value = err.localizedMessage ?: "Gagal mengumpulkan jawaban final."
                    }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun seedOriginalAssessmentsForClass() {
        val success = (uiState.value as? UiState.Success)?.data ?: return
        val user = activeUser.value ?: return
        val classRoom = success.selectedClass
        if (user.role != UserRole.TEACHER || classRoom == null) {
            _actionError.value = "Pilih atau buat kelas terlebih dahulu pada tab Kelas sebelum menyiapkan asesmen."
            return
        }

        val allowedUids = (listOf(user.id) + classRoom.studentUids + success.classMembers.map { it.userId }).distinct()
        val packages = OriginalAssessmentBankCatalog.defaultAssessmentPackages(
            classId = classRoom.id,
            teacherId = user.id,
            moduleId = DemoParijotoData.demoModule.id,
            allowedUids = allowedUids
        )

        viewModelScope.launch {
            _isBusy.value = true
            clearFeedbackMessages()
            try {
                var failure: Throwable? = null
                for (assess in packages) {
                    val qs = OriginalAssessmentBankCatalog.originalQuestions(
                        assessmentId = assess.id,
                        type = assess.type,
                        teacherId = user.id,
                        allowedUids = allowedUids
                    )
                    val key = OriginalAssessmentBankCatalog.teacherOnlyAnswerKeys(
                        assessmentId = assess.id,
                        type = assess.type,
                        teacherId = user.id
                    )
                    val result = assessmentRepository.saveAssessmentPackage(assess, qs, key)
                    if (result.isFailure) {
                        failure = result.exceptionOrNull()
                        break
                    }
                }
                if (failure != null) {
                    _actionError.value = failure.localizedMessage ?: "Gagal menyiapkan paket asesmen kelas."
                } else {
                    selectedAssessmentId.value = packages.firstOrNull()?.id
                    _actionMessage.value = "4 paket asesmen orisinal (Pre-Test 10 PG+2 Uraian, Latihan 1 & 2 @ 5 PG, Post-Test 10 PG+2 Uraian) beserta kunci khusus guru berhasil disiapkan untuk kelas ${classRoom.name}."
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveScheduleAndPolicy(
        published: Boolean,
        openAtMillis: Long?,
        closeAtMillis: Long?,
        durationMinutes: Int,
        timerEnabled: Boolean,
        allowRevision: Boolean
    ) {
        val success = (uiState.value as? UiState.Success)?.data ?: return
        val user = activeUser.value ?: return
        val assessment = success.selectedAssessment ?: return
        val classRoom = success.selectedClass
        if (user.role != UserRole.TEACHER || assessment.isDemoData) {
            _actionError.value = "Siapkan paket asesmen kelas terlebih dahulu sebelum mengubah jadwal."
            return
        }
        val memberUids = (listOf(user.id) + (classRoom?.studentUids ?: emptyList()) + success.classMembers.map { it.userId }).distinct()
        val updated = assessment.copy(
            published = published,
            openAtMillis = openAtMillis,
            closeAtMillis = closeAtMillis,
            durationMinutes = durationMinutes.coerceIn(0, 300),
            timerEnabled = timerEnabled,
            allowRevision = allowRevision,
            allowedUids = memberUids
        )
        viewModelScope.launch {
            _isBusy.value = true
            clearFeedbackMessages()
            try {
                assessmentRepository.updateAssessmentScheduleAndPolicy(updated)
                    .onSuccess {
                        _actionMessage.value = "Jadwal buka/tutup, timer, dan daftar peserta kelas berhasil diperbarui."
                    }
                    .onFailure { err ->
                        _actionError.value = err.localizedMessage ?: "Gagal memperbarui jadwal asesmen."
                    }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveQuestionAndKey(
        existingQuestion: Question?,
        type: QuestionType,
        prompt: String,
        topicTag: String,
        options: List<String>,
        mcKey: String?,
        essayRubricText: String,
        essayModelGuide: String?
    ) {
        val success = (uiState.value as? UiState.Success)?.data ?: return
        val user = activeUser.value ?: return
        val assessment = success.selectedAssessment ?: return
        if (user.role != UserRole.TEACHER || assessment.isDemoData) {
            _actionError.value = "Siapkan paket asesmen kelas terlebih dahulu."
            return
        }
        if (prompt.isBlank()) {
            _actionError.value = "Teks pertanyaan wajib diisi."
            return
        }
        val cleanOptions = if (type == QuestionType.MULTIPLE_CHOICE) {
            options.map { it.trim() }.filter { it.isNotBlank() }.take(5)
        } else emptyList()
        if (type == QuestionType.MULTIPLE_CHOICE && cleanOptions.size < 2) {
            _actionError.value = "Soal pilihan ganda minimal memiliki 2 opsi (disarankan 5 opsi A–E)."
            return
        }
        if (type == QuestionType.MULTIPLE_CHOICE && mcKey.isNullOrBlank()) {
            _actionError.value = "Pilih kunci jawaban A–E untuk soal pilihan ganda."
            return
        }

        val qId = existingQuestion?.id ?: "q_${System.currentTimeMillis()}"
        val nextOrder = existingQuestion?.order ?: ((success.questions.maxOfOrNull { it.order } ?: 0) + 1)
        val targetQuestion = Question(
            id = qId,
            assessmentId = assessment.id,
            teacherId = user.id,
            order = nextOrder,
            type = type,
            prompt = prompt.trim(),
            options = cleanOptions,
            essayRubricText = if (type == QuestionType.ESSAY) essayRubricText.trim() else "",
            topicTag = topicTag.ifBlank { "Keanekaragaman Hayati" },
            maxScore = if (type == QuestionType.ESSAY) 4 else 10,
            allowedUids = assessment.allowedUids
        )

        viewModelScope.launch {
            _isBusy.value = true
            clearFeedbackMessages()
            try {
                assessmentRepository.upsertQuestionAndKey(
                    assessment = assessment,
                    question = targetQuestion,
                    mcKey = mcKey,
                    essayModelGuide = essayModelGuide
                ).onSuccess {
                    _actionMessage.value = "Butir soal dan kunci guru tersimpan aman secara terpisah."
                }.onFailure { err ->
                    _actionError.value = err.localizedMessage ?: "Gagal menyimpan soal."
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun moveQuestion(questionId: String, moveUp: Boolean) {
        val success = (uiState.value as? UiState.Success)?.data ?: return
        val assessment = success.selectedAssessment ?: return
        if (assessment.isDemoData) return
        val list = success.questions.sortedBy { it.order }.toMutableList()
        val idx = list.indexOfFirst { it.id == questionId }
        if (idx == -1) return
        val targetIdx = if (moveUp) idx - 1 else idx + 1
        if (targetIdx !in list.indices) return
        val item = list.removeAt(idx)
        list.add(targetIdx, item)

        viewModelScope.launch {
            _isBusy.value = true
            try {
                assessmentRepository.reorderQuestions(assessment.id, list)
                    .onSuccess { _actionMessage.value = "Urutan soal diperbarui." }
                    .onFailure { _actionError.value = it.localizedMessage ?: "Gagal mengubah urutan soal." }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun deleteQuestion(questionId: String) {
        val success = (uiState.value as? UiState.Success)?.data ?: return
        val assessment = success.selectedAssessment ?: return
        if (assessment.isDemoData) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                assessmentRepository.deleteQuestion(assessment.id, questionId)
                    .onSuccess { _actionMessage.value = "Soal dihapus dari asesmen." }
                    .onFailure { _actionError.value = it.localizedMessage ?: "Gagal menghapus soal." }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun gradeAndPublishAttempt(
        attempt: AssessmentAttempt,
        essayRubricScores: Map<String, Int>,
        essayFeedbacks: Map<String, String>,
        overallFeedback: String,
        publishScore: Boolean
    ) {
        val success = (uiState.value as? UiState.Success)?.data ?: return
        val user = activeUser.value ?: return
        val assessment = success.selectedAssessment ?: return
        if (user.role != UserRole.TEACHER || assessment.isDemoData) return

        viewModelScope.launch {
            _isBusy.value = true
            clearFeedbackMessages()
            try {
                assessmentRepository.gradeAttemptWithAnswerKeys(
                    attempt = attempt,
                    assessment = assessment,
                    questions = success.questions,
                    essayRubricScores = essayRubricScores,
                    essayFeedbacks = essayFeedbacks,
                    overallFeedback = overallFeedback,
                    publishScore = publishScore,
                    actorName = user.displayName
                ).onSuccess { graded ->
                    _actionMessage.value = if (publishScore) {
                        "Penilaian selesai & dipublikasikan ke ${graded.studentName.ifBlank { "murid" }} (PG: ${graded.mcAutoScore}, Uraian: ${graded.essayScore}, Total: ${graded.totalScore})."
                    } else {
                        "Penilaian PG otomatis & rubrik uraian 0–4 tersimpan sebagai draf guru (belum dipublikasikan ke murid)."
                    }
                }.onFailure { err ->
                    _actionError.value = err.localizedMessage ?: "Gagal menilai jawaban murid."
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun reopenAttemptForRevision(attempt: AssessmentAttempt, teacherNote: String) {
        val user = activeUser.value ?: return
        if (user.role != UserRole.TEACHER) return
        viewModelScope.launch {
            _isBusy.value = true
            clearFeedbackMessages()
            try {
                assessmentRepository.reopenAttemptForRevision(attempt, teacherNote, user.displayName)
                    .onSuccess {
                        _actionMessage.value = "Kesempatan revisi dibuka untuk ${attempt.studentName.ifBlank { "murid" }}."
                    }
                    .onFailure { err ->
                        _actionError.value = err.localizedMessage ?: "Gagal membuka revisi."
                    }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveSkillAssessment(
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
    ) {
        val success = (uiState.value as? UiState.Success)?.data ?: return
        val user = activeUser.value ?: return
        val classRoom = success.selectedClass
        if (user.role != UserRole.TEACHER || classRoom == null) {
            _actionError.value = "Pilih kelas terlebih dahulu untuk menilai keterampilan murid."
            return
        }
        if (studentId.isBlank()) {
            _actionError.value = "Pilih murid terlebih dahulu."
            return
        }
        val avg = Stage7ScoringEngine.computeSkillScorePercent(
            inquiryScore,
            conservationSolutionScore,
            synthesisConclusionScore
        )
        val model = SkillAssessment(
            id = "${studentId}_${DemoParijotoData.demoModule.id}",
            studentId = studentId,
            studentName = studentName,
            teacherId = user.id,
            classId = classRoom.id,
            moduleId = DemoParijotoData.demoModule.id,
            inquiryScore = inquiryScore.coerceIn(1, 4),
            inquiryNote = inquiryNote,
            conservationSolutionScore = conservationSolutionScore.coerceIn(1, 4),
            conservationSolutionNote = conservationSolutionNote,
            synthesisConclusionScore = synthesisConclusionScore.coerceIn(1, 4),
            synthesisConclusionNote = synthesisConclusionNote,
            totalRawScore = inquiryScore + conservationSolutionScore + synthesisConclusionScore,
            averageScore = avg,
            feedback = overallFeedback,
            published = publish
        )
        viewModelScope.launch {
            _isBusy.value = true
            clearFeedbackMessages()
            try {
                assessmentRepository.saveSkillAssessment(model)
                    .onSuccess {
                        _actionMessage.value = "Penilaian keterampilan $studentName tersimpan (Nilai: $avg)."
                    }
                    .onFailure { err ->
                        _actionError.value = err.localizedMessage ?: "Gagal menyimpan penilaian keterampilan."
                    }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveAttitudeObservation(
        studentId: String,
        studentName: String,
        collaborationScore: Int,
        collaborationNote: String,
        natureEthicsFaithScore: Int,
        natureEthicsFaithNote: String,
        observationNote: String,
        publish: Boolean
    ) {
        val success = (uiState.value as? UiState.Success)?.data ?: return
        val user = activeUser.value ?: return
        val classRoom = success.selectedClass
        if (user.role != UserRole.TEACHER || classRoom == null) {
            _actionError.value = "Pilih kelas terlebih dahulu untuk mencatat observasi sikap."
            return
        }
        if (studentId.isBlank()) {
            _actionError.value = "Pilih murid terlebih dahulu."
            return
        }
        val obs = AttitudeObservation(
            id = "${studentId}_${DemoParijotoData.demoModule.id}",
            studentId = studentId,
            studentName = studentName,
            teacherId = user.id,
            classId = classRoom.id,
            moduleId = DemoParijotoData.demoModule.id,
            collaborationScore = collaborationScore.coerceIn(1, 4),
            collaborationNote = collaborationNote,
            natureEthicsFaithScore = natureEthicsFaithScore.coerceIn(1, 4),
            natureEthicsFaithNote = natureEthicsFaithNote,
            observationNote = observationNote,
            published = publish
        )
        viewModelScope.launch {
            _isBusy.value = true
            clearFeedbackMessages()
            try {
                assessmentRepository.saveAttitudeObservation(obs)
                    .onSuccess {
                        _actionMessage.value = if (publish) {
                            "Observasi sikap $studentName tersimpan dan dipublikasikan ke murid."
                        } else {
                            "Draf observasi sikap $studentName tersimpan (belum terlihat oleh murid)."
                        }
                    }
                    .onFailure { err ->
                        _actionError.value = err.localizedMessage ?: "Gagal menyimpan observasi sikap."
                    }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun uploadCampaignMedia(bytes: ByteArray, fileExtension: String = "jpg", contentType: String = "image/jpeg") {
        val success = (uiState.value as? UiState.Success)?.data ?: return
        val user = activeUser.value ?: return
        val classRoom = success.selectedClass
        if (user.role != UserRole.STUDENT || classRoom == null) {
            _actionError.value = "Gabung kelas terlebih dahulu sebelum mengunggah media kampanye."
            return
        }
        val validationError = runCatching {
            FirebaseStorageRepository.validateImageUpload(bytes, contentType)
        }.exceptionOrNull()
        if (validationError != null) {
            _actionError.value = validationError.message ?: "Berkas poster tidak memenuhi syarat (maks 5 MB)."
            return
        }
        val safeExt = fileExtension.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "jpg" }
        val storagePath = "digital_campaigns/${classRoom.id}/${user.id}/poster_${System.currentTimeMillis()}.$safeExt"
        viewModelScope.launch {
            _isBusy.value = true
            clearFeedbackMessages()
            try {
                storageRepository.uploadPblEvidence(storagePath, bytes, contentType)
                    .onSuccess { uploadedPath ->
                        uploadedCampaignStoragePath.value = uploadedPath
                        _actionMessage.value = "Media poster kampanye berhasil diunggah ke penyimpanan aman."
                    }
                    .onFailure { err ->
                        _actionError.value = err.localizedMessage ?: "Gagal mengunggah media kampanye."
                    }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveOrSubmitDigitalProject(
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
    ) {
        val success = (uiState.value as? UiState.Success)?.data ?: return
        val user = activeUser.value ?: return
        val classRoom = success.selectedClass
        if (user.role != UserRole.STUDENT || classRoom == null) {
            _actionError.value = "Gabung ke kelas aktif terlebih dahulu sebelum mengerjakan proyek kampanye."
            return
        }
        val project = DigitalProject(
            id = "${user.id}_${DemoParijotoData.demoModule.id}",
            studentId = user.id,
            studentName = user.displayName,
            teacherId = classRoom.teacherId,
            classId = classRoom.id,
            moduleId = DemoParijotoData.demoModule.id,
            title = title,
            problemStatement = problemStatement,
            claimText = claimText,
            evidenceText = evidenceText,
            reasoningText = reasoningText,
            callToAction = callToAction,
            captionText = captionText,
            mediaType = mediaType,
            storagePath = storagePath ?: uploadedCampaignStoragePath.value,
            externalLink = externalLink,
            referenceSources = referenceSources
        )
        viewModelScope.launch {
            _isBusy.value = true
            clearFeedbackMessages()
            try {
                assessmentRepository.saveOrSubmitDigitalProject(project, submit, user.displayName)
                    .onSuccess {
                        _actionMessage.value = if (submit) {
                            "Proyek kampanye digital berhasil dikirim untuk ditinjau guru."
                        } else {
                            "Draf proyek kampanye digital tersimpan."
                        }
                    }
                    .onFailure { err ->
                        _actionError.value = err.localizedMessage ?: "Gagal menyimpan proyek kampanye digital."
                    }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun reviewDigitalProject(
        project: DigitalProject,
        requestRevision: Boolean,
        score: Int?,
        publishScore: Boolean,
        feedback: String
    ) {
        val user = activeUser.value ?: return
        if (user.role != UserRole.TEACHER) return
        val nextStatus = if (requestRevision) SubmissionStatus.NEEDS_REVISION else SubmissionStatus.GRADED
        viewModelScope.launch {
            _isBusy.value = true
            clearFeedbackMessages()
            try {
                assessmentRepository.reviewDigitalProject(
                    project = project,
                    status = nextStatus,
                    score = if (requestRevision) null else score,
                    scorePublished = !requestRevision && publishScore,
                    feedback = feedback,
                    actorName = user.displayName
                ).onSuccess {
                    _actionMessage.value = if (requestRevision) {
                        "Proyek ${project.studentName.ifBlank { "murid" }} dikembalikan untuk revisi."
                    } else {
                        "Penilaian proyek kampanye ${project.studentName.ifBlank { "murid" }} tersimpan."
                    }
                }.onFailure { err ->
                    _actionError.value = err.localizedMessage ?: "Gagal meninjau proyek kampanye digital."
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun submitIndividualReflection(
        synthesisSummary: String,
        newUnderstanding: String,
        actionCommitment: String
    ) {
        val success = (uiState.value as? UiState.Success)?.data ?: return
        val user = activeUser.value ?: return
        val classRoom = success.selectedClass
        if (user.role != UserRole.STUDENT || classRoom == null) {
            _actionError.value = "Gabung ke kelas aktif terlebih dahulu sebelum mengirim refleksi individu."
            return
        }
        val reflection = StudentReflection(
            id = "${user.id}_${DemoParijotoData.demoModule.id}",
            studentId = user.id,
            teacherId = classRoom.teacherId,
            classId = classRoom.id,
            moduleId = DemoParijotoData.demoModule.id,
            synthesisSummary = synthesisSummary.trim(),
            personalReflection = newUnderstanding.trim(),
            realActionCommitment = actionCommitment.trim()
        )
        viewModelScope.launch {
            _isBusy.value = true
            clearFeedbackMessages()
            try {
                assessmentRepository.submitReflection(reflection)
                    .onSuccess {
                        _actionMessage.value = "Refleksi pemahaman baru dan komitmen tindakan nyata tersimpan."
                    }
                    .onFailure { err ->
                        _actionError.value = err.localizedMessage ?: "Gagal menyimpan refleksi individu."
                    }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveGradeWeightConfig(
        knowledgeWeight: Int,
        skillWeight: Int,
        projectWeight: Int,
        attitudeWeight: Int
    ) {
        val success = (uiState.value as? UiState.Success)?.data ?: return
        val user = activeUser.value ?: return
        val classRoom = success.selectedClass
        if (user.role != UserRole.TEACHER || classRoom == null) {
            _actionError.value = "Pilih kelas terlebih dahulu untuk mengatur bobot nilai akhir."
            return
        }
        val config = GradeWeightConfig(
            classId = classRoom.id,
            teacherId = user.id,
            moduleId = DemoParijotoData.demoModule.id,
            isConfigured = true,
            knowledgeWeightPercent = knowledgeWeight.coerceIn(0, 100),
            skillWeightPercent = skillWeight.coerceIn(0, 100),
            projectWeightPercent = projectWeight.coerceIn(0, 100),
            attitudeWeightPercent = attitudeWeight.coerceIn(0, 100)
        )
        if (!config.isValidConfiguration()) {
            _actionError.value = "Total bobot harus tepat 100% (saat ini ${config.totalWeightPercent}%)."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            clearFeedbackMessages()
            try {
                assessmentRepository.saveGradeWeightConfig(config)
                    .onSuccess {
                        _actionMessage.value = "Konfigurasi bobot nilai akhir kelas ${classRoom.name} berhasil disimpan (Total 100%)."
                    }
                    .onFailure { err ->
                        _actionError.value = err.localizedMessage ?: "Gagal menyimpan konfigurasi bobot."
                    }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveStudentRecapNote(recap: StudentRecapRow, teacherNote: String) {
        val success = (uiState.value as? UiState.Success)?.data ?: return
        val user = activeUser.value ?: return
        val classRoom = success.selectedClass
        if (user.role != UserRole.TEACHER || classRoom == null) return

        val predicate = recap.finalNumericGrade?.let { Stage7RecapBuilder.computePredicate(it) }
            ?: "Bobot belum ditentukan guru"
        val grade = Grade(
            id = "${recap.studentId}_${DemoParijotoData.demoModule.id}",
            studentId = recap.studentId,
            teacherId = user.id,
            classId = classRoom.id,
            moduleId = DemoParijotoData.demoModule.id,
            preTestScore = recap.preTestScore,
            activity1Score = recap.activity1Score,
            activity2Score = recap.activity2Score,
            postTestScore = recap.postTestScore,
            skillAverage = recap.skillAssessment?.averageScore,
            attitudeAverage = recap.attitudeObservation?.let {
                Stage7ScoringEngine.computeAttitudePercent(it.collaborationScore, it.natureEthicsFaithScore)
            },
            projectScore = recap.digitalProject?.score,
            finalNumericGrade = recap.finalNumericGrade,
            predicate = predicate,
            teacherNote = teacherNote
        )
        viewModelScope.launch {
            _isBusy.value = true
            clearFeedbackMessages()
            try {
                assessmentRepository.saveOrUpdateGradeRecap(grade)
                    .onSuccess {
                        _actionMessage.value = "Rekap & catatan guru untuk ${recap.studentName} tersimpan."
                    }
                    .onFailure { err ->
                        _actionError.value = err.localizedMessage ?: "Gagal menyimpan rekap nilai."
                    }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun buildClassCsvReport(): Pair<String, String>? {
        val success = (uiState.value as? UiState.Success)?.data ?: return null
        val user = activeUser.value ?: return null
        val classRoom = success.selectedClass
        if (user.role != UserRole.TEACHER || classRoom == null) {
            _actionError.value = "Pilih kelas terlebih dahulu untuk mengekspor laporan."
            return null
        }
        val safeClassName = classRoom.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "Kelas" }
        val fileName = "Laporan_${safeClassName}_${classRoom.classCode}.csv"
        val csvContent = Stage7ReportExporter.buildClassCsvReport(
            className = classRoom.name,
            classCode = classRoom.classCode,
            weightConfig = success.gradeWeightConfig,
            rows = success.classRecapRows
        )
        return fileName to csvContent
    }

    fun logReportExported(fileName: String) {
        val success = (uiState.value as? UiState.Success)?.data ?: return
        val user = activeUser.value ?: return
        val classRoom = success.selectedClass ?: return
        _actionMessage.value = "Laporan kelas CSV berhasil diekspor: $fileName"
        viewModelScope.launch {
            assessmentRepository.recordClassAuditLog(
                classId = classRoom.id,
                actorId = user.id,
                actorName = user.displayName,
                actorRole = user.role,
                action = "REPORT_EXPORTED",
                details = "Mengekspor laporan kelas CSV ($fileName, ${success.classRecapRows.size} murid)"
            )
        }
    }

    override fun onCleared() {
        autoSaveJob?.cancel()
        timerJob?.cancel()
        super.onCleared()
    }
}
