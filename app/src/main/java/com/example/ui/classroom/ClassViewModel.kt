package com.example.ui.classroom

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.demo.DemoParijotoData
import com.example.data.remote.unwrapFirestoreError
import com.example.domain.model.ClassMember
import com.example.domain.model.ClassRoom
import com.example.domain.model.GroupTask
import com.example.domain.model.GroupTaskStatus
import com.example.domain.model.StudyGroup
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.domain.repository.SchoolClassRepository
import com.example.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ClassListUiData(
    val classes: List<ClassRoom>,
    val isUsingDemoData: Boolean
)

data class ClassDetailUiData(
    val classRoom: ClassRoom?,
    val groups: List<StudyGroup>,
    val members: List<ClassMember>,
    val isDemo: Boolean
)

data class GroupDetailUiData(
    val classRoom: ClassRoom?,
    val group: StudyGroup?,
    val allGroupsInClass: List<StudyGroup>,
    val classMembers: List<ClassMember>,
    val tasks: List<GroupTask>,
    val isDemo: Boolean
)

data class ClassActionState(
    val isSubmitting: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false
)

@HiltViewModel
class ClassViewModel @Inject constructor(
    private val classRepository: SchoolClassRepository
) : ViewModel() {

    private val activeUser = MutableStateFlow<User?>(null)
    private val _actionState = MutableStateFlow(ClassActionState())
    val actionState: StateFlow<ClassActionState> = _actionState.asStateFlow()

    fun bindUser(user: User) {
        if (activeUser.value?.id != user.id || activeUser.value?.isApproved != user.isApproved) {
            activeUser.value = user
        }
    }

    fun clearActionMessage() {
        _actionState.value = _actionState.value.copy(message = null, isError = false)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val classListState: StateFlow<UiState<ClassListUiData>> = activeUser
        .flatMapLatest { user ->
            if (user == null || user.id.isBlank()) {
                flowOf(UiState.Loading)
            } else {
                classRepository.observeClasses(user.id, user.role)
                    .map { liveClasses ->
                        val isDemo = liveClasses.isEmpty()
                        val list = if (isDemo) DemoParijotoData.demoClasses else liveClasses
                        UiState.Success(
                            ClassListUiData(
                                classes = list,
                                isUsingDemoData = isDemo
                            )
                        ) as UiState<ClassListUiData>
                    }
                    .catch { error ->
                        val root = unwrapFirestoreError(error) ?: throw error
                        emit(UiState.Error(root.localizedMessage ?: "Gagal memuat daftar kelas."))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeClassDetail(classId: String): Flow<UiState<ClassDetailUiData>> = activeUser
        .flatMapLatest { user ->
            if (user == null || classId.isBlank()) {
                flowOf(UiState.Loading)
            } else if (classId.startsWith("demo_")) {
                val demoClass = DemoParijotoData.demoClasses.firstOrNull { it.id == classId }
                val demoGroups = DemoParijotoData.demoStudyGroups.filter { it.classId == classId }
                val demoMembers = DemoParijotoData.demoClassMembers.filter { it.classId == classId }
                flowOf(
                    if (demoClass == null) {
                        UiState.Empty("Kelas Tidak Ditemukan", "Kelas demonstrasi tidak tersedia.")
                    } else {
                        UiState.Success(
                            ClassDetailUiData(
                                classRoom = demoClass,
                                groups = demoGroups,
                                members = demoMembers,
                                isDemo = true
                            )
                        )
                    }
                )
            } else {
                combine(
                    classRepository.observeClassById(classId),
                    classRepository.observeStudyGroups(classId, user.id, user.role),
                    classRepository.observeClassMembers(classId, user.id, user.role)
                ) { room, groups, members ->
                    if (room == null) {
                        UiState.Empty(
                            title = "Kelas Tidak Ditemukan",
                            message = "Data kelas tidak ditemukan atau Anda tidak memiliki akses ke kelas ini."
                        )
                    } else {
                        UiState.Success(
                            ClassDetailUiData(
                                classRoom = room,
                                groups = groups,
                                members = members,
                                isDemo = false
                            )
                        )
                    }
                }.catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    emit(UiState.Error(root.localizedMessage ?: "Gagal memuat detail kelas."))
                }
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeGroupDetail(classId: String, groupId: String): Flow<UiState<GroupDetailUiData>> = activeUser
        .flatMapLatest { user ->
            if (user == null || classId.isBlank() || groupId.isBlank()) {
                flowOf(UiState.Loading)
            } else if (classId.startsWith("demo_")) {
                val demoClass = DemoParijotoData.demoClasses.firstOrNull { it.id == classId }
                val demoGroups = DemoParijotoData.demoStudyGroups.filter { it.classId == classId }
                val demoGroup = demoGroups.firstOrNull { it.id == groupId }
                val demoMembers = DemoParijotoData.demoClassMembers.filter { it.classId == classId }
                val demoTasks = DemoParijotoData.demoGroupTasks.filter { it.groupId == groupId }
                flowOf(
                    if (demoGroup == null) {
                        UiState.Empty("Kelompok Tidak Ditemukan", "Kelompok belajar demonstrasi tidak tersedia.")
                    } else {
                        UiState.Success(
                            GroupDetailUiData(
                                classRoom = demoClass,
                                group = demoGroup,
                                allGroupsInClass = demoGroups,
                                classMembers = demoMembers,
                                tasks = demoTasks,
                                isDemo = true
                            )
                        )
                    }
                )
            } else {
                combine(
                    classRepository.observeClassById(classId),
                    classRepository.observeStudyGroupById(classId, groupId),
                    classRepository.observeStudyGroups(classId, user.id, user.role),
                    classRepository.observeClassMembers(classId, user.id, user.role),
                    classRepository.observeGroupTasks(classId, groupId, user.id, user.role)
                ) { room, group, allGroups, members, tasks ->
                    if (group == null) {
                        UiState.Empty(
                            title = "Kelompok Tidak Ditemukan",
                            message = "Kelompok belajar tidak ditemukan atau Anda tidak memiliki akses."
                        )
                    } else {
                        UiState.Success(
                            GroupDetailUiData(
                                classRoom = room,
                                group = group,
                                allGroupsInClass = allGroups,
                                classMembers = members,
                                tasks = tasks,
                                isDemo = false
                            )
                        )
                    }
                }.catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    emit(UiState.Error(root.localizedMessage ?: "Gagal memuat detail kelompok."))
                }
            }
        }

    fun createClass(
        user: User,
        name: String,
        description: String,
        gradeLevel: String,
        fase: String,
        academicYear: String,
        onSuccess: (ClassRoom) -> Unit
    ) {
        if (user.role != UserRole.TEACHER || !user.isApproved) {
            setError("Hanya guru terverifikasi yang dapat membuat kelas.")
            return
        }
        viewModelScope.launch {
            _actionState.value = ClassActionState(isSubmitting = true)
            val result = classRepository.createClass(
                teacher = user,
                name = name,
                description = description,
                gradeLevel = gradeLevel,
                fase = fase,
                academicYear = academicYear
            )
            result.onSuccess { created ->
                _actionState.value = ClassActionState(
                    isSubmitting = false,
                    message = "Kelas ${created.name} berhasil dibuat (Kode: ${created.classCode}).",
                    isError = false
                )
                onSuccess(created)
            }.onFailure { err ->
                setError(err.localizedMessage ?: "Gagal membuat kelas.")
            }
        }
    }

    fun updateClassDetails(
        user: User,
        classId: String,
        name: String,
        description: String
    ) {
        if (!guardDemoAndTeacher(user, classId)) return
        viewModelScope.launch {
            _actionState.value = ClassActionState(isSubmitting = true)
            classRepository.updateClassDetails(classId, user.uid, name, description)
                .onSuccess {
                    setSuccess("Informasi kelas berhasil diperbarui.")
                }
                .onFailure { err ->
                    setError(err.localizedMessage ?: "Gagal memperbarui kelas.")
                }
        }
    }

    fun toggleClassActive(
        user: User,
        classId: String,
        isActive: Boolean
    ) {
        if (!guardDemoAndTeacher(user, classId)) return
        viewModelScope.launch {
            _actionState.value = ClassActionState(isSubmitting = true)
            classRepository.setClassActive(classId, user.uid, isActive)
                .onSuccess {
                    val statusLabel = if (isActive) "diaktifkan" else "dinonaktifkan"
                    setSuccess("Kelas berhasil $statusLabel.")
                }
                .onFailure { err ->
                    setError(err.localizedMessage ?: "Gagal mengubah status kelas.")
                }
        }
    }

    fun regenerateClassCode(
        user: User,
        classId: String
    ) {
        if (!guardDemoAndTeacher(user, classId)) return
        viewModelScope.launch {
            _actionState.value = ClassActionState(isSubmitting = true)
            classRepository.regenerateClassCode(classId, user.uid)
                .onSuccess { newCode ->
                    setSuccess("Kode kelas baru berhasil dibuat: $newCode")
                }
                .onFailure { err ->
                    setError(err.localizedMessage ?: "Gagal membuat kode kelas baru.")
                }
        }
    }

    fun joinClassByCode(
        user: User,
        rawCode: String,
        onSuccess: (ClassRoom) -> Unit
    ) {
        if (user.role != UserRole.STUDENT || !user.isApproved) {
            setError("Hanya akun murid yang telah disetujui yang dapat bergabung ke kelas.")
            return
        }
        viewModelScope.launch {
            _actionState.value = ClassActionState(isSubmitting = true)
            classRepository.joinClassByCode(user, rawCode)
                .onSuccess { joined ->
                    _actionState.value = ClassActionState(
                        isSubmitting = false,
                        message = "Berhasil bergabung ke kelas ${joined.name}.",
                        isError = false
                    )
                    onSuccess(joined)
                }
                .onFailure { err ->
                    setError(err.localizedMessage ?: "Gagal bergabung ke kelas.")
                }
        }
    }

    fun removeStudentFromClass(
        user: User,
        classId: String,
        studentUid: String,
        studentName: String
    ) {
        if (!guardDemoAndTeacher(user, classId)) return
        viewModelScope.launch {
            _actionState.value = ClassActionState(isSubmitting = true)
            classRepository.removeStudentFromClass(classId, user.uid, studentUid)
                .onSuccess {
                    setSuccess("$studentName berhasil dikeluarkan dari kelas.")
                }
                .onFailure { err ->
                    setError(err.localizedMessage ?: "Gagal mengeluarkan murid.")
                }
        }
    }

    fun createStudyGroup(
        user: User,
        classId: String,
        name: String,
        topicFocus: String,
        members: List<ClassMember>,
        leaderId: String
    ) {
        if (!guardDemoAndTeacher(user, classId)) return
        viewModelScope.launch {
            _actionState.value = ClassActionState(isSubmitting = true)
            classRepository.createStudyGroup(
                classId = classId,
                teacherId = user.uid,
                name = name,
                topicFocus = topicFocus,
                members = members,
                leaderId = leaderId
            ).onSuccess { group ->
                setSuccess("Kelompok ${group.name} berhasil dibentuk.")
            }.onFailure { err ->
                setError(err.localizedMessage ?: "Gagal membentuk kelompok belajar.")
            }
        }
    }

    fun updateStudyGroupLeaderAndMembers(
        user: User,
        classId: String,
        groupId: String,
        name: String,
        topicFocus: String,
        members: List<ClassMember>,
        leaderId: String
    ) {
        if (!guardDemoAndTeacher(user, classId)) return
        viewModelScope.launch {
            _actionState.value = ClassActionState(isSubmitting = true)
            classRepository.updateStudyGroupLeaderAndMembers(
                classId = classId,
                groupId = groupId,
                teacherId = user.uid,
                name = name,
                topicFocus = topicFocus,
                members = members,
                leaderId = leaderId
            ).onSuccess {
                setSuccess("Anggota dan ketua kelompok berhasil diperbarui.")
            }.onFailure { err ->
                setError(err.localizedMessage ?: "Gagal memperbarui kelompok.")
            }
        }
    }

    fun moveMemberBetweenGroups(
        user: User,
        classId: String,
        fromGroupId: String,
        toGroupId: String,
        member: ClassMember
    ) {
        if (!guardDemoAndTeacher(user, classId)) return
        viewModelScope.launch {
            _actionState.value = ClassActionState(isSubmitting = true)
            classRepository.moveMemberBetweenGroups(
                classId = classId,
                teacherId = user.uid,
                fromGroupId = fromGroupId,
                toGroupId = toGroupId,
                member = member
            ).onSuccess {
                setSuccess("${member.displayName} berhasil dipindahkan ke kelompok tujuan.")
            }.onFailure { err ->
                setError(err.localizedMessage ?: "Gagal memindahkan anggota kelompok.")
            }
        }
    }

    fun createGroupTask(
        user: User,
        classId: String,
        groupId: String,
        title: String,
        description: String,
        assignedMemberId: String,
        assignedMemberName: String,
        memberIds: List<String>
    ) {
        if (!guardDemoAndTeacher(user, classId)) return
        viewModelScope.launch {
            _actionState.value = ClassActionState(isSubmitting = true)
            classRepository.createGroupTask(
                classId = classId,
                groupId = groupId,
                teacherId = user.uid,
                title = title,
                description = description,
                assignedMemberId = assignedMemberId,
                assignedMemberName = assignedMemberName,
                memberIds = memberIds
            ).onSuccess {
                setSuccess("Aktivitas kelompok berhasil ditambahkan.")
            }.onFailure { err ->
                setError(err.localizedMessage ?: "Gagal menambahkan aktivitas kelompok.")
            }
        }
    }

    fun updateGroupTaskStatus(
        user: User,
        classId: String,
        groupId: String,
        task: GroupTask,
        newStatus: GroupTaskStatus
    ) {
        if (classId.startsWith("demo_")) {
            setError("Data demonstrasi bersifat pratinjau. Gabung atau buat kelas nyata untuk menyimpan status.")
            return
        }
        val canUpdate = (user.role == UserRole.TEACHER) ||
            (user.role == UserRole.STUDENT && task.assignedMemberId == user.uid)
        if (!canUpdate) {
            setError("Hanya guru pengampu atau anggota penanggung jawab tugas yang dapat memperbarui status.")
            return
        }
        viewModelScope.launch {
            _actionState.value = ClassActionState(isSubmitting = true)
            classRepository.updateGroupTaskStatus(classId, groupId, task.id, newStatus)
                .onSuccess {
                    setSuccess("Status tugas diperbarui menjadi ${newStatus.labelId}.")
                }
                .onFailure { err ->
                    setError(err.localizedMessage ?: "Gagal mengubah status tugas.")
                }
        }
    }

    fun deleteGroupTask(
        user: User,
        classId: String,
        groupId: String,
        taskId: String
    ) {
        if (!guardDemoAndTeacher(user, classId)) return
        viewModelScope.launch {
            _actionState.value = ClassActionState(isSubmitting = true)
            classRepository.deleteGroupTask(classId, groupId, taskId, user.uid)
                .onSuccess {
                    setSuccess("Tugas kelompok berhasil dihapus.")
                }
                .onFailure { err ->
                    setError(err.localizedMessage ?: "Gagal menghapus tugas kelompok.")
                }
        }
    }

    private fun guardDemoAndTeacher(user: User, classId: String): Boolean {
        if (classId.startsWith("demo_")) {
            setError("Data demonstrasi hanya untuk pratinjau. Buat kelas nyata terlebih dahulu.")
            return false
        }
        if (user.role != UserRole.TEACHER || !user.isApproved) {
            setError("Hanya guru terverifikasi yang dapat melakukan perubahan ini.")
            return false
        }
        return true
    }

    private fun setSuccess(message: String) {
        _actionState.value = ClassActionState(isSubmitting = false, message = message, isError = false)
    }

    private fun setError(message: String) {
        _actionState.value = ClassActionState(isSubmitting = false, message = message, isError = true)
    }
}
