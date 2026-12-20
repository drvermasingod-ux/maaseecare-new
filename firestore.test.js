const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated user cannot read or write any Maa See Care data", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice",
      activeJourney: "PREGNANT",
      language: "en",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("reminders").get()
  );
});

test("Owner can create and partially update UserProfile; shadow & cross-user writes fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Priya Sharma",
      spouseName: "Rahul Sharma",
      mobileNumber: "9876543210",
      email: "priya@example.com",
      activeJourney: "PREGNANT",
      language: "hi",
      membershipTier: "ACTIVE",
      consentAccepted: true,
      aiVoiceConsent: true,
      voiceLanguage: "hi",
      voiceSpeed: 1.0,
      onboardingCompleted: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeJourney: "POSTPARTUM",
      language: "en",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost/shadow field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user read or write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      fullName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("JourneyProfiles, MedicalReports, DailyLogs, Reminders, Expenses & AccessLogs enforce parity and ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Journey profile create + archive update
  const jpRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("journey_profiles")
    .doc("pregnant_active");

  await assertSucceeds(
    jpRef.set({
      userId: ALICE_UID,
      journeyType: "PREGNANT",
      status: "ACTIVE",
      lmpDate: "2026-06-15",
      eddDate: "2027-03-22",
      pregnancyType: "Single",
      firstPregnancy: true,
      doctorName: "Dr. Meera Verma",
      hospitalName: "Maa Care Clinic",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    jpRef.update({
      status: "ARCHIVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Medical report with @DocumentId parity (no 'id' field allowed)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("medical_reports")
      .doc("rep_bad")
      .set({
        id: "rep_bad",
        userId: ALICE_UID,
        journeyType: "PREGNANT",
        category: "Ultrasound",
        title: "Anomaly Scan",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("medical_reports")
      .doc("rep_1")
      .set({
        userId: ALICE_UID,
        journeyType: "PREGNANT",
        category: "Blood Test",
        title: "CBC & Hemoglobin",
        reportDate: "2026-12-01",
        extractedText: "Hb: 11.4 g/dL",
        summaryHindi: "हीमोग्लोबिन सामान्य सीमा के करीब है। डॉक्टर से परामर्श लें।",
        summaryEnglish: "Hemoglobin is near normal range. Please review with your doctor.",
        createdAt: created,
        updatedAt: created,
      })
  );

  // DailyLog + CareReminder + TreatmentExpense + AccessLog
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("daily_logs")
      .doc("log_1")
      .set({
        userId: ALICE_UID,
        journeyType: "POSTPARTUM",
        logType: "FEEDING",
        dateStr: "2026-12-08",
        timeStr: "08:30 AM",
        title: "Breastfeeding",
        metricValue: "15 mins",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("reminders")
      .doc("rem_1")
      .set({
        userId: ALICE_UID,
        journeyType: "IVF_IUI",
        reminderType: "MEDICINE",
        title: "Folic Acid 5mg",
        scheduleText: "Daily 9:00 AM",
        completed: false,
        doctorConfirmed: true,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("expenses")
      .doc("exp_1")
      .set({
        userId: ALICE_UID,
        journeyType: "IVF_IUI",
        category: "CONSULTATION",
        title: "Fertility Specialist Visit",
        amountInr: 1500,
        expenseDate: "2026-12-05",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("access_logs")
      .doc("acc_1")
      .set({
        userId: ALICE_UID,
        actorRole: "PATIENT",
        action: "Enabled partner fertility record sharing",
        scope: "CONCEIVE",
        timestampStr: "2026-12-08 10:00",
        createdAt: created,
        updatedAt: created,
      })
  );

  // List queries succeed for owner, fail for Bob
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("journey_profiles").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("medical_reports").get()
  );

  // Reject future tampered timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("expenses")
      .doc("exp_future")
      .set({
        userId: ALICE_UID,
        journeyType: "IVF_IUI",
        category: "TESTS",
        title: "Future Test",
        amountInr: 500,
        createdAt: new Date(Date.now() + 120000),
        updatedAt: new Date(Date.now() + 120000),
      })
  );
});

test("Sequential account_sequence counter starts at 2700001 and only increments by +1", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauth = testEnv.unauthenticatedContext().firestore();

  const counterRefAlice = aliceDb.collection("system_counters").doc("account_sequence");
  const counterRefBob = bobDb.collection("system_counters").doc("account_sequence");

  // Unauthenticated cannot create or read
  await assertFails(unauth.collection("system_counters").doc("account_sequence").get());

  // First creation must start strictly at 2700001
  await assertFails(aliceDb.collection("system_counters").doc("other").set({ nextNumber: 2700001 }));
  await assertFails(counterRefAlice.set({ nextNumber: 2700005 }));
  await assertSucceeds(counterRefAlice.set({ nextNumber: 2700001 }));

  // Next update by Bob must increment by exactly +1 -> 2700002
  await assertFails(counterRefBob.update({ nextNumber: 2700005 }));
  await assertFails(counterRefBob.update({ nextNumber: 2700000 }));
  await assertSucceeds(counterRefBob.update({ nextNumber: 2700002 }));

  // Delete or list is always forbidden
  await assertFails(counterRefAlice.delete());
  await assertFails(aliceDb.collection("system_counters").get());
});

