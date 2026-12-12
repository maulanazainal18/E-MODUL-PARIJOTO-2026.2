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
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.ui.common.PrimaryButton
import com.example.ui.common.SecondaryButton

@Composable
fun CreateClassScreen(
    user: User,
    onClassCreated: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ClassViewModel = hiltViewModel()
) {
    LaunchedEffect(user.id, user.isApproved) {
        viewModel.bindUser(user)
    }

    if (user.role != UserRole.TEACHER || !user.isApproved) {
        RoleRestrictedCard(
            title = "Akses Khusus Guru",
            message = "Murid tidak diperbolehkan membuat kelas. Gunakan kode kelas dari guru Biologi Anda.",
            onBack = onBack,
            modifier = modifier
        )
        return
    }

    val actionState by viewModel.actionState.collectAsStateWithLifecycle()

    var className by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var gradeLevel by rememberSaveable { mutableStateOf("Kelas X") }
    var fase by rememberSaveable { mutableStateOf("Fase E") }
    var academicYear by rememberSaveable { mutableStateOf("2026/2027") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("create_class_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Buat Kelas Biologi Baru",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Sistem akan otomatis menghasilkan kode kelas 6 karakter yang unik untuk murid bergabung.",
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
                    OutlinedTextField(
                        value = className,
                        onValueChange = { className = it },
                        label = { Text("Nama Kelas (contoh: X-1 Biologi)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_class_name_input")
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Deskripsi Kelas & Topik E-Modul Parijoto") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_class_description_input")
                    )

                    OutlinedTextField(
                        value = gradeLevel,
                        onValueChange = { gradeLevel = it },
                        label = { Text("Tingkat") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_class_grade_input")
                    )

                    OutlinedTextField(
                        value = fase,
                        onValueChange = { fase = it },
                        label = { Text("Fase Kurikulum") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_class_fase_input")
                    )

                    OutlinedTextField(
                        value = academicYear,
                        onValueChange = { academicYear = it },
                        label = { Text("Tahun Ajaran") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_class_year_input")
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Guru Pengampu: ${user.displayName} • Mata Pelajaran: Biologi",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        item {
            PrimaryButton(
                text = "Simpan & Hasilkan Kode Kelas",
                onClick = {
                    viewModel.createClass(
                        user = user,
                        name = className,
                        description = description,
                        gradeLevel = gradeLevel,
                        fase = fase,
                        academicYear = academicYear,
                        onSuccess = { created -> onClassCreated(created.id) }
                    )
                },
                loading = actionState.isSubmitting,
                enabled = className.isNotBlank(),
                leadingIcon = Icons.Default.AddCircle,
                modifier = Modifier.fillMaxWidth(),
                testTag = "submit_create_class_button"
            )
            Spacer(Modifier.height(8.dp))
            SecondaryButton(
                text = "Batal",
                onClick = onBack,
                modifier = Modifier.fillMaxWidth(),
                testTag = "cancel_create_class_button"
            )
        }
    }
}
