package com.example.ui.module

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.demo.DemoParijotoData
import com.example.ui.common.EmptyState
import com.example.ui.common.ErrorState
import com.example.ui.common.LoadingState
import com.example.ui.common.PrimaryButton
import com.example.ui.common.SecondaryButton
import com.example.ui.common.UiState

@Composable
fun PdfViewerScreen(
    storagePath: String,
    modifier: Modifier = Modifier,
    viewModel: ModuleViewModel = hiltViewModel()
) {
    val effectivePath = storagePath.ifBlank {
        DemoParijotoData.demoModule.pdfStoragePath.orEmpty()
    }
    val pdfState by viewModel.pdfState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(effectivePath) {
        if (effectivePath.isNotBlank()) {
            viewModel.loadLicensedPdf(effectivePath)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Icon(
                    imageVector = Icons.Default.PictureAsPdf,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "PDF Viewer Berizin (Firebase Storage)",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Dokumen sumber: ${DemoParijotoData.demoModuleAttribution.sourceDocumentTitle}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Path Storage: $effectivePath",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = DemoParijotoData.demoModuleAttribution.copyrightNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        when (val state = pdfState) {
            is UiState.Loading -> LoadingState("Menghubungi Firebase Storage untuk tautan PDF berizin...")
            is UiState.Empty -> EmptyState(
                title = state.title,
                message = state.message,
                actionLabel = "Cek Firebase Storage",
                onAction = { viewModel.loadLicensedPdf(effectivePath) }
            )
            is UiState.Error -> {
                ErrorState(
                    message = state.message,
                    onRetry = { viewModel.loadLicensedPdf(effectivePath) }
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Placeholder Hak Cipta Tahap 1",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Teks, gambar, dan ilustrasi asli MODUL WAK JAMIK (4).pdf tidak dibundel ke APK tanpa izin tertulis penulis. Setelah izin terbit dan file PDF diunggah ke Firebase Storage, tombol di bawah akan membuka dokumen berizin secara langsung.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
            is UiState.Success -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Dokumen PDF Berizin Siap Dibuka",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(8.dp))
                        PrimaryButton(
                            text = "Buka Dokumen PDF",
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(Uri.parse(state.data), "application/pdf")
                                    flags = Intent.FLAG_ACTIVITY_NO_HISTORY
                                }
                                runCatching { context.startActivity(intent) }
                            },
                            leadingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "launch_pdf_intent_button"
                        )
                    }
                }
            }
        }

        SecondaryButton(
            text = "Muat Ulang dari Firebase Storage",
            onClick = { viewModel.loadLicensedPdf(effectivePath) },
            leadingIcon = Icons.Default.CloudDownload,
            modifier = Modifier.fillMaxWidth(),
            testTag = "reload_pdf_button"
        )
    }
}
