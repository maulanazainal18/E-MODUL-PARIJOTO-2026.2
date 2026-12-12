package com.example.ui.classroom

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.ui.common.DemoDataBadge
import com.example.ui.common.EmptyState
import com.example.ui.common.ErrorState
import com.example.ui.common.LoadingState
import com.example.ui.common.SecondaryButton
import com.example.ui.common.UiState

@Composable
fun ClassDetailScreen(
    user: User,
    classId: String,
    onOpenStudentRoster: (String) -> Unit,
    onOpenGroupManagement: (String) -> Unit,
    onOpenGroupDetail: (String, String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ClassViewModel = hiltViewModel()
) {
    LaunchedEffect(user.id, user.isApproved) {
        viewModel.bindUser(user)
    }

    val detailFlow = remember(classId) { viewModel.observeClassDetail(classId) }
    val state by detailFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
    val actionState by viewModel.actionState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current

    var showEditDialog by rememberSaveable { mutableStateOf(false) }
    var showRegenerateConfirm by rememberSaveable { mutableStateOf(false) }
    var copiedFeedback by rememberSaveable { mutableStateOf(false) }

    when (val current = state) {
        is UiState.Loading -> LoadingState("Memuat detail kelas...", modifier)
        is UiState.Error -> ErrorState(message = current.message, modifier = modifier)
        is UiState.Empty -> EmptyState(title = current.title, message = current.message, modifier = modifier)
        is UiState.Success -> {
            val data = current.data
            val room = data.classRoom ?: return
            val isTeacherOwner = user.role == UserRole.TEACHER && (room.teacherId == user.uid || data.isDemo)

            if (showEditDialog) {
                EditClassDialog(
                    initialName = room.name,
                    initialDescription = room.description,
                    isSubmitting = actionState.isSubmitting,
                    onDismiss = { showEditDialog = false },
                    onConfirm = { newName, newDescription ->
                        viewModel.updateClassDetails(user, room.id, newName, newDescription)
                        showEditDialog = false
                    }
                )
            }

            if (showRegenerateConfirm) {
                AlertDialog(
                    onDismissRequest = { showRegenerateConfirm = false },
                    title = { Text("Buat Ulang Kode Kelas?") },
                    text = {
                        Text(
                            "Kode lama (${room.classCode}) tidak akan berlaku lagi. Murid baru harus menggunakan kode yang baru dihasilkan."
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                showRegenerateConfirm = false
                                viewModel.regenerateClassCode(user, room.id)
                            },
                            modifier = Modifier.testTag("confirm_regenerate_code_button")
                        ) {
                            Text("Buat Kode Baru")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showRegenerateConfirm = false }) {
                            Text("Batal")
                        }
                    }
                )
            }

            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .testTag("class_detail_screen"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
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
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${room.subject} • ${room.gradeLevel} ${room.fase}",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ClassStatusBadge(isActive = room.isActive)
                                    if (data.isDemo) DemoDataBadge(label = "DEMO")
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = room.name,
                                style = MaterialTheme.typography.headlineSmall
                            )
                            if (room.description.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = room.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Guru Pengampu: ${room.teacherName}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Tahun Ajaran ${room.academicYear} • ${room.studentCount} Murid Terdaftar",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                if (isTeacherOwner) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Pengaturan Kelas Guru",
                                    style = MaterialTheme.typography.titleMedium
                                )

                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "Kode Kelas Unik",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Text(
                                                text = room.classCode.ifBlank { "-" },
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.testTag("class_detail_code_text")
                                            )
                                            if (copiedFeedback) {
                                                Text(
                                                    text = "Kode disalin ke papan klip",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                        }
                                        Row {
                                            IconButton(
                                                onClick = {
                                                    if (room.classCode.isNotBlank()) {
                                                        clipboard.setText(AnnotatedString(room.classCode))
                                                        copiedFeedback = true
                                                    }
                                                },
                                                modifier = Modifier.testTag("copy_class_code_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ContentCopy,
                                                    contentDescription = "Salin kode kelas"
                                                )
                                            }
                                            IconButton(
                                                onClick = { showRegenerateConfirm = true },
                                                enabled = !actionState.isSubmitting,
                                                modifier = Modifier.testTag("regenerate_class_code_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Refresh,
                                                    contentDescription = "Buat ulang kode kelas"
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Status Kelas Aktif",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = if (room.isActive) {
                                                "Murid baru dapat bergabung menggunakan kode kelas"
                                            } else {
                                                "Kelas nonaktif, penerimaan murid baru ditutup"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = room.isActive,
                                        enabled = !actionState.isSubmitting,
                                        onCheckedChange = { checked ->
                                            viewModel.toggleClassActive(user, room.id, checked)
                                        },
                                        modifier = Modifier.testTag("toggle_class_active_switch")
                                    )
                                }

                                SecondaryButton(
                                    text = "Edit Nama & Deskripsi Kelas",
                                    onClick = { showEditDialog = true },
                                    leadingIcon = Icons.Default.Edit,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "edit_class_details_button"
                                )
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SecondaryButton(
                                text = "Daftar Murid (${room.studentCount})",
                                onClick = { onOpenStudentRoster(room.id) },
                                leadingIcon = Icons.Default.People,
                                modifier = Modifier.weight(1f),
                                testTag = "open_student_roster_button"
                            )
                            SecondaryButton(
                                text = "Kelompok (${data.groups.size})",
                                onClick = { onOpenGroupManagement(room.id) },
                                leadingIcon = Icons.Default.Groups,
                                modifier = Modifier.weight(1f),
                                testTag = "open_group_management_button"
                            )
                        }
                    }
                } else {
                    item {
                        SecondaryButton(
                            text = "Lihat Daftar Kelompok (${data.groups.size})",
                            onClick = { onOpenGroupManagement(room.id) },
                            leadingIcon = Icons.Default.Groups,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "student_open_groups_button"
                        )
                    }
                }

                item {
                    Text(
                        text = if (isTeacherOwner) "Ringkasan Kelompok Belajar" else "Kelompok Belajar Saya",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                if (data.groups.isEmpty()) {
                    item {
                        EmptyState(
                            title = "Belum Ada Kelompok Belajar",
                            message = if (isTeacherOwner) {
                                "Buka menu Kelompok untuk membentuk kelompok penyelidikan PBL dan memilih ketua."
                            } else {
                                "Guru pengampu belum memasukkan Anda ke kelompok belajar di kelas ini."
                            }
                        )
                    }
                } else {
                    items(data.groups, key = { it.id }) { group ->
                        Card(
                            onClick = { onOpenGroupDetail(room.id, group.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("class_detail_group_card_${group.id}"),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Group,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = group.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "Ketua: ${group.leaderName.ifBlank { "Belum dipilih" }} • ${group.memberIds.size} anggota",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Buka detail kelompok",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditClassDialog(
    initialName: String,
    initialDescription: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var description by rememberSaveable { mutableStateOf(initialDescription) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ubah Informasi Kelas") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Kelas") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_class_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Deskripsi Kelas") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_class_description_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name, description) },
                enabled = !isSubmitting && name.isNotBlank(),
                modifier = Modifier.testTag("confirm_edit_class_button")
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
