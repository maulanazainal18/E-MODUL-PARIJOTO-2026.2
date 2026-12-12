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
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("assessment_answer_keys").doc("pre_test_parijoto").set({
      teacherId: TEACHER_1_UID,
      keys: { q1: "A" },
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



