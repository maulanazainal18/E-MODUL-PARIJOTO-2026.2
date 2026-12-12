package com.example.ui.classroom

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.ui.common.PrimaryButton
import com.example.ui.common.SecondaryButton

@Composable
fun JoinClassScreen(
    user: User,
    onJoinedClass: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ClassViewModel = hiltViewModel()
) {
    LaunchedEffect(user.id, user.isApproved) {
        viewModel.bindUser(user)
    }

    if (user.role != UserRole.STUDENT || !user.isApproved) {
        RoleRestrictedCard(
            title = "Akses Murid Terverifikasi",
            message = "Hanya akun murid yang telah disetujui pihak sekolah yang dapat bergabung menggunakan kode kelas.",
            onBack = onBack,
            modifier = modifier
        )
        return
    }

    val actionState by viewModel.actionState.collectAsStateWithLifecycle()
    var classCodeInput by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("join_class_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Gabung Kelas Biologi",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Masukkan kode kelas unik dari guru pengampu untuk mengakses kelompok belajar dan tugas E-Modul Parijoto.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (actionState.message != null) {
            item {
                ActionStatusBanner(
                    actionState = actionState,
                    onDismiss = { viewModel.clearActionMessage() }
                )
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Akun Murid Terverifikasi",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "${user.displayName} (${user.email})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    OutlinedTextField(
                        value = classCodeInput,
                        onValueChange = { raw ->
                            classCodeInput = raw.uppercase().filter { it.isLetterOrDigit() }.take(12)
                        },
                        label = { Text("Kode Kelas (contoh: PRJ10A)") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Key, contentDescription = null)
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("join_class_code_input")
                    )

                    Text(
                        text = "Catatan: Kode kelas diverifikasi oleh server Firestore, mencegah keanggotaan ganda, dan hanya aktif bila kelas sedang dibuka guru.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            PrimaryButton(
                text = "Gabung ke Kelas",
                onClick = {
                    viewModel.joinClassByCode(
                        user = user,
                        rawCode = classCodeInput,
                        onSuccess = { joined -> onJoinedClass(joined.id) }
                    )
                },
                loading = actionState.isSubmitting,
                enabled = classCodeInput.trim().length >= 5,
                leadingIcon = Icons.Default.CheckCircle,
                modifier = Modifier.fillMaxWidth(),
                testTag = "submit_join_class_button"
            )
            Spacer(Modifier.height(8.dp))
            SecondaryButton(
                text = "Kembali",
                onClick = onBack,
                modifier = Modifier.fillMaxWidth(),
                testTag = "cancel_join_class_button"
            )
        }
    }
}
