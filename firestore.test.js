const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const TEACHER_UID = "teacher_01";
const TEACHER_EMAIL = "guru.biologi@sekolah.sch.id";
const INACTIVE_TEACHER_UID = "teacher_inactive";
const INACTIVE_TEACHER_EMAIL = "guru.nonaktif@sekolah.sch.id";
const STUDENT_UID = "student_01";
const STUDENT_EMAIL = "murid.x1@sekolah.sch.id";
const OTHER_STUDENT_UID = "student_02";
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
    await db.collection("users").doc(TEACHER_UID).set({
      uid: TEACHER_UID,
      email: TEACHER_EMAIL,
      displayName: "Ibu Sari, S.Pd.",
      photoUrl: "https://example.com/guru.jpg",
      role: "TEACHER",
      schoolId: "sma_1",
      teacherNumber: "198501012010012001",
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
    await db.collection("users").doc(STUDENT_UID).set({
      uid: STUDENT_UID,
      email: STUDENT_EMAIL,
      displayName: "Alya Putri",
      photoUrl: "https://example.com/murid.jpg",
      role: "STUDENT",
      schoolId: "sma_1",
      studentNumber: "0081234567",
      isApproved: true,
      createdAt: past,
      updatedAt: past,
    });
  });
}

test("Unauthenticated user cannot read or write any collection", async () => {
  await seedUsers();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(TEACHER_UID).get());
  await assertFails(unauthDb.collection("classes").where("teacherId", "==", TEACHER_UID).get());
  await assertFails(unauthDb.collection("pbl_progress").doc("p1").get());
});

test("Client app cannot auto-create users/{uid} and cannot escalate role or isApproved", async () => {
  await seedUsers();
  const strangerDb = testEnv.authenticatedContext("stranger_99", {
    email: OTHER_EMAIL,
    email_verified: true,
  }).firestore();

  // Unregistered account cannot create own users/{uid} document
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

  const studentDb = testEnv.authenticatedContext(STUDENT_UID, {
    email: STUDENT_EMAIL,
    email_verified: true,
  }).firestore();

  // Approved student can read own profile, cannot read other user's profile
  await assertSucceeds(studentDb.collection("users").doc(STUDENT_UID).get());
  await assertFails(studentDb.collection("users").doc(TEACHER_UID).get());

  // Role and isApproved cannot be modified from client
  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).update({
      role: "TEACHER",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).update({
      isApproved: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Only displayName/photoUrl/updatedAt update is allowed when isApproved == true
  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).update({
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
      studentId: STUDENT_UID,
      teacherId: INACTIVE_TEACHER_UID,
      classId: "class_x1",
      moduleId: "mod1",
      finalNumericGrade: 95,
    })
  );
});

test("Approved teacher & student isolation works for PBL progress, submissions, grades, and answer keys", async () => {
  await seedUsers();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("assessment_answer_keys").doc("pre_test_parijoto").set({
      teacherId: TEACHER_UID,
      keys: { q1: "A" },
    });
    await db.collection("pbl_progress").doc(`${OTHER_STUDENT_UID}_mod1`).set({
      studentId: OTHER_STUDENT_UID,
      teacherId: TEACHER_UID,
      classId: "class_x1",
      moduleId: "mod1",
      currentPhase: "ORIENTATION",
      phaseStatuses: { ORIENTATION: "IN_PROGRESS" },
      completionPercent: 20,
      createdAt: new Date(Date.now() - 10000),
      updatedAt: new Date(Date.now() - 10000),
    });
  });

  const studentDb = testEnv.authenticatedContext(STUDENT_UID, {
    email: STUDENT_EMAIL,
    email_verified: true,
  }).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, {
    email: TEACHER_EMAIL,
    email_verified: true,
  }).firestore();

  // Answer keys strictly locked to approved teacher
  await assertFails(studentDb.collection("assessment_answer_keys").doc("pre_test_parijoto").get());
  await assertSucceeds(teacherDb.collection("assessment_answer_keys").doc("pre_test_parijoto").get());

  // Cross-student isolation
  await assertFails(studentDb.collection("pbl_progress").doc(`${OTHER_STUDENT_UID}_mod1`).get());
  await assertFails(studentDb.collection("pbl_progress").get());

  const created = new Date(Date.now() - 5000);
  await assertSucceeds(
    studentDb.collection("pbl_progress").doc(`${STUDENT_UID}_mod1`).set({
      studentId: STUDENT_UID,
      teacherId: TEACHER_UID,
      classId: "class_x1",
      moduleId: "mod1",
      currentPhase: "ORIENTATION",
      phaseStatuses: { ORIENTATION: "IN_PROGRESS" },
      completionPercent: 20,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Student cannot tamper with grades; approved teacher can
  await assertFails(
    studentDb.collection("grades").doc("g1").set({
      studentId: STUDENT_UID,
      teacherId: TEACHER_UID,
      classId: "class_x1",
      moduleId: "mod1",
      finalNumericGrade: 100,
    })
  );
  await assertSucceeds(
    teacherDb.collection("grades").doc("g1").set({
      studentId: STUDENT_UID,
      teacherId: TEACHER_UID,
      classId: "class_x1",
      moduleId: "mod1",
      finalNumericGrade: 90,
    })
  );
});
