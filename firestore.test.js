const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_pg_001";
const COACH_UID = "coach_rahul_002";
const PARENT_UID = "parent_patil_003";
const STRANGER_UID = "stranger_999";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastDate = (offsetMs = 5000) => new Date(Date.now() - offsetMs);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: "policemaza100@gmail.com",
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext(STRANGER_UID, {
    email: "policemaza100@gmail.com",
    email_verified: false,
  });
}

function coachContext() {
  return testEnv.authenticatedContext(COACH_UID, {
    email: "coach@pgcricket.academy",
    email_verified: true,
  });
}

function parentContext() {
  return testEnv.authenticatedContext(PARENT_UID, {
    email: "parent@pgcricket.academy",
    email_verified: true,
  });
}

function strangerContext() {
  return testEnv.authenticatedContext(STRANGER_UID, {
    email: "stranger@example.com",
    email_verified: true,
  });
}

function validStudentPayload(overrides = {}) {
  const ts = pastDate();
  return {
    ownerUid: ADMIN_UID,
    studentCode: "PG-2026-001",
    fullName: "Rahul Patil",
    dob: "2012-05-14",
    age: 14,
    admissionDate: "2026-12-04",
    batchId: "batch_morning_u16",
    batchName: "U-16 Morning Strength",
    guardianName: "Suresh Patil",
    guardianContact: "+919822001122",
    emergencyContact: "+919822001133",
    cricketRole: "ALL_ROUNDER",
    battingHand: "Right-Handed",
    bowlingStyle: "Right-Arm Medium",
    guardianConsentSigned: true,
    admissionStatus: "ACTIVE",
    guardianUid: PARENT_UID,
    coachUid: COACH_UID,
    staffUids: [ADMIN_UID, COACH_UID],
    authorizedUids: [ADMIN_UID, COACH_UID, PARENT_UID],
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validAttendancePayload(overrides = {}) {
  const ts = pastDate();
  const checkInMs = Date.now() - 6300000;
  return {
    ownerUid: ADMIN_UID,
    studentId: "stu_rahul_1",
    studentCode: "PG-2026-001",
    studentName: "Rahul Patil",
    batchId: "batch_morning_u16",
    batchName: "U-16 Morning Strength",
    coachId: "coach_1",
    coachName: "Coach Vikram",
    dateKey: "2026-12-04",
    status: "PRESENT",
    checkInEpochMs: checkInMs,
    checkOutEpochMs: 0,
    checkInDisplay: "06:30 AM",
    durationMinutes: 0,
    remarks: "On time",
    guardianUid: PARENT_UID,
    staffUids: [ADMIN_UID, COACH_UID],
    authorizedUids: [ADMIN_UID, COACH_UID, PARENT_UID],
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validWorkoutPayload(overrides = {}) {
  const ts = pastDate();
  return {
    ownerUid: ADMIN_UID,
    studentId: "stu_rahul_1",
    studentCode: "PG-2026-001",
    studentName: "Rahul Patil",
    studentAge: 14,
    batchId: "batch_morning_u16",
    batchName: "U-16 Morning Strength",
    coachId: "coach_1",
    coachName: "Coach Vikram",
    dateKey: "2026-12-04",
    startTime: "06:30 AM",
    endTime: "08:15 AM",
    durationMinutes: 105,
    sessionObjective: "Speed and Core Stability",
    exercises: [
      {
        name: "Bodyweight Squat",
        category: "Strength Training",
        sets: 3,
        reps: 12,
        weightKg: 0.0,
        durationSec: 0,
        distanceM: 0.0,
        restSec: 60,
        rpe: 6,
        completionStatus: "COMPLETED",
        coachNotes: "Good form",
      },
    ],
    effortRating: 7,
    coachComments: "Strong core control today",
    nextSessionRecommendations: "Progress agility ladder drills",
    completedCount: 1,
    missedCount: 0,
    finalized: false,
    guardianUid: PARENT_UID,
    staffUids: [ADMIN_UID, COACH_UID],
    authorizedUids: [ADMIN_UID, COACH_UID, PARENT_UID],
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("students").get());
  await assertFails(unauth.collection("students").doc("stu_1").set(validStudentPayload()));
  await assertFails(unauth.collection("attendance").get());
  await assertFails(unauth.collection("workoutLogs").get());
});

test("Red Team: Spoofed admin email with email_verified=false is rejected", async () => {
  const spoofDb = spoofedAdminContext().firestore();
  await assertFails(
    spoofDb.collection("users").doc(STRANGER_UID).set({
      userId: STRANGER_UID,
      displayName: "Spoofer",
      email: "policemaza100@gmail.com",
      role: "SUPER_ADMIN",
      languageCode: "en",
      darkTheme: false,
      notificationsEnabled: true,
      academyOwnerUid: ADMIN_UID,
      linkedStudentIds: [],
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User self-registration cannot escalate role above PARENT; bootstrapped admin can register as SUPER_ADMIN", async () => {
  const ts = pastDate();
  await assertSucceeds(
    adminContext().firestore().collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      displayName: "Priya Geet Admin",
      email: "policemaza100@gmail.com",
      role: "SUPER_ADMIN",
      languageCode: "en",
      darkTheme: false,
      notificationsEnabled: true,
      academyOwnerUid: ADMIN_UID,
      linkedStudentIds: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Stranger cannot self-assign COACH or SUPER_ADMIN
  await assertFails(
    strangerContext().firestore().collection("users").doc(STRANGER_UID).set({
      userId: STRANGER_UID,
      displayName: "Rogue User",
      email: "stranger@example.com",
      role: "COACH",
      languageCode: "en",
      darkTheme: false,
      notificationsEnabled: true,
      academyOwnerUid: ADMIN_UID,
      linkedStudentIds: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Parent registers safely as PARENT and cannot self-promote on update
  await assertSucceeds(
    parentContext().firestore().collection("users").doc(PARENT_UID).set({
      userId: PARENT_UID,
      displayName: "Suresh Patil",
      email: "parent@pgcricket.academy",
      role: "PARENT",
      languageCode: "mr",
      darkTheme: false,
      notificationsEnabled: true,
      academyOwnerUid: ADMIN_UID,
      linkedStudentIds: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    parentContext().firestore().collection("users").doc(PARENT_UID).update({
      role: "SUPER_ADMIN",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    parentContext().firestore().collection("users").doc(PARENT_UID).update({
      languageCode: "en",
      darkTheme: true,
      updatedAt: pastDate(1000),
    })
  );
});

test("Students: Admin creates with consent; Parent reads only linked child; Stranger denied; Shadow fields rejected", async () => {
  const adminDb = adminContext().firestore();
  await assertSucceeds(
    adminDb.collection("students").doc("stu_rahul_1").set(validStudentPayload())
  );

  // Reject ghost/shadow field (including @DocumentId 'id')
  await assertFails(
    adminDb.collection("students").doc("stu_shadow").set(
      validStudentPayload({ id: "stu_shadow" })
    )
  );
  await assertFails(
    adminDb.collection("students").doc("stu_ghost").set(
      validStudentPayload({ isVerified: true })
    )
  );

  // Linked parent can read via get and scoped list query
  const parentDb = parentContext().firestore();
  await assertSucceeds(parentDb.collection("students").doc("stu_rahul_1").get());
  await assertSucceeds(
    parentDb.collection("students").where("authorizedUids", "array-contains", PARENT_UID).get()
  );
  // Unfiltered list query by parent fails
  await assertFails(parentDb.collection("students").get());
  // Parent cannot modify student record
  await assertFails(
    parentDb.collection("students").doc("stu_rahul_1").update({
      fullName: "Tampered",
      updatedAt: pastDate(1000),
    })
  );

  // Unauthorized stranger cannot read or modify another student's data
  const strangerDb = strangerContext().firestore();
  await assertFails(strangerDb.collection("students").doc("stu_rahul_1").get());
  await assertFails(
    strangerDb.collection("students").doc("stu_rahul_1").update({
      trainingGoal: "Hacked",
      updatedAt: pastDate(1000),
    })
  );
});

test("Attendance: Coach checks in, checks out, cannot check out before check in, manual correction requires reason", async () => {
  const coachDb = coachContext().firestore();
  const docId = "stu_rahul_1_2026-12-04";
  const initial = validAttendancePayload();

  await assertSucceeds(coachDb.collection("attendance").doc(docId).set(initial));

  // Reject check-out before check-in
  await assertFails(
    coachDb.collection("attendance").doc(docId).update({
      checkOutEpochMs: initial.checkInEpochMs - 60000,
      checkOutDisplay: "06:29 AM",
      durationMinutes: 0,
      updatedAt: pastDate(1000),
    })
  );

  // Valid check-out succeeds
  await assertSucceeds(
    coachDb.collection("attendance").doc(docId).update({
      checkOutEpochMs: initial.checkInEpochMs + 6300000,
      checkOutDisplay: "08:15 AM",
      durationMinutes: 105,
      updatedAt: pastDate(1000),
    })
  );

  // Second update without correctionReason fails
  await assertFails(
    coachDb.collection("attendance").doc(docId).update({
      status: "LATE",
      updatedAt: pastDate(500),
    })
  );

  // Authorized correction WITH mandatory reason succeeds
  await assertSucceeds(
    coachDb.collection("attendance").doc(docId).update({
      status: "LATE",
      correctionReason: "Verified arrival time with coach gate register",
      correctedByUid: COACH_UID,
      updatedAt: pastDate(500),
    })
  );

  // Linked parent can read attendance via scoped query, cannot edit
  const parentDb = parentContext().firestore();
  await assertSucceeds(
    parentDb.collection("attendance").where("authorizedUids", "array-contains", PARENT_UID).get()
  );
  await assertFails(
    parentDb.collection("attendance").doc(docId).update({
      remarks: "Parent edit",
      updatedAt: pastDate(400),
    })
  );
});

test("WorkoutLog: Coach creates draft, finalizes, and finalized session is locked unless correctionReason provided", async () => {
  const coachDb = coachContext().firestore();
  await assertSucceeds(
    coachDb.collection("workoutLogs").doc("wk_1").set(validWorkoutPayload())
  );

  // Finalize draft
  await assertSucceeds(
    coachDb.collection("workoutLogs").doc("wk_1").update({
      finalized: true,
      finalizedByUid: COACH_UID,
      updatedAt: pastDate(1000),
    })
  );

  // Coach cannot silently alter finalized workout without correctionReason
  await assertFails(
    coachDb.collection("workoutLogs").doc("wk_1").update({
      coachComments: "Silent edit",
      updatedAt: pastDate(500),
    })
  );

  // Coach CAN correct finalized session with mandatory correctionReason
  await assertSucceeds(
    coachDb.collection("workoutLogs").doc("wk_1").update({
      coachComments: "Updated sprint time after stopwatch check",
      correctionReason: "Stopwatch sync adjustment",
      updatedAt: pastDate(500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    coachDb.collection("workoutLogs").doc("wk_future").set(
      validWorkoutPayload({ createdAt: new Date(Date.now() + 60000) })
    )
  );
});

test("Batches, Coaches, FitnessAssessments, AuditLogs, ConsentRecords, Notifications enforce strict isolation", async () => {
  const ts = pastDate();
  const adminDb = adminContext().firestore();
  const coachDb = coachContext().firestore();
  const parentDb = parentContext().firestore();
  const strangerDb = strangerContext().firestore();

  // Coach creation by Admin
  await assertSucceeds(
    adminDb.collection("coaches").doc("coach_1").set({
      ownerUid: ADMIN_UID,
      coachUid: COACH_UID,
      fullName: "Coach Vikram Deshmukh",
      email: "coach@pgcricket.academy",
      phone: "+919822112233",
      specialization: "Cricket Speed & Conditioning",
      qualification: "CSCS Level 2",
      assignedBatchIds: ["batch_morning_u16"],
      status: "ACTIVE",
      staffUids: [ADMIN_UID, COACH_UID],
      authorizedUids: [ADMIN_UID, COACH_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Batch creation by Admin
  await assertSucceeds(
    adminDb.collection("batches").doc("batch_morning_u16").set({
      ownerUid: ADMIN_UID,
      batchName: "U-16 Morning Strength",
      ageGroup: "U-16",
      capacity: 25,
      coachId: "coach_1",
      coachName: "Coach Vikram Deshmukh",
      coachUid: COACH_UID,
      trainingDays: ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat"],
      startTime: "06:30",
      endTime: "08:15",
      status: "ACTIVE",
      staffUids: [ADMIN_UID, COACH_UID],
      authorizedUids: [ADMIN_UID, COACH_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Fitness assessment creation by Coach
  await assertSucceeds(
    coachDb.collection("fitnessAssessments").doc("assess_1").set({
      ownerUid: ADMIN_UID,
      studentId: "stu_rahul_1",
      studentCode: "PG-2026-001",
      studentName: "Rahul Patil",
      batchId: "batch_morning_u16",
      batchName: "U-16 Morning Strength",
      coachId: "coach_1",
      coachName: "Coach Vikram Deshmukh",
      testDate: "2026-12-04",
      testName: "20 Metre Sprint",
      protocol: "Standing Start Electronic Gate",
      unit: "sec",
      measurement: 3.18,
      previousResult: 3.30,
      improvementPercent: 3.64,
      higherIsBetter: false,
      coachObservation: "Explosive first 10m drive",
      guardianUid: PARENT_UID,
      staffUids: [ADMIN_UID, COACH_UID],
      authorizedUids: [ADMIN_UID, COACH_UID, PARENT_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Audit log is append-only (no update/delete even by admin; parents cannot read)
  await assertSucceeds(
    coachDb.collection("auditLogs").doc("log_1").set({
      ownerUid: ADMIN_UID,
      action: "ATTENDANCE_CORRECTION",
      entityType: "attendance",
      entityId: "stu_rahul_1_2026-12-04",
      actorUid: COACH_UID,
      actorName: "Coach Vikram Deshmukh",
      actorRole: "COACH",
      reason: "Gate check verified",
      summary: "Updated status from PRESENT to LATE",
      staffUids: [ADMIN_UID, COACH_UID],
      authorizedUids: [ADMIN_UID, COACH_UID],
      createdAt: ts,
    })
  );
  await assertFails(adminDb.collection("auditLogs").doc("log_1").delete());
  await assertFails(parentDb.collection("auditLogs").doc("log_1").get());

  // Consent record created by Admin, readable by Parent, denied to Stranger
  await assertSucceeds(
    adminDb.collection("consentRecords").doc("consent_1").set({
      ownerUid: ADMIN_UID,
      studentId: "stu_rahul_1",
      studentName: "Rahul Patil",
      guardianName: "Suresh Patil",
      guardianContact: "+919822001122",
      consentVersion: "v1.0",
      photoConsent: true,
      dataProcessingConsent: true,
      healthNotesConsent: true,
      consentDate: "2026-12-04",
      guardianUid: PARENT_UID,
      staffUids: [ADMIN_UID, COACH_UID],
      authorizedUids: [ADMIN_UID, COACH_UID, PARENT_UID],
      createdAt: ts,
    })
  );
  await assertSucceeds(parentDb.collection("consentRecords").doc("consent_1").get());
  await assertFails(strangerDb.collection("consentRecords").doc("consent_1").get());

  // Notification read toggle allowed for authorized parent, denied to stranger
  await assertSucceeds(
    coachDb.collection("notifications").doc("notif_1").set({
      ownerUid: ADMIN_UID,
      title: "Attendance Recorded",
      body: "Rahul Patil checked in at 06:30 AM.",
      type: "ATTENDANCE",
      targetStudentId: "stu_rahul_1",
      recipientUid: PARENT_UID,
      read: false,
      staffUids: [ADMIN_UID, COACH_UID],
      authorizedUids: [ADMIN_UID, COACH_UID, PARENT_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    parentDb.collection("notifications").doc("notif_1").update({
      read: true,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(strangerDb.collection("notifications").doc("notif_1").get());
});
