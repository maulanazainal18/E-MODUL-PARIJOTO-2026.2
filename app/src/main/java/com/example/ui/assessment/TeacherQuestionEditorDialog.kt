package com.example.ui.assessment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.AssessmentAnswerKey
import com.example.domain.model.Question
import com.example.domain.model.QuestionType

private val mcLetters = listOf("A", "B", "C", "D", "E")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeacherQuestionEditorDialog(
    existingQuestion: Question?,
    answerKey: AssessmentAnswerKey?,
    onDismiss: () -> Unit,
    onSave: (
        existingQuestion: Question?,
        type: QuestionType,
        prompt: String,
        topicTag: String,
        options: List<String>,
        mcKey: String?,
        essayRubricText: String,
        essayModelGuide: String?
    ) -> Unit
) {
    var questionType by remember(existingQuestion?.id) {
        mutableStateOf(existingQuestion?.type ?: QuestionType.MULTIPLE_CHOICE)
    }
    var prompt by remember(existingQuestion?.id) {
        mutableStateOf(existingQuestion?.prompt.orEmpty())
    }
    var topicTag by remember(existingQuestion?.id) {
        mutableStateOf(existingQuestion?.topicTag ?: "Keanekaragaman Hayati")
    }
    val optionsState = remember(existingQuestion?.id) {
        mutableStateListOf<String>().apply {
            mcLetters.forEachIndexed { idx, _ ->
                add(existingQuestion?.options?.getOrNull(idx).orEmpty())
            }
        }
    }
    var selectedMcKey by remember(existingQuestion?.id, answerKey?.mcKeys) {
        mutableStateOf(
            existingQuestion?.id?.let { answerKey?.mcKeys?.get(it) } ?: "A"
        )
    }
    var essayRubricText by remember(existingQuestion?.id) {
        mutableStateOf(
            existingQuestion?.essayRubricText
                ?: "Skor 4: Argumen CER lengkap dan akurat; Skor 3: Tepat dengan bukti; Skor 2: Parsial; Skor 1: Awal; Skor 0: Tidak menjawab."
        )
    }
    var essayGuide by remember(existingQuestion?.id, answerKey?.essayModelGuides) {
        mutableStateOf(existingQuestion?.id?.let { answerKey?.essayModelGuides?.get(it) }.orEmpty())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (existingQuestion == null) "Tambah Butir Soal" else "Edit Soal #${existingQuestion.order}")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Jenis Soal",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = questionType == QuestionType.MULTIPLE_CHOICE,
                        onClick = { questionType = QuestionType.MULTIPLE_CHOICE },
                        label = { Text("Pilihan Ganda (A–E)") },
                        modifier = Modifier.testTag("type_mc_chip")
                    )
                    FilterChip(
                        selected = questionType == QuestionType.ESSAY,
                        onClick = { questionType = QuestionType.ESSAY },
                        label = { Text("Uraian (Rubrik 0–4)") },
                        modifier = Modifier.testTag("type_essay_chip")
                    )
                }

                OutlinedTextField(
                    value = topicTag,
                    onValueChange = { topicTag = it },
                    label = { Text("Topik / Indikator") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("Pertanyaan") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("teacher_question_prompt_input")
                )

                if (questionType == QuestionType.MULTIPLE_CHOICE) {
                    mcLetters.forEachIndexed { idx, letter ->
                        OutlinedTextField(
                            value = optionsState[idx],
                            onValueChange = { optionsState[idx] = it },
                            label = { Text("Opsi $letter") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("teacher_option_input_$letter")
                        )
                    }
                    Text(
                        text = "Kunci Jawaban Khusus Guru (disimpan terpisah di assessment_answer_keys):",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        mcLetters.forEach { letter ->
                            FilterChip(
                                selected = selectedMcKey == letter,
                                onClick = { selectedMcKey = letter },
                                label = { Text(letter) },
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("teacher_key_chip_$letter")
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = essayRubricText,
                        onValueChange = { essayRubricText = it },
                        label = { Text("Deskripsi Rubrik Skor 0–4") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = essayGuide,
                        onValueChange = { essayGuide = it },
                        label = { Text("Panduan Jawaban Guru (Khusus Guru)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        existingQuestion,
                        questionType,
                        prompt,
                        topicTag,
                        optionsState.toList(),
                        if (questionType == QuestionType.MULTIPLE_CHOICE) selectedMcKey else null,
                        essayRubricText,
                        if (questionType == QuestionType.ESSAY) essayGuide else null
                    )
                    onDismiss()
                },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("save_teacher_question_button")
            ) {
                Text("Simpan Soal & Kunci")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.padding(end = 4.dp)
            ) {
                Text("Batal")
            }
        }
    )
}
