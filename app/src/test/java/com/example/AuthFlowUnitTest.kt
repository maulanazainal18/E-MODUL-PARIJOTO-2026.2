package com.example

import com.example.data.remote.UserDto
import com.example.data.repository.FirebaseAuthRepository
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.domain.repository.AccessDeniedReason
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.AuthSessionState
import com.example.domain.repository.UserProfileLookup
import com.example.ui.auth.AuthViewModel
import com.example.ui.navigation.AppRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthFlowUnitTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `login guru berhasil dan diarahkan ke TeacherDashboard`() {
        val teacher = User(
            id = "uid_guru_1",
            email = "guru@sekolah.sch.id",
            displayName = "Ibu Sari, S.Pd.",
            photoUrl = "https://example.com/guru.jpg",
            role = UserRole.TEACHER,
            schoolId = "sma_muria",
            teacherNumber = "198501012010012001",
            isApproved = true
        )

        val state = FirebaseAuthRepository.evaluateUserAccess(
            uid = teacher.uid,
            email = teacher.email,
            displayName = teacher.displayName,
            photoUrl = teacher.photoUrl,
            emailVerified = true,
            lookup = UserProfileLookup.Found(teacher)
        )

        assertTrue(state is AuthSessionState.Authenticated)
        val authenticated = state as AuthSessionState.Authenticated
        assertEquals(UserRole.TEACHER, authenticated.user.role)
        assertEquals("198501012010012001", authenticated.user.teacherNumber)

        val targetRoute = if (authenticated.user.role == UserRole.TEACHER) {
            AppRoute.TeacherDashboard
        } else {
            AppRoute.StudentDashboard
        }
        assertEquals(AppRoute.TeacherDashboard, targetRoute)
    }

    @Test
    fun `login murid berhasil dan diarahkan ke StudentDashboard`() {
        val student = User(
            id = "uid_murid_1",
            email = "murid@sekolah.sch.id",
            displayName = "Alya Putri",
            photoUrl = null,
            role = UserRole.STUDENT,
            schoolId = "sma_muria",
            studentNumber = "0081234567",
            isApproved = true
        )

        val state = FirebaseAuthRepository.evaluateUserAccess(
            uid = student.uid,
            email = student.email,
            displayName = student.displayName,
            photoUrl = student.photoUrl,
            emailVerified = true,
            lookup = UserProfileLookup.Found(student)
        )

        assertTrue(state is AuthSessionState.Authenticated)
        val authenticated = state as AuthSessionState.Authenticated
        assertEquals(UserRole.STUDENT, authenticated.user.role)
        assertEquals("0081234567", authenticated.user.studentNumber)

        val targetRoute = if (authenticated.user.role == UserRole.TEACHER) {
            AppRoute.TeacherDashboard
        } else {
            AppRoute.StudentDashboard
        }
        assertEquals(AppRoute.StudentDashboard, targetRoute)
    }

    @Test
    fun `akun tidak terdaftar ditolak dengan AccessDenied PROFILE_NOT_FOUND`() {
        val state = FirebaseAuthRepository.evaluateUserAccess(
            uid = "uid_baru_99",
            email = "orangluar@gmail.com",
            displayName = "Pengguna Baru",
            photoUrl = null,
            emailVerified = true,
            lookup = UserProfileLookup.NotFound
        )

        assertTrue(state is AuthSessionState.AccessDenied)
        val denied = state as AuthSessionState.AccessDenied
        assertEquals(AccessDeniedReason.PROFILE_NOT_FOUND, denied.reason)
        assertEquals("uid_baru_99", denied.uid)
    }

    @Test
    fun `akun nonaktif isApproved false ditolak dengan AccessDenied NOT_APPROVED`() {
        val inactiveUser = User(
            id = "uid_nonaktif",
            email = "nonaktif@sekolah.sch.id",
            displayName = "Guru Nonaktif",
            role = UserRole.TEACHER,
            schoolId = "sma_muria",
            isApproved = false
        )

        val state = FirebaseAuthRepository.evaluateUserAccess(
            uid = inactiveUser.uid,
            email = inactiveUser.email,
            displayName = inactiveUser.displayName,
            photoUrl = null,
            emailVerified = true,
            lookup = UserProfileLookup.Found(inactiveUser)
        )

        assertTrue(state is AuthSessionState.AccessDenied)
        val denied = state as AuthSessionState.AccessDenied
        assertEquals(AccessDeniedReason.NOT_APPROVED, denied.reason)
    }

    @Test
    fun `role ADMIN ditolak dan update profil tidak bisa mengubah role atau isApproved`() {
        assertNull(UserRole.fromRaw("ADMIN"))
        assertEquals(UserRole.TEACHER, UserRole.fromRaw("TEACHER"))
        assertEquals(UserRole.STUDENT, UserRole.fromRaw("STUDENT"))

        val invalidRoleState = FirebaseAuthRepository.evaluateUserAccess(
            uid = "uid_admin",
            email = "admin@sekolah.sch.id",
            displayName = "Admin",
            photoUrl = null,
            emailVerified = true,
            lookup = UserProfileLookup.InvalidRole("ADMIN")
        )
        assertTrue(invalidRoleState is AuthSessionState.AccessDenied)
        assertEquals(
            AccessDeniedReason.INVALID_ROLE,
            (invalidRoleState as AuthSessionState.AccessDenied).reason
        )

        val updateMap = UserDto.toProfileUpdateMap("Nama Baru", "https://example.com/a.jpg")
        assertFalse(updateMap.containsKey("role"))
        assertFalse(updateMap.containsKey("isApproved"))
        assertFalse(updateMap.containsKey("schoolId"))
        assertFalse(updateMap.containsKey("uid"))
        assertTrue(updateMap.containsKey("displayName"))
    }

    @Test
    fun `sesi login tetap dikenali saat aplikasi dibuka kembali dan logout kembali ke login`() = runTest {
        val existingTeacher = User(
            id = "uid_persisted",
            email = "guru@sekolah.sch.id",
            displayName = "Ibu Sari",
            role = UserRole.TEACHER,
            schoolId = "sma_muria",
            isApproved = true
        )
        val fakeRepo = FakeAuthRepository(
            initialState = AuthSessionState.Authenticated(existingTeacher)
        )

        val viewModel = AuthViewModel(fakeRepo)

        // Sesi tersimpan langsung dikenali sebagai Authenticated setelah berlangganan StateFlow
        val activeState = viewModel.sessionState.first { it !is AuthSessionState.Loading }
        assertTrue(activeState is AuthSessionState.Authenticated)
        assertEquals(
            "uid_persisted",
            (activeState as AuthSessionState.Authenticated).user.uid
        )

        // Logout membersihkan sesi & mengembalikan ke Unauthenticated (LoginScreen)
        viewModel.signOut()
        advanceUntilIdle()

        assertTrue(fakeRepo.signOutCalled)
        assertEquals(AuthSessionState.Unauthenticated, viewModel.sessionState.value)
    }

    private class FakeAuthRepository(
        initialState: AuthSessionState
    ) : AuthRepository {
        private val state = MutableStateFlow(initialState)
        var signOutCalled = false

        override val sessionState: Flow<AuthSessionState> = state

        override suspend fun signInWithGoogleIdToken(idToken: String): Result<AuthSessionState> =
            Result.success(state.value)

        override suspend fun refreshApprovalStatus(): Result<AuthSessionState> =
            Result.success(state.value)

        override suspend fun signOut() {
            signOutCalled = true
            state.value = AuthSessionState.Unauthenticated
        }
    }
}
