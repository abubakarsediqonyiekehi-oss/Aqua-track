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

function validSettingsPayload(uid, now) {
  return {
    userId: uid,
    dailyGoalMl: 2500,
    remindersEnabled: true,
    reminderIntervalMinutes: 60,
    activeStartMinutes: 480,
    activeEndMinutes: 1320,
    pauseWhenGoalMet: true,
    preferredUnit: "ML",
    createdAt: now,
    updatedAt: now,
  };
}

function validLogPayload(uid, now) {
  return {
    userId: uid,
    amountMl: 250,
    beverageType: "WATER",
    dateKey: "2026-12-11",
    loggedAtMillis: Date.now(),
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated user: cannot read or write settings or intake_logs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validSettingsPayload(ALICE_UID, now))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("intake_logs").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("intake_logs")
      .doc("log_1")
      .set(validLogPayload(ALICE_UID, now))
  );
});

test("Owner: can create, read, and partially update hydration settings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validSettingsPayload(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update on reminder frequency and active hours
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyGoalMl: 3000,
      reminderIntervalMinutes: 45,
      activeStartMinutes: 420,
      activeEndMinutes: 1260,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field, invalid bounds, immutable createdAt change, and future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      reminderIntervalMinutes: 5, // Below 15 min minimum
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyGoalMl: 2000,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Owner: can create, list, update, and delete intake_logs matching Kotlin payload", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Empty subcollection list succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("intake_logs").get()
  );

  // Create without @DocumentId `id` field
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("intake_logs")
      .doc("log_1")
      .set({
        ...validLogPayload(ALICE_UID, created),
        note: "Morning glass",
      })
  );

  // Query matching Kotlin repository: orderBy loggedAtMillis desc
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("intake_logs")
      .orderBy("loggedAtMillis", "desc")
      .get()
  );

  // Partial update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("intake_logs")
      .doc("log_1")
      .update({
        amountMl: 500,
        beverageType: "SPARKLING",
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject including `id` field in payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("intake_logs")
      .doc("log_2")
      .set({
        id: "log_2",
        ...validLogPayload(ALICE_UID, created),
      })
  );

  // Reject oversized note or invalid beverageType
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("intake_logs")
      .doc("log_3")
      .set({
        ...validLogPayload(ALICE_UID, created),
        note: "x".repeat(101),
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("intake_logs")
      .doc("log_4")
      .set({
        ...validLogPayload(ALICE_UID, created),
        beverageType: "SODA",
      })
  );

  // Owner can delete
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("intake_logs").doc("log_1").delete()
  );
});

test("Cross-user isolation: Alice cannot read, list, or write Bob's settings or logs", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const now = new Date(Date.now() - 10000);
    await context.firestore().collection("users").doc(BOB_UID).set(validSettingsPayload(BOB_UID, now));
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("intake_logs")
      .doc("bob_log_1")
      .set(validLogPayload(BOB_UID, now));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({ dailyGoalMl: 1000 }));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("intake_logs").get());
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("intake_logs")
      .doc("bob_log_1")
      .delete()
  );
  // Spoofing userId inside own path also fails
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("intake_logs")
      .doc("spoof")
      .set(validLogPayload(BOB_UID, new Date(Date.now() - 1000)))
  );
});
