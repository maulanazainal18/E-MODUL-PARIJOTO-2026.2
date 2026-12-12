package com.example.domain.repository

interface StorageRepository {
    suspend fun getLicensedPdfUrl(storagePath: String): Result<String>
}
