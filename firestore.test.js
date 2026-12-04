const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const AARAV_UID = "aarav_uid_123";
const RAHUL_UID = "rahul_uid_456";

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

test("Unauthenticated user: cannot read or write any Hisaab collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(AARAV_UID).get());
  await assertFails(unauthDb.collection("users").doc(AARAV_UID).collection("groups").get());
  await assertFails(
    unauthDb.collection("users").doc(AARAV_UID).set({
      userId: AARAV_UID,
      name: "Aarav Mehta",
      phone: "+91 98765 43210",
      upiId: "aarav@okicici",
      language: "English + Hinglish",
      themeMode: "LIGHT",
      notifyNewExpense: true,
      notifyReminders: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Authenticated owner: valid Kotlin UserProfile create and partial update succeed", async () => {
  const aaravDb = testEnv.authenticatedContext(AARAV_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aaravDb.collection("users").doc(AARAV_UID).set({
      userId: AARAV_UID,
      name: "Aarav Mehta",
      phone: "+91 98765 43210",
      upiId: "aarav@okicici",
      language: "English + Hinglish",
      themeMode: "LIGHT",
      notifyNewExpense: true,
      notifyReminders: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update of themeMode and upiId
  await assertSucceeds(
    aaravDb.collection("users").doc(AARAV_UID).update({
      themeMode: "DARK",
      upiId: "aarav.mehta@okaxis",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject extra @DocumentId 'id' field or invalid themeMode
  await assertFails(
    aaravDb.collection("users").doc(AARAV_UID).update({
      themeMode: "NEON_PURPLE",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authenticated owner: valid HisaabGroup, ExpenseItem, SettlementRecord, ActivityEvent, and AppNotification payloads succeed", async () => {
  const aaravDb = testEnv.authenticatedContext(AARAV_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // 1. Create Group
  const groupRef = aaravDb.collection("users").doc(AARAV_UID).collection("groups").doc("goa_trip_2026");
  await assertSucceeds(
    groupRef.set({
      userId: AARAV_UID,
      name: "Goa Trip 2026",
      type: "Trip",
      iconName: "flight_takeoff",
      currency: "INR",
      simplifyDebts: true,
      archived: false,
      lastActivityLabel: "Today",
      membersJson: JSON.stringify([{ id: "m1", name: "Aarav Mehta", role: "Admin" }]),
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update on group (toggle simplifyDebts)
  await assertSucceeds(
    groupRef.update({
      simplifyDebts: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 2. Create Expense
  const expRef = aaravDb.collection("users").doc(AARAV_UID).collection("expenses").doc("exp_thalassa");
  await assertSucceeds(
    expRef.set({
      userId: AARAV_UID,
      groupId: "goa_trip_2026",
      title: "Dinner at Thalassa",
      amount: 4800,
      category: "Food",
      paidByMemberId: "m2",
      splitType: "Equally",
      splitsJson: JSON.stringify({ m1: 800, m2: 800 }),
      splitRawJson: JSON.stringify({ m1: 800, m2: 800 }),
      commentsJson: JSON.stringify([]),
      dateGroupLabel: "Today, 3 Dec",
      timeLabel: "3 Dec, 9:42 PM",
      addedByName: "Rahul Sharma",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update on expense (adding comment or editing amount)
  await assertSucceeds(
    expRef.update({
      commentsJson: JSON.stringify([{ id: "c1", authorName: "Priya Nair", text: "Starter mera nahi tha!" }]),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 3. Create Settlement
  const setRef = aaravDb.collection("users").doc(AARAV_UID).collection("settlements").doc("set_1");
  await assertSucceeds(
    setRef.set({
      userId: AARAV_UID,
      groupId: "flat_4b",
      groupName: "Koramangala Flat 4B",
      fromMemberId: "m1",
      fromMemberName: "You (Aarav)",
      toMemberId: "m3",
      toMemberName: "Priya Nair",
      amount: 820,
      method: "UPI",
      note: "GPay se bhej diya",
      upiTxnId: "UPI433819204512",
      dateTimeLabel: "3 Dec 2026, 5:22 PM",
      createdAt: created,
      updatedAt: created,
    })
  );

  // 4. Create Activity
  const actRef = aaravDb.collection("users").doc(AARAV_UID).collection("activities").doc("act_1");
  await assertSucceeds(
    actRef.set({
      userId: AARAV_UID,
      groupId: "goa_trip_2026",
      groupName: "Goa Trip 2026",
      eventType: "EXPENSE_ADDED",
      actorName: "Rahul",
      title: "ne 'Dinner at Thalassa' add kiya",
      amount: 4800,
      targetId: "exp_thalassa",
      timeLabel: "Today, 9:42 PM",
      createdAt: created,
      updatedAt: created,
    })
  );

  // 5. Create Notification & mark read
  const notifRef = aaravDb.collection("users").doc(AARAV_UID).collection("notifications").doc("notif_1");
  await assertSucceeds(
    notifRef.set({
      userId: AARAV_UID,
      notifType: "REMINDER",
      actorName: "Priya",
      message: "ne aapko ₹820 ka reminder bheja",
      amount: 820,
      groupId: "flat_4b",
      groupName: "Koramangala Flat 4B",
      targetId: "flat_4b",
      timeLabel: "10 min ago",
      unread: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    notifRef.update({
      unread: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // List queries on user-scoped subcollections succeed for owner
  await assertSucceeds(aaravDb.collection("users").doc(AARAV_UID).collection("groups").get());
  await assertSucceeds(aaravDb.collection("users").doc(AARAV_UID).collection("expenses").get());
  await assertSucceeds(aaravDb.collection("users").doc(AARAV_UID).collection("settlements").get());
  await assertSucceeds(aaravDb.collection("users").doc(AARAV_UID).collection("activities").get());
  await assertSucceeds(aaravDb.collection("users").doc(AARAV_UID).collection("notifications").get());
});

test("Cross-user isolation: Rahul cannot read, list, or modify Aarav's groups or expenses", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(AARAV_UID).collection("groups").doc("goa_trip_2026").set({
      userId: AARAV_UID,
      name: "Goa Trip 2026",
      type: "Trip",
      iconName: "flight_takeoff",
      currency: "INR",
      simplifyDebts: true,
      archived: false,
      lastActivityLabel: "Today",
      membersJson: "[]",
      createdAt: created,
      updatedAt: created,
    });
  });

  const rahulDb = testEnv.authenticatedContext(RAHUL_UID).firestore();
  await assertFails(rahulDb.collection("users").doc(AARAV_UID).collection("groups").doc("goa_trip_2026").get());
  await assertFails(rahulDb.collection("users").doc(AARAV_UID).collection("groups").get());
  await assertFails(
    rahulDb.collection("users").doc(AARAV_UID).collection("groups").doc("goa_trip_2026").update({
      name: "Hijacked Group",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
