package com.example

import com.example.domain.model.ActivitySubmission
import com.example.domain.model.Assessment
import com.example.domain.model.AssessmentAttempt
import com.example.domain.model.AssessmentType
import com.example.domain.model.AttitudeObservation
import com.example.domain.model.AttitudeScale
import com.example.domain.model.ClassMember
import com.example.domain.model.DigitalProject
import com.example.domain.model.GradeWeightConfig
import com.example.domain.model.PBLPhaseType
import com.example.domain.model.ProjectRevisionEntry
import com.example.domain.model.SkillAspect
import com.example.domain.model.SkillAssessment
import com.example.domain.model.Stage7ScoringEngine
import com.example.domain.model.StudentReflection
import com.example.domain.model.SubmissionStatus
import com.example.domain.model.UserRole
import com.example.ui.assessment.Stage7RecapBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Stage7EvaluationUnitTest {

    @Test
    fun `skill assessment formula computes exact (score divided by 12) times 100 and rejects out of bounds`() {
        assertEquals(3, SkillAspect.entries.size)
        assertEquals("Keterampilan penyelidikan", SkillAspect.INQUIRY_SKILL.title)
        assertEquals("Rumusan solusi konservasi", SkillAspect.CONSERVATION_SOLUTION.title)
        assertEquals("Sintesis dan kesimpulan", SkillAspect.SYNTHESIS_CONCLUSION.title)

        // (3 + 4 + 3) / 12 * 100 = 83.3
        val avg = Stage7ScoringEngine.computeSkillScorePercent(3, 4, 3)
        assertEquals(83.3, avg, 0.01)

        // (4 + 4 + 4) / 12 * 100 = 100.0
        assertEquals(100.0, Stage7ScoringEngine.computeSkillScorePercent(4, 4, 4), 0.01)

        var threwOutOfRange = false
        try {
            Stage7ScoringEngine.computeSkillScorePercent(5, 3, 3)
        } catch (_: IllegalArgumentException) {
            threwOutOfRange = true
        }
        assertTrue("Skor keterampilan > 4 wajib ditolak", threwOutOfRange)
    }

    @Test
    fun `attitude scale labels match source and unpublished observations stay hidden from students`() {
        assertEquals("Selalu", AttitudeScale.fromScore(4).labelId)
        assertEquals("Sering", AttitudeScale.fromScore(3).labelId)
        assertEquals("Kadang-kadang", AttitudeScale.fromScore(2).labelId)
        assertEquals("Tidak Pernah", AttitudeScale.fromScore(1).labelId)

        val draftObs = AttitudeObservation(
            id = "s1_mod",
            studentId = "s1",
            studentName = "Alya",
            teacherId = "t1",
            classId = "c1",
            collaborationScore = 4,
            natureEthicsFaithScore = 3,
            observationNote = "Masih draf guru",
            published = false
        )

        val studentViewBeforePublish = Stage7RecapBuilder.buildStudentRecap(
            studentId = "s1",
            studentName = "Alya",
            assessments = emptyList(),
            attempts = emptyList(),
            skillAssessment = null,
            attitudeObservation = draftObs,
            submissions = emptyList(),
            digitalProject = null,
            reflection = null,
            gradeRecord = null,
            weightConfig = null,
            viewerRole = UserRole.STUDENT
        )
        assertNull("Observasi sikap draf dilarang tampil ke murid", studentViewBeforePublish.attitudeObservation)

        val teacherViewBeforePublish = Stage7RecapBuilder.buildStudentRecap(
            studentId = "s1",
            studentName = "Alya",
            assessments = emptyList(),
            attempts = emptyList(),
            skillAssessment = null,
            attitudeObservation = draftObs,
            submissions = emptyList(),
            digitalProject = null,
            reflection = null,
            gradeRecord = null,
            weightConfig = null,
            viewerRole = UserRole.TEACHER
        )
        assertEquals(4, teacherViewBeforePublish.attitudeObservation?.collaborationScore)

        val studentViewAfterPublish = Stage7RecapBuilder.buildStudentRecap(
            studentId = "s1",
            studentName = "Alya",
            assessments = emptyList(),
            attempts = emptyList(),
            skillAssessment = null,
            attitudeObservation = draftObs.copy(published = true),
            submissions = emptyList(),
            digitalProject = null,
            reflection = null,
            gradeRecord = null,
            weightConfig = null,
            viewerRole = UserRole.STUDENT
        )
        assertEquals(3, studentViewAfterPublish.attitudeObservation?.natureEthicsFaithScore)
    }

    @Test
    fun `grade weights stay unconfigured by default and compute weighted final grade only when sum equals 100`() {
        val defaultConfig = GradeWeightConfig(
            classId = "c1",
            teacherId = "t1",
            moduleId = "mod1"
        )
        assertFalse(defaultConfig.isValidConfiguration())
        assertNull(
            Stage7ScoringEngine.computeWeightedFinalGrade(
                config = defaultConfig,
                knowledgePercent = 85.0,
                skillPercent = 83.3,
                projectPercent = 90.0,
                attitudePercent = 87.5
            )
        )

        val invalidSumConfig = GradeWeightConfig(
            classId = "c1",
            teacherId = "t1",
            moduleId = "mod1",
            isConfigured = true,
            knowledgeWeightPercent = 40,
            skillWeightPercent = 30,
            projectWeightPercent = 30,
            attitudeWeightPercent = 10
        )
        assertFalse(invalidSumConfig.isValidConfiguration())
        assertNull(
            Stage7ScoringEngine.computeWeightedFinalGrade(
                config = invalidSumConfig,
                knowledgePercent = 80.0,
                skillPercent = 80.0,
                projectPercent = 80.0,
                attitudePercent = 80.0
            )
        )

        val validConfig = GradeWeightConfig(
            classId = "c1",
            teacherId = "t1",
            moduleId = "mod1",
            isConfigured = true,
            knowledgeWeightPercent = 30,
            skillWeightPercent = 25,
            projectWeightPercent = 25,
            attitudeWeightPercent = 20
        )
        assertTrue(validConfig.isValidConfiguration())
        val finalGrade = Stage7ScoringEngine.computeWeightedFinalGrade(
            config = validConfig,
            knowledgePercent = 80.0,
            skillPercent = 84.0,
            projectPercent = 92.0,
            attitudePercent = 87.5
        )
        // (80*30 + 84*25 + 92*25 + 87.5*20) / 100 = (2400 + 2100 + 2300 + 1750) / 100 = 85.5
        assertEquals(85.5, finalGrade ?: 0.0, 0.01)
    }

    @Test
    fun `teacher recap aggregates skills, attitudes, CER status, campaign revisions, reflection, and unconfigured weight status`() {
        val members = listOf(
            ClassMember("s1", "c1", "s1", "t1", "Alya Putri", "alya@sma.sch.id", "001", UserRole.STUDENT)
        )
        val assessments = listOf(
            Assessment("a_pre", "mod1", "c1", "t1", "Pre-Test", AssessmentType.PRE_TEST, "", "", 10, 2, 25),
            Assessment("a_post", "mod1", "c1", "t1", "Post-Test", AssessmentType.POST_TEST, "", "", 10, 2, 25)
        )
        val attempts = listOf(
            AssessmentAttempt("s1_a_pre", "a_pre", "s1", "Alya Putri", "t1", "c1", totalScore = 70, scorePublished = true, status = SubmissionStatus.GRADED),
            AssessmentAttempt("s1_a_post", "a_post", "s1", "Alya Putri", "t1", "c1", totalScore = 90, scorePublished = true, status = SubmissionStatus.GRADED)
        )
        val skills = listOf(
            SkillAssessment(
                id = "s1_mod1", studentId = "s1", studentName = "Alya Putri", teacherId = "t1", classId = "c1",
                inquiryScore = 4, conservationSolutionScore = 3, synthesisConclusionScore = 4,
                totalRawScore = 11, averageScore = 91.7, published = true
            )
        )
        val attitudes = listOf(
            AttitudeObservation(
                id = "s1_mod1", studentId = "s1", studentName = "Alya Putri", teacherId = "t1", classId = "c1",
                collaborationScore = 4, natureEthicsFaithScore = 4, published = false
            )
        )
        val cerSubmissions = listOf(
            ActivitySubmission(
                id = "sub1", studentId = "s1", teacherId = "t1", classId = "c1", moduleId = "mod1",
                phaseType = PBLPhaseType.PRESENTATION, activityId = "act_4_cer_etnosains",
                title = "CER 1: Validasi Etnosains", contentSummary = "Ringkasan", status = SubmissionStatus.GRADED,
                teacherFeedback = "Argumen objektif dan tepat."
            )
        )
        val project = DigitalProject(
            id = "s1_mod1", studentId = "s1", studentName = "Alya Putri", teacherId = "t1", classId = "c1",
            title = "Lestari Parijoto Muria",
            problemStatement = "Penurunan kanopi memicu fotoinhibisi.",
            claimText = "Naungan 60% menjaga turgor sel.",
            evidenceText = "Kepadatan turun dari 125 ke 15/ha.",
            reasoningText = "Fotoinhibisi dan defisit air merusak jaringan.",
            callToAction = "Jaga hutan Muria.",
            captionText = "#LestariParijoto",
            referenceSources = "E-Modul Parijoto",
            status = SubmissionStatus.GRADED,
            score = 94,
            scorePublished = true,
            revisionHistory = listOf(
                ProjectRevisionEntry(1, UserRole.STUDENT, "Alya Putri", "Dikirim Awal", "Kirim kampanye", 1000L),
                ProjectRevisionEntry(2, UserRole.TEACHER, "Ibu Sari", "Permintaan Revisi Guru", "Tambah sumber ornitokori", 2000L),
                ProjectRevisionEntry(3, UserRole.STUDENT, "Alya Putri", "Kirim Revisi", "Diperbarui", 3000L)
            )
        )
        val reflection = StudentReflection(
            id = "s1_mod1", studentId = "s1", teacherId = "t1", classId = "c1", moduleId = "mod1",
            synthesisSummary = "Etnosains selaras dengan fitokimia & ekologi.",
            personalReflection = "Saya memahami kaitan fotoinhibisi dengan kelestarian Parijoto.",
            realActionCommitment = "Mengedukasi komunitas sekitar Muria dan menanam bibit kultur jaringan."
        )

        val rows = Stage7RecapBuilder.buildClassRecap(
            members = members,
            assessments = assessments,
            attempts = attempts,
            skillAssessments = skills,
            attitudeObservations = attitudes,
            submissions = cerSubmissions,
            digitalProjects = listOf(project),
            reflections = listOf(reflection),
            grades = emptyList(),
            weightConfig = null
        )

        assertEquals(1, rows.size)
        val row = rows.first()
        assertEquals(91.7, row.skillAssessment?.averageScore ?: 0.0, 0.01)
        assertTrue(row.cerStatusLabel.contains("Disetujui"))
        assertEquals(94, row.digitalProject?.score)
        assertTrue(row.reflection?.realActionCommitment?.contains("Muria") == true)
        assertTrue(row.revisionHistorySummary.any { it.contains("Permintaan Revisi Guru") })
        assertNull(row.finalNumericGrade)
        assertTrue(row.finalGradeStatusLabel.contains("Belum ditentukan"))
    }
}
