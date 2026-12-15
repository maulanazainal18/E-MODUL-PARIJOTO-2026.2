package com.example

import com.example.data.demo.DemoParijotoData
import com.example.data.demo.OriginalAssessmentBankCatalog
import com.example.domain.model.Assessment
import com.example.domain.model.AssessmentAnswerKey
import com.example.domain.model.AssessmentAttempt
import com.example.domain.model.AssessmentScoringEngine
import com.example.domain.model.AssessmentType
import com.example.domain.model.AttemptAuditEntry
import com.example.domain.model.AttitudeObservation
import com.example.domain.model.ClassMember
import com.example.domain.model.ClassRoom
import com.example.domain.model.DigitalProject
import com.example.domain.model.Grade
import com.example.domain.model.GradeWeightConfig
import com.example.domain.model.ActivitySubmission
import com.example.domain.model.GroupTask
import com.example.domain.model.GroupTaskStatus
import com.example.domain.model.PBLPhaseStatus
import com.example.domain.model.PBLPhaseType
import com.example.domain.model.PBLProgress
import com.example.domain.model.PblClassConfig
import com.example.domain.model.PblPrerequisiteMode
import com.example.domain.model.Question
import com.example.domain.model.QuestionType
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
import com.example.ui.common.UiState
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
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

@OptIn(ExperimentalCoroutinesApi::class)
class AssessmentKnowledgeUnitTest {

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
        description = "Kelas Parijoto",
        classCode = "PRJ10A",
        teacherId = "teacher_1",
        teacherName = "Ibu Sari, S.Pd.",
        isActive = true,
        studentCount = 1,
        studentUids = listOf("student_1"),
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
    fun `katalog bank soal orisinal memenuhi jumlah tepat 4 jenis asesmen tanpa menyertakan kunci pada Question`() {
        val packages = OriginalAssessmentBankCatalog.defaultAssessmentPackages(
            classId = biologyClass.id,
            teacherId = teacherUser.id,
            moduleId = DemoParijotoData.demoModule.id,
            allowedUids = listOf(teacherUser.id, studentUser.id)
        )
        assertEquals(4, packages.size)

        val expectedSpecs = mapOf(
            AssessmentType.PRE_TEST to (10 to 2),
            AssessmentType.ACTIVITY_1_PRACTICE to (5 to 0),
            AssessmentType.ACTIVITY_2_PRACTICE to (5 to 0),
            AssessmentType.POST_TEST to (10 to 2)
        )

        packages.forEach { assessment ->
            val (expMc, expEssay) = expectedSpecs.getValue(assessment.type)
            val qs = OriginalAssessmentBankCatalog.originalQuestions(
                assessmentId = assessment.id,
                type = assessment.type,
                teacherId = teacherUser.id,
                allowedUids = assessment.allowedUids
            )
            val mcList = qs.filter { it.type == QuestionType.MULTIPLE_CHOICE }
            val essayList = qs.filter { it.type == QuestionType.ESSAY }

            assertEquals(expMc, mcList.size)
            assertEquals(expEssay, essayList.size)
            assertEquals(expMc + expEssay, qs.size)

            mcList.forEach { q ->
                assertEquals("Setiap soal PG wajib memiliki 5 opsi A-E", 5, q.options.size)
            }

            val keys = OriginalAssessmentBankCatalog.teacherOnlyAnswerKeys(
                assessmentId = assessment.id,
                type = assessment.type,
                teacherId = teacherUser.id
            )
            assertEquals(expMc, keys.mcKeys.size)
            assertEquals(expEssay, keys.essayModelGuides.size)
        }
    }

    @Test
    fun `mesin hitung nilai menghitung PG otomatis dan rubrik uraian 0-4 secara akurat`() {
        val mcIds = (1..10).map { "mc_$it" }
        val keys = mcIds.associateWith { "B" }
        val studentAnswers = mcIds.take(8).associateWith { "B" } + mapOf("mc_9" to "A", "mc_10" to "")
        val mcResult = AssessmentScoringEngine.gradeMultipleChoice(mcIds, studentAnswers, keys)
        assertEquals(8, mcResult.correctCount)
        assertEquals(10, mcResult.totalMcQuestions)
        assertEquals(80, mcResult.mcAutoScore)

        val essayScore = AssessmentScoringEngine.computeEssayScorePercent(
            essayQuestionIds = listOf("e1", "e2"),
            rubricScores = mapOf("e1" to 4, "e2" to 2) // 6 / 8 = 75%
        )
        assertEquals(75, essayScore)

        // Bobot campuran 60% PG + 40% Uraian -> 80*0.6 + 75*0.4 = 48 + 30 = 78
        assertEquals(78, AssessmentScoringEngine.computeTotalScore(10, 2, mcResult.mcAutoScore, essayScore))
        // Bobot murni PG (Latihan Aktivitas 1/2)
        assertEquals(80, AssessmentScoringEngine.computeTotalScore(5, 0, 80, 0))
    }

    @Test
    fun `alur guru menyiapkan paket, mengedit dan mengurutkan soal, menilai 0-4, memublikasikan skor, serta membuka revisi`() = runTest {
        val repo = FakeAssessmentRepository()
        val classRepo = FakeSchoolClassRepository(biologyClass, listOf(studentUser))
        val pblRepo = FakePblRepository()
        val storageRepo = FakeStorageRepository()

        val teacherVm = AssessmentViewModel(repo, classRepo, pblRepo, storageRepo)
        val collectorJob = launch { teacherVm.uiState.collect {} }
        teacherVm.bindUser(teacherUser)
        advanceUntilIdle()

        // 1. Guru menyiapkan 4 paket asesmen orisinal ke kelas
        teacherVm.seedOriginalAssessmentsForClass()
        advanceUntilIdle()

        var teacherData = (teacherVm.uiState.value as UiState.Success).data
        assertFalse(teacherData.isUsingDemoData)
        assertEquals(4, teacherData.assessments.size)
        assertNotNull("Guru berhak melihat kunci jawaban terpisah", teacherData.teacherAnswerKey)

        // 2. Guru mengurutkan ulang soal & menambah soal baru dengan opsi A-E + kunci D
        val preTest = teacherData.selectedAssessment!!
        val originalFirstId = teacherData.questions.first().id
        val originalSecondId = teacherData.questions[1].id
        teacherVm.moveQuestion(originalFirstId, moveUp = false)
        advanceUntilIdle()

        teacherData = (teacherVm.uiState.value as UiState.Success).data
        assertEquals(originalSecondId, teacherData.questions.first().id)
        assertEquals(originalFirstId, teacherData.questions[1].id)

        teacherVm.saveQuestionAndKey(
            existingQuestion = null,
            type = QuestionType.MULTIPLE_CHOICE,
            prompt = "Soal Tambahan Guru tentang Mikroklimat Muria",
            topicTag = "Mikroklimat",
            options = listOf("Opsi A", "Opsi B", "Opsi C", "Opsi D", "Opsi E"),
            mcKey = "D",
            essayRubricText = "",
            essayModelGuide = null
        )
        advanceUntilIdle()
        teacherData = (teacherVm.uiState.value as UiState.Success).data
        assertEquals(13, teacherData.questions.size)

        // 3. Murid membuka asesmen: TIDAK pernah menerima teacherAnswerKey
        val studentVm = AssessmentViewModel(repo, classRepo, pblRepo, storageRepo)
        val studentCollector = launch { studentVm.uiState.collect {} }
        studentVm.bindUser(studentUser)
        runCurrent()

        var studentData = (studentVm.uiState.value as UiState.Success).data
        assertNull("Kunci jawaban DILARANG dikirim ke state murid", studentData.teacherAnswerKey)

        // Auto-save draf berjalan lalu kumpul final
        val firstMc = studentData.questions.first { it.type == QuestionType.MULTIPLE_CHOICE }
        val firstEssay = studentData.questions.first { it.type == QuestionType.ESSAY }
        studentVm.updateStudentAnswer(firstMc.id, teacherData.teacherAnswerKey!!.mcKeys.getValue(firstMc.id))
        studentVm.updateStudentAnswer(firstEssay.id, "Penurunan kanopi memicu fotoinhibisi dan penurunan turgor sel.")
        advanceTimeBy(750L)
        runCurrent()

        studentData = (studentVm.uiState.value as UiState.Success).data
        assertEquals(SubmissionStatus.DRAFT, studentData.studentAttemptForSelected?.status)

        studentVm.submitFinalAttempt()
        advanceUntilIdle()

        studentData = (studentVm.uiState.value as UiState.Success).data
        val submittedAttempt = studentData.studentAttemptForSelected!!
        assertEquals(SubmissionStatus.SUBMITTED, submittedAttempt.status)
        assertFalse(submittedAttempt.scorePublished)
        assertFalse("Setelah dikumpulkan, murid terkunci dari edit jawaban", studentVm.canStudentEdit(preTest, submittedAttempt))

        // Pengumpulan ganda oleh murid ditolak
        val dupResult = repo.submitFinalAttempt(preTest, submittedAttempt, studentUser.displayName)
        assertTrue(dupResult.isFailure)

        // 4. Guru menilai PG (draf guru -> belum publish ke murid) lalu publish ke murid
        advanceUntilIdle()
        teacherData = (teacherVm.uiState.value as UiState.Success).data
        val reviewTarget = teacherData.selectedAttemptForReview!!
        val essayScores = teacherData.questions
            .filter { it.type == QuestionType.ESSAY }
            .associate { it.id to 4 }

        teacherVm.gradeAndPublishAttempt(
            attempt = reviewTarget,
            essayRubricScores = essayScores,
            essayFeedbacks = mapOf(firstEssay.id to "Penjelasan sebab-akibat sangat runtut."),
            overallFeedback = "Luar biasa, lanjutkan ke tahap penyelidikan.",
            publishScore = false
        )
        advanceUntilIdle()

        studentData = (studentVm.uiState.value as UiState.Success).data
        assertEquals(SubmissionStatus.GRADED, studentData.studentAttemptForSelected?.status)
        assertFalse("Nilai belum dipublikasikan ke murid", studentData.studentAttemptForSelected?.scorePublished ?: true)

        teacherVm.gradeAndPublishAttempt(
            attempt = (teacherVm.uiState.value as UiState.Success).data.selectedAttemptForReview!!,
            essayRubricScores = essayScores,
            essayFeedbacks = mapOf(firstEssay.id to "Penjelasan sebab-akibat sangat runtut."),
            overallFeedback = "Nilai resmi diterbitkan.",
            publishScore = true
        )
        advanceUntilIdle()

        studentData = (studentVm.uiState.value as UiState.Success).data
        assertTrue(studentData.studentAttemptForSelected?.scorePublished == true)
        assertTrue((studentData.studentAttemptForSelected?.totalScore ?: 0) > 0)
        assertTrue(studentData.attemptAuditLogs.any { it.action == "FINAL_SUBMITTED" })
        assertTrue(studentData.attemptAuditLogs.any { it.action == "SCORE_PUBLISHED" })

        // 5. Jika jadwal ditutup, murid tetap terkunci KECUALI guru membuka kesempatan revisi
        teacherVm.saveScheduleAndPolicy(
            published = true,
            openAtMillis = null,
            closeAtMillis = System.currentTimeMillis() - 10_000L,
            durationMinutes = 30,
            timerEnabled = true,
            allowRevision = true
        )
        advanceUntilIdle()

        val closedAssess = (studentVm.uiState.value as UiState.Success).data.selectedAssessment!!
        assertFalse(closedAssess.isCurrentlyOpen(System.currentTimeMillis()))
        assertFalse(studentVm.canStudentEdit(closedAssess, studentData.studentAttemptForSelected))

        teacherVm.reopenAttemptForRevision(
            (teacherVm.uiState.value as UiState.Success).data.selectedAttemptForReview!!,
            "Tambahkan contoh indikator turgor."
        )
        advanceUntilIdle()

        studentData = (studentVm.uiState.value as UiState.Success).data
        assertEquals(SubmissionStatus.NEEDS_REVISION, studentData.studentAttemptForSelected?.status)
        assertTrue(
            "Guru membuka revisi -> murid boleh merevisi walau jadwal sudah lewat",
            studentVm.canStudentEdit(closedAssess, studentData.studentAttemptForSelected)
        )

        collectorJob.cancel()
        studentCollector.cancel()
    }

    private class FakeAssessmentRepository : AssessmentRepository {
        private val assessments = MutableStateFlow<List<Assessment>>(emptyList())
        private val questionsMap = MutableStateFlow<Map<String, List<Question>>>(emptyMap())
        private val keysMap = MutableStateFlow<Map<String, AssessmentAnswerKey>>(emptyMap())
        private val attempts = MutableStateFlow<List<AssessmentAttempt>>(emptyList())
        private val auditsMap = MutableStateFlow<Map<String, List<AttemptAuditEntry>>>(emptyMap())
        private val grades = MutableStateFlow<List<Grade>>(emptyList())

        override fun observeAssessments(moduleId: String, userId: String): Flow<List<Assessment>> =
            assessments.map { list -> list.filter { it.moduleId == moduleId && userId in it.allowedUids } }

        override fun observeTeacherAssessments(moduleId: String, teacherId: String): Flow<List<Assessment>> =
            assessments.map { list -> list.filter { it.moduleId == moduleId && it.teacherId == teacherId } }

        override fun observeQuestions(assessmentId: String): Flow<List<Question>> =
            questionsMap.map { map -> (map[assessmentId] ?: emptyList()).sortedBy { it.order } }

        override fun observeAnswerKeys(assessmentId: String, teacherId: String): Flow<AssessmentAnswerKey?> =
            keysMap.map { map -> map[assessmentId]?.takeIf { it.teacherId == teacherId } }

        override fun observeAttempts(userId: String, role: UserRole): Flow<List<AssessmentAttempt>> =
            attempts.map { list ->
                list.filter { if (role == UserRole.TEACHER) it.teacherId == userId else it.studentId == userId }
            }

        override fun observeAttemptAuditLogs(attemptId: String): Flow<List<AttemptAuditEntry>> =
            auditsMap.map { map -> map[attemptId] ?: emptyList() }

        override fun observeSkillAssessments(userId: String, role: UserRole): Flow<List<SkillAssessment>> =
            flowOf(emptyList())

        override fun observeAttitudeObservations(userId: String, role: UserRole): Flow<List<AttitudeObservation>> =
            flowOf(emptyList())

        override fun observeDigitalProjects(userId: String, role: UserRole): Flow<List<DigitalProject>> =
            flowOf(emptyList())

        override fun observeReflections(userId: String, role: UserRole): Flow<List<StudentReflection>> =
            flowOf(emptyList())

        override fun observeGradeWeightConfig(classId: String): Flow<GradeWeightConfig?> =
            flowOf(null)

        override fun observeGrades(userId: String, role: UserRole): Flow<List<Grade>> =
            grades

        override suspend fun saveAssessmentPackage(
            assessment: Assessment,
            questions: List<Question>,
            answerKey: AssessmentAnswerKey
        ): Result<Unit> {
            assessments.value = assessments.value.filterNot { it.id == assessment.id } + assessment
            questionsMap.value = questionsMap.value + (assessment.id to questions)
            keysMap.value = keysMap.value + (assessment.id to answerKey)
            return Result.success(Unit)
        }

        override suspend fun updateAssessmentScheduleAndPolicy(assessment: Assessment): Result<Unit> {
            assessments.value = assessments.value.map { if (it.id == assessment.id) assessment else it }
            return Result.success(Unit)
        }

        override suspend fun upsertQuestionAndKey(
            assessment: Assessment,
            question: Question,
            mcKey: String?,
            essayModelGuide: String?
        ): Result<Unit> {
            val currentQs = (questionsMap.value[assessment.id] ?: emptyList()).filterNot { it.id == question.id } + question
            questionsMap.value = questionsMap.value + (assessment.id to currentQs.sortedBy { it.order })
            val currentKey = keysMap.value[assessment.id]
                ?: AssessmentAnswerKey(assessment.id, assessment.teacherId)
            val nextMc = currentKey.mcKeys.toMutableMap().apply {
                if (question.type == QuestionType.MULTIPLE_CHOICE && !mcKey.isNullOrBlank()) put(question.id, mcKey)
                else remove(question.id)
            }
            val nextGuides = currentKey.essayModelGuides.toMutableMap().apply {
                if (question.type == QuestionType.ESSAY && essayModelGuide != null) put(question.id, essayModelGuide)
                else remove(question.id)
            }
            keysMap.value = keysMap.value + (assessment.id to currentKey.copy(mcKeys = nextMc, essayModelGuides = nextGuides))
            return Result.success(Unit)
        }

        override suspend fun deleteQuestion(assessmentId: String, questionId: String): Result<Unit> {
            val remaining = (questionsMap.value[assessmentId] ?: emptyList())
                .filterNot { it.id == questionId }
                .sortedBy { it.order }
                .mapIndexed { i, q -> q.copy(order = i + 1) }
            questionsMap.value = questionsMap.value + (assessmentId to remaining)
            return Result.success(Unit)
        }

        override suspend fun reorderQuestions(assessmentId: String, orderedQuestions: List<Question>): Result<Unit> {
            val renumbered = orderedQuestions.mapIndexed { idx, q -> q.copy(order = idx + 1) }
            questionsMap.value = questionsMap.value + (assessmentId to renumbered)
            return Result.success(Unit)
        }

        override suspend fun saveAttemptDraft(
            assessment: Assessment,
            attempt: AssessmentAttempt,
            actorName: String
        ): Result<Unit> {
            val existing = attempts.value.firstOrNull { it.id == attempt.id }
            if (existing != null && existing.status != SubmissionStatus.DRAFT &&
                !(existing.status == SubmissionStatus.NEEDS_REVISION && existing.revisionAllowed)
            ) {
                return Result.failure(IllegalStateException("Terkunci"))
            }
            val saved = attempt.copy(
                status = if (existing?.status == SubmissionStatus.NEEDS_REVISION) SubmissionStatus.NEEDS_REVISION else SubmissionStatus.DRAFT,
                revisionAllowed = existing?.revisionAllowed ?: false
            )
            attempts.value = attempts.value.filterNot { it.id == saved.id } + saved
            return Result.success(Unit)
        }

        override suspend fun submitFinalAttempt(
            assessment: Assessment,
            attempt: AssessmentAttempt,
            actorName: String
        ): Result<Unit> {
            val existing = attempts.value.firstOrNull { it.id == attempt.id }
            if (existing != null && existing.status != SubmissionStatus.DRAFT &&
                !(existing.status == SubmissionStatus.NEEDS_REVISION && existing.revisionAllowed)
            ) {
                return Result.failure(IllegalStateException("Pengumpulan ganda dicegah"))
            }
            val submitted = attempt.copy(
                status = SubmissionStatus.SUBMITTED,
                submittedAtMillis = System.currentTimeMillis(),
                revisionAllowed = false
            )
            attempts.value = attempts.value.filterNot { it.id == submitted.id } + submitted
            appendAudit(
                AttemptAuditEntry(
                    id = "log_${System.nanoTime()}",
                    attemptId = submitted.id,
                    assessmentId = assessment.id,
                    actorId = attempt.studentId,
                    actorName = actorName,
                    actorRole = UserRole.STUDENT,
                    action = "FINAL_SUBMITTED",
                    details = "Final submission",
                    timestampMillis = System.currentTimeMillis()
                )
            )
            return Result.success(Unit)
        }

        override suspend fun gradeAttemptWithAnswerKeys(
            attempt: AssessmentAttempt,
            assessment: Assessment,
            questions: List<Question>,
            essayRubricScores: Map<String, Int>,
            essayFeedbacks: Map<String, String>,
            overallFeedback: String,
            publishScore: Boolean,
            actorName: String
        ): Result<AssessmentAttempt> {
            val keyDoc = keysMap.value[assessment.id] ?: AssessmentAnswerKey(assessment.id, assessment.teacherId)
            val mcIds = questions.filter { it.type == QuestionType.MULTIPLE_CHOICE }.map { it.id }
            val essayIds = questions.filter { it.type == QuestionType.ESSAY }.map { it.id }
            val mcRes = AssessmentScoringEngine.gradeMultipleChoice(mcIds, attempt.answers, keyDoc.mcKeys)
            val esScore = AssessmentScoringEngine.computeEssayScorePercent(essayIds, essayRubricScores)
            val total = AssessmentScoringEngine.computeTotalScore(mcIds.size, essayIds.size, mcRes.mcAutoScore, esScore)
            val graded = attempt.copy(
                mcCorrectCount = mcRes.correctCount,
                mcTotalQuestions = mcRes.totalMcQuestions,
                mcAutoScore = mcRes.mcAutoScore,
                essayRubricScores = essayRubricScores,
                essayFeedbacks = essayFeedbacks,
                essayScore = esScore,
                totalScore = total,
                scorePublished = publishScore,
                teacherFeedback = overallFeedback,
                status = SubmissionStatus.GRADED,
                gradedAtMillis = System.currentTimeMillis(),
                revisionAllowed = false
            )
            attempts.value = attempts.value.filterNot { it.id == graded.id } + graded
            appendAudit(
                AttemptAuditEntry(
                    id = "log_${System.nanoTime()}",
                    attemptId = graded.id,
                    assessmentId = assessment.id,
                    actorId = assessment.teacherId,
                    actorName = actorName,
                    actorRole = UserRole.TEACHER,
                    action = if (publishScore) "SCORE_PUBLISHED" else "ESSAY_GRADED",
                    details = "Total $total",
                    timestampMillis = System.currentTimeMillis()
                )
            )
            return Result.success(graded)
        }

        override suspend fun reopenAttemptForRevision(
            attempt: AssessmentAttempt,
            teacherNote: String,
            actorName: String
        ): Result<Unit> {
            val reopened = attempt.copy(
                status = SubmissionStatus.NEEDS_REVISION,
                revisionAllowed = true,
                scorePublished = false,
                teacherFeedback = teacherNote
            )
            attempts.value = attempts.value.filterNot { it.id == reopened.id } + reopened
            appendAudit(
                AttemptAuditEntry(
                    id = "log_${System.nanoTime()}",
                    attemptId = reopened.id,
                    assessmentId = reopened.assessmentId,
                    actorId = reopened.teacherId,
                    actorName = actorName,
                    actorRole = UserRole.TEACHER,
                    action = "REVISION_OPENED",
                    details = teacherNote,
                    timestampMillis = System.currentTimeMillis()
                )
            )
            return Result.success(Unit)
        }

        override suspend fun saveSkillAssessment(assessment: SkillAssessment): Result<Unit> = Result.success(Unit)
        override suspend fun saveAttitudeObservation(observation: AttitudeObservation): Result<Unit> = Result.success(Unit)
        override suspend fun saveOrSubmitDigitalProject(project: DigitalProject, submit: Boolean, actorName: String): Result<Unit> = Result.success(Unit)
        override suspend fun reviewDigitalProject(project: DigitalProject, status: SubmissionStatus, score: Int?, scorePublished: Boolean, feedback: String, actorName: String): Result<Unit> = Result.success(Unit)
        override suspend fun saveGradeWeightConfig(config: GradeWeightConfig): Result<Unit> = Result.success(Unit)
        override suspend fun saveOrUpdateGradeRecap(grade: Grade): Result<Unit> = Result.success(Unit)
        override suspend fun submitReflection(reflection: StudentReflection): Result<Unit> = Result.success(Unit)

        private fun appendAudit(entry: AttemptAuditEntry) {
            val current = auditsMap.value[entry.attemptId] ?: emptyList()
            auditsMap.value = auditsMap.value + (entry.attemptId to (listOf(entry) + current))
        }
    }

    private class FakeSchoolClassRepository(
        private val classRoom: ClassRoom,
        students: List<User>
    ) : SchoolClassRepository {
        private val members = students.map { u ->
            ClassMember(
                id = u.id,
                classId = classRoom.id,
                userId = u.id,
                teacherId = classRoom.teacherId,
                displayName = u.displayName,
                email = u.email,
                studentNumber = u.studentNumber,
                role = u.role
            )
        }

        override fun observeClasses(userId: String, role: UserRole): Flow<List<ClassRoom>> = flowOf(listOf(classRoom))
        override fun observeClassById(classId: String): Flow<ClassRoom?> = flowOf(classRoom)
        override fun observeStudyGroups(classId: String, userId: String, role: UserRole): Flow<List<StudyGroup>> = flowOf(emptyList())
        override fun observeStudyGroupById(classId: String, groupId: String): Flow<StudyGroup?> = flowOf(null)
        override fun observeClassMembers(classId: String, userId: String, role: UserRole): Flow<List<ClassMember>> = flowOf(members)
        override fun observeGroupTasks(classId: String, groupId: String, userId: String, role: UserRole): Flow<List<GroupTask>> = flowOf(emptyList())
        override suspend fun createClass(teacher: User, name: String, description: String, gradeLevel: String, fase: String, academicYear: String) = Result.success(classRoom)
        override suspend fun updateClassDetails(classId: String, teacherId: String, name: String, description: String) = Result.success(Unit)
        override suspend fun setClassActive(classId: String, teacherId: String, isActive: Boolean) = Result.success(Unit)
        override suspend fun regenerateClassCode(classId: String, teacherId: String) = Result.success("PRJ10A")
        override suspend fun joinClassByCode(student: User, rawCode: String) = Result.success(classRoom)
        override suspend fun removeStudentFromClass(classId: String, teacherId: String, studentUid: String) = Result.success(Unit)
        override suspend fun createStudyGroup(classId: String, teacherId: String, name: String, topicFocus: String, members: List<ClassMember>, leaderId: String): Result<StudyGroup> = Result.failure(UnsupportedOperationException())
        override suspend fun updateStudyGroupLeaderAndMembers(classId: String, groupId: String, teacherId: String, name: String, topicFocus: String, members: List<ClassMember>, leaderId: String) = Result.success(Unit)
        override suspend fun moveMemberBetweenGroups(classId: String, teacherId: String, fromGroupId: String, toGroupId: String, member: ClassMember) = Result.success(Unit)
        override suspend fun createGroupTask(classId: String, groupId: String, teacherId: String, title: String, description: String, assignedMemberId: String, assignedMemberName: String, memberIds: List<String>): Result<GroupTask> = Result.failure(UnsupportedOperationException())
        override suspend fun updateGroupTaskStatus(classId: String, groupId: String, taskId: String, newStatus: GroupTaskStatus) = Result.success(Unit)
        override suspend fun deleteGroupTask(classId: String, groupId: String, taskId: String, teacherId: String) = Result.success(Unit)
    }

    private class FakePblRepository : PblRepository {
        override fun observeClassConfig(classId: String): Flow<PblClassConfig?> = flowOf(null)
        override fun observeStudentProgress(studentId: String, moduleId: String): Flow<PBLProgress?> = flowOf(null)
        override fun observeTeacherClassProgress(teacherId: String, classId: String): Flow<List<PBLProgress>> = flowOf(emptyList())
        override fun observeSubmissions(userId: String, role: UserRole, moduleId: String): Flow<List<ActivitySubmission>> = flowOf(emptyList())
        override suspend fun saveClassConfig(config: PblClassConfig): Result<Unit> = Result.success(Unit)
        override suspend fun savePhaseProgress(progress: PBLProgress): Result<Unit> = Result.success(Unit)
        override suspend fun submitActivity(submission: ActivitySubmission): Result<Unit> = Result.success(Unit)
        override suspend fun saveStudentPhaseWork(progress: PBLProgress, submission: ActivitySubmission, reflection: StudentReflection?): Result<Unit> = Result.success(Unit)
        override suspend fun reviewSubmissionAndPhase(submission: ActivitySubmission, newSubmissionStatus: SubmissionStatus, newPhaseStatus: PBLPhaseStatus, teacherFeedback: String, prerequisiteMode: PblPrerequisiteMode): Result<Unit> = Result.success(Unit)
        override suspend fun reviewPhaseDirectly(progress: PBLProgress, phaseType: PBLPhaseType, newPhaseStatus: PBLPhaseStatus, teacherComment: String, prerequisiteMode: PblPrerequisiteMode): Result<Unit> = Result.success(Unit)
    }

    private class FakeStorageRepository : StorageRepository {
        override suspend fun getLicensedPdfUrl(storagePath: String): Result<String> = Result.success("https://example.com/$storagePath")
        override suspend fun downloadLicensedPdfToCache(storagePath: String, destinationFile: File, onProgress: (Int) -> Unit): Result<File> = Result.failure(IllegalStateException("unused"))
        override suspend fun uploadPblEvidence(storagePath: String, data: ByteArray, contentType: String): Result<String> = Result.success(storagePath)
    }
}
