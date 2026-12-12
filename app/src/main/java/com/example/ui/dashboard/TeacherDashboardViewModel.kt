package com.example.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.demo.DemoParijotoData
import com.example.data.remote.unwrapFirestoreError
import com.example.domain.model.Assessment
import com.example.domain.model.ClassRoom
import com.example.domain.model.Module
import com.example.domain.model.PBLPhase
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.domain.repository.AssessmentRepository
import com.example.domain.repository.ModuleRepository
import com.example.domain.repository.PblRepository
import com.example.domain.repository.SchoolClassRepository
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

data class TeacherDashboardData(
    val classes: List<ClassRoom>,
    val module: Module,
    val pblPhases: List<PBLPhase>,
    val assessments: List<Assessment>,
    val pendingSubmissionCount: Int,
    val isUsingDemoData: Boolean
)

@HiltViewModel
class TeacherDashboardViewModel @Inject constructor(
    private val classRepository: SchoolClassRepository,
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
    val uiState: StateFlow<UiState<TeacherDashboardData>> = activeUser
        .flatMapLatest { user ->
            if (user == null || user.id.isBlank()) {
                flowOf(UiState.Loading)
            } else {
                combine(
                    classRepository.observeClasses(user.id, UserRole.TEACHER),
                    moduleRepository.observeModules(user.id),
                    pblRepository.observeSubmissions(user.id, UserRole.TEACHER, DemoParijotoData.demoModule.id),
                    assessmentRepository.observeAssessments(DemoParijotoData.demoModule.id, user.id)
                ) { classes, modules, submissions, assessments ->
                    val useDemo = classes.isEmpty() && modules.isEmpty()
                    UiState.Success(
                        TeacherDashboardData(
                            classes = classes.ifEmpty { DemoParijotoData.demoClasses },
                            module = modules.firstOrNull() ?: DemoParijotoData.demoModule,
                            pblPhases = DemoParijotoData.demoPblPhases,
                            assessments = assessments.ifEmpty { DemoParijotoData.demoAssessments },
                            pendingSubmissionCount = if (useDemo) 6 else submissions.size,
                            isUsingDemoData = useDemo
                        )
                    ) as UiState<TeacherDashboardData>
                }.catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    emit(UiState.Error(root.localizedMessage ?: "Gagal memuat dashboard guru."))
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )
}
