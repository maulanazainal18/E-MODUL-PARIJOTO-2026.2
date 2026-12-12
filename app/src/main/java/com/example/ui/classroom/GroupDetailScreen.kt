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
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.ClassMember
import com.example.domain.model.StudyGroup
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.ui.common.DemoDataBadge
import com.example.ui.common.EmptyState
import com.example.ui.common.ErrorState
import com.example.ui.common.LoadingState
import com.example.ui.common.PrimaryButton
import com.example.ui.common.SecondaryButton
import com.example.ui.common.UiState

@Composable
fun GroupDetailScreen(
    user: User,
    classId: String,
    groupId: String,
    onOpenGroupTasks: (String, String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ClassViewModel = hiltViewModel()
) {
    LaunchedEffect(user.id, user.isApproved) {
        viewModel.bindUser(user)
    }

    val groupFlow = remember(classId, groupId) { viewModel.observeGroupDetail(classId, groupId) }
    val state by groupFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
    val actionState by viewModel.actionState.collectAsStateWithLifecycle()

    var showEditGroupDialog by rememberSaveable { mutableStateOf(false) }
    var memberToMove by remember { mutableStateOf<ClassMember?>(null) }

    when (val current = state) {
        is UiState.Loading -> LoadingState("Memuat detail kelompok belajar...", modifier)
        is UiState.Error -> ErrorState(message = current.message, modifier = modifier)
        is UiState.Empty -> EmptyState(title = current.title, message = current.message, modifier = modifier)
        is UiState.Success -> {
            val data = current.data
            val group = data.group ?: return
            val isTeacherOwner = user.role == UserRole.TEACHER && (group.teacherId == user.uid || data.isDemo)
            val targetGroups = data.allGroupsInClass.filter { it.id != group.id }

            if (showEditGroupDialog && isTeacherOwner) {
                EditGroupMembersDialog(
                    group = group,
                    roster = data.classMembers,
                    isSubmitting = actionState.isSubmitting,
                    onDismiss = { showEditGroupDialog = false },
                    onConfirm = { name, topic, chosenMembers, leaderId ->
                        viewModel.updateStudyGroupLeaderAndMembers(
                            user = user,
                            classId = classId,
                            groupId = group.id,
                            name = name,
                            topicFocus = topic,
                            members = chosenMembers,
                            leaderId = leaderId
                        )
                        showEditGroupDialog = false
                    }
                )
            }

            memberToMove?.let { movingMember ->
                MoveMemberDialog(
                    member = movingMember,
                    targetGroups = targetGroups,
                    isSubmitting = actionState.isSubmitting,
                    onDismiss = { memberToMove = null },
                    onConfirmMove = { destinationGroupId ->
                        viewModel.moveMemberBetweenGroups(
                            user = user,
                            classId = classId,
                            fromGroupId = group.id,
                            toGroupId = destinationGroupId,
                            member = movingMember
                        )
                        memberToMove = null
                    }
                )
            }

            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .testTag("group_detail_screen"),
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
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = group.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (data.isDemo) DemoDataBadge(label = "DEMO")
                            }
                            if (group.topicFocus.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Fokus Penyelidikan: ${group.topicFocus}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Ketua Kelompok: ${group.leaderName.ifBlank { "Belum dipilih" }}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    PrimaryButton(
                        text = "Aktivitas & Pembagian Tugas (${data.tasks.size})",
                        onClick = { onOpenGroupTasks(classId, group.id) },
                        leadingIcon = Icons.AutoMirrored.Filled.Assignment,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "open_group_tasks_button"
                    )
                    if (isTeacherOwner) {
                        Spacer(Modifier.height(8.dp))
                        SecondaryButton(
                            text = "Ubah Anggota & Ketua Kelompok",
                            onClick = { showEditGroupDialog = true },
                            leadingIcon = Icons.Default.Edit,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "edit_group_members_button"
                        )
                    }
                }

                item {
                    Text(
                        text = "Anggota Kelompok (${group.memberIds.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                val displayMemberRows = group.memberIds.mapIndexed { idx, memberId ->
                    val rosterMember = data.classMembers.firstOrNull { it.userId == memberId }
                    val fallbackName = group.memberNames.getOrNull(idx) ?: memberId
                    rosterMember ?: ClassMember(
                        id = memberId,
                        classId = classId,
                        userId = memberId,
                        teacherId = group.teacherId,
                        displayName = fallbackName,
                        email = "",
                        role = UserRole.STUDENT
                    )
                }

                if (displayMemberRows.isEmpty()) {
                    item {
                        EmptyState(
                            title = "Belum Ada Anggota Kelompok",
                            message = "Guru dapat menambahkan murid ke kelompok ini melalui tombol Ubah Anggota."
                        )
                    }
                } else {
                    items(displayMemberRows, key = { it.userId }) { member ->
                        val isLeader = member.userId == group.leaderId
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("group_member_card_${member.userId}"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                                    tint = if (isLeader) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isLeader) "${member.displayName} (Ketua)" else member.displayName,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    if (member.email.isNotBlank()) {
                                        Text(
                                            text = member.email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (isTeacherOwner && targetGroups.isNotEmpty()) {
                                    IconButton(
                                        onClick = { memberToMove = member },
                                        enabled = !actionState.isSubmitting,
                                        modifier = Modifier.testTag("move_member_button_${member.userId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SwapHoriz,
                                            contentDescription = "Pindahkan ${member.displayName} ke kelompok lain",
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
    }
}

@Composable
private fun EditGroupMembersDialog(
    group: StudyGroup,
    roster: List<ClassMember>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String, List<ClassMember>, String) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(group.name) }
    var topicFocus by rememberSaveable { mutableStateOf(group.topicFocus) }
    val selectedIds = remember { mutableStateListOf<String>().apply { addAll(group.memberIds) } }
    var leaderId by rememberSaveable { mutableStateOf(group.leaderId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kelola Anggota & Ketua") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Kelompok") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = topicFocus,
                    onValueChange = { topicFocus = it },
                    label = { Text("Fokus Topik") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(text = "Anggota Kelas:", style = MaterialTheme.typography.labelLarge)
                roster.forEach { member ->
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
                            Text(text = "Ketua", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val chosen = roster.filter { it.userId in selectedIds }
                    onConfirm(name, topicFocus, chosen, leaderId)
                },
                enabled = !isSubmitting && name.isNotBlank(),
                modifier = Modifier.testTag("confirm_edit_group_button")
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

@Composable
private fun MoveMemberDialog(
    member: ClassMember,
    targetGroups: List<StudyGroup>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirmMove: (String) -> Unit
) {
    var selectedTargetId by rememberSaveable { mutableStateOf(targetGroups.firstOrNull()?.id.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pindahkan ${member.displayName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Pilih kelompok tujuan di kelas yang sama:",
                    style = MaterialTheme.typography.bodySmall
                )
                targetGroups.forEach { target ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedTargetId = target.id },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedTargetId == target.id,
                            onClick = { selectedTargetId = target.id }
                        )
                        Column {
                            Text(text = target.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${target.memberIds.size} anggota",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirmMove(selectedTargetId) },
                enabled = !isSubmitting && selectedTargetId.isNotBlank(),
                modifier = Modifier.testTag("confirm_move_member_button")
            ) {
                Text("Pindahkan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
