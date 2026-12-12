package com.example.ui.classroom

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import com.example.domain.model.ClassMember
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.ui.common.EmptyState
import com.example.ui.common.ErrorState
import com.example.ui.common.LoadingState
import com.example.ui.common.PrimaryButton
import com.example.ui.common.UiState

@Composable
fun GroupManagementScreen(
    user: User,
    classId: String,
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

    var showCreateGroupDialog by rememberSaveable { mutableStateOf(false) }

    when (val current = state) {
        is UiState.Loading -> LoadingState("Memuat kelompok belajar...", modifier)
        is UiState.Error -> ErrorState(message = current.message, modifier = modifier)
        is UiState.Empty -> EmptyState(title = current.title, message = current.message, modifier = modifier)
        is UiState.Success -> {
            val data = current.data
            val room = data.classRoom ?: return
            val isTeacherOwner = user.role == UserRole.TEACHER && (room.teacherId == user.uid || data.isDemo)

            if (showCreateGroupDialog && isTeacherOwner) {
                CreateGroupDialog(
                    availableMembers = data.members,
                    isSubmitting = actionState.isSubmitting,
                    onDismiss = { showCreateGroupDialog = false },
                    onConfirm = { groupName, topicFocus, selectedMembers, leaderId ->
                        viewModel.createStudyGroup(
                            user = user,
                            classId = room.id,
                            name = groupName,
                            topicFocus = topicFocus,
                            members = selectedMembers,
                            leaderId = leaderId
                        )
                        showCreateGroupDialog = false
                    }
                )
            }

            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .testTag("group_management_screen"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = "Kelompok Belajar • ${room.name}",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isTeacherOwner) {
                            "Bentuk kelompok penyelidikan Fase 2 PBL, pilih ketua, dan kelola pembagian anggota."
                        } else {
                            "Lihat anggota kelompok, ketua, dan aktivitas tugas kelompok belajarmu."
                        },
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
                            text = "Bentuk Kelompok Belajar",
                            onClick = { showCreateGroupDialog = true },
                            leadingIcon = Icons.Default.GroupAdd,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "open_create_group_dialog_button"
                        )
                    }
                }

                if (data.groups.isEmpty()) {
                    item {
                        EmptyState(
                            title = "Belum Ada Kelompok Belajar",
                            message = if (isTeacherOwner) {
                                "Tekan tombol di atas untuk membentuk kelompok belajar pertama pada kelas ini."
                            } else {
                                "Guru pengampu belum menambahkan Anda ke kelompok belajar mana pun."
                            }
                        )
                    }
                } else {
                    items(data.groups, key = { it.id }) { group ->
                        Card(
                            onClick = { onOpenGroupDetail(room.id, group.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("group_card_${group.id}"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Groups,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = group.name,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Buka detail kelompok",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (group.topicFocus.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Fokus: ${group.topicFocus}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Ketua: ${group.leaderName.ifBlank { "Belum ditetapkan" }}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Anggota (${group.memberIds.size}): ${group.memberNames.joinToString(", ").ifBlank { "Belum ada anggota" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun CreateGroupDialog(
    availableMembers: List<ClassMember>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String, List<ClassMember>, String) -> Unit
) {
    var groupName by rememberSaveable { mutableStateOf("") }
    var topicFocus by rememberSaveable { mutableStateOf("Eksplorasi Etnosains & Konservasi Parijoto") }
    val selectedIds = remember { mutableStateListOf<String>() }
    var leaderId by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bentuk Kelompok Belajar") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it },
                    label = { Text("Nama Kelompok (mis. Kelompok 1 Muria)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_group_name_input")
                )
                OutlinedTextField(
                    value = topicFocus,
                    onValueChange = { topicFocus = it },
                    label = { Text("Fokus Topik Penyelidikan") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_group_topic_input")
                )
                Text(
                    text = "Pilih Anggota & Ketua Kelompok:",
                    style = MaterialTheme.typography.labelLarge
                )
                if (availableMembers.isEmpty()) {
                    Text(
                        text = "Belum ada murid bergabung di kelas ini. Kelompok tetap dapat dibuat dan anggota ditambahkan nanti.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    availableMembers.forEach { member ->
                        val isSelected = member.userId in selectedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isSelected) {
                                        selectedIds.remove(member.userId)
                                        if (leaderId == member.userId) {
                                            leaderId = selectedIds.firstOrNull().orEmpty()
                                        }
                                    } else {
                                        selectedIds.add(member.userId)
                                        if (leaderId.isBlank()) leaderId = member.userId
                                    }
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        if (member.userId !in selectedIds) selectedIds.add(member.userId)
                                        if (leaderId.isBlank()) leaderId = member.userId
                                    } else {
                                        selectedIds.remove(member.userId)
                                        if (leaderId == member.userId) {
                                            leaderId = selectedIds.firstOrNull().orEmpty()
                                        }
                                    }
                                }
                            )
                            Text(
                                text = member.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                RadioButton(
                                    selected = leaderId == member.userId,
                                    onClick = { leaderId = member.userId }
                                )
                                Text(
                                    text = "Ketua",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val chosen = availableMembers.filter { it.userId in selectedIds }
                    onConfirm(groupName, topicFocus, chosen, leaderId)
                },
                enabled = !isSubmitting && groupName.isNotBlank(),
                modifier = Modifier.testTag("confirm_create_group_button")
            ) {
                Text("Simpan Kelompok")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
