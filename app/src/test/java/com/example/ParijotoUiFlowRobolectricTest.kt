package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.demo.DemoParijotoData
import com.example.domain.model.Assessment
import com.example.domain.model.AssessmentAttempt
import com.example.domain.model.AssessmentType
import com.example.domain.model.ClassMember
import com.example.domain.model.ClassRoom
import com.example.domain.model.GroupTask
import com.example.domain.model.GroupTaskStatus
import com.example.domain.model.Module
import com.example.domain.model.ModuleContent
import com.example.domain.model.ModuleReadingProgress
import com.example.domain.model.Question
import com.example.domain.model.QuestionType
import com.example.domain.model.StudyGroup
import com.example.domain.model.SubmissionStatus
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.domain.repository.AccessDeniedReason
import com.example.domain.repository.AuthSessionState
import com.example.domain.repository.ModuleRepository
import com.example.domain.repository.SchoolClassRepository
import com.example.domain.repository.StorageRepository
import com.example.ui.assessment.StudentAssessmentRunnerSection
import com.example.ui.assessment.TeacherRecapAndWeightSection
import com.example.ui.auth.AccessDeniedScreen
import com.example.ui.auth.AuthUiFlags
import com.example.ui.auth.LoginScreen
import com.example.ui.auth.SplashScreen
import com.example.ui.module.ModuleViewModel
import com.example.ui.module.PdfViewerScreen
import com.example.ui.profile.AboutScreen
import com.example.ui.theme.ParijotoTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class ParijotoUiFlowRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `login screen renders Google sign-in button without role selector`() {
        var signInClicked = false
        composeRule.setContent {
            ParijotoTheme {
                LoginScreen(
                    uiFlags = AuthUiFlags(),
                    onGoogleSignInClick = { signInClicked = true },
                    onAttemptAutoSignIn = {},
                    onDismissError = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("login_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("google_sign_in_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertTrue(signInClicked)
        composeRule.onNodeWithText("Pilih Role").assertDoesNotExist()
    }

    @Test
    fun `access denied screen displays reason and refresh or sign-out actions`() {
        var refreshClicked = false
        var signOutClicked = false
        composeRule.setContent {
            ParijotoTheme {
                AccessDeniedScreen(
                    deniedState = AuthSessionState.AccessDenied(
                        uid = "uid_pending",
                        email = "calon@sekolah.sch.id",
                        displayName = "Calon Murid",
                        photoUrl = null,
                        reason = AccessDeniedReason.NOT_APPROVED,
                        message = "Akun belum disetujui sekolah."
                    ),
                    isRefreshing = false,
                    onRefreshClick = { refreshClicked = true },
                    onSignOutClick = { signOutClicked = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("access_denied_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Akun belum disetujui sekolah.").assertIsDisplayed()
        composeRule.onNodeWithTag("retry_access_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("access_denied_sign_out_button").performScrollTo().performClick()
        assertTrue(refreshClicked)
        assertTrue(signOutClicked)
    }

    @Test
    fun `pdf viewer screen blocks rendering and shows AccessDenied card when permission missing`() {
        val fakeStorage = UiTestStorageRepo()
        val vm = ModuleViewModel(
            moduleRepository = UiTestModuleRepo(),
            storageRepository = fakeStorage,
            schoolClassRepository = UiTestClassRepo()
        )
        val student = User(
            id = "stu_ui",
            email = "stu@sma.sch.id",
            displayName = "Alya",
            role = UserRole.STUDENT,
            schoolId = "sma_1",
            isApproved = true
        )

        composeRule.setContent {
            ParijotoTheme {
                PdfViewerScreen(
                    user = student,
                    storagePath = "modules/modul_parijoto/modul.pdf",
                    viewModel = vm
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pdf_access_denied_card").assertIsDisplayed()
        composeRule.onNodeWithTag("pdf_denied_to_interactive_button").assertIsDisplayed()
        assertEquals(0, fakeStorage.downloadCalls)
    }

    @Test
    fun `student assessment runner navigates questions, confirms final submit, and locks after submitted`() {
        val q1 = Question(
            id = "q_1",
            assessmentId = "assess_1",
            teacherId = "teacher_1",
            order = 1,
            type = QuestionType.MULTIPLE_CHOICE,
            prompt = "Apa fungsi naungan bagi Medinilla speciosa?",
            options = listOf("Memicu fotoinhibisi", "Menjaga kelembapan & mencegah fotoinhibisi", "Menghambat fotosintesis", "Mempercepat desikasi", "Mengurangi turgor"),
            topicTag = "Ekofisiologi",
            maxScore = 10
        )
        val q2 = Question(
            id = "q_2",
            assessmentId = "assess_1",
            teacherId = "teacher_1",
            order = 2,
            type = QuestionType.ESSAY,
            prompt = "Jelaskan perbedaan etnosains dan fitokimia Parijoto!",
            topicTag = "Etnosains",
            maxScore = 4
        )
        val assessment = Assessment(
            id = "assess_1",
            moduleId = DemoParijotoData.demoModule.id,
            classId = "class_1",
            teacherId = "teacher_1",
            title = "Pre-Test Parijoto",
            type = AssessmentType.PRE_TEST,
            description = "Pre-Test Parijoto Fase E",
            multipleChoiceCount = 1,
            essayCount = 1,
            durationMinutes = 30,
            published = true,
            isDemoData = false
        )

        var activeIndex by mutableIntStateOf(0)
        var answers by mutableStateOf(mapOf<String, String>())
        var attempt by mutableStateOf<AssessmentAttempt?>(null)

        composeRule.setContent {
            ParijotoTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    StudentAssessmentRunnerSection(
                        assessment = assessment,
                        questions = listOf(q1, q2),
                        attempt = attempt,
                        auditLogs = emptyList(),
                        draftAnswers = answers,
                        activeQuestionIndex = activeIndex,
                        remainingSeconds = null,
                        autoSaveLabel = "Siap",
                        canEdit = attempt == null,
                        isBusy = false,
                        onSelectQuestionIndex = { activeIndex = it },
                        onUpdateAnswer = { qId, value -> answers = answers + (qId to value) },
                        onSaveDraftNow = {},
                        onSubmitFinal = {
                            attempt = AssessmentAttempt(
                                id = "att_1",
                                assessmentId = assessment.id,
                                studentId = "stu_1",
                                studentName = "Alya",
                                teacherId = "teacher_1",
                                classId = "class_1",
                                answers = answers,
                                status = SubmissionStatus.SUBMITTED
                            )
                        }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mc_option_q_1_B").performScrollTo().performClick()
        composeRule.onNodeWithTag("question_nav_2").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(1, activeIndex)

        composeRule.onNodeWithTag("submit_assessment_final_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_submit_assessment_button").performClick()
        composeRule.waitForIdle()

        assertEquals(SubmissionStatus.SUBMITTED, attempt?.status)
        composeRule.onNodeWithTag("submit_assessment_final_button").assertDoesNotExist()
    }

    @Test
    fun `teacher recap section validates 100 percent weights and triggers CSV export button`() {
        var savedWeights: List<Int>? = null
        var exportClicked = false
        composeRule.setContent {
            ParijotoTheme {
                TeacherRecapAndWeightSection(
                    weightConfig = null,
                    recapRows = emptyList(),
                    isBusy = false,
                    onSaveWeightConfig = { k, s, p, a -> savedWeights = listOf(k, s, p, a) },
                    onSaveStudentRecapNote = { _, _ -> },
                    onExportCsvReport = { exportClicked = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("save_weight_config_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("weight_knowledge_input").performTextInput("30")
        composeRule.onNodeWithTag("weight_skill_input").performTextInput("30")
        composeRule.onNodeWithTag("weight_project_input").performTextInput("20")
        composeRule.onNodeWithTag("weight_attitude_input").performTextInput("20")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("save_weight_config_button").assertIsEnabled().performClick()
        assertEquals(listOf(30, 30, 20, 20), savedWeights)

        composeRule.onNodeWithTag("export_class_report_button").assertIsEnabled().performClick()
        assertTrue(exportClicked)
    }

    @Test
    fun `splash screen shows Parijoto identity and app version`() {
        composeRule.setContent {
            ParijotoTheme {
                SplashScreen()
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("loading_screen").assertIsDisplayed()
        composeRule.onNodeWithText("E-Modul Parijoto").assertIsDisplayed()
        composeRule.onNodeWithText("Versi ${BuildConfig.VERSION_NAME}").assertIsDisplayed()
    }

    @Test
    fun `about screen shows Parijoto identity, version, and module attribution`() {
        composeRule.setContent {
            ParijotoTheme {
                AboutScreen()
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("about_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("about_version_badge").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("about_attribution_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("MODUL WAK JAMIK (4).pdf").assertIsDisplayed()
    }

    private class UiTestStorageRepo : StorageRepository {
        var downloadCalls = 0
        override suspend fun getLicensedPdfUrl(storagePath: String): Result<String> = Result.success("https://example.com")
        override suspend fun downloadLicensedPdfToCache(storagePath: String, destinationFile: File, onProgress: (Int) -> Unit): Result<File> {
            downloadCalls++
            return Result.failure(IllegalStateException("blocked"))
        }
        override suspend fun uploadPblEvidence(storagePath: String, data: ByteArray, contentType: String): Result<String> = Result.success(storagePath)
    }

    private class UiTestModuleRepo : ModuleRepository {
        override fun observeModules(userId: String): Flow<List<Module>> = flowOf(emptyList())
        override fun observeModuleContents(moduleId: String, userId: String): Flow<List<ModuleContent>> = flowOf(emptyList())
        override fun observeReadingProgress(userId: String, moduleId: String): Flow<ModuleReadingProgress?> = flowOf(null)
        override suspend fun markChapterCompleted(userId: String, classId: String, moduleId: String, chapterId: String, completed: Boolean) = Result.failure<ModuleReadingProgress>(UnsupportedOperationException())
        override suspend fun updateLastChapter(userId: String, classId: String, moduleId: String, chapterId: String) = Result.success(Unit)
        override suspend fun updateLastPdfPage(userId: String, classId: String, moduleId: String, pageIndex: Int, totalPages: Int) = Result.success(Unit)
    }

    private class UiTestClassRepo : SchoolClassRepository {
        override fun observeClasses(userId: String, role: UserRole): Flow<List<ClassRoom>> = flowOf(emptyList())
        override fun observeClassById(classId: String): Flow<ClassRoom?> = flowOf(null)
        override fun observeStudyGroups(classId: String, userId: String, role: UserRole): Flow<List<StudyGroup>> = flowOf(emptyList())
        override fun observeStudyGroupById(classId: String, groupId: String): Flow<StudyGroup?> = flowOf(null)
        override fun observeClassMembers(classId: String, userId: String, role: UserRole): Flow<List<ClassMember>> = flowOf(emptyList())
        override fun observeGroupTasks(classId: String, groupId: String, userId: String, role: UserRole): Flow<List<GroupTask>> = flowOf(emptyList())
        override suspend fun createClass(teacher: User, name: String, description: String, gradeLevel: String, fase: String, academicYear: String): Result<ClassRoom> = error("unused")
        override suspend fun updateClassDetails(classId: String, teacherId: String, name: String, description: String) = Result.success(Unit)
        override suspend fun setClassActive(classId: String, teacherId: String, isActive: Boolean) = Result.success(Unit)
        override suspend fun regenerateClassCode(classId: String, teacherId: String) = Result.success("")
        override suspend fun joinClassByCode(student: User, rawCode: String): Result<ClassRoom> = error("unused")
        override suspend fun removeStudentFromClass(classId: String, teacherId: String, studentUid: String) = Result.success(Unit)
        override suspend fun createStudyGroup(classId: String, teacherId: String, name: String, topicFocus: String, members: List<ClassMember>, leaderId: String): Result<StudyGroup> = error("unused")
        override suspend fun updateStudyGroupLeaderAndMembers(classId: String, groupId: String, teacherId: String, name: String, topicFocus: String, members: List<ClassMember>, leaderId: String) = Result.success(Unit)
        override suspend fun moveMemberBetweenGroups(classId: String, teacherId: String, fromGroupId: String, toGroupId: String, member: ClassMember) = Result.success(Unit)
        override suspend fun createGroupTask(classId: String, groupId: String, teacherId: String, title: String, description: String, assignedMemberId: String, assignedMemberName: String, memberIds: List<String>): Result<GroupTask> = error("unused")
        override suspend fun updateGroupTaskStatus(classId: String, groupId: String, taskId: String, newStatus: GroupTaskStatus) = Result.success(Unit)
        override suspend fun deleteGroupTask(classId: String, groupId: String, taskId: String, teacherId: String) = Result.success(Unit)
    }
}
