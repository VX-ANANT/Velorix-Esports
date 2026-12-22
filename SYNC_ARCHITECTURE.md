# VELORIX REAL-TIME SYNC & BACKEND ARCHITECTURE (`SYNC_ARCHITECTURE.md`)

> **Living Backup Status**: Synced 2026-12-14 with live Firestore Database, Security Rules (`firestore.rules`), Cloud Functions (`functions/index.js`), and HyperOS Widget Sync (`VelorixHyperOsWidgetProvider.kt`).

---

## 1. CLOUD FIRESTORE CONNECTION & NAMED DATABASE

- **Firebase Project**: `velorix-tournaments`
- **Named Database ID**: `ai-studio-android-velorixt-44205b64-b2ad-4a79-9df2-675b470d5c36`
- **Android Initialization**: `FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))` (loaded from `app/src/main/res/values/firebase_applet_config.xml`).
- **Cloud Functions Initialization (`functions/index.js`)**: `getFirestore(admin.app(), DATABASE_ID)`.
- **Security Guarantee**: Parameterless `FirebaseFirestore.getInstance()` / `Firebase.firestore` is never used anywhere.

---

## 2. REAL-TIME SNAPSHOT LISTENERS (PLAYER CLIENT)

All Firestore streams start **only after Google Sign-In (`key(user.uid)`)** inside `VelorixViewModel` with `SharingStarted.WhileSubscribed(5_000L)` and `ServerTimestampBehavior.ESTIMATE`:

| Collection / Path | Query Scope | Synced UI Destination |
| :--- | :--- | :--- |
| `users/{uid}` | Document listener | Header VT pill, Onboarding gate, Wallet, Profile, Ban/Suspend Gate |
| `tournaments` | `orderBy("createdAt", DESC).limit(40)` | Home feed, Matches tabs, Mini-Player, Room Unlock Popup, **HyperOS Widget** |
| `tournaments/{id}/participants` | `orderBy("slotNumber", ASC)` | Tournament Detail Roster, Slot Matrix occupied cells, Settled Standings |
| `transactions` | `whereEqualTo("userId", uid).limit(50)` | Wallet Ledger & Animated Thermal Paper Receipt Printer |
| `deposit_orders` | `whereEqualTo("userId", uid).limit(25)` | Pending UPI Deposit tracker & UTR resume modal |
| `withdrawal_requests` | `whereEqualTo("userId", uid).limit(25)` | Wallet Payout tracker |
| `support_tickets` | `whereEqualTo("userId", uid).limit(25)` | Profile VRX Ticket Desk & Notification Center replies |
| `banners` | `.limit(15)` (active filtered) | Home `VelorixAnnouncementCard` & Notification Center |
| `leaderboard` | `orderBy("earnings", DESC).limit(30)` | Winners Hall of Fame & 3D Lenticular Collector Pass |
| `system_config/global` | Document listener | Dynamic Merchant UPI VPA & Global Maintenance Mode gate |
| `notifications` | Combined `whereEqualTo("userId", uid)` + `whereEqualTo("isBroadcast", true)` | Minimal Dark Glass Popup (`InAppNotificationOverlay`) & Notification Center |

---

## 3. ZERO-TRUST SECURITY RULES SUMMARY (`firestore.rules`)

Verified via local Firestore Emulator (`node --test firestore.test.js` — 5/5 test suites passing) and deployed live:

- **Default Deny**: `match /{document=**} { allow read, write: if false; }`.
- **Anti-Tampering Financial Bounds**:
  - Players cannot increase `balance` or `winningBalance` directly (`incoming <= existing`).
  - Players can only increase `bonusBalance` by spending `>= 10` Combat Tokens per `1 VT`.
  - Players can only increase `tokens` by `<= 50` per transaction (onboarding `+10`, daily streak `+20..50`).
  - Players cannot forge `DEPOSIT` or `PRIZE` transactions or self-approve `deposit_orders`.
- **Admin Privilege Isolation**: `isAdmin()` verifies `email_verified == true` and admin identity on the server for the separate Admin Panel. No admin write code exists in the player Android APK.

---

## 4. AUTOMATED UPI RECONCILIATION PIPELINE (`functions/index.js`)

1. Player starts a UPI deposit -> client writes `deposit_orders` with unique paise amount (`exactAmount = baseAmount + 0.01..0.99`) and order code (`VRX-XXXXX`).
2. Merchant phone receives UPI bank credit notification -> MacroDroid forwards text via HTTPS POST with `x-velorix-secret` header to `macrodroidPaymentWebhook` (`asia-south1`).
3. Function validates secret using `crypto.timingSafeEqual`, ignores failure/reversal phrases, extracts `exactAmount`, `utrNumber`, and `orderCode`, rejects duplicate UTRs (anti-replay), matches the pending order, and atomically credits `users.balance` + logs a `DEPOSIT` transaction.
4. Player's `WalletScreen` updates instantaneously via Firestore snapshot listener without app restart.

---

## 5. HYPEROS HOME SCREEN WIDGET & CONNECTIVITY SYNC

- **HyperOS Match Radar Widget (`VelorixHyperOsWidgetProvider.kt`)**: Whenever `vm.tournaments` emits in `MainActivity`, `syncMatchesToWidget()` serializes active matches into `velorix_widget_prefs` and triggers an immediate `AppWidgetManager` broadcast update. Supports cycling (`1/N ▸`), refresh (`↻`), and direct game launch (`PLAY ▸`).
- **Debounced Connectivity Monitor (`MainActivity.kt`)**: Tracks `ConnectivityManager.NetworkCallback` with a **2.5-second offline debounce** so Wi-Fi/5G network switching never flickers false offline banners while Firestore's built-in offline cache preserves UI responsiveness.
