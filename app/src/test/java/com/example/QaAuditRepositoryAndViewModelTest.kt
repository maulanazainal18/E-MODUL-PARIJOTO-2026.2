package com.example

import com.example.data.demo.DemoParijotoData
import com.example.data.demo.OriginalAssessmentBankCatalog
import com.example.data.local.InMemoryDraftKeyValueStore
import com.example.data.local.LocalAssessmentDraft
import com.example.data.local.LocalPblDraft
import com.example.data.local.OfflineDraftStore
import com.example.data.repository.FirebaseAuthRepository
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
import com.example.domain.model.Grade
import com.example.domain.model.GradeWeightConfig
import com.example.domain.model.GroupTask
import com.example.domain.model.GroupTaskStatus
import com.example.domain.model.PBLPhaseStatus
import com.example.domain.model.PBLPhaseType
import com.example.domain.model.PBLProgress
import com.example.domain.model.PblClassConfig
import com.example.domain.model.PblPrerequisiteMode
import com.example.domain.model.Question
import com.example.domain.model.SkillAssessment
import com.example.domain.model.StudentReflection
import com.example.domain.model.StudyGroup
import com.example.domain.model.SubmissionStatus
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.domain.repository.AssessmentRepository
import com.example.domain.repository.PblRepository
import com.example.domain.repository.SchoolClassRepository
import com.example.domain.repository.StorageRepository
import com.example.ui.assessment.AssessmentViewModel
import com.example.ui.assessment.Stage7ReportExporter
import com.example.ui.assessment.StudentRecapRow
import com.example.ui.common.UiState
import com.example.ui.module.ModuleViewModel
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
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.Files

@OptIn(ExperimentalCoroutinesApi::class)
class QaAuditRepositoryAndViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val teacherUser = User(
        id = "teacher_qa",
        email = "guru.qa@sekolah.sch.id",
        displayName = "Ibu Sari, S.Pd.",
        role = UserRole.TEACHER,
        schoolId = "sma_muria",
        teacherNumber = "19850101",
        isApproved = true
    )

    private val studentUser = User(
        id = "student_qa",
        email = "alya.qa@sekolah.sch.id",
        displayName = "Alya Putri",
        role = UserRole.STUDENT,
        schoolId = "sma_muria",
        studentNumber = "0081001",
        isApproved = true
    )

    private val qaClass = ClassRoom(
        id = "class_qa_1",
        schoolId = "sma_muria",
        name = "X-1 Parijoto QA",
        description = "Kelas Audit QA",
        classCode = "PRJ99Q",
        teacherId = teacherUser.id,
        teacherName = teacherUser.displayName,
        isActive = true,
        studentCount = 1,
        studentUids = listOf(studentUser.id),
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
    fun `offline draft store saves, queries pending, marks synced, and clears PBL and assessment drafts`() {
        val store = OfflineDraftStore(InMemoryDraftKeyValueStore())

        val pblDraft = LocalPblDraft(
            userId = studentUser.id,
            classId = qaClass.id,
            moduleId = DemoParijotoData.demoModule.id,
            phaseTypeName = PBLPhaseType.ORIENTATION.name,
            activityId = "act_1_1",
            title = "Orientasi Masalah",
            summary = "Tradisi mitoni di Muria",
            structuredResponses = mapOf("initialHypothesis" to "Penurunan kanopi memicu desikasi"),
            submitRequested = false,
            pendingSync = true
        )
        store.savePblDraft(pblDraft)
        assertEquals(1, store.getPendingPblDrafts(studentUser.id).size)
        assertEquals("Orientasi Masalah", store.getPblDraft(studentUser.id, "act_1_1")?.title)

        store.markPblDraftSynced(studentUser.id, "act_1_1")
        assertTrue(store.getPendingPblDrafts(studentUser.id).isEmpty())
        assertFalse(store.getPblDraft(studentUser.id, "act_1_1")?.pendingSync ?: true)

        store.clearPblDraft(studentUser.id, "act_1_1")
        assertNull(store.getPblDraft(studentUser.id, "act_1_1"))

        val assessDraft = LocalAssessmentDraft(
            userId = studentUser.id,
            assessmentId = "assess_pre",
            answers = mapOf("q1" to "B", "q2" to "Fotoinhibisi"),
            pendingSync = true
        )
        store.saveAssessmentDraft(assessDraft)
        assertEquals(1, store.getPendingAssessmentDrafts(studentUser.id).size)
        assertEquals("B", store.getAssessmentDraft(studentUser.id, "assess_pre")?.answers?.get("q1"))

        store.markAssessmentDraftSynced(studentUser.id, "assess_pre")
        assertTrue(store.getPendingAssessmentDrafts(studentUser.id).isEmpty())

        store.clearAssessmentDraft(studentUser.id, "assess_pre")
        assertNull(store.getAssessmentDraft(studentUser.id, "assess_pre"))
    }

    @Test
    fun `csv report exporter sanitizes formula injection and writes UTF8 BOM with complete columns`() {
        assertEquals("\"'=CMD|'/C calc'!A0\"", Stage7ReportExporter.sanitizeCsvCell("=CMD|'/C calc'!A0"))
        assertEquals("\"'  +1+1\"", Stage7ReportExporter.sanitizeCsvCell("  +1+1"))
        assertEquals("\"'-2+3\"", Stage7ReportExporter.sanitizeCsvCell("-2+3"))
        assertEquals("\"'@SUM(A1:A2)\"", Stage7ReportExporter.sanitizeCsvCell("@SUM(A1:A2)"))
        assertEquals("\"Kata \"\"kutip\"\" aman\"", Stage7ReportExporter.sanitizeCsvCell("Kata \"kutip\" aman"))

        val row = StudentRecapRow(
            studentId = studentUser.id,
            studentName = "=Alya \"Putri\"",
            preTestScore = 75,
            activity1Score = 80,
            activity2Score = 100,
            postTestScore = 90,
            knowledgeAverage = 86.3,
            skillAssessment = SkillAssessment(
                id = "s1",
                studentId = studentUser.id,
                studentName = "Alya",
                teacherId = teacherUser.id,
                classId = qaClass.id,
                inquiryScore = 4,
                conservationSolutionScore = 3,
                synthesisConclusionScore = 4,
                totalRawScore = 11,
                averageScore = 91.7,
                published = true
            ),
            attitudeObservation = AttitudeObservation(
                id = "a1",
                studentId = studentUser.id,
                studentName = "Alya",
                teacherId = teacherUser.id,
                classId = qaClass.id,
                collaborationScore = 4,
                natureEthicsFaithScore = 4,
                published = true
            ),
            cerSubmissions = emptyList(),
            cerStatusLabel = "Disetujui Guru",
            digitalProject = DigitalProject(
                id = "p1",
                studentId = studentUser.id,
                studentName = "Alya",
                teacherId = teacherUser.id,
                classId = qaClass.id,
                title = "Lestari Parijoto",
                status = SubmissionStatus.GRADED,
                score = 92,
                scorePublished = true
            ),
            reflection = StudentReflection(
                id = "r1",
                studentId = studentUser.id,
                teacherId = teacherUser.id,
                classId = qaClass.id,
                moduleId = DemoParijotoData.demoModule.id,
                synthesisSummary = "Etnosains dan konservasi sejalan",
                personalReflection = "Paham fotoinhibisi",
                realActionCommitment = "Menjaga lereng Muria"
            ),
            revisionHistorySummary = emptyList(),
            finalNumericGrade = 89.2,
            finalGradeStatusLabel = "89.2 (A — Sangat Baik)"
        )

        val csv = Stage7ReportExporter.buildClassCsvReport(
            className = qaClass.name,
            classCode = qaClass.classCode,
            weightConfig = GradeWeightConfig(
                classId = qaClass.id,
                teacherId = teacherUser.id,
                moduleId = DemoParijotoData.demoModule.id,
                isConfigured = true,
                knowledgeWeightPercent = 30,
                skillWeightPercent = 30,
                projectWeightPercent = 20,
                attitudeWeightPercent = 20
            ),
            rows = listOf(row)
        )
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("\"Kelas\",\"Kode Kelas\",\"ID Murid\",\"Nama Murid\""))
        assertTrue(csv.contains("\"'=Alya \"\"Putri\"\"\""))
        assertTrue(csv.contains("\"89.2\""))
    }

    @Test
    fun `storage path and image upload validation reject unsafe paths, oversized files, and bad mime`() {
        assertEquals(
            "modules/mod1/file.pdf",
            FirebaseStorageRepository.validateStoragePath("/modules/mod1/file.pdf", listOf("modules/"))
        )

        var badTraversal = false
        try {
            FirebaseStorageRepository.validateStoragePath("modules/../secret.pdf", listOf("modules/"))
        } catch (_: IllegalArgumentException) {
            badTraversal = true
        }
        assertTrue(badTraversal)

        var badPrefix = false
        try {
            FirebaseStorageRepository.validateStoragePath("digital_campaigns/a.jpg", listOf("modules/"))
        } catch (_: IllegalArgumentException) {
            badPrefix = true
        }
        assertTrue(badPrefix)

        FirebaseStorageRepository.validateImageUpload(ByteArray(1024) { 1 }, "image/png")

        var oversized = false
        try {
            FirebaseStorageRepository.validateImageUpload(
                ByteArray(FirebaseStorageRepository.MAX_IMAGE_UPLOAD_BYTES + 1),
                "image/jpeg"
            )
        } catch (_: IllegalArgumentException) {
            oversized = true
        }
        assertTrue(oversized)

        var invalidMime = false
        try {
            FirebaseStorageRepository.validateImageUpload(byteArrayOf(1, 2, 3), "application/pdf")
        } catch (_: IllegalArgumentException) {
            invalidMime = true
        }
        assertTrue(invalidMime)

        val diskErr = FirebaseStorageRepository.toFriendlyStorageError(
            IOException("write failed: ENOSPC (No space left on device)"),
            "mengunduh PDF"
        )
        assertTrue(diskErr.contains("penyimpanan", ignoreCase = true))
    }

    @Test
    fun `isTokenExpiredError distinguishes expired or unauthenticated tokens from transient unavailability`() {
        assertTrue(FirebaseAuthRepository.isTokenExpiredError(IllegalStateException("User token has expired")))
        assertTrue(FirebaseAuthRepository.isTokenExpiredError(IllegalStateException("Request failed: UNAUTHENTICATED")))
        assertFalse(FirebaseAuthRepository.isTokenExpiredError(IllegalStateException("UNAVAILABLE: network offline")))
    }

    @Test
    fun `module pdf space guard flags low storage and evicts stale cached pdf files`() {
        val lowMsg = ModuleViewModel.evaluateFreeSpaceForPdf(5L * 1024L * 1024L)
        assertNotNull(lowMsg)
        assertTrue(lowMsg!!.contains("15 MB"))
        assertNull(ModuleViewModel.evaluateFreeSpaceForPdf(25L * 1024L * 1024L))

        val tempDir = Files.createTempDirectory("parijoto_pdf_cache_test").toFile()
        try {
            val staleFile = File(tempDir, "old_module.pdf").apply { writeText("old") }
            val freshFile = File(tempDir, "fresh_module.pdf").apply { writeText("fresh") }
            val keepFile = File(tempDir, "keep_module.pdf").apply { writeText("keep") }
            val now = 1_000_000_000_000L
            staleFile.setLastModified(now - (10L * 24L * 60L * 60L * 1000L))
            freshFile.setLastModified(now - (1L * 24L * 60L * 60L * 1000L))
            keepFile.setLastModified(now - (20L * 24L * 60L * 60L * 1000L))

            ModuleViewModel.evictStaleCachedPdfsIfNeeded(
                pdfCacheDir = tempDir,
                keepFileName = keepFile.name,
                nowMillis = now
            )

            assertFalse("Stale cache file >7 days should be deleted", staleFile.exists())
            assertTrue("Fresh cache file should remain", freshFile.exists())
            assertTrue("Keep target file should remain", keepFile.exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `PblViewModel retains E-LKM draft offline when network drops and resyncs on recovery`() = runTest {
        val draftStore = OfflineDraftStore(InMemoryDraftKeyValueStore())
        val pblRepo = ToggleableOfflinePblRepository().apply { failSaves = true }
        val classRepo = SingleClassRepo(qaClass)
        val storageRepo = NoopStorageRepo()

        val vm = PblViewModel(pblRepo, classRepo, storageRepo, draftStore)
        val job = backgroundScope.launch { vm.uiState.collect {} }
        vm.bindUser(studentUser)
        advanceUntilIdle()

        val initial = (vm.uiState.value as UiState.Success).data
        vm.saveStudentPhaseWork(
            user = studentUser,
            selectedClass = initial.selectedClass,
            activeGroup = initial.activeStudentGroup,
            currentProgress = initial.progress,
            prerequisiteMode = initial.classConfig.prerequisiteMode,
            phaseType = PBLPhaseType.ORIENTATION,
            activityId = "act_1_1",
            title = "Orientasi Offline",
            summary = "Catatan E-LKM saat jaringan terputus",
            structuredResponses = mapOf("problemIdentification" to "Degradasi habitat Muria"),
            submit = false
        )
        advanceUntilIdle()

        assertEquals(1, vm.pendingSyncCount.value)
        assertTrue(vm.actionMessage.value.orEmpty().contains("perangkat"))
        val afterOfflineData = (vm.uiState.value as UiState.Success).data
        assertTrue(afterOfflineData.submissions.any { it.activityId == "act_1_1" && it.contentSummary.contains("terputus") })

        // Koneksi pulih -> sinkronisasi ulang draf lokal
        pblRepo.failSaves = false
        vm.syncPendingDrafts()
        advanceUntilIdle()

        assertEquals(0, vm.pendingSyncCount.value)
        assertTrue(pblRepo.submissionsFlow.value.any { it.activityId == "act_1_1" })
        job.cancel()
    }

    @Test
    fun `AssessmentViewModel persists draft locally across restart, prevents double submit, rejects oversized media, and exports CSV with audit log`() = runTest {
        val draftStore = OfflineDraftStore(InMemoryDraftKeyValueStore())
        val assessRepo = StatefulAuditAssessmentRepository()
        val classRepo = SingleClassRepo(qaClass, listOf(studentUser))
        val pblRepo = ToggleableOfflinePblRepository()
        val storageRepo = NoopStorageRepo()

        val packages = OriginalAssessmentBankCatalog.defaultAssessmentPackages(
            classId = qaClass.id,
            teacherId = teacherUser.id,
            moduleId = DemoParijotoData.demoModule.id,
            allowedUids = listOf(teacherUser.id, studentUser.id)
        )
        val preTest = packages.first().copy(published = true, isDemoData = false)
        val qs = OriginalAssessmentBankCatalog.originalQuestions(
            assessmentId = preTest.id,
            type = preTest.type,
            teacherId = teacherUser.id,
            allowedUids = preTest.allowedUids
        )
        val keys = OriginalAssessmentBankCatalog.teacherOnlyAnswerKeys(
            assessmentId = preTest.id,
            type = preTest.type,
            teacherId = teacherUser.id
        )
        assessRepo.saveAssessmentPackage(preTest, qs, keys)

        // Simulasi murid menjawab lalu aplikasi ditutup sebelum debounce 650ms remote selesai
        val studentVm1 = AssessmentViewModel(assessRepo, classRepo, pblRepo, storageRepo, draftStore)
        val job1 = backgroundScope.launch { studentVm1.uiState.collect {} }
        studentVm1.bindUser(studentUser)
        runCurrent()

        val firstQ = qs.first()
        studentVm1.updateStudentAnswer(firstQ.id, "C")
        assertEquals(1, studentVm1.pendingSyncCount.value)
        job1.cancel()

        // Simulasi aplikasi dibuka ulang dengan OfflineDraftStore yang sama -> jawaban C dipulihkan
        val studentVm2 = AssessmentViewModel(assessRepo, classRepo, pblRepo, storageRepo, draftStore)
        val job2 = backgroundScope.launch { studentVm2.uiState.collect {} }
        studentVm2.bindUser(studentUser)
        runCurrent()
        assertEquals("C", studentVm2.draftAnswers.value[firstQ.id])

        // Uji penolakan unggah file poster > 5 MB
        studentVm2.uploadCampaignMedia(
            bytes = ByteArray(FirebaseStorageRepository.MAX_IMAGE_UPLOAD_BYTES + 100),
            fileExtension = "jpg",
            contentType = "image/jpeg"
        )
        assertTrue(studentVm2.actionError.value.orEmpty().contains("5 MB"))
        studentVm2.clearFeedbackMessages()

        // Kumpul final -> cek anti double submission
        studentVm2.submitFinalAttempt()
        advanceUntilIdle()
        assertEquals(SubmissionStatus.SUBMITTED, (studentVm2.uiState.value as UiState.Success).data.studentAttemptForSelected?.status)

        studentVm2.submitFinalAttempt()
        advanceUntilIdle()
        assertTrue(studentVm2.actionError.value.orEmpty().contains("dikumpulkan"))
        job2.cancel()

        // Guru ekspor laporan kelas CSV & log audit tercatat
        val teacherVm = AssessmentViewModel(assessRepo, classRepo, pblRepo, storageRepo, OfflineDraftStore(InMemoryDraftKeyValueStore()))
        val tJob = backgroundScope.launch { teacherVm.uiState.collect {} }
        teacherVm.bindUser(teacherUser)
        advanceUntilIdle()

        val exported = teacherVm.buildClassCsvReport()
        assertNotNull(exported)
        assertTrue(exported!!.first.endsWith(".csv"))
        assertTrue(exported.second.contains("Alya Putri"))

        teacherVm.logReportExported(exported.first)
        advanceUntilIdle()
        assertTrue(assessRepo.classAuditActions.any { it.contains("REPORT_EXPORTED") })
        tJob.cancel()
    }

    private class ToggleableOfflinePblRepository : PblRepository {
        var failSaves = false
        val configFlow = MutableStateFlow<PblClassConfig?>(null)
        val progressMap = MutableStateFlow<Map<String, PBLProgress>>(emptyMap())
        val submissionsFlow = MutableStateFlow<List<ActivitySubmission>>(emptyList())

        override fun observeClassConfig(classId: String): Flow<PblClassConfig?> = configFlow
        override fun observeStudentProgress(studentId: String, moduleId: String): Flow<PBLProgress?> =
            progressMap.map { it["${studentId}_$moduleId"] }
        override fun observeTeacherClassProgress(teacherId: String, classId: String): Flow<List<PBLProgress>> =
            progressMap.map { it.values.filter { p -> p.teacherId == teacherId && p.classId == classId } }
        override fun observeSubmissions(userId: String, role: UserRole, moduleId: String): Flow<List<ActivitySubmission>> =
            submissionsFlow.map { list ->
                list.filter { it.moduleId == moduleId && (if (role == UserRole.TEACHER) it.teacherId == userId else it.studentId == userId) }
            }

        override suspend fun saveClassConfig(config: PblClassConfig): Result<Unit> {
            configFlow.value = config
            return Result.success(Unit)
        }

        override suspend fun savePhaseProgress(progress: PBLProgress): Result<Unit> {
            if (failSaves) return Result.failure(IllegalStateException("offline"))
            progressMap.value = progressMap.value + (progress.id to progress)
            return Result.success(Unit)
        }

        override suspend fun submitActivity(submission: ActivitySubmission): Result<Unit> {
            if (failSaves) return Result.failure(IllegalStateException("offline"))
            submissionsFlow.value = submissionsFlow.value.filterNot { it.id == submission.id } + submission
            return Result.success(Unit)
        }

        override suspend fun saveStudentPhaseWork(
            progress: PBLProgress,
            submission: ActivitySubmission,
            reflection: StudentReflection?
        ): Result<Unit> {
            if (failSaves) {
                return Result.failure(IllegalStateException("Network unavailable"))
            }
            progressMap.value = progressMap.value + (progress.id to progress)
            submissionsFlow.value = submissionsFlow.value.filterNot { it.id == submission.id } + submission
            return Result.success(Unit)
        }

        override suspend fun reviewSubmissionAndPhase(
            submission: ActivitySubmission,
            newSubmissionStatus: SubmissionStatus,
            newPhaseStatus: PBLPhaseStatus,
            teacherFeedback: String,
            prerequisiteMode: PblPrerequisiteMode
        ): Result<Unit> = Result.success(Unit)

        override suspend fun reviewPhaseDirectly(
            progress: PBLProgress,
            phaseType: PBLPhaseType,
            newPhaseStatus: PBLPhaseStatus,
            teacherComment: String,
            prerequisiteMode: PblPrerequisiteMode
        ): Result<Unit> = Result.success(Unit)
    }

    private class SingleClassRepo(
        private val room: ClassRoom,
        students: List<User> = emptyList()
    ) : SchoolClassRepository {
        private val members = students.map { u ->
            ClassMember(
                id = u.id,
                classId = room.id,
                userId = u.id,
                teacherId = room.teacherId,
                displayName = u.displayName,
                email = u.email,
                studentNumber = u.studentNumber,
                role = u.role
            )
        }
        override fun observeClasses(userId: String, role: UserRole): Flow<List<ClassRoom>> = flowOf(listOf(room))
        override fun observeClassById(classId: String): Flow<ClassRoom?> = flowOf(room)
        override fun observeStudyGroups(classId: String, userId: String, role: UserRole): Flow<List<StudyGroup>> = flowOf(emptyList())
        override fun observeStudyGroupById(classId: String, groupId: String): Flow<StudyGroup?> = flowOf(null)
        override fun observeClassMembers(classId: String, userId: String, role: UserRole): Flow<List<ClassMember>> = flowOf(members)
        override fun observeGroupTasks(classId: String, groupId: String, userId: String, role: UserRole): Flow<List<GroupTask>> = flowOf(emptyList())
        override suspend fun createClass(teacher: User, name: String, description: String, gradeLevel: String, fase: String, academicYear: String) = Result.success(room)
        override suspend fun updateClassDetails(classId: String, teacherId: String, name: String, description: String) = Result.success(Unit)
        override suspend fun setClassActive(classId: String, teacherId: String, isActive: Boolean) = Result.success(Unit)
        override suspend fun regenerateClassCode(classId: String, teacherId: String) = Result.success(room.classCode)
        override suspend fun joinClassByCode(student: User, rawCode: String) = Result.success(room)
        override suspend fun removeStudentFromClass(classId: String, teacherId: String, studentUid: String) = Result.success(Unit)
        override suspend fun createStudyGroup(classId: String, teacherId: String, name: String, topicFocus: String, members: List<ClassMember>, leaderId: String): Result<StudyGroup> = error("unused")
        override suspend fun updateStudyGroupLeaderAndMembers(classId: String, groupId: String, teacherId: String, name: String, topicFocus: String, members: List<ClassMember>, leaderId: String) = Result.success(Unit)
        override suspend fun moveMemberBetweenGroups(classId: String, teacherId: String, fromGroupId: String, toGroupId: String, member: ClassMember) = Result.success(Unit)
        override suspend fun createGroupTask(classId: String, groupId: String, teacherId: String, title: String, description: String, assignedMemberId: String, assignedMemberName: String, memberIds: List<String>): Result<GroupTask> = error("unused")
        override suspend fun updateGroupTaskStatus(classId: String, groupId: String, taskId: String, newStatus: GroupTaskStatus) = Result.success(Unit)
        override suspend fun deleteGroupTask(classId: String, groupId: String, taskId: String, teacherId: String) = Result.success(Unit)
    }

    private class StatefulAuditAssessmentRepository : AssessmentRepository {
        private val assessments = MutableStateFlow<List<Assessment>>(emptyList())
        private val questionsMap = MutableStateFlow<Map<String, List<Question>>>(emptyMap())
        private val keysMap = MutableStateFlow<Map<String, AssessmentAnswerKey>>(emptyMap())
        private val attempts = MutableStateFlow<List<AssessmentAttempt>>(emptyList())
        val classAuditActions = mutableListOf<String>()

        override fun observeAssessments(moduleId: String, userId: String): Flow<List<Assessment>> =
            assessments.map { list -> list.filter { it.moduleId == moduleId && userId in it.allowedUids } }
        override fun observeTeacherAssessments(moduleId: String, teacherId: String): Flow<List<Assessment>> =
            assessments.map { list -> list.filter { it.moduleId == moduleId && it.teacherId == teacherId } }
        override fun observeQuestions(assessmentId: String): Flow<List<Question>> =
            questionsMap.map { it[assessmentId].orEmpty() }
        override fun observeAnswerKeys(assessmentId: String, teacherId: String): Flow<AssessmentAnswerKey?> =
            keysMap.map { it[assessmentId]?.takeIf { k -> k.teacherId == teacherId } }
        override fun observeAttempts(userId: String, role: UserRole): Flow<List<AssessmentAttempt>> =
            attempts.map { list -> list.filter { if (role == UserRole.TEACHER) it.teacherId == userId else it.studentId == userId } }
        override fun observeAttemptAuditLogs(attemptId: String): Flow<List<AttemptAuditEntry>> = flowOf(emptyList())
        override fun observeSkillAssessments(userId: String, role: UserRole): Flow<List<SkillAssessment>> = flowOf(emptyList())
        override fun observeAttitudeObservations(userId: String, role: UserRole): Flow<List<AttitudeObservation>> = flowOf(emptyList())
        override fun observeDigitalProjects(userId: String, role: UserRole): Flow<List<DigitalProject>> = flowOf(emptyList())
        override fun observeReflections(userId: String, role: UserRole): Flow<List<StudentReflection>> = flowOf(emptyList())
        override fun observeGradeWeightConfig(classId: String): Flow<GradeWeightConfig?> = flowOf(null)
        override fun observeGrades(userId: String, role: UserRole): Flow<List<Grade>> = flowOf(emptyList())

        override suspend fun saveAssessmentPackage(assessment: Assessment, questions: List<Question>, answerKey: AssessmentAnswerKey): Result<Unit> {
            assessments.value = assessments.value.filterNot { it.id == assessment.id } + assessment
            questionsMap.value = questionsMap.value + (assessment.id to questions)
            keysMap.value = keysMap.value + (assessment.id to answerKey)
            return Result.success(Unit)
        }

        override suspend fun updateAssessmentScheduleAndPolicy(assessment: Assessment): Result<Unit> = Result.success(Unit)
        override suspend fun upsertQuestionAndKey(assessment: Assessment, question: Question, mcKey: String?, essayModelGuide: String?): Result<Unit> = Result.success(Unit)
        override suspend fun deleteQuestion(assessmentId: String, questionId: String): Result<Unit> = Result.success(Unit)
        override suspend fun reorderQuestions(assessmentId: String, orderedQuestions: List<Question>): Result<Unit> = Result.success(Unit)
        override suspend fun saveAttemptDraft(assessment: Assessment, attempt: AssessmentAttempt, actorName: String): Result<Unit> {
            attempts.value = attempts.value.filterNot { it.id == attempt.id } + attempt
            return Result.success(Unit)
        }

        override suspend fun submitFinalAttempt(assessment: Assessment, attempt: AssessmentAttempt, actorName: String): Result<Unit> {
            val existing = attempts.value.firstOrNull { it.id == attempt.id }
            if (existing != null && existing.status == SubmissionStatus.SUBMITTED) {
                return Result.failure(IllegalStateException("Pengumpulan ganda dicegah"))
            }
            val submitted = attempt.copy(status = SubmissionStatus.SUBMITTED, submittedAtMillis = System.currentTimeMillis())
            attempts.value = attempts.value.filterNot { it.id == submitted.id } + submitted
            return Result.success(Unit)
        }

        override suspend fun gradeAttemptWithAnswerKeys(attempt: AssessmentAttempt, assessment: Assessment, questions: List<Question>, essayRubricScores: Map<String, Int>, essayFeedbacks: Map<String, String>, overallFeedback: String, publishScore: Boolean, actorName: String): Result<AssessmentAttempt> = Result.success(attempt)
        override suspend fun reopenAttemptForRevision(attempt: AssessmentAttempt, teacherNote: String, actorName: String): Result<Unit> = Result.success(Unit)
        override suspend fun saveSkillAssessment(assessment: SkillAssessment): Result<Unit> = Result.success(Unit)
        override suspend fun saveAttitudeObservation(observation: AttitudeObservation): Result<Unit> = Result.success(Unit)
        override suspend fun saveOrSubmitDigitalProject(project: DigitalProject, submit: Boolean, actorName: String): Result<Unit> = Result.success(Unit)
        override suspend fun reviewDigitalProject(project: DigitalProject, status: SubmissionStatus, score: Int?, scorePublished: Boolean, feedback: String, actorName: String): Result<Unit> = Result.success(Unit)
        override suspend fun saveGradeWeightConfig(config: GradeWeightConfig): Result<Unit> = Result.success(Unit)
        override suspend fun saveOrUpdateGradeRecap(grade: Grade): Result<Unit> = Result.success(Unit)
        override suspend fun submitReflection(reflection: StudentReflection): Result<Unit> = Result.success(Unit)

        override suspend fun recordClassAuditLog(
            classId: String,
            actorId: String,
            actorName: String,
            actorRole: UserRole,
            action: String,
            details: String
        ): Result<Unit> {
            classAuditActions.add("$classId:$actorId:$action")
            return Result.success(Unit)
        }
    }

    private class NoopStorageRepo : StorageRepository {
        override suspend fun getLicensedPdfUrl(storagePath: String): Result<String> = Result.success("https://example.com/$storagePath")
        override suspend fun downloadLicensedPdfToCache(storagePath: String, destinationFile: File, onProgress: (Int) -> Unit): Result<File> = Result.failure(IllegalStateException("unused"))
        override suspend fun uploadPblEvidence(storagePath: String, data: ByteArray, contentType: String): Result<String> = Result.success(storagePath)
    }
}
