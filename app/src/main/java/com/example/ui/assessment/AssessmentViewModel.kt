package com.example.ui.assessment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.demo.DemoParijotoData
import com.example.data.remote.unwrapFirestoreError
import com.example.domain.model.Assessment
import com.example.domain.model.AttitudeObservation
import com.example.domain.model.DigitalProject
import com.example.domain.model.EssayRubricCriterion
import com.example.domain.model.Grade
import com.example.domain.model.SkillAssessment
import com.example.domain.model.User
import com.example.domain.repository.AssessmentRepository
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

data class AssessmentHomeData(
    val assessments: List<Assessment>,
    val rubricCriteria: List<EssayRubricCriterion>,
    val skillAssessment: SkillAssessment,
    val attitudeObservation: AttitudeObservation,
    val digitalProject: DigitalProject,
    val grade: Grade,
    val isUsingDemoData: Boolean
)

@HiltViewModel
class AssessmentViewModel @Inject constructor(
    private val assessmentRepository: AssessmentRepository
) : ViewModel() {

    private val activeUser = MutableStateFlow<User?>(null)

    fun bindUser(user: User) {
        if (activeUser.value?.id != user.id) {
            activeUser.value = user
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<UiState<AssessmentHomeData>> = activeUser
        .flatMapLatest { user ->
            if (user == null || user.id.isBlank()) {
                flowOf(UiState.Loading)
            } else {
                combine(
                    assessmentRepository.observeAssessments(DemoParijotoData.demoModule.id, user.id),
                    assessmentRepository.observeSkillAssessments(user.id, user.role),
                    assessmentRepository.observeAttitudeObservations(user.id, user.role),
                    assessmentRepository.observeGrades(user.id, user.role)
                ) { assessments, skills, attitudes, grades ->
                    val useDemo = assessments.isEmpty() && skills.isEmpty() && grades.isEmpty()
                    UiState.Success(
                        AssessmentHomeData(
                            assessments = assessments.ifEmpty { DemoParijotoData.demoAssessments },
                            rubricCriteria = DemoParijotoData.demoEssayRubric,
                            skillAssessment = skills.firstOrNull() ?: DemoParijotoData.demoSkillAssessment,
                            attitudeObservation = attitudes.firstOrNull() ?: DemoParijotoData.demoAttitudeObservation,
                            digitalProject = DemoParijotoData.demoDigitalProject,
                            grade = grades.firstOrNull() ?: DemoParijotoData.demoGrade,
                            isUsingDemoData = useDemo
                        )
                    ) as UiState<AssessmentHomeData>
                }.catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    emit(UiState.Error(root.localizedMessage ?: "Gagal memuat data asesmen."))
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )
}
