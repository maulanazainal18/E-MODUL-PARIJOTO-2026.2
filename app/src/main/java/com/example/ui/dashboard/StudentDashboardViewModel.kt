package com.example.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.demo.DemoParijotoData
import com.example.data.remote.unwrapFirestoreError
import com.example.domain.model.Assessment
import com.example.domain.model.Module
import com.example.domain.model.PBLPhase
import com.example.domain.model.PBLPhaseStatus
import com.example.domain.model.PBLProgress
import com.example.domain.model.User
import com.example.domain.repository.AssessmentRepository
import com.example.domain.repository.ModuleRepository
import com.example.domain.repository.PblRepository
import com.example.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class StudentDashboardData(
    val module: Module,
    val progress: PBLProgress,
    val phases: List<PBLPhase>,
    val assessments: List<Assessment>,
    val isUsingDemoData: Boolean
)

@HiltViewModel
class StudentDashboardViewModel @Inject constructor(
    private val moduleRepository: ModuleRepository,
    private val pblRepository: PblRepository,
    private val assessmentRepository: AssessmentRepository
) : ViewModel() {

    private val activeUser = MutableStateFlow<User?>(null)

    fun bindUser(user: User) {
        if (activeUser.value?.id != user.id) {
            activeUser.value = user
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<UiState<StudentDashboardData>> = activeUser
        .flatMapLatest { user ->
            if (user == null || user.id.isBlank()) {
                flowOf(UiState.Loading)
            } else {
                combine(
                    moduleRepository.observeModules(user.id),
                    pblRepository.observeStudentProgress(user.id, DemoParijotoData.demoModule.id),
                    assessmentRepository.observeAssessments(DemoParijotoData.demoModule.id, user.id)
                ) { modules, liveProgress, assessments ->
                    val useDemo = modules.isEmpty() && liveProgress == null
                    val resolvedProgress = liveProgress ?: DemoParijotoData.demoProgress
                    val resolvedPhases = DemoParijotoData.demoPblPhases.map { phase ->
                        val status = resolvedProgress.phaseStatuses[phase.phaseType]
                            ?: if (useDemo) phase.status else if (phase.order == 1) PBLPhaseStatus.AVAILABLE else PBLPhaseStatus.LOCKED
                        phase.copy(status = status, isDemoData = useDemo)
                    }
                    UiState.Success(
                        StudentDashboardData(
                            module = modules.firstOrNull() ?: DemoParijotoData.demoModule,
                            progress = resolvedProgress,
                            phases = resolvedPhases,
                            assessments = assessments.ifEmpty { DemoParijotoData.demoAssessments },
                            isUsingDemoData = useDemo
                        )
                    ) as UiState<StudentDashboardData>
                }.catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    emit(UiState.Error(root.localizedMessage ?: "Gagal memuat dashboard murid."))
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )
}
