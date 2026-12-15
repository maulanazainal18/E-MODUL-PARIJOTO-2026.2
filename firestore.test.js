const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const TEACHER_1_UID = "teacher_01";
const TEACHER_1_EMAIL = "guru.biologi1@sekolah.sch.id";
const TEACHER_2_UID = "teacher_02";
const TEACHER_2_EMAIL = "guru.biologi2@sekolah.sch.id";
const INACTIVE_TEACHER_UID = "teacher_inactive";
const INACTIVE_TEACHER_EMAIL = "guru.nonaktif@sekolah.sch.id";
const STUDENT_1_UID = "student_01";
const STUDENT_1_EMAIL = "murid.x1@sekolah.sch.id";
const STUDENT_2_UID = "student_02";
const STUDENT_2_EMAIL = "murid.x2@sekolah.sch.id";
const UNAPPROVED_STUDENT_UID = "student_unapproved";
const UNAPPROVED_STUDENT_EMAIL = "murid.belumdisetujui@sekolah.sch.id";
const OTHER_EMAIL = "anonim@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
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
  }
});

async function seedUsers() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const past = new Date(Date.now() - 10000);
    await db.collection("users").doc(TEACHER_1_UID).set({
      uid: TEACHER_1_UID,
      email: TEACHER_1_EMAIL,
      displayName: "Ibu Sari, S.Pd.",
      photoUrl: "https://example.com/guru1.jpg",
      role: "TEACHER",
      schoolId: "sma_1",
      teacherNumber: "198501012010012001",
      isApproved: true,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("users").doc(TEACHER_2_UID).set({
      uid: TEACHER_2_UID,
      email: TEACHER_2_EMAIL,
      displayName: "Pak Budi, M.Pd.",
      photoUrl: "https://example.com/guru2.jpg",
      role: "TEACHER",
      schoolId: "sma_1",
      teacherNumber: "198304022009011003",
      isApproved: true,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("users").doc(INACTIVE_TEACHER_UID).set({
      uid: INACTIVE_TEACHER_UID,
      email: INACTIVE_TEACHER_EMAIL,
      displayName: "Guru Nonaktif",
      photoUrl: null,
      role: "TEACHER",
      schoolId: "sma_1",
      teacherNumber: "199001012015011002",
      isApproved: false,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("users").doc(STUDENT_1_UID).set({
      uid: STUDENT_1_UID,
      email: STUDENT_1_EMAIL,
      displayName: "Alya Putri",
      photoUrl: "https://example.com/murid1.jpg",
      role: "STUDENT",
      schoolId: "sma_1",
      studentNumber: "0081234567",
      isApproved: true,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("users").doc(STUDENT_2_UID).set({
      uid: STUDENT_2_UID,
      email: STUDENT_2_EMAIL,
      displayName: "Bagas Pratama",
      photoUrl: "https://example.com/murid2.jpg",
      role: "STUDENT",
      schoolId: "sma_1",
      studentNumber: "0081234568",
      isApproved: true,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("users").doc(UNAPPROVED_STUDENT_UID).set({
      uid: UNAPPROVED_STUDENT_UID,
      email: UNAPPROVED_STUDENT_EMAIL,
      displayName: "Murid Belum Disetujui",
      photoUrl: null,
      role: "STUDENT",
      schoolId: "sma_1",
      studentNumber: "0081234599",
      isApproved: false,
      createdAt: past,
      updatedAt: past,
    });
  });
}

test("Unauthenticated user cannot read or write any collection", async () => {
  await seedUsers();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(TEACHER_1_UID).get());
  await assertFails(unauthDb.collection("classes").where("teacherId", "==", TEACHER_1_UID).get());
  await assertFails(unauthDb.collection("class_codes").doc("PRJ10A").get());
  await assertFails(unauthDb.collection("pbl_progress").doc("p1").get());
});

test("Client app cannot auto-create users/{uid} and cannot escalate role or isApproved", async () => {
  await seedUsers();
  const strangerDb = testEnv.authenticatedContext("stranger_99", {
    email: OTHER_EMAIL,
    email_verified: true,
  }).firestore();

  await assertFails(
    strangerDb.collection("users").doc("stranger_99").set({
      uid: "stranger_99",
      email: OTHER_EMAIL,
      displayName: "Anonim",
      role: "STUDENT",
      schoolId: "sma_1",
      isApproved: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const studentDb = testEnv.authenticatedContext(STUDENT_1_UID, {
    email: STUDENT_1_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(studentDb.collection("users").doc(STUDENT_1_UID).get());
  await assertFails(studentDb.collection("users").doc(TEACHER_1_UID).get());

  await assertFails(
    studentDb.collection("users").doc(STUDENT_1_UID).update({
      role: "TEACHER",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    studentDb.collection("users").doc(STUDENT_1_UID).update({
      isApproved: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_1_UID).update({
      displayName: "Alya Putri Rahma",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Inactive user (isApproved == false) is blocked from profile updates and teacher privileges", async () => {
  await seedUsers();
  const inactiveDb = testEnv.authenticatedContext(INACTIVE_TEACHER_UID, {
    email: INACTIVE_TEACHER_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(inactiveDb.collection("users").doc(INACTIVE_TEACHER_UID).get());
  await assertFails(
    inactiveDb.collection("users").doc(INACTIVE_TEACHER_UID).update({
      displayName: "Aktifkan Sendiri",
      isApproved: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    inactiveDb.collection("grades").doc("g_inactive").set({
      studentId: STUDENT_1_UID,
      teacherId: INACTIVE_TEACHER_UID,
      classId: "class_x1",
      moduleId: "mod1",
      finalNumericGrade: 95,
    })
  );
});

test("Two teachers & two classes isolation: Teacher 1 cannot read or modify Teacher 2 class, members, groups, or tasks", async () => {
  await seedUsers();
  const t1Db = testEnv.authenticatedContext(TEACHER_1_UID, {
    email: TEACHER_1_EMAIL,
    email_verified: true,
  }).firestore();
  const t2Db = testEnv.authenticatedContext(TEACHER_2_UID, {
    email: TEACHER_2_EMAIL,
    email_verified: true,
  }).firestore();

  const now = new Date(Date.now() - 2000);

  // Guru 1 membuat Kelas 1 + Kode PRJ10A dalam satu batch/transaksi atomik
  await assertSucceeds(
    t1Db.runTransaction(async (tx) => {
      tx.set(t1Db.collection("classes").doc("class_1"), {
        schoolId: "sma_1",
        name: "X-1 Biologi Parijoto",
        description: "Kelas Guru 1",
        classCode: "PRJ10A",
        gradeLevel: "Kelas X",
        fase: "Fase E",
        teacherId: TEACHER_1_UID,
        teacherName: "Ibu Sari, S.Pd.",
        subject: "Biologi",
        academicYear: "2026/2027",
        isActive: true,
        studentCount: 0,
        studentUids: [],
        createdAt: now,
        updatedAt: now,
      });
      tx.set(t1Db.collection("class_codes").doc("PRJ10A"), {
        classId: "class_1",
        teacherId: TEACHER_1_UID,
        schoolId: "sma_1",
        isActive: true,
        createdAt: now,
        updatedAt: now,
      });
    })
  );

  // Guru 2 membuat Kelas 2 + Kode PRJ10B dalam satu transaksi
  await assertSucceeds(
    t2Db.runTransaction(async (tx) => {
      tx.set(t2Db.collection("classes").doc("class_2"), {
        schoolId: "sma_1",
        name: "X-2 Biologi Konservasi",
        description: "Kelas Guru 2",
        classCode: "PRJ10B",
        gradeLevel: "Kelas X",
        fase: "Fase E",
        teacherId: TEACHER_2_UID,
        teacherName: "Pak Budi, M.Pd.",
        subject: "Biologi",
        academicYear: "2026/2027",
        isActive: true,
        studentCount: 0,
        studentUids: [],
        createdAt: now,
        updatedAt: now,
      });
      tx.set(t2Db.collection("class_codes").doc("PRJ10B"), {
        classId: "class_2",
        teacherId: TEACHER_2_UID,
        schoolId: "sma_1",
        isActive: true,
        createdAt: now,
        updatedAt: now,
      });
    })
  );

  // Guru 1 membentuk kelompok dan tugas di Kelas 1
  await assertSucceeds(
    t1Db.collection("classes").doc("class_1").collection("groups").doc("grp_1").set({
      classId: "class_1",
      teacherId: TEACHER_1_UID,
      name: "Kelompok Muria 1",
      topicFocus: "Etnosains Mitoni",
      memberIds: [STUDENT_1_UID],
      memberNames: ["Alya Putri"],
      leaderId: STUDENT_1_UID,
      leaderName: "Alya Putri",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    t1Db.collection("classes").doc("class_1").collection("groups").doc("grp_1").collection("tasks").doc("task_1").set({
      classId: "class_1",
      groupId: "grp_1",
      teacherId: TEACHER_1_UID,
      title: "Identifikasi Senyawa Bioaktif",
      description: "Analisis β-sitosterol & flavonoid",
      assignedMemberId: STUDENT_1_UID,
      assignedMemberName: "Alya Putri",
      memberIds: [STUDENT_1_UID],
      status: "TODO",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Guru 1 hanya bisa list kelasnya sendiri, tidak bisa list atau get kelas Guru 2
  await assertSucceeds(t1Db.collection("classes").where("teacherId", "==", TEACHER_1_UID).get());
  await assertFails(t1Db.collection("classes").where("teacherId", "==", TEACHER_2_UID).get());
  await assertFails(t1Db.collection("classes").doc("class_2").get());
  await assertFails(
    t1Db.collection("classes").doc("class_2").update({
      name: "Dibajak Guru 1",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    t1Db.collection("class_codes").doc("PRJ10B").update({
      isActive: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    t1Db.collection("classes").doc("class_2").collection("groups").doc("grp_hijack").set({
      classId: "class_2",
      teacherId: TEACHER_1_UID,
      name: "Kelompok Ilegal",
      memberIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Guru 2 TIDAK BISA membaca atau mengubah kelas/kelompok/tugas milik Guru 1
  await assertFails(t2Db.collection("classes").doc("class_1").get());
  await assertFails(
    t2Db.collection("classes").doc("class_1").collection("groups").doc("grp_1").get()
  );
  await assertFails(
    t2Db.collection("classes").doc("class_1").collection("groups").doc("grp_1").collection("tasks").doc("task_1").get()
  );
  await assertFails(
    t2Db.collection("classes").doc("class_1").update({
      isActive: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Student join class flow: approved students join via valid code, duplicates blocked, unapproved blocked, students cannot create class or alter groups", async () => {
  await seedUsers();
  const t1Db = testEnv.authenticatedContext(TEACHER_1_UID, {
    email: TEACHER_1_EMAIL,
    email_verified: true,
  }).firestore();
  const s1Db = testEnv.authenticatedContext(STUDENT_1_UID, {
    email: STUDENT_1_EMAIL,
    email_verified: true,
  }).firestore();
  const s2Db = testEnv.authenticatedContext(STUDENT_2_UID, {
    email: STUDENT_2_EMAIL,
    email_verified: true,
  }).firestore();
  const unapprovedDb = testEnv.authenticatedContext(UNAPPROVED_STUDENT_UID, {
    email: UNAPPROVED_STUDENT_EMAIL,
    email_verified: true,
  }).firestore();

  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("classes").doc("class_active").set({
      schoolId: "sma_1",
      name: "X-1 Aktif",
      description: "Kelas aktif",
      classCode: "AKTIF1",
      gradeLevel: "Kelas X",
      fase: "Fase E",
      teacherId: TEACHER_1_UID,
      teacherName: "Ibu Sari, S.Pd.",
      subject: "Biologi",
      academicYear: "2026/2027",
      isActive: true,
      studentCount: 0,
      studentUids: [],
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("class_codes").doc("AKTIF1").set({
      classId: "class_active",
      teacherId: TEACHER_1_UID,
      schoolId: "sma_1",
      isActive: true,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("classes").doc("class_inactive").set({
      schoolId: "sma_1",
      name: "X-3 Nonaktif",
      description: "Kelas nonaktif",
      classCode: "NONAK1",
      gradeLevel: "Kelas X",
      fase: "Fase E",
      teacherId: TEACHER_1_UID,
      teacherName: "Ibu Sari, S.Pd.",
      subject: "Biologi",
      academicYear: "2026/2027",
      isActive: false,
      studentCount: 0,
      studentUids: [],
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("class_codes").doc("NONAK1").set({
      classId: "class_inactive",
      teacherId: TEACHER_1_UID,
      schoolId: "sma_1",
      isActive: false,
      createdAt: past,
      updatedAt: past,
    });
  });

  const now = new Date(Date.now() - 1000);

  // Murid dilarang membuat kelas
  await assertFails(
    s1Db.collection("classes").doc("illegal_class").set({
      schoolId: "sma_1",
      name: "Kelas Ilegal",
      description: "",
      classCode: "ILEGAL",
      teacherId: STUDENT_1_UID,
      isActive: true,
      studentCount: 0,
      studentUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Murid belum disetujui (isApproved == false) ditolak saat membaca kode kelas maupun bergabung
  await assertFails(unapprovedDb.collection("class_codes").doc("AKTIF1").get());
  await assertFails(
    unapprovedDb.runTransaction(async (tx) => {
      tx.set(
        unapprovedDb.collection("classes").doc("class_active").collection("members").doc(UNAPPROVED_STUDENT_UID),
        {
          classId: "class_active",
          userId: UNAPPROVED_STUDENT_UID,
          teacherId: TEACHER_1_UID,
          displayName: "Murid Belum Disetujui",
          email: UNAPPROVED_STUDENT_EMAIL,
          role: "STUDENT",
          createdAt: now,
          updatedAt: now,
        }
      );
      tx.update(unapprovedDb.collection("classes").doc("class_active"), {
        studentUids: [UNAPPROVED_STUDENT_UID],
        studentCount: 1,
        updatedAt: now,
      });
    })
  );

  // Murid 1 disetujui bergabung ke kelas aktif via transaksi atomik
  await assertSucceeds(s1Db.collection("class_codes").doc("AKTIF1").get());
  await assertSucceeds(
    s1Db.runTransaction(async (tx) => {
      const classRef = s1Db.collection("classes").doc("class_active");
      const memberRef = classRef.collection("members").doc(STUDENT_1_UID);
      tx.set(memberRef, {
        classId: "class_active",
        userId: STUDENT_1_UID,
        teacherId: TEACHER_1_UID,
        displayName: "Alya Putri",
        email: STUDENT_1_EMAIL,
        studentNumber: "0081234567",
        role: "STUDENT",
        createdAt: now,
        updatedAt: now,
      });
      tx.update(classRef, {
        studentUids: [STUDENT_1_UID],
        studentCount: 1,
        updatedAt: now,
      });
    })
  );

  // Duplikasi keanggotaan Murid 1 ditolak
  await assertFails(
    s1Db.runTransaction(async (tx) => {
      const classRef = s1Db.collection("classes").doc("class_active");
      const memberRef = classRef.collection("members").doc(STUDENT_1_UID);
      tx.set(memberRef, {
        classId: "class_active",
        userId: STUDENT_1_UID,
        teacherId: TEACHER_1_UID,
        displayName: "Alya Putri",
        email: STUDENT_1_EMAIL,
        role: "STUDENT",
        createdAt: now,
        updatedAt: now,
      });
      tx.update(classRef, {
        studentUids: [STUDENT_1_UID],
        studentCount: 1,
        updatedAt: now,
      });
    })
  );

  // Murid 2 disetujui bergabung ke kelas yang sama tanpa menghapus Murid 1
  await assertSucceeds(
    s2Db.runTransaction(async (tx) => {
      const classRef = s2Db.collection("classes").doc("class_active");
      const memberRef = classRef.collection("members").doc(STUDENT_2_UID);
      tx.set(memberRef, {
        classId: "class_active",
        userId: STUDENT_2_UID,
        teacherId: TEACHER_1_UID,
        displayName: "Bagas Pratama",
        email: STUDENT_2_EMAIL,
        studentNumber: "0081234568",
        role: "STUDENT",
        createdAt: now,
        updatedAt: now,
      });
      tx.update(classRef, {
        studentUids: [STUDENT_1_UID, STUDENT_2_UID],
        studentCount: 2,
        updatedAt: now,
      });
    })
  );

  // Murid 2 tidak bisa bergabung ke kelas nonaktif
  await assertFails(
    s2Db.runTransaction(async (tx) => {
      const classRef = s2Db.collection("classes").doc("class_inactive");
      const memberRef = classRef.collection("members").doc(STUDENT_2_UID);
      tx.set(memberRef, {
        classId: "class_inactive",
        userId: STUDENT_2_UID,
        teacherId: TEACHER_1_UID,
        displayName: "Bagas Pratama",
        email: STUDENT_2_EMAIL,
        role: "STUDENT",
        createdAt: now,
        updatedAt: now,
      });
      tx.update(classRef, {
        studentUids: [STUDENT_2_UID],
        studentCount: 1,
        updatedAt: now,
      });
    })
  );

  // Guru 1 membentuk kelompok untuk Murid 1 & 2; murid dilarang mengubah anggota kelompok tanpa izin guru
  await assertSucceeds(
    t1Db.collection("classes").doc("class_active").collection("groups").doc("grp_a").set({
      classId: "class_active",
      teacherId: TEACHER_1_UID,
      name: "Kelompok A",
      topicFocus: "Bioprospeksi Parijoto",
      memberIds: [STUDENT_1_UID, STUDENT_2_UID],
      memberNames: ["Alya Putri", "Bagas Pratama"],
      leaderId: STUDENT_1_UID,
      leaderName: "Alya Putri",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    s1Db.collection("classes").doc("class_active").collection("groups").doc("grp_a").update({
      memberIds: [STUDENT_1_UID],
      memberNames: ["Alya Putri"],
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Approved teacher & student isolation works for PBL progress, submissions, grades, and answer keys", async () => {
  await seedUsers();
  const seedPast = new Date(Date.now() - 15000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("classes").doc("class_x1").set({
      schoolId: "sma_1",
      name: "X-1 Biologi Uji",
      description: "Kelas Uji Isolasi",
      classCode: "UJIX1",
      gradeLevel: "Kelas X",
      fase: "Fase E",
      teacherId: TEACHER_1_UID,
      teacherName: "Ibu Sari, S.Pd.",
      subject: "Biologi",
      academicYear: "2026/2027",
      isActive: true,
      studentCount: 2,
      studentUids: [STUDENT_1_UID, STUDENT_2_UID],
      createdAt: seedPast,
      updatedAt: seedPast,
    });
    await db.collection("assessment_answer_keys").doc("pre_test_parijoto").set({
      assessmentId: "pre_test_parijoto",
      teacherId: TEACHER_1_UID,
      mcKeys: { q1: "A" },
      essayModelGuides: {},
      updatedAt: new Date(Date.now() - 10000),
    });
    await db.collection("pbl_progress").doc(`${STUDENT_2_UID}_mod1`).set({
      studentId: STUDENT_2_UID,
      teacherId: TEACHER_1_UID,
      classId: "class_x1",
      moduleId: "mod1",
      currentPhase: "ORIENTATION",
      phaseStatuses: { ORIENTATION: "IN_PROGRESS" },
      completionPercent: 20,
      createdAt: new Date(Date.now() - 10000),
      updatedAt: new Date(Date.now() - 10000),
    });
  });

  const studentDb = testEnv.authenticatedContext(STUDENT_1_UID, {
    email: STUDENT_1_EMAIL,
    email_verified: true,
  }).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_1_UID, {
    email: TEACHER_1_EMAIL,
    email_verified: true,
  }).firestore();

  await assertFails(studentDb.collection("assessment_answer_keys").doc("pre_test_parijoto").get());
  await assertSucceeds(teacherDb.collection("assessment_answer_keys").doc("pre_test_parijoto").get());

  await assertFails(studentDb.collection("pbl_progress").doc(`${STUDENT_2_UID}_mod1`).get());
  await assertFails(studentDb.collection("pbl_progress").get());

  const created = new Date(Date.now() - 5000);
  await assertSucceeds(
    studentDb.collection("pbl_progress").doc(`${STUDENT_1_UID}_mod1`).set({
      studentId: STUDENT_1_UID,
      teacherId: TEACHER_1_UID,
      classId: "class_x1",
      moduleId: "mod1",
      currentPhase: "ORIENTATION",
      phaseStatuses: { ORIENTATION: "IN_PROGRESS" },
      completionPercent: 20,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    studentDb.collection("grades").doc("g1").set({
      studentId: STUDENT_1_UID,
      teacherId: TEACHER_1_UID,
      classId: "class_x1",
      moduleId: "mod1",
      finalNumericGrade: 100,
    })
  );
  await assertSucceeds(
    teacherDb.collection("grades").doc("g1").set({
      studentId: STUDENT_1_UID,
      teacherId: TEACHER_1_UID,
      classId: "class_x1",
      moduleId: "mod1",
      finalNumericGrade: 90,
    })
  );
});

test("Teacher can regenerate class code and remove student; assigned student can update only task status", async () => {
  await seedUsers();
  const past = new Date(Date.now() - 8000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("classes").doc("class_1").set({
      schoolId: "sma_1",
      name: "X-1 Biologi",
      description: "Kelas Uji",
      classCode: "KODE01",
      gradeLevel: "Kelas X",
      fase: "Fase E",
      teacherId: TEACHER_1_UID,
      teacherName: "Ibu Sari, S.Pd.",
      subject: "Biologi",
      academicYear: "2026/2027",
      isActive: true,
      studentCount: 2,
      studentUids: [STUDENT_1_UID, STUDENT_2_UID],
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("class_codes").doc("KODE01").set({
      classId: "class_1",
      teacherId: TEACHER_1_UID,
      schoolId: "sma_1",
      isActive: true,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("classes").doc("class_1").collection("members").doc(STUDENT_1_UID).set({
      classId: "class_1",
      userId: STUDENT_1_UID,
      teacherId: TEACHER_1_UID,
      displayName: "Alya Putri",
      email: STUDENT_1_EMAIL,
      role: "STUDENT",
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("classes").doc("class_1").collection("groups").doc("grp_1").set({
      classId: "class_1",
      teacherId: TEACHER_1_UID,
      name: "Kelompok 1",
      topicFocus: "Parijoto",
      memberIds: [STUDENT_1_UID, STUDENT_2_UID],
      memberNames: ["Alya Putri", "Bagas Pratama"],
      leaderId: STUDENT_1_UID,
      leaderName: "Alya Putri",
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("classes").doc("class_1").collection("groups").doc("grp_1").collection("tasks").doc("t1").set({
      classId: "class_1",
      groupId: "grp_1",
      teacherId: TEACHER_1_UID,
      title: "Observasi Mikroklimat",
      description: "Ukur kelembapan",
      assignedMemberId: STUDENT_1_UID,
      assignedMemberName: "Alya Putri",
      memberIds: [STUDENT_1_UID, STUDENT_2_UID],
      status: "TODO",
      createdAt: past,
      updatedAt: past,
    });
  });

  const t1Db = testEnv.authenticatedContext(TEACHER_1_UID, {
    email: TEACHER_1_EMAIL,
    email_verified: true,
  }).firestore();
  const s1Db = testEnv.authenticatedContext(STUDENT_1_UID, {
    email: STUDENT_1_EMAIL,
    email_verified: true,
  }).firestore();
  const s2Db = testEnv.authenticatedContext(STUDENT_2_UID, {
    email: STUDENT_2_EMAIL,
    email_verified: true,
  }).firestore();

  const now = new Date(Date.now() - 1000);

  // Guru 1 regenerasi kode kelas KODE01 -> KODE02 secara transaksional
  await assertSucceeds(
    t1Db.runTransaction(async (tx) => {
      tx.set(t1Db.collection("class_codes").doc("KODE02"), {
        classId: "class_1",
        teacherId: TEACHER_1_UID,
        schoolId: "sma_1",
        isActive: true,
        createdAt: now,
        updatedAt: now,
      });
      tx.delete(t1Db.collection("class_codes").doc("KODE01"));
      tx.update(t1Db.collection("classes").doc("class_1"), {
        classCode: "KODE02",
        updatedAt: now,
      });
    })
  );

  // Murid 1 (penanggung jawab t1) boleh update status saja; tidak boleh ubah title; Murid 2 tidak boleh ubah status t1
  const t1RefS1 = s1Db.collection("classes").doc("class_1").collection("groups").doc("grp_1").collection("tasks").doc("t1");
  const t1RefS2 = s2Db.collection("classes").doc("class_1").collection("groups").doc("grp_1").collection("tasks").doc("t1");
  await assertSucceeds(t1RefS1.update({ status: "COMPLETED", updatedAt: now }));
  await assertFails(t1RefS1.update({ title: "Ubah Judul", updatedAt: now }));
  await assertFails(t1RefS2.update({ status: "IN_PROGRESS", updatedAt: now }));

  // Guru 1 mengeluarkan Murid 1 dari kelas
  await assertSucceeds(
    t1Db.runTransaction(async (tx) => {
      tx.delete(t1Db.collection("classes").doc("class_1").collection("members").doc(STUDENT_1_UID));
      tx.update(t1Db.collection("classes").doc("class_1"), {
        studentUids: [STUDENT_2_UID],
        studentCount: 1,
        updatedAt: now,
      });
    })
  );
});

test("Users can read/write only their own module_progress and cannot read modules outside allowedUids", async () => {
  await seedUsers();
  const past = new Date(Date.now() - 8000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("modules").doc("modul_parijoto_fase_e").set({
      schoolId: "sma_1",
      title: "E-Modul Parijoto",
      subtitle: "Keanekaragaman Hayati Fase E",
      pdfStoragePath: "modules/parijoto/modul_berizin.pdf",
      sourceDocumentTitle: "MODUL WAK JAMIK (4).pdf",
      authorCredit: "Tim Penyusun E-Modul",
      copyrightNotice: "Izin tertulis diperlukan.",
      writtenPermission: true,
      allowedClassIds: ["class_1"],
      allowedUids: [TEACHER_1_UID, STUDENT_1_UID, UNAPPROVED_STUDENT_UID],
    });
    await db.collection("module_progress").doc(`${STUDENT_2_UID}_modul_parijoto_fase_e`).set({
      userId: STUDENT_2_UID,
      classId: "class_2",
      moduleId: "modul_parijoto_fase_e",
      completedChapterIds: ["bab_01_pendahuluan"],
      lastChapterId: "bab_01_pendahuluan",
      lastPdfPage: 2,
      totalPdfPages: 12,
      createdAt: past,
      updatedAt: past,
    });
  });

  const s1Db = testEnv.authenticatedContext(STUDENT_1_UID, {
    email: STUDENT_1_EMAIL,
    email_verified: true,
  }).firestore();
  const s2Db = testEnv.authenticatedContext(STUDENT_2_UID, {
    email: STUDENT_2_EMAIL,
    email_verified: true,
  }).firestore();
  const unapprovedDb = testEnv.authenticatedContext(UNAPPROVED_STUDENT_UID, {
    email: UNAPPROVED_STUDENT_EMAIL,
    email_verified: true,
  }).firestore();

  // Murid 1 (disetujui + ada di allowedUids) boleh membaca modul; Murid 2 (di luar allowedUids) & unapproved ditolak
  await assertSucceeds(s1Db.collection("modules").doc("modul_parijoto_fase_e").get());
  await assertFails(s2Db.collection("modules").doc("modul_parijoto_fase_e").get());
  await assertFails(unapprovedDb.collection("modules").doc("modul_parijoto_fase_e").get());

  // Murid 1 tidak boleh membaca atau menimpa module_progress milik Murid 2
  await assertFails(
    s1Db.collection("module_progress").doc(`${STUDENT_2_UID}_modul_parijoto_fase_e`).get()
  );

  // Murid 1 dapat membuat dan memperbarui progres baca & penanda halaman PDF miliknya sendiri
  const now = new Date(Date.now() - 1000);
  await assertSucceeds(
    s1Db.collection("module_progress").doc(`${STUDENT_1_UID}_modul_parijoto_fase_e`).set({
      userId: STUDENT_1_UID,
      classId: "class_1",
      moduleId: "modul_parijoto_fase_e",
      completedChapterIds: ["bab_01_pendahuluan", "bab_10_kp1"],
      lastChapterId: "bab_10_kp1",
      lastPdfPage: 4,
      totalPdfPages: 18,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    s1Db.collection("module_progress").doc(`${STUDENT_1_UID}_modul_parijoto_fase_e`).update({
      lastPdfPage: 7,
      completedChapterIds: ["bab_01_pendahuluan", "bab_10_kp1", "bab_11_kp2"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Murid 1 tidak boleh mengubah userId maupun menghapus dokumen progres
  await assertFails(
    s1Db.collection("module_progress").doc(`${STUDENT_1_UID}_modul_parijoto_fase_e`).update({
      userId: STUDENT_2_UID,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    s1Db.collection("module_progress").doc(`${STUDENT_1_UID}_modul_parijoto_fase_e`).delete()
  );
});

test("Stage 5 PBL Engine: pbl_configs, anti self-approval in pbl_progress, and structured CER/Phase submissions with teacher review", async () => {
  await seedUsers();
  const past = new Date(Date.now() - 8000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("classes").doc("class_1").set({
      schoolId: "sma_1",
      name: "X-1 Parijoto",
      description: "Kelas PBL",
      classCode: "PBLX01",
      gradeLevel: "Kelas X",
      fase: "Fase E",
      teacherId: TEACHER_1_UID,
      teacherName: "Ibu Sari, S.Pd.",
      subject: "Biologi",
      academicYear: "2026/2027",
      isActive: true,
      studentCount: 1,
      studentUids: [STUDENT_1_UID],
      createdAt: past,
      updatedAt: past,
    });
  });

  const t1Db = testEnv.authenticatedContext(TEACHER_1_UID, {
    email: TEACHER_1_EMAIL,
    email_verified: true,
  }).firestore();
  const t2Db = testEnv.authenticatedContext(TEACHER_2_UID, {
    email: TEACHER_2_EMAIL,
    email_verified: true,
  }).firestore();
  const s1Db = testEnv.authenticatedContext(STUDENT_1_UID, {
    email: STUDENT_1_EMAIL,
    email_verified: true,
  }).firestore();
  const s2Db = testEnv.authenticatedContext(STUDENT_2_UID, {
    email: STUDENT_2_EMAIL,
    email_verified: true,
  }).firestore();

  const now = new Date(Date.now() - 1000);

  // 1. pbl_configs: Guru 1 membuat config; Guru 2 & Murid dilarang menulis; Murid anggota kelas boleh membaca
  await assertSucceeds(
    t1Db.collection("pbl_configs").doc("class_1").set({
      classId: "class_1",
      teacherId: TEACHER_1_UID,
      moduleId: "modul_parijoto_fase_e",
      prerequisiteMode: "REQUIRE_TEACHER_APPROVAL",
      activePhase3DatasetId: "elkm_aktivitas_2",
      evaluationDatasetValidated: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(s1Db.collection("pbl_configs").doc("class_1").get());
  await assertFails(s2Db.collection("pbl_configs").doc("class_1").get());
  await assertFails(
    s1Db.collection("pbl_configs").doc("class_1").update({
      prerequisiteMode: "REQUIRE_SUBMISSION",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    t2Db.collection("pbl_configs").doc("class_1").update({
      activePhase3DatasetId: "evaluasi_validasi_guru",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 2. Murid 1 dilarang melakukan self-approval pada pbl_progress
  await assertFails(
    s1Db.collection("pbl_progress").doc(`${STUDENT_1_UID}_modul_parijoto_fase_e`).set({
      studentId: STUDENT_1_UID,
      teacherId: TEACHER_1_UID,
      classId: "class_1",
      moduleId: "modul_parijoto_fase_e",
      studentName: "Alya Putri",
      currentPhase: "ORIENTATION",
      phaseStatuses: {
        ORIENTATION: "APPROVED",
        ORGANIZATION: "AVAILABLE",
      },
      completionPercent: 20,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 3. Murid 1 mengirim aktivitas Fase 1 & progres valid (SUBMITTED) dalam transaksi
  await assertSucceeds(
    s1Db.runTransaction(async (tx) => {
      tx.set(
        s1Db.collection("submissions").doc(`${STUDENT_1_UID}_modul_parijoto_fase_e_act_1_1`),
        {
          studentId: STUDENT_1_UID,
          teacherId: TEACHER_1_UID,
          groupId: "grp_1",
          classId: "class_1",
          moduleId: "modul_parijoto_fase_e",
          phaseType: "ORIENTATION",
          activityId: "act_1_1",
          title: "Orientasi Masalah Etnosains Parijoto",
          contentSummary: "Mengapa buah Parijoto dipercaya saat mitoni dan terancam punah di Muria?",
          workDurationSeconds: 245,
          structuredResponses: {
            problemIdentification: "Degradasi habitat hutan Muria dan klaim tradisi lokal",
            initialQuestions: "Apakah tradisi memiliki dasar ilmiah atau murni budaya?",
            initialHypothesis: "Penurunan kanopi menurunkan kelembapan dan kepadatan Parijoto",
          },
          status: "SUBMITTED",
          createdAt: now,
          updatedAt: now,
        }
      );
      tx.set(
        s1Db.collection("pbl_progress").doc(`${STUDENT_1_UID}_modul_parijoto_fase_e`),
        {
          studentId: STUDENT_1_UID,
          teacherId: TEACHER_1_UID,
          classId: "class_1",
          moduleId: "modul_parijoto_fase_e",
          studentName: "Alya Putri",
          groupId: "grp_1",
          groupName: "Kelompok Muria",
          currentPhase: "ORIENTATION",
          phaseStatuses: {
            ORIENTATION: "SUBMITTED",
            ORGANIZATION: "LOCKED",
            INVESTIGATION: "LOCKED",
            PRESENTATION: "LOCKED",
            EVALUATION: "LOCKED",
          },
          completionPercent: 12,
          createdAt: now,
          updatedAt: now,
        }
      );
    })
  );

  // 4. Guru 2 tidak boleh meninjau kelas Guru 1; Guru 1 dapat mengembalikan (NEEDS_REVISION) lalu menyetujui (APPROVED)
  await assertFails(
    t2Db.collection("submissions").doc(`${STUDENT_1_UID}_modul_parijoto_fase_e_act_1_1`).update({
      status: "GRADED",
      teacherFeedback: "Guru lain menyusup",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  await assertSucceeds(
    t1Db.runTransaction(async (tx) => {
      tx.update(
        t1Db.collection("submissions").doc(`${STUDENT_1_UID}_modul_parijoto_fase_e_act_1_1`),
        {
          status: "NEEDS_REVISION",
          teacherFeedback: "Perjelas dugaan awal terkait mikroklimat Muria.",
          updatedAt: new Date(Date.now() - 350),
        }
      );
      tx.update(
        t1Db.collection("pbl_progress").doc(`${STUDENT_1_UID}_modul_parijoto_fase_e`),
        {
          phaseStatuses: {
            ORIENTATION: "NEEDS_REVISION",
            ORGANIZATION: "LOCKED",
            INVESTIGATION: "LOCKED",
            PRESENTATION: "LOCKED",
            EVALUATION: "LOCKED",
          },
          teacherComment: "Perjelas dugaan awal terkait mikroklimat Muria.",
          completionPercent: 10,
          updatedAt: new Date(Date.now() - 350),
        }
      );
    })
  );

  // Murid merevisi pengumpulan NEEDS_REVISION (tidak boleh mengubah teacherFeedback)
  await assertFails(
    s1Db.collection("submissions").doc(`${STUDENT_1_UID}_modul_parijoto_fase_e_act_1_1`).update({
      teacherFeedback: "Saya nilai sendiri",
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertSucceeds(
    s1Db.collection("submissions").doc(`${STUDENT_1_UID}_modul_parijoto_fase_e_act_1_1`).update({
      contentSummary: "Revisi: penebangan kanopi memicu fotoinhibisi dan cekaman air.",
      status: "SUBMITTED",
      updatedAt: new Date(Date.now() - 250),
    })
  );

  // Guru 1 menyetujui Fase 1 -> otomatis membuka Fase 2 (ORGANIZATION = AVAILABLE)
  await assertSucceeds(
    t1Db.runTransaction(async (tx) => {
      tx.update(
        t1Db.collection("submissions").doc(`${STUDENT_1_UID}_modul_parijoto_fase_e_act_1_1`),
        {
          status: "GRADED",
          teacherFeedback: "Identifikasi masalah sudah tajam dan ilmiah.",
          updatedAt: new Date(Date.now() - 200),
        }
      );
      tx.update(
        t1Db.collection("pbl_progress").doc(`${STUDENT_1_UID}_modul_parijoto_fase_e`),
        {
          currentPhase: "ORGANIZATION",
          phaseStatuses: {
            ORIENTATION: "APPROVED",
            ORGANIZATION: "AVAILABLE",
            INVESTIGATION: "LOCKED",
            PRESENTATION: "LOCKED",
            EVALUATION: "LOCKED",
          },
          teacherComment: "Identifikasi masalah sudah tajam dan ilmiah.",
          completionPercent: 20,
          updatedAt: new Date(Date.now() - 200),
        }
      );
    })
  );
});

test("Stage 6 Knowledge Assessment: zero answer-key leakage, schedule window, single-attempt lock, 0-4 rubric grading, revision, and immutable audit log", async () => {
  await seedUsers();
  const past = new Date(Date.now() - 60_000);
  const openPast = new Date(Date.now() - 30_000);
  const closeFuture = new Date(Date.now() + 600_000);
  const closeExpired = new Date(Date.now() - 5_000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("classes").doc("class_1").set({
      schoolId: "sma_1",
      name: "X-1 Biologi",
      description: "Kelas Asesmen",
      classCode: "ASES01",
      gradeLevel: "Kelas X",
      fase: "Fase E",
      teacherId: TEACHER_1_UID,
      teacherName: "Ibu Sari, S.Pd.",
      subject: "Biologi",
      academicYear: "2026/2027",
      isActive: true,
      studentCount: 1,
      studentUids: [STUDENT_1_UID],
      createdAt: past,
      updatedAt: past,
    });
  });

  const t1Db = testEnv.authenticatedContext(TEACHER_1_UID, {
    email: TEACHER_1_EMAIL,
    email_verified: true,
  }).firestore();
  const t2Db = testEnv.authenticatedContext(TEACHER_2_UID, {
    email: TEACHER_2_EMAIL,
    email_verified: true,
  }).firestore();
  const s1Db = testEnv.authenticatedContext(STUDENT_1_UID, {
    email: STUDENT_1_EMAIL,
    email_verified: true,
  }).firestore();
  const s2Db = testEnv.authenticatedContext(STUDENT_2_UID, {
    email: STUDENT_2_EMAIL,
    email_verified: true,
  }).firestore();

  // 1. Dilarang menyimpan kunci jawaban pada dokumen assessments atau questions
  await assertFails(
    t1Db.collection("assessments").doc("pre_leak").set({
      moduleId: "modul_parijoto_fase_e",
      classId: "class_1",
      teacherId: TEACHER_1_UID,
      title: "Pre-Test Bocor",
      type: "PRE_TEST",
      description: "Uji",
      instructions: "Instruksi",
      multipleChoiceCount: 10,
      essayCount: 2,
      durationMinutes: 30,
      timerEnabled: true,
      published: true,
      allowRevision: false,
      singleAttemptOnly: true,
      allowedUids: [TEACHER_1_UID, STUDENT_1_UID],
      mcKeys: { q1: "A" },
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(
    t1Db.collection("assessments").doc("pre_test_x1").collection("questions").doc("q_leak").set({
      assessmentId: "pre_test_x1",
      teacherId: TEACHER_1_UID,
      order: 1,
      type: "MULTIPLE_CHOICE",
      prompt: "Soal 1",
      options: ["A", "B", "C", "D", "E"],
      essayRubricText: "",
      topicTag: "Keanekaragaman Gen",
      maxScore: 10,
      allowedUids: [TEACHER_1_UID, STUDENT_1_UID],
      correctOption: "A",
      createdAt: past,
      updatedAt: past,
    })
  );

  // 2. Guru 1 membuat asesmen terbuka + soal + kunci jawaban terpisah di assessment_answer_keys
  await assertSucceeds(
    t1Db.collection("assessments").doc("pre_test_x1").set({
      moduleId: "modul_parijoto_fase_e",
      classId: "class_1",
      teacherId: TEACHER_1_UID,
      title: "Pre-Test Etnosains Parijoto",
      type: "PRE_TEST",
      description: "Asesmen awal",
      instructions: "Kerjakan jujur",
      multipleChoiceCount: 1,
      essayCount: 1,
      durationMinutes: 25,
      timerEnabled: true,
      published: true,
      openAt: openPast,
      closeAt: closeFuture,
      allowRevision: false,
      singleAttemptOnly: true,
      allowedUids: [TEACHER_1_UID, STUDENT_1_UID],
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    t1Db.collection("assessments").doc("pre_test_x1").collection("questions").doc("q1").set({
      assessmentId: "pre_test_x1",
      teacherId: TEACHER_1_UID,
      order: 1,
      type: "MULTIPLE_CHOICE",
      prompt: "Karakteristik Medinilla speciosa?",
      options: ["Opsi A", "Opsi B", "Opsi C", "Opsi D", "Opsi E"],
      essayRubricText: "",
      topicTag: "Karakteristik Spesies",
      maxScore: 10,
      allowedUids: [TEACHER_1_UID, STUDENT_1_UID],
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    t1Db.collection("assessments").doc("pre_test_x1").collection("questions").doc("q2").set({
      assessmentId: "pre_test_x1",
      teacherId: TEACHER_1_UID,
      order: 2,
      type: "ESSAY",
      prompt: "Jelaskan mekanisme fotoinhibisi pada Parijoto!",
      options: [],
      essayRubricText: "Skor 4 jika menjelaskan hubungan kanopi, intensitas cahaya, fotoinhibisi, dan turgor.",
      topicTag: "Fotoinhibisi",
      maxScore: 4,
      allowedUids: [TEACHER_1_UID, STUDENT_1_UID],
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    t1Db.collection("assessment_answer_keys").doc("pre_test_x1").set({
      assessmentId: "pre_test_x1",
      teacherId: TEACHER_1_UID,
      mcKeys: { q1: "B" },
      essayModelGuides: { q2: "Penebangan kanopi -> cahaya berlebih -> fotoinhibisi & cekaman air." },
      updatedAt: past,
    })
  );

  // Murid & Guru 2 dilarang membaca kunci jawaban Guru 1; Murid 2 (di luar allowedUids) dilarang membaca soal
  await assertFails(s1Db.collection("assessment_answer_keys").doc("pre_test_x1").get());
  await assertFails(t2Db.collection("assessment_answer_keys").doc("pre_test_x1").get());
  await assertFails(s2Db.collection("assessments").doc("pre_test_x1").get());
  await assertSucceeds(s1Db.collection("assessments").doc("pre_test_x1").get());
  await assertSucceeds(s1Db.collection("assessments").doc("pre_test_x1").collection("questions").doc("q1").get());

  // 3. Murid dilarang memalsukan nilai saat create atau memakai ID percobaan ganda
  const now = new Date(Date.now() - 1000);
  await assertFails(
    s1Db.collection("assessment_attempts").doc(`${STUDENT_1_UID}_pre_test_x1`).set({
      assessmentId: "pre_test_x1",
      studentId: STUDENT_1_UID,
      studentName: "Alya Putri",
      teacherId: TEACHER_1_UID,
      classId: "class_1",
      answers: { q1: "B", q2: "Jawaban" },
      essayRubricScores: {},
      essayFeedbacks: {},
      mcCorrectCount: 1,
      mcTotalQuestions: 1,
      mcAutoScore: 100,
      essayScore: 0,
      totalScore: 100,
      scorePublished: true,
      revisionAllowed: false,
      teacherFeedback: "",
      status: "SUBMITTED",
      submittedAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    s1Db.collection("assessment_attempts").doc("duplicate_custom_attempt").set({
      assessmentId: "pre_test_x1",
      studentId: STUDENT_1_UID,
      studentName: "Alya Putri",
      teacherId: TEACHER_1_UID,
      classId: "class_1",
      answers: { q1: "B" },
      essayRubricScores: {},
      essayFeedbacks: {},
      mcCorrectCount: 0,
      mcTotalQuestions: 0,
      mcAutoScore: 0,
      essayScore: 0,
      totalScore: 0,
      scorePublished: false,
      revisionAllowed: false,
      teacherFeedback: "",
      status: "DRAFT",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 4. Murid 1 menyimpan DRAFT otomatis -> lalu Kumpulkan Final (SUBMITTED) + Audit Log
  const attemptId = `${STUDENT_1_UID}_pre_test_x1`;
  await assertSucceeds(
    s1Db.collection("assessment_attempts").doc(attemptId).set({
      assessmentId: "pre_test_x1",
      studentId: STUDENT_1_UID,
      studentName: "Alya Putri",
      teacherId: TEACHER_1_UID,
      classId: "class_1",
      answers: { q1: "A" },
      essayRubricScores: {},
      essayFeedbacks: {},
      mcCorrectCount: 0,
      mcTotalQuestions: 0,
      mcAutoScore: 0,
      essayScore: 0,
      totalScore: 0,
      scorePublished: false,
      revisionAllowed: false,
      teacherFeedback: "",
      status: "DRAFT",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    s1Db.collection("assessment_attempts").doc(attemptId).update({
      answers: { q1: "B", q2: "Cahaya tinggi menurunkan laju fotosintesis dan memicu cekaman defisit air." },
      status: "SUBMITTED",
      submittedAt: new Date(Date.now() - 400),
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    s1Db.collection("assessment_attempts").doc(attemptId).collection("audit_logs").doc("log_submit_1").set({
      attemptId,
      assessmentId: "pre_test_x1",
      actorId: STUDENT_1_UID,
      actorName: "Alya Putri",
      actorRole: "STUDENT",
      action: "FINAL_SUBMITTED",
      details: "Pengumpulan final asesmen",
      timestamp: new Date(Date.now() - 350),
    })
  );

  // Setelah SUBMITTED, murid tidak dapat mengubah jawaban & tidak dapat memalsukan audit log guru / hapus log
  await assertFails(
    s1Db.collection("assessment_attempts").doc(attemptId).update({
      answers: { q1: "C", q2: "Ubah setelah kumpul" },
      updatedAt: new Date(Date.now() - 250),
    })
  );
  await assertFails(
    s1Db.collection("assessment_attempts").doc(attemptId).collection("audit_logs").doc("log_fake_teacher").set({
      attemptId,
      assessmentId: "pre_test_x1",
      actorId: STUDENT_1_UID,
      actorName: "Alya Putri",
      actorRole: "TEACHER",
      action: "SCORE_PUBLISHED",
      details: "Menyamar guru",
      timestamp: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    s1Db.collection("assessment_attempts").doc(attemptId).collection("audit_logs").doc("log_submit_1").delete()
  );

  // 5. Guru 1 menilai PG + Rubrik Uraian 0-4 dan memublikasikan nilai; lalu menutup jadwal & mencoba membuka revisi
  await assertSucceeds(
    t1Db.collection("assessment_attempts").doc(attemptId).update({
      mcCorrectCount: 1,
      mcTotalQuestions: 1,
      mcAutoScore: 100,
      essayRubricScores: { q2: 4 },
      essayFeedbacks: { q2: "Analisis fotoinhibisi sangat tepat." },
      essayScore: 100,
      totalScore: 100,
      scorePublished: true,
      revisionAllowed: false,
      teacherFeedback: "Pertahankan ketelitian ilmiah.",
      status: "GRADED",
      gradedAt: new Date(Date.now() - 180),
      publishedAt: new Date(Date.now() - 180),
      updatedAt: new Date(Date.now() - 180),
    })
  );
  await assertSucceeds(
    t1Db.collection("assessment_attempts").doc(attemptId).collection("audit_logs").doc("log_pub_1").set({
      attemptId,
      assessmentId: "pre_test_x1",
      actorId: TEACHER_1_UID,
      actorName: "Ibu Sari, S.Pd.",
      actorRole: "TEACHER",
      action: "SCORE_PUBLISHED",
      details: "Nilai dipublikasikan (Total: 100)",
      timestamp: new Date(Date.now() - 150),
    })
  );

  // Tutup jadwal pre_test_x1 & uji bahwa Murid 1 ditolak bila tidak dibuka revisi, lalu diizinkan setelah guru membuka revisi
  await assertSucceeds(
    t1Db.collection("assessments").doc("pre_test_x1").update({
      closeAt: closeExpired,
      allowRevision: true,
      updatedAt: new Date(Date.now() - 120),
    })
  );
  await assertFails(
    s1Db.collection("assessment_attempts").doc(attemptId).update({
      answers: { q1: "B", q2: "Edit tanpa izin revisi" },
      status: "SUBMITTED",
      submittedAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertSucceeds(
    t1Db.collection("assessment_attempts").doc(attemptId).update({
      status: "NEEDS_REVISION",
      revisionAllowed: true,
      teacherFeedback: "Lengkapi penjelasan turgor sel.",
      updatedAt: new Date(Date.now() - 80),
    })
  );
  await assertSucceeds(
    s1Db.collection("assessment_attempts").doc(attemptId).update({
      answers: { q1: "B", q2: "Revisi: cahaya tinggi memicu fotoinhibisi serta penurunan turgor sel." },
      status: "SUBMITTED",
      submittedAt: new Date(Date.now() - 50),
      updatedAt: new Date(Date.now() - 50),
    })
  );
});

test("Stage 7 Skill, Attitude publication gate, Digital Campaign Project revisions, and Grade Weight Config", async () => {
  await seedUsers();
  const past = new Date(Date.now() - 60_000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("classes").doc("class_1").set({
      schoolId: "sma_1",
      name: "X-1 Biologi",
      description: "Kelas Parijoto",
      classCode: "PARI77",
      gradeLevel: "Kelas X",
      fase: "Fase E",
      teacherId: TEACHER_1_UID,
      teacherName: "Ibu Sari, S.Pd.",
      subject: "Biologi",
      academicYear: "2026/2027",
      isActive: true,
      studentCount: 1,
      studentUids: [STUDENT_1_UID],
      createdAt: past,
      updatedAt: past,
    });
  });

  const t1Db = testEnv.authenticatedContext(TEACHER_1_UID, {
    email: TEACHER_1_EMAIL,
    email_verified: true,
  }).firestore();
  const s1Db = testEnv.authenticatedContext(STUDENT_1_UID, {
    email: STUDENT_1_EMAIL,
    email_verified: true,
  }).firestore();
  const s2Db = testEnv.authenticatedContext(STUDENT_2_UID, {
    email: STUDENT_2_EMAIL,
    email_verified: true,
  }).firestore();

  const now = new Date(Date.now() - 5_000);

  // 1. Keterampilan: skala 1-4 dan totalRawScore harus cocok dengan jumlah 3 aspek; murid dilarang menulis
  const skillId = `${STUDENT_1_UID}_modul_parijoto_fase_e`;
  await assertFails(
    t1Db.collection("skill_assessments").doc(skillId).set({
      studentId: STUDENT_1_UID,
      studentName: "Alya Putri",
      teacherId: TEACHER_1_UID,
      classId: "class_1",
      moduleId: "modul_parijoto_fase_e",
      inquiryScore: 5,
      inquiryNote: "Skor invalid di luar 1..4",
      conservationSolutionScore: 3,
      conservationSolutionNote: "Baik",
      synthesisConclusionScore: 4,
      synthesisConclusionNote: "Kuat",
      totalRawScore: 12,
      averageScore: 100.0,
      feedback: "Tidak valid",
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    s1Db.collection("skill_assessments").doc(skillId).set({
      studentId: STUDENT_1_UID,
      teacherId: TEACHER_1_UID,
      classId: "class_1",
      moduleId: "modul_parijoto_fase_e",
      inquiryScore: 4,
      conservationSolutionScore: 4,
      synthesisConclusionScore: 4,
      totalRawScore: 12,
      averageScore: 100.0,
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    t1Db.collection("skill_assessments").doc(skillId).set({
      studentId: STUDENT_1_UID,
      studentName: "Alya Putri",
      teacherId: TEACHER_1_UID,
      classId: "class_1",
      moduleId: "modul_parijoto_fase_e",
      inquiryScore: 3,
      inquiryNote: "Literatur cukup kuat dan analisis terstruktur",
      conservationSolutionScore: 4,
      conservationSolutionNote: "Solusi agroforestri & kultur jaringan aplikatif",
      synthesisConclusionScore: 3,
      synthesisConclusionNote: "Koneksi etnosains & ekologi jelas",
      totalRawScore: 10,
      averageScore: 83.33,
      feedback: "Pertahankan ketajaman ekofisiologi",
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(s1Db.collection("skill_assessments").doc(skillId).get());

  // 2. Sikap: observasi draf (published: false) TIDAK BOLEH dibaca murid; baru bisa dibaca setelah published: true
  const attId = `${STUDENT_1_UID}_modul_parijoto_fase_e`;
  await assertSucceeds(
    t1Db.collection("attitude_observations").doc(attId).set({
      studentId: STUDENT_1_UID,
      studentName: "Alya Putri",
      teacherId: TEACHER_1_UID,
      classId: "class_1",
      moduleId: "modul_parijoto_fase_e",
      collaborationScore: 4,
      collaborationNote: "Aktif memimpin diskusi kelompok",
      natureEthicsFaithScore: 3,
      natureEthicsFaithNote: "Menjaga etika eksplorasi alam",
      observationNote: "Draf observasi guru",
      published: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(s1Db.collection("attitude_observations").doc(attId).get());
  await assertFails(
    s1Db.collection("attitude_observations").where("studentId", "==", STUDENT_1_UID).get()
  );

  await assertSucceeds(
    t1Db.collection("attitude_observations").doc(attId).update({
      published: true,
      publishedAt: new Date(Date.now() - 2_000),
      updatedAt: new Date(Date.now() - 2_000),
    })
  );
  await assertSucceeds(s1Db.collection("attitude_observations").doc(attId).get());
  await assertSucceeds(
    s1Db
      .collection("attitude_observations")
      .where("studentId", "==", STUDENT_1_UID)
      .where("published", "==", true)
      .get()
  );

  // 3. Proyek Kampanye Digital: DRAFT -> SUBMITTED -> guru NEEDS_REVISION -> murid revisi -> guru GRADED
  const projId = `${STUDENT_1_UID}_modul_parijoto_fase_e`;
  await assertSucceeds(
    s1Db.collection("digital_projects").doc(projId).set({
      studentId: STUDENT_1_UID,
      studentName: "Alya Putri",
      teacherId: TEACHER_1_UID,
      classId: "class_1",
      moduleId: "modul_parijoto_fase_e",
      title: "Jaga Naungan Muria, Lestari Parijoto",
      problemStatement: "Deforestasi lereng Muria menurunkan kelembapan dan memicu fotoinhibisi.",
      claimText: "Konservasi kanopi hutan menjaga populasi Medinilla speciosa.",
      evidenceText: "Data kepadatan liar turun seiring tutupan kanopi < 45%.",
      reasoningText: "Naungan mencegah cekaman defisit air dan menjaga turgor sel.",
      callToAction: "Mari lindungi hutan Muria dan dukung budidaya eks-situ.",
      captionText: "#LestariParijoto #KonservasiMuria",
      mediaType: "IMAGE",
      storagePath: "",
      externalLink: "",
      referenceSources: "E-Modul Parijoto; Data Penyelidikan Kelompok",
      status: "DRAFT",
      score: null,
      scorePublished: false,
      teacherFeedback: "",
      revisionHistory: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Murid tidak boleh memalsukan score saat kirim
  await assertFails(
    s1Db.collection("digital_projects").doc(projId).update({
      status: "SUBMITTED",
      score: 98,
      updatedAt: new Date(Date.now() - 3_000),
    })
  );

  await assertSucceeds(
    s1Db.collection("digital_projects").doc(projId).update({
      status: "SUBMITTED",
      storagePath: `digital_campaigns/class_1/${STUDENT_1_UID}/poster.jpg`,
      revisionHistory: [{ actorName: "Alya Putri", action: "SUBMITTED", note: "Kirim awal", timestampMillis: Date.now() - 3000 }],
      updatedAt: new Date(Date.now() - 3_000),
    })
  );

  // Guru mengembalikan untuk revisi -> murid revisi -> guru menilai GRADED
  await assertSucceeds(
    t1Db.collection("digital_projects").doc(projId).update({
      status: "NEEDS_REVISION",
      teacherFeedback: "Tambahkan rujukan ornitokori pada bagian Reasoning.",
      revisionHistory: [
        { actorName: "Alya Putri", action: "SUBMITTED", note: "Kirim awal", timestampMillis: Date.now() - 3000 },
        { actorName: "Ibu Sari, S.Pd.", action: "NEEDS_REVISION", note: "Tambahkan rujukan ornitokori", timestampMillis: Date.now() - 2500 },
      ],
      updatedAt: new Date(Date.now() - 2_500),
    })
  );

  await assertSucceeds(
    s1Db.collection("digital_projects").doc(projId).update({
      reasoningText: "Naungan mencegah fotoinhibisi & menjaga burung pemencar biji (ornitokori).",
      status: "SUBMITTED",
      updatedAt: new Date(Date.now() - 2_000),
    })
  );

  await assertSucceeds(
    t1Db.collection("digital_projects").doc(projId).update({
      status: "GRADED",
      score: 92,
      scorePublished: true,
      teacherFeedback: "Kampanye sangat kuat secara ilmiah dan komunikatif.",
      updatedAt: new Date(Date.now() - 1_000),
    })
  );

  // 4. Konfigurasi Bobot Nilai Akhir: wajib berjumlah 100% jika isConfigured == true; murid tidak bisa menulis
  await assertFails(
    t1Db.collection("grade_configs").doc("class_1").set({
      classId: "class_1",
      teacherId: TEACHER_1_UID,
      moduleId: "modul_parijoto_fase_e",
      isConfigured: true,
      knowledgeWeightPercent: 40,
      skillWeightPercent: 30,
      projectWeightPercent: 20,
      attitudeWeightPercent: 20, // total 110 -> invalid!
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    s1Db.collection("grade_configs").doc("class_1").set({
      classId: "class_1",
      teacherId: TEACHER_1_UID,
      moduleId: "modul_parijoto_fase_e",
      isConfigured: true,
      knowledgeWeightPercent: 25,
      skillWeightPercent: 25,
      projectWeightPercent: 25,
      attitudeWeightPercent: 25,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    t1Db.collection("grade_configs").doc("class_1").set({
      classId: "class_1",
      teacherId: TEACHER_1_UID,
      moduleId: "modul_parijoto_fase_e",
      isConfigured: true,
      knowledgeWeightPercent: 30,
      skillWeightPercent: 25,
      projectWeightPercent: 25,
      attitudeWeightPercent: 20,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(s1Db.collection("grade_configs").doc("class_1").get());
  await assertFails(s2Db.collection("grade_configs").doc("class_1").get());
});

test("Stage 9 Security Audit: cross-teacher grades protection, non-member spoofing denial, role immutability, and immutable class audit logs", async () => {
  await seedUsers();
  const past = new Date(Date.now() - 60_000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("classes").doc("class_1").set({
      schoolId: "sma_1",
      name: "X-1 Biologi",
      description: "Kelas Audit",
      classCode: "AUDT01",
      gradeLevel: "Kelas X",
      fase: "Fase E",
      teacherId: TEACHER_1_UID,
      teacherName: "Ibu Sari, S.Pd.",
      subject: "Biologi",
      academicYear: "2026/2027",
      isActive: true,
      studentCount: 1,
      studentUids: [STUDENT_1_UID],
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("classes").doc("class_2").set({
      schoolId: "sma_1",
      name: "X-2 Biologi",
      description: "Kelas Guru Lain",
      classCode: "AUDT02",
      gradeLevel: "Kelas X",
      fase: "Fase E",
      teacherId: TEACHER_2_UID,
      teacherName: "Pak Budi, M.Pd.",
      subject: "Biologi",
      academicYear: "2026/2027",
      isActive: true,
      studentCount: 1,
      studentUids: [STUDENT_2_UID],
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("grades").doc(`${STUDENT_1_UID}_modul_parijoto_fase_e`).set({
      studentId: STUDENT_1_UID,
      teacherId: TEACHER_1_UID,
      classId: "class_1",
      moduleId: "modul_parijoto_fase_e",
      finalNumericGrade: 88.5,
      predicate: "B (Baik)",
      teacherNote: "Hasil awal",
      updatedAt: past,
    });
  });

  const t1Db = testEnv.authenticatedContext(TEACHER_1_UID, {
    email: TEACHER_1_EMAIL,
    email_verified: true,
  }).firestore();
  const t2Db = testEnv.authenticatedContext(TEACHER_2_UID, {
    email: TEACHER_2_EMAIL,
    email_verified: true,
  }).firestore();
  const s1Db = testEnv.authenticatedContext(STUDENT_1_UID, {
    email: STUDENT_1_EMAIL,
    email_verified: true,
  }).firestore();
  const s2Db = testEnv.authenticatedContext(STUDENT_2_UID, {
    email: STUDENT_2_EMAIL,
    email_verified: true,
  }).firestore();

  const now = new Date(Date.now() - 2_000);

  // 1. Guru 2 tidak boleh menimpa nilai kelas Guru 1 atau membaca kelas Guru 1
  await assertFails(t2Db.collection("classes").doc("class_1").get());
  await assertFails(
    t2Db.collection("grades").doc(`${STUDENT_1_UID}_modul_parijoto_fase_e`).update({
      teacherId: TEACHER_2_UID,
      finalNumericGrade: 10,
      updatedAt: now,
    })
  );
  await assertFails(
    t2Db.collection("grades").doc(`${STUDENT_1_UID}_modul_parijoto_fase_e`).set({
      studentId: STUDENT_1_UID,
      teacherId: TEACHER_2_UID,
      classId: "class_1",
      moduleId: "modul_parijoto_fase_e",
      finalNumericGrade: 10,
      updatedAt: now,
    })
  );

  // 2. Murid 2 (bukan anggota class_1) tidak boleh membuat submission, proyek, atau refleksi ke class_1
  await assertFails(
    s2Db.collection("submissions").doc(`${STUDENT_2_UID}_modul_parijoto_fase_e_act_1_1`).set({
      studentId: STUDENT_2_UID,
      teacherId: TEACHER_1_UID,
      classId: "class_1",
      moduleId: "modul_parijoto_fase_e",
      phaseType: "ORIENTATION",
      activityId: "act_1_1",
      title: "Sisipan lintas kelas",
      contentSummary: "Mencoba masuk ke kelas lain",
      status: "SUBMITTED",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    s2Db.collection("digital_projects").doc(`${STUDENT_2_UID}_modul_parijoto_fase_e`).set({
      studentId: STUDENT_2_UID,
      teacherId: TEACHER_1_UID,
      classId: "class_1",
      moduleId: "modul_parijoto_fase_e",
      title: "Proyek Ilegal",
      status: "DRAFT",
      score: null,
      scorePublished: false,
      teacherFeedback: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    s2Db.collection("reflections").doc(`${STUDENT_2_UID}_modul_parijoto_fase_e`).set({
      studentId: STUDENT_2_UID,
      teacherId: TEACHER_1_UID,
      classId: "class_1",
      moduleId: "modul_parijoto_fase_e",
      synthesisSummary: "Ringkasan",
      personalReflection: "Refleksi",
      realActionCommitment: "Komitmen",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 3. Murid 1 tidak boleh memalsukan submission atas nama Murid 2 pada class_2, atau mengubah nilai sendiri
  await assertFails(
    s1Db.collection("submissions").doc(`${STUDENT_2_UID}_spoof`).set({
      studentId: STUDENT_2_UID,
      teacherId: TEACHER_2_UID,
      classId: "class_2",
      moduleId: "modul_parijoto_fase_e",
      phaseType: "ORIENTATION",
      activityId: "act_1_1",
      title: "Pemalsuan identitas",
      contentSummary: "Atas nama murid lain",
      status: "SUBMITTED",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    s1Db.collection("grades").doc(`${STUDENT_1_UID}_modul_parijoto_fase_e`).update({
      finalNumericGrade: 100,
      updatedAt: now,
    })
  );

  // 4. Role tidak boleh diubah dari klien
  await assertFails(
    s1Db.collection("users").doc(STUDENT_1_UID).update({
      role: "TEACHER",
      updatedAt: now,
    })
  );

  // 5. Audit log kelas bersifat immutable dan hanya dapat dibuat/dibaca oleh guru pemilik kelas
  await assertSucceeds(
    t1Db.collection("classes").doc("class_1").collection("audit_logs").doc("log_export_1").set({
      classId: "class_1",
      actorId: TEACHER_1_UID,
      actorName: "Ibu Sari, S.Pd.",
      actorRole: "TEACHER",
      action: "REPORT_EXPORTED",
      details: "Mengekspor laporan CSV kelas X-1 Biologi",
      timestamp: now,
    })
  );
  await assertSucceeds(t1Db.collection("classes").doc("class_1").collection("audit_logs").doc("log_export_1").get());
  await assertFails(t2Db.collection("classes").doc("class_1").collection("audit_logs").doc("log_export_1").get());
  await assertFails(s1Db.collection("classes").doc("class_1").collection("audit_logs").doc("log_export_1").get());
  await assertFails(
    s1Db.collection("classes").doc("class_1").collection("audit_logs").doc("log_student_spoof").set({
      classId: "class_1",
      actorId: STUDENT_1_UID,
      actorName: "Alya Putri",
      actorRole: "TEACHER",
      action: "REPORT_EXPORTED",
      details: "Palsu",
      timestamp: now,
    })
  );
  await assertFails(
    t1Db.collection("classes").doc("class_1").collection("audit_logs").doc("log_export_1").update({
      details: "Diubah diam-diam",
    })
  );
  await assertFails(
    t1Db.collection("classes").doc("class_1").collection("audit_logs").doc("log_export_1").delete()
  );
});






