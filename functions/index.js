const crypto = require("crypto");
const { onRequest } = require("firebase-functions/v2/https");
const admin = require("firebase-admin");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");

admin.initializeApp();

const DATABASE_ID = "ai-studio-android-velorixt-44205b64-b2ad-4a79-9df2-675b470d5c36";
const db = getFirestore(admin.app(), DATABASE_ID);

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
