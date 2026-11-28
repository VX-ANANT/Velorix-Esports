<p align="center">
  <img src="https://github.com/VX-ANANT/Velorix-Esports/blob/main/Releases/velorix_release_banner.png?raw=true" width="100%" alt="VeloRix V1-0.0-Dev Initial Android Release" />
</p>

## Initial Android Release (`// public preview`)

Initial public preview build (`V1-0.0-Dev`) of **VeloRix Esports Championship Platform** for Android — engineered for real-time tournament discovery, custom room lobby orchestration, squad management, and automated wallet payouts across **Free Fire Max**, **BGMI**, **Clash Squad (4v4)**, and **Lone Wolf (1v1 / 2v2)**.

## Changelog

* **Tournament Discovery & Atomic Slot Mutex:** Real-time lobby browser with sub-15ms state synchronization across Firebase Realtime Database and Cloud Firestore. Enforces atomic slot reservation locks across Solo, Duo, and 4v4 Squad brackets to prevent slot collisions during registration.
* **Custom Room Lobbies & T-15m Credential Vault:** Time-gated room distribution that reveals Custom Room ID and Password credentials `15 minutes` prior to match start. Copying room passwords applies Android 13–15 `ClipDescription.EXTRA_IS_SENSITIVE` flags to automatically mask credentials (`••••••••`) in the system clipboard overlay during live streams.
* **Live Match Mini-Player & Direct Game Launch:** Persistent status bar above the navigation dock featuring a second-by-second countdown timer (`Starts in MMm SSs` / `STARTING NOW`) and a 1-tap **Copy Room ID & Launch Game** action that deep-links directly into **Free Fire Max** or **BGMI**.
* **Squad Management & Multi-Position Standings (`#1..#N`):** Full-roster match tracking that records exact placement (`#1..#N`), eliminations, placement prizes, and per-kill bounties for every participant, paired with Top-3 podium summaries and single-dispatch push notifications.
* **Wallet, UPI 2.0 Escrow, Redeem Code Vault & Voucher Payouts:** Direct UPI 2.0 intent checkout (Google Pay, PhonePe, Paytm, FamApp) and dynamic QR generation (`veloxyra.anant@fam`) with 1-tap UPI ID copy, 12-digit UTR anti-replay verification, promo/event **Redeem Code Vault** (`+VT` & `+Combat Tokens`), and withdrawable **Redeem Code Vouchers** (Google Play, Free Fire Diamonds, BGMI UC) alongside UPI bank transfers.
* **Unified Request Hub, Admin Panel Sync & In-App Ticket Tracker (`My Tickets`):** All support requests, ban/suspension appeals, manual deposits, UPI & voucher withdrawals, account deletions, and banner feedback await real-time cloud persistence across unified Firebase Realtime Database (`admin_requests/all`, `support_tickets`, `reports`, and channel nodes) and Cloud Firestore (`admin_requests`, `support_tickets`, `reports`, and channel collections) queues. Track live `OPEN` / `IN REVIEW` / `RESOLVED` statuses, copy `VRX-XXXXXX` ticket IDs, view Admin replies, and submit new tickets directly from **Profile → My Tickets**, **Customer Support**, **Settings**, or inline on **Ban/Suspension** screens.
* **HyperOS / Android Home Screen Match Radar Widget:** Redesigned AMOLED glass bento widget with structured stat chips, downsampled LRU-cached rounded thumbnails, live Firebase RTDB + Room sync on tap (`↻` with instant `SYNCING...` indicator), per-widget cycling (`1/N ▸`), responsive resizing, and foreground Activity trampoline for **PLAY ▸** (`COPY & PLAY`) so Android 10–15 clipboard copy and Free Fire / BGMI launch work reliably.
* **Liquid Glass Navigation, 120fps Performance, Edge-to-Edge Dialogs, Scroll-Aware Live Pill & Zero-Crash Resource Parity:** GPU-friendly slide+fade tournament transitions, exact `ScrollState`-bound `Live • Slot #N` pill (fades out cleanly before the collapsed header title appears), HyperOS/Android 15 display-cutout + reliable system-bar inset handling across all bottom sheets & dialogs so buttons never clip off-screen, pure AMOLED `#000000` cold-start window background, full 48/48 core resource parity (`R.font.gff_devanagari_medium` and all core drawables/audio restored and pinned in `keep.xml` to eliminate startup `NoSuchFieldError`), eliminated idle 1-second timer recompositions & dead blur animations, `O(1)` ticket/joined lookup maps, and `LazyColumn` `contentType` slot reuse across **60Hz / 90Hz / 120Hz / 144Hz** displays.
* **6-Layer Gemini AI Sentinel & 24x7 Support:** Integrated match verification and player support assistant protected by XML `<user_query>` sandboxing, prompt-injection filtering, scoreboard screenshot magic-byte validation, zero-trust financial write guards, and PII redaction.
* **Android 15 Predictive Back & Hardware LRA Haptics:** Native Android 14/15 `PredictiveBackHandler` gesture transitions with real-time finger tracking and Android 12–15 `VibrationEffect.Composition` hardware primitives (`PRIMITIVE_QUICK_RISE`, `PRIMITIVE_CLICK`, `PRIMITIVE_TICK`).
* **Dynamic Launcher Shortcuts & DPDP Compliance:** Long-press app icon shortcuts for **My Active Match**, **Live Matches**, **Wallet & UPI**, and **24x7 Support**, alongside 1-tap portable JSON data export and account deletion controls.

## Install

**Android (7.0 / API 24 – Android 15 / API 35):** Initial public preview release (`V1-0.0-Dev`) signed with VeloRix's deterministic release key (`com.tournaments.velorix`). Download [`velorix.apk`](https://github.com/VX-ANANT/Velorix-Esports/raw/main/APK_DOWNLOAD/velorix.apk) (`27.63 MB`, unshrunk multi-DEX — no destructive R8 minification/obfuscation, SHA-256: `23d1ca94272ccbc2d2c320062434b9430d7b2ca98a1fd1389c11e0aaf68a8eff`) built for `arm64-v8a` (64-bit Android smartphones, gaming phones, and foldables).

**Future Updates:** Subsequent builds share the same signing certificate and in-app OTA update pipeline, installing directly over `V1-0.0-Dev` while preserving local match history and session data.

**Runtime Requirements:** Android 7.0+ (Android 12–15 recommended for Liquid Glass blur, Predictive Back gestures, Sensitive Clipboard masking, and LRA haptic primitives) and an active Wi-Fi or mobile data connection without VPN/proxy routing during tournament check-in.

---

**Support Channel (Discord)**  
https://discord.gg/ghxrpQAAC2

**Official Links**  
[Download `velorix.apk` (`V1-0.0-Dev`)](https://github.com/VX-ANANT/Velorix-Esports/raw/main/APK_DOWNLOAD/velorix.apk) • [Patreon (`@Anant_sgh`)](https://patreon.com/Anant_sgh) • [Instagram (`@anant_sgh`)](https://instagram.com/anant_sgh) • [X (`@Anant__sgh`)](https://x.com/Anant__sgh)
