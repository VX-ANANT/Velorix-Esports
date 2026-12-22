const crypto = require("crypto");
const { onRequest, onCall, HttpsError } = require("firebase-functions/v2/https");
const { onDocumentWritten, onDocumentCreated } = require("firebase-functions/v2/firestore");
const admin = require("firebase-admin");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");

admin.initializeApp();

const DATABASE_ID = "ai-studio-android-velorixt-44205b64-b2ad-4a79-9df2-675b470d5c36";
const REGION = "asia-south1";
const db = getFirestore(admin.app(), DATABASE_ID);
const RESTRICTED_STATES = new Set([
  "assam",
  "odisha",
  "telangana",
  "andhra pradesh",
  "nagaland",
  "sikkim",
]);
const DAILY_CHECKIN_TOKENS = 10;
const TOKENS_PER_VT_BONUS = 10;
const MAX_BONUS_FEE_RATIO = 0.20;
const UPI_REGEX = /^[a-zA-Z0-9._-]{2,64}@[a-zA-Z0-9.-]{2,64}$/;

// Exact failure & positive keywords recovered from VeloRixUpiNotificationListenerService
const FAILURE_KEYWORDS = [
  "not been debited",
  "wasn't debited",
  "exceeded the bank limit",
  "failed",
  "declined",
  "reversed",
  "pending",
  "expired",
];

const POSITIVE_KEYWORDS = [
  "received",
  "credited",
  "paid you",
  "sent you",
  "deposited",
];

function safeSecretMatch(provided, expected) {
  if (!provided || !expected) return false;
  const a = Buffer.from(String(provided));
  const b = Buffer.from(String(expected));
  if (a.length !== b.length) return false;
  return crypto.timingSafeEqual(a, b);
}

function parsePaymentNotification(text) {
  const lower = String(text || "").toLowerCase();
  if (FAILURE_KEYWORDS.some((kw) => lower.includes(kw))) {
    return { ignored: true, reason: "Failure/reversal notification ignored" };
  }
  if (!POSITIVE_KEYWORDS.some((kw) => lower.includes(kw))) {
    return { ignored: true, reason: "Not a credit notification" };
  }

  const amountMatch =
    text.match(/(?:₹|rs\.?|inr)\s*([0-9]+(?:\.[0-9]{1,2})?)/i) ||
    text.match(/([0-9]+\.[0-9]{2})\s*(?:inr|rs|credited|received)/i);
  const utrMatch = text.match(/\b([0-9]{12})\b/);
  const orderMatch = text.match(/\b(VRX-[0-9]{5})\b/i);

  const exactAmount = amountMatch ? parseFloat(amountMatch[1]) : null;
  return {
    ignored: false,
    exactAmount: Number.isFinite(exactAmount) ? Math.round(exactAmount * 100) / 100 : null,
    utrNumber: utrMatch ? utrMatch[1] : "",
    orderCode: orderMatch ? orderMatch[1].toUpperCase() : "",
  };
}

exports.macrodroidPaymentWebhook = onRequest(
  { region: "asia-south1", secrets: ["VELORIX_BANK_WEBHOOK_SECRET"] },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method not allowed" });
      return;
    }

    const expectedSecret = process.env.VELORIX_BANK_WEBHOOK_SECRET;
    const providedSecret = req.get("x-velorix-secret") || req.body?.secret;
    if (!safeSecretMatch(providedSecret, expectedSecret)) {
      res.status(401).json({ error: "Unauthorized webhook secret" });
      return;
    }

    const notificationText = req.body?.text || req.body?.message || "";
    const parsed = parsePaymentNotification(notificationText);
    if (parsed.ignored || !parsed.exactAmount) {
      res.status(200).json({ status: "ignored", reason: parsed.reason || "No exact amount found" });
      return;
    }

    // Anti-replay check on 12-digit UTR
    if (parsed.utrNumber) {
      const existingUtr = await db
        .collection("transactions")
        .where("utrNumber", "==", parsed.utrNumber)
        .limit(1)
        .get();
      if (!existingUtr.empty) {
        res.status(200).json({ status: "duplicate_utr", utr: parsed.utrNumber });
        return;
      }
    }

    let orderQuery = db
      .collection("deposit_orders")
      .where("status", "in", ["PENDING", "UTR_SUBMITTED"])
      .where("exactAmount", "==", parsed.exactAmount)
      .limit(1);

    if (parsed.orderCode) {
      orderQuery = db
        .collection("deposit_orders")
        .where("orderCode", "==", parsed.orderCode)
        .limit(1);
    }

    const snap = await orderQuery.get();
    if (snap.empty) {
      res.status(200).json({ status: "unmatched", exactAmount: parsed.exactAmount });
      return;
    }

    const orderDoc = snap.docs[0];
    const orderData = orderDoc.data();

    await db.runTransaction(async (txn) => {
      const freshOrder = await txn.get(orderDoc.ref);
      if (!freshOrder.exists || freshOrder.get("status") === "COMPLETED") return;

      const userRef = db.collection("users").doc(orderData.userId);
      const userSnap = await txn.get(userRef);
      const currBalance = Number(userSnap.get("balance") || 0);
      const creditVt = Number(orderData.baseAmount || 0);

      txn.update(orderDoc.ref, {
        status: "COMPLETED",
        utrNumber: parsed.utrNumber || orderData.utrNumber || "",
        updatedAt: FieldValue.serverTimestamp(),
      });
      txn.update(userRef, {
        balance: currBalance + creditVt,
        updatedAt: FieldValue.serverTimestamp(),
      });
      const txRef = db.collection("transactions").doc();
      txn.set(txRef, {
        userId: orderData.userId,
        type: "DEPOSIT",
        amount: creditVt,
        status: "COMPLETED",
        title: `Auto UPI Deposit (${orderData.orderCode})`,
        referenceId: orderData.orderCode,
        utrNumber: parsed.utrNumber || "",
        createdAt: FieldValue.serverTimestamp(),
      });
    });

    res.status(200).json({ status: "credited", orderCode: orderData.orderCode, amount: orderData.baseAmount });
  }
);

// ─────────────────────────────────────────────────────────────────────────────
// Server-authoritative helpers (anti-cheat, exact rounding, IST date keys)
// ─────────────────────────────────────────────────────────────────────────────

function round2(n) {
  return Math.round(Number(n || 0) * 100) / 100;
}

function getIstDateKey(offsetDays = 0) {
  const now = new Date(Date.now() + offsetDays * 86_400_000);
  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone: "Asia/Kolkata",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  }).formatToParts(now);
  const map = Object.fromEntries(parts.map((p) => [p.type, p.value]));
  return `${map.year}-${map.month}-${map.day}`;
}

function requireAuthUid(request) {
  const uid = request.auth?.uid;
  if (!uid) {
    throw new HttpsError("unauthenticated", "Please sign in first.");
  }
  return uid;
}

/**
 * Sends FCM push strictly to the given list of joined user IDs using tokens stored in
 * server-protected `users/{uid}/private/fcm_tokens` (`{ tokens: string[] }`).
 * Automatically prunes unregistered/expired tokens.
 */
async function sendPushToUsers(userIds, title, body, data = {}) {
  const uniqueUids = [...new Set((userIds || []).filter(Boolean))];
  if (uniqueUids.length === 0) return { sent: 0, pruned: 0 };

  const tokenOwners = [];
  const tokenRefsByUid = new Map();
  const docs = await db.getAll(
    ...uniqueUids.map((uid) => db.collection("users").doc(uid).collection("private").doc("fcm_tokens"))
  );

  for (const snap of docs) {
    if (!snap.exists) continue;
    const uid = snap.ref.parent.parent.id;
    const arr = Array.isArray(snap.get("tokens")) ? snap.get("tokens") : [];
    const clean = [...new Set(arr.filter((t) => typeof t === "string" && t.length > 20))];
    if (clean.length === 0) continue;
    tokenRefsByUid.set(uid, snap.ref);
    for (const token of clean) {
      tokenOwners.push({ uid, token });
    }
  }

  if (tokenOwners.length === 0) return { sent: 0, pruned: 0 };

  const stringData = Object.fromEntries(
    Object.entries(data).map(([k, v]) => [String(k), String(v ?? "")])
  );

  let sent = 0;
  let pruned = 0;
  const staleByUid = new Map();
  const messaging = getMessaging();

  for (let i = 0; i < tokenOwners.length; i += 500) {
    const chunk = tokenOwners.slice(i, i + 500);
    const resp = await messaging.sendEachForMulticast({
      tokens: chunk.map((entry) => entry.token),
      notification: { title, body },
      data: stringData,
      android: {
        priority: "high",
        notification: {
          channelId: "velorix_room_unlocks",
          priority: "high",
        },
      },
    });
    sent += resp.successCount;
    resp.responses.forEach((r, idx) => {
      if (r.success) return;
      const code = r.error?.code || "";
      if (
        code === "messaging/registration-token-not-registered" ||
        code === "messaging/invalid-registration-token"
      ) {
        const { uid, token } = chunk[idx];
        if (!staleByUid.has(uid)) staleByUid.set(uid, []);
        staleByUid.get(uid).push(token);
        pruned += 1;
      }
    });
  }

  await Promise.all(
    [...staleByUid.entries()].map(async ([uid, badTokens]) => {
      const ref = tokenRefsByUid.get(uid);
      if (!ref) return;
      await ref.update({
        tokens: FieldValue.arrayRemove(...badTokens),
        updatedAt: FieldValue.serverTimestamp(),
      }).catch(() => {});
    })
  );

  return { sent, pruned };
}

// ─────────────────────────────────────────────────────────────────────────────
// 1. Atomic Server-Side Tournament Join (zero race condition / zero balance tamper)
// ─────────────────────────────────────────────────────────────────────────────

exports.joinTournamentSecure = onCall({ region: REGION }, async (request) => {
  const uid = requireAuthUid(request);
  const tournamentId = String(request.data?.tournamentId || "").trim();
  const inGameName = String(request.data?.inGameName || "").trim().slice(0, 40);
  const freeFireId = String(request.data?.freeFireId || "").trim().slice(0, 32);
  const preferredSlotRaw = request.data?.preferredSlot;
  const preferredSlot = Number.isInteger(preferredSlotRaw) ? preferredSlotRaw : null;

  if (!tournamentId) {
    throw new HttpsError("invalid-argument", "Tournament ID is required.");
  }
  if (!inGameName) {
    throw new HttpsError("invalid-argument", "Enter your In-Game Name (IGN).");
  }

  const tourneyRef = db.collection("tournaments").doc(tournamentId);
  const participantsCol = tourneyRef.collection("participants");
  const partRef = participantsCol.doc(uid);
  const userRef = db.collection("users").doc(uid);
  const txRef = db.collection("transactions").doc();
  const notifRef = db.collection("notifications").doc();

  return await db.runTransaction(async (txn) => {
    const [tSnap, uSnap, pSnap, allPartsSnap] = await Promise.all([
      txn.get(tourneyRef),
      txn.get(userRef),
      txn.get(partRef),
      txn.get(participantsCol),
    ]);

    if (!tSnap.exists) {
      throw new HttpsError("not-found", "Tournament not found.");
    }
    if (!uSnap.exists) {
      throw new HttpsError("failed-precondition", "Player profile not initialized.");
    }
    if (uSnap.get("banned") === true) {
      throw new HttpsError("permission-denied", "Your account is restricted from joining matches.");
    }
    if (uSnap.get("suspended") === true) {
      throw new HttpsError("permission-denied", "Joining matches is paused while your account is suspended.");
    }
    const stateName = String(uSnap.get("state") || "").trim();
    const entryFee = round2(tSnap.get("entryFee") || 0);
    if (entryFee > 0 && RESTRICTED_STATES.has(stateName.toLowerCase())) {
      throw new HttpsError(
        "permission-denied",
        `Paid contests are restricted in ${stateName} under state law.`
      );
    }
    const coolingOffUntil = Number(uSnap.get("coolingOffUntil") || 0);
    if (coolingOffUntil > Date.now()) {
      throw new HttpsError("failed-precondition", "Your cooling-off period is active.");
    }
    if (pSnap.exists) {
      throw new HttpsError("already-exists", "You have already joined this tournament.");
    }

    const status = String(tSnap.get("status") || "UPCOMING").toUpperCase();
    if (status !== "UPCOMING") {
      throw new HttpsError("failed-precondition", "Registration for this lobby is closed.");
    }

    const maxSlots = Math.max(2, Number(tSnap.get("maxSlots") || 48));
    const takenSlots = new Set();
    allPartsSnap.forEach((doc) => {
      const s = Number(doc.get("slotNumber"));
      if (Number.isInteger(s) && s >= 1) takenSlots.add(s);
    });

    if (takenSlots.size >= maxSlots) {
      throw new HttpsError("resource-exhausted", "Lobby is full.");
    }

    let chosenSlot = null;
    if (preferredSlot !== null && preferredSlot >= 1 && preferredSlot <= maxSlots && !takenSlots.has(preferredSlot)) {
      chosenSlot = preferredSlot;
    } else {
      for (let i = 1; i <= maxSlots; i += 1) {
        if (!takenSlots.has(i)) {
          chosenSlot = i;
          break;
        }
      }
    }
    if (chosenSlot === null) {
      throw new HttpsError("resource-exhausted", "No open slots remain.");
    }

    const bal = round2(uSnap.get("balance") || 0);
    const winBal = round2(uSnap.get("winningBalance") || 0);
    const bonusBal = round2(uSnap.get("bonusBalance") || 0);
    const matchesPlayed = Number(uSnap.get("matchesPlayed") || 0);

    const maxBonusUse = round2(entryFee * MAX_BONUS_FEE_RATIO);
    const bonusUsed = round2(Math.min(bonusBal, maxBonusUse));
    let remaining = round2(entryFee - bonusUsed);
    const depositUsed = round2(Math.min(bal, remaining));
    remaining = round2(remaining - depositUsed);
    const winningUsed = round2(Math.min(winBal, remaining));
    remaining = round2(remaining - winningUsed);

    if (remaining > 0.009) {
      throw new HttpsError("failed-precondition", "Insufficient VT balance. Add funds in Wallet to join.");
    }

    const nextFilled = takenSlots.size + 1;
    const title = String(tSnap.get("title") || "Tournament").slice(0, 100);
    const username = String(uSnap.get("username") || inGameName).slice(0, 60);

    txn.update(tourneyRef, {
      filledSlots: nextFilled,
      updatedAt: FieldValue.serverTimestamp(),
    });
    txn.set(partRef, {
      userId: uid,
      username,
      inGameName,
      freeFireId,
      slotNumber: chosenSlot,
      kills: 0,
      rank: 0,
      prizeWon: 0.0,
      checkedIn: false,
      verified: false,
      feePaid: entryFee,
      depositUsed,
      winningUsed,
      bonusUsed,
      joinedAt: FieldValue.serverTimestamp(),
    });
    txn.update(userRef, {
      balance: round2(Math.max(0, bal - depositUsed)),
      winningBalance: round2(Math.max(0, winBal - winningUsed)),
      bonusBalance: round2(Math.max(0, bonusBal - bonusUsed)),
      matchesPlayed: matchesPlayed + 1,
      inGameName,
      freeFireId,
      updatedAt: FieldValue.serverTimestamp(),
    });

    if (entryFee > 0) {
      txn.set(txRef, {
        userId: uid,
        type: "ENTRY_FEE",
        amount: entryFee,
        status: "COMPLETED",
        title: `Entry: ${title}`,
        referenceId: tournamentId,
        utrNumber: "",
        createdAt: FieldValue.serverTimestamp(),
      });
    }

    txn.set(notifRef, {
      userId: uid,
      isBroadcast: false,
      type: "MATCH_JOINED",
      title: `Slot #${chosenSlot} Confirmed`,
      body: `You're locked into ${title}. Room ID & Password unlock exclusively for joined players before start.`,
      actionRoute: `TOURNAMENT:${tournamentId}`,
      createdAt: FieldValue.serverTimestamp(),
    });

    return {
      slotNumber: chosenSlot,
      filledSlots: nextFilled,
      entryFee,
      transactionId: entryFee > 0 ? txRef.id : `FREE-${tournamentId}`,
    };
  });
});

// ─────────────────────────────────────────────────────────────────────────────
// 2. Atomic Leave & Refund (only before lobby locks / room credentials unlock)
// ─────────────────────────────────────────────────────────────────────────────

exports.leaveTournamentSecure = onCall({ region: REGION }, async (request) => {
  const uid = requireAuthUid(request);
  const tournamentId = String(request.data?.tournamentId || "").trim();
  if (!tournamentId) {
    throw new HttpsError("invalid-argument", "Tournament ID is required.");
  }

  const tourneyRef = db.collection("tournaments").doc(tournamentId);
  const partRef = tourneyRef.collection("participants").doc(uid);
  const userRef = db.collection("users").doc(uid);
  const roomCredSnap = await tourneyRef.collection("room_credentials").limit(1).get();
  if (!roomCredSnap.empty) {
    throw new HttpsError("failed-precondition", "Cannot leave after Room ID & Password are published.");
  }

  const txRef = db.collection("transactions").doc();

  return await db.runTransaction(async (txn) => {
    const [tSnap, pSnap, uSnap] = await Promise.all([
      txn.get(tourneyRef),
      txn.get(partRef),
      txn.get(userRef),
    ]);
    if (!tSnap.exists || !pSnap.exists || !uSnap.exists) {
      throw new HttpsError("not-found", "Enrollment record not found.");
    }
    const status = String(tSnap.get("status") || "UPCOMING").toUpperCase();
    if (status !== "UPCOMING") {
      throw new HttpsError("failed-precondition", "Cannot leave a locked or completed match.");
    }

    const depositRefund = round2(pSnap.get("depositUsed") || 0);
    const winningRefund = round2(pSnap.get("winningUsed") || 0);
    const bonusRefund = round2(pSnap.get("bonusUsed") || 0);
    const totalRefund = round2(depositRefund + winningRefund + bonusRefund);

    const bal = round2(uSnap.get("balance") || 0);
    const winBal = round2(uSnap.get("winningBalance") || 0);
    const bonusBal = round2(uSnap.get("bonusBalance") || 0);
    const matchesPlayed = Number(uSnap.get("matchesPlayed") || 0);
    const filledSlots = Number(tSnap.get("filledSlots") || 1);

    txn.delete(partRef);
    txn.update(tourneyRef, {
      filledSlots: Math.max(0, filledSlots - 1),
      updatedAt: FieldValue.serverTimestamp(),
    });
    txn.update(userRef, {
      balance: round2(bal + depositRefund),
      winningBalance: round2(winBal + winningRefund),
      bonusBalance: round2(bonusBal + bonusRefund),
      matchesPlayed: Math.max(0, matchesPlayed - 1),
      updatedAt: FieldValue.serverTimestamp(),
    });
    if (totalRefund > 0) {
      txn.set(txRef, {
        userId: uid,
        type: "REFUND",
        amount: totalRefund,
        status: "COMPLETED",
        title: `Refund: ${String(tSnap.get("title") || "Tournament").slice(0, 90)}`,
        referenceId: tournamentId,
        utrNumber: "",
        createdAt: FieldValue.serverTimestamp(),
      });
    }

    return { refunded: totalRefund };
  });
});

// ─────────────────────────────────────────────────────────────────────────────
// 3. Daily Check-In (server IST clock — zero double-claim / spam exploit)
// ─────────────────────────────────────────────────────────────────────────────

exports.claimDailyCheckInSecure = onCall({ region: REGION }, async (request) => {
  const uid = requireAuthUid(request);
  const todayKey = getIstDateKey(0);
  const yesterdayKey = getIstDateKey(-1);

  const userRef = db.collection("users").doc(uid);
  const txRef = db.collection("transactions").doc();

  return await db.runTransaction(async (txn) => {
    const uSnap = await txn.get(userRef);
    if (!uSnap.exists) {
      throw new HttpsError("failed-precondition", "Player profile not initialized.");
    }
    const lastClaim = String(uSnap.get("lastLoginClaimDate") || "");
    if (lastClaim === todayKey) {
      throw new HttpsError("already-exists", "Today's check-in reward is already claimed.");
    }
    const prevStreak = Number(uSnap.get("loginStreak") || 0);
    const nextStreak = lastClaim === yesterdayKey ? Math.min(prevStreak + 1, 365) : 1;
    const currTokens = Number(uSnap.get("tokens") || 0);

    txn.update(userRef, {
      tokens: currTokens + DAILY_CHECKIN_TOKENS,
      loginStreak: nextStreak,
      lastLoginClaimDate: todayKey,
      updatedAt: FieldValue.serverTimestamp(),
    });
    txn.set(txRef, {
      userId: uid,
      type: "DAILY_REWARD",
      amount: DAILY_CHECKIN_TOKENS,
      status: "COMPLETED",
      title: `Daily Check-In (+${DAILY_CHECKIN_TOKENS} Tokens · ${nextStreak}d Streak)`,
      referenceId: todayKey,
      utrNumber: "",
      createdAt: FieldValue.serverTimestamp(),
    });

    return { rewardTokens: DAILY_CHECKIN_TOKENS, streak: nextStreak, dateKey: todayKey };
  });
});

// ─────────────────────────────────────────────────────────────────────────────
// 4. Token Conversion (server-validated integer multiples of 10)
// ─────────────────────────────────────────────────────────────────────────────

exports.convertTokensSecure = onCall({ region: REGION }, async (request) => {
  const uid = requireAuthUid(request);
  const amount = Number(request.data?.tokens);
  if (!Number.isInteger(amount) || amount < TOKENS_PER_VT_BONUS || amount % TOKENS_PER_VT_BONUS !== 0) {
    throw new HttpsError("invalid-argument", "Convert in multiples of 10 tokens (10 Tokens = 1 VT Bonus).");
  }
  const bonusCredit = round2(amount / TOKENS_PER_VT_BONUS);
  const userRef = db.collection("users").doc(uid);
  const txRef = db.collection("transactions").doc();

  return await db.runTransaction(async (txn) => {
    const uSnap = await txn.get(userRef);
    if (!uSnap.exists) throw new HttpsError("failed-precondition", "Profile not found.");
    const currTokens = Number(uSnap.get("tokens") || 0);
    if (currTokens < amount) {
      throw new HttpsError("failed-precondition", "Not enough tokens.");
    }
    const currBonus = round2(uSnap.get("bonusBalance") || 0);
    txn.update(userRef, {
      tokens: currTokens - amount,
      bonusBalance: round2(currBonus + bonusCredit),
      updatedAt: FieldValue.serverTimestamp(),
    });
    txn.set(txRef, {
      userId: uid,
      type: "TOKEN_CONVERSION",
      amount: bonusCredit,
      status: "COMPLETED",
      title: `Converted ${amount} Tokens -> ${bonusCredit.toFixed(1)} VT Bonus`,
      referenceId: `TOK-${amount}`,
      utrNumber: "",
      createdAt: FieldValue.serverTimestamp(),
    });
    return { bonusCredit };
  });
});

// ─────────────────────────────────────────────────────────────────────────────
// 5. Withdrawal Request (atomic server-side debit + UPI validation)
// ─────────────────────────────────────────────────────────────────────────────

exports.requestWithdrawalSecure = onCall({ region: REGION }, async (request) => {
  const uid = requireAuthUid(request);
  const amount = round2(request.data?.amount);
  const upiId = String(request.data?.upiId || "").trim().slice(0, 80);

  if (!Number.isFinite(amount) || amount < 50 || amount > 10000) {
    throw new HttpsError("invalid-argument", "Withdrawals must be between 50 VT and 10,000 VT.");
  }
  if (!UPI_REGEX.test(upiId)) {
    throw new HttpsError("invalid-argument", "Enter a valid UPI ID (e.g. name@upi).");
  }

  const userRef = db.collection("users").doc(uid);
  const reqRef = db.collection("withdrawal_requests").doc();
  const txRef = db.collection("transactions").doc();

  return await db.runTransaction(async (txn) => {
    const uSnap = await txn.get(userRef);
    if (!uSnap.exists) throw new HttpsError("failed-precondition", "Profile not found.");
    if (uSnap.get("banned") === true) {
      throw new HttpsError("permission-denied", "Your account is restricted from withdrawing.");
    }
    if (uSnap.get("suspended") === true) {
      throw new HttpsError("permission-denied", "Withdrawals are paused while your account is suspended.");
    }
    const winBal = round2(uSnap.get("winningBalance") || 0);
    if (winBal < amount) {
      throw new HttpsError("failed-precondition", `Insufficient Winnings Balance (${winBal} VT available).`);
    }
    txn.update(userRef, {
      winningBalance: round2(winBal - amount),
      upiId,
      updatedAt: FieldValue.serverTimestamp(),
    });
    txn.set(reqRef, {
      userId: uid,
      amount,
      upiId,
      status: "PENDING",
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });
    txn.set(txRef, {
      userId: uid,
      type: "WITHDRAWAL",
      amount,
      status: "PENDING",
      title: `UPI Payout to ${upiId}`,
      referenceId: reqRef.id,
      utrNumber: "",
      createdAt: FieldValue.serverTimestamp(),
    });
    return { requestId: reqRef.id, transactionId: txRef.id, amount, upiId };
  });
});

// ─────────────────────────────────────────────────────────────────────────────
// 6. Complete Account Deletion (Firestore + Subcollections + Firebase Auth)
// ─────────────────────────────────────────────────────────────────────────────

exports.deleteUserAccountSecure = onCall({ region: REGION }, async (request) => {
  const uid = requireAuthUid(request);
  const pendingWithdrawals = await db
    .collection("withdrawal_requests")
    .where("userId", "==", uid)
    .where("status", "==", "PENDING")
    .limit(1)
    .get();
  if (!pendingWithdrawals.empty) {
    throw new HttpsError(
      "failed-precondition",
      "You have a pending withdrawal request. Wait for settlement before deleting your account."
    );
  }

  const userRef = db.collection("users").doc(uid);
  const [alertsSnap, privateSnap] = await Promise.all([
    userRef.collection("alerts").get(),
    userRef.collection("private").get(),
  ]);

  const batch = db.batch();
  alertsSnap.forEach((doc) => batch.delete(doc.ref));
  privateSnap.forEach((doc) => batch.delete(doc.ref));
  batch.delete(userRef);
  await batch.commit();

  await admin.auth().deleteUser(uid);
  return { deleted: true };
});

// ─────────────────────────────────────────────────────────────────────────────
// 7. STRICT JOINED-ONLY Room ID & Password Notification Trigger
// ─────────────────────────────────────────────────────────────────────────────

exports.onRoomCredentialsPublished = onDocumentWritten(
  {
    document: "tournaments/{matchId}/room_credentials/{credId}",
    database: DATABASE_ID,
    region: REGION,
  },
  async (event) => {
    const after = event.data?.after;
    if (!after || !after.exists) return;

    const creds = after.data() || {};
    const roomId = String(creds.roomId || "").trim();
    const roomPassword = String(creds.roomPassword || "").trim();
    if (!roomId) return;

    const before = event.data?.before?.exists ? event.data.before.data() : null;
    if (before && String(before.roomId || "").trim() === roomId && String(before.roomPassword || "").trim() === roomPassword) {
      return; // No actual credential change; avoid duplicate spam
    }

    const matchId = event.params.matchId;
    const tourneyRef = db.collection("tournaments").doc(matchId);
    const [tSnap, partsSnap] = await Promise.all([
      tourneyRef.get(),
      tourneyRef.collection("participants").get(),
    ]);

    if (partsSnap.empty) return;

    const title = String(tSnap.get("title") || "Tournament Match").slice(0, 80);
    const joinedUids = partsSnap.docs.map((doc) => doc.id);

    // Write personal in-app notification strictly for joined participants
    const bodyText = `Room ID: ${roomId} · Pass: ${roomPassword || "OPEN"}. Tap to open Match Pass.`;
    for (let i = 0; i < joinedUids.length; i += 400) {
      const batch = db.batch();
      for (const uid of joinedUids.slice(i, i + 400)) {
        const ref = db.collection("notifications").doc();
        batch.set(ref, {
          userId: uid,
          isBroadcast: false,
          type: "ROOM_REVEAL",
          title: `Room Live · ${title}`,
          body: bodyText,
          actionRoute: `TOURNAMENT:${matchId}`,
          createdAt: FieldValue.serverTimestamp(),
        });
      }
      await batch.commit();
    }

    // Send high-priority FCM push strictly to joined participants (non-joined never notified)
    await sendPushToUsers(
      joinedUids,
      `Room Live · ${title}`,
      bodyText,
      {
        type: "ROOM_REVEAL",
        tournamentId: matchId,
        actionRoute: `TOURNAMENT:${matchId}`,
      }
    );
  }
);

// ─────────────────────────────────────────────────────────────────────────────
// 8. Bracket Readiness Trigger (locks lobby when full & notifies joined players)
// ─────────────────────────────────────────────────────────────────────────────

exports.onParticipantJoinedBracketNotice = onDocumentCreated(
  {
    document: "tournaments/{matchId}/participants/{participantId}",
    database: DATABASE_ID,
    region: REGION,
  },
  async (event) => {
    const matchId = event.params.matchId;
    const tourneyRef = db.collection("tournaments").doc(matchId);
    const lockResult = await db.runTransaction(async (txn) => {
      const [tSnap, partsSnap] = await Promise.all([
        txn.get(tourneyRef),
        txn.get(tourneyRef.collection("participants")),
      ]);
      if (!tSnap.exists) return null;

      const maxSlots = Number(tSnap.get("maxSlots") || 48);
      const status = String(tSnap.get("status") || "UPCOMING").toUpperCase();
      if (status !== "UPCOMING" || partsSnap.size < maxSlots) return null;

      txn.update(tourneyRef, {
        status: "LOBBY_LOCKED",
        filledSlots: partsSnap.size,
        updatedAt: FieldValue.serverTimestamp(),
      });
      return {
        title: String(tSnap.get("title") || "Tournament").slice(0, 80),
        joinedUids: partsSnap.docs.map((doc) => doc.id),
      };
    });

    if (!lockResult) return;

    await sendPushToUsers(
      lockResult.joinedUids,
      `Lobby Full · ${lockResult.title}`,
      "All slots are filled! Room ID & Password will be sent here before match start.",
      {
        type: "LOBBY_LOCKED",
        tournamentId: matchId,
        actionRoute: `TOURNAMENT:${matchId}`,
      }
    );
  }
);
