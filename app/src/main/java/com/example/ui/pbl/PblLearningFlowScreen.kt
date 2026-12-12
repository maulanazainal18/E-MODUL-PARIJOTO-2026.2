package com.example.ui.pbl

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.PBLPhaseType
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.ui.common.DemoDataBadge
import com.example.ui.common.ErrorState
import com.example.ui.common.LoadingState
import com.example.ui.common.PBLPhaseCard
import com.example.ui.common.PrimaryButton
import com.example.ui.common.ProgressIndicator
import com.example.ui.common.UiState

@Composable
fun PblLearningFlowScreen(
    user: User,
    modifier: Modifier = Modifier,
    viewModel: PblViewModel = hiltViewModel()
) {
    LaunchedEffect(user.id) {
        viewModel.bindUser(user)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedPhaseType by viewModel.selectedPhase.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    var summaryInput by remember(selectedPhaseType) { mutableStateOf("") }
    var claimInput by remember(selectedPhaseType) { mutableStateOf("") }
    var evidenceInput by remember(selectedPhaseType) { mutableStateOf("") }
    var reasoningInput by remember(selectedPhaseType) { mutableStateOf("") }

    when (val current = state) {
        is UiState.Loading -> LoadingState("Memuat alur 5 fase PBL...", modifier)
        is UiState.Error -> ErrorState(message = current.message, modifier = modifier)
        is UiState.Empty -> Unit
        is UiState.Success -> {
            val data = current.data
            val activePhase = data.phases.firstOrNull { it.phaseType == selectedPhaseType }
                ?: data.phases.first()

            LazyColumn(
                modifier = modifier.fillMaxSize(),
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
                                text = "Alur 5 Fase PBL",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = "Problem Based Learning • Etnosains Parijoto",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (data.isUsingDemoData) {
                            DemoDataBadge()
                        }
                    }
                }

                item {
                    ProgressIndicator(
                        label = "Progres Keseluruhan 5 Fase",
                        progressPercent = data.progress.completionPercent,
                        subtitle = "Fase aktif: ${data.progress.currentPhase.title}"
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(data.phases, key = { it.id }) { phase ->
                            FilterChip(
                                selected = phase.phaseType == selectedPhaseType,
                                onClick = { viewModel.selectPhase(phase.phaseType) },
                                label = { Text("Fase ${phase.order}: ${phase.phaseType.shortTitle}") }
                            )
                        }
                    }
                }

                item {
                    PBLPhaseCard(
                        phase = activePhase,
                        onClick = {}
                    )
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Tujuan & Aktivitas Fase ${activePhase.order}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(8.dp))
                            activePhase.learningObjectives.forEach { goal ->
                                Text(
                                    text = "• $goal",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            activePhase.activities.forEach { activity ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = MaterialTheme.shapes.small,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = activity.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (activity.completed) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = "Selesai",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = activity.instruction,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Tagihan: ${activity.deliverableLabel} • ${if (activity.groupActivity) "Kelompok" else "Individu"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Bukti Pengumpulan: ${activePhase.requiredDeliverable}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(8.dp))

                            if (user.role == UserRole.STUDENT) {
                                OutlinedTextField(
                                    value = summaryInput,
                                    onValueChange = { summaryInput = it },
                                    label = { Text("Ringkasan Hasil / Catatan Fase ${activePhase.order}") },
                                    modifier = Modifier.fillMaxWidth(),
                                    minLines = 2
                                )
                                if (activePhase.phaseType == PBLPhaseType.PRESENTATION) {
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = claimInput,
                                        onValueChange = { claimInput = it },
                                        label = { Text("Claim (Klaim Ilmiah / Solusi Konservasi)") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = evidenceInput,
                                        onValueChange = { evidenceInput = it },
                                        label = { Text("Evidence (Bukti Data Mikroklimat / Fitokimia)") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = reasoningInput,
                                        onValueChange = { reasoningInput = it },
                                        label = { Text("Reasoning (Penalaran Biologi)") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                PrimaryButton(
                                    text = "Kumpulkan Bukti Fase ${activePhase.order}",
                                    onClick = {
                                        viewModel.saveDraftEvidence(
                                            user = user,
                                            phaseType = activePhase.phaseType,
                                            title = activePhase.requiredDeliverable,
                                            summary = summaryInput,
                                            claim = claimInput,
                                            evidence = evidenceInput,
                                            reasoning = reasoningInput
                                        )
                                    },
                                    leadingIcon = Icons.AutoMirrored.Filled.Send,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "submit_pbl_evidence_button"
                                )
                            } else {
                                Text(
                                    text = "Tampilan Guru: Total bukti terkumpul untuk modul ini (${data.submissions.size} dokumen Firestore).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (!actionMessage.isNullOrBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = actionMessage!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
