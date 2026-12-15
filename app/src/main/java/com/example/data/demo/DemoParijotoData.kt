package com.example.data.demo

import com.example.domain.model.ActivityType
import com.example.domain.model.Assessment
import com.example.domain.model.AssessmentType
import com.example.domain.model.AttitudeObservation
import com.example.domain.model.ClassMember
import com.example.domain.model.ClassRoom
import com.example.domain.model.ContentFormat
import com.example.domain.model.DigitalProject
import com.example.domain.model.EssayRubricCriterion
import com.example.domain.model.Grade
import com.example.domain.model.GroupTask
import com.example.domain.model.GroupTaskStatus
import com.example.domain.model.Module
import com.example.domain.model.ModuleContent
import com.example.domain.model.PBLActivity
import com.example.domain.model.PBLPhase
import com.example.domain.model.PBLPhaseStatus
import com.example.domain.model.PBLPhaseType
import com.example.domain.model.PBLProgress
import com.example.domain.model.Question
import com.example.domain.model.QuestionType
import com.example.domain.model.School
import com.example.domain.model.SkillAssessment
import com.example.domain.model.SourceAttribution
import com.example.domain.model.StudyGroup
import com.example.domain.model.SubmissionStatus
import com.example.domain.model.UserRole

/**
 * Data demonstrasi terstruktur untuk pratinjau UI Guru dan Murid pada Tahap 1.
 * ATURAN HAK CIPTA:
 * - Tidak menyalin isi teks lengkap, gambar, atau soal dari PDF sumber MODUL WAK JAMIK (4).pdf.
 * - Hanya menyediakan kerangka topik pembelajaran, struktur 5 fase PBL, dan struktur asesmen sebagai data demonstrasi.
 */
object DemoParijotoData {

    val demoSchool = School(
        id = "demo_school_sma",
        name = "SMA Negeri Mitra Muria (Data Demonstrasi)",
        npsn = "20317490",
        regency = "Kabupaten Kudus, Jawa Tengah",
        academicYear = "2026/2027"
    )

    val demoModuleAttribution = SourceAttribution(
        sourceDocumentTitle = "MODUL WAK JAMIK (4).pdf",
        authorCredit = "Penyusun E-Modul Etnosains Parijoto (Atribusi Penulis Dipertahankan)",
        copyrightNotice = "Konten penuh modul & naskah PDF memerlukan izin tertulis penulis sebelum unggah produksi ke Firebase Storage.",
        hasWrittenPermission = false
    )

    val demoModule = Module(
        id = "modul_parijoto_fase_e",
        schoolId = demoSchool.id,
        title = "Keanekaragaman Hayati: Eksplorasi Etnosains Parijoto",
        subtitle = "Biologi SMA Kelas X Fase E • Problem Based Learning (4 JP / 2 Pertemuan)",
        subject = "Biologi",
        gradeLevel = "Kelas X",
        fase = "Fase E",
        totalJp = 4,
        jpMinutesEach = 45,
        meetingsCount = 2,
        pdfStoragePath = "modules/modul_parijoto_fase_e/MODUL_WAK_JAMIK_LICENSED.pdf",
        attribution = demoModuleAttribution,
        learningUnits = listOf(
            ModuleContent(
                id = "kp_1_etnosains",
                moduleId = "modul_parijoto_fase_e",
                activityNumber = 1,
                title = "Kegiatan Pembelajaran 1: Etnosains Parijoto (Pengetahuan Lokal dan Ilmiah)",
                summary = "Kerangka topik yang menghubungkan kearifan lokal mitoni/mapati di lereng Muria dengan keanekaragaman hayati gen-jenis-ekosistem serta senyawa bioaktif Medinilla speciosa.",
                format = ContentFormat.INTERACTIVE_DIGITAL,
                keyTopics = listOf(
                    "Keanekaragaman hayati tingkat gen, jenis, dan ekosistem",
                    "Taksonomi dan morfologi Parijoto (Medinilla speciosa)",
                    "Etnosains tradisi mitoni dan mapati masyarakat Muria",
                    "Senyawa bioaktif: β-sitosterol, flavonoid, saponin, dan tanin"
                ),
                keyTerms = listOf("Medinilla speciosa", "Etnosains", "β-sitosterol", "Flavonoid", "Saponin", "Tanin"),
                storagePath = "modules/modul_parijoto_fase_e/kp1_licensed.pdf",
                estimatedMinutes = 90,
                hasWrittenPermission = false,
                isDemoData = true
            ),
            ModuleContent(
                id = "kp_2_konservasi",
                moduleId = "modul_parijoto_fase_e",
                activityNumber = 2,
                title = "Kegiatan Pembelajaran 2: Pemanfaatan dan Konservasi Parijoto",
                summary = "Kerangka ekofisiologi dan konservasi: bioprospeksi, paradoks konservasi, dampak deforestasi terhadap mikroklimat, kultur jaringan, Indikasi Geografis, dan ornitokori.",
                format = ContentFormat.INTERACTIVE_DIGITAL,
                keyTopics = listOf(
                    "Bioprospeksi dan paradoks konservasi sumber daya hayati",
                    "Deforestasi, perubahan mikroklimat, dan tutupan kanopi",
                    "Respons fisiologis: fotoinhibisi, transpirasi, tekanan turgor, plasmolisis, desikasi",
                    "Konservasi in-situ & ex-situ, totipotensi, kultur jaringan, Indikasi Geografis, dan ornitokori"
                ),
                keyTerms = listOf("Bioprospeksi", "Fotoinhibisi", "Tekanan Turgor", "Plasmolisis", "Totipotensi", "Ornitokori", "Indikasi Geografis"),
                storagePath = "modules/modul_parijoto_fase_e/kp2_licensed.pdf",
                estimatedMinutes = 90,
                hasWrittenPermission = false,
                isDemoData = true
            )
        ),
        isDemoData = true
    )

    val demoPblPhases: List<PBLPhase> = listOf(
        PBLPhase(
            id = "pbl_1",
            moduleId = demoModule.id,
            phaseType = PBLPhaseType.ORIENTATION,
            order = 1,
            title = PBLPhaseType.ORIENTATION.title,
            description = PBLPhaseType.ORIENTATION.summary,
            learningObjectives = listOf(
                "Mengidentifikasi isu ekologis dan kultural Parijoto di kawasan Pegunungan Muria",
                "Menghubungkan tradisi mitoni/mapati dengan konsep keanekaragaman hayati dan metabolit sekunder"
            ),
            activities = listOf(
                PBLActivity(
                    id = "act_1_1",
                    phaseType = PBLPhaseType.ORIENTATION,
                    title = "Telaah Narasi Permasalahan Parijoto",
                    instruction = "Amati studi kasus penurunan populasi alami Parijoto akibat permintaan bioprospeksi dan alih fungsi lahan (placeholder terstruktur).",
                    activityType = ActivityType.PROBLEM_ORIENTATION,
                    groupActivity = false,
                    deliverableLabel = "Daftar Rumusan Masalah Awal",
                    completed = true
                ),
                PBLActivity(
                    id = "act_1_2",
                    phaseType = PBLPhaseType.ORIENTATION,
                    title = "Eksplorasi Fenomena Etnosains Lokal",
                    instruction = "Petakan hubungan pengetahuan lokal mitoni/mapati dengan kandungan β-sitosterol, flavonoid, saponin, dan tanin.",
                    activityType = ActivityType.ETHNOSCIENCE_OBSERVATION,
                    groupActivity = true,
                    deliverableLabel = "Tabel Matriks Etnosains–Biologi",
                    completed = true
                )
            ),
            requiredDeliverable = "Rumusan Masalah & Matriks Etnosains (E-LKM Fase 1)",
            status = PBLPhaseStatus.APPROVED,
            isDemoData = true
        ),
        PBLPhase(
            id = "pbl_2",
            moduleId = demoModule.id,
            phaseType = PBLPhaseType.ORGANIZATION,
            order = 2,
            title = PBLPhaseType.ORGANIZATION.title,
            description = PBLPhaseType.ORGANIZATION.summary,
            learningObjectives = listOf(
                "Membentuk kelompok belajar heterogen dan membagi peran penyelidikan",
                "Menyusun pertanyaan penyelidikan terfokus serta rencana kerja 2 pertemuan"
            ),
            activities = listOf(
                PBLActivity(
                    id = "act_2_1",
                    phaseType = PBLPhaseType.ORGANIZATION,
                    title = "Pembentukan Kelompok & Pembagian Tugas",
                    instruction = "Tetapkan koordinator, analis data mikroklimat, penelaah etnosains, dan perancang kampanye konservasi.",
                    activityType = ActivityType.GROUP_PLANNING,
                    groupActivity = true,
                    deliverableLabel = "Struktur Peran Kelompok",
                    completed = true
                ),
                PBLActivity(
                    id = "act_2_2",
                    phaseType = PBLPhaseType.ORGANIZATION,
                    title = "Pertanyaan Penyelidikan & Rencana Kerja",
                    instruction = "Rumuskan hipotesis awal mengenai tutupan kanopi, kelembapan udara, dan mekanisme penyebaran ornitokori.",
                    activityType = ActivityType.GROUP_PLANNING,
                    groupActivity = true,
                    deliverableLabel = "Jadwal & Rencana Kerja Kelompok",
                    completed = false
                )
            ),
            requiredDeliverable = "Dokumen Rencana Kerja & Pertanyaan Penyelidikan",
            status = PBLPhaseStatus.IN_PROGRESS,
            isDemoData = true
        ),
        PBLPhase(
            id = "pbl_3",
            moduleId = demoModule.id,
            phaseType = PBLPhaseType.INVESTIGATION,
            order = 3,
            title = PBLPhaseType.INVESTIGATION.title,
            description = PBLPhaseType.INVESTIGATION.summary,
            learningObjectives = listOf(
                "Menganalisis data kuantitatif tutupan kanopi, kelembapan mikro, dan kepadatan populasi Medinilla speciosa",
                "Mengevaluasi validitas bukti ilmiah terkait fotoinhibisi, transpirasi, tekanan turgor, plasmolisis, dan desikasi"
            ),
            activities = listOf(
                PBLActivity(
                    id = "act_3_1",
                    phaseType = PBLPhaseType.INVESTIGATION,
                    title = "Analisis Data Kuantitatif Mikroklimat",
                    instruction = "Interpretasikan tren penurunan populasi Parijoto saat tutupan kanopi berkurang dan cekaman cahaya memicu fotoinhibisi serta desikasi.",
                    activityType = ActivityType.QUANTITATIVE_ANALYSIS,
                    groupActivity = true,
                    deliverableLabel = "Lembar Interpretasi Grafik & Tabel",
                    completed = false
                ),
                PBLActivity(
                    id = "act_3_2",
                    phaseType = PBLPhaseType.INVESTIGATION,
                    title = "Evaluasi Validitas Bukti Ilmiah",
                    instruction = "Bandingkan klaim tradisional dengan bukti fitokimia dan fisiologi tumbuhan dari literatur terverifikasi.",
                    activityType = ActivityType.EVIDENCE_EVALUATION,
                    groupActivity = false,
                    deliverableLabel = "Checklist Validitas Bukti Ilmiah",
                    completed = false
                )
            ),
            requiredDeliverable = "Laporan Analisis Kuantitatif & Validitas Bukti (E-LKM Fase 3)",
            status = PBLPhaseStatus.LOCKED,
            isDemoData = true
        ),
        PBLPhase(
            id = "pbl_4",
            moduleId = demoModule.id,
            phaseType = PBLPhaseType.PRESENTATION,
            order = 4,
            title = PBLPhaseType.PRESENTATION.title,
            description = PBLPhaseType.PRESENTATION.summary,
            learningObjectives = listOf(
                "Menyusun argumentasi Claim–Evidence–Reasoning (CER) untuk validasi etnosains dan solusi konservasi",
                "Mengembangkan proyek kampanye digital pelestarian Parijoto dan Indikasi Geografis"
            ),
            activities = listOf(
                PBLActivity(
                    id = "act_4_1",
                    phaseType = PBLPhaseType.PRESENTATION,
                    title = "CER Validasi Etnosains & CER Solusi Konservasi",
                    instruction = "Susun dua argumen CER terstruktur: (1) validasi ilmiah tradisi mitoni/mapati; (2) strategi konservasi in-situ, ex-situ (kultur jaringan/totipotensi), dan peran burung penyebar biji (ornitokori).",
                    activityType = ActivityType.CER_ARGUMENTATION,
                    groupActivity = true,
                    deliverableLabel = "Lembar Kerja CER Ganda",
                    completed = false
                ),
                PBLActivity(
                    id = "act_4_2",
                    phaseType = PBLPhaseType.PRESENTATION,
                    title = "Proyek Kampanye Digital Konservasi",
                    instruction = "Rancang poster/infografis atau video singkat edukasi konservasi Parijoto berwawasan Indikasi Geografis Muria.",
                    activityType = ActivityType.DIGITAL_CAMPAIGN,
                    groupActivity = true,
                    deliverableLabel = "Unggahan Proyek Kampanye Digital",
                    completed = false
                )
            ),
            requiredDeliverable = "Naskah CER Lengkap & Artefak Kampanye Digital",
            status = PBLPhaseStatus.LOCKED,
            isDemoData = true
        ),
        PBLPhase(
            id = "pbl_5",
            moduleId = demoModule.id,
            phaseType = PBLPhaseType.EVALUATION,
            order = 5,
            title = PBLPhaseType.EVALUATION.title,
            description = PBLPhaseType.EVALUATION.summary,
            learningObjectives = listOf(
                "Mensintesis temuan kelompok untuk menjawab permasalahan paradoks konservasi",
                "Merefleksikan proses belajar dan berkomitmen pada aksi nyata pelestarian alam"
            ),
            activities = listOf(
                PBLActivity(
                    id = "act_5_1",
                    phaseType = PBLPhaseType.EVALUATION,
                    title = "Kesimpulan Sintesis, Refleksi & Komitmen Aksi",
                    instruction = "Tuliskan kesimpulan sintesis kelompok, refleksi pengalaman belajar individu, dan komitmen aksi nyata menjaga keanekaragaman hayati.",
                    activityType = ActivityType.SYNTHESIS_REFLECTION,
                    groupActivity = false,
                    deliverableLabel = "Jurnal Refleksi & Pakta Aksi Nyata",
                    completed = false
                )
            ),
            requiredDeliverable = "Sintesis Kelompok, Refleksi Individu & Komitmen Aksi",
            status = PBLPhaseStatus.LOCKED,
            isDemoData = true
        )
    )

    val demoClasses = listOf(
        ClassRoom(
            id = "demo_x_mipa_1",
            schoolId = demoSchool.id,
            name = "X-1 (Fase E)",
            description = "Kelas Biologi Fase E eksplorasi etnosains dan konservasi Parijoto Pegunungan Muria.",
            classCode = "PRJ10A",
            gradeLevel = "Kelas X",
            fase = "Fase E",
            teacherId = "demo_teacher",
            teacherName = "Guru Biologi (Demonstrasi)",
            subject = "Biologi",
            academicYear = "2026/2027",
            isActive = true,
            studentCount = 4,
            studentUids = listOf("stu_1", "stu_2", "stu_3", "stu_4"),
            isDemoData = true
        ),
        ClassRoom(
            id = "demo_x_mipa_2",
            schoolId = demoSchool.id,
            name = "X-2 (Fase E)",
            description = "Kelas paralel Biologi Fase E kajian fitokimia dan kultur jaringan Parijoto.",
            classCode = "PRJ10B",
            gradeLevel = "Kelas X",
            fase = "Fase E",
            teacherId = "demo_teacher",
            teacherName = "Guru Biologi (Demonstrasi)",
            subject = "Biologi",
            academicYear = "2026/2027",
            isActive = true,
            studentCount = 2,
            studentUids = listOf("stu_5", "stu_6"),
            isDemoData = true
        )
    )

    val demoStudyGroups = listOf(
        StudyGroup(
            id = "grp_1",
            classId = "demo_x_mipa_1",
            teacherId = "demo_teacher",
            name = "Kelompok 1 • Muria Lestari",
            topicFocus = "Validasi Etnosains Mitoni & Fitokimia Flavonoid/β-Sitosterol",
            memberIds = listOf("stu_1", "stu_2", "stu_3", "stu_4"),
            memberNames = listOf("Alya Putri", "Bagas Pratama", "Citra Dewi", "Dimas Saputra"),
            leaderId = "stu_1",
            leaderName = "Alya Putri",
            isDemoData = true
        ),
        StudyGroup(
            id = "grp_2",
            classId = "demo_x_mipa_1",
            teacherId = "demo_teacher",
            name = "Kelompok 2 • Ekofisiologi Kanopi",
            topicFocus = "Dampak Deforestasi terhadap Fotoinhibisi, Turgor & Ornitokori",
            memberIds = listOf("stu_5", "stu_6"),
            memberNames = listOf("Eka Lestari", "Farhan Hakim"),
            leaderId = "stu_5",
            leaderName = "Eka Lestari",
            isDemoData = true
        )
    )

    val demoGroupTasks = listOf(
        GroupTask(
            id = "task_demo_1",
            classId = "demo_x_mipa_1",
            groupId = "grp_1",
            teacherId = "demo_teacher",
            title = "Identifikasi Masalah Etnosains Mitoni & Mapati",
            description = "Memetakan tradisi lokal dan senyawa bioaktif β-sitosterol serta flavonoid pada buah Parijoto.",
            assignedMemberId = "stu_1",
            assignedMemberName = "Alya Putri",
            memberIds = listOf("stu_1", "stu_2", "stu_3", "stu_4"),
            status = GroupTaskStatus.COMPLETED,
            isDemoData = true
        ),
        GroupTask(
            id = "task_demo_2",
            classId = "demo_x_mipa_1",
            groupId = "grp_1",
            teacherId = "demo_teacher",
            title = "Analisis Data Mikroklimat Tutupan Kanopi",
            description = "Menghubungkan kelembapan, intensitas cahaya, fotoinhibisi, dan tekanan turgor.",
            assignedMemberId = "stu_2",
            assignedMemberName = "Bagas Pratama",
            memberIds = listOf("stu_1", "stu_2", "stu_3", "stu_4"),
            status = GroupTaskStatus.IN_PROGRESS,
            isDemoData = true
        )
    )

    val demoClassMembers = listOf(
        ClassMember("m1", "demo_x_mipa_1", "stu_1", "demo_teacher", "Alya Putri (Demo)", "alya.demo@sekolah.sch.id", "0081001", UserRole.STUDENT),
        ClassMember("m2", "demo_x_mipa_1", "stu_2", "demo_teacher", "Bagas Pratama (Demo)", "bagas.demo@sekolah.sch.id", "0081002", UserRole.STUDENT),
        ClassMember("m3", "demo_x_mipa_1", "stu_3", "demo_teacher", "Citra Dewi (Demo)", "citra.demo@sekolah.sch.id", "0081003", UserRole.STUDENT),
        ClassMember("m4", "demo_x_mipa_1", "stu_4", "demo_teacher", "Dimas Saputra (Demo)", "dimas.demo@sekolah.sch.id", "0081004", UserRole.STUDENT)
    )

    val demoEssayRubric: List<EssayRubricCriterion> = listOf(
        EssayRubricCriterion(0, "Skor 0 • Tidak Menjawab", "Tidak ada jawaban atau jawaban tidak relevan dengan permasalahan Parijoto."),
        EssayRubricCriterion(1, "Skor 1 • Pemahaman Awal", "Menyebutkan istilah dasar tanpa hubungan sebab-akibat atau bukti ilmiah."),
        EssayRubricCriterion(2, "Skor 2 • Parsial", "Menjelaskan sebagian konsep biologi/etnosains namun penalaran masih belum lengkap."),
        EssayRubricCriterion(3, "Skor 3 • Baik", "Penjelasan konsep tepat dengan bukti pendukung dari konteks ekologi atau fitokimia."),
        EssayRubricCriterion(4, "Skor 4 • Sangat Baik (CER Lengkap)", "Argumen runtut (Claim–Evidence–Reasoning), akurat secara ilmiah, dan mengaitkan konservasi.")
    )

    val demoAssessments = listOf(
        Assessment(
            id = "pre_test_parijoto",
            moduleId = demoModule.id,
            title = "Pre-Test Diagnostik Keanekaragaman Hayati & Parijoto",
            type = AssessmentType.PRE_TEST,
            description = "10 soal pilihan ganda + 2 soal uraian (penilaian guru via rubrik skor 0–4) untuk memetakan pemahaman awal.",
            multipleChoiceCount = 10,
            essayCount = 2,
            durationMinutes = 25,
            published = true,
            rubricCriteria = demoEssayRubric,
            isDemoData = true
        ),
        Assessment(
            id = "latihan_aktivitas_1",
            moduleId = demoModule.id,
            title = "Latihan Aktivitas 1: Etnosains & Bioaktif Parijoto",
            type = AssessmentType.ACTIVITY_1_PRACTICE,
            description = "5 soal pilihan ganda evaluasi konsep gen-jenis-ekosistem, mitoni/mapati, dan metabolit sekunder.",
            multipleChoiceCount = 5,
            essayCount = 0,
            durationMinutes = 15,
            published = true,
            isDemoData = true
        ),
        Assessment(
            id = "latihan_aktivitas_2",
            moduleId = demoModule.id,
            title = "Latihan Aktivitas 2: Ekofisiologi & Konservasi",
            type = AssessmentType.ACTIVITY_2_PRACTICE,
            description = "5 soal pilihan ganda tentang fotoinhibisi, turgor, plasmolisis, kultur jaringan, ornitokori, dan Indikasi Geografis.",
            multipleChoiceCount = 5,
            essayCount = 0,
            durationMinutes = 15,
            published = true,
            isDemoData = true
        ),
        Assessment(
            id = "post_test_parijoto",
            moduleId = demoModule.id,
            title = "Post-Test Sumatif E-Modul Parijoto",
            type = AssessmentType.POST_TEST,
            description = "10 soal pilihan ganda + 2 soal uraian analitis berbasis rubrik skor 0–4 setelah menyelesaikan 5 fase PBL.",
            multipleChoiceCount = 10,
            essayCount = 2,
            durationMinutes = 30,
            published = true,
            rubricCriteria = demoEssayRubric,
            isDemoData = true
        )
    )

    // Contoh struktur pertanyaan placeholder TANPA menyalin soal PDF dan TANPA kunci jawaban
    val demoSampleQuestionPlaceholders = listOf(
        Question(
            id = "q_demo_1",
            assessmentId = "pre_test_parijoto",
            order = 1,
            type = QuestionType.MULTIPLE_CHOICE,
            prompt = "[Placeholder Soal Pilihan Ganda] Soal berizin diunggah ke Firestore/Storage setelah izin tertulis penulis tersedia.",
            options = listOf("Opsi A (Placeholder)", "Opsi B (Placeholder)", "Opsi C (Placeholder)", "Opsi D (Placeholder)", "Opsi E (Placeholder)"),
            topicTag = "Keanekaragaman Hayati & Etnosains",
            maxScore = 10
        ),
        Question(
            id = "q_demo_essay_1",
            assessmentId = "pre_test_parijoto",
            order = 11,
            type = QuestionType.ESSAY,
            prompt = "[Placeholder Soal Uraian Rubrik 0–4] Guru menilai uraian secara manual melalui panel rubrik.",
            options = emptyList(),
            topicTag = "Argumentasi CER & Konservasi",
            maxScore = 4
        )
    )

    val demoProgress = PBLProgress(
        id = "demo_progress",
        studentId = "demo_student",
        teacherId = "demo_teacher",
        classId = "demo_x_mipa_1",
        moduleId = demoModule.id,
        currentPhase = PBLPhaseType.ORGANIZATION,
        phaseStatuses = mapOf(
            PBLPhaseType.ORIENTATION to PBLPhaseStatus.APPROVED,
            PBLPhaseType.ORGANIZATION to PBLPhaseStatus.IN_PROGRESS,
            PBLPhaseType.INVESTIGATION to PBLPhaseStatus.LOCKED,
            PBLPhaseType.PRESENTATION to PBLPhaseStatus.LOCKED,
            PBLPhaseType.EVALUATION to PBLPhaseStatus.LOCKED
        ),
        completionPercent = 26,
        isDemoData = true
    )

    val demoSkillAssessment = SkillAssessment(
        id = "demo_skill_1",
        studentId = "demo_student",
        studentName = "Alya Putri (Demo)",
        teacherId = "demo_teacher",
        classId = "demo_x_mipa_1",
        inquiryScore = 3,
        inquiryNote = "Pengolahan data kerapatan Parijoto sudah runtut dan memakai referensi etnosains yang tepat.",
        conservationSolutionScore = 4,
        conservationSolutionNote = "Solusi rehabilitasi naungan kanopi dan perbanyakan kultur jaringan sangat aplikatif.",
        synthesisConclusionScore = 3,
        synthesisConclusionNote = "Mampu menautkan tradisi mitoni dengan perlindungan mikroklimat Muria.",
        totalRawScore = 10,
        averageScore = 83.3,
        feedback = "Data demonstrasi: Rumus resmi ((3+4+3)/12 × 100 = 83,3).",
        published = true,
        isDemoData = true
    )

    val demoAttitudeObservation = AttitudeObservation(
        id = "demo_attitude_1",
        studentId = "demo_student",
        studentName = "Alya Putri (Demo)",
        teacherId = "demo_teacher",
        classId = "demo_x_mipa_1",
        collaborationScore = 4,
        collaborationNote = "Selalu aktif berbagi tugas dan berdiskusi konstruktif dengan anggota kelompok.",
        natureEthicsFaithScore = 4,
        natureEthicsFaithNote = "Selalu menunjukkan rasa syukur serta kepedulian etis menjaga kelestarian flora Muria.",
        observationNote = "Data demonstrasi: Observasi sikap telah dipublikasikan guru.",
        published = true,
        isDemoData = true
    )

    val demoDigitalProject = DigitalProject(
        id = "demo_proj_1",
        groupId = "grp_1",
        studentId = "demo_student",
        studentName = "Alya Putri (Demo)",
        teacherId = "demo_teacher",
        classId = "demo_x_mipa_1",
        title = "Jaga Kanopi Muria, Lestari Parijoto Kita (Demonstrasi)",
        problemStatement = "Alih fungsi lahan di lereng Muria menurunkan tutupan kanopi dan populasi liar Medinilla speciosa.",
        claimText = "Perlindungan kanopi hutan dan perbanyakan ex-situ wajib berjalan bersamaan untuk melestarikan Parijoto.",
        evidenceText = "Tutupan kanopi menurun dari 85% ke 45% seiring berkurangnya populasi liar menjadi 15 individu/ha.",
        reasoningText = "Penurunan naungan memicu fotoinhibisi dan cekaman defisit air yang menurunkan turgor sel tumbuhan.",
        callToAction = "Mari dukung bibit kultur jaringan dan hindari pemanenan liar Parijoto di habitat alaminya!",
        captionText = "#LestarikanParijotoMuria #EtnosainsMuria #KonservasiInSituExSitu",
        mediaType = "Poster / Infografis Kampanye Digital",
        referenceSources = "Materi Pembelajaran Keanekaragaman Hayati Fase E & Data Mikroklimat Muria",
        conservationTopic = "Indikasi Geografis & Ornitokori",
        status = SubmissionStatus.DRAFT,
        score = null,
        isDemoData = true
    )

    val demoGrade = Grade(
        id = "demo_grade_1",
        studentId = "demo_student",
        teacherId = "demo_teacher",
        classId = "demo_x_mipa_1",
        moduleId = demoModule.id,
        preTestScore = 65,
        activity1Score = 80,
        activity2Score = null,
        postTestScore = null,
        skillAverage = 83.3,
        attitudeAverage = 100.0,
        projectScore = null,
        finalNumericGrade = null,
        predicate = "Bobot belum ditentukan guru",
        teacherNote = "Data demonstrasi: bobot gabungan nilai akhir belum diatur oleh guru.",
        isDemoData = true
    )
}
