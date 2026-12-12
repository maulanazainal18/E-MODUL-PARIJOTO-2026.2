package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.repository.AccessDeniedReason
import com.example.domain.repository.AuthSessionState
import com.example.ui.common.PrimaryButton
import com.example.ui.common.SecondaryButton

@Composable
fun AccessDeniedScreen(
    deniedState: AuthSessionState.AccessDenied,
    isRefreshing: Boolean,
    onRefreshClick: () -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val heading = when (deniedState.reason) {
        AccessDeniedReason.PROFILE_NOT_FOUND -> "Akses Ditolak — Profil Belum Terdaftar"
        AccessDeniedReason.NOT_APPROVED -> "Akses Ditolak — Akun Nonaktif / Belum Disetujui"
        AccessDeniedReason.INVALID_ROLE -> "Akses Ditolak — Role Tidak Diizinkan"
        AccessDeniedReason.UNVERIFIED_EMAIL -> "Akses Ditolak — Email Belum Terverifikasi"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp)
            .testTag("access_denied_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.size(68.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Block,
                        contentDescription = "Akses ditolak",
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = heading,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = deniedState.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(14.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Detail Akun Google",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Nama: ${deniedState.displayName}\n" +
                            "Email: ${deniedState.email}\n" +
                            "UID: ${deniedState.uid}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Panduan Pendaftaran Sekolah (Firestore users/{uid})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Pihak sekolah perlu mendaftarkan dokumen pada koleksi users/${deniedState.uid} dengan field:\n" +
                            "• uid, email, displayName, photoUrl\n" +
                            "• role: \"TEACHER\" atau \"STUDENT\" (tidak ada role ADMIN)\n" +
                            "• schoolId, studentNumber / teacherNumber\n" +
                            "• isApproved: true, createdAt, updatedAt",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            PrimaryButton(
                text = "Periksa Ulang Status Akun",
                onClick = onRefreshClick,
                loading = isRefreshing,
                leadingIcon = Icons.Default.Refresh,
                modifier = Modifier.fillMaxWidth(),
                testTag = "retry_access_button"
            )

            Spacer(Modifier.height(10.dp))

            SecondaryButton(
                text = "Keluar & Kembali ke Login",
                onClick = onSignOutClick,
                leadingIcon = Icons.AutoMirrored.Filled.Logout,
                modifier = Modifier.fillMaxWidth(),
                testTag = "access_denied_sign_out_button"
            )
        }
    }
}
