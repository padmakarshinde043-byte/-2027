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
const GROUP_ID = "BG10296C";
const SECOND_GROUP_ID = "BG20411A";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const SUPER_ADMIN_UID = "super_admin_uid";
const SUPER_ADMIN_EMAIL = "padmakarshinde043@gmail.com";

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

function dbFor(uid, tokenOptions = {}) {
  return uid
    ? testEnv.authenticatedContext(uid, tokenOptions).firestore(DATABASE_ID)
    : testEnv.unauthenticatedContext().firestore(DATABASE_ID);
}

test("Unauthenticated user cannot read or write any Bachat Gat collection", async () => {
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
        name: "स्मार्ट बचत गट",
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

test("Multi-group search/get works across authenticated devices while restricting collection list/delete to Super Admin", async () => {
  const adminDb = dbFor(SUPER_ADMIN_UID, { email: SUPER_ADMIN_EMAIL });
  const aliceDb = dbFor(ALICE_UID, { email: "alice@example.com" });
  const bobDb = dbFor(BOB_UID, { email: "bob@example.com" });
  const ts = new Date(Date.now() - 2000);

  // Super Admin registers two separate Bachat Gats with distinct codes
  await assertSucceeds(
    adminDb.collection("bachatGats").doc(GROUP_ID).set({
      updatedByUid: SUPER_ADMIN_UID,
      name: "शिवनेरी बचत गट",
      monthlySavingAmount: 1000.0,
      interestRatePercent: 1.0,
      secondaryInterestRatePercent: 2.0,
      lateFeeAmount: 50.0,
      dueDayOfMonth: 3,
      dailyFineAmount: 5.0,
      bankName: "स्टेट बँक ऑफ इंडिया",
      presidentName: "श्री. पद्माकर चंद्रकांत शिंदे",
      presidentPhone: "9876543210",
      secretaryName: "श्री. गणेश ढिसले",
      secretaryPhone: "9876500000",
      startMonth: 12,
      startYear: 2026,
      syncVersion: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("bachatGats").doc(SECOND_GROUP_ID).set({
      updatedByUid: SUPER_ADMIN_UID,
      name: "सह्याद्री बचत गट",
      monthlySavingAmount: 500.0,
      interestRatePercent: 1.0,
      secondaryInterestRatePercent: 2.0,
      lateFeeAmount: 25.0,
      dueDayOfMonth: 5,
      dailyFineAmount: 2.0,
      bankName: "",
      startMonth: 1,
      startYear: 2027,
      syncVersion: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob can search/get a specific group by its code and read its members
  await assertSucceeds(bobDb.collection("bachatGats").doc(GROUP_ID).get());
  await assertSucceeds(
    bobDb.collection("bachatGats").doc(GROUP_ID).collection("members").limit(200).get()
  );

  // Regular users CANNOT list all bachatGats or delete a bachatGat
  await assertFails(bobDb.collection("bachatGats").get());
  await assertFails(aliceDb.collection("bachatGats").get());
  await assertFails(aliceDb.collection("bachatGats").doc(GROUP_ID).delete());

  // Invalid short/malformed group IDs fail
  await assertFails(bobDb.collection("bachatGats").doc("ab").get());
  await assertFails(bobDb.collection("bachatGats").doc("bad group!").get());

  // Super Admin CAN list all groups and delete a group
  const listSnap = await assertSucceeds(adminDb.collection("bachatGats").limit(100).get());
  if (listSnap.size !== 2) {
    throw new Error(`Expected Super Admin to list 2 groups, got ${listSnap.size}`);
  }
  await assertSucceeds(adminDb.collection("bachatGats").doc(SECOND_GROUP_ID).delete());

  // Personal user profile + superAdminPinHash remain strictly isolated per user
  const pinHash = "aIOikM5u+SMcgn+Adxk+3A==:9+XjmeCm4bZ/9YQ9HXk6TnduI6JzvTha0pt5/mxrq7Y=";
  await assertSucceeds(
    adminDb.collection("users").doc(SUPER_ADMIN_UID).set({
      userId: SUPER_ADMIN_UID,
      displayName: "Super Admin",
      email: SUPER_ADMIN_EMAIL,
      superAdminPinHash: pinHash,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("users").doc(SUPER_ADMIN_UID).get());
  await assertFails(aliceDb.collection("users").get());
});

test("SavingGroup validation rejects spoofing updatedByUid, mutating createdAt, future timestamps, and malformed hashes", async () => {
  const aliceDb = dbFor(ALICE_UID);
  const bobDb = dbFor(BOB_UID);
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);
  const future = new Date(Date.now() + 60000);

  const groupRef = aliceDb.collection("bachatGats").doc(GROUP_ID);
  await assertSucceeds(
    groupRef.set({
      updatedByUid: ALICE_UID,
      name: "स्मार्ट बचत गट",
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

  // Bob updates group settings with his own UID
  await assertSucceeds(
    bobDb.collection("bachatGats").doc(GROUP_ID).update({
      updatedByUid: BOB_UID,
      monthlySavingAmount: 1500.0,
      syncVersion: 2,
      updatedAt: updated,
    })
  );

  // Spoofing updatedByUid fails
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

  const validHash = "aIOikM5u+SMcgn+Adxk+3A==:9+XjmeCm4bZ/9YQ9HXk6TnduI6JzvTha0pt5/mxrq7Y=";
  await assertSucceeds(
    aliceDb.collection("bachatGats").doc(GROUP_ID).update({
      updatedByUid: ALICE_UID,
      presidentPasswordHash: validHash,
      syncVersion: 3,
      updatedAt: updated,
    })
  );

  await assertFails(
    aliceDb.collection("bachatGats").doc(GROUP_ID).update({
      updatedByUid: ALICE_UID,
      secretaryPasswordHash: "plaintext_no_salt",
      syncVersion: 4,
      updatedAt: updated,
    })
  );
});

test("Kotlin-mirrored multi-group CRUD for members (with passwordHash), transactions, loanAccounts, loanRequests, and notices", async () => {
  const aliceDb = dbFor(ALICE_UID);
  const bobDb = dbFor(BOB_UID);
  const nowMillis = Date.now();
  const created = new Date(nowMillis - 10000);
  const updated = new Date(nowMillis - 1000);
  const groupDoc = aliceDb.collection("bachatGats").doc(GROUP_ID);
  const bobGroupDoc = bobDb.collection("bachatGats").doc(GROUP_ID);
  const memberHash = "aIOikM5u+SMcgn+Adxk+3A==:9+XjmeCm4bZ/9YQ9HXk6TnduI6JzvTha0pt5/mxrq7Y=";

  await assertSucceeds(
    groupDoc.collection("members").doc("m1").set({
      updatedByUid: ALICE_UID,
      groupId: GROUP_ID,
      name: "श्री. पद्माकर चंद्रकांत शिंदे",
      phone: "9876543210",
      email: "pcs@example.com",
      role: "PRESIDENT",
      joinedAtMillis: nowMillis,
      passwordHash: memberHash,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(bobGroupDoc.collection("members").limit(200).get());

  // Reject invalid member passwordHash or mismatched groupId
  await assertFails(
    groupDoc.collection("members").doc("m_bad_hash").set({
      updatedByUid: ALICE_UID,
      groupId: GROUP_ID,
      name: "Valid Name",
      phone: "",
      role: "MEMBER",
      joinedAtMillis: nowMillis,
      passwordHash: "pcs2027",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    groupDoc.collection("members").doc("m_bad_group").set({
      updatedByUid: ALICE_UID,
      groupId: "OTHER_GROUP",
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
      billingYearMonth: "2026-12",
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
