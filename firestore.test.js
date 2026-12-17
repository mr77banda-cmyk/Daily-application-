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
const ADMIN_UID = "admin_mr77banda";
const ADMIN_EMAIL = "mr77banda@gmail.com";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function validUserPayload(uid, extra = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    publicId: "YM" + uid.slice(0, 6),
    username: "user_" + uid.slice(0, 5),
    displayName: "User " + uid,
    bio: "Ready to achieve",
    photoUrl: "",
    coverUrl: "",
    role: "USER",
    banned: false,
    availablePoints: 0,
    reservedPoints: 0,
    totalEarnedPoints: 0,
    level: 1,
    streakDays: 0,
    completedTasksCount: 0,
    online: true,
    privacyShowOnline: true,
    privacyShowLastSeen: true,
    privacyShareSchedule: true,
    privacyShowAchievements: true,
    privacyAllowFriendRequests: true,
    badges: [],
    createdAt: now,
    updatedAt: now,
    ...extra,
  };
}

test("Unauthenticated user: denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("tasks").where("active", "==", true).get());
  await assertFails(unauth.collection("broadcastNotifications").where("active", "==", true).get());
});

test("User account creation, PII isolation, and role-escalation protection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();

  // Valid creation
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));

  // Reject self-assigned ADMIN role or fake points on creation
  await assertFails(aliceDb.collection("users").doc("evil_uid").set(validUserPayload("evil_uid", { role: "ADMIN" })));
  await assertFails(aliceDb.collection("users").doc("evil_uid2").set(validUserPayload("evil_uid2", { availablePoints: 9999 })));

  // Reject user escalating their own role or arbitrarily adding 5000 points
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ role: "ADMIN", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ availablePoints: 5000, updatedAt: new Date(Date.now() - 1000) }));

  // Bounded task point credit succeeds (+50 <= 250)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({
    availablePoints: 50,
    totalEarnedPoints: 50,
    completedTasksCount: 1,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // PII isolation check: Bob cannot read Alice's private info
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("info").set({
    userId: ALICE_UID,
    email: "alice@example.com",
    defaultWalletPhone: "01012345678",
    updatedAt: new Date(Date.now() - 1000),
  }));
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("private").doc("info").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("Email spoofing & Admin RBAC checks", async () => {
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();

  const settingsPayload = {
    appName: "YOMI",
    supportPhone: "01129962482",
    pointsPer20Egp: 300,
    minWithdrawalPoints: 300,
    tasksEnabled: true,
    challengesEnabled: true,
    adsEnabled: true,
    rewardAdPoints: 15,
    defaultLanguage: "ar",
    updatedAt: new Date(Date.now() - 1000),
  };

  // Spoofed unverified email MUST fail
  await assertFails(spoofedAdminDb.collection("appSettings").doc("global").set(settingsPayload));
  // Verified admin succeeds
  await assertSucceeds(realAdminDb.collection("appSettings").doc("global").set(settingsPayload));

  // Broadcast notification: regular user fails, verified admin succeeds
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const broadcastPayload = {
    title: "تحديث يومي",
    body: "تم إطلاق تحدي الأسبوع الجديد",
    priority: "HIGH",
    sentByEmail: ADMIN_EMAIL,
    active: true,
    createdAt: new Date(Date.now() - 1000),
  };
  await assertFails(aliceDb.collection("broadcastNotifications").doc("bc_1").set(broadcastPayload));
  await assertSucceeds(realAdminDb.collection("broadcastNotifications").doc("bc_1").set(broadcastPayload));
  await assertSucceeds(aliceDb.collection("broadcastNotifications").where("active", "==", true).get());
});

test("Withdrawals reservation & terminal state locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).update({ availablePoints: 600, totalEarnedPoints: 600 });
  });

  // Zero-sum reservation succeeds (600 -> 300 available, 0 -> 300 reserved)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({
    availablePoints: 300,
    reservedPoints: 300,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Create withdrawal
  await assertSucceeds(aliceDb.collection("withdrawals").doc("wd_1").set({
    userId: ALICE_UID,
    userName: "Alice",
    pointsRequested: 300,
    amountEgp: 20,
    method: "VODAFONE_CASH",
    walletPhone: "01012345678",
    referenceCode: "YOMI-WD-1001",
    status: "Pending",
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  }));

  // User cannot approve their own withdrawal
  await assertFails(aliceDb.collection("withdrawals").doc("wd_1").update({
    status: "Paid",
    updatedAt: new Date(Date.now() - 500),
  }));

  // Admin marks Paid
  await assertSucceeds(realAdminDb.collection("withdrawals").doc("wd_1").update({
    status: "Paid",
    transferRef: "VF-998877",
    reviewedBy: ADMIN_EMAIL,
    updatedAt: new Date(Date.now() - 500),
  }));

  // Terminal state lock: Paid cannot be reverted
  await assertFails(realAdminDb.collection("withdrawals").doc("wd_1").update({
    status: "Pending",
    updatedAt: new Date(Date.now() - 200),
  }));
});

test("Schedules sharing, Chat membership, and PublicProfiles queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Public profiles query alignment
  await assertSucceeds(aliceDb.collection("publicProfiles").doc(ALICE_UID).set({
    userId: ALICE_UID,
    publicId: "YMALICE",
    username: "alice",
    displayName: "Alice",
    availablePoints: 0,
    totalEarnedPoints: 0,
    level: 1,
    completedTasksCount: 0,
    searchable: true,
    createdAt: now,
    updatedAt: now,
  }));
  await assertSucceeds(bobDb.collection("publicProfiles").where("searchable", "==", true).get());
  await assertFails(bobDb.collection("publicProfiles").get());

  // Schedule privacy
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("dailySchedules").doc("s1").set({
    userId: ALICE_UID,
    title: "Private Appt",
    dateKey: "2026-12-17",
    timeText: "09:00",
    priority: "HIGH",
    completed: false,
    sharedWithFriends: false,
    createdAt: now,
    updatedAt: now,
  }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("dailySchedules").doc("s1").get());

  // Chat membership isolation
  await assertSucceeds(aliceDb.collection("chats").doc("c1").set({
    memberUids: [ALICE_UID, BOB_UID],
    title: "Alice & Bob",
    groupChat: false,
    lastMessage: "Salam",
    createdAt: now,
    updatedAt: now,
  }));
  await assertSucceeds(bobDb.collection("chats").doc("c1").collection("messages").doc("m1").set({
    chatId: "c1",
    senderId: BOB_UID,
    senderName: "Bob",
    memberUids: [ALICE_UID, BOB_UID],
    text: "Wa alaykum salam",
    messageType: "TEXT",
    createdAt: now,
  }));
  const outsiderDb = testEnv.authenticatedContext("outsider_999").firestore();
  await assertFails(outsiderDb.collection("chats").doc("c1").collection("messages").doc("m1").get());
});
