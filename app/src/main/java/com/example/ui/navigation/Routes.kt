package com.example.ui.navigation

import kotlinx.serialization.Serializable

/**
 * Rute Navigation Compose berbasis @Serializable untuk alur autentikasi & pembelajaran E-Modul Parijoto.
 */
sealed interface AppRoute {
    @Serializable data object Loading : AppRoute
    @Serializable data object Login : AppRoute
    @Serializable data object AccessDenied : AppRoute
    @Serializable data object TeacherDashboard : AppRoute
    @Serializable data object StudentDashboard : AppRoute
    @Serializable data object ClassList : AppRoute
    @Serializable data object ModuleHome : AppRoute
    @Serializable data class PdfViewerPlaceholder(val storagePath: String = "") : AppRoute
    @Serializable data class InteractiveMaterialPlaceholder(val unitId: String = "kp_1_etnosains") : AppRoute
    @Serializable data object PblLearningFlow : AppRoute
    @Serializable data object AssessmentHome : AppRoute
    @Serializable data object Profile : AppRoute
}
