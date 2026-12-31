const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_001";
const ADMIN_EMAIL = "budekbraja23@gmail.com";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function currentIstDay() {
  return Math.floor((Date.now() + 19800000) / 86400000);
}

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

let testEnv;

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

async function seedUser(uid, email, name, code, coins = 0, extra = {}) {
  const now = pastDate(5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("referral_codes").doc(code).set({
      ownerUid: uid,
      createdAt: now,
    });
    await db.collection("users").doc(uid).set({
      uid,
      displayName: name,
      email,
      upiId: "",
      coinsBalance: coins,
      totalEarnedCoins: coins,
      totalWithdrawnCoins: 0,
      streakCount: 0,
      lastDailyBonusDay: 0,
      lastActionType: "init",
      lastActionRef: "init",
      referralCode: code,
      referredByCode: "",
      referralApplied: false,
      referralCount: 0,
      createdAt: now,
      updatedAt: now,
      ...extra,
    });
  });
}

async function seedTasks() {
  const now = pastDate(5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("tasks").doc("task_video_1").set({
      title: "RozKamao Intro Dekhein",
      description: "Chhota intro video poora dekhein aur coins paayein.",
      category: "video",
      rewardCoins: 15,
      active: true,
      requiredSeconds: 15,
      videoTipHeadline: "Safe Rewards Guide",
      videoTipPoints: "10 coins = Rs 1\nRoz ek baar claim karein",
      createdByEmail: ADMIN_EMAIL,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("tasks").doc("task_quiz_1").set({
      title: "Aaj Ka GK Quiz",
      description: "Sahi jawab chunein aur reward paayein.",
      category: "quiz",
      rewardCoins: 20,
      active: true,
      quizQuestion: "Bharat ki rajdhani kya hai?",
      quizOptions: ["Mumbai", "New Delhi", "Jaipur", "Kolkata"],
      createdByEmail: ADMIN_EMAIL,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("task_answers").doc("task_quiz_1").set({
      correctOptionIndex: 1,
      updatedAt: now,
    });
    await db.collection("tasks").doc("task_feedback_1").set({
      title: "App Feedback Dein",
      description: "Apna honest feedback likhein (kam se kam 10 akshar).",
      category: "feedback",
      rewardCoins: 10,
      active: true,
      createdByEmail: ADMIN_EMAIL,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("tasks").doc("task_inactive").set({
      title: "Archived Task",
      description: "Yeh task ab band hai.",
      category: "feedback",
      rewardCoins: 10,
      active: false,
      createdByEmail: ADMIN_EMAIL,
      createdAt: now,
      updatedAt: now,
    });
  });
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("tasks").where("active", "==", true).get());
  await assertFails(unauth.collection("withdrawals").get());
  await assertFails(unauth.collection("referral_codes").doc("ALICE1").get());
});

test("New user atomic signup succeeds with zero balance and rejects non-zero balance", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const now = pastDate();

  // Valid signup batch
  const okBatch = aliceDb.batch();
  okBatch.set(aliceDb.collection("referral_codes").doc("RKALICE1"), {
    ownerUid: ALICE_UID,
    createdAt: now,
  });
  okBatch.set(aliceDb.collection("users").doc(ALICE_UID), {
    uid: ALICE_UID,
    displayName: "Alice",
    email: "alice@example.com",
    upiId: "",
    coinsBalance: 0,
    totalEarnedCoins: 0,
    totalWithdrawnCoins: 0,
    streakCount: 0,
    lastDailyBonusDay: 0,
    lastActionType: "init",
    lastActionRef: "init",
    referralCode: "RKALICE1",
    referredByCode: "",
    referralApplied: false,
    referralCount: 0,
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(okBatch.commit());

  // Malicious signup with forged coins must fail
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const badBatch = bobDb.batch();
  badBatch.set(bobDb.collection("referral_codes").doc("RKBOB123"), {
    ownerUid: BOB_UID,
    createdAt: now,
  });
  badBatch.set(bobDb.collection("users").doc(BOB_UID), {
    uid: BOB_UID,
    displayName: "Bob",
    email: "bob@example.com",
    upiId: "",
    coinsBalance: 500,
    totalEarnedCoins: 500,
    totalWithdrawnCoins: 0,
    streakCount: 0,
    lastDailyBonusDay: 0,
    lastActionType: "init",
    lastActionRef: "init",
    referralCode: "RKBOB123",
    referredByCode: "",
    referralApplied: false,
    referralCount: 0,
    createdAt: now,
    updatedAt: now,
  });
  await assertFails(badBatch.commit());
});

test("User cannot directly edit coinsBalance or read another user profile", async () => {
  await seedUser(ALICE_UID, "alice@example.com", "Alice", "RKALICE1", 50);
  await seedUser(BOB_UID, "bob@example.com", "Bob", "RKBOB123", 10);

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  // Direct balance tamper blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coinsBalance: 9999,
      totalEarnedCoins: 9999,
      lastActionType: "profile_update",
      lastActionRef: "hack",
      updatedAt: pastDate(),
    })
  );

  // Cross-user read & list blocked
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").get());

  // Safe profile update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Sharma",
      upiId: "alice@okaxis",
      lastActionType: "profile_update",
      lastActionRef: "profile",
      updatedAt: pastDate(),
    })
  );
});

test("Daily bonus: allowed once per IST day (+10 exact), blocks double claim and wrong amount", async () => {
  await seedUser(ALICE_UID, "alice@example.com", "Alice", "RKALICE1", 0);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const dayKey = currentIstDay();
  const dayKeyStr = String(dayKey);
  const now = pastDate();

  // Tampered +100 bonus fails
  const badBonus = aliceDb.batch();
  badBonus.set(aliceDb.collection("users").doc(ALICE_UID).collection("daily_claims").doc(dayKeyStr), {
    userId: ALICE_UID,
    dayKey,
    rewardCoins: 10,
    createdAt: now,
  });
  badBonus.set(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc(`bonus_${dayKeyStr}`), {
    userId: ALICE_UID,
    type: "daily_bonus",
    amount: 10,
    title: "Daily Bonus",
    referenceId: dayKeyStr,
    createdAt: now,
  });
  badBonus.update(aliceDb.collection("users").doc(ALICE_UID), {
    coinsBalance: 100,
    totalEarnedCoins: 100,
    streakCount: 1,
    lastDailyBonusDay: dayKey,
    lastActionType: "daily_bonus",
    lastActionRef: dayKeyStr,
    updatedAt: now,
  });
  await assertFails(badBonus.commit());

  // Valid +10 bonus succeeds
  const okBonus = aliceDb.batch();
  okBonus.set(aliceDb.collection("users").doc(ALICE_UID).collection("daily_claims").doc(dayKeyStr), {
    userId: ALICE_UID,
    dayKey,
    rewardCoins: 10,
    createdAt: now,
  });
  okBonus.set(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc(`bonus_${dayKeyStr}`), {
    userId: ALICE_UID,
    type: "daily_bonus",
    amount: 10,
    title: "Daily Bonus",
    referenceId: dayKeyStr,
    createdAt: now,
  });
  okBonus.update(aliceDb.collection("users").doc(ALICE_UID), {
    coinsBalance: 10,
    totalEarnedCoins: 10,
    streakCount: 1,
    lastDailyBonusDay: dayKey,
    lastActionType: "daily_bonus",
    lastActionRef: dayKeyStr,
    updatedAt: now,
  });
  await assertSucceeds(okBonus.commit());

  // Double claim on same IST day fails
  const dupBonus = aliceDb.batch();
  dupBonus.set(aliceDb.collection("users").doc(ALICE_UID).collection("daily_claims").doc(dayKeyStr), {
    userId: ALICE_UID,
    dayKey,
    rewardCoins: 10,
    createdAt: pastDate(500),
  });
  dupBonus.update(aliceDb.collection("users").doc(ALICE_UID), {
    coinsBalance: 20,
    totalEarnedCoins: 20,
    streakCount: 2,
    lastDailyBonusDay: dayKey,
    lastActionType: "daily_bonus",
    lastActionRef: dayKeyStr,
    updatedAt: pastDate(500),
  });
  await assertFails(dupBonus.commit());
});

test("Tasks: video timer, quiz server answer key, feedback length, no double claim, no answer snooping", async () => {
  await seedUser(ALICE_UID, "alice@example.com", "Alice", "RKALICE1", 0);
  await seedTasks();

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const dayKey = currentIstDay();
  const now = pastDate();

  // Normal user can query active tasks only; cannot read task_answers
  await assertSucceeds(aliceDb.collection("tasks").where("active", "==", true).get());
  await assertFails(aliceDb.collection("tasks").get());
  await assertFails(aliceDb.collection("task_answers").doc("task_quiz_1").get());

  // Video watched only 5s (< 15s) fails
  const vidCompId = `task_video_1_${dayKey}`;
  const shortVid = aliceDb.batch();
  shortVid.set(aliceDb.collection("users").doc(ALICE_UID).collection("task_completions").doc(vidCompId), {
    userId: ALICE_UID,
    taskId: "task_video_1",
    dayKey,
    category: "video",
    rewardCoins: 15,
    watchedSeconds: 5,
    createdAt: now,
  });
  shortVid.set(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc(`task_${vidCompId}`), {
    userId: ALICE_UID,
    type: "task_reward",
    amount: 15,
    title: "Video Task",
    referenceId: vidCompId,
    createdAt: now,
  });
  shortVid.update(aliceDb.collection("users").doc(ALICE_UID), {
    coinsBalance: 15,
    totalEarnedCoins: 15,
    lastActionType: "task_reward",
    lastActionRef: vidCompId,
    updatedAt: now,
  });
  await assertFails(shortVid.commit());

  // Valid video completion succeeds
  const okVid = aliceDb.batch();
  okVid.set(aliceDb.collection("users").doc(ALICE_UID).collection("task_completions").doc(vidCompId), {
    userId: ALICE_UID,
    taskId: "task_video_1",
    dayKey,
    category: "video",
    rewardCoins: 15,
    watchedSeconds: 15,
    createdAt: now,
  });
  okVid.set(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc(`task_${vidCompId}`), {
    userId: ALICE_UID,
    type: "task_reward",
    amount: 15,
    title: "Video Task",
    referenceId: vidCompId,
    createdAt: now,
  });
  okVid.update(aliceDb.collection("users").doc(ALICE_UID), {
    coinsBalance: 15,
    totalEarnedCoins: 15,
    lastActionType: "task_reward",
    lastActionRef: vidCompId,
    updatedAt: now,
  });
  await assertSucceeds(okVid.commit());

  // Duplicate video claim fails (fresh batch)
  const dupVid = aliceDb.batch();
  dupVid.set(aliceDb.collection("users").doc(ALICE_UID).collection("task_completions").doc(vidCompId), {
    userId: ALICE_UID,
    taskId: "task_video_1",
    dayKey,
    category: "video",
    rewardCoins: 15,
    watchedSeconds: 15,
    createdAt: pastDate(400),
  });
  dupVid.set(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc(`task_${vidCompId}`), {
    userId: ALICE_UID,
    type: "task_reward",
    amount: 15,
    title: "Video Task",
    referenceId: vidCompId,
    createdAt: pastDate(400),
  });
  dupVid.update(aliceDb.collection("users").doc(ALICE_UID), {
    coinsBalance: 30,
    totalEarnedCoins: 30,
    lastActionType: "task_reward",
    lastActionRef: vidCompId,
    updatedAt: pastDate(400),
  });
  await assertFails(dupVid.commit());

  // Wrong quiz answer fails
  const quizCompId = `task_quiz_1_${dayKey}`;
  const wrongQuiz = aliceDb.batch();
  wrongQuiz.set(aliceDb.collection("users").doc(ALICE_UID).collection("task_completions").doc(quizCompId), {
    userId: ALICE_UID,
    taskId: "task_quiz_1",
    dayKey,
    category: "quiz",
    rewardCoins: 20,
    answerIndex: 0,
    createdAt: now,
  });
  wrongQuiz.set(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc(`task_${quizCompId}`), {
    userId: ALICE_UID,
    type: "task_reward",
    amount: 20,
    title: "Quiz Task",
    referenceId: quizCompId,
    createdAt: now,
  });
  wrongQuiz.update(aliceDb.collection("users").doc(ALICE_UID), {
    coinsBalance: 35,
    totalEarnedCoins: 35,
    lastActionType: "task_reward",
    lastActionRef: quizCompId,
    updatedAt: now,
  });
  await assertFails(wrongQuiz.commit());

  // Right quiz answer succeeds
  const rightQuiz = aliceDb.batch();
  rightQuiz.set(aliceDb.collection("users").doc(ALICE_UID).collection("task_completions").doc(quizCompId), {
    userId: ALICE_UID,
    taskId: "task_quiz_1",
    dayKey,
    category: "quiz",
    rewardCoins: 20,
    answerIndex: 1,
    createdAt: now,
  });
  rightQuiz.set(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc(`task_${quizCompId}`), {
    userId: ALICE_UID,
    type: "task_reward",
    amount: 20,
    title: "Quiz Task",
    referenceId: quizCompId,
    createdAt: now,
  });
  rightQuiz.update(aliceDb.collection("users").doc(ALICE_UID), {
    coinsBalance: 35,
    totalEarnedCoins: 35,
    lastActionType: "task_reward",
    lastActionRef: quizCompId,
    updatedAt: now,
  });
  await assertSucceeds(rightQuiz.commit());

  // Short feedback fails, valid feedback succeeds
  const fbCompId = `task_feedback_1_${dayKey}`;
  const shortFb = aliceDb.batch();
  shortFb.set(aliceDb.collection("users").doc(ALICE_UID).collection("task_completions").doc(fbCompId), {
    userId: ALICE_UID,
    taskId: "task_feedback_1",
    dayKey,
    category: "feedback",
    rewardCoins: 10,
    feedbackText: "good",
    createdAt: now,
  });
  shortFb.set(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc(`task_${fbCompId}`), {
    userId: ALICE_UID,
    type: "task_reward",
    amount: 10,
    title: "Feedback Task",
    referenceId: fbCompId,
    createdAt: now,
  });
  shortFb.update(aliceDb.collection("users").doc(ALICE_UID), {
    coinsBalance: 45,
    totalEarnedCoins: 45,
    lastActionType: "task_reward",
    lastActionRef: fbCompId,
    updatedAt: now,
  });
  await assertFails(shortFb.commit());

  const okFb = aliceDb.batch();
  okFb.set(aliceDb.collection("users").doc(ALICE_UID).collection("task_completions").doc(fbCompId), {
    userId: ALICE_UID,
    taskId: "task_feedback_1",
    dayKey,
    category: "feedback",
    rewardCoins: 10,
    feedbackText: "Bahut badhiya app hai, UI clean hai!",
    createdAt: now,
  });
  okFb.set(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc(`task_${fbCompId}`), {
    userId: ALICE_UID,
    type: "task_reward",
    amount: 10,
    title: "Feedback Task",
    referenceId: fbCompId,
    createdAt: now,
  });
  okFb.update(aliceDb.collection("users").doc(ALICE_UID), {
    coinsBalance: 45,
    totalEarnedCoins: 45,
    lastActionType: "task_reward",
    lastActionRef: fbCompId,
    updatedAt: now,
  });
  await assertSucceeds(okFb.commit());
});

test("Refer & Earn: blocks self-referral and double redemption, credits both users atomically", async () => {
  await seedUser(ALICE_UID, "alice@example.com", "Alice", "RKALICE1", 0);
  await seedUser(BOB_UID, "bob@example.com", "Bob", "RKBOB123", 0);

  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const now = pastDate();

  // Self-referral blocked
  const selfBatch = bobDb.batch();
  selfBatch.set(bobDb.collection("referrals").doc(BOB_UID), {
    refereeUid: BOB_UID,
    referrerUid: BOB_UID,
    code: "RKBOB123",
    refereeBonus: 20,
    referrerBonus: 25,
    createdAt: now,
  });
  selfBatch.update(bobDb.collection("users").doc(BOB_UID), {
    coinsBalance: 20,
    totalEarnedCoins: 20,
    referredByCode: "RKBOB123",
    referralApplied: true,
    lastActionType: "referral_bonus",
    lastActionRef: BOB_UID,
    updatedAt: now,
  });
  await assertFails(selfBatch.commit());

  // Valid referral Bob -> Alice succeeds (Bob +20, Alice +25)
  const okRef = bobDb.batch();
  okRef.set(bobDb.collection("referrals").doc(BOB_UID), {
    refereeUid: BOB_UID,
    referrerUid: ALICE_UID,
    code: "RKALICE1",
    refereeBonus: 20,
    referrerBonus: 25,
    createdAt: now,
  });
  okRef.set(bobDb.collection("users").doc(BOB_UID).collection("transactions").doc(`ref_join_${BOB_UID}`), {
    userId: BOB_UID,
    type: "referral_bonus",
    amount: 20,
    title: "Referral Welcome Bonus",
    referenceId: BOB_UID,
    createdAt: now,
  });
  okRef.set(bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc(`ref_earn_${BOB_UID}`), {
    userId: ALICE_UID,
    type: "referrer_credit",
    amount: 25,
    title: "Dost Referral Bonus",
    referenceId: BOB_UID,
    createdAt: now,
  });
  okRef.update(bobDb.collection("users").doc(BOB_UID), {
    coinsBalance: 20,
    totalEarnedCoins: 20,
    referredByCode: "RKALICE1",
    referralApplied: true,
    lastActionType: "referral_bonus",
    lastActionRef: BOB_UID,
    updatedAt: now,
  });
  okRef.update(bobDb.collection("users").doc(ALICE_UID), {
    coinsBalance: 25,
    totalEarnedCoins: 25,
    referralCount: 1,
    lastActionType: "referrer_credit",
    lastActionRef: BOB_UID,
    updatedAt: now,
  });
  await assertSucceeds(okRef.commit());

  // Second referral attempt fails (fresh batch)
  const dupRef = bobDb.batch();
  dupRef.set(bobDb.collection("referrals").doc(BOB_UID), {
    refereeUid: BOB_UID,
    referrerUid: ALICE_UID,
    code: "RKALICE1",
    refereeBonus: 20,
    referrerBonus: 25,
    createdAt: pastDate(400),
  });
  dupRef.update(bobDb.collection("users").doc(BOB_UID), {
    coinsBalance: 40,
    totalEarnedCoins: 40,
    referredByCode: "RKALICE1",
    referralApplied: true,
    lastActionType: "referral_bonus",
    lastActionRef: BOB_UID,
    updatedAt: pastDate(400),
  });
  await assertFails(dupRef.commit());
});

test("Withdrawals & Admin RBAC: min 100 coins, spoofed admin blocked, reject refunds coins, terminal lock enforced", async () => {
  await seedUser(ALICE_UID, "alice@example.com", "Alice", "RKALICE1", 150);

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate();

  // Withdrawal below 100 coins fails
  const smallWd = aliceDb.batch();
  smallWd.set(aliceDb.collection("withdrawals").doc("wd_small"), {
    userId: ALICE_UID,
    userEmail: "alice@example.com",
    userName: "Alice",
    coins: 50,
    rupeeAmount: 5.0,
    upiId: "alice@okaxis",
    status: "pending",
    createdAt: now,
    updatedAt: now,
  });
  smallWd.set(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("wd_wd_small"), {
    userId: ALICE_UID,
    type: "withdrawal_request",
    amount: -50,
    title: "UPI Withdrawal",
    referenceId: "wd_small",
    createdAt: now,
  });
  smallWd.update(aliceDb.collection("users").doc(ALICE_UID), {
    coinsBalance: 100,
    lastActionType: "withdrawal_request",
    lastActionRef: "wd_small",
    updatedAt: now,
  });
  await assertFails(smallWd.commit());

  // Valid withdrawal 120 coins = Rs 12.0 succeeds (balance -> 30)
  const okWd = aliceDb.batch();
  okWd.set(aliceDb.collection("withdrawals").doc("wd_001"), {
    userId: ALICE_UID,
    userEmail: "alice@example.com",
    userName: "Alice",
    coins: 120,
    rupeeAmount: 12.0,
    upiId: "alice@okaxis",
    status: "pending",
    createdAt: now,
    updatedAt: now,
  });
  okWd.set(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("wd_wd_001"), {
    userId: ALICE_UID,
    type: "withdrawal_request",
    amount: -120,
    title: "UPI Withdrawal Request",
    referenceId: "wd_001",
    createdAt: now,
  });
  okWd.update(aliceDb.collection("users").doc(ALICE_UID), {
    coinsBalance: 30,
    lastActionType: "withdrawal_request",
    lastActionRef: "wd_001",
    updatedAt: now,
  });
  await assertSucceeds(okWd.commit());

  // Spoofed unverified admin email blocked from reading users / withdrawals / tasks write
  await assertFails(spoofAdminDb.collection("users").get());
  await assertFails(spoofAdminDb.collection("withdrawals").get());
  await assertFails(
    spoofAdminDb.collection("tasks").doc("t_hack").set({
      title: "Fake Task",
      description: "Not allowed",
      category: "feedback",
      rewardCoins: 100,
      active: true,
      createdByEmail: ADMIN_EMAIL,
      createdAt: now,
      updatedAt: now,
    })
  );

  // User cannot approve own withdrawal
  await assertFails(
    aliceDb.collection("withdrawals").doc("wd_001").update({
      status: "approved",
      updatedAt: pastDate(500),
    })
  );

  // Verified Admin lists users & rejects withdrawal with atomic refund (30 + 120 = 150)
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(adminDb.collection("withdrawals").get());

  const rejectBatch = adminDb.batch();
  rejectBatch.update(adminDb.collection("withdrawals").doc("wd_001"), {
    status: "rejected",
    adminNote: "UPI ID galat lag raha hai, dubara check karein.",
    reviewedByEmail: ADMIN_EMAIL,
    updatedAt: pastDate(500),
  });
  rejectBatch.set(adminDb.collection("users").doc(ALICE_UID).collection("transactions").doc("refund_wd_001"), {
    userId: ALICE_UID,
    type: "withdrawal_refund",
    amount: 120,
    title: "Withdrawal Refund (Rejected)",
    referenceId: "wd_001",
    createdAt: pastDate(500),
  });
  rejectBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    coinsBalance: 150,
    lastActionType: "withdrawal_refund",
    lastActionRef: "wd_001",
    updatedAt: pastDate(500),
  });
  await assertSucceeds(rejectBatch.commit());

  // Terminal state lock: Admin cannot flip rejected -> approved
  await assertFails(
    adminDb.collection("withdrawals").doc("wd_001").update({
      status: "approved",
      adminNote: "Changed mind",
      reviewedByEmail: ADMIN_EMAIL,
      updatedAt: pastDate(100),
    })
  );
});
