# VELORIX ESPORTS ENGINE — END-TO-END USER WORKFLOW (`WORKFLOW.md`)

> **Living Backup Status**: Synced 2026-12-19 with live player app flow (`com.tournaments.velorix`, `V1-0.0-Dev`), BitChord `FloatingTabBar` + `GlassSelectionPill` AGSL Liquid Glass navigation, and 3D Y-axis Wallet card flip.

---

## STAGE 1: LAUNCH, AUTH & FRICTIONLESS 1-STEP ONBOARDING

1. **Ether Fabric Splash (`SplashScreen.kt`)**:
   - Initializes Firebase App Check (`AppCheckHelper.kt`) before any UI or Firestore calls.
   - Displays animated AGSL **Ether Fabric silk aurora** (`VelorixEtherFabricAmbientBackground`), prism aura rings, authentic `velorix_logo_image.png`, and `img_powered_by_android.png` footer.
2. **Video-Backdrop Frosted Auth (`AuthScreen.kt` & `GoogleAuthHelper.kt`)**:
   - Plays the full-bleed looping muted `res/raw/auth_bg_video.mp4` behind a frameless white `velorix_logo_image.png` crest and smooth bottom fade to `#000000`.
   - Attempts silent Jetpack `CredentialManager` sign-in; renders translucent frosted `Email or Phone` & `Password` inputs, `"Forgot Password?"`, solid white `"Sign In"` CTA, dark frosted `"Sign in with Google"` button (`ic_google_g.xml` + `GetSignInWithGoogleOption`), tappable `"Skill Gaming • 18+ Only • DPDP Compliant"` legal card, and Register toggle pill.
   - Automatically provisions `users/{uid}` in the named Firestore database if first login.
3. **Safety & Compliance Gate (`SituationGateOverlay`)**:
   - Automatically enforces external Admin Panel states (`system_config/global.maintenanceMode`, `profile.banned`, `profile.suspended`) over an Ether Fabric backdrop with `ic_warning_filled.png`.
4. **1-Step Onboarding (`OnboardingScreen.kt`)**:
   - Shown once for brand-new players (`matchesPlayed == 0 && freeFireId.isBlank() && loginStreak == 0`) with an optional **1-tap Skip**.
   - Collects Gamertag/IGN, optional Free Fire/BGMI UID, inline `Dark / Light / System` theme mode, PROG Act 2025 State of Residence, and 18+ Fair Play/DPDP consent.
   - Grants **+10 Welcome Combat Tokens** atomically with confetti & `DEPOSIT_POWER` SFX.

---

## STAGE 2: HOME ARENA, VEL-X-YRA GENESIS VAULT & 24x7 GEMINI SENTINEL

1. **Home Arena (`HomeScreen.kt`)**:
   - Top Ether Fabric halo, Squircle crest header, frosted glass VT balance chip, Live Notification Bell, and **24x7 Gemini Support Sentinel** orb.
   - Displays live `VelorixAnnouncementCard` banners, interactive **Vel-X-yra Genesis Drop Vault** Prism card (launches `VelorixGenesisGiftOverlay` unboxing celebration + daily streak claim), Featured Championship spotlight, minimal glass game filters, and atmospheric `TournamentArenaCard` lobbies.
2. **Hall of Champions & Holographic Lenticular Pass (`WinnersScreen.kt`)**:
   - Features the interactive drag-to-tilt **`VelorixLenticularCard`** (`ROYAL ARENA` / `GOLDEN CROWN` / `ELITE PRISM`, tap to cycle editions) above the metallic Gold/Silver/Bronze podium and live `/leaderboard` standings.
3. **Minimal Dark Glass Alerts & Notification Center (`NotificationOverlayAndSheet.kt`)**:
   - Automatically pops a Minimal Dark Glass notification card (`#10131A` @ 96%) with `ALERT_CHIME` or `ROOM_STAB` SFX when a new Firestore `/notifications` doc or T-15 Room ID arrives.
   - Opening the Bell launches the ScrollFade `NotificationCenterDialog` aggregating live `/notifications`, unlocked Room IDs, active `/banners`, and replied `/support_tickets`.
4. **24x7 Gemini Support Sentinel (`AiSupportSheet.kt` & `VelorixGeminiSentinel.kt`)**:
   - Streams real-time answers via Firebase AI Logic with live player wallet/streak context and zero-permission `PickVisualMedia` scoreboard image attachment.

---

## STAGE 3: TOURNAMENT DISCOVERY, SLOT MATRIX & T-15 ROOM REVEAL

1. **Matches Browser (`TournamentsScreen.kt`)**:
   - Search bar (`ic_untitledui_search`) + segmented glass phase bar (`All`, `Live`, `Upcoming`, `Done`).
2. **Tournament Detail & Interactive Slot Matrix (`TournamentDetailScreen`)**:
   - Shows `VelorixBeamCard(OCEAN)` **T-15 Room Credentials Vault** (1-tap copy when unlocked), prize breakdown (`Rank #1..#10` + Per-Kill Bounty), Fair Play rules, and interactive **Slot Matrix** where players select their exact free slot.
   - Confirming executes `VelorixRepository.joinTournament()` atomically (deducting up to 20% from Bonus VT -> Deposit VT -> Winnings VT), fires confetti + `JOIN_GROOVE` SFX, and opens the **Thermal Paper Receipt Printer**.

---

## STAGE 4: VELORIX VAULT, UPI DEPOSIT & THERMAL PAPER RECEIPTS

1. **3D Flip Virtual Card Vault (`WalletScreen.kt`)**:
   - Interactive `VelorixTiltCard` wrapping a true **3D Y-axis flip** (`0° <-> 180°`, horizontal drag or tap flip) between the customizable `VELORIX` virtual card (7 themes) and the metallic `REWARDS` card, plus quick top-up presets, tri-wallet limits, Combat Token conversion, and filterable ledger history.
2. **P2P-Safe UPI Deposit (`UpiPaymentQrDialog.kt` & `functions/index.js`)**:
   - Creates a `deposit_orders` document with a unique paise amount (`₹100.47`) and renders a dynamic ZXing UPI QR + UPI app chooser, auto-credited via `macrodroidPaymentWebhook` (`asia-south1`) or 12-digit UTR submission.
3. **Thermal Paper Receipt Printer (`VelorixTransactionReceiptDialog`)**:
   - Tapping any transaction slides crisp `#FDFCF9` monospace thermal paper smoothly out of a metallic top feed slot with a 22-tooth jagged bottom tear (`VelorixTornShape`).

---

## STAGE 5: GROUPED HYPEROS PROFILE, KYANT LIQUID SWITCHES & DPDP COMPLIANCE

- **Profile (`ProfileAndTicketsScreen.kt`)**: Prism Hero career card, `Light | Dark | System` selector, optical Liquid Glass toggles (`VelorixLiquidToggle`), cleanly grouped expandable rows (`Esports Identity & UPI`, `VRX Support Desk`, `Legal, Fair Play & PROG Hub`, `DPDP Privacy & Responsible Gaming`), and Sign Out / Account Erasure.
- **Persistent Navigation (`LiquidGlassBottomBar.kt`)**: Scroll-collapsing **BitChord `FloatingTabBar`** (`Home`, `Matches`, `Wallet`) with lifted refractive `GlassSelectionPill` (drag-to-scrub + tactile ticks), detached circular `Profile` Avatar Orb, and docked `BitChordLiveMatchAccessory` when a Room ID is live (falls back to Haze capsule on API 29–30).
