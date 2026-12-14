const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DATABASE_ID = "ai-studio-android-2027-cdec70bf-08de-4060-89c4-814816140278";
const GROUP_ID = "maratha_seva_sangh_majalgaon";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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

function dbFor(uid) {
  return uid
    ? testEnv.authenticatedContext(uid).firestore(DATABASE_ID)
    : testEnv.unauthenticatedContext().firestore(DATABASE_ID);
}

test("Unauthenticated user cannot read or write any shared Bachat Gat collection", async () => {
  const unauthDb = dbFor(null);
  const ts = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("bachatGats").doc(GROUP_ID).get());
  await assertFails(
    unauthDb.collection("bachatGats").doc(GROUP_ID).collection("members").get()
  );
  await assertFails(
    unauthDb
      .collection("bachatGats")
      .doc(GROUP_ID)
      .set({
        updatedByUid: ALICE_UID,
        name: "मराठा सेवा संघ बचत गट, माजलगाव",
        monthlySavingAmount: 1000,
        interestRatePercent: 1,
        secondaryInterestRatePercent: 2,
        lateFeeAmount: 50,
        dueDayOfMonth: 3,
        dailyFineAmount: 5,
        bankName: "",
        syncVersion: 1,
        createdAt: ts,
        updatedAt: ts,
      })
  );
});

test("Shared group is readable across different authenticated devices while blocking arbitrary group IDs and user PII", async () => {
  const aliceDb = dbFor(ALICE_UID);
  const bobDb = dbFor(BOB_UID);
  const ts = new Date(Date.now() - 2000);

  // Alice creates shared Bachat Gat document
  await assertSucceeds(
    aliceDb.collection("bachatGats").doc(GROUP_ID).set({
      updatedByUid: ALICE_UID,
      name: "मराठा सेवा संघ बचत गट, माजलगाव",
      monthlySavingAmount: 1000.0,
      interestRatePercent: 1.0,
      secondaryInterestRatePercent: 2.0,
      lateFeeAmount: 50.0,
      dueDayOfMonth: 3,
      dailyFineAmount: 5.0,
      bankName: "स्टेट बँक ऑफ इंडिया",
      establishmentDateMillis: 1700000000000,
      syncVersion: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob on another mobile with another account CAN read the shared Bachat Gat
  await assertSucceeds(bobDb.collection("bachatGats").doc(GROUP_ID).get());
  await assertSucceeds(
    bobDb.collection("bachatGats").doc(GROUP_ID).collection("members").limit(200).get()
  );

  // Listing all bachatGats or reading an unknown groupId is denied
  await assertFails(bobDb.collection("bachatGats").get());
  await assertFails(bobDb.collection("bachatGats").doc("other_group").get());

  // Personal user profile remains strictly isolated per user
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "अध्यक्ष खाते",
      email: "alice@example.com",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());
});

test("Shared SavingGroup validation rejects spoofing updatedByUid, mutating createdAt, future timestamps, and extra fields", async () => {
  const aliceDb = dbFor(ALICE_UID);
  const bobDb = dbFor(BOB_UID);
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);
  const future = new Date(Date.now() + 60000);

  const groupRef = aliceDb.collection("bachatGats").doc(GROUP_ID);
  await assertSucceeds(
    groupRef.set({
      updatedByUid: ALICE_UID,
      name: "मराठा सेवा संघ बचत गट, माजलगाव",
      monthlySavingAmount: 1000.0,
      interestRatePercent: 1.0,
      secondaryInterestRatePercent: 2.0,
      lateFeeAmount: 50.0,
      dueDayOfMonth: 3,
      dailyFineAmount: 5.0,
      bankName: "स्टेट बँक ऑफ इंडिया",
      syncVersion: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob (another authorized officer phone) updates group settings with his own UID
  await assertSucceeds(
    bobDb.collection("bachatGats").doc(GROUP_ID).update({
      updatedByUid: BOB_UID,
      monthlySavingAmount: 1500.0,
      syncVersion: 2,
      updatedAt: updated,
    })
  );

  // Spoofing updatedByUid as Alice from Bob's session fails
  await assertFails(
    bobDb.collection("bachatGats").doc(GROUP_ID).update({
      updatedByUid: ALICE_UID,
      monthlySavingAmount: 2000.0,
      syncVersion: 3,
      updatedAt: updated,
    })
  );

  // Reject mutating immutable createdAt or future updatedAt
  await assertFails(
    aliceDb.collection("bachatGats").doc(GROUP_ID).update({
      updatedByUid: ALICE_UID,
      createdAt: updated,
      updatedAt: updated,
    })
  );
  await assertFails(
    aliceDb.collection("bachatGats").doc(GROUP_ID).update({
      updatedByUid: ALICE_UID,
      updatedAt: future,
    })
  );

  // Officer salted password hash sync across devices (partial update succeeds; malformed hash fails)
  const validHash = "aIOikM5u+SMcgn+Adxk+3A==:9+XjmeCm4bZ/9YQ9HXk6TnduI6JzvTha0pt5/mxrq7Y=";
  await assertSucceeds(
    aliceDb.collection("bachatGats").doc(GROUP_ID).update({
      updatedByUid: ALICE_UID,
      presidentPasswordHash: validHash,
      syncVersion: 3,
      updatedAt: updated,
    })
  );
  const bobSnap = await assertSucceeds(
    bobDb.collection("bachatGats").doc(GROUP_ID).get()
  );
  if (bobSnap.data().presidentPasswordHash !== validHash) {
    throw new Error("Expected Bob on second device to read synced presidentPasswordHash");
  }

  await assertFails(
    aliceDb.collection("bachatGats").doc(GROUP_ID).update({
      updatedByUid: ALICE_UID,
      secretaryPasswordHash: "plaintext_no_salt",
      syncVersion: 4,
      updatedAt: updated,
    })
  );
});

test("Kotlin-mirrored shared CRUD for members, transactions, loanAccounts, loanRequests, and notices", async () => {
  const aliceDb = dbFor(ALICE_UID);
  const bobDb = dbFor(BOB_UID);
  const nowMillis = Date.now();
  const created = new Date(nowMillis - 10000);
  const updated = new Date(nowMillis - 1000);
  const groupDoc = aliceDb.collection("bachatGats").doc(GROUP_ID);
  const bobGroupDoc = bobDb.collection("bachatGats").doc(GROUP_ID);

  await assertSucceeds(
    groupDoc.collection("members").doc("m1").set({
      updatedByUid: ALICE_UID,
      groupId: GROUP_ID,
      name: "श्री. महेश साळुंके",
      phone: "9876543210",
      email: "mahesh@example.com",
      role: "PRESIDENT",
      joinedAtMillis: nowMillis,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(bobGroupDoc.collection("members").limit(200).get());

  // Reject mismatched groupId inside payload
  await assertFails(
    groupDoc.collection("members").doc("m_bad_group").set({
      updatedByUid: ALICE_UID,
      groupId: "other_group",
      name: "Valid Name",
      phone: "",
      role: "MEMBER",
      joinedAtMillis: nowMillis,
      createdAt: created,
      updatedAt: created,
    })
  );

  // LoanAccount create & partial update
  await assertSucceeds(
    groupDoc.collection("loanAccounts").doc("l1").set({
      updatedByUid: ALICE_UID,
      groupId: GROUP_ID,
      memberId: "m1",
      principalAmount: 30000.0,
      remainingPrincipal: 30000.0,
      interestRatePercent: 2.0,
      disbursedAtMillis: nowMillis,
      status: "ACTIVE",
      note: "अतिरिक्त कर्ज",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    groupDoc.collection("loanAccounts").doc("l1").update({
      updatedByUid: ALICE_UID,
      remainingPrincipal: 25000.0,
      updatedAt: updated,
    })
  );

  // Transaction create & bounded query
  await assertSucceeds(
    groupDoc.collection("transactions").doc("t1").set({
      updatedByUid: ALICE_UID,
      groupId: GROUP_ID,
      memberId: "m1",
      type: "MONTHLY_SAVING",
      amount: 1000.0,
      dateMillis: nowMillis,
      note: "मासिक बचत जमा",
      billingYearMonth: "2026-11",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    bobGroupDoc
      .collection("transactions")
      .orderBy("dateMillis", "desc")
      .limit(500)
      .get()
  );

  // LoanRequest create & approval update
  await assertSucceeds(
    bobGroupDoc.collection("loanRequests").doc("r1").set({
      updatedByUid: BOB_UID,
      groupId: GROUP_ID,
      memberId: "m1",
      requestedAmount: 15000.0,
      interestRatePercent: 1.0,
      requestedAtMillis: nowMillis,
      status: "PENDING",
      note: "शेती कामासाठी",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    groupDoc.collection("loanRequests").doc("r1").update({
      updatedByUid: ALICE_UID,
      status: "APPROVED",
      updatedAt: updated,
    })
  );

  // GroupNotice create, read on second device, and delete
  await assertSucceeds(
    groupDoc.collection("notices").doc("n1").set({
      updatedByUid: ALICE_UID,
      groupId: GROUP_ID,
      title: "मासिक बैठक सूचना",
      content: "दरमहा 3 तारखेपर्यंत बचत जमा करावी.",
      createdAtMillis: nowMillis,
      createdByRole: "अध्यक्ष",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(bobGroupDoc.collection("notices").limit(100).get());
  await assertSucceeds(groupDoc.collection("notices").doc("n1").delete());
  await assertSucceeds(groupDoc.collection("members").doc("m1").delete());
});
