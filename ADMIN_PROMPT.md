# VeloRix Esports — Ultimate Web Admin Panel Master Prompt (`ADMIN_PROMPT.md`)

> Copy and paste this complete prompt into your **Web Admin Panel** project so it stays **100% synced** with the live **VeloRix Android Player App (`com.tournaments.velorix` • `V1-0.0-Dev`)** and makes day-to-day tournament, wallet, and player ops **effortless from any desktop or mobile browser**.

---

## Master Prompt (Copy-Paste Ready)

```text
You are building/upgrading the official **VeloRix Esports Web Admin Panel** — a fast, mobile-first, zero-friction web dashboard connected directly to the **exact same live Firebase backend** as the native Android player app (`com.tournaments.velorix`, version `V1-0.0-Dev`).

Your #1 goal is **MINIMUM ADMIN EFFORT**: every routine task (creating matches, pushing room ID/pass, verifying UTR deposits, paying withdrawals, settling prizes with tied ranks, replying to tickets, publishing banners) must be doable in **1–2 clicks** from either a phone browser or a desktop, with atomic Firestore batches so the Android app updates instantaneously and admins never have to copy-paste IDs or manually edit multiple records.

---

### 1. Exact Live Firebase Backend & Auth Rules (CRITICAL — DO NOT CHANGE)
- **Firebase Project ID:** `velorix-tournaments`
- **NAMED Cloud Firestore Database ID:** `ai-studio-android-velorixt-44205b64-b2ad-4a79-9df2-675b470d5c36`
  - **CRITICAL:** In the Firebase Web SDK you MUST initialize with the **named database ID**, NOT `(default)` and NOT Realtime Database:
    `const db = getFirestore(app, "ai-studio-android-velorixt-44205b64-b2ad-4a79-9df2-675b470d5c36");`
  - There is NO Realtime Database (`global_app_state`, `admin_match_rosters`, `tournament_history`, `tournament_registrations`, `admin_requests`, `reports` DO NOT EXIST in this live backend).
- **Admin Authentication:** Google Sign-In (`signInWithPopup` / `signInWithRedirect` on mobile). `firestore.rules` enforces `isAdmin()` strictly as:
  `request.auth.token.email_verified == true && request.auth.token.email == 'anantisback47@gmail.com'`
  - Immediately show a clean "Unauthorized Account" screen with a 1-click Sign Out button if any other Google account signs in.
- **Constants & Defaults:**
  - Default Merchant UPI: `veloxyra.anant@fam` (`Velorix Esports`)
  - Support Email: `service.veloxyra@gmail.com`
  - Automated Payment Webhook Cloud Function: `macrodroidPaymentWebhook` (region: `asia-south1`)
- **Timestamp Rule (MANDATORY):** Every `createdAt`, `updatedAt`, and `joinedAt` field written to Firestore MUST use `serverTimestamp()` (Firestore `Timestamp`), **never** epoch milliseconds (`Date.now()`). `firestore.rules` rejects non-timestamp values or future timestamps (`ts is timestamp && ts <= request.time`).
- **Real-Time Sync:** Use Firestore `onSnapshot` listeners across all live queues (deposits, withdrawals, tournaments, active rosters, support tickets, system config) with live count badges on navigation tabs.
- **Secrets:** Never hardcode Firebase API keys or secrets outside standard environment variables (`.env` / `import.meta.env`).

---

### 2. Exact Live 12-Collection Firestore Schema (100% Parity with `firestore.rules` & `VelorixModels.kt`)

Match every collection name, field name, enum value, and validation bound **verbatim**:

1. **`users/{userId}`**
   - Fields: `username` (str <=60), `email` (str <=160), `balance` (number), `winningBalance` (number), `bonusBalance` (number), `tokens` (int), `loginStreak` (int), `lastLoginClaimDate` (str), `freeFireId` (str <=32), `inGameName` (str <=40), `bio` (str <=200), `upiId` (str <=80), `referralCode` (str), `referredBy` (str), `referralCount` (int), `referralEarnings` (number), `matchesPlayed` (int), `totalKills` (int), `totalWins` (int), `role` (`"PLAYER"` | `"ADMIN"`), `banned` (bool), `banReason` (str), `suspended` (bool), `suspendReason` (str), `state` (str <=60; restricted Indian states: `Assam`, `Odisha`, `Telangana`, `Andhra Pradesh`, `Nagaland`, `Sikkim`), `ageVerified` (bool), `legalConsentAccepted` (bool), `coolingOffUntil` (number epoch ms), `createdAt` (`Timestamp`), `updatedAt` (`Timestamp`).
   - Playable VT formula shown in Android: `balance + winningBalance + bonusBalance`.

2. **`tournaments/{tournamentId}`**
   - Required by rules: `title` (str <=100), `game` (str <=40), `format` (str <=40), `entryFee` (num 0..50000), `prizePool` (num 0..500000), `maxSlots` (int 2..100), `filledSlots` (int 0..maxSlots), `status`, `createdAt` (`Timestamp`), `updatedAt` (`Timestamp`).
   - Optional fields read by Android: `mapType` (default `"Bermuda"`), `perspective` (default `"TPP"`), `rank1Prize`, `rank2Prize`, `rank3Prize`, `rank4To10Prize`, `killBounty`, `dateTimeStr` (display string), `startTimeMillis` (long epoch ms), `roomId` (str), **`roomPassword`** (str — **NOT** `roomPass`!), `rules` (str), `customRuleBadge` (str), `bannerUrl` (str).
   - **Exact `status` enum:** `UPCOMING` | `LOBBY_LOCKED` | `LIVE_SCRIM` | `VERIFICATION` | `COMPLETED` | `CANCELLED` (do **NOT** write `DRAFT` or `LIVE`).

3. **`tournaments/{tournamentId}/participants/{uid}`**
   - Required: `userId` (str <=128), `username` (str <=60), `inGameName` (str <=40), `slotNumber` (int 1..100), `joinedAt` (`Timestamp`).
   - Optional/Settlement fields: `freeFireId`, `kills` (int), `rank` (int), `prizeWon` (num), `checkedIn` (bool), `verified` (bool), `tierLabel`, `bio`, `matchesPlayed` (int), `wins` (int), `avatarUrl`.

4. **`tournaments/{tournamentId}/lobby_messages/{msgId}`**
   - Required: `userId`, `username`, `inGameName`, `slotNumber` (int 0..100; use `0` for admin/system), `channel` (`"ALL"` | `"SQUAD"` | `"TACTICAL"` | `"PINNED"`), `text` (str <=500), `createdAt` (`Timestamp`).
   - Optional: `isPinned` (bool), `isSystemBot` (bool).

5. **`transactions/{txId}`**
   - Required: `userId`, `type` (`"DEPOSIT"` | `"WITHDRAWAL"` | `"ENTRY_FEE"` | `"PRIZE"` | `"TOKEN_CONVERSION"` | `"DAILY_REWARD"` | `"REFERRAL_BONUS"`), `amount` (num >0 && <=100000), `status` (`"COMPLETED"` | `"PENDING"` | `"FAILED"`), **`title`** (str <=140 — **NOT** `detail`!), `createdAt` (`Timestamp` — **NOT** epoch ms!).
   - Optional: `referenceId` (str <=80), `utrNumber` (str <=32).

6. **`deposit_orders/{orderId}`**
   - Required: `userId`, `orderCode` (str <=32), `baseAmount` (num 10..50000), `exactAmount` (num where `baseAmount <= exactAmount < baseAmount + 1`), `upiId` (str <=80), `status` (`"PENDING"` | `"UTR_SUBMITTED"` | `"COMPLETED"` | `"REJECTED"` | `"EXPIRED"` | `"CANCELLED"`), `createdAt` (`Timestamp`), `updatedAt` (`Timestamp`).
   - Optional: `utrNumber` (12-digit numeric string when submitted).

7. **`withdrawal_requests/{reqId}`**
   - Required: `userId`, `amount` (num 50..10000), `upiId` (str <=80), `status` (`"PENDING"` | `"PAID"` | `"REJECTED"`), `createdAt` (`Timestamp`), `updatedAt` (`Timestamp`).

8. **`support_tickets/{ticketId}`**
   - Required: `userId`, `ticketCode` (str <=32, e.g. `VRX-XXXXXX`), `category` (`"SUPPORT"` | `"BAN_APPEAL"` | `"DEPOSIT_DISPUTE"` | `"WITHDRAWAL"` | `"MATCH_DISPUTE"`), `subject` (str <=120), `message` (str <=1500), `status` (`"OPEN"` | `"IN_REVIEW"` | `"RESOLVED"`), `createdAt` (`Timestamp`), `updatedAt` (`Timestamp`).
   - Optional: `adminReply` (str <=1500).

9. **`banners/{bannerId}`**
   - Fields: `title`, `subtitle`, `actionLabel` (default `"Explore"`), `actionType` (`"TOURNAMENT"` | `"WALLET"` | `"SUPPORT"` | `"NONE"`), `active` (bool), `createdAt` (`Timestamp`).
   - Always generate a **new unique document ID** per new announcement so clients that dismissed an old banner see the new one.

10. **`leaderboard/{entryId}`**
    - Fields: `userId`, `username`, `game`, `wins` (int), `kills` (int), `earnings` (num), `updatedAt` (`Timestamp`).
    - Tip: use `${gameKey}_${userId}` as deterministic doc ID so updates never duplicate rows.

11. **`system_config/global`** (single document!)
    - Fields: `upiId` (str), `merchantName` (str), **`maintenanceMode`** (bool — **NOT** `isMaintenance`!), `maintenanceMessage` (str), `minAppVersionCode` (int), `macrodroidEnabled` (bool), `updatedAt` (`Timestamp`).

12. **`notifications/{notifId}`**
    - Fields: `userId` (str; `""` when `isBroadcast == true`), `isBroadcast` (bool), `title` (str), **`body`** (str — **NOT** `message`!), `type` (`"ROOM_REVEAL"` | `"ANNOUNCEMENT"` | `"WALLET"` | `"SYSTEM"`), `actionRoute` (`"HOME"` | `"MATCHES"` | `"WALLET"` | `"PROFILE"` | or a specific `tournamentId`), `createdAt` (`Timestamp`).

---

### 3. Zero-Effort Admin Workflows (Atomic 1-Click Automation)

Design every page so an admin can run the entire esports platform in seconds with minimal typing:

1. **Dashboard (Home Tab) — Instant Command Center**
   - Top live KPI strip: **Action Needed** counts (`UTR_SUBMITTED` deposits, `PENDING` withdrawals, `OPEN` tickets, `LIVE_SCRIM`/`VERIFICATION` matches), Total Prize Pool Active, Total Users.
   - **Quick Actions bar** (1 click each): `+ New Match`, `Push Room ID/Pass`, `Approve Deposits`, `Broadcast Notice`, `Maintenance Toggle`.
   - **Live Banner Publisher** with **inline mobile card preview** matching the Android Home Board UI card (`title`, `subtitle`, `actionLabel`, `actionType`, `active` switch). One-click preset chips (e.g., *"Room ID Live"*, *"Weekend Mega Scrim"*, *"Maintenance Alert"*) + instant Active/Hide toggle.
   - **Live System Health card** wired to `system_config/global` (`maintenanceMode`, `macrodroidEnabled`, `upiId`, `merchantName`, `minAppVersionCode`) with dirty-state Save bar and confirmation modal before turning Maintenance Mode ON.

2. **Matches Management (Fire Tab) — Templates, Room Push & Auto-Settle**
   - **1-Click Match Templates & Duplicate Match:** Save/reuse presets (*"FF Max Squad • Bermuda"*, *"CS 4v4 Clash"*, *"Lone Wolf 1v1"*, *"BGMI Classic Erangel"*, *"CODM TDM"*). One-click **Clone** copies rules, prizes, map, and format while bumping start time +24h and resetting `filledSlots: 0`, `status: "UPCOMING"`, `roomId: ""`, `roomPassword: ""`.
   - **1-Click Status Stepper:** Visual status pill progression (`UPCOMING` → `LOBBY_LOCKED` → `LIVE_SCRIM` → `VERIFICATION` → `COMPLETED` | `CANCELLED`) with automatic confirmation for destructive `CANCELLED` (offering **1-click Auto-Refund All Participants** back to `users.balance` + `transactions` records).
   - **1-Click "Push Room ID & Pass" Action:** Single compact modal/drawer where admin enters `roomId` and `roomPassword` and clicks **Push Now**. One atomic `writeBatch` executes all 4 steps automatically:
     1. Updates `tournaments/{id}` with `roomId`, `roomPassword`, `status: "LOBBY_LOCKED"`, `updatedAt: serverTimestamp()`.
     2. Posts a pinned system message in `tournaments/{id}/lobby_messages` (`channel: "PINNED"`, `isPinned: true`, `isSystemBot: true`, `slotNumber: 0`).
     3. Creates a broadcast `notifications` doc (`type: "ROOM_REVEAL"`, `isBroadcast: true`, `actionRoute: tournamentId`).
     4. Copies a clean formatted share card (Room ID / Pass / Time) to clipboard for WhatsApp/Telegram/Discord!
   - **Live Roster & Visual Auto-Settle Engine:**
     - Real-time table/cards reading `tournaments/{id}/participants` with quick check-in toggle, search by IGN/UID/slot, and inline `kills` & `rank` stepper inputs.
     - **Auto-Prize Calculator:** Automatically computes each player's payout from `rank1Prize`, `rank2Prize`, `rank3Prize`, `rank4To10Prize` + `kills * killBounty`, AND automatically **splits tied ranks equally** when two or more players share the same rank!
     - Live total-check bar (`Calculated Payout` vs `Declared Prize Pool`) with warning badge if over budget.
     - **1-Click "Settle & Pay All Winners" button** (atomic `writeBatch` / chunked batches <=400 ops): updates each participant's `rank`/`kills`/`prizeWon`, increments winner `users/{uid}` (`winningBalance`, `matchesPlayed`, `totalKills`, `totalWins`), creates `transactions` (`type: "PRIZE"`, `status: "COMPLETED"`, `title: "Prize — <matchTitle> (#<rank>)"`), upserts `leaderboard/{game}_{uid}`, creates personal `notifications` (`type: "WALLET"`), and marks tournament `status: "COMPLETED"`.
     - **CSV Export** for tournament standings & quick **Paste/Pin Lobby Announcement** bar.

3. **Wallet & Escrow Management (Wallet Tab) — Zero-Friction UTR & Payout Queues**
   - **Sliding Pill Sub-Tabs:** `Deposits`, `Withdrawals`, `Ledger`.
   - **Smart Deposit Queue (`deposit_orders`):**
     - Automatically sorts **`UTR_SUBMITTED` first**, highlighted with a crisp amber/green badge, showing `orderCode`, `exactAmount` (with the unique paisa tail bolded for instant UPI bank-statement matching!), `baseAmount`, `utrNumber` (with 1-click Copy), player username/IGN, and age timer.
     - **Duplicate UTR Warning:** Client-side check across all `deposit_orders` and `transactions` immediately flags any repeated 12-digit UTR in red so double-credits are impossible.
     - **1-Click Approve Deposit** (atomic `runTransaction`): verifies order is still `PENDING` or `UTR_SUBMITTED`, flips `status: "COMPLETED"`, increments `users/{uid}.balance` by `baseAmount`, creates `transactions` (`type: "DEPOSIT"`, `status: "COMPLETED"`, `title: "UPI Deposit • <orderCode>"`, `referenceId: orderCode`, `utrNumber`), and sends a `WALLET` notification to the user.
     - **1-Click Reject Deposit:** flips `status: "REJECTED"` with quick reason chips (*"UTR Not Found"*, *"Amount Mismatch"*, *"Duplicate Screenshot"*), and sends a `WALLET` notification explaining why.
   - **Smart Withdrawal Queue (`withdrawal_requests`):**
     - Shows player UPI ID with **1-click Copy UPI** + **1-click Open UPI Deep Link** (`upi://pay?pa=<upiId>&am=<amount>&cu=INR`) so an admin on a phone can pay directly from GPay/PhonePe/Paytm and come right back to tap **Mark Paid**!
     - **1-Click Mark Paid** (atomic): flips `status: "PAID"` and writes/updates `transactions` (`type: "WITHDRAWAL"`, `status: "COMPLETED"`).
     - **1-Click Reject & Auto-Refund** (atomic): flips `status: "REJECTED"`, refunds `amount` back to `users/{uid}.winningBalance`, logs refund `transactions` record, and notifies user.
   - **Ledger Viewer (`transactions`):** Search by UID/title/UTR, filter by `type` & `status`, click any row for a clean receipt drawer matching the Android Tactile Receipt card, plus CSV export.

4. **Players & Support Management (Profile Tab)**
   - **Sliding Pill Sub-Tabs:** `Players`, `Support Tickets`, `Admin Settings`.
   - **Fast Player Directory (`users`):** Instant search by `inGameName`, `username`, `freeFireId`, `email`, or `uid`. Filter pills: `All`, `Banned`, `Suspended`, `Restricted State`.
     - Slide-over detail drawer showing balances (`balance`, `winningBalance`, `bonusBalance`, `tokens`), career stats, referral metrics, UPI ID, state compliance status, and **1-click quick actions**:
       - **Adjust VT / Bonus / Tokens** (requires reason note; atomically updates `users` + logs matching `transactions` record so audit trail is always intact!).
       - **Suspend / Unsuspend** & **Ban / Unban** with canned reason chips (*"Emulator Detected"*, *"Teaming"*, *"Payment Abuse"*, *"Fair Play Review"*).
       - **Send Direct Alert** (creates targeted `notifications` doc).
       - **Reset Free Fire UID** or toggle `role` (careful confirm dialog).
   - **Fast Support Desk (`support_tickets`):**
     - Live queue filtered by `OPEN`, `IN_REVIEW`, `RESOLVED`, and category (`BAN_APPEAL`, `DEPOSIT_DISPUTE`, `WITHDRAWAL`, `MATCH_DISPUTE`, `SUPPORT`).
     - **1-Click Canned Reply Chips** (e.g., *"UTR verified & credited"*, *"Please share 12-digit UTR"*, *"Withdrawal sent to your UPI"*, *"Appeal reviewed — unbanned"*, *"Match replay under verification"*).
     - Click reply chip → auto-fills `adminReply` → one tap **Save & Mark Resolved** (also sends a `SYSTEM` notification to the user with the ticket code!).
   - **Admin Settings:** Theme toggle (`Dark` / `Light` / `System`), sound/toast prefs, compact density toggle, signed-in admin card, and shortcut cheat-sheet.

---

### 4. Power-Admin Ergonomics (Built to Save Time Daily)
- **Command Palette (`Cmd/Ctrl + K`):** Jump instantly to any match, player, ticket, deposit order, or trigger actions (*"New Match"*, *"Push Room ID"*, *"Toggle Maintenance"*, *"Approve Next UTR"*).
- **Optimistic UI + Instant Undo Toasts:** Show clear success/error toasts with retry on network blips; require a crisp inline confirm modal only for irreversible or money-moving actions.
- **Mobile-Browser Excellence:** Every table gracefully turns into swipe-friendly stacked cards on `< 768px` widths with `>= 44px` tap targets, so an admin can approve a UTR or push a room password comfortably with one thumb from their phone!
- **Auto-Save Drafts:** Save unsaved tournament creation drafts to `localStorage` so closing the tab never loses progress.
- **Zero Dead Buttons:** Every button, filter, export, and toggle MUST be wired to real live Firestore queries/writes — no mock rows, no fake analytics charts.

---

### 5. Visual Design & Bottom Navigation Parity (GFF Devanagari + Liquid Glass)
- **Typography:** Load and use **`GFF Devanagari`** as the primary UI typeface across headings, labels, body, and numeric counters (`tabular-nums` for VT balances, UTRs, slot numbers, and countdowns) to match the Android client 1:1.
- **Theme Parity:** Match the Android **Obsidian Dark** (`#050507` ground, `#101015` elevated card, subtle `1px` specular hairline border, crisp `#FFFFFF` ink, Emerald `#34D399` success, Amber `#FBBF24` warning, Rose `#FB7185` error) and **Porcelain Light** (`#F5F6FA` ground, `#FFFFFF` card) themes with instant switching and zero harsh neon clutter.
- **Navigation Shell:**
  - **Desktop (`>= 1024px`):** Clean collapsible left rail with the exact 4 primary tabs + live count pills + quick action CTA.
  - **Mobile / Tablet (`< 1024px`):** Floating **BitChord-style Liquid Glass Bottom Navigation Bar** — translucent frosted pill container (`backdrop-filter: blur(22px) saturate(165%)`, subtle specular top inner highlight, smooth sliding active selection capsule) housing **`Home`**, **`Matches`**, and **`Wallet`**, paired with a **detached circular `Profile` orb** on the right displaying the admin's frameless circular Google photo (falling back to the custom Profile SVG below when no photo is present).
- **Motion & Scroll Transitions:**
  - **Progressive Top Nav Bar Fade & Blur Transition (Mandatory — Matches Android Profile Settings):**
    - Place a fixed/sticky top header (`position: sticky; top: 0; z-index: 40;`) with an overlaid **multi-stop vertical fade & progressive blur scrim** extending softly below the header height (`calc(var(--header-h) + 22px)`) so scrolled cards, KPI strips, and table rows **melt smoothly underneath the top bar with zero hard horizontal cut line**.
    - Reference CSS recipe:
      ```css
      .top-nav-scrim {
        position: sticky; /* or fixed top: 0 left: 0 right: 0 */
        top: 0;
        z-index: 40;
        pointer-events: none;
        height: calc(64px + 22px);
        background: linear-gradient(
          to bottom,
          color-mix(in srgb, var(--page-bg) 96%, transparent) 0%,
          color-mix(in srgb, var(--page-bg) 86%, transparent) 35%,
          color-mix(in srgb, var(--page-bg) 42%, transparent) 68%,
          transparent 100%
        );
        backdrop-filter: blur(18px) saturate(150%);
        -webkit-backdrop-filter: blur(18px) saturate(150%);
        mask-image: linear-gradient(to bottom, #000 52%, transparent 100%);
        -webkit-mask-image: linear-gradient(to bottom, #000 52%, transparent 100%);
      }
      .top-nav-scrim > * { pointer-events: auto; }
      ```
    - Content starts directly beneath the header in flow with matching top scroll padding so on initial load the header sits cleanly above content, and as the admin scrolls down, headings, cards, and action rows dissolve upward behind the soft frosted fade without clipping abruptly.
  - **Thinking Orbs Loading State (`thinking-orbs` parity):** Use semantic dotted 2D-canvas orbs (`working`, `searching`, `solving`, `connecting`, `weaving`) instead of generic spinning circles across Firestore queue loads, settlement actions, and search states.
  - **Skeleton-to-Data Blur Crossfade (`.t-skel`):** Loop a soft skeleton pulse (`1.0 → 0.5 → 1.0`, `1000ms`) paired with a live Thinking Orb pill while loading, then crossfade & unblur (`3.5px → 0px`, `scale 0.982 → 1.0`, `400ms cubic-bezier(0.22, 1, 0.36, 1)`) directly into real Firestore rows/cards with zero layout jump.
  - Smooth **sliding pill indicator** (`250ms cubic-bezier(0.22, 1, 0.36, 1)`) on all tab bars and filter strips.
  - **Texts reveal** (`500ms` staggered fade + `12px` lift + `3px` blur-to-crisp) on view headlines/KPIs.
  - **Blur-to-unblur crossfade** (`~280ms`, ease-in-out) between unfilled & filled SVG nav icons; show text label **only** on the active tab (inside the floating pill / orb).
  - Respect `prefers-reduced-motion: reduce`.

---

### 6. Official Bottom Navigation Bar Iconography & Brand SVG Vectors (Mandatory Parity)
Use these **exact** custom SVG vectors on the **Admin Panel Navigation** for all 4 primary tabs — do NOT substitute generic Material/Lucide icons:
- **Home icon** → **Home Dashboard** (KPIs, banners, system config, quick actions)
- **Fire / Flame icon** → **Matches Management** (tournaments, templates, room push, live rosters, auto-settlement)
- **Wallet icon** → **Wallet Management** (UTR deposit queue, UPI withdrawal queue, receipt ledger)
- **Profile icon** → **Players & Support** (player directory, VT adjustments, bans/suspensions, support tickets, settings)

Render the **Unfilled (Outline)** SVG when inactive and the **Filled** SVG when active using `currentColor` so icons adapt seamlessly to Light & Dark mode.

#### 1. Home Dashboard — Unfilled (Inactive)
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512">
  <path fill="currentColor" fill-rule="evenodd" d="M192 379 L192 388 L199 394 L312 394 L319 388 L319 379 L312 373 L199 373 Z M57 177 L47 195 L42 216 L42 401 L44 413 L53 434 L58 441 L77 458 L89 464 L110 469 L401 469 L413 467 L434 458 L441 453 L458 434 L464 422 L469 401 L469 216 L467 204 L462 190 L454 177 L445 167 L295 49 L277 41 L258 38 L234 41 L216 49 L72 162 Z M73 192 L82 182 L230 66 L247 60 L264 60 L281 66 L430 183 L438 192 L444 203 L448 223 L448 393 L446 408 L441 420 L437 426 L420 441 L408 446 L394 448 L117 448 L103 446 L91 441 L85 437 L70 420 L65 408 L63 393 L63 223 L65 209 Z"/>
</svg>

#### 1. Home Dashboard — Filled (Active)
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512">
  <path fill="currentColor" fill-rule="evenodd" d="M57 169 L47 187 L42 208 L42 401 L44 413 L53 434 L58 441 L77 458 L89 464 L110 469 L401 469 L413 467 L434 458 L441 453 L458 434 L464 422 L469 401 L469 208 L467 196 L462 182 L454 169 L440 155 L297 57 L281 49 L263 45 L241 46 L225 51 L208 61 L75 152 Z M192 380 L199 373 L312 373 L318 378 L319 387 L312 394 L199 394 L193 389 Z"/>
</svg>

#### 2. Matches Management (Fire) — Unfilled (Inactive)
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512">
  <path fill="currentColor" fill-rule="evenodd" d="M313 0 L305 0 L301 2 L268 31 L241 64 L228 84 L216 107 L204 139 L197 171 L193 204 L192 253 L189 254 L176 248 L159 232 L152 221 L144 203 L137 175 L130 170 L125 170 L112 178 L92 201 L77 231 L68 264 L64 296 L64 339 L71 374 L78 394 L94 424 L117 453 L145 477 L181 497 L217 508 L236 511 L275 511 L294 508 L330 497 L360 481 L389 458 L413 430 L433 394 L444 358 L447 339 L447 301 L443 270 L433 233 L423 209 L409 183 L394 160 L352 103 L339 82 L329 61 L324 46 L320 26 L319 6 Z M270 311 L280 333 L303 366 L313 386 L319 411 L319 433 L315 448 L310 458 L292 478 L278 486 L269 489 L248 490 L233 486 L225 482 L205 464 L196 448 L193 438 L192 407 L198 386 L211 402 L222 408 L238 409 L242 406 L244 402 L245 369 L249 347 L257 328 L267 313 Z M299 32 L307 64 L322 96 L338 121 L389 192 L405 222 L413 241 L423 280 L426 307 L426 333 L420 366 L415 381 L405 402 L397 415 L381 435 L355 458 L326 475 L325 473 L334 458 L340 437 L341 416 L337 390 L332 375 L323 357 L302 327 L293 311 L289 299 L287 282 L281 277 L274 277 L263 285 L251 298 L243 309 L233 328 L225 356 L223 380 L222 381 L216 371 L212 356 L206 351 L200 351 L193 355 L184 365 L178 376 L171 402 L170 429 L173 446 L177 458 L186 473 L185 475 L156 458 L131 436 L114 415 L96 381 L89 358 L85 333 L86 289 L93 252 L106 220 L120 201 L122 203 L130 226 L138 240 L151 256 L165 267 L184 275 L204 277 L210 274 L213 268 L213 231 L217 181 L222 155 L228 135 L243 102 L260 75 L275 56 Z"/>
</svg>

#### 2. Matches Management (Fire) — Filled (Active)
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512">
  <path fill="currentColor" fill-rule="evenodd" d="M313 0 L305 0 L301 2 L268 31 L241 64 L228 84 L216 107 L204 139 L197 171 L193 204 L192 253 L189 254 L176 248 L159 232 L146 208 L137 175 L130 170 L125 170 L112 178 L101 189 L86 211 L73 243 L67 269 L64 296 L64 339 L67 358 L78 394 L94 424 L117 453 L145 477 L181 497 L217 508 L236 511 L275 511 L294 508 L330 497 L360 481 L389 458 L413 430 L433 394 L444 358 L447 339 L447 301 L443 270 L433 233 L423 209 L409 183 L387 150 L352 103 L339 82 L329 61 L324 46 L320 26 L319 6 Z M270 311 L280 333 L303 366 L313 386 L319 411 L319 433 L315 448 L310 458 L292 478 L272 488 L263 490 L248 490 L233 486 L225 482 L205 464 L196 448 L193 438 L192 407 L198 386 L211 402 L222 408 L238 409 L242 406 L244 402 L245 369 L249 347 L257 328 L267 313 Z"/>
</svg>

#### 3. Wallet Management — Unfilled (Inactive)
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512">
  <path fill="currentColor" fill-rule="evenodd" d="M54 98 L37 125 L30 145 L27 161 L26 340 L29 362 L36 384 L49 407 L68 427 L81 436 L95 443 L109 448 L129 452 L350 453 L372 450 L397 442 L415 432 L436 413 L450 392 L458 372 L463 347 L463 312 L470 308 L478 300 L484 287 L485 229 L482 218 L478 211 L470 203 L463 199 L462 156 L454 128 L439 102 L419 82 L392 67 L372 61 L350 58 L141 58 L114 62 L91 70 L71 82 Z M377 246 L381 239 L394 229 L449 228 L453 233 L453 278 L449 283 L401 283 L394 281 L387 277 L380 270 L376 262 Z M79 119 L92 107 L110 97 L127 92 L142 90 L350 90 L368 93 L380 97 L399 108 L414 123 L426 145 L431 166 L432 195 L394 196 L377 201 L367 207 L355 219 L348 231 L344 244 L343 259 L345 271 L352 287 L359 296 L370 305 L391 314 L432 316 L430 351 L424 371 L414 388 L399 403 L390 409 L371 417 L349 421 L141 421 L115 416 L98 408 L87 400 L75 387 L65 369 L60 353 L58 338 L58 173 L63 147 L71 130 Z"/>
  <path fill="currentColor" fill-opacity="0.55" d="M133 196 L139 204 L146 207 L281 207 L288 203 L291 198 L293 189 L287 179 L282 176 L146 176 L140 178 L134 185 Z"/>
</svg>

#### 3. Wallet Management — Filled Duotone (Active)
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512">
  <path fill="currentColor" fill-opacity="0.55" fill-rule="evenodd" d="M67 108 L58 120 L52 132 L52 135 L50 136 L46 148 L47 150 L44 158 L45 161 L43 164 L42 335 L44 353 L50 375 L61 395 L80 415 L90 422 L94 423 L95 425 L98 425 L107 430 L108 429 L109 431 L110 430 L123 434 L147 437 L357 436 L382 429 L383 430 L392 426 L393 424 L397 423 L414 412 L413 411 L417 409 L426 399 L439 377 L438 376 L443 364 L442 363 L447 340 L447 300 L398 300 L385 296 L370 285 L364 277 L359 264 L359 247 L361 240 L367 229 L380 217 L396 211 L447 211 L447 169 L439 134 L437 133 L433 122 L424 110 L410 96 L392 85 L391 86 L379 80 L357 75 L352 76 L349 74 L143 74 L130 77 L126 76 L115 80 L114 79 L102 83 L94 88 L93 87 Z M132 187 L136 180 L144 175 L282 175 L286 177 L293 185 L294 194 L291 201 L282 208 L144 208 L137 204 L132 196 Z"/>
  <path fill="currentColor" fill-rule="evenodd" d="M466 222 L462 217 L452 212 L396 213 L386 216 L372 226 L363 240 L360 254 L363 271 L369 281 L376 288 L394 297 L448 299 L455 298 L464 292 L469 281 L469 230 Z M134 188 L134 195 L137 201 L142 205 L149 207 L277 207 L285 204 L290 199 L292 194 L290 184 L284 178 L277 176 L149 176 L139 180 Z"/>
</svg>

#### 4. Profile Management — Unfilled (Inactive)
<!-- License: CC Attribution. Made by Saeedworks: https://dribbble.com/saeedworks -->
<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
  <g id="style=linear">
    <g id="profile">
      <path id="vector" d="M12 11C14.4853 11 16.5 8.98528 16.5 6.5C16.5 4.01472 14.4853 2 12 2C9.51472 2 7.5 4.01472 7.5 6.5C7.5 8.98528 9.51472 11 12 11Z" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
      <path id="rec" d="M5 18.5714C5 16.0467 7.0467 14 9.57143 14H14.4286C16.9533 14 19 16.0467 19 18.5714C19 20.465 17.465 22 15.5714 22H8.42857C6.53502 22 5 20.465 5 18.5714Z" stroke="currentColor" stroke-width="1.5"/>
    </g>
  </g>
</svg>

#### 4. Profile Management — Filled (Active)
<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
  <path d="M12 11C14.4853 11 16.5 8.98528 16.5 6.5C16.5 4.01472 14.4853 2 12 2C9.51472 2 7.5 4.01472 7.5 6.5C7.5 8.98528 9.51472 11 12 11Z" fill="currentColor"/>
  <path d="M5 18.5714C5 16.0467 7.0467 14 9.57143 14H14.4286C16.9533 14 19 16.0467 19 18.5714C19 20.465 17.465 22 15.5714 22H8.42857C6.53502 22 5 20.465 5 18.5714Z" fill="currentColor"/>
</svg>

### 7. Security, Auditability & Supply Chain Standards
- Enforce Google Sign-In verified email check (`anantisback47@gmail.com`) in both UI routing and Firestore Security Rules (`isAdmin()`).
- Log every balance adjustment, deposit approval/rejection, withdrawal payout/refund, and match settlement as an immutable `transactions` entry with `serverTimestamp()`.
- Protect against double-credits/double-refunds with Firestore `runTransaction` and client-side duplicate 12-digit UTR checks.
- Keep `.github/dependabot.yml`, `SECURITY.md` (`service.veloxyra@gmail.com`), and `.github/CODEOWNERS` active and enforced on protected branches.
```

---

## Quick Verification Checklist (Run After Updating Your Web Admin Panel)
- [ ] Firebase Web SDK connects to **named database** `ai-studio-android-velorixt-44205b64-b2ad-4a79-9df2-675b470d5c36` (not `(default)`).
- [ ] Admin Google Sign-In accepts only verified `anantisback47@gmail.com`.
- [ ] All date fields written by the Web Admin use `serverTimestamp()`.
- [ ] Room credentials write `roomPassword` (not `roomPass`), tournaments use `LIVE_SCRIM` (not `LIVE`), transactions use `title` (not `detail`), notifications use `body` (not `message`), and `system_config/global` uses `maintenanceMode` (not `isMaintenance`).
- [ ] 1-click Deposit Approve, Withdrawal Reject+Refund, Room Push, and Match Settle all use atomic transactions/batches and reflect instantly inside the Android app.
- [ ] Mobile viewport (`< 768px`) displays the frosted BitChord-style bottom dock with all 4 exact SVG icons and the detached circular Profile orb.

<sub>Synchronized with **VeloRix Android Client `V1-0.0-Dev`** (`com.tournaments.velorix`) • Live Named Firestore Schema • Maintained by **VX-ANANT**.</sub>
