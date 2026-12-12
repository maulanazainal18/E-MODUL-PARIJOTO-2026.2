package com.example.domain.repository

import com.example.domain.model.Module
import com.example.domain.model.ModuleContent
import com.example.domain.model.ModuleReadingProgress
import kotlinx.coroutines.flow.Flow

interface ModuleRepository {
    fun observeModules(userId: String): Flow<List<Module>>
    fun observeModuleContents(moduleId: String, userId: String): Flow<List<ModuleContent>>
    fun observeReadingProgress(userId: String, moduleId: String): Flow<ModuleReadingProgress?>

    suspend fun markChapterCompleted(
        userId: String,
        classId: String,
        moduleId: String,
        chapterId: String,
        completed: Boolean
    ): Result<ModuleReadingProgress>

    suspend fun updateLastChapter(
        userId: String,
        classId: String,
        moduleId: String,
        chapterId: String
    ): Result<Unit>

    suspend fun updateLastPdfPage(
        userId: String,
        classId: String,
        moduleId: String,
        pageIndex: Int,
        totalPages: Int
    ): Result<Unit>
}
