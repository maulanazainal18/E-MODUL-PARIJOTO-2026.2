package com.example.ui.navigation

import kotlinx.serialization.Serializable

/**
 * Rute Navigation Compose berbasis @Serializable untuk autentikasi, kelas/kelompok, & pembelajaran E-Modul Parijoto.
 */
sealed interface AppRoute {
    @Serializable data object Loading : AppRoute
    @Serializable data object Login : AppRoute
    @Serializable data object AccessDenied : AppRoute
    @Serializable data object TeacherDashboard : AppRoute
    @Serializable data object StudentDashboard : AppRoute
    @Serializable data object ClassList : AppRoute
    @Serializable data object CreateClass : AppRoute
    @Serializable data object JoinClass : AppRoute
    @Serializable data class ClassDetail(val classId: String) : AppRoute
    @Serializable data class StudentRoster(val classId: String) : AppRoute
    @Serializable data class GroupManagement(val classId: String) : AppRoute
    @Serializable data class GroupDetail(val classId: String, val groupId: String) : AppRoute
    @Serializable data class GroupTask(val classId: String, val groupId: String) : AppRoute
    @Serializable data object ModuleHome : AppRoute
    @Serializable data class PdfViewerPlaceholder(val storagePath: String = "") : AppRoute
    @Serializable data class InteractiveMaterialPlaceholder(val unitId: String = "kp_1_etnosains") : AppRoute
    @Serializable data object PblLearningFlow : AppRoute
    @Serializable data object AssessmentHome : AppRoute
    @Serializable data object Profile : AppRoute
    @Serializable data object About : AppRoute
}
