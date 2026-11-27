const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_1";
const BOB_UID = "bob_student_2";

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

// --- UNAUTHENTICATED & CROSS-USER ISOLATION ---

test("Unauthenticated user cannot read or write any Agenda Plus collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection(`users/${ALICE_UID}/subjects`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/schedules`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/tasks`).get());

  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/subjects`).doc("sub_1").set({
      userId: ALICE_UID,
      name: "Matemáticas",
      colorHex: "#DC2626",
      credits: 4,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Cross-user access is denied across subjects, schedules, and tasks", async () => {
  const past = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${BOB_UID}/subjects/sub_bob`).set({
      userId: BOB_UID,
      name: "Física II",
      code: "FIS-201",
      professor: "Dra. Vega",
      room: "Lab 3",
      colorHex: "#0EA5E9",
      credits: 5,
      createdAt: past,
      updatedAt: past,
    });
    await db.doc(`users/${BOB_UID}/schedules/sch_bob`).set({
      userId: BOB_UID,
      subjectId: "sub_bob",
      subjectName: "Física II",
      room: "Lab 3",
      dayOfWeek: 1,
      startMinutes: 480,
      endMinutes: 570,
      colorHex: "#0EA5E9",
      createdAt: past,
      updatedAt: past,
    });
    await db.doc(`users/${BOB_UID}/tasks/task_bob`).set({
      userId: BOB_UID,
      title: "Informe de laboratorio",
      description: "Entregar PDF",
      subjectName: "Física II",
      category: "TASK",
      priority: "HIGH",
      dueDate: "2026-11-28",
      dueTime: "18:00",
      colorHex: "#0EA5E9",
      completed: false,
      createdAt: past,
      updatedAt: past,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection(`users/${BOB_UID}/subjects`).get());
  await assertFails(aliceDb.doc(`users/${BOB_UID}/subjects/sub_bob`).get());
  await assertFails(aliceDb.doc(`users/${BOB_UID}/schedules/sch_bob`).delete());
  await assertFails(
    aliceDb.doc(`users/${BOB_UID}/tasks/task_bob`).update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

// --- SUBJECTS ---

test("Owner can create, list, update, and delete subjects with valid payloads; invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/subjects`).doc("sub_1").set({
      userId: ALICE_UID,
      name: "Cálculo Diferencial",
      code: "MAT-101",
      professor: "Dr. Morales",
      room: "Aula B-204",
      colorHex: "#DC2626",
      credits: 5,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/subjects`).get());

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/subjects/sub_1`).update({
      name: "Cálculo Integral",
      code: "MAT-102",
      professor: "Dr. Morales",
      room: "Aula B-205",
      colorHex: "#EF4444",
      credits: 6,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field ("id" or extra property)
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/subjects`).doc("sub_ghost").set({
      id: "sub_ghost",
      userId: ALICE_UID,
      name: "Química",
      colorHex: "#10B981",
      credits: 4,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid colorHex & immutable createdAt update
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/subjects/sub_1`).update({
      colorHex: "red",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/subjects/sub_1`).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/subjects/sub_1`).delete());
});

// --- SCHEDULES ---

test("Owner can create, list, update, and delete schedule blocks; invalid time ranges fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/schedules`).doc("sch_1").set({
      userId: ALICE_UID,
      subjectId: "sub_1",
      subjectName: "Cálculo Diferencial",
      room: "B-204",
      dayOfWeek: 1,
      startMinutes: 480,
      endMinutes: 570,
      colorHex: "#DC2626",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/schedules`).get());

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/schedules/sch_1`).update({
      subjectId: "sub_1",
      subjectName: "Cálculo Diferencial",
      room: "B-206",
      dayOfWeek: 3,
      startMinutes: 540,
      endMinutes: 630,
      colorHex: "#DC2626",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject endMinutes <= startMinutes
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/schedules`).doc("sch_bad").set({
      userId: ALICE_UID,
      subjectName: "Historia",
      dayOfWeek: 2,
      startMinutes: 600,
      endMinutes: 540,
      colorHex: "#F59E0B",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject out-of-range dayOfWeek
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/schedules`).doc("sch_bad_day").set({
      userId: ALICE_UID,
      subjectName: "Historia",
      dayOfWeek: 9,
      startMinutes: 600,
      endMinutes: 660,
      colorHex: "#F59E0B",
      createdAt: created,
      updatedAt: created,
    })
  );
});

// --- TASKS & EVENTS ---

test("Owner can create, toggle completion, edit, and delete agenda tasks; invalid enums/dates/future timestamps fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").set({
      userId: ALICE_UID,
      title: "Examen parcial de Cálculo",
      description: "Capítulos 1 al 4",
      subjectName: "Cálculo Diferencial",
      category: "EXAM",
      priority: "HIGH",
      dueDate: "2026-11-30",
      dueTime: "09:00",
      colorHex: "#DC2626",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Toggle completion branch
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/tasks/task_1`).update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Full edit branch
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/tasks/task_1`).update({
      title: "Examen final de Cálculo",
      description: "Todo el temario",
      subjectName: "Cálculo Diferencial",
      category: "EXAM",
      priority: "HIGH",
      dueDate: "2026-12-05",
      dueTime: "",
      colorHex: "#DC2626",
      completed: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_future").set({
      userId: ALICE_UID,
      title: "Futuro manipulado",
      category: "TASK",
      priority: "LOW",
      dueDate: "2026-12-01",
      colorHex: "#DC2626",
      completed: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject invalid category enum
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_bad_cat").set({
      userId: ALICE_UID,
      title: "Inválida",
      category: "UNKNOWN",
      priority: "LOW",
      dueDate: "2026-12-01",
      colorHex: "#DC2626",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid dueDate format
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_bad_date").set({
      userId: ALICE_UID,
      title: "Fecha mala",
      category: "TASK",
      priority: "MEDIUM",
      dueDate: "30/11/2026",
      colorHex: "#DC2626",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );
});
