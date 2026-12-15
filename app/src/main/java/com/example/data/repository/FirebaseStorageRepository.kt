package com.example.data.repository

import com.example.domain.repository.StorageRepository
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Mengelola pengambilan PDF modul berizin serta unggahan lampiran bukti belajar ke Firebase Storage.
 * Pemanggilan unduhan hanya boleh dilakukan setelah izin kelas & hak cipta terverifikasi.
 */
@Singleton
class FirebaseStorageRepository @Inject constructor(
    private val storage: FirebaseStorage
) : StorageRepository {

    override suspend fun getLicensedPdfUrl(storagePath: String): Result<String> = try {
        val cleanPath = validateStoragePath(storagePath, allowedPrefixes = listOf("modules/"))
        val uri = storage.reference.child(cleanPath).downloadUrl.await()
        Result.success(uri.toString())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalStateException(toFriendlyStorageError(e, "mengambil tautan PDF berizin"), e))
    }

    override suspend fun downloadLicensedPdfToCache(
        storagePath: String,
        destinationFile: File,
        onProgress: (Int) -> Unit
    ): Result<File> = try {
        val cleanPath = validateStoragePath(storagePath, allowedPrefixes = listOf("modules/"))
        destinationFile.parentFile?.mkdirs()
        val task = storage.reference.child(cleanPath).getFile(destinationFile)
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
        Result.failure(IllegalStateException(toFriendlyStorageError(e, "mengunduh PDF berizin"), e))
    }

    override suspend fun uploadPblEvidence(
        storagePath: String,
        data: ByteArray,
        contentType: String
    ): Result<String> = try {
        val cleanPath = validateStoragePath(
            storagePath,
            allowedPrefixes = listOf("pbl_evidence/", "digital_campaigns/")
        )
        validateImageUpload(data, contentType)
        val ref = storage.reference.child(cleanPath)
        val metadata = com.google.firebase.storage.StorageMetadata.Builder()
            .setContentType(contentType.trim().lowercase())
            .build()
        ref.putBytes(data, metadata).await()
        Result.success(cleanPath)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalStateException(toFriendlyStorageError(e, "mengunggah lampiran"), e))
    }

    companion object {
        const val MAX_IMAGE_UPLOAD_BYTES: Int = 5 * 1024 * 1024
        private val allowedImageMimeTypes = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")

        fun validateStoragePath(
            rawPath: String,
            allowedPrefixes: List<String> = emptyList()
        ): String {
            val clean = rawPath.trim().trimStart('/')
            require(clean.isNotBlank()) { "Path Firebase Storage tidak boleh kosong." }
            require(!clean.contains("..") && !clean.contains('\\')) {
                "Path Firebase Storage mengandung karakter tidak valid."
            }
            if (allowedPrefixes.isNotEmpty()) {
                require(allowedPrefixes.any { clean.startsWith(it) }) {
                    "Direktori penyimpanan tidak diizinkan untuk operasi ini."
                }
            }
            return clean
        }

        fun validateImageUpload(data: ByteArray, contentType: String) {
            require(data.isNotEmpty()) { "Berkas lampiran gambar kosong." }
            require(data.size <= MAX_IMAGE_UPLOAD_BYTES) {
                "Ukuran gambar melebihi batas maksimum 5 MB (${data.size / (1024 * 1024)} MB)."
            }
            val cleanMime = contentType.trim().lowercase()
            require(cleanMime in allowedImageMimeTypes) {
                "Format berkas '$cleanMime' tidak didukung. Gunakan gambar JPG, PNG, atau WebP."
            }
        }

        fun toFriendlyStorageError(error: Throwable, actionLabel: String): String {
            val message = error.message.orEmpty()
            val lower = message.lowercase()
            if (error is IllegalArgumentException) {
                return message
            }
            if (error is IOException && (lower.contains("enospc") || lower.contains("no space"))) {
                return "Ruang penyimpanan perangkat hampir penuh sehingga gagal $actionLabel."
            }
            if (error is StorageException) {
                return when (error.errorCode) {
                    StorageException.ERROR_NOT_AUTHORIZED ->
                        "Izin penyimpanan ditolak oleh server saat $actionLabel. Pastikan akun disetujui dan tergabung di kelas."
                    StorageException.ERROR_NOT_AUTHENTICATED ->
                        "Sesi autentikasi berakhir saat $actionLabel. Silakan masuk kembali."
                    StorageException.ERROR_OBJECT_NOT_FOUND ->
                        "Berkas modul belum tersedia di Firebase Storage."
                    StorageException.ERROR_RETRY_LIMIT_EXCEEDED ->
                        "Koneksi terputus atau batas percobaan habis saat $actionLabel. Periksa jaringan lalu coba lagi."
                    StorageException.ERROR_QUOTA_EXCEEDED ->
                        "Kuota penyimpanan Firebase Storage tercapai saat $actionLabel."
                    else -> "Gagal $actionLabel (${error.localizedMessage ?: "kode ${error.errorCode}"})."
                }
            }
            if (lower.contains("network") || lower.contains("timeout") || lower.contains("unable to resolve")) {
                return "Koneksi internet terputus saat $actionLabel. Periksa jaringan lalu coba ulang."
            }
            return error.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Gagal $actionLabel."
        }
    }
}

