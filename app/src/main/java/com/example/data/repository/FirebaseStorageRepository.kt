package com.example.data.repository

import com.example.domain.repository.StorageRepository
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Mengelola pengambilan PDF modul berizin dari Firebase Storage.
 * Pemanggilan unduhan hanya boleh dilakukan setelah izin kelas & hak cipta terverifikasi.
 */
@Singleton
class FirebaseStorageRepository @Inject constructor(
    private val storage: FirebaseStorage
) : StorageRepository {

    override suspend fun getLicensedPdfUrl(storagePath: String): Result<String> = try {
        require(storagePath.isNotBlank()) { "Path Firebase Storage tidak boleh kosong." }
        val uri = storage.reference.child(storagePath).downloadUrl.await()
        Result.success(uri.toString())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun downloadLicensedPdfToCache(
        storagePath: String,
        destinationFile: File,
        onProgress: (Int) -> Unit
    ): Result<File> = try {
        require(storagePath.isNotBlank()) { "Path Firebase Storage tidak boleh kosong." }
        destinationFile.parentFile?.mkdirs()
        val task = storage.reference.child(storagePath).getFile(destinationFile)
        task.addOnProgressListener { snapshot ->
            val total = snapshot.totalByteCount
            if (total > 0L) {
                val pct = ((snapshot.bytesTransferred * 100L) / total).toInt().coerceIn(0, 100)
                onProgress(pct)
            }
        }
        task.await()
        Result.success(destinationFile)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (destinationFile.exists()) {
            destinationFile.delete()
        }
        Result.failure(e)
    }

    override suspend fun uploadPblEvidence(
        storagePath: String,
        data: ByteArray,
        contentType: String
    ): Result<String> = try {
        require(storagePath.isNotBlank()) { "Path lampiran tidak boleh kosong." }
        require(data.isNotEmpty()) { "Berkas lampiran kosong." }
        val ref = storage.reference.child(storagePath)
        val metadata = com.google.firebase.storage.StorageMetadata.Builder()
            .setContentType(contentType)
            .build()
        ref.putBytes(data, metadata).await()
        Result.success(storagePath)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
