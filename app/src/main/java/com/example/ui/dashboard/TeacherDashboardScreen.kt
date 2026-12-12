package com.example.ui.dashboard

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
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.School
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.User
import com.example.ui.common.AssessmentCard
import com.example.ui.common.DemoDataBadge
import com.example.ui.common.ErrorState
import com.example.ui.common.LoadingState
import com.example.ui.common.ModuleCard
import com.example.ui.common.PrimaryButton
import com.example.ui.common.SecondaryButton
import com.example.ui.common.UiState

@Composable
fun TeacherDashboardScreen(
    user: User,
    onOpenClassList: () -> Unit,
    onOpenModuleHome: () -> Unit,
    onOpenPblFlow: () -> Unit,
    onOpenAssessmentHome: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TeacherDashboardViewModel = hiltViewModel()
) {
    LaunchedEffect(user.id) {
        viewModel.bindUser(user)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when (val current = state) {
        is UiState.Loading -> LoadingState("Menyiapkan ruang kerja Guru Biologi...", modifier)
        is UiState.Error -> ErrorState(message = current.message, modifier = modifier)
        is UiState.Empty -> Unit
        is UiState.Success -> {
            val data = current.data
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    TeacherHeaderBanner(
                        user = user,
                        classCount = data.classes.size,
                        pendingCount = data.pendingSubmissionCount,
                        isDemo = data.isUsingDemoData
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PrimaryButton(
                            text = "Kelola Kelas & Kelompok",
                            onClick = onOpenClassList,
                            leadingIcon = Icons.Default.Groups,
                            modifier = Modifier.weight(1f),
                            testTag = "teacher_open_classes_button"
                        )
                        SecondaryButton(
                            text = "Pantau PBL",
                            onClick = onOpenPblFlow,
                            modifier = Modifier.weight(1f),
                            testTag = "teacher_open_pbl_button"
                        )
                    }
                }

                item {
                    Text(
                        text = "Modul Aktif Fase E",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(8.dp))
                    ModuleCard(
                        module = data.module,
                        onClick = onOpenModuleHome,
                        testTag = "teacher_module_card"
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daftar Kelas Ampuan",
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (data.isUsingDemoData) {
                            DemoDataBadge()
                        }
                    }
                }

                items(data.classes, key = { it.id }) { room ->
                    Card(
                        onClick = onOpenClassList,
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Class,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${room.name} • ${room.subject}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${room.studentCount} Murid • Tahun Ajaran ${room.academicYear}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (room.isDemoData) {
                                DemoDataBadge(label = "DEMO")
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Asesmen & Penilaian Rubrik",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                items(data.assessments, key = { it.id }) { assessment ->
                    AssessmentCard(
                        assessment = assessment,
                        onClick = onOpenAssessmentHome
                    )
                }
            }
        }
    }
}

@Composable
private fun TeacherHeaderBanner(
    user: User,
    classCount: Int,
    pendingCount: Int,
    isDemo: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.School, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = user.role.labelId,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                if (isDemo) {
                    DemoDataBadge()
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Selamat datang, ${user.displayName}",
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = user.schoolName.ifBlank { "Satuan Pendidikan SMA Mitra" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "$classCount Kelas",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Biologi Fase E",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AssignmentTurnedIn,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                            Text(
                                text = "$pendingCount Tinjauan",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "E-LKM & Uraian",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
            if (isDemo) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Catatan: Menampilkan data demonstrasi lokal karena data kelas sekolah di Firestore belum diisi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiaryContainer
                )
            }
        }
    }
}
