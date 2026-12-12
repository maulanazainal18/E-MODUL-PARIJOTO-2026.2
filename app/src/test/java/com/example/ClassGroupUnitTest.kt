package com.example

import com.example.data.repository.FirebaseSchoolClassRepository
import com.example.domain.model.ClassMember
import com.example.domain.model.ClassRoom
import com.example.domain.model.GroupTask
import com.example.domain.model.GroupTaskStatus
import com.example.domain.model.StudyGroup
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.domain.repository.SchoolClassRepository
import com.example.ui.classroom.ClassViewModel
import com.example.ui.common.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ClassGroupUnitTest {

    private val testDispatcher = StandardTestDispatcher()

    private val teacher1 = User(
        id = "teacher_1",
        email = "guru1@sekolah.sch.id",
        displayName = "Ibu Sari, S.Pd.",
        role = UserRole.TEACHER,
        schoolId = "sma_muria",
        teacherNumber = "19850101",
        isApproved = true
    )

    private val teacher2 = User(
        id = "teacher_2",
        email = "guru2@sekolah.sch.id",
        displayName = "Pak Budi, M.Pd.",
        role = UserRole.TEACHER,
        schoolId = "sma_muria",
        teacherNumber = "19830402",
        isApproved = true
    )

    private val approvedStudent1 = User(
        id = "student_1",
        email = "alya@sekolah.sch.id",
        displayName = "Alya Putri",
        role = UserRole.STUDENT,
        schoolId = "sma_muria",
        studentNumber = "0081001",
        isApproved = true
    )

    private val approvedStudent2 = User(
        id = "student_2",
        email = "bagas@sekolah.sch.id",
        displayName = "Bagas Pratama",
        role = UserRole.STUDENT,
        schoolId = "sma_muria",
        studentNumber = "0081002",
        isApproved = true
    )

    private val unapprovedStudent = User(
        id = "student_pending",
        email = "pending@sekolah.sch.id",
        displayName = "Murid Pending",
        role = UserRole.STUDENT,
        schoolId = "sma_muria",
        isApproved = false
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `normalisasi dan validasi format kode kelas bekerja dengan benar`() {
        assertEquals("PRJ10A", FirebaseSchoolClassRepository.normalizeClassCode(" prj-10 a "))
        assertTrue(FirebaseSchoolClassRepository.isValidClassCodeFormat("PRJ10A"))
        assertFalse(FirebaseSchoolClassRepository.isValidClassCodeFormat("AB1"))
        assertFalse(FirebaseSchoolClassRepository.isValidClassCodeFormat("KODE TERLALU PANJANG 123"))
    }

    @Test
    fun `isolasi dua guru dua kelas serta murid bergabung tanpa duplikasi`() = runTest {
        val repo = FakeSchoolClassRepository()

        val c1 = repo.createClass(teacher1, "X-1 Parijoto", "Kelas Guru 1", "Kelas X", "Fase E", "2026/2027").getOrThrow()
        val c2 = repo.createClass(teacher2, "X-2 Konservasi", "Kelas Guru 2", "Kelas X", "Fase E", "2026/2027").getOrThrow()

        assertNotEquals(c1.classCode, c2.classCode)

        // Guru 1 hanya melihat kelasnya sendiri, tidak melihat kelas Guru 2
        val t1Classes = repo.observeClasses(teacher1.id, UserRole.TEACHER).first()
        assertEquals(listOf(c1.id), t1Classes.map { it.id })

        // Guru 2 ditolak mengubah atau membuat ulang kode kelas Guru 1
        assertTrue(repo.updateClassDetails(c1.id, teacher2.id, "Dibajak", "").isFailure)
        assertTrue(repo.regenerateClassCode(c1.id, teacher2.id).isFailure)
        assertTrue(repo.setClassActive(c1.id, teacher2.id, false).isFailure)

        // Murid belum disetujui ditolak bergabung
        assertTrue(repo.joinClassByCode(unapprovedStudent, c1.classCode).isFailure)

        // Murid 1 & Murid 2 disetujui bergabung ke kelas 1; join ulang ditolak (anti duplikat)
        assertTrue(repo.joinClassByCode(approvedStudent1, c1.classCode).isSuccess)
        assertTrue(repo.joinClassByCode(approvedStudent1, c1.classCode).isFailure)
        assertTrue(repo.joinClassByCode(approvedStudent2, c1.classCode).isSuccess)

        val updatedC1 = repo.observeClassById(c1.id).first()!!
        assertEquals(2, updatedC1.studentCount)
        assertEquals(listOf("student_1", "student_2"), updatedC1.studentUids)

        // Jika kelas dinonaktifkan, murid baru ditolak bergabung
        repo.setClassActive(c2.id, teacher2.id, false).getOrThrow()
        assertTrue(repo.joinClassByCode(approvedStudent1, c2.classCode).isFailure)
    }

    @Test
    fun `kelompok belajar pembagian ketua pemindahan anggota tugas dan keluarkan murid`() = runTest {
        val repo = FakeSchoolClassRepository()
        val c1 = repo.createClass(teacher1, "X-1 Parijoto", "Deskripsi", "Kelas X", "Fase E", "2026/2027").getOrThrow()
        repo.joinClassByCode(approvedStudent1, c1.classCode).getOrThrow()
        repo.joinClassByCode(approvedStudent2, c1.classCode).getOrThrow()

        val members = repo.observeClassMembers(c1.id, teacher1.id, UserRole.TEACHER).first()
        assertEquals(2, members.size)
        val m1 = members.first { it.userId == approvedStudent1.id }
        val m2 = members.first { it.userId == approvedStudent2.id }

        val g1 = repo.createStudyGroup(c1.id, teacher1.id, "Kelompok 1", "Etnosains", listOf(m1), m1.userId).getOrThrow()
        val g2 = repo.createStudyGroup(c1.id, teacher1.id, "Kelompok 2", "Ekofisiologi", listOf(m2), m2.userId).getOrThrow()

        assertEquals(m1.userId, g1.leaderId)
        assertEquals(m2.userId, g2.leaderId)

        // Pindahkan m1 dari Kelompok 1 ke Kelompok 2
        repo.moveMemberBetweenGroups(c1.id, teacher1.id, g1.id, g2.id, m1).getOrThrow()
        val movedG1 = repo.observeStudyGroupById(c1.id, g1.id).first()!!
        val movedG2 = repo.observeStudyGroupById(c1.id, g2.id).first()!!
        assertTrue(movedG1.memberIds.isEmpty())
        assertEquals(listOf(m2.userId, m1.userId), movedG2.memberIds)

        // Buat tugas di Kelompok 2 & update statusnya
        val task = repo.createGroupTask(
            classId = c1.id,
            groupId = g2.id,
            teacherId = teacher1.id,
            title = "Ukur Tutupan Kanopi",
            description = "Catat intensitas cahaya dan kelembapan",
            assignedMemberId = m1.userId,
            assignedMemberName = m1.displayName,
            memberIds = movedG2.memberIds
        ).getOrThrow()
        assertEquals(GroupTaskStatus.TODO, task.status)

        repo.updateGroupTaskStatus(c1.id, g2.id, task.id, GroupTaskStatus.COMPLETED).getOrThrow()
        val tasks = repo.observeGroupTasks(c1.id, g2.id, approvedStudent1.id, UserRole.STUDENT).first()
        assertEquals(GroupTaskStatus.COMPLETED, tasks.first().status)

        // Keluarkan Murid 1 dari kelas -> anggota terhapus dari kelas & kelompok
        repo.removeStudentFromClass(c1.id, teacher1.id, m1.userId).getOrThrow()
        val afterRemoveClass = repo.observeClassById(c1.id).first()!!
        val afterRemoveGroup2 = repo.observeStudyGroupById(c1.id, g2.id).first()!!
        assertEquals(listOf(m2.userId), afterRemoveClass.studentUids)
        assertEquals(listOf(m2.userId), afterRemoveGroup2.memberIds)
    }

    @Test
    fun `ClassViewModel menolak mutasi kelas oleh murid secara aman`() = runTest {
        val repo = FakeSchoolClassRepository()
        val vm = ClassViewModel(repo)
        vm.bindUser(approvedStudent1)

        var createdCallbackCalled = false
        vm.createClass(approvedStudent1, "Kelas Murid", "Tidak boleh", "Kelas X", "Fase E", "2026/2027") {
            createdCallbackCalled = true
        }
        advanceUntilIdle()

        assertFalse(createdCallbackCalled)
        assertTrue(vm.actionState.value.isError)
        assertTrue(vm.actionState.value.message!!.contains("guru", ignoreCase = true))

        val listState = vm.classListState.first { it !is UiState.Loading }
        assertTrue(listState is UiState.Success)
    }

    private class FakeSchoolClassRepository : SchoolClassRepository {
        private val classesFlow = MutableStateFlow<List<ClassRoom>>(emptyList())
        private val membersFlow = MutableStateFlow<List<ClassMember>>(emptyList())
        private val groupsFlow = MutableStateFlow<List<StudyGroup>>(emptyList())
        private val tasksFlow = MutableStateFlow<List<GroupTask>>(emptyList())
        private var seq = 0

        override fun observeClasses(userId: String, role: UserRole): Flow<List<ClassRoom>> =
            classesFlow.map { list ->
                when (role) {
                    UserRole.TEACHER -> list.filter { it.teacherId == userId }
                    UserRole.STUDENT -> list.filter { userId in it.studentUids }
                }
            }

        override fun observeClassById(classId: String): Flow<ClassRoom?> =
            classesFlow.map { list -> list.firstOrNull { it.id == classId } }

        override fun observeStudyGroups(classId: String, userId: String, role: UserRole): Flow<List<StudyGroup>> =
            groupsFlow.map { list ->
                list.filter { it.classId == classId }.filter {
                    if (role == UserRole.TEACHER) it.teacherId == userId else userId in it.memberIds
                }
            }

        override fun observeStudyGroupById(classId: String, groupId: String): Flow<StudyGroup?> =
            groupsFlow.map { list -> list.firstOrNull { it.classId == classId && it.id == groupId } }

        override fun observeClassMembers(classId: String, userId: String, role: UserRole): Flow<List<ClassMember>> =
            membersFlow.map { list ->
                list.filter { it.classId == classId }.filter {
                    if (role == UserRole.TEACHER) it.teacherId == userId else it.userId == userId
                }
            }

        override fun observeGroupTasks(classId: String, groupId: String, userId: String, role: UserRole): Flow<List<GroupTask>> =
            tasksFlow.map { list ->
                list.filter { it.classId == classId && it.groupId == groupId }.filter {
                    if (role == UserRole.TEACHER) it.teacherId == userId else userId in it.memberIds
                }
            }

        override suspend fun createClass(
            teacher: User,
            name: String,
            description: String,
            gradeLevel: String,
            fase: String,
            academicYear: String
        ): Result<ClassRoom> {
            if (teacher.role != UserRole.TEACHER || !teacher.isApproved) {
                return Result.failure(SecurityException("Hanya guru."))
            }
            seq += 1
            val room = ClassRoom(
                id = "cls_$seq",
                schoolId = teacher.schoolId,
                name = name,
                description = description,
                classCode = "PRJ10$seq",
                gradeLevel = gradeLevel,
                fase = fase,
                teacherId = teacher.uid,
                teacherName = teacher.displayName,
                academicYear = academicYear,
                isActive = true
            )
            classesFlow.value = classesFlow.value + room
            return Result.success(room)
        }

        override suspend fun updateClassDetails(classId: String, teacherId: String, name: String, description: String): Result<Unit> {
            val target = classesFlow.value.firstOrNull { it.id == classId } ?: return Result.failure(IllegalStateException())
            if (target.teacherId != teacherId) return Result.failure(SecurityException())
            classesFlow.value = classesFlow.value.map { if (it.id == classId) it.copy(name = name, description = description) else it }
            return Result.success(Unit)
        }

        override suspend fun setClassActive(classId: String, teacherId: String, isActive: Boolean): Result<Unit> {
            val target = classesFlow.value.firstOrNull { it.id == classId } ?: return Result.failure(IllegalStateException())
            if (target.teacherId != teacherId) return Result.failure(SecurityException())
            classesFlow.value = classesFlow.value.map { if (it.id == classId) it.copy(isActive = isActive) else it }
            return Result.success(Unit)
        }

        override suspend fun regenerateClassCode(classId: String, teacherId: String): Result<String> {
            val target = classesFlow.value.firstOrNull { it.id == classId } ?: return Result.failure(IllegalStateException())
            if (target.teacherId != teacherId) return Result.failure(SecurityException())
            seq += 1
            val newCode = "NEW10$seq"
            classesFlow.value = classesFlow.value.map { if (it.id == classId) it.copy(classCode = newCode) else it }
            return Result.success(newCode)
        }

        override suspend fun joinClassByCode(student: User, rawCode: String): Result<ClassRoom> {
            if (student.role != UserRole.STUDENT || !student.isApproved) return Result.failure(SecurityException())
            val code = FirebaseSchoolClassRepository.normalizeClassCode(rawCode)
            val target = classesFlow.value.firstOrNull { it.classCode == code }
                ?: return Result.failure(IllegalArgumentException())
            if (!target.isActive) return Result.failure(IllegalStateException())
            if (student.uid in target.studentUids) return Result.failure(IllegalStateException())

            val updatedUids = target.studentUids + student.uid
            val updatedClass = target.copy(studentUids = updatedUids, studentCount = updatedUids.size)
            classesFlow.value = classesFlow.value.map { if (it.id == target.id) updatedClass else it }
            membersFlow.value = membersFlow.value + ClassMember(
                id = student.uid,
                classId = target.id,
                userId = student.uid,
                teacherId = target.teacherId,
                displayName = student.displayName,
                email = student.email,
                studentNumber = student.studentNumber,
                role = UserRole.STUDENT
            )
            return Result.success(updatedClass)
        }

        override suspend fun removeStudentFromClass(classId: String, teacherId: String, studentUid: String): Result<Unit> {
            val target = classesFlow.value.firstOrNull { it.id == classId } ?: return Result.failure(IllegalStateException())
            if (target.teacherId != teacherId) return Result.failure(SecurityException())
            val remaining = target.studentUids.filterNot { it == studentUid }
            classesFlow.value = classesFlow.value.map {
                if (it.id == classId) it.copy(studentUids = remaining, studentCount = remaining.size) else it
            }
            membersFlow.value = membersFlow.value.filterNot { it.classId == classId && it.userId == studentUid }
            groupsFlow.value = groupsFlow.value.map { g ->
                if (g.classId != classId) g else {
                    val pairs = g.memberIds.zip(g.memberNames).filterNot { it.first == studentUid }
                    g.copy(memberIds = pairs.map { it.first }, memberNames = pairs.map { it.second })
                }
            }
            return Result.success(Unit)
        }

        override suspend fun createStudyGroup(
            classId: String,
            teacherId: String,
            name: String,
            topicFocus: String,
            members: List<ClassMember>,
            leaderId: String
        ): Result<StudyGroup> {
            seq += 1
            val leader = members.firstOrNull { it.userId == leaderId } ?: members.firstOrNull()
            val g = StudyGroup(
                id = "grp_$seq",
                classId = classId,
                teacherId = teacherId,
                name = name,
                topicFocus = topicFocus,
                memberIds = members.map { it.userId },
                memberNames = members.map { it.displayName },
                leaderId = leader?.userId.orEmpty(),
                leaderName = leader?.displayName.orEmpty()
            )
            groupsFlow.value = groupsFlow.value + g
            return Result.success(g)
        }

        override suspend fun updateStudyGroupLeaderAndMembers(
            classId: String,
            groupId: String,
            teacherId: String,
            name: String,
            topicFocus: String,
            members: List<ClassMember>,
            leaderId: String
        ): Result<Unit> {
            val leader = members.firstOrNull { it.userId == leaderId } ?: members.firstOrNull()
            groupsFlow.value = groupsFlow.value.map { g ->
                if (g.id == groupId && g.teacherId == teacherId) {
                    g.copy(
                        name = name,
                        topicFocus = topicFocus,
                        memberIds = members.map { it.userId },
                        memberNames = members.map { it.displayName },
                        leaderId = leader?.userId.orEmpty(),
                        leaderName = leader?.displayName.orEmpty()
                    )
                } else g
            }
            return Result.success(Unit)
        }

        override suspend fun moveMemberBetweenGroups(
            classId: String,
            teacherId: String,
            fromGroupId: String,
            toGroupId: String,
            member: ClassMember
        ): Result<Unit> {
            groupsFlow.value = groupsFlow.value.map { g ->
                when (g.id) {
                    fromGroupId -> {
                        val pairs = g.memberIds.zip(g.memberNames).filterNot { it.first == member.userId }
                        g.copy(memberIds = pairs.map { it.first }, memberNames = pairs.map { it.second })
                    }
                    toGroupId -> {
                        if (member.userId in g.memberIds) g
                        else g.copy(
                            memberIds = g.memberIds + member.userId,
                            memberNames = g.memberNames + member.displayName
                        )
                    }
                    else -> g
                }
            }
            return Result.success(Unit)
        }

        override suspend fun createGroupTask(
            classId: String,
            groupId: String,
            teacherId: String,
            title: String,
            description: String,
            assignedMemberId: String,
            assignedMemberName: String,
            memberIds: List<String>
        ): Result<GroupTask> {
            seq += 1
            val task = GroupTask(
                id = "task_$seq",
                classId = classId,
                groupId = groupId,
                teacherId = teacherId,
                title = title,
                description = description,
                assignedMemberId = assignedMemberId,
                assignedMemberName = assignedMemberName,
                memberIds = memberIds,
                status = GroupTaskStatus.TODO
            )
            tasksFlow.value = tasksFlow.value + task
            return Result.success(task)
        }

        override suspend fun updateGroupTaskStatus(classId: String, groupId: String, taskId: String, newStatus: GroupTaskStatus): Result<Unit> {
            tasksFlow.value = tasksFlow.value.map { if (it.id == taskId) it.copy(status = newStatus) else it }
            return Result.success(Unit)
        }

        override suspend fun deleteGroupTask(classId: String, groupId: String, taskId: String, teacherId: String): Result<Unit> {
            tasksFlow.value = tasksFlow.value.filterNot { it.id == taskId && it.teacherId == teacherId }
            return Result.success(Unit)
        }
    }
}
