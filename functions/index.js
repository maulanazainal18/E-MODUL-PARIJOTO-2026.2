const { onDocumentWritten } = require("firebase-functions/v2/firestore");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");

initializeApp();

const DATABASE_ID = "ai-studio-android-emodulpa-8894a454-7b33-438f-8c89-7421efd0c33d";
const OPTION_LABELS = new Set(["A", "B", "C", "D", "E"]);
const SAFE_DOC_ID_REGEX = /^[a-zA-Z0-9_-]{1,160}$/;

function isSafeDocId(value) {
  return typeof value === "string" && SAFE_DOC_ID_REGEX.test(value);
}

function normalizeOption(raw) {
  if (typeof raw !== "string") return "";
  const trimmed = raw.trim().toUpperCase();
  if (OPTION_LABELS.has(trimmed)) return trimmed;
  const first = trimmed.charAt(0);
  return OPTION_LABELS.has(first) ? first : "";
}

function clampScore(value) {
  const numeric = Number(value);
  if (!Number.isFinite(numeric)) return 0;
  return Math.min(100, Math.max(0, Math.round(numeric)));
}

function answersEqual(a, b) {
  const left = a && typeof a === "object" ? a : {};
  const right = b && typeof b === "object" ? b : {};
  const leftKeys = Object.keys(left).sort();
  const rightKeys = Object.keys(right).sort();
  if (leftKeys.length !== rightKeys.length) return false;
  return leftKeys.every((key, idx) => key === rightKeys[idx] && left[key] === right[key]);
}

async function scoreMultipleChoiceInternal(db, attemptId, attemptData) {
  if (!isSafeDocId(attemptId)) return null;
  const assessmentId = attemptData && attemptData.assessmentId;
  if (!isSafeDocId(assessmentId)) return null;

  const [assessmentSnap, questionsSnap, keySnap] = await Promise.all([
    db.collection("assessments").doc(assessmentId).get(),
    db.collection("assessments").doc(assessmentId).collection("questions").get(),
    db.collection("assessment_answer_keys").doc(assessmentId).get(),
  ]);

  if (!assessmentSnap.exists || !keySnap.exists) return null;
  const assessmentData = assessmentSnap.data() || {};
  if (
    assessmentData.teacherId !== attemptData.teacherId ||
    assessmentData.classId !== attemptData.classId
  ) {
    return null;
  }

  const keyData = keySnap.data() || {};
  const mcKeys = keyData.mcKeys && typeof keyData.mcKeys === "object" ? keyData.mcKeys : {};

  const mcQuestionIds = questionsSnap.docs
    .filter((doc) => (doc.data() || {}).type === "MULTIPLE_CHOICE")
    .map((doc) => doc.id);
  const essayCount = questionsSnap.docs.filter(
    (doc) => (doc.data() || {}).type === "ESSAY"
  ).length;

  let correctCount = 0;
  const answers = attemptData.answers && typeof attemptData.answers === "object" ? attemptData.answers : {};
  for (const qId of mcQuestionIds) {
    const expected = normalizeOption(mcKeys[qId]);
    const actual = normalizeOption(answers[qId]);
    if (expected && expected === actual) {
      correctCount += 1;
    }
  }

  const mcTotalQuestions = mcQuestionIds.length;
  const mcAutoScore =
    mcTotalQuestions > 0 ? Math.round((correctCount * 100) / mcTotalQuestions) : 0;

  const currentEssayScore = clampScore(attemptData.essayScore);
  let totalScore = 0;
  if (mcTotalQuestions > 0 && essayCount === 0) {
    totalScore = mcAutoScore;
  } else if (mcTotalQuestions === 0 && essayCount > 0) {
    totalScore = currentEssayScore;
  } else if (mcTotalQuestions > 0 && essayCount > 0) {
    totalScore = clampScore(mcAutoScore * 0.6 + currentEssayScore * 0.4);
  }

  const attemptRef = db.collection("assessment_attempts").doc(attemptId);
  const auditRef = attemptRef.collection("audit_logs").doc();
  const batch = db.batch();
  batch.update(attemptRef, {
    mcCorrectCount: correctCount,
    mcTotalQuestions,
    mcAutoScore,
    totalScore,
    gradedAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  });
  batch.set(auditRef, {
    attemptId,
    assessmentId,
    actorId: "cloud_function_grader",
    actorName: "Backend Penilai PG Otomatis",
    actorRole: "TEACHER",
    action: "MC_AUTO_GRADED",
    details: `Backend menilai PG: ${correctCount}/${mcTotalQuestions} benar (Skor PG: ${mcAutoScore}).`,
    timestamp: FieldValue.serverTimestamp(),
  });
  await batch.commit();
  return { correctCount, mcTotalQuestions, mcAutoScore, totalScore };
}

/**
 * Trigger otomatis saat murid melakukan Kumpulkan Final (SUBMITTED).
 * Kunci jawaban hanya dibaca oleh Admin SDK di server — tidak pernah dikirim ke klien murid.
 */
exports.onAssessmentAttemptSubmitted = onDocumentWritten(
  {
    document: "assessment_attempts/{attemptId}",
    database: DATABASE_ID,
  },
  async (event) => {
    const after = event.data && event.data.after ? event.data.after.data() : null;
    const before = event.data && event.data.before ? event.data.before.data() : null;
    if (!after || after.status !== "SUBMITTED") return;
    if (
      before &&
      before.status === "SUBMITTED" &&
      Boolean(after.gradedAt) &&
      answersEqual(before.answers, after.answers)
    ) {
      return;
    }

    const db = getFirestore(DATABASE_ID);
    await scoreMultipleChoiceInternal(db, event.params.attemptId, after);
  }
);

/**
 * Callable endpoint khusus guru untuk memicu penilaian ulang PG tepercaya di server.
 * enforceAppCheck dibiarkan false hingga App Check Play Integrity selesai diverifikasi di produksi.
 */
exports.gradeAssessmentMc = onCall(
  { enforceAppCheck: false },
  async (request) => {
    if (!request.auth || !request.auth.uid) {
      throw new HttpsError("unauthenticated", "Autentikasi Google diperlukan.");
    }
    if (!request.auth.token || request.auth.token.email_verified !== true) {
      throw new HttpsError("permission-denied", "Email Google harus terverifikasi.");
    }

    const rawAttemptId = request.data && request.data.attemptId;
    const attemptId = typeof rawAttemptId === "string" ? rawAttemptId.trim() : "";
    if (!isSafeDocId(attemptId)) {
      throw new HttpsError("invalid-argument", "Format attemptId tidak valid.");
    }

    const db = getFirestore(DATABASE_ID);
    const userSnap = await db.collection("users").doc(request.auth.uid).get();
    const userData = userSnap.data() || {};
    if (!userSnap.exists || userData.isApproved !== true || userData.role !== "TEACHER") {
      throw new HttpsError("permission-denied", "Hanya guru terverifikasi yang diizinkan.");
    }

    const attemptSnap = await db.collection("assessment_attempts").doc(attemptId).get();
    if (!attemptSnap.exists) {
      throw new HttpsError("not-found", "Data percobaan asesmen tidak ditemukan.");
    }
    const attemptData = attemptSnap.data() || {};
    if (attemptData.teacherId !== request.auth.uid) {
      throw new HttpsError("permission-denied", "Bukan pengampu kelas untuk percobaan ini.");
    }
    if (attemptData.status !== "SUBMITTED" && attemptData.status !== "GRADED") {
      throw new HttpsError(
        "failed-precondition",
        "Hanya percobaan berstatus SUBMITTED atau GRADED yang dapat dinilai ulang."
      );
    }

    if (isSafeDocId(attemptData.classId)) {
      const classSnap = await db.collection("classes").doc(attemptData.classId).get();
      if (!classSnap.exists || (classSnap.data() || {}).teacherId !== request.auth.uid) {
        throw new HttpsError("permission-denied", "Kepemilikan kelas tidak valid.");
      }
    }

    return await scoreMultipleChoiceInternal(db, attemptId, attemptData);
  }
);
