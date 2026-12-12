package com.example.ui.assessment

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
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
import com.example.domain.model.Assessment
import com.example.domain.model.AttitudeIndicator
import com.example.domain.model.SkillAspect
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.ui.common.AssessmentCard
import com.example.ui.common.DemoDataBadge
import com.example.ui.common.ErrorState
import com.example.ui.common.LoadingState
import com.example.ui.common.UiState

@Composable
fun AssessmentHomeScreen(
    user: User,
    modifier: Modifier = Modifier,
    viewModel: AssessmentViewModel = hiltViewModel()
) {
    LaunchedEffect(user.id) {
        viewModel.bindUser(user)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedAssessment by remember { mutableStateOf<Assessment?>(null) }

    when (val current = state) {
        is UiState.Loading -> LoadingState("Memuat instrumen asesmen & rubrik...", modifier)
        is UiState.Error -> ErrorState(message = current.message, modifier = modifier)
        is UiState.Empty -> Unit
        is UiState.Success -> {
            val data = current.data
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
                                text = "Asesmen & Evaluasi PBL",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = if (user.role == UserRole.TEACHER) {
                                    "Panel Guru: Kunci jawaban & penilaian rubrik uraian 0–4 terpisah dari klien murid."
                                } else {
                                    "Pre-test, Latihan Aktivitas 1 & 2, Post-test, Keterampilan, Sikap, dan Proyek Digital."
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

                items(data.assessments, key = { it.id }) { assessment ->
                    AssessmentCard(
                        assessment = assessment,
                        onClick = { selectedAssessment = assessment }
                    )
                }

                selectedAssessment?.let { chosen ->
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Detail Instrumen: ${chosen.title}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = chosen.description,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Keamanan Penilaian: Kunci jawaban pilihan ganda disimpan terpisah pada koleksi khusus guru (assessment_answer_keys) dan tidak dimuat di aplikasi murid.",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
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
                                text = "Penilaian Keterampilan (3 Aspek • Skala 1–4)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "• ${SkillAspect.INQUIRY_AND_DATA_ANALYSIS.title}: ${data.skillAssessment.inquiryScore}/4",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "• ${SkillAspect.CER_SCIENTIFIC_ARGUMENTATION.title}: ${data.skillAssessment.cerScore}/4",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "• ${SkillAspect.CONSERVATION_CAMPAIGN_DESIGN.title}: ${data.skillAssessment.campaignScore}/4",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = data.skillAssessment.feedback,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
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
                                text = "Penilaian Sikap (Skala 1–4)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "• ${AttitudeIndicator.COLLABORATION.title}: ${data.attitudeObservation.collaborationScore}/4",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "• ${AttitudeIndicator.FAITH_AND_PIETY_NATURE_ETHICS.title}: ${data.attitudeObservation.natureEthicsFaithScore}/4",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = data.attitudeObservation.observationNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
                                text = "Rubrik Penilaian Uraian Guru (Skor 0–4)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(8.dp))
                            data.rubricCriteria.forEach { criterion ->
                                Text(
                                    text = "${criterion.label}: ${criterion.descriptor}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "E-LKM & Proyek Kampanye Digital",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${data.digitalProject.title} • Topik: ${data.digitalProject.conservationTopic}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = "Status Rekap Nilai: ${data.grade.predicate} (Pre-Test: ${data.grade.preTestScore ?: "-"}, Latihan 1: ${data.grade.activity1Score ?: "-"})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}
