package com.example.domain.repository

import java.io.File

interface StorageRepository {
    suspend fun getLicensedPdfUrl(storagePath: String): Result<String>
    suspend fun downloadLicensedPdfToCache(
        storagePath: String,
        destinationFile: File,
        onProgress: (Int) -> Unit = {}
    ): Result<File>
    suspend fun uploadPblEvidence(
        storagePath: String,
        data: ByteArray,
        contentType: String = "image/jpeg"
    ): Result<String>
}
