package com.example

import com.example.data.demo.DemoParijotoData
import com.example.data.demo.PblCurriculumCatalog
import com.example.domain.model.ActivitySubmission
import com.example.domain.model.ClassMember
import com.example.domain.model.ClassRoom
import com.example.domain.model.GroupTask
import com.example.domain.model.GroupTaskStatus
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
import com.example.ui.pbl.PblViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class PblFivePhaseUnitTest {

    private val testDispatcher = StandardTestDispatcher()

    private val teacherUser = User(
        id = "teacher_1",
        email = "guru@sekolah.sch.id",
        displayName = "Ibu Sari, S.Pd.",
        role = UserRole.TEACHER,
        schoolId = "sma_1",
        teacherNumber = "19850101",
        isApproved = true
    )

    private val studentUser = User(
        id = "student_1",
        email = "alya@sekolah.sch.id",
        displayName = "Alya Putri",
        role = UserRole.STUDENT,
        schoolId = "sma_1",
        studentNumber = "0081001",
        isApproved = true
    )

    private val biologyClass = ClassRoom(
        id = "class_x1",
        schoolId = "sma_1",
        name = "X-1 Biologi",
        description = "Kelas PBL Parijoto",
        classCode = "PRJ10A",
        teacherId = "teacher_1",
        teacherName = "Ibu Sari, S.Pd.",
        isActive = true,
        studentCount = 2,
        studentUids = listOf("student_1", "student_2"),
        isDemoData = false
    )

    private val muriaGroup = StudyGroup(
        id = "grp_muria_1",
        classId = "class_x1",
        teacherId = "teacher_1",
        name = "Kelompok Muria 1",
        topicFocus = "Etnosains & Mikroklimat",
        memberIds = listOf("student_1", "student_2"),
        memberNames = listOf("Alya Putri", "Bagas Pratama"),
        leaderId = "student_1",
        leaderName = "Alya Putri",
        isDemoData = false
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
    fun `state machine mengunci fase berikutnya sampai aturan prasyarat terpenuhi`() {
        val afterSubmit = mapOf(
            PBLPhaseType.ORIENTATION to PBLPhaseStatus.SUBMITTED
        )
        val underTeacherRule = PblStateMachine.recalculatePhaseStatuses(
            rawStatuses = afterSubmit,
            prerequisiteMode = PblPrerequisiteMode.REQUIRE_TEACHER_APPROVAL
        )
        assertEquals(PBLPhaseStatus.SUBMITTED, underTeacherRule[PBLPhaseType.ORIENTATION])
        assertEquals(PBLPhaseStatus.LOCKED, underTeacherRule[PBLPhaseType.ORGANIZATION])

        val afterApproval = PblStateMachine.recalculatePhaseStatuses(
            rawStatuses = mapOf(PBLPhaseType.ORIENTATION to PBLPhaseStatus.APPROVED),
            prerequisiteMode = PblPrerequisiteMode.REQUIRE_TEACHER_APPROVAL
        )
        assertEquals(PBLPhaseStatus.APPROVED, afterApproval[PBLPhaseType.ORIENTATION])
        assertEquals(PBLPhaseStatus.AVAILABLE, afterApproval[PBLPhaseType.ORGANIZATION])
        assertEquals(PBLPhaseStatus.LOCKED, afterApproval[PBLPhaseType.INVESTIGATION])

        val underSubmissionRule = PblStateMachine.recalculatePhaseStatuses(
            rawStatuses = afterSubmit,
            prerequisiteMode = PblPrerequisiteMode.REQUIRE_SUBMISSION
        )
        assertEquals(PBLPhaseStatus.AVAILABLE, underSubmissionRule[PBLPhaseType.ORGANIZATION])
        assertEquals(PBLPhaseStatus.LOCKED, underSubmissionRule[PBLPhaseType.INVESTIGATION])
    }

    @Test
    fun `dataset E-LKM Aktivitas 2 dan dataset evaluasi tersimpan terpisah tanpa digabung atau diubah`() {
        val elkm = PblCurriculumCatalog.DATASET_ELKM_AKTIVITAS_2
        val evaluasi = PblCurriculumCatalog.DATASET_EVALUASI_TERPISAH

        assertNotEquals(elkm.id, evaluasi.id)
        assertNotEquals(elkm.sourceSection, evaluasi.sourceSection)
        assertNotEquals(elkm.sourcePage, evaluasi.sourcePage)
        assertTrue(elkm.isValidatedByTeacher)
        assertFalse(evaluasi.isValidatedByTeacher)

        assertEquals(3, elkm.rows.size)
        val y2019 = elkm.rows[0]
        val y2021 = elkm.rows[1]
        val y2023 = elkm.rows[2]

        assertEquals("2019", y2019.yearLabel)
        assertEquals(479.0, y2019.canopyCoverHa)
        assertEquals(125.0, y2019.wildParijotoDensityPerHa)
        assertEquals(85.0, y2019.airHumidityPercent)

        assertEquals("2021", y2021.yearLabel)
        assertEquals(315.0, y2021.canopyCoverHa)
        assertEquals(70.0, y2021.wildParijotoDensityPerHa)
        assertEquals(60.0, y2021.airHumidityPercent)

        assertEquals("2023", y2023.yearLabel)
        assertEquals(180.0, y2023.canopyCoverHa)
        assertEquals(15.0, y2023.wildParijotoDensityPerHa)
        assertEquals(45.0, y2023.airHumidityPercent)

        evaluasi.rows.forEach { pt ->
            assertNull(pt.canopyCoverHa)
            assertNull(pt.wildParijotoDensityPerHa)
            assertNull(pt.airHumidityPercent)
        }
    }

    @Test
    fun `alur penuh 5 fase PBL murid, revisi guru, dual CER, dan refleksi akhir tersinkronisasi`() = runTest {
        val fakePblRepo = FakePblRepository()
        val fakeClassRepo = FakePblClassRepository(listOf(biologyClass), listOf(muriaGroup))
        val fakeStorageRepo = FakePblStorageRepository()
        val vm = PblViewModel(fakePblRepo, fakeClassRepo, fakeStorageRepo)

        val collectJob = backgroundScope.launch { vm.uiState.collect {} }
        vm.bindUser(studentUser)
        advanceUntilIdle()

        var data = (vm.uiState.value as UiState.Success).data
        assertEquals(PBLPhaseStatus.AVAILABLE, data.phases[0].status)
        assertEquals(PBLPhaseStatus.LOCKED, data.phases[1].status)

        // Fase 1: Kirim jawaban awal + durasi
        vm.saveStudentPhaseWork(
            user = studentUser,
            selectedClass = data.selectedClass,
            activeGroup = data.activeStudentGroup,
            currentProgress = data.progress,
            prerequisiteMode = data.classConfig.prerequisiteMode,
            phaseType = PBLPhaseType.ORIENTATION,
            activityId = "act_1_1",
            title = "Orientasi Masalah",
            summary = "Masalah klaim mitoni vs pembuktian ilmiah dan degradasi Muria",
            workDurationSeconds = 185L,
            structuredResponses = mapOf(
                "problemIdentification" to "Masalah klaim tradisi dan degradasi habitat Muria",
                "initialQuestions" to "Apakah fitokimia sejalan dengan tradisi?",
                "initialHypothesis" to "Penurunan kanopi memicu penurunan kelembapan dan populasi"
            ),
            submit = true
        )
        advanceUntilIdle()

        data = (vm.uiState.value as UiState.Success).data
        assertEquals(PBLPhaseStatus.SUBMITTED, data.phases[0].status)
        assertEquals(PBLPhaseStatus.LOCKED, data.phases[1].status)

        // Guru mengembalikan Fase 1 untuk revisi, lalu menyetujui setelah revisi
        val fase1Sub = fakePblRepo.submissionsFlow.value.first { it.phaseType == PBLPhaseType.ORIENTATION }
        vm.bindUser(teacherUser)
        advanceUntilIdle()
        vm.reviewStudentSubmission(
            user = teacherUser,
            submission = fase1Sub,
            approve = false,
            feedback = "Perjelas hipotesis fotoinhibisi",
            prerequisiteMode = PblPrerequisiteMode.REQUIRE_TEACHER_APPROVAL
        )
        advanceUntilIdle()

        vm.bindUser(studentUser)
        advanceUntilIdle()
        data = (vm.uiState.value as UiState.Success).data
        assertEquals(PBLPhaseStatus.NEEDS_REVISION, data.phases[0].status)

        vm.saveStudentPhaseWork(
            user = studentUser,
            selectedClass = data.selectedClass,
            activeGroup = data.activeStudentGroup,
            currentProgress = data.progress,
            prerequisiteMode = data.classConfig.prerequisiteMode,
            phaseType = PBLPhaseType.ORIENTATION,
            activityId = "act_1_1",
            title = "Orientasi Masalah Revisi",
            summary = "Penurunan kanopi memicu fotoinhibisi dan defisit air",
            workDurationSeconds = 210L,
            structuredResponses = mapOf(
                "problemIdentification" to "Masalah klaim tradisi dan fotoinhibisi habitat Muria",
                "initialQuestions" to "Bagaimana hubungan kanopi dengan kelembapan?",
                "initialHypothesis" to "Fotoinhibisi dan defisit air menurunkan kepadatan Parijoto"
            ),
            submit = true
        )
        advanceUntilIdle()

        val revisedSub = fakePblRepo.submissionsFlow.value.first { it.phaseType == PBLPhaseType.ORIENTATION }
        vm.bindUser(teacherUser)
        advanceUntilIdle()
        // Guru ubah aturan prasyarat ke REQUIRE_SUBMISSION agar setelah disetujui fase selanjutnya bisa langsung berprogres
        vm.updatePrerequisiteMode(
            user = teacherUser,
            selectedClass = biologyClass,
            currentConfig = fakePblRepo.configFlow.value ?: PblClassConfig(classId = biologyClass.id, teacherId = teacherUser.id),
            newMode = PblPrerequisiteMode.REQUIRE_SUBMISSION
        )
        vm.reviewStudentSubmission(
            user = teacherUser,
            submission = revisedSub,
            approve = true,
            feedback = "Bagus, lanjut Fase 2!",
            prerequisiteMode = PblPrerequisiteMode.REQUIRE_SUBMISSION
        )
        advanceUntilIdle()

        // Murid lanjut Fase 2, 3, 4 (Dual CER), dan Fase 5 (Sintesis + Refleksi)
        vm.bindUser(studentUser)
        advanceUntilIdle()
        data = (vm.uiState.value as UiState.Success).data
        assertEquals(PBLPhaseStatus.APPROVED, data.phases[0].status)
        assertEquals(PBLPhaseStatus.AVAILABLE, data.phases[1].status)

        // Fase 2
        vm.saveStudentPhaseWork(
            user = studentUser,
            selectedClass = data.selectedClass,
            activeGroup = data.activeStudentGroup,
            currentProgress = data.progress,
            prerequisiteMode = data.classConfig.prerequisiteMode,
            phaseType = PBLPhaseType.ORGANIZATION,
            activityId = "act_2_1",
            title = "Rencana Kelompok",
            summary = "Pembagian peran analisis mikroklimat dan etnosains",
            structuredResponses = mapOf(
                "memberRoles" to "Alya: Koordinator; Bagas: Analis Data",
                "investigationQuestions" to "Seberapa besar pengaruh kanopi terhadap kelembapan?",
                "neededInformation" to "Data 2019-2023 dan kajian fitokimia",
                "workPlan" to "Analisis tabel E-LKM dan susun CER",
                "groupReadinessStatus" to "SIAP_DISETUJUI_GURU"
            ),
            submit = true
        )
        advanceUntilIdle()
        data = (vm.uiState.value as UiState.Success).data
        assertEquals(PBLPhaseStatus.AVAILABLE, data.phases[2].status)

        // Fase 3 dengan dataset aktif
        vm.saveStudentPhaseWork(
            user = studentUser,
            selectedClass = data.selectedClass,
            activeGroup = data.activeStudentGroup,
            currentProgress = data.progress,
            prerequisiteMode = data.classConfig.prerequisiteMode,
            phaseType = PBLPhaseType.INVESTIGATION,
            activityId = "act_3_1",
            title = "Penyelidikan Data",
            summary = "Fotoinhibisi dan defisit air",
            dataset = data.activeDataset,
            structuredResponses = mapOf(
                "canopyTrendAnalysis" to "Kanopi turun dari 479 ha ke 180 ha",
                "densityTrendAnalysis" to "Kepadatan turun dari 125 menjadi 15 rumpun/ha",
                "humidityTrendAnalysis" to "Kelembapan turun dari 85% menjadi 45%",
                "causalPhysiologyAnalysis" to "Fotoinhibisi dan penurunan turgor memicu plasmolisis serta desikasi",
                "evidenceValidityEvaluation" to "Data kuantitatif berkorelasi konsisten sebagai bukti empiris"
            ),
            submit = true
        )
        advanceUntilIdle()
        data = (vm.uiState.value as UiState.Success).data
        assertEquals(PBLPhaseStatus.AVAILABLE, data.phases[3].status)

        // Fase 4: Dual CER + lampiran + link presentasi
        vm.uploadEvidenceBytes(
            user = studentUser,
            selectedClass = data.selectedClass,
            activityId = "act_4_cer_etnosains",
            bytes = byteArrayOf(1, 2, 3),
            fileName = "poster.jpg",
            contentType = "image/jpeg"
        )
        advanceUntilIdle()
        val uploadedPath = vm.uploadedEvidenceByActivity.value["act_4_cer_etnosains"]
        assertTrue(!uploadedPath.isNullOrBlank())

        vm.savePhase4DualCer(
            user = studentUser,
            selectedClass = data.selectedClass,
            activeGroup = data.activeStudentGroup,
            currentProgress = data.progress,
            prerequisiteMode = data.classConfig.prerequisiteMode,
            cer1Claim = "Tradisi mitoni bersifat simbolik sedangkan fitokimia mendukung potensi antioksidan tanpa klaim medis instan",
            cer1Evidence = "Tercatat kandungan beta-sitosterol, flavonoid, saponin, dan tanin",
            cer1Reasoning = "Uji fitokimia laboratorium berbeda dari klaim kuratif tanpa uji klinis",
            cer1EvidencePath = uploadedPath,
            cer2Claim = "Pelestarian membutuhkan perlindungan kanopi in-situ dan perbanyakan kultur jaringan ex-situ",
            cer2Evidence = "Penurunan kanopi 479->180 ha beriringan kepadatan 125->15 rumpun/ha",
            cer2Reasoning = "Menjaga mikroklimat lembap mencegah fotoinhibisi dan desikasi, serta Indikasi Geografis & ornitokori menjaga keanekaragaman",
            cer2EvidencePath = null,
            presentationLink = "https://example.com/poster-konservasi-parijoto",
            collaborationNotes = "Disusun bersama Kelompok Muria 1",
            submit = true
        )
        advanceUntilIdle()
        data = (vm.uiState.value as UiState.Success).data
        assertEquals(PBLPhaseStatus.AVAILABLE, data.phases[4].status)
        assertTrue(fakePblRepo.submissionsFlow.value.any { it.activityId == "act_4_cer_etnosains" })
        assertTrue(fakePblRepo.submissionsFlow.value.any { it.activityId == "act_4_cer_konservasi" })

        // Fase 5: Sintesis Akhir + Refleksi Individu
        vm.saveStudentPhaseWork(
            user = studentUser,
            selectedClass = data.selectedClass,
            activeGroup = data.activeStudentGroup,
            currentProgress = data.progress,
            prerequisiteMode = data.classConfig.prerequisiteMode,
            phaseType = PBLPhaseType.EVALUATION,
            activityId = "act_5_1",
            title = "Kesimpulan & Refleksi",
            summary = "Integrasi budaya Muria dan konservasi modern menjaga Hutan Muria",
            structuredResponses = mapOf(
                "synthesisSummary" to "Kearifan lokal menghormati Parijoto dan Biologi modern menjaganya via in-situ serta ex-situ",
                "insightReflection" to "Hilangnya kanopi memicu krisis mikroklimat bagi epifit pegunungan",
                "concreteStepReflection" to "Mendukung produk budidaya tervalidasi daripada cabutan hutan liar",
                "realActionCommitment" to "Saya berkomitmen mengedukasi pelestarian Parijoto Muria"
            ),
            submit = true,
            reflectionData = Triple(
                "Integrasi budaya Muria dan konservasi modern",
                "Hilangnya kanopi memicu krisis mikroklimat",
                "Saya berkomitmen mengedukasi pelestarian Parijoto Muria"
            )
        )
        advanceUntilIdle()

        data = (vm.uiState.value as UiState.Success).data
        assertEquals(PBLPhaseStatus.SUBMITTED, data.phases[4].status)
        assertEquals(1, fakePblRepo.savedReflections.size)
        collectJob.cancel()
    }

    @Test
    fun `guru tidak bisa mengaktifkan dataset evaluasi sebelum divalidasi dan berhasil setelah validasi`() = runTest {
        val fakePblRepo = FakePblRepository()
        val fakeClassRepo = FakePblClassRepository(listOf(biologyClass), listOf(muriaGroup))
        val fakeStorageRepo = FakePblStorageRepository()
        val vm = PblViewModel(fakePblRepo, fakeClassRepo, fakeStorageRepo)

        val collectJob = backgroundScope.launch { vm.uiState.collect {} }
        vm.bindUser(teacherUser)
        advanceUntilIdle()

        val initialConfig = (vm.uiState.value as UiState.Success).data.classConfig
        vm.updatePhase3DatasetConfig(
            user = teacherUser,
            selectedClass = biologyClass,
            currentConfig = initialConfig,
            datasetId = PblCurriculumCatalog.DATASET_EVALUASI_TERPISAH.id,
            evaluationValidated = false
        )
        advanceUntilIdle()
        assertEquals(
            PblCurriculumCatalog.DATASET_ELKM_AKTIVITAS_2.id,
            (vm.uiState.value as UiState.Success).data.activeDataset.id
        )

        vm.updatePhase3DatasetConfig(
            user = teacherUser,
            selectedClass = biologyClass,
            currentConfig = initialConfig,
            datasetId = PblCurriculumCatalog.DATASET_EVALUASI_TERPISAH.id,
            evaluationValidated = true
        )
        advanceUntilIdle()
        val updatedData = (vm.uiState.value as UiState.Success).data
        assertEquals(PblCurriculumCatalog.DATASET_EVALUASI_TERPISAH.id, updatedData.activeDataset.id)
        assertTrue(updatedData.activeDataset.isValidatedByTeacher)
        collectJob.cancel()
    }

    private class FakePblRepository : PblRepository {
        val configFlow = MutableStateFlow<PblClassConfig?>(null)
        val progressMapFlow = MutableStateFlow<Map<String, PBLProgress>>(emptyMap())
        val submissionsFlow = MutableStateFlow<List<ActivitySubmission>>(emptyList())
        val savedReflections = mutableListOf<StudentReflection>()

        override fun observeClassConfig(classId: String): Flow<PblClassConfig?> = configFlow

        override fun observeStudentProgress(studentId: String, moduleId: String): Flow<PBLProgress?> =
            progressMapFlow.map { it["${studentId}_$moduleId"] }

        override fun observeTeacherClassProgress(teacherId: String, classId: String): Flow<List<PBLProgress>> =
            progressMapFlow.map { map ->
                map.values.filter { it.teacherId == teacherId && it.classId == classId }
            }

        override fun observeSubmissions(
            userId: String,
            role: UserRole,
            moduleId: String
        ): Flow<List<ActivitySubmission>> = submissionsFlow.map { list ->
            list.filter { sub ->
                sub.moduleId == moduleId &&
                    (if (role == UserRole.TEACHER) sub.teacherId == userId else sub.studentId == userId)
            }
        }

        override suspend fun saveClassConfig(config: PblClassConfig): Result<Unit> {
            configFlow.value = config
            return Result.success(Unit)
        }

        override suspend fun savePhaseProgress(progress: PBLProgress): Result<Unit> {
            progressMapFlow.value = progressMapFlow.value + (progress.id to progress)
            return Result.success(Unit)
        }

        override suspend fun submitActivity(submission: ActivitySubmission): Result<Unit> {
            val id = submission.id.ifBlank { "${submission.studentId}_${submission.moduleId}_${submission.activityId}" }
            val next = submission.copy(id = id, submittedAtMillis = System.currentTimeMillis())
            submissionsFlow.value = submissionsFlow.value.filterNot { it.id == id } + next
            return Result.success(Unit)
        }

        override suspend fun saveStudentPhaseWork(
            progress: PBLProgress,
            submission: ActivitySubmission,
            reflection: StudentReflection?
        ): Result<Unit> {
            submitActivity(submission)
            savePhaseProgress(progress)
            if (reflection != null && submission.status == SubmissionStatus.SUBMITTED) {
                savedReflections.add(reflection)
            }
            return Result.success(Unit)
        }

        override suspend fun reviewSubmissionAndPhase(
            submission: ActivitySubmission,
            newSubmissionStatus: SubmissionStatus,
            newPhaseStatus: PBLPhaseStatus,
            teacherFeedback: String,
            prerequisiteMode: PblPrerequisiteMode
        ): Result<Unit> {
            val updatedSub = submission.copy(
                status = newSubmissionStatus,
                teacherFeedback = teacherFeedback
            )
            submissionsFlow.value = submissionsFlow.value.filterNot { it.id == updatedSub.id } + updatedSub

            val progId = "${submission.studentId}_${submission.moduleId}"
            val currentProg = progressMapFlow.value[progId]
            if (currentProg != null) {
                val raw = currentProg.phaseStatuses.toMutableMap()
                raw[submission.phaseType] = newPhaseStatus
                val recalculated = PblStateMachine.recalculatePhaseStatuses(raw, prerequisiteMode)
                progressMapFlow.value = progressMapFlow.value + (
                    progId to currentProg.copy(
                        phaseStatuses = recalculated,
                        currentPhase = PblStateMachine.resolveCurrentPhase(recalculated),
                        completionPercent = PblStateMachine.calculateCompletionPercent(recalculated),
                        teacherComment = teacherFeedback
                    )
                )
            }
            return Result.success(Unit)
        }

        override suspend fun reviewPhaseDirectly(
            progress: PBLProgress,
            phaseType: PBLPhaseType,
            newPhaseStatus: PBLPhaseStatus,
            teacherComment: String,
            prerequisiteMode: PblPrerequisiteMode
        ): Result<Unit> {
            val raw = progress.phaseStatuses.toMutableMap()
            raw[phaseType] = newPhaseStatus
            val recalculated = PblStateMachine.recalculatePhaseStatuses(raw, prerequisiteMode)
            progressMapFlow.value = progressMapFlow.value + (
                progress.id to progress.copy(
                    phaseStatuses = recalculated,
                    currentPhase = PblStateMachine.resolveCurrentPhase(recalculated),
                    completionPercent = PblStateMachine.calculateCompletionPercent(recalculated),
                    teacherComment = teacherComment
                )
            )
            return Result.success(Unit)
        }
    }

    private class FakePblClassRepository(
        private val rooms: List<ClassRoom>,
        private val groups: List<StudyGroup>
    ) : SchoolClassRepository {
        override fun observeClasses(userId: String, role: UserRole): Flow<List<ClassRoom>> = flowOf(rooms)
        override fun observeClassById(classId: String): Flow<ClassRoom?> = flowOf(rooms.firstOrNull { it.id == classId })
        override fun observeStudyGroups(classId: String, userId: String, role: UserRole): Flow<List<StudyGroup>> = flowOf(groups)
        override fun observeStudyGroupById(classId: String, groupId: String): Flow<StudyGroup?> = flowOf(groups.firstOrNull { it.id == groupId })
        override fun observeClassMembers(classId: String, userId: String, role: UserRole): Flow<List<ClassMember>> = flowOf(emptyList())
        override fun observeGroupTasks(classId: String, groupId: String, userId: String, role: UserRole): Flow<List<GroupTask>> = flowOf(emptyList())
        override suspend fun createClass(teacher: User, name: String, description: String, gradeLevel: String, fase: String, academicYear: String): Result<ClassRoom> = error("unused")
        override suspend fun updateClassDetails(classId: String, teacherId: String, name: String, description: String): Result<Unit> = error("unused")
        override suspend fun setClassActive(classId: String, teacherId: String, isActive: Boolean): Result<Unit> = error("unused")
        override suspend fun regenerateClassCode(classId: String, teacherId: String): Result<String> = error("unused")
        override suspend fun joinClassByCode(student: User, rawCode: String): Result<ClassRoom> = error("unused")
        override suspend fun removeStudentFromClass(classId: String, teacherId: String, studentUid: String): Result<Unit> = error("unused")
        override suspend fun createStudyGroup(classId: String, teacherId: String, name: String, topicFocus: String, members: List<ClassMember>, leaderId: String): Result<StudyGroup> = error("unused")
        override suspend fun updateStudyGroupLeaderAndMembers(classId: String, groupId: String, teacherId: String, name: String, topicFocus: String, members: List<ClassMember>, leaderId: String): Result<Unit> = error("unused")
        override suspend fun moveMemberBetweenGroups(classId: String, teacherId: String, fromGroupId: String, toGroupId: String, member: ClassMember): Result<Unit> = error("unused")
        override suspend fun createGroupTask(classId: String, groupId: String, teacherId: String, title: String, description: String, assignedMemberId: String, assignedMemberName: String, memberIds: List<String>): Result<GroupTask> = error("unused")
        override suspend fun updateGroupTaskStatus(classId: String, groupId: String, taskId: String, newStatus: GroupTaskStatus): Result<Unit> = error("unused")
        override suspend fun deleteGroupTask(classId: String, groupId: String, taskId: String, teacherId: String): Result<Unit> = error("unused")
    }

    private class FakePblStorageRepository : StorageRepository {
        override suspend fun getLicensedPdfUrl(storagePath: String): Result<String> =
            Result.success("https://example.com/$storagePath")

        override suspend fun downloadLicensedPdfToCache(
            storagePath: String,
            destinationFile: File,
            onProgress: (Int) -> Unit
        ): Result<File> = Result.failure(IllegalStateException("unused"))

        override suspend fun uploadPblEvidence(
            storagePath: String,
            data: ByteArray,
            contentType: String
        ): Result<String> = Result.success(storagePath)
    }
}
