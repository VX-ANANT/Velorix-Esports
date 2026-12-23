const crypto = require("crypto");
const { onRequest, onCall, HttpsError } = require("firebase-functions/v2/https");
const {
  onDocumentWritten,
  onDocumentCreated,
  onDocumentUpdated,
} = require("firebase-functions/v2/firestore");
const { onSchedule } = require("firebase-functions/v2/scheduler");
const admin = require("firebase-admin");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");

admin.initializeApp();

const DATABASE_ID = "ai-studio-android-velorixt-44205b64-b2ad-4a79-9df2-675b470d5c36";
const REGION = "asia-south1";
const ADMIN_EMAIL = "anantisback47@gmail.com";
const TOPIC_ALL_PLAYERS = "velorix_all_players";
const TOPIC_HOURLY_INVITES = "velorix_hourly_invites";

const CHANNEL_ROOM_UNLOCKS = "velorix_room_unlocks";
const CHANNEL_ARENA_INVITES = "velorix_arena_invites";
const CHANNEL_UPDATES = "velorix_updates";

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

const HOURLY_INVITE_TEMPLATES = [
  {
    title: "🔥 Ready to Drop In, Champion?",
    body: "Fresh scrims & prize lobbies are open right now. Lock your squad slot before it fills up!",
    actionLabel: "Play Now",
    actionRoute: "MATCHES",
  },
  {
    title: "🏆 Your Next Booyah Starts Now",
    body: "Top players are already queuing for today's arenas. Jump in, rack up kills, and climb the leaderboard.",
    actionLabel: "Browse Matches",
    actionRoute: "MATCHES",
  },
  {
    title: "⚡ Daily Combat Tokens Waiting!",
    body: "Keep your streak alive! Check in now to grab free tokens and convert them into Bonus VT.",
    actionLabel: "Claim Bonus",
    actionRoute: "MISSIONS",
  },
  {
    title: "🎯 Clutch Time on VeloRix",
    body: "Solo, Duo & Squad custom rooms are live. Pick your favourite slot number and dominate the drop.",
    actionLabel: "Pick a Slot",
    actionRoute: "MATCHES",
  },
  {
    title: "💰 Prize Pool Action Is Heating Up",
    body: "Real skill-based arenas with instant ledger receipts and Room ID alerts for joined players only.",
    actionLabel: "Join Arena",
    actionRoute: "MATCHES",
  },
  {
    title: "🚀 Don't Miss This Hour's Lobby",
    body: "One match can change your season rank. Open VeloRix and check who's already locked in!",
    actionLabel: "Open App",
    actionRoute: "HOME",
  },
  {
    title: "👑 Leaderboard Movers Wanted",
    body: "Think you've got the sharpest aim today? Drop into a verified custom match and prove it.",
    actionLabel: "Play Match",
    actionRoute: "MATCHES",
  },
  {
    title: "🎮 Quick Scrim Break?",
    body: "Got 15 minutes? Jump into a fast-action clash and earn kills bounty plus podium VT rewards.",
    actionLabel: "Enter Lobby",
    actionRoute: "MATCHES",
  },
  {
    title: "⚔️ Slots Are Disappearing Fast",
    body: "Verified players are filling lobbies every hour. Reserve your seat before Room ID drops!",
    actionLabel: "Grab Slot",
    actionRoute: "MATCHES",
  },
  {
    title: "💎 Upgrade Your Season Stats",
    body: "Every confirmed kill and podium finish adds to your esports passport & automatic Victory Card.",
    actionLabel: "Play Now",
    actionRoute: "MATCHES",
  },
  {
    title: "🛡️ Fair Play Arena Is Open",
    body: "Zero emulators. Zero teaming. Pure skill. Step into VeloRix and compete for the crown!",
    actionLabel: "Compete Now",
    actionRoute: "MATCHES",
  },
  {
    title: "🔔 Prime Squad Hours on VeloRix",
    body: "Grab your duo or go solo — live custom rooms are waiting for their next champion.",
    actionLabel: "View Rooms",
    actionRoute: "MATCHES",
  },
];

// ─────────────────────────────────────────────────────────────────────────────
// Helpers
// ─────────────────────────────────────────────────────────────────────────────

function round2(n) {
  return Math.round(Number(n || 0) * 100) / 100;
}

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

function getIstHour() {
  const parts = new Intl.DateTimeFormat("en-US", {
    timeZone: "Asia/Kolkata",
    hour: "2-digit",
    hour12: false,
  }).formatToParts(new Date());
  const hourStr = parts.find((p) => p.type === "hour")?.value || "12";
  const parsed = parseInt(hourStr, 10);
  return Number.isFinite(parsed) ? parsed % 24 : 12;
}

function requireAuthUid(request) {
  const uid = request.auth?.uid;
  if (!uid) {
    throw new HttpsError("unauthenticated", "Please sign in first.");
  }
  return uid;
}

async function requireAdmin(request) {
  const uid = requireAuthUid(request);
  const email = String(request.auth?.token?.email || "").toLowerCase();
  const emailVerified = request.auth?.token?.email_verified === true;
  if (email === ADMIN_EMAIL && emailVerified) {
    return uid;
  }
  const uSnap = await db.collection("users").doc(uid).get();
  if (uSnap.exists && String(uSnap.get("role") || "").toUpperCase() === "ADMIN") {
    return uid;
  }
  throw new HttpsError("permission-denied", "Admin privileges required.");
}

function isParticipantEligibleForRoom(participantData, entryFee) {
  if (!participantData) return false;
  if (participantData.paid === false) return false;
  const paymentStatus = String(participantData.paymentStatus || "").toUpperCase();
  if (paymentStatus === "REFUNDED" || paymentStatus === "UNPAID" || paymentStatus === "FAILED") {
    return false;
  }
  if (Number(entryFee || 0) > 0 && participantData.paid === undefined && participantData.feePaid !== undefined) {
    return Number(participantData.feePaid) > 0;
  }
  return true;
}

function normalizeImageUrl(raw) {
  const s = String(raw || "").trim();
  return s.startsWith("https://") ? s : "";
}

function toStringData(obj = {}) {
  return Object.fromEntries(
    Object.entries(obj).map(([k, v]) => [String(k), String(v ?? "")])
  );
}

/**
 * Sends FCM push strictly to the given list of user IDs using tokens stored in
 * `users/{uid}/private/fcm_tokens` (`{ tokens: string[] }`).
 * Automatically prunes unregistered/expired tokens.
 */
async function sendPushToUsers(userIds, title, body, data = {}, options = {}) {
  const uniqueUids = [...new Set((userIds || []).filter(Boolean))];
  if (uniqueUids.length === 0) return { sent: 0, pruned: 0 };

  const channelId = options.channelId || CHANNEL_ROOM_UNLOCKS;
  const imageUrl = normalizeImageUrl(options.imageUrl || data.imageUrl || "");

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

  const stringData = toStringData({
    title,
    body,
    channelId,
    imageUrl,
    ...data,
  });

  let sent = 0;
  let pruned = 0;
  const staleByUid = new Map();
  const messaging = getMessaging();

  for (let i = 0; i < tokenOwners.length; i += 500) {
    const chunk = tokenOwners.slice(i, i + 500);
    const resp = await messaging.sendEachForMulticast({
      tokens: chunk.map((entry) => entry.token),
      notification: {
        title,
        body,
        ...(imageUrl ? { imageUrl } : {}),
      },
      data: stringData,
      android: {
        priority: "high",
        notification: {
          channelId,
          priority: "high",
          ...(imageUrl ? { imageUrl } : {}),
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

/**
 * Sends a rich FCM push to a topic (e.g., `velorix_hourly_invites`, `velorix_all_players`).
 */
async function sendTopicPush(topic, title, body, data = {}, options = {}) {
  const channelId = options.channelId || CHANNEL_ARENA_INVITES;
  const imageUrl = normalizeImageUrl(options.imageUrl || data.imageUrl || "");
  const ttlMs = Number(options.ttlMs || 3_600_000);

  const stringData = toStringData({
    title,
    body,
    channelId,
    imageUrl,
    ...data,
  });

  const messageId = await getMessaging().send({
    topic,
    notification: {
      title,
      body,
      ...(imageUrl ? { imageUrl } : {}),
    },
    data: stringData,
    android: {
      priority: "high",
      ttl: ttlMs,
      notification: {
        channelId,
        priority: "high",
        ...(imageUrl ? { imageUrl } : {}),
      },
    },
  });
  return { messageId };
}

async function writePersonalNotification(uid, payload) {
  const docId = payload.dedupeKey ? String(payload.dedupeKey).replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 120) : null;
  const ref = docId
    ? db.collection("notifications").doc(docId)
    : db.collection("notifications").doc();
  const data = {
    userId: uid,
    isBroadcast: false,
    type: String(payload.type || "SYSTEM"),
    title: String(payload.title || "VeloRix Update").slice(0, 120),
    body: String(payload.body || "").slice(0, 500),
    actionRoute: String(payload.actionRoute || "HOME").slice(0, 120),
    createdAt: FieldValue.serverTimestamp(),
  };
  if (docId) {
    await ref.set(data, { merge: true });
  } else {
    await ref.set(data);
  }
  return ref.id;
}

function buildHourlyInvitePayload(openTournaments) {
  const istHour = getIstHour();
  const dayBucket = Math.floor(Date.now() / 3_600_000);
  const template = HOURLY_INVITE_TEMPLATES[dayBucket % HOURLY_INVITE_TEMPLATES.length];

  const timeTag =
    istHour >= 5 && istHour < 12
      ? "Morning Warm-Up"
      : istHour >= 12 && istHour < 17
        ? "Afternoon Clash"
        : istHour >= 17 && istHour < 22
          ? "Prime Arena Hours"
          : "Late-Night Grind";

  if (Array.isArray(openTournaments) && openTournaments.length > 0) {
    const pick = openTournaments[dayBucket % openTournaments.length];
    const maxSlots = Math.max(2, Number(pick.maxSlots || 48));
    const filled = Math.max(0, Number(pick.filledSlots || 0));
    const left = Math.max(0, maxSlots - filled);
    const fee = round2(pick.entryFee || 0);
    const prize = round2(pick.prizePool || 0);
    const feeLabel = fee > 0 ? `Entry ${fee} VT` : "FREE Entry";
    const titlePrefix = left <= 8 ? "⏳ Final Slots!" : "🔥 Live Lobby Open!";
    return {
      title: `${titlePrefix} ${String(pick.title || "Custom Arena").slice(0, 56)}`,
      body: `${timeTag} · Prize ${prize} VT · ${feeLabel} · ${left} slot${left === 1 ? "" : "s"} left. Tap to drop in!`,
      actionRoute: `TOURNAMENT:${pick.id}`,
      actionLabel: "Join Slot",
      secondaryAction: "MUTE_INVITES",
      tournamentId: pick.id,
      imageUrl: normalizeImageUrl(pick.bannerUrl),
      type: "HOURLY_INVITE",
      slotIndex: dayBucket % 24,
    };
  }

  return {
    title: template.title,
    body: `${timeTag} — ${template.body}`,
    actionRoute: template.actionRoute,
    actionLabel: template.actionLabel,
    secondaryAction: "MUTE_INVITES",
    tournamentId: "",
    imageUrl: "",
    type: "HOURLY_INVITE",
    slotIndex: dayBucket % 24,
  };
}

function getRankOrdinal(rank) {
  const n = Number(rank || 0);
  if (n % 100 >= 11 && n % 100 <= 13) return `#${n}`;
  return `#${n}`;
}

// ─────────────────────────────────────────────────────────────────────────────
// 0. MacroDroid UPI Auto-Credit Webhook (enhanced with in-app + FCM alert)
// ─────────────────────────────────────────────────────────────────────────────

exports.macrodroidPaymentWebhook = onRequest(
  { region: REGION, secrets: ["VELORIX_BANK_WEBHOOK_SECRET"] },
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

    let creditedAmount = 0;
    await db.runTransaction(async (txn) => {
      const freshOrder = await txn.get(orderDoc.ref);
      if (!freshOrder.exists || freshOrder.get("status") === "COMPLETED") return;

      const userRef = db.collection("users").doc(orderData.userId);
      const userSnap = await txn.get(userRef);
      const currBalance = Number(userSnap.get("balance") || 0);
      const creditVt = round2(orderData.baseAmount || 0);
      creditedAmount = creditVt;

      txn.update(orderDoc.ref, {
        status: "COMPLETED",
        utrNumber: parsed.utrNumber || orderData.utrNumber || "",
        updatedAt: FieldValue.serverTimestamp(),
      });
      txn.update(userRef, {
        balance: round2(currBalance + creditVt),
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

    if (creditedAmount > 0) {
      const title = `Deposit Verified · +${creditedAmount} VT`;
      const body = `Order ${orderData.orderCode} has been auto-verified and added to your Deposit Wallet.`;
      await writePersonalNotification(orderData.userId, {
        dedupeKey: `dep_${orderDoc.id}`,
        type: "WALLET",
        title,
        body,
        actionRoute: "WALLET",
      });
      await sendPushToUsers(
        [orderData.userId],
        title,
        body,
        { type: "WALLET", actionRoute: "WALLET", actionLabel: "Open Wallet" },
        { channelId: CHANNEL_UPDATES }
      );
    }

    res.status(200).json({ status: "credited", orderCode: orderData.orderCode, amount: orderData.baseAmount });
  }
);

// ─────────────────────────────────────────────────────────────────────────────
// 1. Atomic Server-Side Tournament Join (marks paid=true & paymentStatus=PAID|FREE)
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
      paid: true,
      paymentStatus: entryFee > 0 ? "PAID" : "FREE",
      resultFinalized: false,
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
      body: `You're locked into ${title}. Room ID & Password will unlock exclusively for joined & paid players before start.`,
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
// 2. Atomic Leave & Refund (only before room credentials unlock)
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
// 3. Daily Check-In (server IST clock)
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
// 4. Token Conversion (10 Tokens = 1 VT Bonus)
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
// 5. Withdrawal Request (atomic server-side debit)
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
// 6. Complete Account Deletion (DPDP Act 2023)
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
// 7. Admin Atomic Match Finalization & Prize Distribution + Winner Notifications
// ─────────────────────────────────────────────────────────────────────────────

exports.finalizeMatchAndDistributePrizes = onCall({ region: REGION }, async (request) => {
  await requireAdmin(request);
  const tournamentId = String(request.data?.tournamentId || "").trim();
  const rawResults = Array.isArray(request.data?.results) ? request.data.results : [];

  if (!tournamentId) {
    throw new HttpsError("invalid-argument", "tournamentId is required.");
  }
  if (rawResults.length === 0) {
    throw new HttpsError("invalid-argument", "Provide at least one participant result.");
  }

  const tourneyRef = db.collection("tournaments").doc(tournamentId);
  const notifyQueue = [];

  const summary = await db.runTransaction(async (txn) => {
    const tSnap = await txn.get(tourneyRef);
    if (!tSnap.exists) {
      throw new HttpsError("not-found", "Tournament not found.");
    }
    if (tSnap.get("prizesDistributed") === true) {
      throw new HttpsError("already-exists", "Prizes have already been distributed for this match.");
    }

    const title = String(tSnap.get("title") || "Tournament Match").slice(0, 90);
    const game = String(tSnap.get("game") || "Free Fire Max").slice(0, 40);
    const rank1Prize = round2(tSnap.get("rank1Prize") || 0);
    const rank2Prize = round2(tSnap.get("rank2Prize") || 0);
    const rank3Prize = round2(tSnap.get("rank3Prize") || 0);
    const rank4To10Prize = round2(tSnap.get("rank4To10Prize") || 0);
    const killBounty = round2(tSnap.get("killBounty") || 0);
    const prizePool = round2(tSnap.get("prizePool") || 0);

    const parsed = rawResults
      .map((item) => ({
        userId: String(item?.userId || "").trim(),
        rank: Math.max(0, parseInt(item?.rank, 10) || 0),
        kills: Math.max(0, parseInt(item?.kills, 10) || 0),
        prizeOverride: item?.prizeWon !== undefined && item?.prizeWon !== null ? round2(item.prizeWon) : null,
      }))
      .filter((r) => r.userId.length > 0);

    const partRefs = parsed.map((r) => tourneyRef.collection("participants").doc(r.userId));
    const userRefs = parsed.map((r) => db.collection("users").doc(r.userId));
    const lbRefs = parsed.map((r) => db.collection("leaderboard").doc(r.userId));

    const [partSnaps, userSnaps, lbSnaps] = await Promise.all([
      Promise.all(partRefs.map((ref) => txn.get(ref))),
      Promise.all(userRefs.map((ref) => txn.get(ref))),
      Promise.all(lbRefs.map((ref) => txn.get(ref))),
    ]);

    let totalPaid = 0;
    let settledCount = 0;

    parsed.forEach((entry, idx) => {
      const pSnap = partSnaps[idx];
      const uSnap = userSnaps[idx];
      const lbSnap = lbSnaps[idx];
      if (!pSnap.exists || !uSnap.exists) return;

      const baseRankPrize =
        entry.rank === 1
          ? rank1Prize
          : entry.rank === 2
            ? rank2Prize
            : entry.rank === 3
              ? rank3Prize
              : entry.rank >= 4 && entry.rank <= 10
                ? rank4To10Prize
                : 0;
      const computedPrize = round2(baseRankPrize + entry.kills * killBounty);
      const maxCap = prizePool > 0 ? round2(prizePool * 2) : 100_000;
      const finalPrize = entry.prizeOverride !== null
        ? round2(Math.max(0, Math.min(entry.prizeOverride, maxCap)))
        : computedPrize;

      const currWinBal = round2(uSnap.get("winningBalance") || 0);
      const currKills = Number(uSnap.get("totalKills") || 0);
      const currWins = Number(uSnap.get("totalWins") || 0);
      const username = String(uSnap.get("username") || pSnap.get("inGameName") || "Player").slice(0, 60);

      txn.update(partRefs[idx], {
        rank: entry.rank,
        kills: entry.kills,
        prizeWon: finalPrize,
        resultFinalized: true,
        resultFinalizedAt: FieldValue.serverTimestamp(),
      });

      txn.update(userRefs[idx], {
        winningBalance: round2(currWinBal + finalPrize),
        totalKills: currKills + entry.kills,
        totalWins: entry.rank === 1 ? currWins + 1 : currWins,
        updatedAt: FieldValue.serverTimestamp(),
      });

      if (finalPrize > 0) {
        const txRef = db.collection("transactions").doc();
        txn.set(txRef, {
          userId: entry.userId,
          type: "PRIZE",
          amount: finalPrize,
          status: "COMPLETED",
          title: `Prize (${getRankOrdinal(entry.rank)}): ${title}`.slice(0, 140),
          referenceId: tournamentId,
          utrNumber: "",
          createdAt: FieldValue.serverTimestamp(),
        });
      }

      const prevLbWins = lbSnap.exists ? Number(lbSnap.get("wins") || 0) : 0;
      const prevLbKills = lbSnap.exists ? Number(lbSnap.get("kills") || 0) : 0;
      const prevLbEarnings = lbSnap.exists ? round2(lbSnap.get("earnings") || 0) : 0;
      txn.set(
        lbRefs[idx],
        {
          userId: entry.userId,
          username,
          game,
          wins: entry.rank === 1 ? prevLbWins + 1 : prevLbWins,
          kills: prevLbKills + entry.kills,
          earnings: round2(prevLbEarnings + finalPrize),
          updatedAt: FieldValue.serverTimestamp(),
        },
        { merge: true }
      );

      const isWinner = entry.rank === 1 || finalPrize > 0;
      const notifTitle =
        entry.rank === 1
          ? `🏆 BOOYAH! Rank #1 · ${title}`
          : isWinner
            ? `🎉 Congrats! Rank ${getRankOrdinal(entry.rank)} · +${finalPrize} VT`
            : `📊 Match Finalized · Rank ${getRankOrdinal(entry.rank)}`;
      const notifBody = isWinner
        ? `You finished ${getRankOrdinal(entry.rank)} with ${entry.kills} kills and won ${finalPrize} VT! Tap to open & save your Victory Card.`
        : `Final standings posted for ${title}. You finished ${getRankOrdinal(entry.rank)} with ${entry.kills} kills.`;

      const notifRef = db.collection("notifications").doc(`result_${tournamentId}_${entry.userId}`.slice(0, 120));
      txn.set(
        notifRef,
        {
          userId: entry.userId,
          isBroadcast: false,
          type: "MATCH_RESULT",
          title: notifTitle,
          body: notifBody,
          actionRoute: `RESULT:${tournamentId}`,
          createdAt: FieldValue.serverTimestamp(),
        },
        { merge: true }
      );

      notifyQueue.push({
        uid: entry.userId,
        title: notifTitle,
        body: notifBody,
        rank: entry.rank,
        kills: entry.kills,
        prizeWon: finalPrize,
        actionLabel: isWinner ? "View Victory Card" : "View Standings",
      });

      totalPaid = round2(totalPaid + finalPrize);
      settledCount += 1;
    });

    txn.update(tourneyRef, {
      status: "COMPLETED",
      prizesDistributed: true,
      totalPrizesPaid: totalPaid,
      finalizedAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });

    return { settledCount, totalPaid };
  });

  await Promise.all(
    notifyQueue.map((item) =>
      sendPushToUsers(
        [item.uid],
        item.title,
        item.body,
        {
          type: "MATCH_RESULT",
          tournamentId,
          rank: String(item.rank),
          kills: String(item.kills),
          prizeWon: String(item.prizeWon),
          actionRoute: `RESULT:${tournamentId}`,
          actionLabel: item.actionLabel,
        },
        { channelId: CHANNEL_ROOM_UNLOCKS }
      ).catch(() => {})
    )
  );

  return { ok: true, tournamentId, ...summary };
});

// ─────────────────────────────────────────────────────────────────────────────
// 8. Safety-Net Trigger when Host Finalizes Participant Result from Console/Web
// ─────────────────────────────────────────────────────────────────────────────

exports.onParticipantResultFinalized = onDocumentUpdated(
  {
    document: "tournaments/{matchId}/participants/{participantId}",
    database: DATABASE_ID,
    region: REGION,
  },
  async (event) => {
    const before = event.data?.before?.data() || {};
    const after = event.data?.after?.data() || {};
    const matchId = event.params.matchId;
    const uid = event.params.participantId;

    const prevRank = Number(before.rank || 0);
    const nextRank = Number(after.rank || 0);
    const prevPrize = round2(before.prizeWon || 0);
    const nextPrize = round2(after.prizeWon || 0);
    const newlyFinalized =
      (after.resultFinalized === true && before.resultFinalized !== true) ||
      (prevRank === 0 && nextRank > 0) ||
      (prevPrize === 0 && nextPrize > 0);

    if (!newlyFinalized) return;

    // If finalizeMatchAndDistributePrizes already created the deduped notification, skip duplicate push
    const notifRef = db.collection("notifications").doc(`result_${matchId}_${uid}`.slice(0, 120));
    const existingNotif = await notifRef.get();
    if (existingNotif.exists && after.resultFinalized === true && before.resultFinalized !== true) {
      return;
    }

    const tSnap = await db.collection("tournaments").doc(matchId).get();
    const title = String(tSnap.get("title") || "Tournament Match").slice(0, 80);
    const kills = Number(after.kills || 0);
    const isWinner = nextRank === 1 || nextPrize > 0;
    const notifTitle =
      nextRank === 1
        ? `🏆 BOOYAH! Rank #1 · ${title}`
        : isWinner
          ? `🎉 Congrats! Rank ${getRankOrdinal(nextRank)} · +${nextPrize} VT`
          : `📊 Match Finalized · Rank ${getRankOrdinal(nextRank)}`;
    const notifBody = isWinner
      ? `Congratulations! You finished ${getRankOrdinal(nextRank)} with ${kills} kills and earned ${nextPrize} VT. Tap to view & save your Victory Card!`
      : `Final result published for ${title}: Rank ${getRankOrdinal(nextRank)}, ${kills} kills.`;

    await notifRef.set(
      {
        userId: uid,
        isBroadcast: false,
        type: "MATCH_RESULT",
        title: notifTitle,
        body: notifBody,
        actionRoute: `RESULT:${matchId}`,
        createdAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    );

    await sendPushToUsers(
      [uid],
      notifTitle,
      notifBody,
      {
        type: "MATCH_RESULT",
        tournamentId: matchId,
        rank: String(nextRank),
        kills: String(kills),
        prizeWon: String(nextPrize),
        actionRoute: `RESULT:${matchId}`,
        actionLabel: isWinner ? "View Victory Card" : "View Standings",
      },
      { channelId: CHANNEL_ROOM_UNLOCKS }
    );
  }
);

// ─────────────────────────────────────────────────────────────────────────────
// 9. STRICT JOINED & PAID ONLY Room ID & Password Notification Trigger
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
    if (
      before &&
      String(before.roomId || "").trim() === roomId &&
      String(before.roomPassword || "").trim() === roomPassword
    ) {
      return;
    }

    const matchId = event.params.matchId;
    const tourneyRef = db.collection("tournaments").doc(matchId);
    const [tSnap, partsSnap] = await Promise.all([
      tourneyRef.get(),
      tourneyRef.collection("participants").get(),
    ]);

    if (partsSnap.empty) return;

    const title = String(tSnap.get("title") || "Tournament Match").slice(0, 80);
    const entryFee = round2(tSnap.get("entryFee") || 0);
    const paidJoinedUids = partsSnap.docs
      .filter((doc) => isParticipantEligibleForRoom(doc.data(), entryFee))
      .map((doc) => doc.id);

    if (paidJoinedUids.length === 0) return;

    const bodyText = `Room ID: ${roomId} · Pass: ${roomPassword || "OPEN"}. Tap to open your Match Pass.`;
    for (let i = 0; i < paidJoinedUids.length; i += 400) {
      const batch = db.batch();
      for (const uid of paidJoinedUids.slice(i, i + 400)) {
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

    await sendPushToUsers(
      paidJoinedUids,
      `🔑 Room Live · ${title}`,
      bodyText,
      {
        type: "ROOM_REVEAL",
        tournamentId: matchId,
        actionRoute: `TOURNAMENT:${matchId}`,
        actionLabel: "Open Lobby",
      },
      { channelId: CHANNEL_ROOM_UNLOCKS }
    );
  }
);

// ─────────────────────────────────────────────────────────────────────────────
// 10. Bracket Readiness Trigger (locks lobby when full & notifies joined players)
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

      const entryFee = round2(tSnap.get("entryFee") || 0);
      txn.update(tourneyRef, {
        status: "LOBBY_LOCKED",
        filledSlots: partsSnap.size,
        updatedAt: FieldValue.serverTimestamp(),
      });
      return {
        title: String(tSnap.get("title") || "Tournament").slice(0, 80),
        joinedUids: partsSnap.docs
          .filter((doc) => isParticipantEligibleForRoom(doc.data(), entryFee))
          .map((doc) => doc.id),
      };
    });

    if (!lockResult || lockResult.joinedUids.length === 0) return;

    const notifTitle = `🔒 Lobby Full · ${lockResult.title}`;
    const notifBody = "All slots are locked! Room ID & Password will be sent exclusively to joined players before match start.";

    for (let i = 0; i < lockResult.joinedUids.length; i += 400) {
      const batch = db.batch();
      for (const uid of lockResult.joinedUids.slice(i, i + 400)) {
        const ref = db.collection("notifications").doc();
        batch.set(ref, {
          userId: uid,
          isBroadcast: false,
          type: "ANNOUNCEMENT",
          title: notifTitle,
          body: notifBody,
          actionRoute: `TOURNAMENT:${matchId}`,
          createdAt: FieldValue.serverTimestamp(),
        });
      }
      await batch.commit();
    }

    await sendPushToUsers(
      lockResult.joinedUids,
      notifTitle,
      notifBody,
      {
        type: "LOBBY_LOCKED",
        tournamentId: matchId,
        actionRoute: `TOURNAMENT:${matchId}`,
        actionLabel: "View Match",
      },
      { channelId: CHANNEL_ROOM_UNLOCKS }
    );
  }
);

// ─────────────────────────────────────────────────────────────────────────────
// 11. New Tournament Alert (invites all players to grab early slots — NO room creds)
// ─────────────────────────────────────────────────────────────────────────────

exports.onTournamentCreated = onDocumentCreated(
  {
    document: "tournaments/{matchId}",
    database: DATABASE_ID,
    region: REGION,
  },
  async (event) => {
    const data = event.data?.data();
    if (!data) return;
    const status = String(data.status || "UPCOMING").toUpperCase();
    if (status !== "UPCOMING") return;

    const matchId = event.params.matchId;
    const title = String(data.title || "New Arena Match").slice(0, 72);
    const fee = round2(data.entryFee || 0);
    const prize = round2(data.prizePool || 0);
    const slots = Number(data.maxSlots || 48);
    const feeText = fee > 0 ? `Entry ${fee} VT` : "FREE Entry";

    await sendTopicPush(
      TOPIC_ALL_PLAYERS,
      `🆕 New Match Open · ${title}`,
      `Prize ${prize} VT · ${feeText} · ${slots} slots available. Book your slot before it fills up!`,
      {
        type: "NEW_TOURNAMENT",
        tournamentId: matchId,
        actionRoute: `TOURNAMENT:${matchId}`,
        actionLabel: "Join Now",
      },
      {
        channelId: CHANNEL_ARENA_INVITES,
        imageUrl: data.bannerUrl || "",
      }
    );
  }
);

// ─────────────────────────────────────────────────────────────────────────────
// 12. Real-time Broadcast, Account Alert, Ticket & Withdrawal FCM Triggers
// ─────────────────────────────────────────────────────────────────────────────

exports.onBroadcastCreated = onDocumentCreated(
  {
    document: "broadcasts/{broadcastId}",
    database: DATABASE_ID,
    region: REGION,
  },
  async (event) => {
    const data = event.data?.data();
    if (!data) return;
    const audience = String(data.targetAudience || "ALL_USERS").toUpperCase();
    const targetId = String(data.targetId || "").trim();
    const title = String(data.title || "VeloRix Broadcast").slice(0, 100);
    const body = String(data.message || "").slice(0, 400);
    const actionRoute = String(data.deepLinkRoute || "HOME").trim() || "HOME";
    const imageUrl = normalizeImageUrl(data.bannerImageUrl);

    if (audience === "ALL_USERS") {
      await sendTopicPush(
        TOPIC_ALL_PLAYERS,
        title,
        body,
        {
          type: "BROADCAST",
          actionRoute,
          actionLabel: actionRoute !== "HOME" ? "Open" : "View",
        },
        { channelId: CHANNEL_UPDATES, imageUrl }
      );
      return;
    }

    if (audience === "SPECIFIC_USER" && targetId) {
      await sendPushToUsers(
        [targetId],
        title,
        body,
        { type: "BROADCAST", actionRoute, actionLabel: "Open" },
        { channelId: CHANNEL_UPDATES, imageUrl }
      );
      return;
    }

    if (audience === "TOURNAMENT" && targetId) {
      const tourneyRef = db.collection("tournaments").doc(targetId);
      const [tSnap, partsSnap] = await Promise.all([
        tourneyRef.get(),
        tourneyRef.collection("participants").get(),
      ]);
      const entryFee = round2(tSnap.get("entryFee") || 0);
      const uids = partsSnap.docs
        .filter((d) => isParticipantEligibleForRoom(d.data(), entryFee))
        .map((d) => d.id);
      await sendPushToUsers(
        uids,
        title,
        body,
        { type: "BROADCAST", tournamentId: targetId, actionRoute: `TOURNAMENT:${targetId}`, actionLabel: "Open Match" },
        { channelId: CHANNEL_ROOM_UNLOCKS, imageUrl }
      );
    }
  }
);

exports.onAccountAlertCreated = onDocumentCreated(
  {
    document: "users/{userId}/alerts/{alertId}",
    database: DATABASE_ID,
    region: REGION,
  },
  async (event) => {
    const data = event.data?.data();
    if (!data) return;
    const uid = event.params.userId;
    const severity = String(data.severity || "INFO").toUpperCase();
    const prefix = severity === "SUSPENDED" ? "⛔ " : severity === "WARNING" ? "⚠️ " : "ℹ️ ";
    await sendPushToUsers(
      [uid],
      `${prefix}${String(data.title || "Account Notice").slice(0, 80)}`,
      String(data.message || "Open VeloRix to review your account notice.").slice(0, 350),
      { type: "ACCOUNT_ALERT", severity, actionRoute: "HOME", actionLabel: "Review" },
      { channelId: CHANNEL_ROOM_UNLOCKS }
    );
  }
);

exports.onSupportTicketUpdated = onDocumentUpdated(
  {
    document: "support_tickets/{ticketId}",
    database: DATABASE_ID,
    region: REGION,
  },
  async (event) => {
    const before = event.data?.before?.data() || {};
    const after = event.data?.after?.data() || {};
    const uid = String(after.userId || "").trim();
    if (!uid) return;

    const replyChanged = String(after.adminReply || "").trim() !== String(before.adminReply || "").trim() && String(after.adminReply || "").trim().length > 0;
    const statusChanged = String(after.status || "").toUpperCase() !== String(before.status || "").toUpperCase();
    if (!replyChanged && !statusChanged) return;

    const code = String(after.ticketCode || "Ticket");
    const status = String(after.status || "UPDATED").replace(/_/g, " ");
    const title = replyChanged ? `💬 Support Reply · ${code}` : `📋 Ticket ${status} · ${code}`;
    const body = replyChanged
      ? String(after.adminReply).slice(0, 220)
      : `Your ticket "${String(after.subject || "Support Request").slice(0, 60)}" is now ${status}.`;

    await writePersonalNotification(uid, {
      type: "TICKET_UPDATE",
      title,
      body,
      actionRoute: "SUPPORT",
    });
    await sendPushToUsers(
      [uid],
      title,
      body,
      { type: "TICKET_UPDATE", actionRoute: "SUPPORT", actionLabel: "Open Support" },
      { channelId: CHANNEL_UPDATES }
    );
  }
);

exports.onWithdrawalRequestUpdated = onDocumentUpdated(
  {
    document: "withdrawal_requests/{reqId}",
    database: DATABASE_ID,
    region: REGION,
  },
  async (event) => {
    const before = event.data?.before?.data() || {};
    const after = event.data?.after?.data() || {};
    const uid = String(after.userId || "").trim();
    if (!uid) return;

    const prevStatus = String(before.status || "").toUpperCase();
    const nextStatus = String(after.status || "").toUpperCase();
    if (prevStatus === nextStatus || (nextStatus !== "PAID" && nextStatus !== "REJECTED")) {
      return;
    }

    const amount = round2(after.amount || 0);
    const title = nextStatus === "PAID"
      ? `✅ Withdrawal Paid · ${amount} VT`
      : `⚠️ Withdrawal Update · ${amount} VT`;
    const body = nextStatus === "PAID"
      ? `Your payout of ${amount} VT has been transferred to ${after.upiId || "your UPI ID"}.`
      : `Your withdrawal request for ${amount} VT was rejected. Open Wallet or contact Support for details.`;

    await writePersonalNotification(uid, {
      dedupeKey: `wd_${event.params.reqId}_${nextStatus}`,
      type: "WALLET",
      title,
      body,
      actionRoute: "WALLET",
    });
    await sendPushToUsers(
      [uid],
      title,
      body,
      { type: "WALLET", actionRoute: "WALLET", actionLabel: "Open Wallet" },
      { channelId: CHANNEL_UPDATES }
    );
  }
);

// ─────────────────────────────────────────────────────────────────────────────
// 13. Hourly Interactive FCM Player Invitations (every 1 hour IST)
// ─────────────────────────────────────────────────────────────────────────────

exports.sendHourlyPlayInvites = onSchedule(
  {
    schedule: "0 * * * *",
    timeZone: "Asia/Kolkata",
    region: REGION,
    retryCount: 1,
  },
  async () => {
    const openSnap = await db
      .collection("tournaments")
      .where("status", "==", "UPCOMING")
      .limit(20)
      .get()
      .catch(() => null);

    const openTournaments = openSnap
      ? openSnap.docs
          .map((d) => ({ id: d.id, ...d.data() }))
          .filter((t) => Number(t.filledSlots || 0) < Math.max(2, Number(t.maxSlots || 48)))
      : [];

    const invite = buildHourlyInvitePayload(openTournaments);

    await sendTopicPush(
      TOPIC_HOURLY_INVITES,
      invite.title,
      invite.body,
      {
        type: invite.type,
        tournamentId: invite.tournamentId,
        actionRoute: invite.actionRoute,
        actionLabel: invite.actionLabel,
        secondaryAction: invite.secondaryAction,
      },
      {
        channelId: CHANNEL_ARENA_INVITES,
        imageUrl: invite.imageUrl,
        ttlMs: 3_300_000,
      }
    );

    await db
      .collection("app_config")
      .doc("latest_invite")
      .set(
        {
          ...invite,
          sentAt: FieldValue.serverTimestamp(),
        },
        { merge: true }
      );
  }
);

/**
 * Admin-only callable to send an immediate interactive invite push for testing
 * without waiting for the next top-of-hour schedule tick.
 */
exports.sendTestInviteNow = onCall({ region: REGION }, async (request) => {
  await requireAdmin(request);
  const toTopic = request.data?.broadcastToAll === true;

  const openSnap = await db
    .collection("tournaments")
    .where("status", "==", "UPCOMING")
    .limit(10)
    .get()
    .catch(() => null);

  const openTournaments = openSnap
    ? openSnap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .filter((t) => Number(t.filledSlots || 0) < Math.max(2, Number(t.maxSlots || 48)))
    : [];

  const invite = buildHourlyInvitePayload(openTournaments);
  if (toTopic) {
    const resp = await sendTopicPush(
      TOPIC_HOURLY_INVITES,
      invite.title,
      invite.body,
      {
        type: invite.type,
        tournamentId: invite.tournamentId,
        actionRoute: invite.actionRoute,
        actionLabel: invite.actionLabel,
        secondaryAction: invite.secondaryAction,
      },
      { channelId: CHANNEL_ARENA_INVITES, imageUrl: invite.imageUrl }
    );
    return { ok: true, mode: "topic", ...resp, invite };
  }

  const resp = await sendPushToUsers(
    [request.auth.uid],
    invite.title,
    invite.body,
    {
      type: invite.type,
      tournamentId: invite.tournamentId,
      actionRoute: invite.actionRoute,
      actionLabel: invite.actionLabel,
      secondaryAction: invite.secondaryAction,
    },
    { channelId: CHANNEL_ARENA_INVITES, imageUrl: invite.imageUrl }
  );
  return { ok: true, mode: "self", ...resp, invite };
});
