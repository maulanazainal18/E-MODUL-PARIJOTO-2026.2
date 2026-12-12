package com.example.ui.classroom

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.GroupTask
import com.example.domain.model.GroupTaskStatus
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.ui.common.EmptyState
import com.example.ui.common.ErrorState
import com.example.ui.common.LoadingState
import com.example.ui.common.PrimaryButton
import com.example.ui.common.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupTaskScreen(
    user: User,
    classId: String,
    groupId: String,
    modifier: Modifier = Modifier,
    viewModel: ClassViewModel = hiltViewModel()
) {
    LaunchedEffect(user.id, user.isApproved) {
        viewModel.bindUser(user)
    }

    val groupFlow = remember(classId, groupId) { viewModel.observeGroupDetail(classId, groupId) }
    val state by groupFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
    val actionState by viewModel.actionState.collectAsStateWithLifecycle()

    var showCreateTaskDialog by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteTask by remember { mutableStateOf<GroupTask?>(null) }

    pendingDeleteTask?.let { targetTask ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTask = null },
            title = { Text("Hapus Aktivitas Kelompok?") },
            text = { Text("Tugas \"${targetTask.title}\" akan dihapus dari daftar aktivitas kelompok.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteTask = null
                        viewModel.deleteGroupTask(user, classId, groupId, targetTask.id)
                    },
                    modifier = Modifier.testTag("confirm_delete_task_button")
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTask = null }) {
                    Text("Batal")
                }
            }
        )
    }

    when (val current = state) {
        is UiState.Loading -> LoadingState("Memuat aktivitas dan tugas kelompok...", modifier)
        is UiState.Error -> ErrorState(message = current.message, modifier = modifier)
        is UiState.Empty -> EmptyState(title = current.title, message = current.message, modifier = modifier)
        is UiState.Success -> {
            val data = current.data
            val group = data.group ?: return
            val isTeacherOwner = user.role == UserRole.TEACHER && (group.teacherId == user.uid || data.isDemo)
            val memberOptions = group.memberIds.mapIndexed { idx, id ->
                id to (group.memberNames.getOrNull(idx) ?: id)
            }

            if (showCreateTaskDialog && isTeacherOwner) {
                CreateGroupTaskDialog(
                    memberOptions = memberOptions,
                    isSubmitting = actionState.isSubmitting,
                    onDismiss = { showCreateTaskDialog = false },
                    onConfirm = { title, description, assigneeId, assigneeName ->
                        viewModel.createGroupTask(
                            user = user,
                            classId = classId,
                            groupId = group.id,
                            title = title,
                            description = description,
                            assignedMemberId = assigneeId,
                            assignedMemberName = assigneeName,
                            memberIds = group.memberIds
                        )
                        showCreateTaskDialog = false
                    }
                )
            }

            val todoCount = data.tasks.count { it.status == GroupTaskStatus.TODO }
            val inProgressCount = data.tasks.count { it.status == GroupTaskStatus.IN_PROGRESS }
            val completedCount = data.tasks.count { it.status == GroupTaskStatus.COMPLETED }

            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .testTag("group_task_screen"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = "Aktivitas • ${group.name}",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Ketua: ${group.leaderName.ifBlank { "Belum dipilih" }} • Selesai: $completedCount, Berjalan: $inProgressCount, Belum: $todoCount",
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

                if (isTeacherOwner) {
                    item {
                        PrimaryButton(
                            text = "Tambah Pembagian Tugas",
                            onClick = { showCreateTaskDialog = true },
                            leadingIcon = Icons.Default.AddTask,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "open_create_task_dialog_button"
                        )
                    }
                }

                if (data.tasks.isEmpty()) {
                    item {
                        EmptyState(
                            title = "Belum Ada Aktivitas Kelompok",
                            message = if (isTeacherOwner) {
                                "Tambahkan tugas penyelidikan Parijoto dan tetapkan anggota penanggung jawabnya."
                            } else {
                                "Belum ada pembagian tugas untuk kelompok ini."
                            }
                        )
                    }
                } else {
                    items(data.tasks, key = { it.id }) { task ->
                        val canChangeStatus = isTeacherOwner ||
                            (user.role == UserRole.STUDENT && task.assignedMemberId == user.uid)

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("group_task_card_${task.id}"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.TaskAlt,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                    if (isTeacherOwner) {
                                        IconButton(
                                            onClick = { pendingDeleteTask = task },
                                            modifier = Modifier.testTag("delete_task_button_${task.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Hapus tugas",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }

                                if (task.description.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = task.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = "Penanggung Jawab: ${task.assignedMemberName.ifBlank { "Semua Anggota" }}",
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }

                                Spacer(Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    GroupTaskStatus.entries.forEach { statusOption ->
                                        FilterChip(
                                            selected = task.status == statusOption,
                                            enabled = canChangeStatus && !actionState.isSubmitting,
                                            onClick = {
                                                if (task.status != statusOption) {
                                                    viewModel.updateGroupTaskStatus(
                                                        user = user,
                                                        classId = classId,
                                                        groupId = group.id,
                                                        task = task,
                                                        newStatus = statusOption
                                                    )
                                                }
                                            },
                                            label = { Text(statusOption.labelId) },
                                            modifier = Modifier.testTag("task_status_chip_${task.id}_${statusOption.name}")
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
}

@Composable
private fun CreateGroupTaskDialog(
    memberOptions: List<Pair<String, String>>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var assigneeId by rememberSaveable { mutableStateOf(memberOptions.firstOrNull()?.first.orEmpty()) }
    var assigneeName by rememberSaveable { mutableStateOf(memberOptions.firstOrNull()?.second.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Aktivitas Kelompok") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul Tugas / Aktivitas") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_task_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Instruksi / Pembagian Peran") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_task_description_input")
                )
                if (memberOptions.isNotEmpty()) {
                    Text(text = "Pilih Penanggung Jawab:", style = MaterialTheme.typography.labelLarge)
                    memberOptions.forEach { (id, name) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    assigneeId = id
                                    assigneeName = name
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = assigneeId == id,
                                onClick = {
                                    assigneeId = id
                                    assigneeName = name
                                }
                            )
                            Text(text = name, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(title, description, assigneeId, assigneeName) },
                enabled = !isSubmitting && title.isNotBlank(),
                modifier = Modifier.testTag("confirm_create_task_button")
            ) {
                Text("Simpan Tugas")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
