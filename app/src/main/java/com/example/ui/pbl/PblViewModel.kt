package com.example.ui.pbl

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.demo.DemoParijotoData
import com.example.data.remote.unwrapFirestoreError
import com.example.domain.model.ActivitySubmission
import com.example.domain.model.PBLPhase
import com.example.domain.model.PBLPhaseStatus
import com.example.domain.model.PBLPhaseType
import com.example.domain.model.PBLProgress
import com.example.domain.model.SubmissionStatus
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.domain.repository.PblRepository
import com.example.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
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
    val phases: List<PBLPhase>,
    val progress: PBLProgress,
    val submissions: List<ActivitySubmission>,
    val isUsingDemoData: Boolean
)

@HiltViewModel
class PblViewModel @Inject constructor(
    private val pblRepository: PblRepository
) : ViewModel() {

    private val activeUser = MutableStateFlow<User?>(null)
    private val _selectedPhase = MutableStateFlow(PBLPhaseType.ORIENTATION)
    val selectedPhase: StateFlow<PBLPhaseType> = _selectedPhase.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    fun bindUser(user: User) {
        if (activeUser.value?.id != user.id) {
            activeUser.value = user
        }
    }

    fun selectPhase(phaseType: PBLPhaseType) {
        _selectedPhase.value = phaseType
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<UiState<PblFlowUiData>> = activeUser
        .flatMapLatest { user ->
            if (user == null || user.id.isBlank()) {
                flowOf(UiState.Loading)
            } else {
                val moduleId = DemoParijotoData.demoModule.id
                val progressFlow = if (user.role == UserRole.STUDENT) {
                    pblRepository.observeStudentProgress(user.id, moduleId)
                } else {
                    flowOf(null)
                }
                combine(
                    progressFlow,
                    pblRepository.observeSubmissions(user.id, user.role, moduleId)
                ) { liveProgress, liveSubmissions ->
                    val useDemo = liveProgress == null && liveSubmissions.isEmpty()
                    val progress = liveProgress ?: DemoParijotoData.demoProgress
                    val phases = DemoParijotoData.demoPblPhases.map { phase ->
                        val status = progress.phaseStatuses[phase.phaseType]
                            ?: if (useDemo) phase.status else PBLPhaseStatus.NOT_STARTED
                        phase.copy(status = status, isDemoData = useDemo)
                    }
                    UiState.Success(
                        PblFlowUiData(
                            phases = phases,
                            progress = progress,
                            submissions = liveSubmissions,
                            isUsingDemoData = useDemo
                        )
                    ) as UiState<PblFlowUiData>
                }.catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    emit(UiState.Error(root.localizedMessage ?: "Gagal memuat alur 5 fase PBL."))
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    fun saveDraftEvidence(
        user: User,
        phaseType: PBLPhaseType,
        title: String,
        summary: String,
        claim: String?,
        evidence: String?,
        reasoning: String?
    ) {
        if (user.role != UserRole.STUDENT) {
            _actionMessage.value = "Mode Guru: Guru memantau dan meninjau pengumpulan murid."
            return
        }
        viewModelScope.launch {
            val submission = ActivitySubmission(
                id = "",
                studentId = user.id,
                teacherId = "teacher_pending_assignment",
                classId = user.classIds.firstOrNull() ?: "demo_x_mipa_1",
                moduleId = DemoParijotoData.demoModule.id,
                phaseType = phaseType,
                activityId = "act_${phaseType.phaseNumber}_1",
                title = title.ifBlank { "Bukti ${phaseType.shortTitle}" },
                contentSummary = summary.ifBlank { "Ringkasan bukti aktivitas PBL Fase ${phaseType.phaseNumber}" },
                claimText = claim?.takeIf { it.isNotBlank() },
                evidenceText = evidence?.takeIf { it.isNotBlank() },
                reasoningText = reasoning?.takeIf { it.isNotBlank() },
                status = SubmissionStatus.SUBMITTED
            )
            val result = pblRepository.submitActivity(submission)
            _actionMessage.value = result.fold(
                onSuccess = { "Bukti Fase ${phaseType.phaseNumber} berhasil dikirim ke Firestore." },
                onFailure = { err ->
                    "Gagal mengirim bukti: ${err.localizedMessage ?: "Periksa koneksi/aturan kelas."}"
                }
            )
        }
    }
}
