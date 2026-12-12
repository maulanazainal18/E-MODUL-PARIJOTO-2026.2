package com.example.ui.module

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Copyright
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AssistChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.User
import com.example.ui.common.DemoDataBadge
import com.example.ui.common.ErrorState
import com.example.ui.common.LoadingState
import com.example.ui.common.PrimaryButton
import com.example.ui.common.SecondaryButton
import com.example.ui.common.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModuleHomeScreen(
    user: User,
    onOpenPdfViewer: (String) -> Unit,
    onOpenInteractiveMaterial: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ModuleViewModel = hiltViewModel()
) {
    LaunchedEffect(user.id) {
        viewModel.bindUser(user)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when (val current = state) {
        is UiState.Loading -> LoadingState("Memuat informasi E-Modul Parijoto...", modifier)
        is UiState.Error -> ErrorState(message = current.message, modifier = modifier)
        is UiState.Empty -> Unit
        is UiState.Success -> {
            val data = current.data
            val module = data.module
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(MaterialTheme.shapes.large)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_muria_conservation),
                            contentDescription = "Ilustrasi konservasi hutan pegunungan Muria",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (data.isUsingDemoData) {
                            DemoDataBadge(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = module.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = module.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PrimaryButton(
                            text = "Buka PDF Berizin",
                            onClick = { onOpenPdfViewer(module.pdfStoragePath.orEmpty()) },
                            leadingIcon = Icons.Default.PictureAsPdf,
                            modifier = Modifier.weight(1f),
                            testTag = "open_pdf_viewer_button"
                        )
                        SecondaryButton(
                            text = "Materi Interaktif",
                            onClick = {
                                val firstId = data.contents.firstOrNull()?.id ?: "kp_1_etnosains"
                                onOpenInteractiveMaterial(firstId)
                            },
                            leadingIcon = Icons.Default.TouchApp,
                            modifier = Modifier.weight(1f),
                            testTag = "open_interactive_material_button"
                        )
                    }
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Row(modifier = Modifier.padding(14.dp)) {
                            Icon(imageVector = Icons.Default.Copyright, contentDescription = null)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Atribusi & Hak Cipta Sumber",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${module.attribution.sourceDocumentTitle} • ${module.attribution.authorCredit}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = module.attribution.copyrightNotice,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Struktur Kegiatan Pembelajaran (4 JP • 2 Pertemuan)",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                items(data.contents, key = { it.id }) { unit ->
                    Card(
                        onClick = { onOpenInteractiveMaterial(unit.id) },
                        modifier = Modifier.fillMaxWidth(),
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
                                Text(
                                    text = "Pertemuan ${unit.activityNumber} • ${unit.estimatedMinutes} menit",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                if (unit.isDemoData) {
                                    DemoDataBadge(label = "STRUKTUR PLACEHOLDER")
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = unit.title,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = unit.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                unit.keyTerms.forEach { term ->
                                    AssistChip(
                                        onClick = { onOpenInteractiveMaterial(unit.id) },
                                        label = {
                                            Text(
                                                text = term,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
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
