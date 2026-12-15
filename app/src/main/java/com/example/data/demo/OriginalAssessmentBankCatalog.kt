package com.example.data.demo

import com.example.domain.model.Assessment
import com.example.domain.model.AssessmentAnswerKey
import com.example.domain.model.AssessmentType
import com.example.domain.model.Question
import com.example.domain.model.QuestionType

/**
 * Bank soal ORISINAL buatan sistem E-Modul Parijoto (terpisah dari dokumen PDF sumber).
 * Catatan hak cipta: tidak menyalin soal atau teks dari MODUL WAK JAMIK (4).pdf.
 *
 * Struktur jumlah soal:
 * - PRE_TEST: 10 pilihan ganda (A-E) + 2 uraian
 * - ACTIVITY_1_PRACTICE: 5 pilihan ganda (A-E)
 * - ACTIVITY_2_PRACTICE: 5 pilihan ganda (A-E)
 * - POST_TEST: 10 pilihan ganda (A-E) + 2 uraian
 *
 * Keamanan: Fungsi untuk murid hanya mengembalikan soal tanpa kunci jawaban.
 * Kunci jawaban hanya tersedia di `teacherOnlyAnswerKeys` untuk disimpan guru ke `assessment_answer_keys`.
 */
object OriginalAssessmentBankCatalog {

    const val ORIGINAL_BANK_NOTICE =
        "Konten Soal Orisinal Sistem E-Modul Parijoto (disusun terpisah dari PDF sumber untuk evaluasi digital kelas)."

    fun assessmentDocId(classId: String, type: AssessmentType): String =
        "${classId}_${type.name.lowercase()}"

    fun defaultAssessmentPackages(
        classId: String,
        teacherId: String,
        moduleId: String,
        allowedUids: List<String>
    ): List<Assessment> = listOf(
        Assessment(
            id = assessmentDocId(classId, AssessmentType.PRE_TEST),
            moduleId = moduleId,
            classId = classId,
            teacherId = teacherId,
            title = "Pre-Test Pengetahuan Awal Keanekaragaman Hayati & Parijoto",
            type = AssessmentType.PRE_TEST,
            description = "10 soal pilihan ganda (A–E) dan 2 soal uraian diagnostik. $ORIGINAL_BANK_NOTICE",
            instructions = "Kerjakan secara mandiri sebelum memulai penyelidikan PBL. Jawaban tersimpan otomatis sebagai draf.",
            multipleChoiceCount = AssessmentType.PRE_TEST.expectedMcCount,
            essayCount = AssessmentType.PRE_TEST.expectedEssayCount,
            durationMinutes = 30,
            timerEnabled = true,
            published = true,
            allowRevision = false,
            singleAttemptOnly = true,
            allowedUids = (allowedUids + teacherId).distinct(),
            rubricCriteria = DemoParijotoData.demoEssayRubric,
            isDemoData = false
        ),
        Assessment(
            id = assessmentDocId(classId, AssessmentType.ACTIVITY_1_PRACTICE),
            moduleId = moduleId,
            classId = classId,
            teacherId = teacherId,
            title = "Latihan Aktivitas 1: Etnosains & Fitokimia Parijoto",
            type = AssessmentType.ACTIVITY_1_PRACTICE,
            description = "5 soal pilihan ganda (A–E) penguatan Kegiatan Pembelajaran 1. $ORIGINAL_BANK_NOTICE",
            instructions = "Pilih satu opsi terbaik (A–E) berdasarkan pemahaman etnosains Muria dan senyawa bioaktif.",
            multipleChoiceCount = AssessmentType.ACTIVITY_1_PRACTICE.expectedMcCount,
            essayCount = AssessmentType.ACTIVITY_1_PRACTICE.expectedEssayCount,
            durationMinutes = 15,
            timerEnabled = true,
            published = true,
            allowRevision = false,
            singleAttemptOnly = true,
            allowedUids = (allowedUids + teacherId).distinct(),
            rubricCriteria = emptyList(),
            isDemoData = false
        ),
        Assessment(
            id = assessmentDocId(classId, AssessmentType.ACTIVITY_2_PRACTICE),
            moduleId = moduleId,
            classId = classId,
            teacherId = teacherId,
            title = "Latihan Aktivitas 2: Ekofisiologi & Konservasi Parijoto",
            type = AssessmentType.ACTIVITY_2_PRACTICE,
            description = "5 soal pilihan ganda (A–E) penguatan Kegiatan Pembelajaran 2. $ORIGINAL_BANK_NOTICE",
            instructions = "Analisis pengaruh mikroklimat, cekaman air, serta strategi konservasi sebelum mengumpulkan.",
            multipleChoiceCount = AssessmentType.ACTIVITY_2_PRACTICE.expectedMcCount,
            essayCount = AssessmentType.ACTIVITY_2_PRACTICE.expectedEssayCount,
            durationMinutes = 15,
            timerEnabled = true,
            published = true,
            allowRevision = false,
            singleAttemptOnly = true,
            allowedUids = (allowedUids + teacherId).distinct(),
            rubricCriteria = emptyList(),
            isDemoData = false
        ),
        Assessment(
            id = assessmentDocId(classId, AssessmentType.POST_TEST),
            moduleId = moduleId,
            classId = classId,
            teacherId = teacherId,
            title = "Post-Test Evaluasi Sumatif E-Modul Parijoto",
            type = AssessmentType.POST_TEST,
            description = "10 soal pilihan ganda (A–E) dan 2 soal uraian analitis setelah menyelesaikan 5 fase PBL. $ORIGINAL_BANK_NOTICE",
            instructions = "Gunakan bukti ilmiah dan pemahaman konservasi Anda. Nilai diumumkan setelah guru menilai uraian.",
            multipleChoiceCount = AssessmentType.POST_TEST.expectedMcCount,
            essayCount = AssessmentType.POST_TEST.expectedEssayCount,
            durationMinutes = 35,
            timerEnabled = true,
            published = true,
            allowRevision = false,
            singleAttemptOnly = true,
            allowedUids = (allowedUids + teacherId).distinct(),
            rubricCriteria = DemoParijotoData.demoEssayRubric,
            isDemoData = false
        )
    )

    private data class BankItem(
        val idSuffix: String,
        val order: Int,
        val type: QuestionType,
        val topicTag: String,
        val prompt: String,
        val options: List<String> = emptyList(),
        val essayRubricText: String = "",
        val maxScore: Int = 10,
        val correctKey: String = "",
        val essayGuide: String = ""
    )

    private val preTestBank = listOf(
        BankItem(
            idSuffix = "pre_mc_01", order = 1, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Tingkat Keanekaragaman Hayati",
            prompt = "Variasi warna kelopak dan ukuran buah pada populasi Medinilla speciosa di lereng berbeda Gunung Muria paling tepat menunjukkan keanekaragaman hayati tingkat...",
            options = listOf(
                "Ekosistem karena dipengaruhi perbedaan curah hujan tahunan",
                "Spesies karena melibatkan dua famili tumbuhan yang berlainan",
                "Gen karena masih berada dalam satu spesies dengan variasi alel",
                "Bioma karena tersebar pada zona iklim tropis dan subtropis",
                "Komunitas karena berinteraksi dengan burung pemakan buah"
            ),
            correctKey = "C"
        ),
        BankItem(
            idSuffix = "pre_mc_02", order = 2, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Identitas Taksonomi Parijoto",
            prompt = "Secara botani, tumbuhan Parijoto yang tumbuh alami pada kawasan pegunungan lembap di Jawa termasuk dalam famili...",
            options = listOf(
                "Solanaceae dengan tipe buah polong kering",
                "Melastomataceae dengan nama ilmiah Medinilla speciosa",
                "Zingiberaceae dengan organ utama berupa rimpang",
                "Orchidaceae yang hanya hidup sebagai saprofit murni",
                "Fabaceae yang bersimbiosis dengan bakteri Rhizobium"
            ),
            correctKey = "B"
        ),
        BankItem(
            idSuffix = "pre_mc_03", order = 3, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Etnosains & Tradisi Lokal",
            prompt = "Dalam pendekatan pembelajaran biologi berbasis etnosains, tradisi masyarakat Muria mengonsumsi Parijoto saat acara mitoni dan mapati dimaknai sebagai...",
            options = listOf(
                "Pengetahuan lokal yang perlu diuji keterkaitannya dengan bukti ilmiah fitokimia",
                "Kebiasaan adat yang sepenuhnya bertentangan dengan metode ilmiah",
                "Bukti bahwa semua metabolit sekunder langsung bekerja sebagai obat tunggal",
                "Praktik budidaya industri skala besar yang telah terstandar farmasi",
                "Larangan memanen tumbuhan liar dalam upacara keagamaan apa pun"
            ),
            correctKey = "A"
        ),
        BankItem(
            idSuffix = "pre_mc_04", order = 4, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Fitokimia Dasar",
            prompt = "Kelompok senyawa fenolik alami pemberi warna ungu kemerahan pada buah Parijoto yang berperan sebagai antioksidan penangkal radikal bebas adalah...",
            options = listOf(
                "Klorofil b dan karotenoid hijau",
                "Selulosa dinding sel primer",
                "Antosianin dan golongan flavonoid",
                "Kitin penyusun eksoskeleton",
                "Lignin penguat jaringan xilem"
            ),
            correctKey = "C"
        ),
        BankItem(
            idSuffix = "pre_mc_05", order = 5, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Paradoks Bioprospeksi",
            prompt = "Manakah pernyataan yang menggambarkan paradoks konservasi akibat meningkatnya minat bioprospeksi Parijoto liar?",
            options = listOf(
                "Semakin banyak buah dipanen dari hutan tanpa budidaya, populasi alami semakin cepat lestari",
                "Nilai ekonomi meningkat sementara eksploitasi dari habitat alami tanpa budidaya menekan populasi liar",
                "Kadar metabolit sekunder otomatis berlipat ganda ketika hutan ditebang habis",
                "Pemanenan akar dan cabang secara liar meningkatkan keberhasilan penyerbukan alami",
                "Semakin tinggi permintaan pasar, kebutuhan perlindungan habitat menjadi tidak relevan"
            ),
            correctKey = "B"
        ),
        BankItem(
            idSuffix = "pre_mc_06", order = 6, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Mikroklimat & Kanopi Hutan",
            prompt = "Penurunan tutupan kanopi pohon di hutan pegunungan akibat alih fungsi lahan berdampak langsung pada perubahan mikroklimat berupa...",
            options = listOf(
                "Penurunan intensitas radiasi matahari dan peningkatan kelembapan relatif",
                "Peningkatan suhu udara, penurunan kelembapan, dan paparan cahaya berlebih",
                "Stabilnya kadar air tanah sepanjang musim kemarau",
                "Hilangnya proses penguapan dari permukaan tanah dan daun",
                "Bertambahnya lapisan seresah lembap di lantai hutan"
            ),
            correctKey = "B"
        ),
        BankItem(
            idSuffix = "pre_mc_07", order = 7, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Cekaman Fisiologis Tumbuhan",
            prompt = "Ketika tumbuhan naungan seperti Parijoto terpapar cahaya matahari langsung dalam intensitas berlebih secara tiba-tiba, gangguan pada fotosistem II disebut...",
            options = listOf(
                "Fototropisme positif",
                "Fotoinhibisi",
                "Vernalisasi",
                "Dormansi biji",
                "Gutasi malam"
            ),
            correctKey = "B"
        ),
        BankItem(
            idSuffix = "pre_mc_08", order = 8, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Turgor & Plasmolisis",
            prompt = "Cekaman defisit air berkepanjangan menyebabkan tekanan turgor sel tumbuhan menurun sehingga membran plasma terlepas dari dinding sel. Kondisi ini dikenal sebagai...",
            options = listOf(
                "Imbibisi",
                "Plasmolisis",
                "Endositosis",
                "Kemosintesis",
                "Mitosis"
            ),
            correctKey = "B"
        ),
        BankItem(
            idSuffix = "pre_mc_09", order = 9, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Pelestarian In-Situ vs Ex-Situ",
            prompt = "Upaya perlindungan Parijoto dengan menjaga keutuhan kawasan hutan lindung Gunung Muria tempat spesies tersebut tumbuh alami tergolong konservasi...",
            options = listOf(
                "Ex-situ karena dilakukan di laboratorium kultur jaringan",
                "In-situ karena melestarikan spesies langsung di habitat alaminya",
                "Kriopreservasi karena membekukan jaringan meristem",
                "Domestikasi penuh di pot pekarangan dataran rendah panas",
                "Introduksi spesies eksotik dari luar pulau"
            ),
            correctKey = "B"
        ),
        BankItem(
            idSuffix = "pre_mc_10", order = 10, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Penyebaran Biji Alami",
            prompt = "Burung pemakan buah di lereng Muria membantu menyebarkan biji Parijoto melalui feses menuju cabang atau area lembap lain. Interaksi penyebaran biji ini disebut...",
            options = listOf(
                "Anemokori",
                "Hidrokori",
                "Ornitokori",
                "Autokori",
                "Entomogami"
            ),
            correctKey = "C"
        ),
        BankItem(
            idSuffix = "pre_es_11", order = 11, type = QuestionType.ESSAY,
            topicTag = "Etnosains & Verifikasi Ilmiah",
            prompt = "Jelaskan bagaimana tradisi mitoni dan mapati di masyarakat lereng Muria dapat dijembatani dengan kajian ilmiah biologi mengenai senyawa bioaktif buah Parijoto, serta sebutkan batas kehati-hatian klaim medisnya!",
            essayRubricText = "Skor 4: Menjelaskan tradisi lokal, menyebutkan senyawa antioksidan (flavonoid/antosianin), menjelaskan perlunya pembuktian ilmiah/uji klinis agar tidak overclaim.",
            maxScore = 4,
            essayGuide = "Tradisi mitoni/mapati mengaitkan konsumsi Parijoto dengan harapan kesehatan ibu/janin. Secara ilmiah buah kaya antioksidan (flavonoid, antosianin, tanin), namun bukti tradisional tetap perlu verifikasi uji praklinis/klinis sebelum diklaim sebagai obat."
        ),
        BankItem(
            idSuffix = "pre_es_12", order = 12, type = QuestionType.ESSAY,
            topicTag = "Ekologi & Konservasi Muria",
            prompt = "Mengapa pembukaan kanopi hutan di Gunung Muria dapat menurunkan kepadatan populasi Parijoto liar secara drastis? Jelaskan alur sebab-akibat dari mikroklimat hingga kondisi fisiologis sel!",
            essayRubricText = "Skor 4: Mengaitkan penurunan tutupan kanopi -> naiknya radiasi & turunnya kelembapan -> fotoinhibisi & defisit air -> turunnya turgor/plasmolisis/desikasi.",
            maxScore = 4,
            essayGuide = "Penebangan kanopi menurunkan kelembapan dan menaikkan cahaya/suhu -> memicu fotoinhibisi pada tumbuhan naungan serta defisit air -> tekanan turgor turun, terjadi plasmolisis/desikasi sehingga reproduksi & kelangsungan hidup menurun."
        )
    )

    private val activity1Bank = listOf(
        BankItem(
            idSuffix = "a1_mc_01", order = 1, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Keanekaragaman Tingkat Jenis & Ekosistem",
            prompt = "Di kawasan lereng Muria ditemukan Parijoto (Medinilla speciosa), pakis hutan, dan lumut yang membentuk interaksi khas pada ekosistem pegunungan lembap. Ragam antarspesies berbeda tersebut menunjukkan keanekaragaman tingkat...",
            options = listOf(
                "Gen karena seluruh tumbuhan berasal dari satu induk yang sama",
                "Spesies/Jenis karena tersusun atas berbagai jenis tumbuhan berbeda yang hidup bersama",
                "Subspesies karena hanya berbeda pada warna batang",
                "Klon karena diperbanyak melalui kultur jaringan",
                "Mutasi kromosom buatan di laboratorium"
            ),
            correctKey = "B"
        ),
        BankItem(
            idSuffix = "a1_mc_02", order = 2, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Morfologi & Habitat Medinilla speciosa",
            prompt = "Ciri ekologis yang membedakan pertumbuhan alami Medinilla speciosa di ekosistem hutan pegunungan adalah sifatnya yang sering hidup sebagai...",
            options = listOf(
                "Tumbuhan epifit atau semak peneduh di lingkungan sejuk dan lembap",
                "Kaktus sukulen di gurun pasir bersuhu ekstrem panas",
                "Alga mikroskopis yang melayang bebas di zona pelagis laut",
                "Tumbuhan mangrove pada perairan payau bersalinitas tinggi",
                "Parasit obligat tanpa klorofil pada akar tanaman padi"
            ),
            correctKey = "A"
        ),
        BankItem(
            idSuffix = "a1_mc_03", order = 3, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Kandungan Fitokimia",
            prompt = "Pengujian fitokimia pada ekstrak buah Parijoto umumnya mengidentifikasi kelompok metabolit sekunder berikut, KECUALI...",
            options = listOf(
                "Flavonoid",
                "Antosianin",
                "Tanin",
                "Saponin",
                "Hemoglobin"
            ),
            correctKey = "E"
        ),
        BankItem(
            idSuffix = "a1_mc_04", order = 4, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Analisis Kritis Etnosains",
            prompt = "Seorang pelajar menyimpulkan bahwa buah Parijoto pasti menyembuhkan seluruh penyakit degeneratif karena sudah dipakai sejak leluhur. Evaluasi ilmiah yang paling tepat terhadap pernyataan tersebut adalah...",
            options = listOf(
                "Benar tanpa syarat karena tradisi lisan menggantikan metode eksperimen",
                "Perlu diuji melalui penelitian laboratorium terkontrol, penentuan dosis aman, dan uji klinis",
                "Salah total sehingga pengetahuan masyarakat lokal harus diabaikan",
                "Cukup dibuktikan dengan wawancara satu pedagang oleh-oleh",
                "Dapat diterima asalkan warna buahnya ungu pekat"
            ),
            correctKey = "B"
        ),
        BankItem(
            idSuffix = "a1_mc_05", order = 5, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Nilai Bioprospeksi Berkelanjutan",
            prompt = "Langkah bioprospeksi Parijoto yang adil secara ekologi dan sosial bagi warga sekitar Pegunungan Muria adalah...",
            options = listOf(
                "Mengambil seluruh individu Parijoto liar dari hutan lindung untuk diekspor mentah",
                "Mengembangkan budidaya bibit terstandar bersama petani lokal sambil melindungi stok genetik hutan",
                "Membakar semak penyangga di bawah tegakan pohon agar buah cepat matang",
                "Mematenkan pengetahuan tradisional warga tanpa melibatkan komunitas lokal",
                "Mengganti seluruh hutan alami Muria dengan perkebunan monokultur"
            ),
            correctKey = "B"
        )
    )

    private val activity2Bank = listOf(
        BankItem(
            idSuffix = "a2_mc_01", order = 1, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Hubungan Kanopi & Kelembapan",
            prompt = "Jika data pengamatan menunjukkan tutupan kanopi turun dari 82% menjadi 38% dan kelembapan relatif turun dari 84% menjadi 56%, prediksi ekologis paling logis bagi populasi Parijoto liar adalah...",
            options = listOf(
                "Kepadatan individu meningkat tajam karena menyukai udara kering terik",
                "Kepadatan menurun akibat stres kekeringan dan berlebihnya paparan cahaya langsung",
                "Tidak ada perubahan populasi karena tumbuhan tidak dipengaruhi mikroklimat",
                "Seluruh buah berubah menjadi biji tanpa perlu penyerbukan maupun air",
                "Tingkat transpirasi berhenti total sehingga sel tetap bengkak"
            ),
            correctKey = "B"
        ),
        BankItem(
            idSuffix = "a2_mc_02", order = 2, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Desikasi & Turgor",
            prompt = "Perbedaan paling akurat antara penurunan turgor awal, plasmolisis, dan desikasi pada sel tumbuhan Parijoto akibat defisit air adalah...",
            options = listOf(
                "Desikasi hanya terjadi saat kelembapan udara mencapai 100%",
                "Turgor turun saat vakuola menyusut; plasmolisis saat membran lepas dari dinding sel; desikasi adalah pengeringan jaringan parah",
                "Plasmolisis meningkatkan kekerasan batang sehingga daun lebih segar",
                "Turgor turun mempercepat pembelahan sel meristem di puncak batang",
                "Ketiganya merupakan gejala kelebihan pasokan air di akar"
            ),
            correctKey = "B"
        ),
        BankItem(
            idSuffix = "a2_mc_03", order = 3, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Totipotensi & Kultur Jaringan",
            prompt = "Perbanyakan massal bibit Parijoto bebas penyakit dari potongan eksplan daun atau tunas dalam medium steril memanfaatkan prinsip biologi sel yang disebut...",
            options = listOf(
                "Totipotensi sel tumbuhan",
                "Denaturasi enzimatis permanen",
                "Seleksi alam kompetitif",
                "Hibernasi fisiologis",
                "Inbreeding depression"
            ),
            correctKey = "A"
        ),
        BankItem(
            idSuffix = "a2_mc_04", order = 4, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Konservasi Ex-Situ & Rehabilitasi",
            prompt = "Mengapa kombinasi konservasi in-situ dan ex-situ (seperti kebun raya/kultur jaringan lalu dikembalikan ke habitat yang direhabilitasi) efektif menyelamatkan Parijoto?",
            options = listOf(
                "Karena ex-situ memusnahkan variasi genetik di alam",
                "Karena ex-situ menyediakan cadangan bibit saat habitat rusak, sedangkan in-situ memulihkan ekosistem & interaksi alaminya",
                "Karena in-situ hanya memerlukan pot plastik tanpa pohon penaung",
                "Karena kedua metode melarang peneliti mengukur parameter mikroklimat",
                "Karena kultur jaringan otomatis menciptakan spesies hewan pemencar baru"
            ),
            correctKey = "B"
        ),
        BankItem(
            idSuffix = "a2_mc_05", order = 5, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Indikasi Geografis & Ornitokori",
            prompt = "Perlindungan hukum berbasis kekhasan mutu, reputasi, dan lingkungan geografis asal buah Parijoto Muria dikenal sebagai...",
            options = listOf(
                "Hak Cipta Perangkat Lunak",
                "Indikasi Geografis (IG)",
                "Lisensi Bebas Pakai Internasional",
                "Sertifikat Ekspor Kayu Industri",
                "Karantina Spesies Asing Invasif"
            ),
            correctKey = "B"
        )
    )

    private val postTestBank = listOf(
        BankItem(
            idSuffix = "post_mc_01", order = 1, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Keanekaragaman Gen, Jenis, Ekosistem",
            prompt = "Upaya melestarikan populasi Parijoto dari berbagai ketinggian di Gunung Muria sekaligus menjaga pohon inang serta burung pemencarnya merupakan implementasi perlindungan keanekaragaman hayati yang mencakup tingkat...",
            options = listOf(
                "Gen saja tanpa memerhatikan populasi lain",
                "Gen (variasi lokal), jenis (Medinilla & burung), serta ekosistem hutan pegunungan",
                "Molekul anorganik di dalam batuan gunung berapi",
                "Spesies tunggal di ruang kaca tertutup tanpa mikroorganisme tanah",
                "Varietas hibrida hasil persilangan lintas benua"
            ),
            correctKey = "B"
        ),
        BankItem(
            idSuffix = "post_mc_02", order = 2, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Etnosains Kritis",
            prompt = "Bagaimana hubungan yang paling tepat antara kearifan lokal masyarakat Muria dan sains modern terkait pelestarian Parijoto?",
            options = listOf(
                "Kearifan lokal memicu gagasan awal riset bioaktif, sementara sains memvalidasi senyawa dan merancang konservasi berkelanjutan",
                "Sains modern harus menghapus tradisi budaya agar produk laku di pasar",
                "Kearifan lokal cukup dijadikan slogan tanpa pembuktian data ekologi",
                "Keduanya tidak dapat berjalan berdampingan dalam pembelajaran Biologi",
                "Riset fitokimia hanya berlaku untuk tanaman impor subtropis"
            ),
            correctKey = "A"
        ),
        BankItem(
            idSuffix = "post_mc_03", order = 3, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Fitokimia & Antioksidan",
            prompt = "Kandungan antosianin dan flavonoid dalam ekstrak Parijoto berfungsi penting dalam menjaga ketahanan sel tubuh manusia maupun tumbuhan karena sifatnya mampu...",
            options = listOf(
                "Menghentikan seluruh reaksi metabolisme glukosa",
                "Meredam stres oksidatif dengan menetralkan radikal bebas",
                "Menggantikan seluruh kebutuhan asam amino esensial",
                "Meningkatkan penguapan air secara paksa dari daun",
                "Melarutkan lapisan kutikula epidermis daun"
            ),
            correctKey = "B"
        ),
        BankItem(
            idSuffix = "post_mc_04", order = 4, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Deforestasi & Mikroklimat",
            prompt = "Pada plot hutan Muria yang terdegradasi berat, pengukuran mencatat tutupan kanopi tinggal 30% dibanding plot hutan terjaga 85%. Dampak lanjutan terkuat terhadap Parijoto di plot terdegradasi adalah...",
            options = listOf(
                "Peningkatan kesuburan lumut inang secara permanen",
                "Risiko fotoinhibisi pada daun dan dehidrasi jaringan akibat suhu tinggi & kelembapan rendah",
                "Berlipatgandanya laju penyebaran biji oleh burung hutan primer",
                "Penurunan intensitas cahaya UV hingga mendekati nol",
                "Penghentian total respirasi seluler pada akar"
            ),
            correctKey = "B"
        ),
        BankItem(
            idSuffix = "post_mc_05", order = 5, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Mekanisme Fotoinhibisi",
            prompt = "Pada tingkat organel sel daun, paparan foton berlebih pada tumbuhan naungan seperti Parijoto merusak protein pusat reaksi sehingga menurunkan efisiensi penangkapan energi cahaya di...",
            options = listOf(
                "Ribosom mitokondria",
                "Membran tilakoid kloroplas (Fotosistem II)",
                "Badan Golgi dekat inti sel",
                "Dinding sel sekunder xilem",
                "Pori stomata bagian bawah saja"
            ),
            correctKey = "B"
        ),
        BankItem(
            idSuffix = "post_mc_06", order = 6, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Plasmolisis & Tekanan Turgor",
            prompt = "Jika sel daun Parijoto yang mulai layu akibat cekaman defisit air disemprot dan disuplai air pada suhu lembap sebelum terjadi kerusakan permanen, proses pemulihan kembali tekanan internal vakuola terhadap dinding sel disebut...",
            options = listOf(
                "Deplasmolisis / pemulihan turgiditas sel",
                "Lisis total membran sel",
                "Fermentasi alkohol anaerob",
                "Fiksasi nitrogen atmosfer",
                "Kalsifikasi vakuola"
            ),
            correctKey = "A"
        ),
        BankItem(
            idSuffix = "post_mc_07", order = 7, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Strategi Budidaya Kultur Jaringan",
            prompt = "Keuntungan utama penerapan teknik kultur jaringan (in-vitro) untuk mendukung konservasi ex-situ Parijoto dibanding pengambilan anakan langsung dari hutan adalah...",
            options = listOf(
                "Menghasilkan banyak bibit seragam secara cepat dari potongan kecil jaringan tanpa merusak populasi liar",
                "Memungkinkan tanaman tumbuh tanpa cahaya dan air sama sekali setelah dipindah ke kebun",
                "Menghilangkan seluruh keanekaragaman genetik spesies di alam liar",
                "Mengubah Parijoto menjadi tanaman air apung",
                "Menggantikan kebutuhan penanaman pohon penaung di kawasan hutan"
            ),
            correctKey = "A"
        ),
        BankItem(
            idSuffix = "post_mc_08", order = 8, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Peran Ekologis Ornitokori",
            prompt = "Jika perburuan liar mengurangi populasi burung pemakan buah di kawasan Muria secara drastis, risiko jangka panjang terhadap kelestarian Parijoto adalah...",
            options = listOf(
                "Biji Parijoto lebih mudah menyebar antar bukit oleh angin kencang",
                "Terputusnya mekanisme ornitokori sehingga biji jatuh menumpuk di bawah induk dan penyebaran genetik terhambat",
                "Buah Parijoto berubah tidak beracun dan langsung tumbuh di atas batu gundul",
                "Kelembapan udara otomatis naik karena berkurangnya burung",
                "Seluruh tanaman berubah memperbanyak diri lewat spora"
            ),
            correctKey = "B"
        ),
        BankItem(
            idSuffix = "post_mc_09", order = 9, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Kebijakan Indikasi Geografis",
            prompt = "Pengembangan Indikasi Geografis (IG) Parijoto Muria berkontribusi positif pada konservasi apabila disertai aturan bahwa...",
            options = listOf(
                "Semua penjual boleh mencantumkan label Muria meskipun bibit berasal dari pengambilan ilegal di cagar alam",
                "Produk berlabel IG wajib berasal dari budidaya lestari terverifikasi di wilayah Muria dengan standar mutu dan pelestarian habitat",
                "Seluruh hutan Muria ditebang untuk pabrik ekstrak tunggal",
                "Hanya satu perusahaan asing yang boleh menanam Parijoto",
                "Pengawasan kualitas tanah dan ketinggian tempat dihentikan"
            ),
            correctKey = "B"
        ),
        BankItem(
            idSuffix = "post_mc_10", order = 10, type = QuestionType.MULTIPLE_CHOICE,
            topicTag = "Evaluasi Argumen Ilmiah (CER)",
            prompt = "Dalam kerangka Claim–Evidence–Reasoning (CER), komponen yang menjelaskan prinsip biologi (seperti hubungan mikroklimat kanopi terhadap fotoinhibisi dan tekanan turgor) untuk menautkan data lapangan dengan kesimpulan disebut...",
            options = listOf(
                "Judul poster kampanye",
                "Claim (Klaim)",
                "Evidence (Bukti mentah)",
                "Reasoning (Penalaran ilmiah)",
                "Lampiran daftar hadir"
            ),
            correctKey = "D"
        ),
        BankItem(
            idSuffix = "post_es_11", order = 11, type = QuestionType.ESSAY,
            topicTag = "Rancangan Solusi Terintegrasi PBL",
            prompt = "Rumuskan strategi konservasi terpadu (menggabungkan aspek in-situ, ex-situ/kultur jaringan, ornitokori, dan Indikasi Geografis) untuk mengatasi paradoks bioprospeksi Parijoto di Pegunungan Muria!",
            essayRubricText = "Skor 4: Mengintegrasikan minimal 3 pilar (in-situ kanopi & burung pemencar, ex-situ kultur jaringan untuk suplai pasar, serta Indikasi Geografis untuk ekonomi lestari masyarakat).",
            maxScore = 4,
            essayGuide = "Solusi terpadu: (1) In-situ: lindungi hutan Muria, pohon penaung, & satwa pemencar (ornitokori); (2) Ex-situ: perbanyakan bibit lewat kultur jaringan/totipotensi agar petani tidak memanen dari hutan; (3) Indikasi Geografis: jaga mutu, keterlacakan asal, dan insentif ekonomi warga berbasis konservasi."
        ),
        BankItem(
            idSuffix = "post_es_12", order = 12, type = QuestionType.ESSAY,
            topicTag = "Analisis Data Kuantitatif & CER",
            prompt = "Bila suatu kawasan Muria mengalami penurunan tutupan kanopi dari 80% menjadi 42%, susunlah argumen singkat berpola Claim–Evidence–Reasoning mengenai dampaknya terhadap kepadatan Parijoto liar serta langkah mitigasi mikroklimat yang perlu dilakukan!",
            essayRubricText = "Skor 4: Memuat Claim yang tegas, Evidence tren kuantitatif, Reasoning fisiologi (fotoinhibisi, cekaman air, turgor/plasmolisis), serta langkah mitigasi reboisasi naungan.",
            maxScore = 4,
            essayGuide = "Claim: Penurunan kanopi 80%->42% mengancam populasi Parijoto. Evidence: cahaya meningkat dan kelembapan turun. Reasoning: memicu fotoinhibisi PSII serta penurunan turgor/plasmolisis. Mitigasi: reboisasi pohon penaung & agroforestri lembap."
        )
    )

    private fun itemsForType(type: AssessmentType): List<BankItem> = when (type) {
        AssessmentType.PRE_TEST -> preTestBank
        AssessmentType.ACTIVITY_1_PRACTICE -> activity1Bank
        AssessmentType.ACTIVITY_2_PRACTICE -> activity2Bank
        AssessmentType.POST_TEST -> postTestBank
    }

    fun originalQuestions(
        assessmentId: String,
        type: AssessmentType,
        teacherId: String,
        allowedUids: List<String>
    ): List<Question> = itemsForType(type).map { item ->
        Question(
            id = item.idSuffix,
            assessmentId = assessmentId,
            teacherId = teacherId,
            order = item.order,
            type = item.type,
            prompt = item.prompt,
            options = item.options,
            essayRubricText = item.essayRubricText,
            topicTag = item.topicTag,
            maxScore = item.maxScore,
            allowedUids = (allowedUids + teacherId).distinct()
        )
    }

    /**
     * HANYA untuk sisi Guru / penyemaian koleksi `assessment_answer_keys`.
     * Tidak boleh dikirim atau disimpan di state UI murid.
     */
    fun teacherOnlyAnswerKeys(
        assessmentId: String,
        type: AssessmentType,
        teacherId: String
    ): AssessmentAnswerKey {
        val items = itemsForType(type)
        val mcKeys = items
            .filter { it.type == QuestionType.MULTIPLE_CHOICE && it.correctKey.isNotBlank() }
            .associate { it.idSuffix to it.correctKey }
        val essayGuides = items
            .filter { it.type == QuestionType.ESSAY && it.essayGuide.isNotBlank() }
            .associate { it.idSuffix to it.essayGuide }
        return AssessmentAnswerKey(
            assessmentId = assessmentId,
            teacherId = teacherId,
            mcKeys = mcKeys,
            essayModelGuides = essayGuides
        )
    }
}
