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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.ClassMember
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.ui.common.EmptyState
import com.example.ui.common.ErrorState
import com.example.ui.common.LoadingState
import com.example.ui.common.UiState

@Composable
fun StudentRosterScreen(
    user: User,
    classId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ClassViewModel = hiltViewModel()
) {
    LaunchedEffect(user.id, user.isApproved) {
        viewModel.bindUser(user)
    }

    if (user.role != UserRole.TEACHER) {
        RoleRestrictedCard(
            title = "Daftar Murid Kelas",
            message = "Daftar lengkap murid kelas hanya dikelola oleh guru pengampu kelas. Lihat anggota kelompok Anda pada halaman Kelompok.",
            onBack = onBack,
            modifier = modifier
        )
        return
    }

    val detailFlow = remember(classId) { viewModel.observeClassDetail(classId) }
    val state by detailFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
    val actionState by viewModel.actionState.collectAsStateWithLifecycle()

    var pendingRemoveMember by remember { mutableStateOf<ClassMember?>(null) }

    pendingRemoveMember?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingRemoveMember = null },
            title = { Text("Keluarkan Murid dari Kelas?") },
            text = {
                Text(
                    "Murid ${target.displayName} akan dikeluarkan dari kelas ini dan otomatis dilepas dari kelompok belajar terkait."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRemoveMember = null
                        viewModel.removeStudentFromClass(
                            user = user,
                            classId = classId,
                            studentUid = target.userId,
                            studentName = target.displayName
                        )
                    },
                    modifier = Modifier.testTag("confirm_remove_student_button")
                ) {
                    Text("Keluarkan", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoveMember = null }) {
                    Text("Batal")
                }
            }
        )
    }

    when (val current = state) {
        is UiState.Loading -> LoadingState("Memuat daftar murid...", modifier)
        is UiState.Error -> ErrorState(message = current.message, modifier = modifier)
        is UiState.Empty -> EmptyState(title = current.title, message = current.message, modifier = modifier)
        is UiState.Success -> {
            val data = current.data
            val room = data.classRoom ?: return

            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .testTag("student_roster_screen"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = "Murid Bergabung • ${room.name}",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Total ${data.members.size} murid • Kode gabung: ${room.classCode}",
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

                if (data.members.isEmpty()) {
                    item {
                        EmptyState(
                            title = "Belum Ada Murid Bergabung",
                            message = "Bagikan kode kelas ${room.classCode} kepada murid yang sudah disetujui agar mereka dapat bergabung."
                        )
                    }
                } else {
                    items(data.members, key = { it.id }) { member ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("roster_member_card_${member.userId}"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = member.displayName,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = buildString {
                                            append(member.email)
                                            if (!member.studentNumber.isNullOrBlank()) {
                                                append(" • NIS ${member.studentNumber}")
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { pendingRemoveMember = member },
                                    enabled = !actionState.isSubmitting,
                                    modifier = Modifier.testTag("remove_student_button_${member.userId}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PersonRemove,
                                        contentDescription = "Keluarkan ${member.displayName}",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
