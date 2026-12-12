package com.example

import com.example.data.demo.DemoParijotoData
import com.example.data.demo.OriginalModuleContentCatalog
import com.example.data.repository.FirebaseModuleRepository
import com.example.domain.model.ClassMember
import com.example.domain.model.ClassRoom
import com.example.domain.model.GroupTask
import com.example.domain.model.GroupTaskStatus
import com.example.domain.model.Module
import com.example.domain.model.ModuleChapterType
import com.example.domain.model.ModuleContent
import com.example.domain.model.ModuleReadingProgress
import com.example.domain.model.PdfAccessDecision
import com.example.domain.model.SourceAttribution
import com.example.domain.model.StudyGroup
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.domain.repository.ModuleRepository
import com.example.domain.repository.SchoolClassRepository
import com.example.domain.repository.StorageRepository
import com.example.ui.common.UiState
import com.example.ui.module.ModuleViewModel
import com.example.ui.module.PdfViewerUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class ModuleDigitalUnitTest {

    private val testDispatcher = StandardTestDispatcher()

    private val approvedTeacher = User(
        id = "teacher_1",
        email = "guru@sekolah.sch.id",
        displayName = "Ibu Sari, S.Pd.",
        role = UserRole.TEACHER,
        schoolId = "sma_1",
        teacherNumber = "19850101",
        isApproved = true
    )

    private val approvedStudent = User(
        id = "student_1",
        email = "alya@sekolah.sch.id",
        displayName = "Alya Putri",
        role = UserRole.STUDENT,
        schoolId = "sma_1",
        studentNumber = "0081001",
        isApproved = true
    )

    private val unapprovedStudent = approvedStudent.copy(
        id = "student_unapproved",
        isApproved = false
    )

    private val classA = ClassRoom(
        id = "class_x1",
        schoolId = "sma_1",
        name = "X-1 Biologi",
        description = "Kelas Fase E",
        classCode = "PRJ10A",
        teacherId = "teacher_1",
        teacherName = "Ibu Sari, S.Pd.",
        isActive = true,
        studentCount = 1,
        studentUids = listOf("student_1"),
        isDemoData = false
    )

    private val classB = ClassRoom(
        id = "class_x2",
        schoolId = "sma_1",
        name = "X-2 Biologi",
        description = "Kelas Lain",
        classCode = "PRJ10B",
        teacherId = "teacher_1",
        teacherName = "Ibu Sari, S.Pd.",
        isActive = true,
        studentCount = 1,
        studentUids = listOf("student_1"),
        isDemoData = false
    )

    private val licensedModule = Module(
        id = "modul_parijoto_fase_e",
        schoolId = "sma_1",
        title = "E-Modul Parijoto",
        subtitle = "Fase E",
        pdfStoragePath = "modules/modul_parijoto_fase_e/MODUL_WAK_JAMIK_LICENSED.pdf",
        allowedClassIds = listOf("class_x1"),
        attribution = SourceAttribution(
            sourceDocumentTitle = "MODUL WAK JAMIK (4).pdf",
            authorCredit = "Penyusun",
            copyrightNotice = "Berizin resmi",
            hasWrittenPermission = true
        ),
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
    fun `evaluatePdfAccess menolak akun belum disetujui, tanpa izin tertulis, tanpa kelas, atau kelas di luar allowedClassIds`() {
        val unapprovedDecision = FirebaseModuleRepository.evaluatePdfAccess(
            user = unapprovedStudent,
            module = licensedModule,
            userClasses = listOf(classA)
        )
        assertTrue(unapprovedDecision is PdfAccessDecision.Denied)

        val noPermissionDecision = FirebaseModuleRepository.evaluatePdfAccess(
            user = approvedStudent,
            module = licensedModule.copy(
                attribution = licensedModule.attribution.copy(hasWrittenPermission = false)
            ),
            userClasses = listOf(classA)
        )
        assertTrue(noPermissionDecision is PdfAccessDecision.Denied)
        assertTrue((noPermissionDecision as PdfAccessDecision.Denied).requiresWrittenPermission)

        val noClassDecision = FirebaseModuleRepository.evaluatePdfAccess(
            user = approvedStudent,
            module = licensedModule,
            userClasses = emptyList()
        )
        assertTrue(noClassDecision is PdfAccessDecision.Denied)
        assertTrue((noClassDecision as PdfAccessDecision.Denied).requiresClassAccess)

        val wrongClassDecision = FirebaseModuleRepository.evaluatePdfAccess(
            user = approvedStudent,
            module = licensedModule,
            userClasses = listOf(classB),
            selectedClassId = classB.id
        )
        assertTrue(wrongClassDecision is PdfAccessDecision.Denied)

        val allowedDecision = FirebaseModuleRepository.evaluatePdfAccess(
            user = approvedStudent,
            module = licensedModule,
            userClasses = listOf(classA, classB),
            selectedClassId = classA.id
        )
        assertTrue(allowedDecision is PdfAccessDecision.Allowed)
        assertEquals("class_x1", (allowedDecision as PdfAccessDecision.Allowed).classId)
    }

    @Test
    fun `ModuleViewModel tidak mengunduh PDF dari Firebase Storage bila izin akses ditolak`() = runTest {
        val fakeStorage = FakeStorageRepository()
        val fakeModuleRepo = FakeModuleRepository(
            modules = listOf(
                licensedModule.copy(
                    attribution = licensedModule.attribution.copy(hasWrittenPermission = false)
                )
            )
        )
        val fakeClassRepo = FakeModuleClassRepository(listOf(classA))
        val vm = ModuleViewModel(fakeModuleRepo, fakeStorage, fakeClassRepo)

        val job = backgroundScope.launch { vm.uiState.collect {} }
        vm.bindUser(approvedStudent)
        advanceUntilIdle()

        vm.loadLicensedPdf(File(System.getProperty("java.io.tmpdir") ?: "/tmp"))
        advanceUntilIdle()

        assertTrue(vm.pdfViewerState.value is PdfViewerUiState.AccessDenied)
        assertEquals(0, fakeStorage.downloadCalls)
        assertEquals(0, fakeStorage.urlCalls)
        job.cancel()
    }

    @Test
    fun `katalog materi digital orisinal mencakup 13 bagian wajib dan seluruh istilah biologi serta pemisah non-medis`() {
        val chapters = OriginalModuleContentCatalog.chapters
        assertEquals(13, chapters.size)
        assertEquals(ModuleChapterType.entries.toList(), chapters.map { it.type })

        val corpus = buildString {
            chapters.forEach { chapter ->
                append(chapter.title).append(' ')
                append(chapter.subtitle).append(' ')
                chapter.paragraphs.forEach { append(it).append(' ') }
                chapter.highlights.forEach { append(it).append(' ') }
                chapter.separationCallout?.let {
                    append(it.traditionalContextText).append(' ')
                    append(it.scientificEvidenceText).append(' ')
                    append(it.nonMedicalDisclaimer).append(' ')
                }
            }
            OriginalModuleContentCatalog.glossaryTerms.forEach {
                append(it.term).append(' ').append(it.shortDefinition).append(' ').append(it.scientificContext).append(' ')
            }
        }.lowercase()

        val requiredConcepts = listOf(
            "gen", "spesies", "ekosistem", "medinilla speciosa", "muria",
            "mitoni", "mapati", "β-sitosterol", "flavonoid", "saponin", "tanin",
            "bioprospeksi", "paradoks konservasi", "deforestasi", "mikroklimat",
            "fotoinhibisi", "turgor", "plasmolisis", "desikasi",
            "in-situ", "ex-situ", "totipotensi", "kultur jaringan",
            "indikasi geografis", "ornitokori"
        )
        requiredConcepts.forEach { keyword ->
            assertTrue("Harus memuat konsep '$keyword'", corpus.contains(keyword))
        }

        val kp1 = chapters.first { it.type == ModuleChapterType.ACTIVITY_1_ETHNOSCIENCE }
        assertTrue(kp1.separationCallout != null)
        assertTrue(kp1.separationCallout!!.nonMedicalDisclaimer.contains("tidak membuat klaim medis baru", ignoreCase = true))
        assertFalse(DemoParijotoData.demoModuleAttribution.hasWrittenPermission)
    }

    @Test
    fun `progres baca 13 bagian dan penanda halaman PDF tersimpan serta dihitung akurat`() = runTest {
        val fakeStorage = FakeStorageRepository()
        val fakeModuleRepo = FakeModuleRepository(modules = listOf(licensedModule))
        val fakeClassRepo = FakeModuleClassRepository(listOf(classA))
        val vm = ModuleViewModel(fakeModuleRepo, fakeStorage, fakeClassRepo)

        val job = backgroundScope.launch { vm.uiState.collect {} }
        vm.bindUser(approvedTeacher)
        advanceUntilIdle()

        vm.toggleChapterCompleted("bab_01_pendahuluan", true)
        vm.toggleChapterCompleted("bab_10_kp1", true)
        vm.onPdfPageSelected(pageIndex = 5, totalPages = 20)
        advanceUntilIdle()

        val success = vm.uiState.value as UiState.Success
        val progress = success.data.readingProgress
        assertEquals(listOf("bab_01_pendahuluan", "bab_10_kp1"), progress.completedChapterIds)
        assertEquals(5, progress.lastPdfPage)
        assertEquals(20, progress.totalPdfPages)
        assertEquals(15, progress.progressPercent(13))
        job.cancel()
    }

    private class FakeStorageRepository : StorageRepository {
        var urlCalls = 0
        var downloadCalls = 0

        override suspend fun getLicensedPdfUrl(storagePath: String): Result<String> {
            urlCalls++
            return Result.success("https://example.com/$storagePath")
        }

        override suspend fun downloadLicensedPdfToCache(
            storagePath: String,
            destinationFile: File,
            onProgress: (Int) -> Unit
        ): Result<File> {
            downloadCalls++
            return Result.failure(IllegalStateException("Unexpected download in unit test"))
        }

        override suspend fun uploadPblEvidence(
            storagePath: String,
            data: ByteArray,
            contentType: String
        ): Result<String> = Result.success(storagePath)
    }

    private class FakeModuleRepository(
        private val modules: List<Module>
    ) : ModuleRepository {
        private val progressFlow = MutableStateFlow<ModuleReadingProgress?>(null)

        override fun observeModules(userId: String): Flow<List<Module>> = flowOf(modules)
        override fun observeModuleContents(moduleId: String, userId: String): Flow<List<ModuleContent>> =
            flowOf(emptyList())

        override fun observeReadingProgress(userId: String, moduleId: String): Flow<ModuleReadingProgress?> =
            progressFlow

        override suspend fun markChapterCompleted(
            userId: String,
            classId: String,
            moduleId: String,
            chapterId: String,
            completed: Boolean
        ): Result<ModuleReadingProgress> {
            val prev = progressFlow.value ?: ModuleReadingProgress(
                id = "${userId}_$moduleId",
                userId = userId,
                classId = classId,
                moduleId = moduleId
            )
            val next = prev.completedChapterIds.toMutableList().apply {
                if (completed && chapterId !in this) add(chapterId) else if (!completed) removeAll { it == chapterId }
            }.distinct()
            val updated = prev.copy(
                classId = classId,
                completedChapterIds = next,
                lastChapterId = chapterId,
                updatedAtMillis = System.currentTimeMillis()
            )
            progressFlow.value = updated
            return Result.success(updated)
        }

        override suspend fun updateLastChapter(
            userId: String,
            classId: String,
            moduleId: String,
            chapterId: String
        ): Result<Unit> {
            val prev = progressFlow.value ?: ModuleReadingProgress(
                id = "${userId}_$moduleId",
                userId = userId,
                classId = classId,
                moduleId = moduleId
            )
            progressFlow.value = prev.copy(
                classId = classId,
                lastChapterId = chapterId,
                updatedAtMillis = System.currentTimeMillis()
            )
            return Result.success(Unit)
        }

        override suspend fun updateLastPdfPage(
            userId: String,
            classId: String,
            moduleId: String,
            pageIndex: Int,
            totalPages: Int
        ): Result<Unit> {
            val prev = progressFlow.value ?: ModuleReadingProgress(
                id = "${userId}_$moduleId",
                userId = userId,
                classId = classId,
                moduleId = moduleId
            )
            progressFlow.value = prev.copy(
                classId = classId,
                lastPdfPage = pageIndex,
                totalPdfPages = totalPages,
                updatedAtMillis = System.currentTimeMillis()
            )
            return Result.success(Unit)
        }
    }

    private class FakeModuleClassRepository(
        private val rooms: List<ClassRoom>
    ) : SchoolClassRepository {
        override fun observeClasses(userId: String, role: UserRole): Flow<List<ClassRoom>> = flowOf(rooms)
        override fun observeClassById(classId: String): Flow<ClassRoom?> = flowOf(rooms.firstOrNull { it.id == classId })
        override fun observeStudyGroups(classId: String, userId: String, role: UserRole): Flow<List<StudyGroup>> = flowOf(emptyList())
        override fun observeStudyGroupById(classId: String, groupId: String): Flow<StudyGroup?> = flowOf(null)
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
}
