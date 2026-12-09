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

test("Unauthenticated user: cannot read or write goals, meals, or waterLogs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      age: 28,
      gender: "FEMALE",
      weightKg: 64.5,
      heightCm: 168,
      activityLevel: "MODERATE",
      calorieTarget: 2000,
      proteinTargetG: 130,
      carbsTargetG: 220,
      fatTargetG: 65,
      waterTargetMl: 2500,
      goalStyle: "BALANCED",
      profileCompleted: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("meals").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("waterLogs").get()
  );
});

test("UserGoals: owner can create and partially update; ghost fields, list, and cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // List /users must always fail
  await assertFails(aliceDb.collection("users").get());

  // Valid create matching Kotlin UserGoals payload
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      age: 29,
      gender: "MALE",
      weightKg: 76.5,
      heightCm: 178,
      activityLevel: "MODERATE",
      calorieTarget: 2100,
      proteinTargetG: 140,
      carbsTargetG: 210,
      fatTargetG: 70,
      waterTargetMl: 2500,
      goalStyle: "BALANCED",
      profileCompleted: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      weightKg: 75.2,
      calorieTarget: 1950,
      goalStyle: "GENTLE_LOSS",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject out-of-bounds age or height
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      age: 8,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field (Shadow Update test)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      calorieTarget: 1900,
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user read and write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      calorieTarget: 1500,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("MealEntry: owner create, partial update, favorite toggle, and query succeed; invalid & cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Create without optional servingNote (filtered out in Kotlin)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_1").set({
      userId: ALICE_UID,
      name: "Greek Yogurt & Berries",
      mealType: "BREAKFAST",
      dateKey: "2026-12-09",
      calories: 320,
      proteinG: 24,
      carbsG: 36,
      fatG: 8,
      source: "QUICK_ADD",
      favorite: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Create with optional servingNote
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_2").set({
      userId: ALICE_UID,
      name: "Grilled Salmon Bowl",
      mealType: "LUNCH",
      dateKey: "2026-12-09",
      calories: 580,
      proteinG: 42,
      carbsG: 48,
      fatG: 22,
      servingNote: "1 medium bowl",
      source: "SMART_AI",
      favorite: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Favorite toggle partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_1").update({
      favorite: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Full edit partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_1").update({
      name: "Greek Yogurt, Honey & Walnuts",
      calories: 390,
      proteinG: 25,
      carbsG: 40,
      fatG: 14,
      servingNote: "1 bowl",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner list query matching Kotlin repository
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("meals")
      .where("dateKey", "==", "2026-12-09")
      .get()
  );

  // Reject @DocumentId `id` key in payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_3").set({
      id: "meal_3",
      userId: ALICE_UID,
      name: "Apple",
      mealType: "SNACK",
      dateKey: "2026-12-09",
      calories: 95,
      proteinG: 0,
      carbsG: 25,
      fatG: 0,
      source: "QUICK_ADD",
      favorite: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid dateKey and future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_4").set({
      userId: ALICE_UID,
      name: "Apple",
      mealType: "SNACK",
      dateKey: "12-09-2026",
      calories: 95,
      proteinG: 0,
      carbsG: 25,
      fatG: 0,
      source: "QUICK_ADD",
      favorite: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_5").set({
      userId: ALICE_UID,
      name: "Apple",
      mealType: "SNACK",
      dateKey: "2026-12-09",
      calories: 95,
      proteinG: 0,
      carbsG: 25,
      fatG: 0,
      source: "QUICK_ADD",
      favorite: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject cross-user read, list, update, delete
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("meals").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_1").delete()
  );
});

test("WaterLog: owner create, update, and list succeed; mismatched dateKey & cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("waterLogs")
      .doc("2026-12-09")
      .set({
        userId: ALICE_UID,
        dateKey: "2026-12-09",
        amountMl: 500,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("waterLogs")
      .doc("2026-12-09")
      .update({
        amountMl: 750,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("waterLogs").get()
  );

  // Mismatched dateKey vs doc ID must fail
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("waterLogs")
      .doc("2026-12-09")
      .set({
        userId: ALICE_UID,
        dateKey: "2026-12-08",
        amountMl: 500,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Cross-user access fails
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("waterLogs").get()
  );
});
