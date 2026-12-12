package com.example.domain.repository

import com.example.domain.model.Module
import com.example.domain.model.ModuleContent
import kotlinx.coroutines.flow.Flow

interface ModuleRepository {
    fun observeModules(userId: String): Flow<List<Module>>
    fun observeModuleContents(moduleId: String, userId: String): Flow<List<ModuleContent>>
}
