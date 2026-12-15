package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.domain.repository.AuthSessionState
import com.example.ui.assessment.AssessmentHomeScreen
import com.example.ui.auth.AccessDeniedScreen
import com.example.ui.auth.AuthViewModel
import com.example.ui.auth.LoginScreen
import com.example.ui.auth.SplashScreen
import com.example.ui.classroom.ClassDetailScreen
import com.example.ui.classroom.ClassListScreen
import com.example.ui.classroom.CreateClassScreen
import com.example.ui.classroom.GroupDetailScreen
import com.example.ui.classroom.GroupManagementScreen
import com.example.ui.classroom.GroupTaskScreen
import com.example.ui.classroom.JoinClassScreen
import com.example.ui.classroom.StudentRosterScreen
import com.example.ui.common.ErrorState
import com.example.ui.common.SecondaryButton
import com.example.ui.dashboard.StudentDashboardScreen
import com.example.ui.dashboard.TeacherDashboardScreen
import com.example.ui.module.InteractiveMaterialScreen
import com.example.ui.module.ModuleHomeScreen
import com.example.ui.module.PdfViewerScreen
import com.example.ui.pbl.PblLearningFlowScreen
import com.example.ui.profile.AboutScreen
import com.example.ui.profile.ProfileScreen

private data class TopLevelNavItem(
    val route: AppRoute,
    val label: String,
    val icon: ImageVector
)

@Composable
fun ParijotoAppRoot(
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
    val uiFlags by authViewModel.uiFlags.collectAsStateWithLifecycle()
    val context = LocalContext.current

    when (val state = sessionState) {
        is AuthSessionState.Loading -> SplashScreen()
        is AuthSessionState.Unauthenticated -> {
            LoginScreen(
                uiFlags = uiFlags,
                onGoogleSignInClick = { authViewModel.signInWithGoogle(context) },
                onAttemptAutoSignIn = { authViewModel.attemptAutoSignIn(context) },
                onDismissError = { authViewModel.clearError() }
            )
        }
        is AuthSessionState.AccessDenied -> {
            AccessDeniedScreen(
                deniedState = state,
                isRefreshing = uiFlags.isSigningIn,
                onRefreshClick = { authViewModel.refreshApproval() },
                onSignOutClick = { authViewModel.signOut() }
            )
        }
        is AuthSessionState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 520.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ErrorState(
                        message = state.message,
                        onRetry = { authViewModel.refreshApproval() }
                    )
                    Spacer(Modifier.height(10.dp))
                    SecondaryButton(
                        text = "Keluar & Ganti Akun",
                        onClick = { authViewModel.signOut() },
                        testTag = "error_sign_out_button"
                    )
                }
            }
        }
        is AuthSessionState.Authenticated -> {
            val user = state.user
            key(user.id) {
                AuthenticatedAppShell(
                    user = user,
                    onSignOutClick = { authViewModel.signOut() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedAppShell(
    user: User,
    onSignOutClick: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val homeRoute: AppRoute = if (user.role == UserRole.TEACHER) {
        AppRoute.TeacherDashboard
    } else {
        AppRoute.StudentDashboard
    }

    val navItems = listOf(
        TopLevelNavItem(homeRoute, "Beranda", Icons.Default.Dashboard),
        TopLevelNavItem(AppRoute.ModuleHome, "Modul", Icons.AutoMirrored.Filled.MenuBook),
        TopLevelNavItem(AppRoute.PblLearningFlow, "PBL", Icons.Default.Science),
        TopLevelNavItem(AppRoute.AssessmentHome, "Asesmen", Icons.AutoMirrored.Filled.Assignment),
        TopLevelNavItem(AppRoute.ClassList, "Kelas", Icons.Default.Class),
        TopLevelNavItem(AppRoute.Profile, "Profil", Icons.Default.AccountCircle)
    )

    val isDetailScreen = currentDest?.hasRoute<AppRoute.PdfViewerPlaceholder>() == true ||
        currentDest?.hasRoute<AppRoute.InteractiveMaterialPlaceholder>() == true ||
        currentDest?.hasRoute<AppRoute.CreateClass>() == true ||
        currentDest?.hasRoute<AppRoute.JoinClass>() == true ||
        currentDest?.hasRoute<AppRoute.ClassDetail>() == true ||
        currentDest?.hasRoute<AppRoute.StudentRoster>() == true ||
        currentDest?.hasRoute<AppRoute.GroupManagement>() == true ||
        currentDest?.hasRoute<AppRoute.GroupDetail>() == true ||
        currentDest?.hasRoute<AppRoute.GroupTask>() == true ||
        currentDest?.hasRoute<AppRoute.About>() == true

    val topBarTitle = when {
        currentDest?.hasRoute<AppRoute.TeacherDashboard>() == true -> "Dashboard Guru • Parijoto"
        currentDest?.hasRoute<AppRoute.StudentDashboard>() == true -> "Dashboard Murid • Parijoto"
        currentDest?.hasRoute<AppRoute.ClassList>() == true -> "Daftar Kelas Biologi"
        currentDest?.hasRoute<AppRoute.CreateClass>() == true -> "Buat Kelas Baru"
        currentDest?.hasRoute<AppRoute.JoinClass>() == true -> "Gabung Kelas"
        currentDest?.hasRoute<AppRoute.ClassDetail>() == true -> "Detail Kelas"
        currentDest?.hasRoute<AppRoute.StudentRoster>() == true -> "Daftar Murid Kelas"
        currentDest?.hasRoute<AppRoute.GroupManagement>() == true -> "Kelompok Belajar"
        currentDest?.hasRoute<AppRoute.GroupDetail>() == true -> "Detail Kelompok"
        currentDest?.hasRoute<AppRoute.GroupTask>() == true -> "Aktivitas Kelompok"
        currentDest?.hasRoute<AppRoute.ModuleHome>() == true -> "E-Modul Parijoto"
        currentDest?.hasRoute<AppRoute.PdfViewerPlaceholder>() == true -> "PDF Modul Berizin"
        currentDest?.hasRoute<AppRoute.InteractiveMaterialPlaceholder>() == true -> "Materi Interaktif"
        currentDest?.hasRoute<AppRoute.PblLearningFlow>() == true -> "Alur 5 Fase PBL"
        currentDest?.hasRoute<AppRoute.AssessmentHome>() == true -> "Asesmen & Rubrik"
        currentDest?.hasRoute<AppRoute.Profile>() == true -> "Profil Pengguna"
        currentDest?.hasRoute<AppRoute.About>() == true -> "Tentang Aplikasi"
        else -> "E-Modul Parijoto"
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(text = topBarTitle, style = MaterialTheme.typography.titleMedium) },
                    navigationIcon = {
                        if (isDetailScreen) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Kembali"
                                )
                            }
                        }
                    },
                    actions = {
                        if (currentDest?.hasRoute<AppRoute.About>() != true) {
                            IconButton(onClick = { navController.navigate(AppRoute.About) }) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = "Tentang Aplikasi"
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.primary
                    )
                )
            },
            bottomBar = {
                if (!useNavigationRail && !isDetailScreen) {
                    NavigationBar {
                        navItems.forEach { item ->
                            val selected = currentDest?.hasRoute(item.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(imageVector = item.icon, contentDescription = item.label) },
                                label = { Text(text = item.label, maxLines = 1) }
                            )
                        }
                    }
                }
            },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail && !isDetailScreen) {
                    NavigationRail {
                        navItems.forEach { item ->
                            val selected = currentDest?.hasRoute(item.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(imageVector = item.icon, contentDescription = item.label) },
                                label = { Text(text = item.label) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = homeRoute,
                        modifier = Modifier.widthIn(max = 840.dp)
                    ) {
                        composable<AppRoute.TeacherDashboard> {
                            TeacherDashboardScreen(
                                user = user,
                                onOpenClassList = { navController.navigate(AppRoute.ClassList) },
                                onOpenModuleHome = { navController.navigate(AppRoute.ModuleHome) },
                                onOpenPblFlow = { navController.navigate(AppRoute.PblLearningFlow) },
                                onOpenAssessmentHome = { navController.navigate(AppRoute.AssessmentHome) }
                            )
                        }
                        composable<AppRoute.StudentDashboard> {
                            StudentDashboardScreen(
                                user = user,
                                onOpenModuleHome = { navController.navigate(AppRoute.ModuleHome) },
                                onOpenPblFlow = { navController.navigate(AppRoute.PblLearningFlow) },
                                onOpenAssessmentHome = { navController.navigate(AppRoute.AssessmentHome) }
                            )
                        }
                        composable<AppRoute.ClassList> {
                            ClassListScreen(
                                user = user,
                                onCreateClassClick = { navController.navigate(AppRoute.CreateClass) },
                                onJoinClassClick = { navController.navigate(AppRoute.JoinClass) },
                                onOpenClassDetail = { classId ->
                                    navController.navigate(AppRoute.ClassDetail(classId))
                                }
                            )
                        }
                        composable<AppRoute.CreateClass> {
                            CreateClassScreen(
                                user = user,
                                onClassCreated = { classId ->
                                    navController.navigate(AppRoute.ClassDetail(classId)) {
                                        popUpTo(AppRoute.CreateClass) { inclusive = true }
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<AppRoute.JoinClass> {
                            JoinClassScreen(
                                user = user,
                                onJoinedClass = { classId ->
                                    navController.navigate(AppRoute.ClassDetail(classId)) {
                                        popUpTo(AppRoute.JoinClass) { inclusive = true }
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<AppRoute.ClassDetail> { entry ->
                            val route = entry.toRoute<AppRoute.ClassDetail>()
                            ClassDetailScreen(
                                user = user,
                                classId = route.classId,
                                onOpenStudentRoster = { cId ->
                                    navController.navigate(AppRoute.StudentRoster(cId))
                                },
                                onOpenGroupManagement = { cId ->
                                    navController.navigate(AppRoute.GroupManagement(cId))
                                },
                                onOpenGroupDetail = { cId, gId ->
                                    navController.navigate(AppRoute.GroupDetail(cId, gId))
                                }
                            )
                        }
                        composable<AppRoute.StudentRoster> { entry ->
                            val route = entry.toRoute<AppRoute.StudentRoster>()
                            StudentRosterScreen(
                                user = user,
                                classId = route.classId,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<AppRoute.GroupManagement> { entry ->
                            val route = entry.toRoute<AppRoute.GroupManagement>()
                            GroupManagementScreen(
                                user = user,
                                classId = route.classId,
                                onOpenGroupDetail = { cId, gId ->
                                    navController.navigate(AppRoute.GroupDetail(cId, gId))
                                }
                            )
                        }
                        composable<AppRoute.GroupDetail> { entry ->
                            val route = entry.toRoute<AppRoute.GroupDetail>()
                            GroupDetailScreen(
                                user = user,
                                classId = route.classId,
                                groupId = route.groupId,
                                onOpenGroupTasks = { cId, gId ->
                                    navController.navigate(AppRoute.GroupTask(cId, gId))
                                }
                            )
                        }
                        composable<AppRoute.GroupTask> { entry ->
                            val route = entry.toRoute<AppRoute.GroupTask>()
                            GroupTaskScreen(
                                user = user,
                                classId = route.classId,
                                groupId = route.groupId
                            )
                        }
                        composable<AppRoute.ModuleHome> {
                            ModuleHomeScreen(
                                user = user,
                                onOpenPdfViewer = { path ->
                                    navController.navigate(AppRoute.PdfViewerPlaceholder(path))
                                },
                                onOpenInteractiveMaterial = { unitId ->
                                    navController.navigate(AppRoute.InteractiveMaterialPlaceholder(unitId))
                                }
                            )
                        }
                        composable<AppRoute.PdfViewerPlaceholder> { entry ->
                            val route = entry.toRoute<AppRoute.PdfViewerPlaceholder>()
                            PdfViewerScreen(
                                user = user,
                                storagePath = route.storagePath,
                                onOpenInteractiveMaterial = { chapterId ->
                                    navController.navigate(AppRoute.InteractiveMaterialPlaceholder(chapterId))
                                }
                            )
                        }
                        composable<AppRoute.InteractiveMaterialPlaceholder> { entry ->
                            val route = entry.toRoute<AppRoute.InteractiveMaterialPlaceholder>()
                            InteractiveMaterialScreen(
                                user = user,
                                initialUnitId = route.unitId,
                                onContinueToPbl = { navController.navigate(AppRoute.PblLearningFlow) },
                                onContinueToAssessment = { navController.navigate(AppRoute.AssessmentHome) }
                            )
                        }
                        composable<AppRoute.PblLearningFlow> {
                            PblLearningFlowScreen(
                                user = user,
                                onOpenRelatedMaterial = { chapterId ->
                                    navController.navigate(AppRoute.InteractiveMaterialPlaceholder(chapterId))
                                }
                            )
                        }
                        composable<AppRoute.AssessmentHome> {
                            AssessmentHomeScreen(user = user)
                        }
                        composable<AppRoute.Profile> {
                            ProfileScreen(
                                user = user,
                                onSignOutClick = onSignOutClick,
                                onOpenAboutClick = { navController.navigate(AppRoute.About) }
                            )
                        }
                        composable<AppRoute.About> {
                            AboutScreen()
                        }
                    }
                }
            }
        }
    }
}
