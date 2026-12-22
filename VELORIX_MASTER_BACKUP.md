# VELORIX ESPORTS — MASTER LIVING BACKUP & RECOVERY BLUEPRINT (`VELORIX_MASTER_BACKUP.md`)

> **Standing Living-Backup Rule**: This file — alongside `ARCHITECTURE.md`, `DESIGN.md`, `WORKFLOW.md`, and `SYNC_ARCHITECTURE.md` — is continuously updated on every development milestone so the complete Frontend, UI/Design System, Audio/Widget, ViewModel, and Backend (Firestore + Security Rules + Cloud Functions) architecture is always safely documented for instant recovery.
>
> **Last Synced**: 2026-12-19 | **App Version**: `V1-0.0-Dev` | **Package**: `com.tournaments.velorix` | **Edition**: Player App (Zero Admin Write Controls) | **Glass Engine**: Vendored BitChord (`kushagrasinghx/BitChord`) + Kyant0/backdrop v2.0.0 AGSL Lens

---

## 1. PLATFORM & BACKEND IDENTITY

| Key | Verified Live Value |
| :--- | :--- |
| **App Name** | `Velorix` (`res/values/strings.xml` & `metadata.json`) |
| **Application ID / Namespace** | `com.tournaments.velorix` |
| **Version** | `versionCode = 1`, `versionName = "V1-0.0-Dev"` |
| **SDK Targets** | `compileSdk = 35`, `targetSdk = 35`, `minSdk = 29`, JVM `17` |
| **Firebase Project ID** | `velorix-tournaments` |
| **Named Firestore Database ID** | `ai-studio-android-velorixt-44205b64-b2ad-4a79-9df2-675b470d5c36` |
| **Authentication** | Firebase Auth + Jetpack `CredentialManager` (`GetSignInWithGoogleOption`) |
| **AI Backend** | Firebase AI Logic (`Firebase.ai`) + Firebase App Check (`configureAppCheck` before UI) |
| **Cloud Function Webhook** | `functions/index.js` -> `macrodroidPaymentWebhook` (`asia-south1`, secret `VELORIX_BANK_WEBHOOK_SECRET`) |
| **Default Merchant UPI** | `veloxyra.anant@fam` (`Velorix Esports`, remotely overridable via `system_config/global`) |
| **Official Support Email** | `service.veloxyra@gmail.com` |
| **External Admin Boundary** | Strictly NO admin UI or admin write functions inside player APK (`isAdmin()` enforced server-side in `firestore.rules` for the separate Admin Panel). |

---

## 2. COMPLETE FRONTEND & KOTLIN SOURCE INVENTORY (75+ FILES)

### 2.1 Entry Point & Hardware Lifecycle
- `app/src/main/java/com/tournaments/velorix/MainActivity.kt`
  - Configures Firebase App Check (`configureAppCheck(this, intent)`) before Compose content.
  - Enforces **90Hz / 120Hz / 144Hz peak display refresh rate** via `preferredDisplayModeId` on `onResume()`.
  - Runs **2.5s debounced `ConnectivityManager.NetworkCallback`** to show `ConnectivityStatusBanner` without Wi-Fi/5G handoff flicker.
  - Manages Splash -> Credential Manager Auth -> 1-Step Onboarding -> Main Authenticated Shell (`VelorixTab` navigation + Adaptive `VelorixNavigationRail` at `>= 600dp`).
  - Records opaque-painted `rememberLayerBackdrop(onDraw = paintBackdrop)` (`LocalAppBackdrop`) + `.nestedScroll(navBarScroll)` (`rememberFloatingTabBarScrollConnection()`) alongside `.hazeSource(state = hazeState)` so BitChord's AGSL refraction lens and Haze both stay sharp with zero transparent text leaks.
  - Persists theme mode (`DARK`/`LIGHT`/`SYSTEM`), Liquid Glass settings (`liquid_glass_enabled`, `liquid_glass_performance`, `reduce_dynamic_blur`, `liquid_glass_blur`), and custom avatar selection (`custom_avatar_selection_$uid`).

### 2.2 Audio Engine
- `app/src/main/java/com/tournaments/velorix/audio/VelorixSoundEngine.kt`
  - Low-latency `SoundPool` engine playing the 5 authentic studio WAV files bundled in `res/raw/` (`sfx_billie_groove.wav`, `sfx_smooth_stab.wav`, `sfx_beatit_power.wav`, `sfx_bad_snap.wav`, `sfx_thriller_chime.wav`) honoring `velorix_prefs["sfx_enabled"]`, `sfx_gain` (0–100%), and `haptics_enabled`.

### 2.3 Data, Auth, AI & Repository Layer
- `app/src/main/java/com/tournaments/velorix/data/AppCheckHelper.kt` — App Check debug/PlayIntegrity initialization from launch intent.
- `app/src/main/java/com/tournaments/velorix/data/GoogleAuthHelper.kt` — `attemptSilentGoogleSignIn`, `interactiveGoogleSignIn`, and `NonCancellable` `safeGoogleSignOut`.
- `app/src/main/java/com/tournaments/velorix/data/FirestoreErrorHandler.kt` — Structured JSON Firestore exception logger (`OperationType`).
- `app/src/main/java/com/tournaments/velorix/data/VelorixGeminiSentinel.kt` — 24x7 Firebase AI Logic streaming assistant supporting multimodal scoreboard image verification.
- `app/src/main/java/com/tournaments/velorix/data/VelorixModels.kt` — `@Keep @IgnoreExtraProperties` models (plain `id` fields without `@DocumentId` to prevent Firestore collision exceptions when documents store an `id` field): `UserProfile`, `Tournament` (with `bannerUrl`), `TournamentParticipant` (with `checkedIn`), `LobbyChatMessage`, `TransactionRecord`, `DepositOrder`, `WithdrawalRequest`, `SupportTicket`, `BannerItem`, `LeaderboardEntry`, `SystemAppConfig`, `NotificationItem`, `SentinelChatMessage`, `SituationPreviewType`, `TournamentStatus`.
- `app/src/main/java/com/tournaments/velorix/data/VelorixRepository.kt` — Player-only Firestore named-DB repository: real-time observers safely mapping `.copy(id = snap.id)` inside `runCatching` (`observeUserProfile`, `observeTournaments`, `observeParticipants`, `observeMyParticipations`, `observeLobbyMessages`, `observeTransactions`, `observeDepositOrders`, `observeNotifications`, `observeWithdrawals`, `observeSupportTickets`, `observeBanners`, `observeLeaderboard`, `observeSystemConfig`) + atomic actions (`joinTournament` with preferred slot matrix support, `sendLobbyMessage`, `toggleParticipantCheckIn`, `checkTournamentRoomCredentials`, `createDepositOrder`, `submitDepositUtr`, `cancelDepositOrder`, `checkDepositOrderStatus`, `requestWithdrawal`, `claimDailyLoginStreak`, `convertCombatTokens`, `completeOnboarding`, `updateProfileDetails`, `activateCoolingOff`, `createSupportTicket`, `deleteAccountData`).
- `app/src/main/java/com/tournaments/velorix/data/VelorixUtils.kt` — VT currency formatting, unique paise deposit generator, order/ticket/referral/VLX tournament codes, Calendar event intent launcher, zero-permission Photo Picker internal avatar copy (`copyAvatarUriToInternalStorage`), cache cleanup (`clearAppCacheKb`), VPN & emulator checks, sensitive clipboard copy, UPI deep-link & esports game launcher.

### 2.4 State Management (MVVM)
- `app/src/main/java/com/tournaments/velorix/viewmodel/VelorixViewModel.kt`
  - Player-only `StateFlow` streams + `sfxEvents: SharedFlow<VelorixSfx>` + mutex-protected financial & join actions + 30s UTR rate-limit + DPDP JSON exporter + Gemini Sentinel streaming chat state.

### 2.5 Theme & Design Tokens
- `app/src/main/java/com/tournaments/velorix/ui/theme/Color.kt` — Pure AMOLED `#000000` canvas, Light Porcelain `#F5F6FA`, Dark Obsidian cards (`#101217` / `#171920` / `#23262F`), Royal Blue (`#3B63D6` / `#4C7BF4`), Obsidian Copper (`#B3582E`), Emerald/Mint (`#34C77B` / `#53C48A`), Coral Danger (`#E25D5D`), and Thermal Paper (`#FDFCF9`) tokens.
- `app/src/main/java/com/tournaments/velorix/ui/theme/Theme.kt` — `VelorixTheme(themeMode: "DARK" | "LIGHT" | "SYSTEM")` + `LocalVelorixDarkTheme` CompositionLocal.
- `app/src/main/java/com/tournaments/velorix/ui/theme/Type.kt` — Unified authentic **GFF Devanagari** (`gff_devanagari_regular.ttf`, `gff_devanagari_medium.ttf`, `gff_devanagari_bold.ttf`) powering all 15 M3 `VelorixTypography` slots and typography aliases across the entire app.

### 2.6 UI Screens (12 Screen Files)
- `app/src/main/java/com/tournaments/velorix/ui/screens/AuthScreen.kt` — Ether Fabric instant fallback + full-bleed looping `res/raw/auth_bg_video.mp4` (`TextureView` + `MediaPlayer` via `openRawResourceFd`), frameless white `velorix_logo_image.png` crest, frosted glass `"Sign in to continue"` pill, translucent frosted `Email or Phone` & `Password` inputs with `haze_noise.webp` grain and Iconsax icons, `"Forgot Password?"` pill, solid white `"Sign In"` CTA, `"OR"` divider, dark frosted `"Sign in with Google"` button (`google_favicon_2025.png` + Jetpack Credential Manager), compliance card opening `LegalAndAboutDialog`, and bottom Register mode toggle pill.
- `app/src/main/java/com/tournaments/velorix/ui/screens/OnboardingScreen.kt` — Ether Fabric backdrop + Prism Beam 1-step setup (Skip option, IGN, optional Game UID, Dark/Light/System theme selector, PROG State chips, 18+ consent, +10 Welcome Combat Tokens).
- `app/src/main/java/com/tournaments/velorix/ui/screens/HomeScreen.kt` — Pure `#000000` AMOLED Home screen matching original design: circular Google photo avatar + verified badge + chevron (`home_account_switcher_trigger`, opening `BitChordAccountPopup`) + `● Cloud Online`, Gemini squircle + Notification Bell with numeric badge + `VT` wallet pill, `DAILY MISSIONS & STREAK` (`1 CLAIMABLE`, `🔥 1d`, `View All →`, horizontal Mission carousel with white-bordered claimable card & Hall of Champions shortcut), dark emerald `LIVE CLOUD SYNC • Live Synced` strip, `BROWSE MATCHES` (`ALL`, `SURVIVAL MODE`, `CLASH SQUAD`, `LONE WOLF`, pill search bar), and full-bleed hero `TournamentArenaCard` feed.
- `app/src/main/java/com/tournaments/velorix/ui/screens/TournamentsScreen.kt` — Pure `#000000` AMOLED **MY MATCHES** (`MY ESPORTS CAMPAIGN`) hub: top-right royal-blue `HISTORY` button, dual-group horizontal pills (`ALL GAMES`/`BGMI`/`FREE FIRE`/`CODM` + electric-blue `ANY FEE`/`FREE`/`PAID`), `UPCOMING | COMPLETED` underline tabs, enrolled match cards with `#VLX`, white game badge, status, tappable emerald `PASS #N` QR modal trigger, hero thumbnail, room credential lock/copy bar, live animated `I'M READY (CHECK-IN)` <-> `✓ CHECKED IN • READY` toggle, `INVITE SQUAD` share action, and crisp bordered empty states.
- `app/src/main/java/com/tournaments/velorix/ui/screens/TournamentHistoryScreen.kt` — Official Archive **Tournament History** screen: back/refresh header, `SETTLEMENT OVERVIEW` card (`COMPLETED`, `DISBURSED ₹`, `YOUR WINNINGS ₹`, `SETTLED` pill), pill search bar, `ALL`/`MY MATCHES`/`FREE FIRE INDIA`/`BGMI`/`PAID`/`FREE` filters, completed cards, and `Sync History` empty state.
- `app/src/main/java/com/tournaments/velorix/ui/screens/TournamentDetailsScreen.kt` — Full edge-to-edge parallax hero artwork + dynamic ambient gradient tint, Haze-frosted collapsing top bar with clickable `● Live • Slot #N` status card & armed Match Alert bell, hero badges + 3-column metrics, sticky 4-tab bar (`DETAILS`, `LOBBY CHAT`, `PRIZE POOL`, `RULES`), Room Access, Live Lobby Capacity (`I'M READY` check-in, `INVITE SQUAD`, slot chips), tappable Joined Players roster, animated Prize Pool Donut Chart + Standing Payouts, numbered Rules & Fair Play, real-time Firestore Lobby Chat with channel filters, floating expandable cyan-rimmed Room Vault card (`Check Again Now` / live credentials), and sticky bottom bar (`ENTRY FEE` + `JOIN MATCH` / white `MATCH PASS • #N`).
- `app/src/main/java/com/tournaments/velorix/ui/screens/WinnersScreen.kt` — Subtle `img_mobile_hero_community.jpg` global arena radar backdrop, interactive 3D-tilting **`VelorixLenticularCard`** collector pass, metallic gradient Hall of Fame podium, and live Firestore `/leaderboard` standings.
- `app/src/main/java/com/tournaments/velorix/ui/screens/WalletScreen.kt` — Pure `#000000` AMOLED `wallet & cards,` hub: flip/refresh header, true **3D Y-axis flip card** (`0° <-> 180°`, counter-rotated non-mirrored back face, camera perspective `14f * density`, drag + tap flip wrapped in `VelorixTiltCard`) between `VELORIX` customizable virtual card (7 themes) and `REWARDS` metallic silver card (EMV chips + ID-derived 16-digit card numbers), 4 circular quick actions (`Rewards Card`, Royal Blue `Withdraw`, `Exchange`, `Card Info`), `quick top-up` (4 circular `VT 50/100/200/500` presets + custom amount + Royal Blue `Add Funds to Wallet` CTA), `balance & limits` (ratio bar, Deposited, Withdrawable, Reward Tokens + Convert, Partner Referral with Copy/Share), and filterable color-coded `history` (`All`, `Deposits`, `Payouts`, `Matches`, `Rewards`) launching the Thermal Paper Receipt Printer.
- `app/src/main/java/com/tournaments/velorix/ui/screens/ProfileAndTicketsScreen.kt` — Adaptive Dark/Light 1:1 **Profile Settings** hub: top header (QR, About, Settings, inline Edit/Save), circular avatar + camera badge + `Change Profile Picture` pill + high-contrast `Esports Passport & QR Check-In`, `App Rewards & Token Converter` (`Wallet Balance`, `Token Balance`, `Exchange Rate`, `Level Progress`, `Login Streak`), `App Appearance & Theme` (`System Match` liquid toggle + `Light`/`Dark`/`System` cards with active dot), `General Information`, `Gaming Identity`, `Career Statistics` (3 circular stat icons), `Tournament History` (empty folder state + `VIEW FULL TOURNAMENT HISTORY & PAYOUTS`), `Referral & Invite Program` (Copy/Share + friend invite redeem), `Notification Center` (`View Alert History` + `X New` badge), `Help & Customer Support` (`Launch Gemini Assistant`, `Redeem Code & Gift Vouchers`, `Report / Request`, `My Tickets`), dark `About` & `Lead Architect & Developer` (`VX-ANANT`) cards, crimson `Danger Zone` (`EXPORT ACCOUNT DATA`, `LOGOUT OF THIS DEVICE`, `DELETE ACCOUNT`), and `SOVEREIGN SKILL CITADEL // INDIA DPDP ACT 2023` footer.
- `app/src/main/java/com/tournaments/velorix/ui/screens/AboutAndSettingsScreens.kt` — Full-screen **About** (`VELORIX` crest, `v1.0.0-dev`, tappable `PROPRIETARY` gold badge + copyright footer, `AUTHOR & CREATOR`, 8 `LEGAL & COMPLIANCE` rows including Proprietary License/EULA & Open-Source Notices, `SUPPORT & DONATE`, `COMMUNITY`, interactive `ATTRIBUTIONS & SPECIAL THANKS`, 3 gradient `PLATFORM ECOSYSTEM & DIRECT CONTACT` cards) and **App Settings & Info** (`ABOUT THE DEVELOPER`, `APPEARANCE & DISPLAY` + `Liquid Glass (Beta)`, `SOUND EFFECTS & TACTILE HAPTICS` with live `SFX Gain` liquid slider, `SPECIFICATIONS & DIAGNOSTICS` with tappable `Proprietary (All Rights Reserved)` license row + `Clear Temporary Cache`, `SUPPORT & ARENA CONTROLS`, `VISUAL GUIDE` carousel, and `LEGAL, COMPLIANCE & POLICIES`).
- `app/src/main/java/com/tournaments/velorix/ui/screens/ProfileModals.kt` — BitChord frosted-glass Profile modals: `ProfileAvatarImage`, `EsportsPassportQrModal` (ZXing QR + centered VeloRix crest + Copy/Share), `ChooseAvatarBitChordModal` (zero-permission Android Photo Picker `PickVisualMedia` + 8 presets + Remove Photo), `DeveloperInfoBitChordModal`, `ReportRequestBitChordModal` (7 issue categories writing real Firestore `support_tickets`), `MyTicketsBitChordModal`, `RedeemVoucherBitChordModal`, `LiquidGlassSettingsBitChordModal`, and local-only `LocalDiagnosticsAudioTesterModal`.
- `app/src/main/java/com/tournaments/velorix/ui/screens/AiSupportSheet.kt` — 24x7 Gemini Support Sentinel modal with zero-permission Android Photo Picker (`PickVisualMedia`) for scoreboard screenshot verification.

### 2.7 Reusable UI Components, BitChord Liquid Glass Engine & Widget (59 Files)
- **`ui/components/backdrop/` (28 files — vendored Kyant0/backdrop v2.0.0, Apache-2.0)**:
  - Root (6): `Backdrop.kt`, `BackdropEffectScope.kt`, `DrawBackdropModifier.kt`, `Platform.kt`, `RuntimeShader.kt`, `RuntimeShaderCache.kt`
  - `backdrops/` (7): `Backdrop.kt`, `CanvasBackdrop.kt`, `CombinedBackdrop.kt`, `EmptyBackdrop.kt`, `LayerBackdrop.kt`, `LayerBackdropModifier.kt` (record-once-and-blit), `SnapshotBackdrop.kt`
  - `effects/` (4): `Blur.kt`, `ColorFilter.kt`, `Lens.kt` (SDF rounded-rect refraction + chromatic aberration + depth), `RenderEffect.kt`
  - `highlight/` (3): `Highlight.kt`, `HighlightModifier.kt`, `HighlightStyle.kt` (directional specular glass rim)
  - `internal/` (7): `InverseLayerScope.kt` (patched: `blendMode`/`colorFilter` non-override for Compose UI 1.7.8), `LayerRecorder.kt`, `Outline.kt`, `Paint.kt`, `RenderEffect.kt`, `Shaders.kt` (AGSL shaders), `ShapeProvider.kt`
  - `shadow/` (4): `InnerShadow.kt`, `InnerShadowModifier.kt`, `Shadow.kt`, `ShadowModifier.kt`
- **`ui/components/floatingtabbar/` (2 files — copied verbatim from `kushagrasinghx/BitChord`)**:
  - `FloatingTabBar.kt` (scroll-collapsing `SharedTransitionLayout` floating bar, `FloatingTabBarScrollConnection`, `ExpandedBar`, `InlineBar`, `StandaloneTab`, `LocalGlassExport`, horizontal drag-to-scrub with `VelorixUtils.performTactileTick(view)`, wired to `isVelorixReducedMotionEnabled` & `LocalVelorixReduceDynamicBlur`)
  - `GlassSelectionPill.kt` (`GlassPillMotion` + `PillSquashModel` lifted refractive glass lens pill, wired to `LocalVelorixGlassPerformance`)
- `app/src/main/java/com/tournaments/velorix/ui/components/ContinuousCornerShape.kt` — Apple 60.7% corner smoothing (`GLASS_CORNER_SMOOTHING = 0.607f`), `CornerBasedShape` compatible with lens/highlight shaders, plus uniform `ContinuousCornerShape(radius: Dp)` factory.
- `app/src/main/java/com/tournaments/velorix/ui/components/BitChordLiquidGlass.kt` — Integration glue aliasing `LocalLiquidGlassEnabled -> LocalVelorixLiquidGlassEnabled`, exporting `GlassSpring (0.72f, 320f)`, `LocalAppBackdrop`, `LocalGlassExport`, `isGlassSupported()`, `glassContentColor()`, `glassIndicatorColor()`, and `Modifier.liquidGlass(shape, surfaceTint)` (`1.25f` vibrancy boost, `0.5f` performance downscale, `DisableBlendEffects` monochrome fallback).
- `app/src/main/java/com/tournaments/velorix/ui/components/BitChordGlassPrimitives.kt` — `bitChordSpecularRim`, `bitChordInnerBevel`, `bitChordAmbientShadow`, `bitChordGlassSurface`, and `CoverPlaceholder` (`#0E1015 -> #171A21` shimmer for tournament banners).
- `app/src/main/java/com/tournaments/velorix/ui/components/AppLanguageDialog.kt` — 1:1 frosted glass **App Language** dialog (`ContinuousCornerShape(28.dp)`, `FLAG_BLUR_BEHIND`, 8 languages, `AppCompatDelegate.setApplicationLocales` per-app locale sync).
- `app/src/main/java/com/tournaments/velorix/ui/components/BitChordAccountPopup.kt` — Top-anchored BitChord Liquid Glass `"Switch account"` popup using live `LocalAppBackdrop` + `Modifier.liquidGlass(...)` + `ContinuousCornerShape(28.dp)` (rendered directly in `MainActivity`'s root `Box`, never in a separate `Dialog` window), with GPU blur-to-sharp spring enter/exit, `BackHandler`, active player checkmark row, and 5 real wired action rows (`Switch account`, `Manage profile`, `Quick wallet`, `Sign out`, and `Settings` jumping directly to `ProfileSubPage.SETTINGS`).
- `app/src/main/java/com/tournaments/velorix/ui/components/BitChordEdgeChrome.kt` — Exact 1:1 `BitChordIosSwitch` (`#22C55E` green toggle), `BitChordGlassBackButton` (`44.dp` circular glass button with `48.dp` target, optional live `Backdrop` `14.dp` blur at `0.5f` scale, inner bevel & specular rim), and `BitChordTopFadeBlur` (real dual-band `LayerBackdrop` GPU `RenderEffect` progressive blur via `Modifier.drawBackdrop` at `0.5f` scale: `10.dp` full-height + `24.dp` upper-zone masked with `BlendMode.DstIn` inside `CompositingStrategy.Offscreen`, max `0.22f` tint, `chromeHeight = 44.dp`; gradient fallback only on API < 31 or when `progressiveBlur == false` / `reduceDynamicBlur == true`).
- `app/src/main/java/com/tournaments/velorix/ui/components/TournamentContextMenu.kt` — Exact 1:1 `HeldContextMenu` + `IosMenu` + `SongActionsMenu` frosted popup (`fillMaxWidth(0.72f)`, max `290.dp`, `ContinuousCornerShape(28.dp)`, top 3-icon strip `Save Match | Check-In | Share`, grouped `48.dp` rows, `20.dp` background blur, spring physics).
- `app/src/main/java/com/tournaments/velorix/ui/components/BitChordSettingsSections.kt` — 6-toggle `BitChordAppearanceSettingsCard` (`reduce_animation`, `reduce_dynamic_blur`, `disable_blend_effects`, `liquid_glass_enabled`, `liquid_glass_performance`, `progressive_blur`) + 1:1 `PerformanceSettingsScreen` (`High performance mode` + `60 Hz | 90 Hz | 120 Hz` selector).
- `app/src/main/java/com/tournaments/velorix/ui/performance/DisplayRefreshRates.kt` — Hardware `Display.Mode` detection & live refresh-rate application (`preferredDisplayModeId` + `preferredRefreshRate`).
- `app/src/main/java/com/tournaments/velorix/ui/components/LiquidGlassBottomBar.kt` — `@OptIn(ExperimentalSharedTransitionApi::class)` VeloRix dock wrapper running BitChord's `FloatingTabBar` (`mergeStandaloneWhenExpanded = false`) on API 31+ (`Home`, `Matches`, `Wallet` + animated detached circular `Profile` orb `AnimatedProfileOrbContent` with external `Animatable`, optical blur morph & extracted avatar ring tint + docked `BitChordLiveMatchAccessory`) with seamless fallback on API 29–30, plus the pure 5-stop eased black `VelorixBottomFadeScrim` (`navigationBarHeight + 116.dp` / `+ 186.dp` with live match bar, zero blur).
- `app/src/main/java/com/tournaments/velorix/ui/components/ProfileColorExtractor.kt` — Zero-dependency 36-bin saturation-weighted hue extractor driving YouTube-style ambient Profile header wash and tonal button/pill/ring accents (`rememberProfileEssencePalette`).
- `app/src/main/java/com/tournaments/velorix/ui/components/VelorixEmptyState.kt` — 8 unique interactive mini-app empty states (TrustVest draggable X-ray magnifying glass for Wallet, tap-to-ping Radar, slide-to-peel QR Room Pass, scrubbable Podium Equalizer, Magnetic Orbiting Seats, Signal Waveform, Pull-down Dossier Folder, and Swipe-to-cycle Alert Deck).
- `app/src/main/java/com/tournaments/velorix/ui/components/VelorixThinkingOrbs.kt` — Zero-dependency pure Compose 2D Canvas Thinking Orbs engine (all 9 semantic states from `Jakubantalik/thinking-orbs` / `yogesharc/thinking-orbs`) + orb-paired `VelorixSkeletonTournamentFeed` & `VelorixSkeletonLedgerFeed`, wired through upgraded GPU `RenderEffect` `VelorixSkeletonReveal` across Home, Matches, Wallet, Settled Standings, Gemini AI Support, Auth, Onboarding, and Join flows.
- `app/src/main/java/com/tournaments/velorix/ui/components/VelorixTransitions.kt` — 15 native Compose ports of `transitions.dev` animations with reduced-motion checks (`ANIMATOR_DURATION_SCALE == 0f`).
- `app/src/main/java/com/tournaments/velorix/ui/components/VelorixAdaptiveLayout.kt` — Display-adaptive metrics, `VelorixTopFadeScrim` (passing `chromeHeight = 44.dp` and `LocalAppBackdrop.current` to `BitChordTopFadeBlur`), refined micro-slide `velorixPushSlideTransition`, and zero-jank GPU `RenderEffect` `velorixFocusBlurModifier`.
- `app/src/main/java/com/tournaments/velorix/ui/components/VelorixLiquidGlass.kt` — Shared `LocalVelorix*` CompositionLocals (including `ReduceAnimation`, `DisableBlendEffects`, `ProgressiveBlur`), real `dev.chrisbanes.haze` GPU `velorixKyantLiquidGlass` & upgraded `velorixHazeFrostedSurface` (`hazeEffect` + `ContinuousCornerShape(28.dp)`), `VelorixBitChordModalOverlay` (`ContinuousCornerShape(28.dp)` + translucent gradient + specular rim + `MODAL_*` open/close animation), `VelorixBitChordDialog`, `VelorixLiquidToggle`, `VelorixLiquidSlider`, and `VelorixBrandToastPill`.
- `app/src/main/java/com/tournaments/velorix/ui/components/TournamentDetailsModals.kt`, `WalletModals.kt`, `VelorixEtherFabric.kt`, `SplashScreen.kt`, `TournamentCards.kt`, `UpiPaymentQrDialog.kt`, `VelorixEffects.kt`, `NotificationOverlayAndSheet.kt`, `SettledMatchCard.kt`, `SettledLedgerDrawer.kt`, `LobbyChatHud.kt`, `HomePopups.kt`.
- `app/src/main/java/com/tournaments/velorix/data/AdminPushModels.kt`, `EncryptedPrefs.kt`, `ApkUpdateDownloader.kt`, `AdminPushController.kt` & `ui/components/AdminPushOverlays.kt` — Real-time Admin Manual Push receiver (`app_config/system_status`, `app_config/android_release`, `broadcasts`, `users/{uid}/alerts`, `tournaments/{matchId}/room_credentials`), strict P1–P6 priority engine, Keystore AES-256-GCM LRU dedup (100 IDs), HTTPS + SHA-256 verified `FileProvider` APK updater, and Liquid Glass blocking gates/floating banners.
- `app/src/main/java/com/tournaments/velorix/widget/VelorixHyperOsWidgetProvider.kt` — Live HyperOS Home Screen Match Radar Widget.

### 2.8 BitChord Liquid Glass Exact Recovery Recipe (No-Code Backup)
If rebuilding from scratch without source snippets:
1. Clone `https://github.com/kushagrasinghx/BitChord` and copy `ui/components/backdrop/`, `ui/components/floatingtabbar/`, `ContinuousCornerShape.kt`, and `LiquidGlass.kt` (`BitChordLiquidGlass.kt`).
2. Rename `com.music.bitchord` -> `com.tournaments.velorix`.
3. In `backdrop/internal/InverseLayerScope.kt`, drop `override` from `blendMode` and `colorFilter` (for Compose BOM `2025.02.00` / UI `1.7.8`).
4. In `ContinuousCornerShape.kt`, remove the `is SquirclePillShape` branch.
5. In `BitChordLiquidGlass.kt`, define `GlassSpring = spring<Float>(0.72f, 320f)`, alias `LocalLiquidGlassEnabled = LocalVelorixLiquidGlassEnabled`, read `LocalVelorixReduceDynamicBlur`/`LocalVelorixGlassPerformance`/`LocalVelorixGlassBlurIntensity` (scaling blur by `0.5f + 0.7f * intensity`).
6. In `FloatingTabBar.kt` & `GlassSelectionPill.kt`, replace `AppSettings` and `rememberHaptics()` with `isVelorixReducedMotionEnabled(context)`, `LocalVelorixReduceDynamicBlur`, `LocalVelorixGlassPerformance`, and `VelorixUtils.performTactileTick(view)`.
7. In `MainActivity.kt`, paint `windowBackground` before `drawContent()` inside `rememberLayerBackdrop`, provide `LocalAppBackdrop`, attach `.nestedScroll(navBarScroll)` + `.layerBackdrop(appBackdrop)` whenever `recordAppBackdrop` is true (`liquidGlassEnabled || progressiveBlur`), call `navBarScroll.expand()` on tab switch, and pass `liveMatch` into `LiquidGlassBottomBar`. Sub-screens (`TournamentDetailsScreen`, `AppSettingsAndInfoScreen`, `PerformanceSettingsScreen`) attach their own local `LayerBackdrop` directly to their `LazyColumn`.
8. Preserve `mergeStandaloneWhenExpanded = false` so VeloRix's circular `Profile` orb stays detached next to `Home • Matches • Wallet`.
9. Enforce **GFF Devanagari** strictly everywhere (zero `FontFamily.Default`/`Monospace`/`SansSerif`/`Serif` overrides).

---

## 3. RESOURCES & ASSETS INVENTORY

- **Raw Video & Studio Audio (`app/src/main/res/raw/` — 6 files)**:
  `auth_bg_video.mp4` (3.4 MB full-bleed looping muted Auth background video) + 5 authentic studio WAVs (`sfx_billie_groove.wav`, `sfx_smooth_stab.wav`, `sfx_beatit_power.wav`, `sfx_bad_snap.wav`, `sfx_thriller_chime.wav`).
- **Bundled Authentic Fonts (`app/src/main/res/font/` — 3 files)**:
  `gff_devanagari_regular.ttf`, `gff_devanagari_medium.ttf`, `gff_devanagari_bold.ttf` (used universally across the entire app).
- **XML Configurations (`app/src/main/res/xml/` — 5 files)**:
  `backup_rules.xml`, `data_extraction_rules.xml`, `network_security_config.xml`, `remote_config_defaults.xml`, `widget_hyperos_match_card_info.xml`.
- **Widget Layout (`app/src/main/res/layout/`)**:
  `widget_hyperos_match_card.xml`.
- **Adaptive Launcher Icons (`res/mipmap-*`)**:
  `mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml`, `drawable/ic_launcher_foreground.xml`, `drawable/ic_launcher_background.xml`, plus raster PNG fallbacks across `mdpi`, `hdpi`, `xhdpi`, `xxhdpi`, `xxxhdpi`.
- **Vector & Image Drawables (`app/src/main/res/drawable/` — 85 files)**:
  Includes all authentic original assets (`velorix_logo_image.png`, `velorix_logo.jpg`, `developer_pfp.webp`, `google_favicon_2025.png`, `haze_noise.webp`, `ic_gemini_brand.png`, `img_mobile_hero_community.jpg`, `img_powered_by_android.png`, `ic_warning_filled.png`, `ic_warning_outline.png`), official 8 Nav SVGs, HyperOS widget backgrounds, UPI/QR/Wallet/Trophy/Legal/Social vectors, and full UntitledUI & Iconsax icon sets.

---

## 4. BACKEND SCHEMA, SECURITY RULES & CLOUD FUNCTIONS

### 4.1 Firestore Collections (12 Collections — `firebase-blueprint.json` & `firestore.rules`)
1. `users/{userId}` — Owner read/create/safe-update/delete; balances cannot be minted client-side; tokens capped `+50` per update; token->bonus conversion mathematically enforced (`10 tokens = 1 VT`).
2. `tournaments/{tournamentId}` — Signed-in read; player update restricted strictly to `filledSlots + 1 <= maxSlots`; admin creates/pushes room credentials.
3. `tournaments/{tournamentId}/participants/{participantId}` — Signed-in read; player create restricted to `participantId == auth.uid` with validated `slotNumber` (`1..100`); owner update restricted strictly to boolean `checkedIn`.
4. `tournaments/{tournamentId}/lobby_messages/{msgId}` — Signed-in read/create (`userId == auth.uid`, validated `channel` in `ALL|SQUAD|TACTICAL|PINNED`, `text <= 500`, server timestamp).
4. `transactions/{txId}` — Owner read; player create restricted to `ENTRY_FEE`, `WITHDRAWAL`, `TOKEN_CONVERSION`, `DAILY_REWARD` (cannot forge `DEPOSIT` or `PRIZE`).
5. `deposit_orders/{orderId}` — Owner read/create (`PENDING`); player update restricted to 12-digit numeric `utrNumber` -> `UTR_SUBMITTED` or `CANCELLED`.
6. `withdrawal_requests/{reqId}` — Owner read/create (`50..10000 VT`, `PENDING`).
7. `support_tickets/{ticketId}` — Owner read/create (`OPEN`, VRX code).
8. `banners/{bannerId}` — Signed-in read; admin write.
9. `leaderboard/{entryId}` — Signed-in read; admin write.
10. `system_config/{docId}` — Signed-in read; admin write.
11. `notifications/{notifId}` — Signed-in read when `userId == auth.uid` OR `isBroadcast == true`; admin write.

### 4.2 Cloud Function (`functions/index.js`)
- `exports.macrodroidPaymentWebhook` (`asia-south1`): Constant-time secret check (`x-velorix-secret`), failure keyword filter, exact amount + 12-digit UTR + `VRX-XXXXXXX` regex extraction, anti-replay UTR check, and atomic Firestore transaction crediting `users.balance` + `transactions`.

---

## 5. GRADLE DEPENDENCY SNAPSHOT (`app/build.gradle.kts`)
- Compose BOM `2025.02.00` (UI, Material3, Material Icons Extended, Foundation)
- AndroidX Core `1.15.0`, Lifecycle `2.8.7`, Activity Compose `1.10.0`, AppCompat `1.7.0` (per-app `AppCompatDelegate.setApplicationLocales`)
- Coroutines `1.9.0`, Kotlinx Serialization JSON `1.7.3`
- Firebase BoM `34.11.0` (`firebase-firestore`, `firebase-auth`, `firebase-ai`, `firebase-appcheck-debug`, `firebase-appcheck-playintegrity`)
- Jetpack Credential Manager `1.5.0` + `googleid:1.1.1`
- ZXing Core `3.5.3` (Dynamic UPI QR rendering)
- Chris Banes Haze `1.6.10` (`dev.chrisbanes.haze:haze`, `dev.chrisbanes.haze:haze-materials`)
- Coil Compose `2.7.0` (`io.coil-kt:coil-compose`)

---

## 6. COMMERCIAL LICENSING & LEGAL REPOSITORY SUITE
- `LICENSE` — Proprietary ("All Rights Reserved") copyright license & Brand/Visual Asset Ownership notice for **Anant Singh (VX-Anant / VeloRix Esports)**.
- `EULA.md` — End-User License Agreement governing official GitHub Releases Android APK installations (no reverse-engineering, decompiling, tampering, or reselling).
- `THIRD_PARTY_NOTICES.md` — Audited Apache 2.0 & MIT attributions and reproduced license texts mirrored inside `LegalAndAboutDialog` (Tab 5).
- `PRIVACY.md` -> `PRIVACY_POLICY.md`, `TERMS.md` -> `TERMS_OF_SERVICE.md`, `SECURITY.md` — Aligned copyright headers, cross-links, and private vulnerability disclosure workflow (`service.veloxyra@gmail.com`).


