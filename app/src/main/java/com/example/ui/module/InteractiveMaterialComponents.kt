package com.example.ui.module

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.demo.OriginalModuleContentCatalog
import com.example.domain.model.ConceptMapNode
import com.example.domain.model.CulturalVsScientificCallout
import com.example.domain.model.GlossaryTerm
import com.example.domain.model.IllustrationCredit
import com.example.domain.model.ModuleChapter

@Composable
fun TableOfContentsDialog(
    chapters: List<ModuleChapter>,
    activeChapterId: String,
    completedChapterIds: Set<String>,
    onSelectChapter: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Daftar Isi E-Modul (13 Bagian)",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                chapters.forEach { chapter ->
                    val isDone = chapter.id in completedChapterIds
                    val isActive = chapter.id == activeChapterId
                    Card(
                        onClick = {
                            onSelectChapter(chapter.id)
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("toc_item_${chapter.id}"),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isActive) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isDone) {
                                    Icons.Default.CheckCircle
                                } else {
                                    Icons.Default.RadioButtonUnchecked
                                },
                                contentDescription = if (isDone) "Sudah selesai" else "Belum selesai",
                                tint = if (isDone) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = chapter.title,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = "${chapter.estimatedMinutes} menit",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("toc_close_button")
            ) {
                Text("Tutup")
            }
        }
    )
}

@Composable
fun GlossaryTermDialog(
    term: GlossaryTerm,
    onJumpToChapter: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = term.term,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = term.shortDefinition,
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Konteks Biologi & Etnosains Parijoto",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = term.scientificContext,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onJumpToChapter(term.relatedChapterId)
                    onDismiss()
                },
                modifier = Modifier.testTag("glossary_goto_chapter_button")
            ) {
                Text("Buka Bab Terkait")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("glossary_close_button")
            ) {
                Text("Tutup")
            }
        }
    )
}

@Composable
fun CulturalVsScientificCard(callout: CulturalVsScientificCallout) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("callout_traditional_card"),
            color = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = callout.traditionalContextTitle,
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = callout.traditionalContextText,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("callout_scientific_card"),
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Science,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = callout.scientificEvidenceTitle,
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = callout.scientificEvidenceText,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            shape = MaterialTheme.shapes.small
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = callout.nonMedicalDisclaimer,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun IllustrationCreditCard(credit: IllustrationCredit) {
    val drawableRes = when (credit.drawableKey) {
        "img_parijoto_hero" -> R.drawable.img_parijoto_hero
        "img_muria_conservation" -> R.drawable.img_muria_conservation
        else -> R.drawable.ic_parijoto_emblem
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("illustration_credit_card"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = credit.caption,
                contentScale = if (credit.drawableKey == "ic_parijoto_emblem") {
                    ContentScale.Fit
                } else {
                    ContentScale.Crop
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(MaterialTheme.shapes.medium)
            )
            Text(
                text = credit.title,
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = credit.caption,
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = credit.attributionText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun InteractiveGlossaryDirectory(
    terms: List<GlossaryTerm>,
    onSelectTerm: (GlossaryTerm) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(terms, query) {
        val clean = query.trim().lowercase()
        if (clean.isEmpty()) terms
        else terms.filter {
            it.term.lowercase().contains(clean) ||
                it.shortDefinition.lowercase().contains(clean) ||
                it.scientificContext.lowercase().contains(clean)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Cari istilah Biologi / Etnosains") },
            leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("glossary_search_input")
        )

        filtered.forEach { term ->
            Card(
                onClick = { onSelectTerm(term) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("glossary_card_${term.id}"),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = term.term,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = term.shortDefinition,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
fun ConceptMapSection(
    nodes: List<ConceptMapNode>,
    onNavigateToChapter: (String) -> Unit
) {
    var selectedNode by remember { mutableStateOf(nodes.firstOrNull()) }
    val lineColor = MaterialTheme.colorScheme.primary
    val branchColor = MaterialTheme.colorScheme.tertiary
    val nodeFillColor = MaterialTheme.colorScheme.primaryContainer
    val nodeStrokeColor = MaterialTheme.colorScheme.primary

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("concept_map_canvas_card"),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AccountTree,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Diagram Alur Konsep Parijoto",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Spacer(Modifier.height(8.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val pBiodiv = Offset(w * 0.14f, h * 0.50f)
                    val pParijoto = Offset(w * 0.36f, h * 0.50f)
                    val pEtno = Offset(w * 0.58f, h * 0.25f)
                    val pEko = Offset(w * 0.58f, h * 0.75f)
                    val pKons = Offset(w * 0.80f, h * 0.50f)
                    val pRef = Offset(w * 0.93f, h * 0.50f)

                    drawLine(lineColor, pBiodiv, pParijoto, strokeWidth = 5f, cap = StrokeCap.Round)
                    drawLine(branchColor, pParijoto, pEtno, strokeWidth = 5f, cap = StrokeCap.Round)
                    drawLine(lineColor, pParijoto, pEko, strokeWidth = 5f, cap = StrokeCap.Round)
                    drawLine(branchColor, pEtno, pKons, strokeWidth = 5f, cap = StrokeCap.Round)
                    drawLine(lineColor, pEko, pKons, strokeWidth = 5f, cap = StrokeCap.Round)
                    drawLine(lineColor, pKons, pRef, strokeWidth = 5f, cap = StrokeCap.Round)

                    listOf(pBiodiv, pParijoto, pEtno, pEko, pKons, pRef).forEach { center ->
                        drawCircle(color = nodeFillColor, radius = 18f, center = center)
                        drawCircle(
                            color = nodeStrokeColor,
                            radius = 18f,
                            center = center,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f)
                        )
                    }
                }
                Text(
                    text = "Ketuk simpul konsep di bawah untuk meninjau keterkaitan topik dan langsung menuju bab pembelajaran.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        nodes.forEach { node ->
            val active = selectedNode?.id == node.id
            Card(
                onClick = { selectedNode = node },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("concept_node_${node.id}"),
                colors = CardDefaults.cardColors(
                    containerColor = if (active) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    }
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = node.category,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        TextButton(
                            onClick = { onNavigateToChapter(node.targetChapterId) },
                            modifier = Modifier.testTag("concept_jump_${node.id}")
                        ) {
                            Text("Buka Bab")
                        }
                    }
                    Text(text = node.title, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = node.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun PracticeAndReflectionSection() {
    val selectedAnswers = remember { mutableStateMapOf<String, Int>() }
    var reflectionNote by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = "Latihan Pemahaman Orisinal (Non-Ujian)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )

        OriginalModuleContentCatalog.practiceQuestions.forEachIndexed { index, item ->
            val picked = selectedAnswers[item.id]
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("practice_question_${item.id}"),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Pertanyaan ${index + 1}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = item.prompt,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    item.options.forEachIndexed { optIndex, label ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = picked == optIndex,
                                onClick = { selectedAnswers[item.id] = optIndex }
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (picked != null) {
                        val isCorrect = picked == item.correctIndex
                        Surface(
                            color = if (isCorrect) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.tertiaryContainer
                            },
                            shape = MaterialTheme.shapes.small
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = if (isCorrect) "Tepat!" else "Perlu Ditinjau Lagi",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = item.explanation,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Refleksi Diri Belajar",
                    style = MaterialTheme.typography.titleSmall
                )
                OutlinedTextField(
                    value = reflectionNote,
                    onValueChange = { reflectionNote = it },
                    label = { Text("Apa komitmen nyata Anda menjaga Parijoto dan ekosistem Muria?") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("interactive_reflection_input")
                )
                Text(
                    text = "Catatan ini membantu persiapan refleksi kelompok pada Fase 5 PBL dan refleksi akhir modul.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        ScientificReferencesCard()
    }
}

@Composable
fun ScientificReferencesCard() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("scientific_references_card"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.LibraryBooks,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Referensi Ilmiah & Atribusi Sumber",
                    style = MaterialTheme.typography.titleSmall
                )
            }
            OriginalModuleContentCatalog.scientificReferences.forEach { ref ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = ref.topicArea,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = ref.citation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TappableGlossaryChipsRow(
    keyTermIds: List<String>,
    onSelectTerm: (GlossaryTerm) -> Unit
) {
    val resolvedTerms = remember(keyTermIds) {
        OriginalModuleContentCatalog.glossaryTerms.filter { it.id in keyTermIds }
    }
    if (resolvedTerms.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Glosarium Bab Ini (Ketuk Istilah)",
                style = MaterialTheme.typography.titleSmall
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            resolvedTerms.forEach { term ->
                AssistChip(
                    onClick = { onSelectTerm(term) },
                    label = { Text(term.term) },
                    modifier = Modifier.testTag("chip_glossary_${term.id}")
                )
            }
        }
    }
}
