const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "gen-lang-client-0784447077";
const DATABASE_ID = "ai-studio-android-emodulpa-8894a454-7b33-438f-8c89-7421efd0c33d";

const TEACHER_1_UID = "teacher_01";
const STUDENT_1_UID = "student_01";
const STUDENT_2_UID = "student_02";
const UNAPPROVED_STUDENT_UID = "student_unapproved";

const [firestoreHost, firestorePortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const firestorePort = parseInt(firestorePortStr, 10);

const [storageHost, storagePortStr] = (process.env.FIREBASE_STORAGE_EMULATOR_HOST || "127.0.0.1:9199").split(":");
const storagePort = parseInt(storagePortStr, 10);

function getNamedFirestore(ctx) {
  return typeof ctx.firestore === "function"
    ? ctx.firestore(DATABASE_ID)
    : ctx.firestore;
}

before(async () => {
  const firestoreRules = fs.readFileSync("./firestore.rules", "utf8");
  const storageRules = fs.readFileSync("./storage.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: firestoreRules,
      host: firestoreHost,
      port: firestorePort,
    },
    storage: {
      rules: storageRules,
      host: storageHost,
      port: storagePort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
    await testEnv.clearStorage();
  }
});

async function seedStorageFixture() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = getNamedFirestore(ctx);
    const past = new Date(Date.now() - 10_000);

    await db.collection("users").doc(TEACHER_1_UID).set({
      uid: TEACHER_1_UID,
      email: "guru1@sekolah.sch.id",
      displayName: "Ibu Sari, S.Pd.",
      role: "TEACHER",
      schoolId: "sma_1",
      isApproved: true,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("users").doc(STUDENT_1_UID).set({
      uid: STUDENT_1_UID,
      email: "murid1@sekolah.sch.id",
      displayName: "Alya Putri",
      role: "STUDENT",
      schoolId: "sma_1",
      isApproved: true,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("users").doc(STUDENT_2_UID).set({
      uid: STUDENT_2_UID,
      email: "murid2@sekolah.sch.id",
      displayName: "Bagas Pratama",
      role: "STUDENT",
      schoolId: "sma_1",
      isApproved: true,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("users").doc(UNAPPROVED_STUDENT_UID).set({
      uid: UNAPPROVED_STUDENT_UID,
      email: "pending@sekolah.sch.id",
      displayName: "Murid Belum Disetujui",
      role: "STUDENT",
      schoolId: "sma_1",
      isApproved: false,
      createdAt: past,
      updatedAt: past,
    });

    await db.collection("classes").doc("class_1").set({
      schoolId: "sma_1",
      name: "X-1 Biologi",
      classCode: "PRJ10A",
      teacherId: TEACHER_1_UID,
      isActive: true,
      studentCount: 1,
      studentUids: [STUDENT_1_UID],
      createdAt: past,
      updatedAt: past,
    });

    // Modul 1: memiliki izin tertulis aktif untuk Guru 1 & Murid 1
    await db.collection("modules").doc("modul_berizin").set({
      schoolId: "sma_1",
      title: "E-Modul Parijoto Berizin",
      writtenPermission: true,
      allowedUids: [TEACHER_1_UID, STUDENT_1_UID, UNAPPROVED_STUDENT_UID],
    });

    // Modul 2: belum ada izin tertulis (writtenPermission = false)
    await db.collection("modules").doc("modul_terkunci").set({
      schoolId: "sma_1",
      title: "E-Modul Parijoto Menunggu Izin",
      writtenPermission: false,
      allowedUids: [TEACHER_1_UID, STUDENT_1_UID],
    });

    const storage = ctx.storage();
    await storage
      .ref("modules/modul_berizin/emodul.pdf")
      .put(Buffer.from("%PDF-1.4\n"), { contentType: "application/pdf" });
    await storage
      .ref("modules/modul_terkunci/emodul.pdf")
      .put(Buffer.from("%PDF-1.4\n"), { contentType: "application/pdf" });
  });
}

test("Storage: unauthenticated and unapproved users cannot read PDF or upload files", async () => {
  await seedStorageFixture();
  const unauthStorage = testEnv.unauthenticatedContext().storage();
  const unapprovedStorage = testEnv
    .authenticatedContext(UNAPPROVED_STUDENT_UID, { email_verified: true })
    .storage();

  await assertFails(unauthStorage.ref("modules/modul_berizin/emodul.pdf").getDownloadURL());
  await assertFails(
    unauthStorage
      .ref(`pbl_evidence/class_1/${STUDENT_1_UID}/foto.jpg`)
      .put(Buffer.from("img"), { contentType: "image/jpeg" })
  );

  await assertFails(unapprovedStorage.ref("modules/modul_berizin/emodul.pdf").getDownloadURL());
  await assertFails(
    unapprovedStorage
      .ref(`pbl_evidence/class_1/${UNAPPROVED_STUDENT_UID}/foto.jpg`)
      .put(Buffer.from("img"), { contentType: "image/jpeg" })
  );
});

test("Storage: licensed module PDF requires isApproved + allowedUids + writtenPermission == true and blocks client writes", async () => {
  await seedStorageFixture();
  const s1Storage = testEnv
    .authenticatedContext(STUDENT_1_UID, { email_verified: true })
    .storage();
  const s2Storage = testEnv
    .authenticatedContext(STUDENT_2_UID, { email_verified: true })
    .storage();

  await assertSucceeds(s1Storage.ref("modules/modul_berizin/emodul.pdf").getDownloadURL());
  await assertFails(s1Storage.ref("modules/modul_terkunci/emodul.pdf").getDownloadURL());
  await assertFails(s2Storage.ref("modules/modul_berizin/emodul.pdf").getDownloadURL());

  await assertFails(
    s1Storage
      .ref("modules/modul_berizin/ilegal.pdf")
      .put(Buffer.from("%PDF-1.4\n"), { contentType: "application/pdf" })
  );
});

test("Storage: pbl_evidence and digital_campaigns enforce class membership, owner UID, image MIME type, and 5 MB limit", async () => {
  await seedStorageFixture();
  const t1Storage = testEnv
    .authenticatedContext(TEACHER_1_UID, { email_verified: true })
    .storage();
  const s1Storage = testEnv
    .authenticatedContext(STUDENT_1_UID, { email_verified: true })
    .storage();
  const s2Storage = testEnv
    .authenticatedContext(STUDENT_2_UID, { email_verified: true })
    .storage();

  const validImage = Buffer.alloc(1024, 1);
  const oversizedImage = Buffer.alloc(5 * 1024 * 1024 + 10, 1);

  // Murid 1 (anggota class_1) boleh mengunggah gambar valid <= 5 MB pada foldernya sendiri
  await assertSucceeds(
    s1Storage
      .ref(`pbl_evidence/class_1/${STUDENT_1_UID}/observasi.jpg`)
      .put(validImage, { contentType: "image/jpeg" })
  );
  await assertSucceeds(
    s1Storage
      .ref(`digital_campaigns/class_1/${STUDENT_1_UID}/poster.png`)
      .put(validImage, { contentType: "image/png" })
  );

  // Guru 1 (pengampu class_1) boleh membaca berkas kelas; Murid 2 (bukan anggota class_1) ditolak membaca & menulis
  await assertSucceeds(
    t1Storage.ref(`pbl_evidence/class_1/${STUDENT_1_UID}/observasi.jpg`).getDownloadURL()
  );
  await assertFails(
    s2Storage.ref(`pbl_evidence/class_1/${STUDENT_1_UID}/observasi.jpg`).getDownloadURL()
  );
  await assertFails(
    s2Storage
      .ref(`pbl_evidence/class_1/${STUDENT_2_UID}/ilegal.jpg`)
      .put(validImage, { contentType: "image/jpeg" })
  );

  // Murid 1 tidak boleh menimpa folder milik UID lain
  await assertFails(
    s1Storage
      .ref(`digital_campaigns/class_1/${STUDENT_2_UID}/spoof.png`)
      .put(validImage, { contentType: "image/png" })
  );

  // Ditolak jika MIME bukan gambar atau ukuran > 5 MB atau kosong
  await assertFails(
    s1Storage
      .ref(`pbl_evidence/class_1/${STUDENT_1_UID}/script.html`)
      .put(Buffer.from("<script>alert(1)</script>"), { contentType: "text/html" })
  );
  await assertFails(
    s1Storage
      .ref(`digital_campaigns/class_1/${STUDENT_1_UID}/terlalu_besar.webp`)
      .put(oversizedImage, { contentType: "image/webp" })
  );
  await assertFails(
    s1Storage
      .ref(`digital_campaigns/class_1/${STUDENT_1_UID}/kosong.jpg`)
      .put(Buffer.alloc(0), { contentType: "image/jpeg" })
  );
});
