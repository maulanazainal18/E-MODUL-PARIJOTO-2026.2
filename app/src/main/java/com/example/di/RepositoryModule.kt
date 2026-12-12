package com.example.di

import com.example.data.repository.FirebaseAssessmentRepository
import com.example.data.repository.FirebaseAuthRepository
import com.example.data.repository.FirebaseModuleRepository
import com.example.data.repository.FirebasePblRepository
import com.example.data.repository.FirebaseSchoolClassRepository
import com.example.data.repository.FirebaseStorageRepository
import com.example.data.repository.FirebaseUserRepository
import com.example.domain.repository.AssessmentRepository
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.ModuleRepository
import com.example.domain.repository.PblRepository
import com.example.domain.repository.SchoolClassRepository
import com.example.domain.repository.StorageRepository
import com.example.domain.repository.UserRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: FirebaseAuthRepository): AuthRepository

    @Binds
    @Singleton
    abstract fun bindUserRepository(impl: FirebaseUserRepository): UserRepository

    @Binds
    @Singleton
    abstract fun bindSchoolClassRepository(impl: FirebaseSchoolClassRepository): SchoolClassRepository

    @Binds
    @Singleton
    abstract fun bindModuleRepository(impl: FirebaseModuleRepository): ModuleRepository

    @Binds
    @Singleton
    abstract fun bindPblRepository(impl: FirebasePblRepository): PblRepository

    @Binds
    @Singleton
    abstract fun bindAssessmentRepository(impl: FirebaseAssessmentRepository): AssessmentRepository

    @Binds
    @Singleton
    abstract fun bindStorageRepository(impl: FirebaseStorageRepository): StorageRepository
}
