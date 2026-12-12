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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.ClassRoom
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.ui.common.DemoDataBadge
import com.example.ui.common.EmptyState
import com.example.ui.common.ErrorState
import com.example.ui.common.LoadingState
import com.example.ui.common.PrimaryButton
import com.example.ui.common.UiState

@Composable
fun ClassListScreen(
    user: User,
    onCreateClassClick: () -> Unit,
    onJoinClassClick: () -> Unit,
    onOpenClassDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ClassViewModel = hiltViewModel()
) {
    LaunchedEffect(user.id, user.isApproved) {
        viewModel.bindUser(user)
    }

    val state by viewModel.classListState.collectAsStateWithLifecycle()
    val actionState by viewModel.actionState.collectAsStateWithLifecycle()

    when (val current = state) {
        is UiState.Loading -> LoadingState("Memuat daftar kelas Biologi...", modifier)
        is UiState.Error -> ErrorState(message = current.message, modifier = modifier)
        is UiState.Empty -> EmptyState(title = current.title, message = current.message, modifier = modifier)
        is UiState.Success -> {
            val data = current.data
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .testTag("class_list_screen"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (user.role == UserRole.TEACHER) {
                                    "Kelas Biologi Ampuan"
                                } else {
                                    "Kelas Biologi Saya"
                                },
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = if (user.role == UserRole.TEACHER) {
                                    "Kelola kelas, kode gabung, daftar murid, dan kelompok PBL"
                                } else {
                                    "Gabung kelas dengan kode guru dan pantau kelompok belajarmu"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (data.isUsingDemoData) {
                            DemoDataBadge()
                        }
                    }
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
                    if (user.role == UserRole.TEACHER) {
                        PrimaryButton(
                            text = "Buat Kelas Baru",
                            onClick = onCreateClassClick,
                            leadingIcon = Icons.Default.Add,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "create_class_nav_button"
                        )
                    } else {
                        PrimaryButton(
                            text = "Gabung dengan Kode Kelas",
                            onClick = onJoinClassClick,
                            leadingIcon = Icons.Default.Key,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "join_class_nav_button"
                        )
                    }
                }

                if (data.isUsingDemoData) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (user.role == UserRole.TEACHER) {
                                    "Belum ada kelas nyata di Firestore. Anda dapat membuat kelas baru di atas atau melihat pratinjau data demonstrasi di bawah."
                                } else {
                                    "Anda belum tergabung ke kelas nyata. Masukkan kode kelas dari guru atau buka pratinjau data demonstrasi."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                items(data.classes, key = { it.id }) { room ->
                    ClassListItemCard(
                        room = room,
                        isTeacher = user.role == UserRole.TEACHER,
                        onClick = { onOpenClassDetail(room.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ClassListItemCard(
    room: ClassRoom,
    isTeacher: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("class_card_${room.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Class,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = room.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ClassStatusBadge(isActive = room.isActive)
                    if (room.isDemoData) {
                        DemoDataBadge(label = "DEMO")
                    }
                }
            }

            if (room.description.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = room.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Guru: ${room.teacherName.ifBlank { "Guru Biologi" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.People,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${room.studentCount} Murid • ${room.gradeLevel} ${room.fase} • ${room.academicYear}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Buka detail kelas",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            if (isTeacher && room.classCode.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Key,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Kode Kelas: ${room.classCode}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
