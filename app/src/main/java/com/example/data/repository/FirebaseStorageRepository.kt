package com.example.data.repository

import com.example.domain.repository.StorageRepository
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Mengambil URL unduhan PDF modul berizin dari Firebase Storage.
 * CATATAN KONFIGURASI MANUAL:
 * 1. Aktifkan Firebase Storage pada Firebase Console.
 * 2. Unggah file PDF berizin dari penulis ke path Storage yang ditentukan pada dokumen modul.
 * 3. Terapkan Storage Security Rules agar hanya pengguna terautentikasi yang dapat membaca PDF.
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
}
