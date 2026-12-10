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

test("Unauthenticated user cannot read or write any Bachat Gat collection", async () => {
  const unauthDb = dbFor(null);
  const ts = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("groups").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("groups")
      .doc(GROUP_ID)
      .set({
        userId: ALICE_UID,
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

test("Strict cross-user isolation and blocking user directory enumeration", async () => {
  const aliceDb = dbFor(ALICE_UID);
  const bobDb = dbFor(BOB_UID);
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "अध्यक्ष खाते",
      email: "alice@example.com",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Listing /users is always denied
  await assertFails(aliceDb.collection("users").get());
  // Bob cannot read Alice's profile or subcollections
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("members").get()
  );
  // Bob cannot write into Alice's namespace
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("members")
      .doc("m_hack")
      .set({
        userId: ALICE_UID,
        groupId: GROUP_ID,
        name: "Unauthorized",
        phone: "",
        role: "MEMBER",
        joinedAtMillis: Date.now(),
        createdAt: ts,
        updatedAt: ts,
      })
  );
});

test("SavingGroup create, partial update preserving createdAt, and validation rejections", async () => {
  const aliceDb = dbFor(ALICE_UID);
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);
  const future = new Date(Date.now() + 60000);

  const groupRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("groups")
    .doc(GROUP_ID);

  await assertSucceeds(
    groupRef.set({
      userId: ALICE_UID,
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

  // Partial update mirroring Kotlin groupUpdateMap / bumpSyncVersion
  await assertSucceeds(
    groupRef.update({
      monthlySavingAmount: 1500.0,
      syncVersion: 2,
      updatedAt: updated,
    })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    groupRef.update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject future updatedAt timestamp
  await assertFails(
    groupRef.update({
      updatedAt: future,
    })
  );

  // Reject extra undeclared field (e.g., "id")
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("groups")
      .doc("extra_id_group")
      .set({
        id: "extra_id_group",
        userId: ALICE_UID,
        name: "Invalid",
        monthlySavingAmount: 1000,
        interestRatePercent: 1,
        secondaryInterestRatePercent: 2,
        lateFeeAmount: 50,
        dueDayOfMonth: 3,
        dailyFineAmount: 5,
        bankName: "",
        syncVersion: 1,
        createdAt: created,
        updatedAt: created,
      })
  );
});

test("Kotlin-mirrored CRUD for members, transactions, loanAccounts, loanRequests, and notices", async () => {
  const aliceDb = dbFor(ALICE_UID);
  const nowMillis = Date.now();
  const created = new Date(nowMillis - 10000);
  const updated = new Date(nowMillis - 1000);
  const userDoc = aliceDb.collection("users").doc(ALICE_UID);

  // Member create with email, list, oversized-name rejection
  await assertSucceeds(
    userDoc.collection("members").doc("m1").set({
      userId: ALICE_UID,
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
  await assertSucceeds(userDoc.collection("members").limit(200).get());
  await assertFails(
    userDoc.collection("members").doc("m_bad_email").set({
      userId: ALICE_UID,
      groupId: GROUP_ID,
      name: "Valid Name",
      phone: "",
      email: "a".repeat(200),
      role: "MEMBER",
      joinedAtMillis: nowMillis,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    userDoc.collection("members").doc("m_bad").set({
      userId: ALICE_UID,
      groupId: GROUP_ID,
      name: "A".repeat(120),
      phone: "",
      role: "MEMBER",
      joinedAtMillis: nowMillis,
      createdAt: created,
      updatedAt: created,
    })
  );

  // LoanAccount create & partial repayment update
  await assertSucceeds(
    userDoc.collection("loanAccounts").doc("l1").set({
      userId: ALICE_UID,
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
    userDoc.collection("loanAccounts").doc("l1").update({
      remainingPrincipal: 25000.0,
      updatedAt: updated,
    })
  );

  // Transaction with optional fields present AND omitted
  await assertSucceeds(
    userDoc.collection("transactions").doc("t1").set({
      userId: ALICE_UID,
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
    userDoc.collection("transactions").doc("t2").set({
      userId: ALICE_UID,
      groupId: GROUP_ID,
      type: "BANK_DEPOSIT",
      amount: 5000.0,
      dateMillis: nowMillis,
      note: "बँक भरणा",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    userDoc.collection("transactions").doc("t3").set({
      userId: ALICE_UID,
      groupId: GROUP_ID,
      type: "EXTERNAL_BORROWING",
      amount: 25000.0,
      dateMillis: nowMillis,
      note: "इतर बचत गट | नवजीवन गट | व्याजदर: 1%",
      billingYearMonth: "2026-11",
      createdAt: created,
      updatedAt: created,
    })
  );
  for (const [idx, newType] of [
    "EXTRA_SAVING",
    "SAVING_REFUND",
    "BANK_LOAN_REPAYMENT",
    "BANK_INTEREST_RECEIVED",
    "BANK_INTEREST_PAID",
  ].entries()) {
    await assertSucceeds(
      userDoc.collection("transactions").doc(`t_new_${idx}`).set({
        userId: ALICE_UID,
        groupId: GROUP_ID,
        type: newType,
        amount: 500.0,
        dateMillis: nowMillis,
        note: `test_${newType}`,
        billingYearMonth: "2026-11",
        createdAt: created,
        updatedAt: created,
      })
    );
  }
  // Bounded query mirroring FirestoreCloudSyncRepository
  await assertSucceeds(
    userDoc
      .collection("transactions")
      .orderBy("dateMillis", "desc")
      .limit(500)
      .get()
  );
  // Reject zero/negative transaction amount
  await assertFails(
    userDoc.collection("transactions").doc("t_bad").set({
      userId: ALICE_UID,
      groupId: GROUP_ID,
      type: "MONTHLY_SAVING",
      amount: 0,
      dateMillis: nowMillis,
      note: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // LoanRequest create & approval update
  await assertSucceeds(
    userDoc.collection("loanRequests").doc("r1").set({
      userId: ALICE_UID,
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
    userDoc.collection("loanRequests").doc("r1").update({
      status: "APPROVED",
      updatedAt: updated,
    })
  );

  // GroupNotice create, list & delete
  await assertSucceeds(
    userDoc.collection("notices").doc("n1").set({
      userId: ALICE_UID,
      groupId: GROUP_ID,
      title: "मासिक बैठक सूचना",
      content: "दरमहा ३ तारखेपर्यंत बचत जमा करावी.",
      createdAtMillis: nowMillis,
      createdByRole: "अध्यक्ष",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(userDoc.collection("notices").limit(100).get());
  await assertSucceeds(userDoc.collection("notices").doc("n1").delete());
  await assertSucceeds(userDoc.collection("transactions").doc("t1").delete());
});
