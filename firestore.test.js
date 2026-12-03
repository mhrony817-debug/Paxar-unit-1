const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_engineer_1";
const BOB_UID = "bob_engineer_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validSettingsPayload(uid, created) {
  return {
    userId: uid,
    appName: "Paxar Unit-1",
    unitName: "PAXAR UNIT-1",
    companyName: "AVERY DENNISON",
    slogan: "MAKING POSSIBLE™",
    showWatermark: true,
    watermarkOpacity: 0.08,
    coverScale: 1.0,
    coverOffsetY: 0.0,
    themePreset: "NAVY_INDUSTRIAL",
    reportLayout: "EXECUTIVE_GRID",
    lowDieselThresholdLiters: 500,
    notificationsEnabled: true,
    shiftOptions: ["General", "A", "B", "C"],
    reporterNames: ["AD Robin Mia", "AD Mamun"],
    statusOptions: ["Running", "Stop", "Standby", "Auto", "Manual", "Under Maintenance", "Fault"],
    activityStatusOptions: ["Completed", "In Progress", "Pending"],
    remarkCategories: ["General Remarks", "Equipment Faults", "Safety Issues"],
    equipmentCategories: ["GENERATOR", "CHILLER", "COMPRESSOR", "ELECTRICAL", "UPS", "SOLAR", "WATER"],
    createdAt: created,
    updatedAt: created,
  };
}

function validTabPayload(uid, created) {
  return {
    userId: uid,
    title: "Generator & Diesel Management",
    tabType: "EQUIPMENT_SYSTEM",
    iconKey: "bolt",
    sortOrder: 3,
    enabled: true,
    sections: [
      {
        id: "sec_gen",
        title: "Generators",
        sectionType: "EQUIPMENT_LIST",
        category: "GENERATOR",
        enabled: true,
        items: [
          { id: "g1250", name: "G-1250 kVA", code: "GEN-01", required: true }
        ]
      }
    ],
    createdAt: created,
    updatedAt: created,
  };
}

function validReportPayload(uid, created) {
  return {
    userId: uid,
    reportDate: "2026-12-03",
    shift: "General",
    preparedBy: "AD Robin Mia",
    department: "Engineering & Maintenance",
    dutyEngineer: "AD Mamun",
    reportingTime: "08:23 AM",
    approvedBy: "",
    reportStatus: "FINALIZED",
    customInfoFields: [{ label: "Weather", value: "Clear" }],
    meterReadings: [
      { meterId: "m_elec", label: "Electricity Meter", unit: "kWh", previousReading: 21000.0, currentReading: 21886.93, consumption: 886.93 }
    ],
    equipmentStatuses: [
      { equipmentId: "g1250", category: "GENERATOR", name: "G-1250 kVA", status: "Auto", fuelLevel: 80.0 }
    ],
    maintenanceActivities: [],
    remarksAndIssues: [],
    customSectionValues: [],
    attachments: [],
    editHistory: [{ timestamp: "2026-12-03 08:25", editor: "AD Robin Mia", summary: "Initial report" }],
    createdAt: created,
    updatedAt: created,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user: cannot read or write settings, tabs, or reports", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("reports").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tabs").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep_1").set(validReportPayload(ALICE_UID, created))
  );
});

test("Authenticated owner: valid create & partial update on settings, tabs, and reports succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Settings create + update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workspace").doc("settings").set(validSettingsPayload(ALICE_UID, created))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workspace").doc("settings").update({
      unitName: "PAXAR UNIT-1 PRO",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Tab create + update + list
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tabs").doc("tab_gen").set(validTabPayload(ALICE_UID, created))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tabs").doc("tab_gen").update({
      title: "Power & Diesel Systems",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tabs").orderBy("sortOrder").get()
  );

  // Report create + update + list
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep_20261203").set(validReportPayload(ALICE_UID, created))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep_20261203").update({
      shift: "A",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reports").get()
  );
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's records", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep_1").set(validReportPayload(ALICE_UID, created))
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reports").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep_1").update({ shift: "Hijack" }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep_1").delete());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep_2").set(validReportPayload(BOB_UID, created))
  );
});

test("Security hardening: rejects ghost fields, id injection, immutable createdAt mutation, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Ghost field 'id' rejected
  const withId = { ...validReportPayload(ALICE_UID, created), id: "rep_bad" };
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep_bad").set(withId)
  );

  // Ghost field 'isAdmin' rejected
  const withGhost = { ...validSettingsPayload(ALICE_UID, created), isAdmin: true };
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("workspace").doc("settings").set(withGhost)
  );

  // Future timestamp rejected
  const futurePayload = validReportPayload(ALICE_UID, new Date(Date.now() + 60000));
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep_future").set(futurePayload)
  );

  // Immutable createdAt mutation rejected on update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep_ok").set(validReportPayload(ALICE_UID, created))
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep_ok").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
