package com.example

import com.example.data.demo.DemoParijotoData
import com.example.data.local.InMemoryDraftKeyValueStore
import com.example.data.local.OfflineDraftStore
import com.example.domain.model.ActivitySubmission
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
import com.example.domain.model.GroupTask
import com.example.domain.model.GroupTaskStatus
import com.example.domain.model.Module
import com.example.domain.model.ModuleContent
import com.example.domain.model.ModuleReadingProgress
import com.example.domain.model.PBLPhaseStatus
import com.example.domain.model.PBLPhaseType
import com.example.domain.model.PBLProgress
import com.example.domain.model.PblClassConfig
import com.example.domain.model.PblPrerequisiteMode
import com.example.domain.model.PblStateMachine
import com.example.domain.model.ProjectRevisionEntry
import com.example.domain.model.Question
import com.example.domain.model.QuestionType
import com.example.domain.model.SkillAssessment
import com.example.domain.model.SourceAttribution
import com.example.domain.model.StudentReflection
import com.example.domain.model.StudyGroup
import com.example.domain.model.SubmissionStatus
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.domain.repository.AssessmentRepository
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.AuthSessionState
import com.example.domain.repository.ModuleRepository
import com.example.domain.repository.PblRepository
import com.example.domain.repository.SchoolClassRepository
import com.example.domain.repository.StorageRepository
import com.example.ui.assessment.AssessmentViewModel
import com.example.ui.auth.AuthViewModel
import com.example.ui.classroom.ClassViewModel
import com.example.ui.common.UiState
import com.example.ui.module.ModuleViewModel
import com.example.ui.module.PdfViewerUiState
import com.example.ui.pbl.PblViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class TeacherStudentFlowIntegrationTest {

    private val testDispatcher = StandardTestDispatcher()

    private val teacher = User(
        id = "teacher_int",
        email = "guru@sman1muria.sch.id",
        displayName = "Ibu Sari, S.Pd.",
        role = UserRole.TEACHER,
        schoolId = "sma_muria",
        teacherNumber = "198501012010012001",
        isApproved = true
    )

    private val student = User(
        id = "student_int",
        email = "alya@sman1muria.sch.id",
        displayName = "Alya Putri",
        role = UserRole.STUDENT,
        schoolId = "sma_muria",
        studentNumber = "0081001",
        isApproved = true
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
    fun `integrasi menyeluruh alur guru A1-A16 dan alur murid B1-B14`() = runTest {
        val authRepo = InMemoryAuthRepo(AuthSessionState.Authenticated(teacher))
        val classRepo = InMemoryClassRepo()
        val moduleRepo = InMemoryModuleRepo()
        val pblRepo = InMemoryPblRepo()
        val assessRepo = InMemoryAssessmentRepo()
        val storageRepo = InMemoryStorageRepo()

        // A.1 & B.1: Verifikasi sesi AuthViewModel untuk Guru & Murid
        val authVm = AuthViewModel(authRepo)
        val teacherSession = authVm.sessionState.first { it !is AuthSessionState.Loading }
        assertTrue(teacherSession is AuthSessionState.Authenticated)
        assertEquals(UserRole.TEACHER, (teacherSession as AuthSessionState.Authenticated).user.role)

        // A.2 - A.4: Guru membuat kelas dan kode kelas
        val teacherClassVm = ClassViewModel(classRepo)
        teacherClassVm.bindUser(teacher)
        var createdClass: ClassRoom? = null
        teacherClassVm.createClass(
            user = teacher,
            name = "X-1 Biologi Parijoto",
            description = "PBL Etnosains Muria",
            gradeLevel = "Kelas X",
            fase = "Fase E",
            academicYear = "2026/2027"
        ) { createdClass = it }
        advanceUntilIdle()
        assertNotNull(createdClass)
        val liveClass = createdClass!!
        moduleRepo.seedModuleForClass(liveClass.id)

        // B.2: Murid bergabung dengan kode kelas
        val studentClassVm = ClassViewModel(classRepo)
        studentClassVm.bindUser(student)
        var joinedClass: ClassRoom? = null
        studentClassVm.joinClassByCode(student, liveClass.classCode) { joinedClass = it }
        advanceUntilIdle()
        assertEquals(liveClass.id, joinedClass?.id)

        // A.5 - A.6 & B.3: Guru memeriksa daftar murid, membentuk kelompok & tugas -> Murid melihat kelompok
        val members = classRepo.observeClassMembers(liveClass.id, teacher.id, UserRole.TEACHER).first()
        assertEquals(listOf(student.id), members.map { it.userId })
        teacherClassVm.createStudyGroup(
            user = teacher,
            classId = liveClass.id,
            name = "Kelompok Muria 1",
            topicFocus = "Fotoinhibisi & Mitoni",
            members = members,
            leaderId = student.id
        )
        advanceUntilIdle()
        val studentGroups = classRepo.observeStudyGroups(liveClass.id, student.id, UserRole.STUDENT).first()
        assertEquals("Kelompok Muria 1", studentGroups.first().name)
        assertEquals(student.id, studentGroups.first().leaderId)

        // A.7 & B.4 - B.5: Materi digital (13 bagian) dan PDF (tanpa izin tertulis diblokir; tidak mengunduh)
        val studentModuleVm = ModuleViewModel(moduleRepo, storageRepo, classRepo)
        val modJob = backgroundScope.launch { studentModuleVm.uiState.collect {} }
        studentModuleVm.bindUser(student)
        advanceUntilIdle()

        val modData = (studentModuleVm.uiState.value as UiState.Success).data
        assertEquals(13, modData.chapters.size)
        studentModuleVm.toggleChapterCompleted(modData.chapters.first().id, true)
        studentModuleVm.loadLicensedPdf(File(System.getProperty("java.io.tmpdir") ?: "/tmp"))
        advanceUntilIdle()
        assertTrue(studentModuleVm.pdfViewerState.value is PdfViewerUiState.AccessDenied)
        assertEquals(0, storageRepo.downloadCalls)

        // A.8 & B.6 - B.7: Guru mengaktifkan mode 5 fase PBL; Murid mengisi E-LKM Fase 1-5 & Dual CER; Guru menilai
        val teacherPblVm = PblViewModel(pblRepo, classRepo, storageRepo, OfflineDraftStore(InMemoryDraftKeyValueStore()))
        val studentPblVm = PblViewModel(pblRepo, classRepo, storageRepo, OfflineDraftStore(InMemoryDraftKeyValueStore()))
        val tPblJob = backgroundScope.launch { teacherPblVm.uiState.collect {} }
        val sPblJob = backgroundScope.launch { studentPblVm.uiState.collect {} }
        teacherPblVm.bindUser(teacher)
        studentPblVm.bindUser(student)
        advanceUntilIdle()

        val tPblData = (teacherPblVm.uiState.value as UiState.Success).data
        teacherPblVm.updatePrerequisiteMode(
            user = teacher,
            selectedClass = liveClass,
            currentConfig = tPblData.classConfig,
            newMode = PblPrerequisiteMode.REQUIRE_SUBMISSION
        )
        advanceUntilIdle()

        var sPblData = (studentPblVm.uiState.value as UiState.Success).data
        // Fase 1
        studentPblVm.saveStudentPhaseWork(
            user = student,
            selectedClass = sPblData.selectedClass,
            activeGroup = sPblData.activeStudentGroup,
            currentProgress = sPblData.progress,
            prerequisiteMode = sPblData.classConfig.prerequisiteMode,
            phaseType = PBLPhaseType.ORIENTATION,
            activityId = "act_1_1",
            title = "Orientasi Masalah",
            summary = "Tradisi mitoni vs fotoinhibisi",
            structuredResponses = mapOf("problemIdentification" to "Degradasi Muria"),
            submit = true
        )
        advanceUntilIdle()
        sPblData = (studentPblVm.uiState.value as UiState.Success).data
        // Fase 2
        studentPblVm.saveStudentPhaseWork(
            user = student,
            selectedClass = sPblData.selectedClass,
            activeGroup = sPblData.activeStudentGroup,
            currentProgress = sPblData.progress,
            prerequisiteMode = sPblData.classConfig.prerequisiteMode,
            phaseType = PBLPhaseType.ORGANIZATION,
            activityId = "act_2_1",
            title = "Rencana Belajar",
            summary = "Pembagian tugas",
            structuredResponses = mapOf("workPlan" to "Analisis tabel E-LKM"),
            submit = true
        )
        advanceUntilIdle()
        sPblData = (studentPblVm.uiState.value as UiState.Success).data
        // Fase 3
        studentPblVm.saveStudentPhaseWork(
            user = student,
            selectedClass = sPblData.selectedClass,
            activeGroup = sPblData.activeStudentGroup,
            currentProgress = sPblData.progress,
            prerequisiteMode = sPblData.classConfig.prerequisiteMode,
            phaseType = PBLPhaseType.INVESTIGATION,
            activityId = "act_3_1",
            title = "Penyelidikan Data",
            summary = "Kanopi 479->180 ha memicu fotoinhibisi & desikasi",
            dataset = sPblData.activeDataset,
            structuredResponses = mapOf("causalPhysiologyAnalysis" to "Turgor menurun memicu plasmolisis"),
            submit = true
        )
        advanceUntilIdle()
        sPblData = (studentPblVm.uiState.value as UiState.Success).data
        // Fase 4: Dual CER
        studentPblVm.savePhase4DualCer(
            user = student,
            selectedClass = sPblData.selectedClass,
            activeGroup = sPblData.activeStudentGroup,
            currentProgress = sPblData.progress,
            prerequisiteMode = sPblData.classConfig.prerequisiteMode,
            cer1Claim = "Tradisi mitoni bersifat budaya dan fitokimia diuji ilmiah",
            cer1Evidence = "Flavonoid, saponin, tanin, beta-sitosterol",
            cer1Reasoning = "Tidak membuat klaim medis baru tanpa uji klinis",
            cer1EvidencePath = null,
            cer2Claim = "In-situ dan kultur jaringan menjaga Parijoto",
            cer2Evidence = "Kanopi 479->180 ha & kepadatan 125->15/ha",
            cer2Reasoning = "Mencegah fotoinhibisi & menjaga ornitokori",
            cer2EvidencePath = null,
            presentationLink = "https://example.com/poster",
            collaborationNotes = "Selesai kelompok",
            submit = true
        )
        advanceUntilIdle()
        sPblData = (studentPblVm.uiState.value as UiState.Success).data
        // Fase 5 + Refleksi
        studentPblVm.saveStudentPhaseWork(
            user = student,
            selectedClass = sPblData.selectedClass,
            activeGroup = sPblData.activeStudentGroup,
            currentProgress = sPblData.progress,
            prerequisiteMode = sPblData.classConfig.prerequisiteMode,
            phaseType = PBLPhaseType.EVALUATION,
            activityId = "act_5_1",
            title = "Sintesis Akhir",
            summary = "Pelestarian ekosistem Muria",
            structuredResponses = mapOf("synthesisSummary" to "Etnosains dan konservasi sejalan"),
            submit = true,
            reflectionData = Triple("Sintesis", "Pemahaman baru", "Komitmen konservasi")
        )
        advanceUntilIdle()

        // A.9: Guru memeriksa & menyetujui CER 1
        val cer1 = pblRepo.submissionsFlow.value.first { it.activityId == "act_4_cer_etnosains" }
        teacherPblVm.reviewStudentSubmission(
            user = teacher,
            submission = cer1,
            approve = true,
            feedback = "Argumen CER solid dan berbasis data.",
            prerequisiteMode = PblPrerequisiteMode.REQUIRE_SUBMISSION
        )
        advanceUntilIdle()
        assertEquals(SubmissionStatus.GRADED, pblRepo.submissionsFlow.value.first { it.id == cer1.id }.status)

        // A.10 - A.15 & B.8 - B.14: Asesmen Pengetahuan (4 paket), Keterampilan, Sikap, Kampanye Digital, Refleksi, Bobot & Ekspor
        val teacherAssessVm = AssessmentViewModel(assessRepo, classRepo, pblRepo, storageRepo, OfflineDraftStore(InMemoryDraftKeyValueStore()))
        val studentAssessVm = AssessmentViewModel(assessRepo, classRepo, pblRepo, storageRepo, OfflineDraftStore(InMemoryDraftKeyValueStore()))
        val tAssJob = backgroundScope.launch { teacherAssessVm.uiState.collect {} }
        val sAssJob = backgroundScope.launch { studentAssessVm.uiState.collect {} }

        teacherAssessVm.bindUser(teacher)
        studentAssessVm.bindUser(student)
        advanceUntilIdle()

        // A.10: Siapkan 4 paket asesmen & buka jadwal seluruh paket
        teacherAssessVm.seedOriginalAssessmentsForClass()
        advanceUntilIdle()
        val seededPackages = (teacherAssessVm.uiState.value as UiState.Success).data.assessments
        assertEquals(4, seededPackages.size)

        seededPackages.forEach { pkg ->
            teacherAssessVm.selectAssessment(pkg.id)
            advanceUntilIdle()
            teacherAssessVm.saveScheduleAndPolicy(
                published = true,
                openAtMillis = null,
                closeAtMillis = null,
                durationMinutes = 30,
                timerEnabled = false,
                allowRevision = false
            )
            advanceUntilIdle()
        }

        // B.8 - B.10 & A.11: Murid mengerjakan Pre-Test, Latihan 1, Latihan 2, dan Post-Test; Guru menilai & memublikasikan
        for (pkg in seededPackages) {
            studentAssessVm.selectAssessment(pkg.id)
            teacherAssessVm.selectAssessment(pkg.id)
            advanceUntilIdle()

            val studentData = (studentAssessVm.uiState.value as UiState.Success).data
            assertNull("Kunci jawaban dilarang bocor ke murid", studentData.teacherAnswerKey)
            val teacherKeys = (teacherAssessVm.uiState.value as UiState.Success).data.teacherAnswerKey!!

            studentData.questions.forEach { q ->
                val answer = if (q.type == QuestionType.MULTIPLE_CHOICE) {
                    teacherKeys.mcKeys.getValue(q.id)
                } else {
                    "Penurunan tutupan kanopi memicu fotoinhibisi, cekaman defisit air, dan menurunkan turgor sel."
                }
                studentAssessVm.updateStudentAnswer(q.id, answer)
            }
            studentAssessVm.submitFinalAttempt()
            advanceUntilIdle()

            val attempt = (teacherAssessVm.uiState.value as UiState.Success).data.selectedAttemptForReview!!
            val essayScores = studentData.questions
                .filter { it.type == QuestionType.ESSAY }
                .associate { it.id to 4 }
            teacherAssessVm.gradeAndPublishAttempt(
                attempt = attempt,
                essayRubricScores = essayScores,
                essayFeedbacks = essayScores.keys.associateWith { "Tepat" },
                overallFeedback = "Nilai resmi diterbitkan",
                publishScore = true
            )
            advanceUntilIdle()
        }

        // B.12 & A.14: Murid unggah media & kirim kampanye digital -> guru minta revisi -> murid revisi -> guru nilai & publish
        studentAssessVm.uploadCampaignMedia(byteArrayOf(1, 2, 3, 4), "png", "image/png")
        advanceUntilIdle()
        studentAssessVm.saveOrSubmitDigitalProject(
            title = "Selamatkan Parijoto Muria",
            problemStatement = "Deforestasi lereng Muria",
            claimText = "Naungan kanopi menjaga turgor",
            evidenceText = "Kanopi 479->180 ha",
            reasoningText = "Mencegah fotoinhibisi",
            callToAction = "Dukung konservasi in-situ",
            captionText = "#LestariParijoto",
            mediaType = "Poster Digital",
            storagePath = null,
            externalLink = "https://example.com/kampanye",
            referenceSources = "E-Modul Parijoto",
            submit = true
        )
        advanceUntilIdle()

        var projectForTeacher = (teacherAssessVm.uiState.value as UiState.Success).data.digitalProjects.first()
        teacherAssessVm.reviewDigitalProject(
            project = projectForTeacher,
            requestRevision = true,
            score = null,
            publishScore = false,
            feedback = "Tambahkan sumber Indikasi Geografis."
        )
        advanceUntilIdle()
        studentAssessVm.saveOrSubmitDigitalProject(
            title = "Selamatkan Parijoto Muria (Revisi)",
            problemStatement = "Deforestasi lereng Muria",
            claimText = "Naungan kanopi menjaga turgor",
            evidenceText = "Kanopi 479->180 ha",
            reasoningText = "Mencegah fotoinhibisi & menjaga Indikasi Geografis Colo",
            callToAction = "Dukung konservasi in-situ & ex-situ",
            captionText = "#LestariParijoto",
            mediaType = "Poster Digital",
            storagePath = null,
            externalLink = "https://example.com/kampanye-v2",
            referenceSources = "E-Modul Parijoto & IG Colo",
            submit = true
        )
        advanceUntilIdle()
        projectForTeacher = (teacherAssessVm.uiState.value as UiState.Success).data.digitalProjects.first()
        teacherAssessVm.reviewDigitalProject(
            project = projectForTeacher,
            requestRevision = false,
            score = 94,
            publishScore = true,
            feedback = "Kampanye sangat kuat."
        )
        advanceUntilIdle()

        // B.13: Refleksi individu
        studentAssessVm.submitIndividualReflection(
            synthesisSummary = "Sintesis etnosains dan biologi konservasi",
            newUnderstanding = "Kanopi menjaga kelembapan dan turgor",
            actionCommitment = "Mengedukasi konservasi Parijoto"
        )
        advanceUntilIdle()

        // A.12 & A.13: Keterampilan (3 aspek 1-4) + Sikap (kolaborasi & akhlak terhadap alam; draf tersembunyi -> publish terlihat)
        teacherAssessVm.saveSkillAssessment(
            studentId = student.id,
            studentName = student.displayName,
            inquiryScore = 4,
            inquiryNote = "Analisis valid",
            conservationSolutionScore = 4,
            conservationSolutionNote = "Solusi aplikatif",
            synthesisConclusionScore = 3,
            synthesisConclusionNote = "Sintesis baik",
            overallFeedback = "Sangat terampil",
            publish = true
        )
        teacherAssessVm.saveAttitudeObservation(
            studentId = student.id,
            studentName = student.displayName,
            collaborationScore = 4,
            collaborationNote = "Aktif berkolaborasi",
            natureEthicsFaithScore = 4,
            natureEthicsFaithNote = "Peduli kelestarian alam ciptaan Tuhan",
            observationNote = "Draf dulu",
            publish = false
        )
        advanceUntilIdle()
        assertNull(
            "Observasi sikap draf dilarang terlihat murid",
            (studentAssessVm.uiState.value as UiState.Success).data.studentRecapRow?.attitudeObservation
        )

        teacherAssessVm.saveAttitudeObservation(
            studentId = student.id,
            studentName = student.displayName,
            collaborationScore = 4,
            collaborationNote = "Aktif berkolaborasi",
            natureEthicsFaithScore = 4,
            natureEthicsFaithNote = "Peduli kelestarian alam ciptaan Tuhan",
            observationNote = "Sudah dipublikasikan",
            publish = true
        )
        advanceUntilIdle()

        // A.15 & B.14: Tetapkan bobot 100%, simpan rekap, cek nilai tampil ke murid
        teacherAssessVm.saveGradeWeightConfig(30, 25, 25, 20)
        advanceUntilIdle()
        val recapRow = (teacherAssessVm.uiState.value as UiState.Success).data.classRecapRows.first()
        teacherAssessVm.saveStudentRecapNote(recapRow, "Capaian lengkap dan konsisten")
        advanceUntilIdle()

        val finalStudentRecap = (studentAssessVm.uiState.value as UiState.Success).data.studentRecapRow!!
        assertEquals(100, finalStudentRecap.preTestScore)
        assertEquals(100, finalStudentRecap.postTestScore)
        assertNotNull(finalStudentRecap.attitudeObservation)
        assertEquals(94, finalStudentRecap.digitalProject?.score)
        assertNotNull(finalStudentRecap.finalNumericGrade)

        // A.16: Ekspor laporan CSV & catat log audit
        val report = teacherAssessVm.buildClassCsvReport()
        assertNotNull(report)
        assertTrue(report!!.second.contains(student.displayName))
        teacherAssessVm.logReportExported(report.first)
        advanceUntilIdle()
        assertTrue(assessRepo.classLogs.any { it.contains("REPORT_EXPORTED") })

        modJob.cancel()
        tPblJob.cancel()
        sPblJob.cancel()
        tAssJob.cancel()
        sAssJob.cancel()
    }

    private class InMemoryAuthRepo(initial: AuthSessionState) : AuthRepository {
        private val flow = MutableStateFlow(initial)
        override val sessionState: Flow<AuthSessionState> = flow
        override suspend fun signInWithGoogleIdToken(idToken: String) = Result.success(flow.value)
        override suspend fun refreshApprovalStatus() = Result.success(flow.value)
        override suspend fun signOut() {
            flow.value = AuthSessionState.Unauthenticated
        }
    }

    private class InMemoryClassRepo : SchoolClassRepository {
        val classes = MutableStateFlow<List<ClassRoom>>(emptyList())
        val members = MutableStateFlow<List<ClassMember>>(emptyList())
        val groups = MutableStateFlow<List<StudyGroup>>(emptyList())
        val tasks = MutableStateFlow<List<GroupTask>>(emptyList())
        private var seq = 0

        override fun observeClasses(userId: String, role: UserRole): Flow<List<ClassRoom>> =
            classes.map { list -> list.filter { if (role == UserRole.TEACHER) it.teacherId == userId else userId in it.studentUids } }
        override fun observeClassById(classId: String): Flow<ClassRoom?> =
            classes.map { list -> list.firstOrNull { it.id == classId } }
        override fun observeStudyGroups(classId: String, userId: String, role: UserRole): Flow<List<StudyGroup>> =
            groups.map { list -> list.filter { it.classId == classId && (if (role == UserRole.TEACHER) it.teacherId == userId else userId in it.memberIds) } }
        override fun observeStudyGroupById(classId: String, groupId: String): Flow<StudyGroup?> =
            groups.map { list -> list.firstOrNull { it.classId == classId && it.id == groupId } }
        override fun observeClassMembers(classId: String, userId: String, role: UserRole): Flow<List<ClassMember>> =
            members.map { list -> list.filter { it.classId == classId && (if (role == UserRole.TEACHER) it.teacherId == userId else it.userId == userId) } }
        override fun observeGroupTasks(classId: String, groupId: String, userId: String, role: UserRole): Flow<List<GroupTask>> =
            tasks.map { list -> list.filter { it.classId == classId && it.groupId == groupId } }

        override suspend fun createClass(teacher: User, name: String, description: String, gradeLevel: String, fase: String, academicYear: String): Result<ClassRoom> {
            seq += 1
            val room = ClassRoom(
                id = "cls_$seq",
                schoolId = teacher.schoolId,
                name = name,
                description = description,
                classCode = "PRJ10$seq",
                gradeLevel = gradeLevel,
                fase = fase,
                teacherId = teacher.id,
                teacherName = teacher.displayName,
                academicYear = academicYear,
                isActive = true
            )
            classes.value = classes.value + room
            return Result.success(room)
        }

        override suspend fun updateClassDetails(classId: String, teacherId: String, name: String, description: String) = Result.success(Unit)
        override suspend fun setClassActive(classId: String, teacherId: String, isActive: Boolean) = Result.success(Unit)
        override suspend fun regenerateClassCode(classId: String, teacherId: String) = Result.success("NEW101")

        override suspend fun joinClassByCode(student: User, rawCode: String): Result<ClassRoom> {
            val target = classes.value.firstOrNull { it.classCode.equals(rawCode.trim(), ignoreCase = true) }
                ?: return Result.failure(IllegalArgumentException("Kode tidak ditemukan"))
            val updated = target.copy(
                studentUids = (target.studentUids + student.id).distinct(),
                studentCount = (target.studentUids + student.id).distinct().size
            )
            classes.value = classes.value.map { if (it.id == target.id) updated else it }
            members.value = members.value + ClassMember(
                id = student.id,
                classId = target.id,
                userId = student.id,
                teacherId = target.teacherId,
                displayName = student.displayName,
                email = student.email,
                studentNumber = student.studentNumber,
                role = UserRole.STUDENT
            )
            return Result.success(updated)
        }

        override suspend fun removeStudentFromClass(classId: String, teacherId: String, studentUid: String) = Result.success(Unit)

        override suspend fun createStudyGroup(classId: String, teacherId: String, name: String, topicFocus: String, members: List<ClassMember>, leaderId: String): Result<StudyGroup> {
            seq += 1
            val g = StudyGroup(
                id = "grp_$seq",
                classId = classId,
                teacherId = teacherId,
                name = name,
                topicFocus = topicFocus,
                memberIds = members.map { it.userId },
                memberNames = members.map { it.displayName },
                leaderId = leaderId,
                leaderName = members.firstOrNull { it.userId == leaderId }?.displayName.orEmpty()
            )
            groups.value = groups.value + g
            return Result.success(g)
        }

        override suspend fun updateStudyGroupLeaderAndMembers(classId: String, groupId: String, teacherId: String, name: String, topicFocus: String, members: List<ClassMember>, leaderId: String) = Result.success(Unit)
        override suspend fun moveMemberBetweenGroups(classId: String, teacherId: String, fromGroupId: String, toGroupId: String, member: ClassMember) = Result.success(Unit)
        override suspend fun createGroupTask(classId: String, groupId: String, teacherId: String, title: String, description: String, assignedMemberId: String, assignedMemberName: String, memberIds: List<String>) = Result.failure<GroupTask>(UnsupportedOperationException())
        override suspend fun updateGroupTaskStatus(classId: String, groupId: String, taskId: String, newStatus: GroupTaskStatus) = Result.success(Unit)
        override suspend fun deleteGroupTask(classId: String, groupId: String, taskId: String, teacherId: String) = Result.success(Unit)
    }

    private class InMemoryModuleRepo : ModuleRepository {
        private val modules = MutableStateFlow<List<Module>>(emptyList())
        private val progress = MutableStateFlow<ModuleReadingProgress?>(null)

        fun seedModuleForClass(classId: String) {
            modules.value = listOf(
                DemoParijotoData.demoModule.copy(
                    allowedClassIds = listOf(classId),
                    attribution = SourceAttribution(
                        sourceDocumentTitle = "MODUL WAK JAMIK",
                        authorCredit = "Penyusun",
                        copyrightNotice = "Hak Cipta",
                        hasWrittenPermission = false
                    ),
                    isDemoData = false
                )
            )
        }

        override fun observeModules(userId: String): Flow<List<Module>> = modules
        override fun observeModuleContents(moduleId: String, userId: String): Flow<List<ModuleContent>> = flowOf(emptyList())
        override fun observeReadingProgress(userId: String, moduleId: String): Flow<ModuleReadingProgress?> = progress

        override suspend fun markChapterCompleted(userId: String, classId: String, moduleId: String, chapterId: String, completed: Boolean): Result<ModuleReadingProgress> {
            val prev = progress.value ?: ModuleReadingProgress("${userId}_$moduleId", userId, classId, moduleId)
            val next = prev.copy(completedChapterIds = (prev.completedChapterIds + chapterId).distinct(), updatedAtMillis = System.currentTimeMillis())
            progress.value = next
            return Result.success(next)
        }

        override suspend fun updateLastChapter(userId: String, classId: String, moduleId: String, chapterId: String) = Result.success(Unit)
        override suspend fun updateLastPdfPage(userId: String, classId: String, moduleId: String, pageIndex: Int, totalPages: Int) = Result.success(Unit)
    }

    private class InMemoryPblRepo : PblRepository {
        val configFlow = MutableStateFlow<PblClassConfig?>(null)
        val progressFlow = MutableStateFlow<Map<String, PBLProgress>>(emptyMap())
        val submissionsFlow = MutableStateFlow<List<ActivitySubmission>>(emptyList())

        override fun observeClassConfig(classId: String): Flow<PblClassConfig?> = configFlow
        override fun observeStudentProgress(studentId: String, moduleId: String): Flow<PBLProgress?> =
            progressFlow.map { it["${studentId}_$moduleId"] }
        override fun observeTeacherClassProgress(teacherId: String, classId: String): Flow<List<PBLProgress>> =
            progressFlow.map { it.values.filter { p -> p.teacherId == teacherId && p.classId == classId } }
        override fun observeSubmissions(userId: String, role: UserRole, moduleId: String): Flow<List<ActivitySubmission>> =
            submissionsFlow.map { list -> list.filter { it.moduleId == moduleId && (if (role == UserRole.TEACHER) it.teacherId == userId else it.studentId == userId) } }

        override suspend fun saveClassConfig(config: PblClassConfig): Result<Unit> {
            configFlow.value = config
            return Result.success(Unit)
        }
        override suspend fun savePhaseProgress(progress: PBLProgress): Result<Unit> {
            progressFlow.value = progressFlow.value + (progress.id to progress)
            return Result.success(Unit)
        }
        override suspend fun submitActivity(submission: ActivitySubmission): Result<Unit> {
            submissionsFlow.value = submissionsFlow.value.filterNot { it.id == submission.id } + submission
            return Result.success(Unit)
        }
        override suspend fun saveStudentPhaseWork(progress: PBLProgress, submission: ActivitySubmission, reflection: StudentReflection?): Result<Unit> {
            savePhaseProgress(progress)
            submitActivity(submission)
            return Result.success(Unit)
        }
        override suspend fun reviewSubmissionAndPhase(submission: ActivitySubmission, newSubmissionStatus: SubmissionStatus, newPhaseStatus: PBLPhaseStatus, teacherFeedback: String, prerequisiteMode: PblPrerequisiteMode): Result<Unit> {
            val updated = submission.copy(status = newSubmissionStatus, teacherFeedback = teacherFeedback)
            submissionsFlow.value = submissionsFlow.value.filterNot { it.id == updated.id } + updated
            return Result.success(Unit)
        }
        override suspend fun reviewPhaseDirectly(progress: PBLProgress, phaseType: PBLPhaseType, newPhaseStatus: PBLPhaseStatus, teacherComment: String, prerequisiteMode: PblPrerequisiteMode) = Result.success(Unit)
    }

    private class InMemoryAssessmentRepo : AssessmentRepository {
        private val assessments = MutableStateFlow<List<Assessment>>(emptyList())
        private val questionsMap = MutableStateFlow<Map<String, List<Question>>>(emptyMap())
        private val keysMap = MutableStateFlow<Map<String, AssessmentAnswerKey>>(emptyMap())
        private val attempts = MutableStateFlow<List<AssessmentAttempt>>(emptyList())
        private val skills = MutableStateFlow<List<SkillAssessment>>(emptyList())
        private val attitudes = MutableStateFlow<List<AttitudeObservation>>(emptyList())
        private val projects = MutableStateFlow<List<DigitalProject>>(emptyList())
        private val reflections = MutableStateFlow<List<StudentReflection>>(emptyList())
        private val weightConfig = MutableStateFlow<GradeWeightConfig?>(null)
        private val grades = MutableStateFlow<List<Grade>>(emptyList())
        val classLogs = mutableListOf<String>()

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
        override fun observeSkillAssessments(userId: String, role: UserRole): Flow<List<SkillAssessment>> = skills
        override fun observeAttitudeObservations(userId: String, role: UserRole): Flow<List<AttitudeObservation>> = attitudes
        override fun observeDigitalProjects(userId: String, role: UserRole): Flow<List<DigitalProject>> = projects
        override fun observeReflections(userId: String, role: UserRole): Flow<List<StudentReflection>> = reflections
        override fun observeGradeWeightConfig(classId: String): Flow<GradeWeightConfig?> = weightConfig
        override fun observeGrades(userId: String, role: UserRole): Flow<List<Grade>> = grades

        override suspend fun saveAssessmentPackage(assessment: Assessment, questions: List<Question>, answerKey: AssessmentAnswerKey): Result<Unit> {
            assessments.value = assessments.value.filterNot { it.id == assessment.id } + assessment
            questionsMap.value = questionsMap.value + (assessment.id to questions)
            keysMap.value = keysMap.value + (assessment.id to answerKey)
            return Result.success(Unit)
        }
        override suspend fun updateAssessmentScheduleAndPolicy(assessment: Assessment): Result<Unit> {
            assessments.value = assessments.value.map { if (it.id == assessment.id) assessment else it }
            return Result.success(Unit)
        }
        override suspend fun upsertQuestionAndKey(assessment: Assessment, question: Question, mcKey: String?, essayModelGuide: String?) = Result.success(Unit)
        override suspend fun deleteQuestion(assessmentId: String, questionId: String) = Result.success(Unit)
        override suspend fun reorderQuestions(assessmentId: String, orderedQuestions: List<Question>) = Result.success(Unit)
        override suspend fun saveAttemptDraft(assessment: Assessment, attempt: AssessmentAttempt, actorName: String): Result<Unit> {
            attempts.value = attempts.value.filterNot { it.id == attempt.id } + attempt
            return Result.success(Unit)
        }
        override suspend fun submitFinalAttempt(assessment: Assessment, attempt: AssessmentAttempt, actorName: String): Result<Unit> {
            val submitted = attempt.copy(status = SubmissionStatus.SUBMITTED, submittedAtMillis = System.currentTimeMillis())
            attempts.value = attempts.value.filterNot { it.id == submitted.id } + submitted
            return Result.success(Unit)
        }
        override suspend fun gradeAttemptWithAnswerKeys(attempt: AssessmentAttempt, assessment: Assessment, questions: List<Question>, essayRubricScores: Map<String, Int>, essayFeedbacks: Map<String, String>, overallFeedback: String, publishScore: Boolean, actorName: String): Result<AssessmentAttempt> {
            val keyDoc = keysMap.value.getValue(assessment.id)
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
                status = SubmissionStatus.GRADED
            )
            attempts.value = attempts.value.filterNot { it.id == graded.id } + graded
            return Result.success(graded)
        }
        override suspend fun reopenAttemptForRevision(attempt: AssessmentAttempt, teacherNote: String, actorName: String) = Result.success(Unit)
        override suspend fun saveSkillAssessment(assessment: SkillAssessment): Result<Unit> {
            skills.value = skills.value.filterNot { it.id == assessment.id } + assessment
            return Result.success(Unit)
        }
        override suspend fun saveAttitudeObservation(observation: AttitudeObservation): Result<Unit> {
            attitudes.value = attitudes.value.filterNot { it.id == observation.id } + observation
            return Result.success(Unit)
        }
        override suspend fun saveOrSubmitDigitalProject(project: DigitalProject, submit: Boolean, actorName: String): Result<Unit> {
            val prev = projects.value.firstOrNull { it.id == project.id }
            val entry = ProjectRevisionEntry((prev?.revisionHistory?.size ?: 0) + 1, UserRole.STUDENT, actorName, if (submit) "Dikirim" else "Draf", project.title, System.currentTimeMillis())
            val next = project.copy(
                status = if (submit) SubmissionStatus.SUBMITTED else SubmissionStatus.DRAFT,
                revisionHistory = (prev?.revisionHistory ?: emptyList()) + entry
            )
            projects.value = projects.value.filterNot { it.id == next.id } + next
            return Result.success(Unit)
        }
        override suspend fun reviewDigitalProject(project: DigitalProject, status: SubmissionStatus, score: Int?, scorePublished: Boolean, feedback: String, actorName: String): Result<Unit> {
            val next = project.copy(status = status, score = score, scorePublished = scorePublished, teacherFeedback = feedback)
            projects.value = projects.value.filterNot { it.id == next.id } + next
            return Result.success(Unit)
        }
        override suspend fun saveGradeWeightConfig(config: GradeWeightConfig): Result<Unit> {
            weightConfig.value = config
            return Result.success(Unit)
        }
        override suspend fun saveOrUpdateGradeRecap(grade: Grade): Result<Unit> {
            grades.value = grades.value.filterNot { it.id == grade.id } + grade
            return Result.success(Unit)
        }
        override suspend fun submitReflection(reflection: StudentReflection): Result<Unit> {
            reflections.value = reflections.value.filterNot { it.id == reflection.id } + reflection
            return Result.success(Unit)
        }
        override suspend fun recordClassAuditLog(classId: String, actorId: String, actorName: String, actorRole: UserRole, action: String, details: String): Result<Unit> {
            classLogs.add("$classId:$action")
            return Result.success(Unit)
        }
    }

    private class InMemoryStorageRepo : StorageRepository {
        var downloadCalls = 0
        override suspend fun getLicensedPdfUrl(storagePath: String): Result<String> = Result.success("https://example.com/$storagePath")
        override suspend fun downloadLicensedPdfToCache(storagePath: String, destinationFile: File, onProgress: (Int) -> Unit): Result<File> {
            downloadCalls++
            return Result.failure(IllegalStateException("Blocked"))
        }
        override suspend fun uploadPblEvidence(storagePath: String, data: ByteArray, contentType: String): Result<String> = Result.success(storagePath)
    }
}
