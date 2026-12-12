package com.example.data.demo

import com.example.domain.model.ConceptMapNode
import com.example.domain.model.CulturalVsScientificCallout
import com.example.domain.model.GlossaryTerm
import com.example.domain.model.IllustrationCredit
import com.example.domain.model.ModuleChapter
import com.example.domain.model.ModuleChapterType
import com.example.domain.model.PracticeQuestionItem
import com.example.domain.model.RelatedActivityTarget
import com.example.domain.model.ScientificReference

/**
 * Konten digital interaktif orisinal untuk 13 bagian E-Modul Parijoto Fase E.
 * KETENTUAN HAK CIPTA & ETIKA ILMIAH:
 * - Seluruh narasi, definisi glosarium, peta konsep, dan latihan formatif ini adalah konten orisinal sementara.
 * - Tidak menyalin teks, soal, gambar, atau ilustrasi dari dokumen PDF sumber MODUL WAK JAMIK (4).pdf.
 * - Memisahkan klaim tradisional masyarakat dari bukti penelitian botani/ekologi serta tidak membuat klaim medis baru.
 */
object OriginalModuleContentCatalog {

    val glossaryTerms: List<GlossaryTerm> = listOf(
        GlossaryTerm(
            id = "keanekaragaman_gen",
            term = "Keanekaragaman Tingkat Gen",
            shortDefinition = "Variasi susunan genetik antarindividu dalam satu spesies yang memicu perbedaan sifat fisik maupun fisiologis.",
            scientificContext = "Pada Medinilla speciosa di lereng Muria, variasi gen dapat terlihat dari perbedaan ukuran malai buah, intensitas warna ungu kemerahan, dan ketahanan terhadap suhu mikro.",
            relatedChapterId = "bab_10_kp1"
        ),
        GlossaryTerm(
            id = "keanekaragaman_spesies",
            term = "Keanekaragaman Tingkat Spesies",
            shortDefinition = "Keberagaman jenis makhluk hidup yang berbeda secara taksonomi dalam suatu komunitas atau habitat.",
            scientificContext = "Di ekosistem pegunungan Muria, Medinilla speciosa hidup berdampingan dengan tumbuhan epifit, paku-pakuan, pohon penaung, dan burung pemakan buah.",
            relatedChapterId = "bab_10_kp1"
        ),
        GlossaryTerm(
            id = "keanekaragaman_ekosistem",
            term = "Keanekaragaman Tingkat Ekosistem",
            shortDefinition = "Interaksi antara komponen biotik dan abiotik yang membentuk tipe ekosistem unik dengan mikroklimat khas.",
            scientificContext = "Hutan pegunungan lembap bertutupan kanopi rapat menjaga suhu sejuk dan kelembapan tinggi yang dibutuhkan Parijoto untuk tumbuh optimal.",
            relatedChapterId = "bab_10_kp1"
        ),
        GlossaryTerm(
            id = "medinilla_speciosa",
            term = "Medinilla speciosa",
            shortDefinition = "Nama ilmiah tumbuhan Parijoto dari famili Melastomataceae yang tumbuh epifit atau terestrial di hutan pegunungan tropis lembap.",
            scientificContext = "Dicirikan oleh daun berurat melengkung khas Melastomataceae, bunga merah muda bertangkai menggantung (malai), serta buah beri ungu kemerahan saat matang.",
            relatedChapterId = "bab_10_kp1"
        ),
        GlossaryTerm(
            id = "etnosains",
            term = "Etnosains",
            shortDefinition = "Sistem pengetahuan masyarakat lokal tentang alam yang dikaji dan dijelaskan menggunakan pendekatan metode ilmiah.",
            scientificContext = "Pembelajaran Biologi Fase E menjembatani kearifan lokal masyarakat sekitar Pegunungan Muria dengan konsep ekologi, taksonomi, dan fitokimia tumbuhan.",
            relatedChapterId = "bab_10_kp1"
        ),
        GlossaryTerm(
            id = "mitoni_mapati",
            term = "Tradisi Mitoni & Mapati",
            shortDefinition = "Ritual budaya Jawa pada usia kehamilan empat bulan (mapati) dan tujuh bulan (mitoni) yang kerap menyertakan buah Parijoto sebagai simbol doa.",
            scientificContext = "Secara ilmiah, tradisi ini merupakan warisan sosial-budaya; kandungan senyawa alami pada buah dibahas dalam kerangka botani-fitokimia, bukan sebagai klaim obat medis.",
            relatedChapterId = "bab_10_kp1"
        ),
        GlossaryTerm(
            id = "metabolit_fitokimia",
            term = "Fitokimia (β-sitosterol, Flavonoid, Saponin, Tanin)",
            shortDefinition = "Kelompok metabolit sekunder tumbuhan yang berperan dalam pertahanan biologis dan respons stres lingkungan tumbuhan.",
            scientificContext = "Kajian literatur melaporkan keberadaan β-sitosterol, flavonoid, saponin, dan tanin pada Parijoto; studi laboratorium bersifat awal dan tidak menjadi klaim penyembuhan klinis.",
            relatedChapterId = "bab_10_kp1"
        ),
        GlossaryTerm(
            id = "bioprospeksi",
            term = "Bioprospeksi",
            shortDefinition = "Eksplorasi sistematis keanekaragaman hayati untuk menemukan sumber daya genetik atau senyawa biokimia bernilai ekonomi dan ilmiah.",
            scientificContext = "Permintaan buah dan bibit Parijoto untuk riset maupun produk olahan lokal meningkatkan nilai ekonomi sekaligus menekan populasi alaminya bila tidak dikendalikan.",
            relatedChapterId = "bab_11_kp2"
        ),
        GlossaryTerm(
            id = "paradoks_konservasi",
            term = "Paradoks Konservasi",
            shortDefinition = "Situasi ketika tingginya minat dan pemanfaatan suatu spesies populer justru mempercepat kelangkaan populasi alaminya di alam.",
            scientificContext = "Semakin dikenalnya Parijoto oleh wisatawan dan pelaku bioprospeksi, semakin besar risiko pemanenan berlebih dari habitat hutan Muria apabila tanpa budidaya terkendali.",
            relatedChapterId = "bab_11_kp2"
        ),
        GlossaryTerm(
            id = "deforestasi_mikroklimat",
            term = "Deforestasi & Mikroklimat",
            shortDefinition = "Hilangnya tutupan kanopi pohon yang mengubah kondisi iklim skala kecil (suhu, kelembapan udara, dan intensitas radiasi matahari).",
            scientificContext = "Pembukaan hutan mengurangi kelembapan nisbi dan menaikkan radiasi langsung ke strata bawah tempat Medinilla speciosa tumbuh.",
            relatedChapterId = "bab_11_kp2"
        ),
        GlossaryTerm(
            id = "fotoinhibisi",
            term = "Fotoinhibisi",
            shortDefinition = "Penurunan efisiensi fotosintesis akibat paparan energi cahaya berlebih yang merusak kompleks fotosistem II pada tumbuhan naungan.",
            scientificContext = "Karena Parijoto beradaptasi dengan naungan kanopi, hilangnya pohon penaung dapat memicu stres cahaya berlebih dan fotoinhibisi.",
            relatedChapterId = "bab_11_kp2"
        ),
        GlossaryTerm(
            id = "turgor_plasmolisis_desikasi",
            term = "Tekanan Turgor, Plasmolisis & Desikasi",
            shortDefinition = "Rangkaian respons sel tumbuhan akibat defisit air: menurunnya tekanan vakuola ke dinding sel (turgor), mengerutnya membran sel (plasmolisis), hingga kekeringan jaringan (desikasi).",
            scientificContext = "Kelembapan rendah akibat deforestasi meningkatkan laju transpirasi melebihi serapan air sehingga menurunkan turgor dan mengancam kelangsungan hidup bibit muda.",
            relatedChapterId = "bab_11_kp2"
        ),
        GlossaryTerm(
            id = "konservasi_insitu_exsitu",
            term = "Konservasi In-Situ & Ex-Situ",
            shortDefinition = "Pelestarian spesies di habitat alaminya (in-situ) dan di luar habitat alaminya seperti kebun raya atau laboratorium kultur (ex-situ).",
            scientificContext = "Kombinasi perlindungan kawasan Pegunungan Muria (in-situ) dan perbanyakan bibit budidaya (ex-situ) menekan pengambilan liar di hutan.",
            relatedChapterId = "bab_11_kp2"
        ),
        GlossaryTerm(
            id = "totipotensi_kultur_jaringan",
            term = "Totipotensi & Kultur Jaringan",
            shortDefinition = "Kemampuan satu sel/jaringan tumbuhan beregenerasi menjadi individu utuh dalam media steril bernutrisi (perbanyakan in vitro).",
            scientificContext = "Teknik kultur jaringan memanfaatkan sifat totipotensi untuk menghasilkan banyak bibit Parijoto seragam tanpa mengambil induk baru dari hutan.",
            relatedChapterId = "bab_11_kp2"
        ),
        GlossaryTerm(
            id = "indikasi_geografis",
            term = "Indikasi Geografis (IG)",
            shortDefinition = "Tanda perlindungan hukum bagi produk yang memiliki reputasi dan karakteristik khas karena faktor lingkungan geografis serta kearifan lokal suatu daerah.",
            scientificContext = "Pengembangan IG Parijoto Muria mendorong masyarakat menjaga ekosistem asli Muria agar kualitas khas produk tetap diakui dan berkelanjutan.",
            relatedChapterId = "bab_11_kp2"
        ),
        GlossaryTerm(
            id = "ornitokori",
            term = "Ornitokori",
            shortDefinition = "Proses penyebaran biji tumbuhan yang dibantu oleh burung pemakan buah (frugivora).",
            scientificContext = "Warna buah Parijoto yang mencolok menarik burung hutan Pegunungan Muria; biji tetap utuh saat melewati saluran cerna burung dan tersebar ke lokasi kanopi baru.",
            relatedChapterId = "bab_11_kp2"
        )
    )

    val conceptMapNodes: List<ConceptMapNode> = listOf(
        ConceptMapNode(
            id = "node_biodiv",
            title = "Keanekaragaman Hayati",
            subtitle = "Tingkat Gen • Jenis • Ekosistem",
            category = "Konsep Inti",
            targetChapterId = "bab_10_kp1",
            connectedToIds = listOf("node_parijoto")
        ),
        ConceptMapNode(
            id = "node_parijoto",
            title = "Medinilla speciosa (Parijoto)",
            subtitle = "Flora endemik/khas lereng lembap Pegunungan Muria",
            category = "Spesies Fokus",
            targetChapterId = "bab_10_kp1",
            connectedToIds = listOf("node_etnosains", "node_ekofisiologi")
        ),
        ConceptMapNode(
            id = "node_etnosains",
            title = "Etnosains & Fitokimia",
            subtitle = "Tradisi Mitoni/Mapati • β-sitosterol, Flavonoid, Saponin, Tanin",
            category = "KP 1",
            targetChapterId = "bab_10_kp1",
            connectedToIds = listOf("node_konservasi")
        ),
        ConceptMapNode(
            id = "node_ekofisiologi",
            title = "Ancaman & Cekaman Ekofisiologi",
            subtitle = "Bioprospeksi • Deforestasi • Mikroklimat • Fotoinhibisi • Turgor/Plasmolisis/Desikasi",
            category = "KP 2",
            targetChapterId = "bab_11_kp2",
            connectedToIds = listOf("node_konservasi")
        ),
        ConceptMapNode(
            id = "node_konservasi",
            title = "Strategi Konservasi Terpadu",
            subtitle = "In-Situ & Ex-Situ • Totipotensi/Kultur Jaringan • Indikasi Geografis • Ornitokori",
            category = "Solusi PBL",
            targetChapterId = "bab_11_kp2",
            connectedToIds = listOf("node_refleksi")
        ),
        ConceptMapNode(
            id = "node_refleksi",
            title = "Argumentasi CER & Aksi Nyata",
            subtitle = "Sintesis ilmiah & kampanye konservasi Parijoto",
            category = "Evaluasi",
            targetChapterId = "bab_13_latihan_refleksi",
            connectedToIds = emptyList()
        )
    )

    val scientificReferences: List<ScientificReference> = listOf(
        ScientificReference(
            id = "ref_1",
            citation = "Sumber Modul Utama: MODUL WAK JAMIK (4).pdf — E-Modul Biologi SMA Kelas X Fase E Berbasis Problem Based Learning Etnosains Parijoto.",
            topicArea = "Atribusi Dokumen Sumber Pembelajaran"
        ),
        ScientificReference(
            id = "ref_2",
            citation = "Kementerian Pendidikan, Kebudayaan, Riset, dan Teknologi. (2022). Capaian Pembelajaran Biologi SMA/MA Fase E Kurikulum Merdeka.",
            topicArea = "Kurikulum & Keanekaragaman Hayati"
        ),
        ScientificReference(
            id = "ref_3",
            citation = "Literatur Botani & Fitokimia Melastomataceae: Identifikasi morfologi Medinilla speciosa dan profil metabolit sekunder (β-sitosterol, flavonoid, saponin, tanin) dalam konteks kajian non-klinis.",
            topicArea = "Botani & Metabolit Sekunder"
        ),
        ScientificReference(
            id = "ref_4",
            citation = "Ekologi Hutan Pegunungan & Bioteknologi Tumbuhan: Hubungan tutupan kanopi terhadap mikroklimat, fotoinhibisi, cekaman air, kultur jaringan (totipotensi), Indikasi Geografis, dan interaksi burung penyebar biji (ornitokori).",
            topicArea = "Ekofisiologi & Konservasi Hayati"
        )
    )

    val practiceQuestions: List<PracticeQuestionItem> = listOf(
        PracticeQuestionItem(
            id = "pq_1",
            prompt = "Mengapa pembukaan tutupan kanopi hutan (deforestasi) di lereng Muria dapat mengganggu pertumbuhan Parijoto (Medinilla speciosa)?",
            options = listOf(
                "Cahaya berlebih dan penurunan kelembapan memicu fotoinhibisi, turunnya tekanan turgor, hingga desikasi jaringan",
                "Parijoto membutuhkan cahaya matahari penuh bersuhu kering agar daunnya menebal",
                "Hilangnya kanopi mempercepat proses kultur jaringan alami di tanah terbuka",
                "Burung penyebar biji hanya dapat bertengger di lahan tanpa pohon"
            ),
            correctIndex = 0,
            explanation = "Parijoto beradaptasi pada hutan pegunungan lembap bertutupan kanopi rapat. Hilangnya kanopi meningkatkan intensitas cahaya dan menurunkan kelembapan mikro sehingga memicu fotoinhibisi dan cekaman defisit air (penurunan turgor, plasmolisis, desikasi)."
        ),
        PracticeQuestionItem(
            id = "pq_2",
            prompt = "Manakah pasangan yang paling tepat untuk membedakan pengetahuan budaya dengan bukti ilmiah terkait Parijoto?",
            options = listOf(
                "Mitoni/mapati merupakan simbol harapan kultural masyarakat Muria; kajian ilmiah meneliti karakter taksonomi, ekologi, dan metabolit sekunder tumbuhan",
                "Tradisi mitoni membuktikan buah Parijoto dapat menggantikan seluruh pemeriksaan medis dokter",
                "Kandungan flavonoid membuktikan tradisi budaya Jawa berasal dari laboratorium modern",
                "Tidak ada hubungan antara pelestarian budaya lokal dan kelestarian habitat tumbuhan"
            ),
            correctIndex = 0,
            explanation = "Etnosains menghargai tradisi mitoni dan mapati sebagai kearifan budaya tanpa mencampuradukkannya dengan klaim medis. Pendekatan ilmiah memvalidasi aspek botani, ekologi, dan kandungan senyawa alami tumbuhan secara objektif."
        ),
        PracticeQuestionItem(
            id = "pq_3",
            prompt = "Strategi manakah yang paling tepat untuk mengatasi paradoks konservasi Parijoto akibat meningkatnya permintaan bioprospeksi?",
            options = listOf(
                "Memadukan konservasi in-situ di habitat Muria, perbanyakan ex-situ melalui kultur jaringan berbasis totipotensi, serta tata kelola Indikasi Geografis",
                "Mengambil seluruh buah liar di hutan agar segera dimanfaatkan sebelum punah",
                "Menyingkirkan burung pemakan buah karena dianggap memakan hasil panen Parijoto",
                "Membuka seluruh kanopi hutan supaya luas tanam Parijoto menjadi lebih terang"
            ),
            correctIndex = 0,
            explanation = "Kombinasi konservasi in-situ (termasuk menjaga burung agen ornitokori dan tutupan kanopi), perbanyakan ex-situ (kultur jaringan/totipotensi), dan perlindungan Indikasi Geografis menjaga kelestarian sekaligus nilai ekonomi berkelanjutan."
        )
    )

    val chapters: List<ModuleChapter> = listOf(
        ModuleChapter(
            id = "bab_01_pendahuluan",
            type = ModuleChapterType.INTRODUCTION,
            title = "1. Pendahuluan",
            subtitle = "Mengenal isu nyata keanekaragaman hayati di lereng Pegunungan Muria",
            estimatedMinutes = 8,
            paragraphs = listOf(
                "E-Modul Parijoto dirancang sebagai bahan ajar Biologi SMA Kelas X Fase E yang memadukan konteks lokal masyarakat Pegunungan Muria dengan penyelidikan ilmiah menggunakan model Problem Based Learning (PBL).",
                "Tumbuhan Parijoto (Medinilla speciosa) dikenal luas oleh masyarakat Jawa Tengah melalui tradisi budaya maupun potensi ekonominya. Namun, tekanan lingkungan berupa alih fungsi lahan serta pemanenan alami yang tidak terkendali menghadirkan tantangan pelestarian keanekaragaman hayati.",
                "Melalui modul dua format ini (PDF berizin dan materi digital interaktif), murid diajak mengkaji fenomena etnosains secara kritis, memisahkan tradisi budaya dari bukti ilmiah, dan merumuskan solusi konservasi berkelanjutan."
            ),
            highlights = listOf(
                "Konteks lokal Pegunungan Muria untuk pembelajaran Biologi kontekstual",
                "Mengintegrasikan literasi sains, etnosains, dan aksi pelestarian hayati"
            ),
            illustration = IllustrationCredit(
                drawableKey = "img_parijoto_hero",
                title = "Ilustrasi Ekosistem Parijoto (Sementara)",
                caption = "Gambaran ekosistem hutan pegunungan lembap sebagai habitat Medinilla speciosa.",
                attributionText = "Aset ilustrasi orisinal sementara aplikasi E-Modul Parijoto (bukan salinan gambar dari MODUL WAK JAMIK (4).pdf)."
            ),
            keyTermIds = listOf("medinilla_speciosa", "etnosains")
        ),
        ModuleChapter(
            id = "bab_02_capaian",
            type = ModuleChapterType.LEARNING_OUTCOMES,
            title = "2. Capaian Pembelajaran",
            subtitle = "Capaian Pembelajaran Biologi SMA/MA Fase E",
            estimatedMinutes = 5,
            paragraphs = listOf(
                "Pada akhir Fase E, murid memiliki kemampuan menciptakan solusi atas permasalahan berdasarkan isu lokal, nasional, atau global terkait pemahaman keanekaragaman makhluk hidup dan peranannya dalam ekosistem.",
                "Murid mengembangkan keterampilan proses inkuiri meliputi mengamati, mempertanyakan dan memprediksi, merencanakan dan melakukan penyelidikan, menganalisis data kuantitatif, serta mengevaluasi dan mengomunikasikan argumen ilmiah berbasis bukti."
            ),
            highlights = listOf(
                "Pemahaman keanekaragaman hayati tingkat gen, spesies, dan ekosistem",
                "Penguasaan keterampilan proses sains dan argumentasi Claim–Evidence–Reasoning (CER)"
            )
        ),
        ModuleChapter(
            id = "bab_03_tujuan",
            type = ModuleChapterType.LEARNING_OBJECTIVES,
            title = "3. Tujuan Pembelajaran",
            subtitle = "Target kompetensi yang dicapai melalui 2 kegiatan pembelajaran",
            estimatedMinutes = 5,
            paragraphs = listOf(
                "1. Mengidentifikasi tingkatan keanekaragaman hayati (gen, jenis/spesies, dan ekosistem) melalui studi spesies Parijoto (Medinilla speciosa).",
                "2. Menelaah keterkaitan pengetahuan lokal masyarakat Muria (tradisi mitoni dan mapati) dengan bukti ilmiah botani dan senyawa bioaktif secara objektif tanpa membuat klaim medis yang belum teruji klinis.",
                "3. Menganalisis hubungan tutupan kanopi, mikroklimat, cekaman defisit air (fotoinhibisi, penurunan turgor, plasmolisis, dan desikasi) terhadap populasi Parijoto.",
                "4. Merancang strategi konservasi in-situ dan ex-situ (totipotensi/kultur jaringan, Indikasi Geografis, dan pelestarian agen ornitokori) dalam bentuk argumen CER dan kampanye digital."
            ),
            keyTermIds = listOf("keanekaragaman_gen", "keanekaragaman_spesies", "keanekaragaman_ekosistem")
        ),
        ModuleChapter(
            id = "bab_04_deskripsi",
            type = ModuleChapterType.MODULE_DESCRIPTION,
            title = "4. Deskripsi Modul",
            subtitle = "Struktur Problem Based Learning & integrasi etnosains",
            estimatedMinutes = 5,
            paragraphs = listOf(
                "Modul ini berfokus pada studi kasus ekologi-budaya Parijoto yang terbagi menjadi dua unit inti: Kegiatan Pembelajaran 1 (Etnosains Parijoto) dan Kegiatan Pembelajaran 2 (Pemanfaatan dan Konservasi Parijoto).",
                "Seluruh aktivitas disusun mengikuti 5 sintaks PBL: (1) Orientasi pada masalah, (2) Pengorganisasian kelompok, (3) Penyelidikan individu dan kelompok, (4) Pengembangan & penyajian karya CER serta kampanye digital, dan (5) Analisis serta evaluasi proses pemecahan masalah."
            ),
            highlights = listOf(
                "Tersedia dalam format PDF berizin (Firebase Storage) dan materi digital interaktif",
                "Catatan Hak Cipta: Konten digital ini merupakan kerangka orisinal sementara sambil menjaga atribusi sumber MODUL WAK JAMIK (4).pdf"
            )
        ),
        ModuleChapter(
            id = "bab_05_alokasi_waktu",
            type = ModuleChapterType.TIME_ALLOCATION,
            title = "5. Alokasi Waktu",
            subtitle = "4 Jam Pelajaran (4 × 45 menit) dalam 2 Pertemuan",
            estimatedMinutes = 4,
            paragraphs = listOf(
                "Total waktu pembelajaran modul adalah 4 JP (4 × 45 menit = 180 menit) yang dilaksanakan dalam 2 pertemuan tatap muka terstruktur.",
                "Pertemuan 1 (2 × 45 menit): Eksplorasi Kegiatan Pembelajaran 1 (Etnosains Parijoto), Pre-Test diagnostik, serta Fase 1–2 PBL (orientasi masalah dan organisasi kelompok).",
                "Pertemuan 2 (2 × 45 menit): Eksplorasi Kegiatan Pembelajaran 2 (Konservasi & Ekofisiologi), Fase 3–5 PBL (analisis data kuantitatif, penyusunan CER, kampanye digital, refleksi), serta Post-Test."
            )
        ),
        ModuleChapter(
            id = "bab_06_prasyarat",
            type = ModuleChapterType.PREREQUISITES,
            title = "6. Prasyarat",
            subtitle = "Pengetahuan awal sebelum mempelajari E-Modul Parijoto",
            estimatedMinutes = 4,
            paragraphs = listOf(
                "Sebelum memulai modul ini, murid diharapkan telah memahami ciri-ciri umum makhluk hidup, komponen biotik dan abiotik dalam ekosistem, serta konsep dasar sel tumbuhan dan proses fotosintesis.",
                "Kemampuan dasar membaca tabel/grafik sederhana juga diperlukan untuk menafsirkan data tutupan kanopi, kelembapan udara, dan kepadatan populasi Parijoto pada Fase 3 PBL."
            )
        ),
        ModuleChapter(
            id = "bab_07_petunjuk",
            type = ModuleChapterType.USAGE_GUIDE,
            title = "7. Petunjuk Penggunaan",
            subtitle = "Panduan belajar bagi murid dan guru pengampu",
            estimatedMinutes = 5,
            paragraphs = listOf(
                "Bagi Murid: (1) Pastikan sudah bergabung ke kelas Biologi menggunakan kode kelas dari guru; (2) Pelajari materi berurutan dari Bab 1 hingga Bab 13 dan tandai setiap bab yang selesai dibaca; (3) Ketuk istilah berwarna atau buka Glosarium bila menemukan istilah ilmiah baru; (4) Lanjutkan ke menu PBL dan Asesmen sesuai arahan guru.",
                "Bagi Guru: (1) Pantau progres baca serta ketercapaian kelompok pada kelas ampuan; (2) Gunakan dokumen PDF berizin bila akses kelas dan izin pemegang hak cipta telah diaktifkan; (3) Bimbing diskusi etnosains agar murid membedakan nilai budaya dengan klaim ilmiah yang terverifikasi."
            )
        ),
        ModuleChapter(
            id = "bab_08_glosarium",
            type = ModuleChapterType.GLOSSARY,
            title = "8. Glosarium Interaktif",
            subtitle = "Ketuk setiap istilah Biologi dan etnosains untuk membuka definisi ilmiah lengkap",
            estimatedMinutes = 8,
            paragraphs = listOf(
                "Glosarium menghimpun istilah inti keanekaragaman hayati, botani Medinilla speciosa, fitokimia, cekaman ekofisiologi, serta strategi konservasi yang dibahas sepanjang modul.",
                "Ketuk kartu atau chip istilah di bawah untuk memunculkan penjelasan ringkas beserta keterkaitannya dengan ekologi Parijoto."
            ),
            keyTermIds = glossaryTerms.map { it.id }
        ),
        ModuleChapter(
            id = "bab_09_peta_konsep",
            type = ModuleChapterType.CONCEPT_MAP,
            title = "9. Peta Konsep",
            subtitle = "Visualisasi alur keterkaitan konsep keanekaragaman hayati hingga konservasi Parijoto",
            estimatedMinutes = 7,
            paragraphs = listOf(
                "Peta konsep di bawah memetakan hubungan sebab-akibat dari tingkat keanekaragaman hayati, fenomena etnosains masyarakat Muria, ancaman deforestasi dan cekaman fisiologis tumbuhan, hingga solusi konservasi terpadu.",
                "Ketuk setiap simpul pada peta konsep untuk meninjau ringkasan dan melompat langsung ke kegiatan pembelajaran terkait."
            )
        ),
        ModuleChapter(
            id = "bab_10_kp1",
            type = ModuleChapterType.ACTIVITY_1_ETHNOSCIENCE,
            title = "10. Kegiatan Pembelajaran 1: Etnosains Parijoto",
            subtitle = "Keanekaragaman hayati, pengetahuan lokal Muria, tradisi mitoni/mapati, dan profil fitokimia",
            estimatedMinutes = 45,
            paragraphs = listOf(
                "Keanekaragaman Hayati Gen, Spesies, dan Ekosistem: Pada tingkat gen, individu Medinilla speciosa menunjukkan variasi ukuran buah dan ketahanan fisiologis. Pada tingkat spesies, Parijoto merupakan anggota famili Melastomataceae yang dapat dibedakan dari spesies kerabatnya. Pada tingkat ekosistem, Parijoto menempati ekosistem hutan pegunungan lembap bertutupan kanopi rapat.",
                "Karakteristik Medinilla speciosa: Tumbuhan perdu/epifit berdaun hijau mengilap dengan pertulangan daun melengkung (akrodromus), bunga tersusun dalam malai berwarna merah muda keunguan, dan buah beri kecil bergerombol berwarna ungu kemerahan saat masak.",
                "Pengetahuan Lokal Masyarakat Muria & Tradisi Mitoni/Mapati: Dalam tradisi masyarakat sekitar Muria, buah Parijoto sering hadir pada upacara mapati (empat bulan kehamilan) dan mitoni (tujuh bulan kehamilan) sebagai simbol harapan kebaikan keluarga.",
                "Kajian Fitokimia Sumber: Kajian botani dan kimia bahan alam melaporkan adanya golongan senyawa metabolit sekunder pada tumbuhan Parijoto, antara lain β-sitosterol, flavonoid, saponin, dan tanin yang secara ekologis berperan bagi tumbuhan."
            ),
            highlights = listOf(
                "3 tingkat biodiversitas: Gen (variasi buah), Spesies (Medinilla speciosa), Ekosistem (hutan pegunungan lembap)",
                "Senyawa fitokimia yang dikaji: β-sitosterol, flavonoid, saponin, dan tanin"
            ),
            separationCallout = CulturalVsScientificCallout(
                traditionalContextTitle = "Klaim & Makna Tradisional (Budaya Lokal)",
                traditionalContextText = "Dalam tradisi mitoni dan mapati masyarakat Muria, buah Parijoto dimaknai secara simbolik sebagai doa keteladanan dan harapan kesehatan bagi ibu serta bayi.",
                scientificEvidenceTitle = "Bukti Ilmiah Penelitian (Botani & Fitokimia)",
                scientificEvidenceText = "Penelitian ilmiah mengidentifikasi profil senyawa metabolit sekunder seperti β-sitosterol, flavonoid, saponin, dan tanin serta aktivitas antioksidan secara in vitro/praklinis awal yang masih memerlukan pembuktian ilmiah ketat.",
                nonMedicalDisclaimer = "Pembelajaran ini tidak membuat klaim medis baru atau menganjurkan Parijoto sebagai pengganti terapi medis klinis."
            ),
            illustration = IllustrationCredit(
                drawableKey = "ic_parijoto_emblem",
                title = "Ilustrasi Botani Simbolik Parijoto (Sementara)",
                caption = "Representasi visual buah bergerombol dan daun berurat melengkung khas Melastomataceae.",
                attributionText = "Aset ilustrasi sementara orisinal aplikasi E-Modul Parijoto; atribusi modul sumber: MODUL WAK JAMIK (4).pdf."
            ),
            keyTermIds = listOf(
                "keanekaragaman_gen",
                "keanekaragaman_spesies",
                "keanekaragaman_ekosistem",
                "medinilla_speciosa",
                "etnosains",
                "mitoni_mapati",
                "metabolit_fitokimia"
            ),
            relatedActivityLabel = "Lanjut ke Fase 1–2 PBL (Orientasi & Kelompok)",
            relatedTarget = RelatedActivityTarget.PBL_FLOW
        ),
        ModuleChapter(
            id = "bab_11_kp2",
            type = ModuleChapterType.ACTIVITY_2_CONSERVATION,
            title = "11. Kegiatan Pembelajaran 2: Pemanfaatan dan Konservasi Parijoto",
            subtitle = "Bioprospeksi, paradoks konservasi, cekaman mikroklimat, kultur jaringan, IG, dan ornitokori",
            estimatedMinutes = 45,
            paragraphs = listOf(
                "Bioprospeksi dan Paradoks Konservasi: Tingginya minat penelitian fitokimia serta wisata religi/kuliner mendorong praktik bioprospeksi buah dan bibit Parijoto. Tanpa tata kelola budidaya, popularitas ini memicu paradoks konservasi: spesies bernilai tinggi justru makin terancam populasinya di habitat asli akibat pemanenan berlebih.",
                "Deforestasi, Mikroklimat, dan Cekaman Fisiologis: Pembukaan tutupan kanopi hutan (deforestasi) menurunkan kelembapan udara dan meningkatkan paparan cahaya matahari langsung. Pada tumbuhan naungan seperti Medinilla speciosa, kelebihan cahaya memicu fotoinhibisi (penurunan efisiensi fotosintesis), sedangkan peningkatan transpirasi menyebabkan defisit air sehingga tekanan turgor sel menurun, terjadi plasmolisis pada sel tumbuhan, hingga desikasi (pengeringan jaringan).",
                "Konservasi In-Situ & Ex-Situ serta Kultur Jaringan: Perlindungan habitat alami di kawasan Muria (in-situ) perlu dipadukan dengan budidaya di luar habitat (ex-situ). Pemanfaatan sifat totipotensi sel melalui teknik kultur jaringan memungkinkan perbanyakan ribuan bibit sehat secara steril tanpa merusak populasi induk liar.",
                "Indikasi Geografis (IG) dan Ornitokori: Pengelolaan Indikasi Geografis memberikan identitas ekonomi terproteksi bagi petani Muria agar menjaga keaslian lingkungan tumbuhnya. Di sisi ekologis, burung pemakan buah frugivora berperan sebagai agen ornitokori yang menyebarkan biji Parijoto secara alami antarpepohonan."
            ),
            highlights = listOf(
                "Deforestasi merusak mikroklimat → fotoinhibisi + penurunan turgor + plasmolisis + desikasi",
                "Solusi terpadu: konservasi in-situ (jaga kanopi & burung ornitokori) + ex-situ (kultur jaringan/totipotensi) + Indikasi Geografis"
            ),
            illustration = IllustrationCredit(
                drawableKey = "img_muria_conservation",
                title = "Ilustrasi Kanopi Hutan Muria & Konservasi (Sementara)",
                caption = "Tutupan kanopi rapat menjaga mikroklimat lembap bagi Parijoto dan mendukung jalur jelajah burung agen ornitokori.",
                attributionText = "Aset ilustrasi sementara orisinal aplikasi E-Modul Parijoto; atribusi modul sumber: MODUL WAK JAMIK (4).pdf."
            ),
            keyTermIds = listOf(
                "bioprospeksi",
                "paradoks_konservasi",
                "deforestasi_mikroklimat",
                "fotoinhibisi",
                "turgor_plasmolisis_desikasi",
                "konservasi_insitu_exsitu",
                "totipotensi_kultur_jaringan",
                "indikasi_geografis",
                "ornitokori"
            ),
            relatedActivityLabel = "Lanjut ke Fase 3–4 PBL (Analisis Data & CER)",
            relatedTarget = RelatedActivityTarget.PBL_FLOW
        ),
        ModuleChapter(
            id = "bab_12_rangkuman",
            type = ModuleChapterType.SUMMARY,
            title = "12. Rangkuman",
            subtitle = "Sintesis konsep kunci KP 1 dan KP 2 E-Modul Parijoto",
            estimatedMinutes = 8,
            paragraphs = listOf(
                "1. Parijoto (Medinilla speciosa) merupakan flora penting Pegunungan Muria yang merepresentasikan keanekaragaman hayati tingkat gen, spesies, dan ekosistem sekaligus bagian dari tradisi etnosains Jawa (mitoni dan mapati).",
                "2. Pendekatan ilmiah membedakan makna simbolik budaya dengan data penelitian botani-fitokimia (β-sitosterol, flavonoid, saponin, tanin) tanpa melakukan klaim medis yang tidak berdasar.",
                "3. Hilangnya tutupan kanopi mengubah mikroklimat dan memicu fotoinhibisi serta cekaman defisit air (penurunan tekanan turgor, plasmolisis, dan desikasi) yang memperparah risiko kepunahan di tengah tingginya permintaan bioprospeksi.",
                "4. Pelestarian efektif memadukan konservasi in-situ (menjaga kanopi dan agen ornitokori), konservasi ex-situ (kultur jaringan memanfaatkan totipotensi), serta penguatan nilai berkelanjutan melalui Indikasi Geografis."
            ),
            highlights = listOf(
                "Menjaga kanopi dan burung pemakan buah sama pentingnya dengan teknologi kultur jaringan di laboratorium"
            )
        ),
        ModuleChapter(
            id = "bab_13_latihan_refleksi",
            type = ModuleChapterType.PRACTICE_REFLECTION,
            title = "13. Latihan dan Refleksi",
            subtitle = "Cek pemahaman formatif (konten orisinal sementara) serta kesiapan menuju aktivitas PBL & Asesmen",
            estimatedMinutes = 15,
            paragraphs = listOf(
                "Jawablah pertanyaan latihan konseptual berikut untuk mengecek pemahaman sebelum mengerjakan lembar penyelidikan PBL maupun Post-Test resmi.",
                "Tuliskan pula catatan refleksi singkat mengenai peranmu sebagai pelajar dalam menjaga keseimbangan antara pemanfaatan sumber daya hayati dan pelestariannya."
            ),
            relatedActivityLabel = "Buka Evaluasi & Asesmen Resmi",
            relatedTarget = RelatedActivityTarget.ASSESSMENT
        )
    )
}
