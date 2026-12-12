package com.example.ui.module

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.demo.DemoParijotoData
import com.example.domain.model.PdfAccessDecision
import com.example.domain.model.User
import com.example.ui.common.ErrorState
import com.example.ui.common.LoadingState
import com.example.ui.common.PrimaryButton
import com.example.ui.common.SecondaryButton
import com.example.ui.common.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PdfViewerScreen(
    user: User,
    storagePath: String,
    onOpenInteractiveMaterial: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ModuleViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val effectivePath = storagePath.ifBlank {
        DemoParijotoData.demoModule.pdfStoragePath.orEmpty()
    }

    LaunchedEffect(user.id) {
        viewModel.bindUser(user)
    }

    val homeState by viewModel.uiState.collectAsStateWithLifecycle()
    val pdfState by viewModel.pdfViewerState.collectAsStateWithLifecycle()

    LaunchedEffect(homeState, effectivePath) {
        if (homeState is UiState.Success && pdfState is PdfViewerUiState.Idle) {
            viewModel.loadLicensedPdf(context.cacheDir, effectivePath)
        }
    }

    when (val currentHome = homeState) {
        is UiState.Loading -> LoadingState("Memverifikasi izin akses kelas & hak cipta PDF...", modifier)
        is UiState.Error -> ErrorState(message = currentHome.message, modifier = modifier)
        is UiState.Empty -> Unit
        is UiState.Success -> {
            val data = currentHome.data
            val module = data.module
            val savedBookmarkPage = data.readingProgress.lastPdfPage
            val savedTotalPages = data.readingProgress.totalPdfPages

            Column(
                modifier = modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Pembaca PDF Berizin Dalam Aplikasi",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Sumber: ${module.attribution.sourceDocumentTitle} • ${module.attribution.authorCredit}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = module.attribution.copyrightNotice,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (savedTotalPages > 0) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bookmark,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Penanda halaman terakhir: Hal. ${savedBookmarkPage + 1} dari $savedTotalPages",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }

                        if (data.userClasses.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Pilih Kelas untuk Verifikasi Akses:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                data.userClasses.forEach { room ->
                                    FilterChip(
                                        selected = room.id == data.selectedClassId,
                                        onClick = {
                                            viewModel.selectClassForModule(room.id)
                                            viewModel.loadLicensedPdf(context.cacheDir, effectivePath)
                                        },
                                        label = { Text(room.name) },
                                        modifier = Modifier.testTag("pdf_class_chip_${room.id}")
                                    )
                                }
                            }
                        }
                    }
                }

                when (val viewer = pdfState) {
                    is PdfViewerUiState.Idle -> {
                        LoadingState("Menyiapkan pemeriksaan akses PDF...")
                    }
                    is PdfViewerUiState.AccessDenied -> {
                        val denied = viewer.decision
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pdf_access_denied_card"),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary)
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = "Akses PDF terkunci",
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = denied.reasonTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = denied.reasonMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Perlindungan Hak Cipta & Akses Kelas: Aplikasi tidak mengunduh berkas dari Firebase Storage selama izin kelas atau izin tertulis pemegang hak cipta belum terpenuhi.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Spacer(Modifier.height(14.dp))
                                PrimaryButton(
                                    text = "Buka Materi Digital Interaktif",
                                    onClick = {
                                        onOpenInteractiveMaterial(data.readingProgress.lastChapterId)
                                    },
                                    leadingIcon = Icons.AutoMirrored.Filled.MenuBook,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "pdf_denied_to_interactive_button"
                                )
                                Spacer(Modifier.height(8.dp))
                                SecondaryButton(
                                    text = "Periksa Ulang Izin Akses",
                                    onClick = { viewModel.loadLicensedPdf(context.cacheDir, effectivePath) },
                                    leadingIcon = Icons.Default.Refresh,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "pdf_recheck_permission_button"
                                )
                            }
                        }
                    }
                    is PdfViewerUiState.Downloading -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CloudDownload,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Mengunduh PDF Berizin (${viewer.className})",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                LinearProgressIndicator(
                                    progress = { (viewer.progressPercent / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "${viewer.progressPercent}% selesai",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    is PdfViewerUiState.Error -> {
                        ErrorState(
                            message = viewer.message,
                            onRetry = { viewModel.loadLicensedPdf(context.cacheDir, effectivePath) }
                        )
                    }
                    is PdfViewerUiState.Ready -> {
                        InAppPdfRendererViewport(
                            file = viewer.file,
                            pageCount = viewer.pageCount,
                            currentPage = viewer.currentPage,
                            className = viewer.className,
                            savedBookmarkPage = savedBookmarkPage,
                            onPageSelected = { pageIndex ->
                                viewModel.onPdfPageSelected(pageIndex, viewer.pageCount)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InAppPdfRendererViewport(
    file: File,
    pageCount: Int,
    currentPage: Int,
    className: String,
    savedBookmarkPage: Int,
    onPageSelected: (Int) -> Unit
) {
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var pageInput by remember { mutableStateOf((currentPage + 1).toString()) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val rendererHolder = remember(file) {
        runCatching {
            val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            fd to PdfRenderer(fd)
        }.getOrNull()
    }

    DisposableEffect(rendererHolder) {
        onDispose {
            renderedBitmap = null
            runCatching { rendererHolder?.second?.close() }
            runCatching { rendererHolder?.first?.close() }
        }
    }

    LaunchedEffect(rendererHolder, currentPage) {
        val renderer = rendererHolder?.second ?: return@LaunchedEffect
        val safePage = currentPage.coerceIn(0, (renderer.pageCount - 1).coerceAtLeast(0))
        val bmp = withContext(Dispatchers.IO) {
            renderer.openPage(safePage).use { page ->
                val targetWidth = (page.width * 2).coerceIn(720, 1800)
                val targetHeight = ((targetWidth.toFloat() / page.width.coerceAtLeast(1)) * page.height)
                    .roundToInt()
                    .coerceAtLeast(1)
                Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888).apply {
                    Canvas(this).drawColor(Color.WHITE)
                    page.render(this, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                }
            }
        }
        renderedBitmap = bmp
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Akses Kelas: $className",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                AssistChip(
                    onClick = {
                        pageInput = (currentPage + 1).toString()
                        showJumpDialog = true
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Lompat atau cari nomor halaman",
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    label = { Text("Hal. ${currentPage + 1}/$pageCount") },
                    modifier = Modifier.testTag("pdf_jump_page_chip")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            zoomScale = (zoomScale - 0.35f).coerceAtLeast(1f)
                            if (zoomScale <= 1.05f) {
                                offsetX = 0f
                                offsetY = 0f
                            }
                        },
                        enabled = zoomScale > 1f,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("pdf_zoom_out_button")
                    ) {
                        Icon(imageVector = Icons.Default.ZoomOut, contentDescription = "Perkecil halaman PDF")
                    }
                    Text(
                        text = "${(zoomScale * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium
                    )
                    IconButton(
                        onClick = { zoomScale = (zoomScale + 0.35f).coerceAtMost(3.5f) },
                        enabled = zoomScale < 3.5f,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("pdf_zoom_in_button")
                    ) {
                        Icon(imageVector = Icons.Default.ZoomIn, contentDescription = "Perbesar halaman PDF")
                    }
                    TextButton(
                        onClick = {
                            zoomScale = 1f
                            offsetX = 0f
                            offsetY = 0f
                        },
                        modifier = Modifier.testTag("pdf_zoom_reset_button")
                    ) {
                        Text("Reset")
                    }
                }

                if (savedBookmarkPage in 0 until pageCount && savedBookmarkPage != currentPage) {
                    TextButton(
                        onClick = { onPageSelected(savedBookmarkPage) },
                        modifier = Modifier.testTag("pdf_goto_bookmark_button")
                    ) {
                        Text("Ke Penanda (${savedBookmarkPage + 1})")
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 380.dp, max = 560.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .pointerInput(currentPage) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (zoomScale * zoom).coerceIn(1f, 3.5f)
                            zoomScale = newScale
                            if (newScale > 1f) {
                                offsetX = (offsetX + pan.x).coerceIn(-600f, 600f)
                                offsetY = (offsetY + pan.y).coerceIn(-800f, 800f)
                            } else {
                                offsetX = 0f
                                offsetY = 0f
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                val bmp = renderedBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Halaman ${currentPage + 1} dari dokumen PDF berizin",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = zoomScale,
                                scaleY = zoomScale,
                                translationX = offsetX,
                                translationY = offsetY
                            )
                    )
                } else {
                    Text(
                        text = "Merender halaman ${currentPage + 1}...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (pageCount > 1) {
                Slider(
                    value = currentPage.toFloat(),
                    onValueChange = { value -> onPageSelected(value.roundToInt()) },
                    valueRange = 0f..(pageCount - 1).toFloat(),
                    steps = (pageCount - 2).coerceAtLeast(0),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { if (currentPage > 0) onPageSelected(currentPage - 1) },
                    enabled = currentPage > 0,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("pdf_prev_page_button"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.NavigateBefore,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Sebelumnya")
                }
                OutlinedButton(
                    onClick = { if (currentPage < pageCount - 1) onPageSelected(currentPage + 1) },
                    enabled = currentPage < pageCount - 1,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("pdf_next_page_button"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text("Berikutnya")
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                        contentDescription = null
                    )
                }
            }
        }
    }

    if (showJumpDialog) {
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text("Cari / Lompat Halaman") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Masukkan nomor halaman (1 – $pageCount). Mesin bawaan Android PdfRenderer mendukung navigasi halaman langsung (pencarian teks isi PDF memerlukan pengindeks teks eksternal).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = pageInput,
                        onValueChange = { raw -> pageInput = raw.filter { it.isDigit() } },
                        label = { Text("Nomor halaman") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pdf_jump_page_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val target = pageInput.toIntOrNull()
                        if (target != null && target in 1..pageCount) {
                            onPageSelected(target - 1)
                        }
                        showJumpDialog = false
                    },
                    modifier = Modifier.testTag("pdf_jump_confirm_button")
                ) {
                    Text("Buka Halaman")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}
