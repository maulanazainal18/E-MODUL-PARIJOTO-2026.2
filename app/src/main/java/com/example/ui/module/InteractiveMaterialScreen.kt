package com.example.ui.module

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.demo.OriginalModuleContentCatalog
import com.example.domain.model.GlossaryTerm
import com.example.domain.model.ModuleChapterType
import com.example.domain.model.RelatedActivityTarget
import com.example.domain.model.User
import com.example.ui.common.DemoDataBadge
import com.example.ui.common.ErrorState
import com.example.ui.common.LoadingState
import com.example.ui.common.PrimaryButton
import com.example.ui.common.SecondaryButton
import com.example.ui.common.UiState
import kotlinx.coroutines.launch

@Composable
fun InteractiveMaterialScreen(
    user: User,
    initialUnitId: String,
    onContinueToPbl: () -> Unit,
    onContinueToAssessment: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ModuleViewModel = hiltViewModel()
) {
    LaunchedEffect(user.id) {
        viewModel.bindUser(user)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val chapters = OriginalModuleContentCatalog.chapters

    val mappedInitialId = remember(initialUnitId, chapters) {
        when (initialUnitId) {
            "kp_1_etnosains" -> "bab_10_kp1"
            "kp_2_konservasi" -> "bab_11_kp2"
            else -> chapters.firstOrNull { it.id == initialUnitId }?.id ?: chapters.first().id
        }
    }

    var activeChapterId by remember(mappedInitialId) { mutableStateOf(mappedInitialId) }
    var showTocDialog by remember { mutableStateOf(false) }
    var inspectedGlossaryTerm by remember { mutableStateOf<GlossaryTerm?>(null) }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    fun openChapter(chapterId: String) {
        activeChapterId = chapterId
        viewModel.recordLastChapter(chapterId)
        scope.launch {
            listState.animateScrollToItem(0)
        }
    }

    LaunchedEffect(activeChapterId, user.id) {
        viewModel.recordLastChapter(activeChapterId)
    }

    when (val current = state) {
        is UiState.Loading -> LoadingState("Memuat materi digital interaktif E-Modul Parijoto...", modifier)
        is UiState.Error -> ErrorState(message = current.message, modifier = modifier)
        is UiState.Empty -> Unit
        is UiState.Success -> {
            val data = current.data
            val module = data.module
            val progress = data.readingProgress
            val completedIds = progress.completedChapterIds.toSet()
            val activeIndex = chapters.indexOfFirst { it.id == activeChapterId }.coerceAtLeast(0)
            val activeChapter = chapters[activeIndex]
            val isCompleted = activeChapter.id in completedIds
            val progressPercent = progress.progressPercent(chapters.size)

            LazyColumn(
                state = listState,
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
                                text = "Materi Digital Interaktif",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = module.attribution.sourceDocumentTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DemoDataBadge(label = "KONTEN ORISINAL")
                    }
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Progres Baca: ${completedIds.size}/${chapters.size} Bagian",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = "$progressPercent%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (progressPercent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showTocDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("toc_open_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Daftar Isi")
                                }
                                OutlinedButton(
                                    onClick = { openChapter("bab_08_glosarium") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("quick_glossary_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Spellcheck,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Glosarium")
                                }
                            }
                        }
                    }
                }

                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(chapters, key = { it.id }) { chapter ->
                            val done = chapter.id in completedIds
                            FilterChip(
                                selected = chapter.id == activeChapter.id,
                                onClick = { openChapter(chapter.id) },
                                leadingIcon = if (done) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Bab selesai",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                label = { Text("${chapter.type.order}. ${chapter.type.shortTitle}") },
                                modifier = Modifier.testTag("chapter_chip_${chapter.id}")
                            )
                        }
                    }
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Bagian ${activeChapter.type.order} dari ${chapters.size}",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = "~${activeChapter.estimatedMinutes} menit",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            Text(
                                text = activeChapter.title,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = activeChapter.subtitle,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                items(activeChapter.paragraphs) { paragraph ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = paragraph,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                if (activeChapter.highlights.isNotEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Poin Penting Bagian Ini",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                activeChapter.highlights.forEach { point ->
                                    Text(
                                        text = "• $point",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }

                activeChapter.separationCallout?.let { callout ->
                    item {
                        CulturalVsScientificCard(callout = callout)
                    }
                }

                activeChapter.illustration?.let { credit ->
                    item {
                        IllustrationCreditCard(credit = credit)
                    }
                }

                when (activeChapter.type) {
                    ModuleChapterType.GLOSSARY -> {
                        item {
                            InteractiveGlossaryDirectory(
                                terms = OriginalModuleContentCatalog.glossaryTerms,
                                onSelectTerm = { term -> inspectedGlossaryTerm = term }
                            )
                        }
                    }
                    ModuleChapterType.CONCEPT_MAP -> {
                        item {
                            ConceptMapSection(
                                nodes = OriginalModuleContentCatalog.conceptMapNodes,
                                onNavigateToChapter = { targetId -> openChapter(targetId) }
                            )
                        }
                    }
                    ModuleChapterType.SUMMARY -> {
                        item { ScientificReferencesCard() }
                    }
                    ModuleChapterType.PRACTICE_REFLECTION -> {
                        item { PracticeAndReflectionSection() }
                    }
                    else -> Unit
                }

                if (activeChapter.keyTermIds.isNotEmpty() &&
                    activeChapter.type != ModuleChapterType.GLOSSARY
                ) {
                    item {
                        TappableGlossaryChipsRow(
                            keyTermIds = activeChapter.keyTermIds,
                            onSelectTerm = { term -> inspectedGlossaryTerm = term }
                        )
                    }
                }

                item {
                    SecondaryButton(
                        text = if (isCompleted) "Materi Ditandai Selesai ✓" else "Tandai Materi Selesai",
                        onClick = {
                            viewModel.toggleChapterCompleted(activeChapter.id, !isCompleted)
                        },
                        leadingIcon = if (isCompleted) {
                            Icons.Default.CheckCircle
                        } else {
                            Icons.Default.RadioButtonUnchecked
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "mark_chapter_complete_button"
                    )
                }

                item {
                    when (activeChapter.relatedTarget) {
                        RelatedActivityTarget.PBL_FLOW -> {
                            PrimaryButton(
                                text = activeChapter.relatedActivityLabel ?: "Lanjut ke Aktivitas PBL",
                                onClick = onContinueToPbl,
                                leadingIcon = Icons.Default.Science,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "chapter_to_pbl_button"
                            )
                        }
                        RelatedActivityTarget.ASSESSMENT -> {
                            PrimaryButton(
                                text = activeChapter.relatedActivityLabel ?: "Buka Asesmen Resmi",
                                onClick = onContinueToAssessment,
                                leadingIcon = Icons.Default.Science,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "chapter_to_assessment_button"
                            )
                        }
                        RelatedActivityTarget.NONE -> {
                            OutlinedButton(
                                onClick = onContinueToPbl,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("interactive_to_pbl_button")
                            ) {
                                Text("Lanjut ke Aktivitas PBL Terkait")
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (activeIndex > 0) openChapter(chapters[activeIndex - 1].id)
                            },
                            enabled = activeIndex > 0,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("prev_chapter_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.NavigateBefore,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Bab Sebelumnya")
                        }
                        OutlinedButton(
                            onClick = {
                                if (activeIndex < chapters.lastIndex) {
                                    openChapter(chapters[activeIndex + 1].id)
                                }
                            },
                            enabled = activeIndex < chapters.lastIndex,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("next_chapter_button")
                        ) {
                            Text("Bab Berikutnya")
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                                contentDescription = null
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }

            if (showTocDialog) {
                TableOfContentsDialog(
                    chapters = chapters,
                    activeChapterId = activeChapter.id,
                    completedChapterIds = completedIds,
                    onSelectChapter = { openChapter(it) },
                    onDismiss = { showTocDialog = false }
                )
            }

            inspectedGlossaryTerm?.let { term ->
                GlossaryTermDialog(
                    term = term,
                    onJumpToChapter = { targetId -> openChapter(targetId) },
                    onDismiss = { inspectedGlossaryTerm = null }
                )
            }
        }
    }
}
