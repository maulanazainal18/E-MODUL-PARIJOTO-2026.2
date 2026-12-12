package com.example.ui.dashboard

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.User
import com.example.ui.common.AssessmentCard
import com.example.ui.common.DemoDataBadge
import com.example.ui.common.ErrorState
import com.example.ui.common.LoadingState
import com.example.ui.common.ModuleCard
import com.example.ui.common.PBLPhaseCard
import com.example.ui.common.PrimaryButton
import com.example.ui.common.ProgressIndicator
import com.example.ui.common.SecondaryButton
import com.example.ui.common.UiState

@Composable
fun StudentDashboardScreen(
    user: User,
    onOpenModuleHome: () -> Unit,
    onOpenPblFlow: () -> Unit,
    onOpenAssessmentHome: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StudentDashboardViewModel = hiltViewModel()
) {
    LaunchedEffect(user.id) {
        viewModel.bindUser(user)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when (val current = state) {
        is UiState.Loading -> LoadingState("Memuat alur belajar E-Modul Parijoto...", modifier)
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
                    StudentHeroCard(
                        user = user,
                        progressPercent = data.progress.completionPercent,
                        currentPhaseTitle = data.progress.currentPhase.title,
                        isDemo = data.isUsingDemoData
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PrimaryButton(
                            text = "Lanjutkan PBL",
                            onClick = onOpenPblFlow,
                            leadingIcon = Icons.Default.PlayArrow,
                            modifier = Modifier.weight(1f),
                            testTag = "student_continue_pbl_button"
                        )
                        SecondaryButton(
                            text = "Baca Modul",
                            onClick = onOpenModuleHome,
                            leadingIcon = Icons.AutoMirrored.Filled.MenuBook,
                            modifier = Modifier.weight(1f),
                            testTag = "student_open_module_button"
                        )
                    }
                }

                item {
                    ModuleCard(
                        module = data.module,
                        onClick = onOpenModuleHome,
                        testTag = "student_module_card"
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "5 Fase Problem Based Learning",
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (data.isUsingDemoData) {
                            DemoDataBadge()
                        }
                    }
                }

                items(data.phases, key = { it.id }) { phase ->
                    PBLPhaseCard(
                        phase = phase,
                        onClick = onOpenPblFlow
                    )
                }

                item {
                    Text(
                        text = "Asesmen Pembelajaran",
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
private fun StudentHeroCard(
    user: User,
    progressPercent: Int,
    currentPhaseTitle: String,
    isDemo: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(MaterialTheme.shapes.medium)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_parijoto_hero),
                    contentDescription = "Banner Parijoto Pegunungan Muria",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (isDemo) {
                    DemoDataBadge(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Halo, ${user.displayName}",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "${user.role.labelId} • ${user.schoolName.ifBlank { "SMA Mitra Muria" }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            ProgressIndicator(
                label = "Progres E-Modul Parijoto",
                progressPercent = progressPercent,
                subtitle = "Fase aktif: $currentPhaseTitle"
            )
        }
    }
}
