const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const ADMIN_UID = "admin_uid_999";
const ADMIN_EMAIL = "sumiexttt.11@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

function validUserPayload(uid, overrides = {}) {
  const ts = pastDate(5000);
  return {
    userId: uid,
    firstName: "Aarav",
    lastName: "Sharma",
    username: "AaravGG",
    mobileNumber: "9876543210",
    email: "aarav@example.com",
    inGameName: "LC_Aarav",
    inGameUid: "229948102",
    referralCode: "LC4829",
    profileCompleted: true,
    depositBalance: 0,
    winBalance: 0,
    matchesPlayed: 0,
    totalKills: 0,
    totalEarning: 0,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validContestPayload(overrides = {}) {
  const ts = pastDate(5000);
  return {
    title: "Bermuda Pro Solo Showdown",
    matchNumber: "#387675",
    gameMode: "BR FULL MAP",
    status: "upcoming",
    dateTimeLabel: "Today, 08:30 PM",
    scheduledAtMillis: Date.now() + 3600000,
    prizePool: 1500,
    perKill: 25,
    entryFee: 40,
    matchType: "Battle Royale",
    entryPerPlayer: "Solo",
    mapName: "Bermuda",
    maxSpots: 48,
    joinedSpots: 7,
    bannedGuns: "M79, Double Vector, Awm-Y",
    bannedCharacters: "Orion, Sonia, Dimitri",
    minLevel: 35,
    roomReleaseMinutes: 15,
    recordingRequired: true,
    antiTeamingRule: "Strict solo play; teaming leads to instant ban & prize forfeit.",
    roomId: "",
    roomPassword: "",
    roomReleased: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("contests").get());
  await assertFails(unauthDb.collection("leaderboard").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("deposits").where("userId", "==", ALICE_UID).get()
  );
});

test("User profile: create with zero balances succeeds; self-crediting balance fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID))
  );

  // Reject non-zero initial depositBalance
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set(validUserPayload(ALICE_UID, { depositBalance: 5000 }))
  );

  // Reject extra `id` field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set(validUserPayload(ALICE_UID, { id: ALICE_UID }))
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .update({
        inGameName: "Hack",
        updatedAt: new Date(Date.now() + 60000),
      })
  );

  // Owner can edit profile fields but cannot inflate depositBalance
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      inGameName: "LC_AaravPro",
      inGameUid: "998877665",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      depositBalance: 1000,
      updatedAt: pastDate(1000),
    })
  );
});

test("PII Isolation: Bob cannot read or modify Alice profile, wallet, or deposits", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("users")
      .doc(ALICE_UID)
      .set(validUserPayload(ALICE_UID, { depositBalance: 200 }));
    await db.collection("deposits").doc("dep_alice_1").set({
      userId: ALICE_UID,
      username: "AaravGG",
      depositRequestId: "DEP-1001",
      amount: 100,
      utrNumber: "123456789012",
      upiId: "lastchance@upi",
      status: "pending",
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ username: "Hijacked", updatedAt: pastDate(1000) })
  );
  await assertFails(bobDb.collection("deposits").doc("dep_alice_1").get());
  await assertFails(bobDb.collection("deposits").get());
  await assertSucceeds(
    bobDb.collection("deposits").where("userId", "==", BOB_UID).get()
  );
});

test("Atomic contest join batch succeeds for owner and blocks forged spot jumps", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("users")
      .doc(ALICE_UID)
      .set(validUserPayload(ALICE_UID, { depositBalance: 100, winBalance: 50 }));
    await db
      .collection("leaderboard")
      .doc(ALICE_UID)
      .set({
        userId: ALICE_UID,
        username: "AaravGG",
        matchesPlayed: 0,
        totalKills: 0,
        totalEarning: 0,
        updatedAt: pastDate(5000),
      });
    await db.collection("contests").doc("contest_1").set(validContestPayload());
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate(1000);

  // Direct update to contest joinedSpots without atomic joined_contests doc must fail
  await assertFails(
    aliceDb.collection("contests").doc("contest_1").update({
      joinedSpots: 8,
      updatedAt: now,
    })
  );

  // Full atomic join batch mirroring ContestRepository.joinContest
  const batch = aliceDb.batch();
  batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    depositBalance: 60,
    winBalance: 50,
    matchesPlayed: 1,
    updatedAt: now,
  });
  batch.update(aliceDb.collection("leaderboard").doc(ALICE_UID), {
    matchesPlayed: 1,
    updatedAt: now,
  });
  batch.set(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("joined_contests")
      .doc("contest_1"),
    {
      userId: ALICE_UID,
      contestId: "contest_1",
      matchTitle: "Bermuda Pro Solo Showdown",
      matchNumber: "#387675",
      gameMode: "BR FULL MAP",
      inGameName: "LC_Aarav",
      inGameUid: "229948102",
      entryFee: 40,
      status: "upcoming",
      joinedAt: now,
      updatedAt: now,
    }
  );
  batch.update(aliceDb.collection("contests").doc("contest_1"), {
    joinedSpots: 8,
    updatedAt: now,
  });
  batch.set(
    aliceDb.collection("contests").doc("contest_1").collection("participants").doc(ALICE_UID),
    {
      userId: ALICE_UID,
      contestId: "contest_1",
      username: "AaravGG",
      inGameName: "LC_Aarav",
      inGameUid: "229948102",
      joinedAt: now,
    }
  );
  batch.set(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("wallet_transactions")
      .doc("tx_join_1"),
    {
      userId: ALICE_UID,
      type: "debit",
      amount: 40,
      balanceAfter: 110,
      description: "Joined #387675 - BR FULL MAP",
      referenceId: "contest_1",
      createdAt: now,
    }
  );
  await assertSucceeds(batch.commit());
});

test("Deposit workflow: user submits pending UTR; spoofed admin fails; verified admin approves once", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("users")
      .doc(ALICE_UID)
      .set(validUserPayload(ALICE_UID, { depositBalance: 50 }));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(2000);

  // Invalid UTR (not 12 digits) must fail
  await assertFails(
    aliceDb.collection("deposits").doc("dep_bad").set({
      userId: ALICE_UID,
      username: "AaravGG",
      depositRequestId: "DEP-9001",
      amount: 100,
      utrNumber: "12345",
      upiId: "lastchance@upi",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cannot self-approve deposit on create
  await assertFails(
    aliceDb.collection("deposits").doc("dep_self_approve").set({
      userId: ALICE_UID,
      username: "AaravGG",
      depositRequestId: "DEP-9002",
      amount: 100,
      utrNumber: "123456789012",
      upiId: "lastchance@upi",
      status: "approved",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid pending deposit succeeds
  await assertSucceeds(
    aliceDb.collection("deposits").doc("dep_valid_1").set({
      userId: ALICE_UID,
      username: "AaravGG",
      depositRequestId: "DEP-9003",
      amount: 200,
      utrNumber: "412345678901",
      upiId: "lastchance@upi",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Spoofed admin with email_verified: false MUST fail
  const spoofAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  await assertFails(
    spoofAdminDb.collection("deposits").doc("dep_valid_1").update({
      status: "approved",
      updatedAt: pastDate(500),
    })
  );

  // Verified admin approves deposit & credits wallet
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const approveBatch = adminDb.batch();
  approveBatch.update(adminDb.collection("deposits").doc("dep_valid_1"), {
    status: "approved",
    adminNote: "Verified UTR",
    updatedAt: pastDate(500),
  });
  approveBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    depositBalance: 250,
    updatedAt: pastDate(500),
  });
  approveBatch.set(
    adminDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("wallet_transactions")
      .doc("tx_dep_1"),
    {
      userId: ALICE_UID,
      type: "credit",
      amount: 200,
      balanceAfter: 250,
      description: "UPI Deposit Approved (DEP-9003)",
      referenceId: "DEP-9003",
      createdAt: pastDate(500),
    }
  );
  await assertSucceeds(approveBatch.commit());

  // Terminal state lock: even admin cannot re-update an already approved deposit
  await assertFails(
    adminDb.collection("deposits").doc("dep_valid_1").update({
      status: "rejected",
      updatedAt: pastDate(200),
    })
  );
});

test("Admin can upload contest images and QR config images; non-admins and oversized payloads fail", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const sampleDataUri = "data:image/jpeg;base64," + "A".repeat(4096);
  const oversizedUri = "data:image/jpeg;base64," + "A".repeat(260000);

  // Admin creates contest with bannerImageUrl
  await assertSucceeds(
    adminDb
      .collection("contests")
      .doc("contest_img_1")
      .set(validContestPayload({ bannerImageUrl: sampleDataUri }))
  );

  // Non-admin cannot create or modify contest image
  await assertFails(
    aliceDb
      .collection("contests")
      .doc("contest_img_1")
      .update({ bannerImageUrl: "https://evil.example/img.jpg", updatedAt: pastDate(500) })
  );

  // Admin can update app_config/payment with uploaded QR data URI
  await assertSucceeds(
    adminDb.collection("app_config").doc("payment").set({
      upiId: "lastchance.esports@upi",
      payeeName: "Last Chance Esports",
      qrImageUrl: sampleDataUri,
      minDeposit: 11,
      maxDeposit: 1000,
      supportWhatsApp: "https://wa.me/919999999999",
      supportTelegram: "https://t.me/lastchance_esports",
      updatedAt: pastDate(500),
    })
  );

  // Oversized QR payload (> 250000 chars) fails
  await assertFails(
    adminDb.collection("app_config").doc("payment").set({
      upiId: "lastchance.esports@upi",
      payeeName: "Last Chance Esports",
      qrImageUrl: oversizedUri,
      minDeposit: 11,
      maxDeposit: 1000,
      supportWhatsApp: "https://wa.me/919999999999",
      supportTelegram: "https://t.me/lastchance_esports",
      updatedAt: pastDate(500),
    })
  );
});
