package com.example.ui.classroom

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.demo.DemoParijotoData
import com.example.data.remote.unwrapFirestoreError
import com.example.domain.model.ClassMember
import com.example.domain.model.ClassRoom
import com.example.domain.model.StudyGroup
import com.example.domain.model.User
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

data class ClassUiData(
    val classes: List<ClassRoom>,
    val selectedClass: ClassRoom?,
    val groups: List<StudyGroup>,
    val members: List<ClassMember>,
    val isUsingDemoData: Boolean
)

@HiltViewModel
class ClassViewModel @Inject constructor(
    private val classRepository: SchoolClassRepository
) : ViewModel() {

    private val activeUser = MutableStateFlow<User?>(null)
    private val selectedClassId = MutableStateFlow<String?>(null)

    fun bindUser(user: User) {
        if (activeUser.value?.id != user.id) {
            activeUser.value = user
        }
    }

    fun selectClass(classId: String) {
        selectedClassId.value = classId
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<UiState<ClassUiData>> = activeUser
        .flatMapLatest { user ->
            if (user == null || user.id.isBlank()) {
                flowOf(UiState.Loading)
            } else {
                classRepository.observeClasses(user.id, user.role)
                    .flatMapLatest { liveClasses ->
                        val useDemo = liveClasses.isEmpty()
                        val effectiveClasses = liveClasses.ifEmpty { DemoParijotoData.demoClasses }
                        val currentId = selectedClassId.value ?: effectiveClasses.firstOrNull()?.id.orEmpty()
                        val selected = effectiveClasses.firstOrNull { it.id == currentId }
                            ?: effectiveClasses.firstOrNull()

                        if (useDemo || selected == null) {
                            flowOf(
                                UiState.Success(
                                    ClassUiData(
                                        classes = effectiveClasses,
                                        selectedClass = selected,
                                        groups = DemoParijotoData.demoStudyGroups,
                                        members = DemoParijotoData.demoClassMembers,
                                        isUsingDemoData = true
                                    )
                                ) as UiState<ClassUiData>
                            )
                        } else {
                            combine(
                                classRepository.observeStudyGroups(selected.id, user.id, user.role),
                                classRepository.observeClassMembers(selected.id, user.id, user.role)
                            ) { groups, members ->
                                UiState.Success(
                                    ClassUiData(
                                        classes = effectiveClasses,
                                        selectedClass = selected,
                                        groups = groups,
                                        members = members,
                                        isUsingDemoData = false
                                    )
                                ) as UiState<ClassUiData>
                            }
                        }
                    }
                    .catch { error ->
                        val root = unwrapFirestoreError(error) ?: throw error
                        emit(UiState.Error(root.localizedMessage ?: "Gagal memuat data kelas."))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )
}
