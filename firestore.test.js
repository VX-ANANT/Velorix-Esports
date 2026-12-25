const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";
const ADMIN_UID = "admin_uid_0";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const past = () => new Date(Date.now() - 2000);
const future = () => new Date(Date.now() + 60000);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are blocked across all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("tournaments").get());
  await assertFails(db.collection("transactions").get());
  await assertFails(db.collection("deposit_orders").get());
  await assertFails(db.collection("support_tickets").get());
  await assertFails(db.collection("system_config").doc("global").get());
});

test("User profile creation, safe updates, daily streak, token conversion, and anti-escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const created = past();

  // Valid initial player profile
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set({
    username: "AliceFF",
    email: "alice@example.com",
    balance: 0,
    winningBalance: 0,
    bonusBalance: 0,
    tokens: 0,
    loginStreak: 0,
    lastLoginClaimDate: "",
    freeFireId: "",
    inGameName: "AliceFF",
    bio: "",
    upiId: "",
    referralCode: "VRXALICE",
    referredBy: "",
    referralCount: 0,
    referralEarnings: 0,
    matchesPlayed: 0,
    totalKills: 0,
    totalWins: 0,
    role: "PLAYER",
    banned: false,
    banReason: "",
    suspended: false,
    suspendReason: "",
    state: "Maharashtra",
    ageVerified: true,
    legalConsentAccepted: true,
    coolingOffUntil: 0,
    createdAt: created,
    updatedAt: created,
  }));

  // Bob cannot read or edit Alice
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ username: "Hijacked", updatedAt: past() }));

  // Alice can claim daily login streak (+10 tokens)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({
    tokens: 10,
    loginStreak: 1,
    lastLoginClaimDate: "2026-12-14",
    updatedAt: past(),
  }));

  // Alice can convert 10 tokens -> +1 VT bonusBalance
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({
    tokens: 0,
    bonusBalance: 1,
    updatedAt: past(),
  }));

  // Alice CANNOT mint balance, winningBalance, or escalate role
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ balance: 500, updatedAt: past() }));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ winningBalance: 500, updatedAt: past() }));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ role: "ADMIN", updatedAt: past() }));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ createdAt: past(), updatedAt: past() }));
});

test("Deposit orders, UTR submission, withdrawals, and scoped queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "anantisback47@gmail.com", email_verified: true }).firestore();

  await assertSucceeds(aliceDb.collection("deposit_orders").doc("ord_1").set({
    userId: ALICE_UID,
    orderCode: "VRX-10001",
    baseAmount: 100,
    exactAmount: 100.47,
    upiId: "veloxyra.anant@fam",
    status: "PENDING",
    utrNumber: "",
    createdAt: past(),
    updatedAt: past(),
  }));

  // Alice submits 12-digit UTR
  await assertSucceeds(aliceDb.collection("deposit_orders").doc("ord_1").update({
    utrNumber: "123456789012",
    status: "UTR_SUBMITTED",
    updatedAt: past(),
  }));

  // Alice cannot self-complete a deposit order
  await assertFails(aliceDb.collection("deposit_orders").doc("ord_1").update({
    status: "COMPLETED",
    updatedAt: past(),
  }));

  // Admin can complete it
  await assertSucceeds(adminDb.collection("deposit_orders").doc("ord_1").update({
    status: "COMPLETED",
    updatedAt: past(),
  }));

  // Scoped queries succeed; unfiltered queries fail for non-admin
  await assertSucceeds(aliceDb.collection("deposit_orders").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("deposit_orders").get());
  await assertFails(bobDb.collection("deposit_orders").doc("ord_1").get());

  // Seed Alice with 200 VT winningBalance for withdrawal tests
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      username: "AliceFF",
      email: "alice@example.com",
      balance: 0,
      winningBalance: 200,
      bonusBalance: 0,
      tokens: 0,
      role: "PLAYER",
      banned: false,
      suspended: false,
      createdAt: past(),
      updatedAt: past(),
    });
  });

  // Uncoupled withdrawal request (without winningBalance deduction) is rejected
  await assertFails(aliceDb.collection("withdrawal_requests").doc("wd_uncoupled").set({
    userId: ALICE_UID,
    amount: 100,
    upiId: "alice@okaxis",
    status: "PENDING",
    createdAt: past(),
    updatedAt: past(),
  }));

  // Valid atomic withdrawal request (>= 50 VT with matching winningBalance deduction and lastWithdrawalRequestId)
  const wdBatch = aliceDb.batch();
  wdBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    winningBalance: 100,
    upiId: "alice@okaxis",
    lastWithdrawalRequestId: "wd_1",
    updatedAt: past(),
  });
  wdBatch.set(aliceDb.collection("withdrawal_requests").doc("wd_1"), {
    userId: ALICE_UID,
    amount: 100,
    upiId: "alice@okaxis",
    status: "PENDING",
    createdAt: past(),
    updatedAt: past(),
  });
  await assertSucceeds(wdBatch.commit());

  // Multi-withdrawal batch replay (2 withdrawal_requests for 1 deduction) MUST fail
  const replayBatch = aliceDb.batch();
  replayBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    winningBalance: 0,
    upiId: "alice@okaxis",
    lastWithdrawalRequestId: "wd_replay_1",
    updatedAt: past(),
  });
  replayBatch.set(aliceDb.collection("withdrawal_requests").doc("wd_replay_1"), {
    userId: ALICE_UID,
    amount: 100,
    upiId: "alice@okaxis",
    status: "PENDING",
    createdAt: past(),
    updatedAt: past(),
  });
  replayBatch.set(aliceDb.collection("withdrawal_requests").doc("wd_replay_2"), {
    userId: ALICE_UID,
    amount: 100,
    upiId: "alice@okaxis",
    status: "PENDING",
    createdAt: past(),
    updatedAt: past(),
  });
  await assertFails(replayBatch.commit());

  // Below minimum (< 50 VT) rejected even when batched
  const badWdBatch = aliceDb.batch();
  badWdBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    winningBalance: 80,
    upiId: "alice@okaxis",
    lastWithdrawalRequestId: "wd_2",
    updatedAt: past(),
  });
  badWdBatch.set(aliceDb.collection("withdrawal_requests").doc("wd_2"), {
    userId: ALICE_UID,
    amount: 20,
    upiId: "alice@okaxis",
    status: "PENDING",
    createdAt: past(),
    updatedAt: past(),
  });
  await assertFails(badWdBatch.commit());
});

test("Tournaments, participant join, tickets, and forged deposit transaction rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "anantisback47@gmail.com", email_verified: true }).firestore();

  // Only admin can create tournament
  const tourneyPayload = {
    title: "Bermuda Pro Cup",
    game: "Free Fire Max",
    format: "Squad",
    mapType: "Bermuda",
    perspective: "TPP",
    entryFee: 50,
    prizePool: 1000,
    rank1Prize: 500,
    rank2Prize: 250,
    rank3Prize: 150,
    rank4To10Prize: 100,
    killBounty: 10,
    maxSlots: 48,
    filledSlots: 0,
    dateTimeStr: "Today 8:00 PM",
    startTimeMillis: Date.now() + 3600000,
    status: "UPCOMING",
    roomId: "",
    roomPassword: "",
    rules: "No emulators, no VPN.",
    customRuleBadge: "NO EMULATOR",
    createdAt: past(),
    updatedAt: past(),
  };
  await assertFails(aliceDb.collection("tournaments").doc("t1").set(tourneyPayload));
  await assertSucceeds(adminDb.collection("tournaments").doc("t1").set(tourneyPayload));

  // Seed Alice with 100 VT deposit balance to join the 50 VT match atomically
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      username: "AliceFF",
      email: "alice@example.com",
      balance: 100,
      winningBalance: 0,
      bonusBalance: 0,
      tokens: 0,
      matchesPlayed: 0,
      inGameName: "AliceFF",
      freeFireId: "12345678",
      role: "PLAYER",
      banned: false,
      suspended: false,
      createdAt: past(),
      updatedAt: past(),
    });
  });

  // Alice can join atomically: increment filledSlots, deduct fee, add participant doc
  const joinBatch = aliceDb.batch();
  joinBatch.update(aliceDb.collection("tournaments").doc("t1"), {
    filledSlots: 1,
    updatedAt: past(),
  });
  joinBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    balance: 50,
    matchesPlayed: 1,
    updatedAt: past(),
  });
  joinBatch.set(aliceDb.collection("tournaments").doc("t1").collection("participants").doc(ALICE_UID), {
    userId: ALICE_UID,
    username: "AliceFF",
    inGameName: "AliceFF",
    freeFireId: "12345678",
    slotNumber: 1,
    kills: 0,
    rank: 0,
    prizeWon: 0,
    paid: true,
    paymentStatus: "PAID",
    feePaid: 50,
    resultFinalized: false,
    joinedAt: past(),
  });
  await assertSucceeds(joinBatch.commit());

  // Alice can log ENTRY_FEE transaction, CANNOT forge DEPOSIT or PRIZE
  await assertSucceeds(aliceDb.collection("transactions").doc("tx_1").set({
    userId: ALICE_UID,
    type: "ENTRY_FEE",
    amount: 50,
    status: "COMPLETED",
    title: "Entry: Bermuda Pro Cup",
    referenceId: "t1",
    utrNumber: "",
    createdAt: past(),
  }));
  await assertFails(aliceDb.collection("transactions").doc("tx_2").set({
    userId: ALICE_UID,
    type: "DEPOSIT",
    amount: 500,
    status: "COMPLETED",
    title: "Forged Deposit",
    referenceId: "hack",
    utrNumber: "",
    createdAt: past(),
  }));

  // Future timestamp rejected
  await assertFails(aliceDb.collection("support_tickets").doc("tk_bad").set({
    userId: ALICE_UID,
    ticketCode: "VRX-999",
    category: "SUPPORT",
    subject: "Future",
    message: "Bad time",
    status: "OPEN",
    adminReply: "",
    createdAt: future(),
    updatedAt: future(),
  }));

  // Valid support ticket
  await assertSucceeds(aliceDb.collection("support_tickets").doc("tk_1").set({
    userId: ALICE_UID,
    ticketCode: "VRX-1001",
    category: "SUPPORT",
    subject: "Room ID help",
    message: "When does room ID unlock?",
    status: "OPEN",
    adminReply: "",
    createdAt: past(),
    updatedAt: past(),
  }));
});

test("Notifications allow scoped user reads and broadcast reads while blocking forged writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "anantisback47@gmail.com", email_verified: true }).firestore();

  const personalAlert = {
    userId: ALICE_UID,
    isBroadcast: false,
    title: "Deposit Credited",
    body: "100 VT added to your wallet.",
    type: "WALLET",
    actionRoute: "WALLET",
    createdAt: past(),
  };
  const globalAlert = {
    userId: "",
    isBroadcast: true,
    title: "Bermuda Room Live",
    body: "Room ID & Password unlocked in Matches tab.",
    type: "ROOM_REVEAL",
    actionRoute: "MATCHES",
    createdAt: past(),
  };

  // Non-admin cannot forge notifications
  await assertFails(aliceDb.collection("notifications").doc("n_forge").set(personalAlert));

  // Admin publishes personal + broadcast notifications
  await assertSucceeds(adminDb.collection("notifications").doc("n_alice").set(personalAlert));
  await assertSucceeds(adminDb.collection("notifications").doc("n_global").set(globalAlert));

  // Alice can read her personal and global notifications
  await assertSucceeds(aliceDb.collection("notifications").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("notifications").where("isBroadcast", "==", true).get());

  // Bob cannot read Alice's personal notification
  await assertFails(bobDb.collection("notifications").doc("n_alice").get());
  await assertSucceeds(bobDb.collection("notifications").doc("n_global").get());
});

test("All Home/Matches/Wallet/Profile repository queries, lobby chat, check-in, and decimal token conversions succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = past();

  // Seed user with decimal bonusBalance (0.14 VT) to verify IEEE-754 float tolerance (0.14 + 1.0 !== 1.14 in IEEE-754)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      username: "AliceFF",
      email: "alice@example.com",
      balance: 0,
      winningBalance: 0,
      bonusBalance: 0.14,
      tokens: 20,
      loginStreak: 1,
      lastLoginClaimDate: "2026-12-16",
      freeFireId: "12345678",
      inGameName: "AliceFF",
      bio: "Velorix Competitive Player",
      upiId: "",
      referralCode: "VRXALICE",
      referredBy: "",
      referralCount: 0,
      referralEarnings: 0,
      matchesPlayed: 0,
      totalKills: 0,
      totalWins: 0,
      role: "PLAYER",
      banned: false,
      banReason: "",
      suspended: false,
      suspendReason: "",
      state: "Maharashtra",
      ageVerified: true,
      legalConsentAccepted: true,
      coolingOffUntil: 0,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("tournaments").doc("t_live").set({
      title: "Bermuda Pro",
      game: "Free Fire Max",
      format: "Squad",
      entryFee: 0,
      prizePool: 500,
      maxSlots: 48,
      filledSlots: 0,
      status: "UPCOMING",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("tournaments").doc("t_live").collection("participants").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "AliceFF",
      inGameName: "AliceFF",
      slotNumber: 1,
      joinedAt: created,
    });
    await db.collection("banners").doc("b1").set({
      title: "Season 1",
      active: true,
      createdAt: created,
    });
    await db.collection("leaderboard").doc("l1").set({
      userId: ALICE_UID,
      username: "AliceFF",
      earnings: 1200,
      updatedAt: created,
    });
    await db.collection("system_config").doc("global").set({
      upiId: "veloxyra.anant@fam",
      maintenanceMode: false,
      updatedAt: created,
    });
  });

  // Decimal token conversion (0.14 + 1.0 -> 1.14) succeeds with math.abs epsilon tolerance
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({
    tokens: 10,
    bonusBalance: 1.14,
    updatedAt: past(),
  }));

  // All VelorixRepository real-time queries succeed
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("tournaments").orderBy("createdAt", "desc").limit(40).get());
  await assertSucceeds(aliceDb.collection("tournaments").doc("t_live").collection("participants").orderBy("slotNumber", "asc").get());
  await assertSucceeds(aliceDb.collection("tournaments").doc("t_live").collection("participants").doc(ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("tournaments").doc("t_live").collection("lobby_messages").orderBy("createdAt", "asc").limit(80).get());
  await assertSucceeds(aliceDb.collection("transactions").where("userId", "==", ALICE_UID).limit(50).get());
  await assertSucceeds(aliceDb.collection("deposit_orders").where("userId", "==", ALICE_UID).limit(25).get());
  await assertSucceeds(aliceDb.collection("withdrawal_requests").where("userId", "==", ALICE_UID).limit(25).get());
  await assertSucceeds(aliceDb.collection("support_tickets").where("userId", "==", ALICE_UID).limit(25).get());
  await assertSucceeds(aliceDb.collection("banners").limit(15).get());
  await assertSucceeds(aliceDb.collection("leaderboard").orderBy("earnings", "desc").limit(30).get());
  await assertSucceeds(aliceDb.collection("system_config").doc("global").get());

  // Participant check-in toggle & lobby chat send succeed
  await assertSucceeds(aliceDb.collection("tournaments").doc("t_live").collection("participants").doc(ALICE_UID).update({ checkedIn: true }));
  await assertSucceeds(aliceDb.collection("tournaments").doc("t_live").collection("lobby_messages").doc("m1").set({
    userId: ALICE_UID,
    username: "AliceFF",
    inGameName: "AliceFF",
    slotNumber: 1,
    channel: "ALL",
    text: "Ready at Peak!",
    createdAt: past(),
  }));
});

test("Admin Push paths: app_config, broadcasts, user alerts acknowledgedAt-only, and room_credentials", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "anantisback47@gmail.com", email_verified: true }).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const created = past();
    await db.collection("app_config").doc("system_status").set({
      maintenanceMode: false,
      title: "Scheduled Maintenance",
      message: "Back shortly.",
      estimatedResumeAt: Date.now() + 600000,
      allowAdminBypass: true,
    });
    await db.collection("app_config").doc("android_release").set({
      latestVersionCode: 2,
      latestVersionName: "V1-8.9-Live",
      minSupportedVersionCode: 1,
      isMandatory: false,
      apkDownloadUrl: "https://example.com/velorix.apk",
      apkSizeMb: "24 MB",
      sha256Checksum: "abc123",
      releaseTitle: "Spring Patch",
      changelog: ["Real-time push engine"],
      pushedAt: Date.now(),
    });
    await db.collection("tournaments").doc("m_1").set({
      title: "Squad Clash",
      game: "Free Fire Max",
      format: "Squad",
      entryFee: 0,
      prizePool: 500,
      maxSlots: 48,
      filledSlots: 1,
      status: "UPCOMING",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("tournaments").doc("m_1").collection("participants").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "AliceFF",
      inGameName: "AliceFF",
      slotNumber: 1,
      joinedAt: created,
    });
    await db.collection("tournaments").doc("m_1").collection("room_credentials").doc("current").set({
      roomId: "998877",
      roomPassword: "VRX",
      publishedAt: Date.now(),
      publishedByAdmin: "anantisback47@gmail.com",
    });
    await db.collection("broadcasts").doc("bc_all").set({
      id: "bc_all",
      targetAudience: "ALL_USERS",
      targetId: null,
      category: "ANNOUNCEMENT",
      title: "Welcome",
      message: "Global update",
      showFloatingBanner: true,
      createdAt: Date.now(),
    });
    await db.collection("broadcasts").doc("bc_alice").set({
      id: "bc_alice",
      targetAudience: "SPECIFIC_USER",
      targetId: ALICE_UID,
      category: "PRIZE",
      title: "Prize Sent",
      message: "You won!",
      showFloatingBanner: true,
      createdAt: Date.now(),
    });
    await db.collection("broadcasts").doc("bc_match").set({
      id: "bc_match",
      targetAudience: "TOURNAMENT",
      targetId: "m_1",
      category: "MATCH_UPDATE",
      title: "Lobby Opening",
      message: "Check in now",
      showFloatingBanner: true,
      createdAt: Date.now(),
    });
    await db.collection("users").doc(ALICE_UID).collection("alerts").doc("al_warn").set({
      id: "al_warn",
      severity: "WARNING",
      title: "Fair Play Warning",
      message: "No VPN allowed.",
      requiresAcknowledgement: true,
      acknowledgedAt: null,
    });
    await db.collection("users").doc(ALICE_UID).collection("alerts").doc("al_susp").set({
      id: "al_susp",
      severity: "SUSPENDED",
      title: "Account Suspended",
      message: "Pending review.",
      requiresAcknowledgement: true,
      acknowledgedAt: null,
    });
  });

  // 1. app_config: signed-in read only, admin write only
  await assertFails(unauthDb.collection("app_config").doc("system_status").get());
  await assertSucceeds(aliceDb.collection("app_config").doc("system_status").get());
  await assertSucceeds(aliceDb.collection("app_config").doc("android_release").get());
  await assertFails(aliceDb.collection("app_config").doc("system_status").update({ maintenanceMode: true }));
  await assertSucceeds(adminDb.collection("app_config").doc("system_status").update({ maintenanceMode: false }));

  // 2. broadcasts: scoped reads, zero client writes
  await assertSucceeds(aliceDb.collection("broadcasts").where("targetAudience", "==", "ALL_USERS").get());
  await assertSucceeds(aliceDb.collection("broadcasts").where("targetAudience", "==", "SPECIFIC_USER").where("targetId", "==", ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("broadcasts").where("targetAudience", "==", "TOURNAMENT").where("targetId", "in", ["m_1"]).get());
  await assertFails(bobDb.collection("broadcasts").doc("bc_alice").get());
  await assertFails(bobDb.collection("broadcasts").doc("bc_match").get());
  await assertFails(aliceDb.collection("broadcasts").doc("bc_all").update({ title: "Spoof" }));
  await assertFails(aliceDb.collection("broadcasts").doc("bc_forged").set({ targetAudience: "ALL_USERS", title: "Hack" }));

  // 3. users/{uid}/alerts: owner read, acknowledgedAt-only update on non-SUSPENDED
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("alerts").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("alerts").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("alerts").doc("al_warn").update({ acknowledgedAt: past() }));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("alerts").doc("al_warn").update({ acknowledgedAt: past(), severity: "INFO" }));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("alerts").doc("al_susp").update({ acknowledgedAt: past() }));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("alerts").doc("al_new").set({ severity: "INFO", title: "Fake" }));
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).collection("alerts").doc("al_susp").update({ severity: "INFO" }));

  // 4. room_credentials: participant-only read, zero client writes
  await assertSucceeds(aliceDb.collection("tournaments").doc("m_1").collection("room_credentials").get());
  await assertFails(bobDb.collection("tournaments").doc("m_1").collection("room_credentials").get());
  await assertFails(aliceDb.collection("tournaments").doc("m_1").collection("room_credentials").doc("current").update({ roomId: "0000" }));
  await assertSucceeds(adminDb.collection("tournaments").doc("m_1").collection("room_credentials").doc("current").update({ roomId: "112233" }));
});

test("Hardened rules: ban/suspension self-delete block, coolingOffUntil monotonicity, and dual admin emails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const primaryAdminDb = testEnv.authenticatedContext("adm1", { email: "anantisback47@gmail.com", email_verified: true }).firestore();
  const secondaryAdminDb = testEnv.authenticatedContext("adm2", { email: "service.veloxyra@gmail.com", email_verified: true }).firestore();
  const futureCoolOff = Date.now() + 24 * 60 * 60 * 1000;

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const created = past();
    const base = {
      email: "user@example.com",
      balance: 0,
      winningBalance: 0,
      bonusBalance: 0,
      tokens: 0,
      role: "PLAYER",
      createdAt: created,
      updatedAt: created,
    };
    await db.collection("users").doc(ALICE_UID).set({
      ...base,
      username: "AliceClean",
      banned: false,
      suspended: false,
      coolingOffUntil: futureCoolOff,
    });
    await db.collection("users").doc(BOB_UID).set({
      ...base,
      username: "BobBanned",
      banned: true,
      suspended: false,
      coolingOffUntil: 0,
    });
    await db.collection("users").doc("charlie_susp").set({
      ...base,
      username: "CharlieSusp",
      banned: false,
      suspended: false,
      status: "SUSPENDED",
      coolingOffUntil: 0,
    });
    await db.collection("users").doc("dave_lower_ban").set({
      ...base,
      username: "DaveLowerBan",
      banned: false,
      suspended: false,
      status: "banned",
      coolingOffUntil: 0,
    });
    await db.collection("users").doc("eve_cool_null").set({
      ...base,
      username: "EveCoolNull",
      banned: false,
      suspended: false,
      coolingOffUntil: null,
    });
  });

  // coolingOffUntil cannot be cleared or lowered, but can be extended
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({
    coolingOffUntil: 0,
    updatedAt: past(),
  }));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({
    coolingOffUntil: futureCoolOff - 60000,
    updatedAt: past(),
  }));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({
    coolingOffUntil: futureCoolOff + 3600000,
    updatedAt: past(),
  }));

  // Missing / null coolingOffUntil allows activating cooling-off cleanly
  const eveDb = testEnv.authenticatedContext("eve_cool_null", { email: "e@example.com", email_verified: true }).firestore();
  await assertSucceeds(eveDb.collection("users").doc("eve_cool_null").update({
    coolingOffUntil: futureCoolOff,
    updatedAt: past(),
  }));

  // Banned / suspended / lowercase status:'banned' users CANNOT self-delete to reset their accounts
  await assertFails(bobDb.collection("users").doc(BOB_UID).delete());
  const charlieDb = testEnv.authenticatedContext("charlie_susp", { email: "c@example.com", email_verified: true }).firestore();
  await assertFails(charlieDb.collection("users").doc("charlie_susp").delete());
  const daveDb = testEnv.authenticatedContext("dave_lower_ban", { email: "d@example.com", email_verified: true }).firestore();
  await assertFails(daveDb.collection("users").doc("dave_lower_ban").delete());

  // Non-banned owner CAN self-delete
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());

  // Both verified admin emails can write system_config/global
  await assertSucceeds(primaryAdminDb.collection("system_config").doc("global").set({
    upiId: "veloxyra.anant@fam",
    maintenanceMode: false,
    updatedAt: past(),
  }));
  await assertSucceeds(secondaryAdminDb.collection("system_config").doc("global").update({
    depositsEnabled: true,
    updatedAt: past(),
  }));
});




