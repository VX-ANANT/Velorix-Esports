# VELORIX ESPORTS ENGINE — SYSTEM ARCHITECTURE (`ARCHITECTURE.md`)

> **Living Backup Status**: Synced 2026-12-19 with live codebase (`com.tournaments.velorix`, `V1-0.0-Dev`), including vendored **BitChord (`kushagrasinghx/BitChord`) Liquid Glass Bottom Nav Bar** & **Kyant0/backdrop v2.0.0 AGSL shader engine**. See `VELORIX_MASTER_BACKUP.md` and `DESIGN.md` for the complete recovery index.

---

## 1. HIGH-LEVEL ARCHITECTURAL TOPOLOGY

VeloRix Esports is built as a **Zero-Trust, Event-Driven Player Android Application** using Kotlin, Jetpack Compose Material 3, MVVM (`ViewModel` + `StateFlow`), Firebase Auth (Jetpack Credential Manager), Named Cloud Firestore, Firebase AI Logic (`Firebase.ai`), and Firebase Cloud Functions (`asia-south1`).

**Strict Security Boundary**: The Player APK (`com.tournaments.velorix`) contains **zero admin screens and zero admin write methods**. All tournament publishing, room credential pushes, deposit approvals, and broadcasts are performed externally by the dedicated Admin Panel and guarded server-side via `isAdmin()` in `firestore.rules`.

```
┌──────────────────────────────────────────────────────────────────────────────┐
│                 VELORIX PLAYER ANDROID CLIENT (com.tournaments.velorix)       │
├──────────────────────────────┬───────────────────────────────────────────────┤
│ PRESENTATION (Compose M3)    │ HARDWARE, AUDIO & WIDGET SUBSYSTEMS           │
│ • SplashScreen (AMOLED)      │ • 90/120/144Hz Peak Display Mode Enforcement  │
│ • AuthScreen (CredentialMgr) │ • 2.5s Debounced ConnectivityManager Monitor  │
│ • OnboardingScreen (1-Step)  │ • VelorixSoundEngine (5 Procedural PCM SFX)   │
│ • Home / Matches / Winners   │ • HyperOS Live Match Radar AppWidgetProvider  │
│ • Wallet / Profile / Sentinel│ • Fair Play Anti-VPN & Emulator Detection     │
├──────────────────────────────┴───────────────────────────────────────────────┤
│ STATE & REPOSITORY (VelorixViewModel -> VelorixRepository)                   │
│ • Scoped Real-Time Flow Listeners • Atomic Firestore Transactions            │
│ • 30s UTR Anti-Spam Cooldown • Mutex-Locked Balance Mutations                │
└──────────────────────────────┬───────────────────────────────────────────────┘
                               │ App Check + Auth ID Token
┌──────────────────────────────▼───────────────────────────────────────────────┐
│ FIREBASE CLOUD BACKEND (Project: velorix-tournaments)                        │
│ • Named Firestore DB: ai-studio-android-velorixt-44205b64-b2ad-4a79-9df2-... │
│ • Zero-Trust Security Rules (firestore.rules — 5/5 Emulator Suites Passing)  │
│ • Firebase AI Logic (VelorixGeminiSentinel — Streaming + Vision Scoreboards) │
│ • Cloud Function: macrodroidPaymentWebhook (asia-south1)                     │
└──────────────────────────────────────────────────────────────────────────────┘
```

---

## 2. PACKAGE & MODULE STRUCTURE (`app/src/main/java/com/tournaments/velorix/`)

| Package | Responsibility & Verified Files |
| :--- | :--- |
| Root | `MainActivity.kt` (App Check init, Edge-to-Edge theme sync, Peak Refresh Rate, Debounced Offline Monitor, Navigation Shell, Widget Sync, SFX & Notification Overlays) |
| `audio/` | `VelorixSoundEngine.kt` (Procedural `AudioTrack` PCM synthesizer for `JOIN_GROOVE`, `ROOM_STAB`, `DEPOSIT_POWER`, `COPY_SNAP`, `ALERT_CHIME`) |
| `data/` | `AppCheckHelper.kt`, `GoogleAuthHelper.kt`, `FirestoreErrorHandler.kt`, `VelorixGeminiSentinel.kt`, `VelorixModels.kt`, `VelorixRepository.kt`, `VelorixUtils.kt` |
| `viewmodel/` | `VelorixViewModel.kt` (Player-only reactive `StateFlow` streams, `sfxEvents` `SharedFlow`, DPDP JSON exporter, Gemini streaming state) |
| `ui/theme/` | `Color.kt`, `Theme.kt` (`DARK` Obsidian-Ether / `LIGHT` Porcelain / `SYSTEM`), `Type.kt` (exclusively **GFF Devanagari** across all 15 M3 slots — zero system font overrides) |
| `ui/screens/` | `AuthScreen.kt`, `OnboardingScreen.kt`, `HomeScreen.kt`, `TournamentsScreen.kt`, `TournamentHistoryScreen.kt`, `TournamentDetailsScreen.kt`, `WinnersScreen.kt`, `WalletScreen.kt` (3D Y-axis flip card), `ProfileAndTicketsScreen.kt`, `AboutAndSettingsScreens.kt`, `ProfileModals.kt`, `AiSupportSheet.kt` |
| `ui/components/` | `BitChordLiquidGlass.kt` (`LocalAppBackdrop`, `LocalGlassExport`, `GlassSpring`, `Modifier.liquidGlass`), `ContinuousCornerShape.kt` (60.7% Apple corner smoothing), `LiquidGlassBottomBar.kt` (BitChord `FloatingTabBar` + `Profile` orb + `BitChordLiveMatchAccessory` + API 29–30 fallback), `VelorixLiquidGlass.kt` (Haze dialogs/toggles/sliders/toast), `VelorixTransitions.kt` (15 `transitions.dev` Compose ports), `VelorixAdaptiveLayout.kt`, `VelorixEtherFabric.kt`, `SplashScreen.kt`, `TournamentCards.kt`, `TournamentDetailsModals.kt`, `WalletModals.kt`, `UpiPaymentQrDialog.kt`, `VelorixEffects.kt`, `NotificationOverlayAndSheet.kt`, `SettledMatchCard.kt`, `SettledLedgerDrawer.kt`, `LobbyChatHud.kt`, `HomePopups.kt` |
| `ui/components/backdrop/` | 28 vendored **Kyant0/backdrop v2.0.0** files (Apache-2.0): AGSL `RuntimeShader` SDF refraction lens with depth & chromatic aberration, vibrancy, blur, directional `Highlight` specular rim, `InnerShadow`/`Shadow`, `LayerBackdrop` (single-pass record-once-and-blit), `SnapshotBackdrop`, `InverseLayerScope` (Compose UI 1.7.8 compatible) |
| `ui/components/floatingtabbar/` | `FloatingTabBar.kt` & `GlassSelectionPill.kt` (copied verbatim from `kushagrasinghx/BitChord`): scroll-collapsing/expanding `SharedTransitionLayout` bar, `FloatingTabBarScrollConnection`, `GlassPillMotion` + `PillSquashModel` lifted refractive glass selection lens |
| `widget/` | `VelorixHyperOsWidgetProvider.kt` (Live Match Radar widget with `1/N ▸` cycling, `↻` refresh, `PLAY ▸` launch) |

---

## 3. KEY ARCHITECTURAL GUARANTEES

1. **Named Firestore Enforcement**: Every Firestore call uses `FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))` — never the default database.
2. **Google Sign-In Only**: Uses Jetpack `CredentialManager` (`GetSignInWithGoogleOption`) with `R.string.default_web_client_id`. Anonymous auth and email/password auth are prohibited.
3. **Atomic Financial Escrow**:
   - Tournament Entry (`joinTournament`): Reads taken slots, validates preferred slot from the Slot Matrix (`1..maxSlots`), deducts up to 20% from `bonusBalance` -> `balance` -> `winningBalance`, increments `filledSlots`, writes participant record, and creates an immutable `ENTRY_FEE` transaction atomically.
   - Onboarding Bonus (`completeOnboarding`): Awards `+10` Welcome Combat Tokens once for new accounts within `firestore.rules` token bounds (`<= +50`).
   - UPI Deposit (`createDepositOrder` + `submitDepositUtr` + `macrodroidPaymentWebhook`): Generates unique paise amounts (`baseAmount + 0.01..0.99`) for zero-collision MacroDroid auto-credit and manual 12-digit UTR fallback.
4. **India Legal & Compliance Built-In**:
   - **PROG Act 2025**: Blocks paid entries for restricted states (`Assam`, `Odisha`, `Telangana`, `Andhra Pradesh`, `Nagaland`, `Sikkim`) and enforces 18+ consent + 24h Voluntary Cooling-Off.
   - **DPDP Act 2023**: One-tap full JSON data export (`buildDpdpExportJson()`) and instant self-service account erasure (`deleteAccountData()`).
   - **In-App Policy Hub (`LegalAndAboutDialog`)**: Privacy Policy, Terms & PROG, Fair Play & Anti-Cheat, Refunds, and About Velorix readable inside the app without dead-end links.
5. **Adaptive Responsive Layout & BitChord Glass Rendering**:
   - Compact (`< 600dp`): Floating BitChord Dual-Island `LiquidGlassBottomBar` (`FloatingTabBar` + `GlassSelectionPill` + detached circular `Profile` orb + docked `BitChordLiveMatchAccessory`) driven by `MainActivity`'s opaque-painted `rememberLayerBackdrop` + `nestedScroll(navBarScroll)`.
   - Expanded (`>= 600dp`): `VelorixNavigationRail` side dock with responsive width-constrained content.
   - Graceful Degradation: API 33+ runs full AGSL SDF lens + chromatic aberration; API 31–32 runs `RenderEffect` blur + vibrancy + rim; API 29–30 / `reduceDynamicBlur` falls back cleanly to Haze/solid `ContinuousCornerShape` bar.
