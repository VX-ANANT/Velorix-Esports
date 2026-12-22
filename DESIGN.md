# VELORIX ESPORTS ENGINE — DESIGN SYSTEM & SPECIFICATION (`DESIGN.md`)

> **Living Backup Status**: Synced 2026-12-19 with live Compose M3 theme, vendored **BitChord (`kushagrasinghx/BitChord`) Liquid Glass Bottom Nav Bar**, **Kyant0/backdrop v2.0.0 AGSL engine**, **VelorixTransitions**, and strictly unified **GFF Devanagari** typography (`com.tournaments.velorix.ui.*`).

---

## 1. DESIGN PHILOSOPHY & FOUNDATIONAL INVARIANTS

VeloRix Esports implements **Apple iOS 26 / BitChord Liquid Glass + Ether Fabric Obsidian-Prism Aesthetics** with adaptive **Obsidian Dark / Porcelain Light / System** theming (`Theme.kt`):

1. **Obsidian & Ether Fabric Silk Shader (`#08080F` / `#121017` / `#14151A`)**: Deep obsidian-midnight canvas illuminated by an animated AGSL `RuntimeShader` (`VelorixEtherFabricAmbientBackground`) on API 33+ (with smooth multi-orb silk fallback on API <33) blending deep obsidian (`#121017`), royal indigo (`#2B2250`), amethyst (`#A855F7`), and cyan glow (`#38BDF8`).
2. **Adaptive Light & System Mode**: Controlled inline from both `OnboardingScreen`, `ProfileAndTicketsScreen`, and `AboutAndSettingsScreens` via the `Light | Dark | System` selector, dynamically syncing Android edge-to-edge status & navigation bar contrast via `enableEdgeToEdge`.
3. **High Refresh Rate Enforcement**: `MainActivity.enforcePeakDisplayRefreshRate()` requests the highest supported `90Hz / 120Hz / 144Hz` `preferredDisplayModeId` matching the display's physical resolution on `onResume()`.
4. **Haptic & Auditory Tactility**: Tactile micro-haptics (`VelorixUtils.performTactileTick(view)`) + 5 authentic studio WAV SFX via `SoundPool` in `VelorixSoundEngine.kt` honoring `velorix_prefs["sfx_enabled"]`, `sfx_gain`, and `haptics_enabled`.
5. **Reduced Motion & Reduce Dynamic Blur Accessibility**: All animations (`VelorixTransitions.kt`, `FloatingTabBar.kt`, `GlassSelectionPill.kt`) respect system `ANIMATOR_DURATION_SCALE == 0f`, and `LocalVelorixReduceDynamicBlur` disables backdrop recording cleanly while keeping crisp solid glass-rimmed surfaces.

---

## 2. COLOR PALETTE & TOKENS (`ui/theme/Color.kt`)

| Token | Hex | Usage |
| :--- | :--- | :--- |
| `VelorixObsidian` | `#000000` / `#08080F` | Pure AMOLED dark canvas background |
| `VelorixEtherDeep` / `VelorixEtherIndigo` | `#121017` / `#2B2250` | Ether Fabric animated silk aurora base & royal warp glow |
| `VelorixSurface` / `VelorixSurfaceElevated` | `#14151A` / `#1F212B` | Primary dark-glass cards, Board UI announcements, modals |
| `VelorixCardBorder` | `#2B2D38` | `1.dp` crisp dark-glass hairline borders |
| `VelorixIndigo` / `VelorixAmethyst` | `#6366F1` / `#A855F7` | Primary interactive brand accents & Prism SweepGradient spectrum |
| `VelorixRoyalBlue` / `VelorixRoyalBlueBright` | `#3B63D6` / `#4C7BF4` | Primary active actions, Wallet CTAs, Profile orb active ring |
| `VelorixKyantGreen` / `VelorixEmerald` | `#30D158` / `#10B981` | Kyant Liquid Switch active track, escrow verified badges, live rooms |
| `VelorixCyan` / `VelorixSapphire` | `#38BDF8` / `#0284C7` | Telemetry labels, Sentinel AI orb, Room ID vault credentials |
| `VelorixGold` | `#F59E0B` | Prize pools, Genesis Vault emblem, Rank #1 podium |
| `VelorixCrimson` | `#E5093A` | Reserved sparingly for debits, live alerts, and destructive confirmations |
| `VelorixThermalPaper` / `VelorixThermalInk` | `#FDFCF9` / `#111827` | Authentic light thermal paper receipt & ledger ink |

---

## 3. TYPOGRAPHY (`ui/theme/Type.kt` & `res/font/`) — STRICT INVARIANT

**ALL** text across the entire app uses **GFF Devanagari** exclusively — **zero** `FontFamily.Monospace`, `FontFamily.Default`, `FontFamily.SansSerif`, or `FontFamily.Serif` overrides anywhere in Kotlin source files:
- **GFF Devanagari Regular** (`gff_devanagari_regular.ttf`): Body copy, descriptions, inputs, and subtle metadata.
- **GFF Devanagari Medium** (`gff_devanagari_medium.ttf`): Medium titles, tab labels, chips, and interactive controls.
- **GFF Devanagari Bold** (`gff_devanagari_bold.ttf`): Brand headings, VT vault balances, Room IDs, podium stats, and primary CTAs.

---

## 4. SIGNATURE BITCHORD LIQUID GLASS BOTTOM NAV BAR & BACKDROP ENGINE

Copied verbatim from **`kushagrasinghx/BitChord`** (`ui/components/backdrop/`, `ui/components/floatingtabbar/`, `ContinuousCornerShape.kt`, `BitChordLiquidGlass.kt`) and adapted to VeloRix's tabs, live Profile Avatar Orb, and docked Live Match Pass accessory.

### 4.1 Complete File Map (33 Vendored BitChord Files + Integration Glue)
- **`ui/components/backdrop/` (28 files — vendored Kyant0/backdrop v2.0.0, Apache-2.0)**:
  - Core: `Backdrop.kt`, `BackdropEffectScope.kt`, `DrawBackdropModifier.kt`, `Platform.kt`, `RuntimeShader.kt`, `RuntimeShaderCache.kt`
  - `backdrops/`: `Backdrop.kt`, `CanvasBackdrop.kt`, `CombinedBackdrop.kt`, `EmptyBackdrop.kt`, `LayerBackdrop.kt`, `LayerBackdropModifier.kt` (single-pass record-once-and-blit optimization), `SnapshotBackdrop.kt`
  - `effects/`: `Blur.kt`, `ColorFilter.kt`, `Lens.kt` (SDF rounded-rect refraction with depth & chromatic aberration), `RenderEffect.kt`
  - `highlight/`: `Highlight.kt`, `HighlightModifier.kt`, `HighlightStyle.kt` (directional specular glass rim)
  - `internal/`: `InverseLayerScope.kt` (note: `blendMode`/`colorFilter` non-override for Compose UI 1.7.8 compatibility), `LayerRecorder.kt`, `Outline.kt`, `Paint.kt`, `RenderEffect.kt`, `Shaders.kt` (AGSL shaders), `ShapeProvider.kt`
  - `shadow/`: `InnerShadow.kt`, `InnerShadowModifier.kt`, `Shadow.kt`, `ShadowModifier.kt`
- **`ui/components/floatingtabbar/` (2 files)**:
  - `FloatingTabBar.kt` — Scroll-collapsing/expanding `SharedTransitionLayout` floating bar with `FloatingTabBarScrollConnection`, `ExpandedBar`, `InlineBar`, `StandaloneTab`, `LocalGlassExport`, horizontal drag-to-scrub with live tactile ticks (`VelorixUtils.performTactileTick(view)`), and `mergeStandaloneWhenExpanded = false` so the Profile Avatar Orb stays detached.
  - `GlassSelectionPill.kt` — Lifted refractive glass lens pill (`GlassPillMotion` + `PillSquashModel`) that inflates past the bar (`PILL_GROW_HEIGHT = 9.dp`), travels on an under-damped spring, stretches wide/flat on launch and squashes narrow/tall on brake, refracts `page + barGlass + fill + tabRow` via `SelectionPillBackdrop`, and sheds rim/shadow seamlessly into `FlatSelectionPill` on landing.
- **`ui/components/ContinuousCornerShape.kt`**: Apple **60.7% corner smoothing** (`GLASS_CORNER_SMOOTHING = 0.607f`), subclassing `CornerBasedShape` so lens/highlight shaders accept it natively.
- **`ui/components/BitChordLiquidGlass.kt`**: Integration glue aliasing `LocalLiquidGlassEnabled -> LocalVelorixLiquidGlassEnabled`, reading `LocalVelorixReduceDynamicBlur`, `LocalVelorixGlassPerformance`, and `LocalVelorixGlassBlurIntensity`, exporting `LocalAppBackdrop`, `LocalGlassExport`, `GlassSpring`, `isGlassSupported()`, `glassContentColor()`, `glassIndicatorColor()`, and `Modifier.liquidGlass(shape, surfaceTint)`.
- **`ui/components/LiquidGlassBottomBar.kt`**: VeloRix dock wrapper hosting:
  - Main capsule tabs: **`Home`**, **`Matches`**, **`Wallet`** with `BlurMorphIcon` (`260ms EaseInOut`, `5.0.dp` peak optical blur, `0.86..1.0` cross-scale) and `VelorixSoundEngine` (`COPY_SNAP`).
  - Detached circular **`Profile`** Avatar Orb (`standaloneTab`, `CircleShape`, live `ProfileAvatarImage`, active `VelorixRoyalBlueBright` ring + `"Profile"` label).
  - Docked **`BitChordLiveMatchAccessory`** (`inlineAccessory` + `expandedAccessory`) rendering live Room ID/Pass inside the real `liquidGlass` surface (full-width with Copy button when expanded; compact beside collapsed pill inline).
  - Pure eased 5-stop **`VelorixBottomFadeScrim`** (no blur, `navigationBarHeight + 116.dp` / `+ 186.dp` with live match bar: `0.00 -> 0f`, `0.25 -> 0.18f`, `0.55 -> 0.62f`, `0.80 -> 0.90f`, `1.00 -> 1.00f`), **`VelorixFloatingBarsTapGuard`**, **`VelorixTopFadeScrim`**, and adaptive **`VelorixNavigationRail`** (`>= 600.dp`).

### 4.2 Exact Liquid Glass Tuning Constants & Recovery Spec
| Parameter | Default / Value | Notes |
| :--- | :--- | :--- |
| `VIBRANCY` | `1f` | Saturation `1f + 0.5f * VIBRANCY` (`1.5x`) |
| `BLUR_RADIUS_DP` / `FROST_BLUR_RADIUS_DP` | `8f` / `16f` | Scaled by `(0.5f + 0.7f * blurIntensity)` |
| `LENS_HEIGHT` / `LENS_AMOUNT` / `LENS_MAX_DP` | `0.5f` / `0.5f` / `48f` | `24.dp` * resolutionScale (API 33+) |
| `GLASS_RESOLUTION_SCALE` / `FROST_RESOLUTION_SCALE` | `0.33f` / `0.25f` | ~11% / ~6% pixel pass cost |
| `SURFACE_OPACITY` / `DARK_INDICATOR_OPACITY` | `0.4f` / `0.14f` | Dark bar tint `0x660B0D14`, Light `0xB8FFFFFF` |
| `GlassSpring` | `dampingRatio = 0.72f, stiffness = 320f` | Travel & icon arrival spring |
| `PILL_GROW_HEIGHT` | `9.dp` | Lifted lens height past bar bounds |
| `GlassSelectionPill` lens | `LENS_HEIGHT = 12.dp`, `LENS_AMOUNT = 14.dp`, `chromaticAberration = true` | Active while lifted/dragged |
| `GLASS_CORNER_SMOOTHING` | `0.607f` | Continuous squircle capsule corners |
| `GLASS_EDGE_WIDTH` / `GLASS_EDGE_COLOR` | `0.5.dp` / `White @ 10%` | Fallback rim when blur disabled |

### 4.3 Platform Capability Fallback Matrix
| Android API / Toggle | Rendering Path |
| :--- | :--- |
| **API 33+ (Android 13+)** | Full BitChord `FloatingTabBar` + `GlassSelectionPill` + AGSL `RuntimeShader` SDF refraction lens + chromatic aberration + vibrancy + blur + directional Highlight rim + Shadow |
| **API 31–32 (Android 12/12L)** | BitChord `FloatingTabBar` + `RenderEffect` vibrancy + blur + Highlight rim + Shadow (no AGSL lens shader) |
| **`glassPerformance = true`** | No lens shader; wider `16.dp` frost blur at `0.25f` resolution scale; pill fill stays opaque |
| **`reduceDynamicBlur = true` or API 29–30** | Solid/Haze translucent capsule fallback with `ContinuousCornerShape`, drag-to-scrub pill, and `LiveMatchMiniPlayerBar` |

### 4.4 Critical `MainActivity` Backdrop Recording Rule
Always paint the opaque `windowBackground` before `drawContent()` inside `rememberLayerBackdrop(onDraw = paintBackdrop)`:
- Transparent gaps in the recorded layer cause sharp text to leak untouched through the lens!
- Attach `.nestedScroll(navBarScroll)` + `.then(if (recordAppBackdrop) Modifier.layerBackdrop(appBackdrop) else Modifier)` + `.hazeSource(state = hazeState)` to the root content `SharedTransitionLayout`, where `recordAppBackdrop = isGlassSupported() && !reduceDynamicBlur && (liquidGlassEnabled || progressiveBlur)` ensures `BitChordTopFadeBlur` always receives live pixels even when nav-bar lens refraction is disabled.
- Main tab `LazyColumn`s use `contentPadding` starting at `statusBarTop + 16.dp` (bottom `152.dp`), keeping first cards clear of the status bar and letting last cards scroll cleanly above the floating dock.
- Provide `LocalAppBackdrop provides appBackdrop` in `CompositionLocalProvider`.
- Reset `navBarScroll.expand()` on tab change (`LaunchedEffect(currentTab)`).

---

## 5. OTHER SIGNATURE UI COMPONENTS

### 5.1 Ether Fabric, Lenticular Pass & Vel-X-yra Genesis Vault (`VelorixEtherFabric.kt`)
- **`VelorixEtherFabricAmbientBackground`**: Real-time AGSL `RuntimeShader` silk warp background on API 33+ (smooth multi-orb fallback on API <33).
- **`VelorixLenticularCard`**: Interactive drag-to-tilt 3D holographic collector pass in `WinnersScreen`.
- **`VelorixGenesisGiftOverlay`**: `Vel-X-yra` Genesis Pre-Register Drop Vault unboxing overlay with confetti cannons.

### 5.2 3D Y-Axis Flip Wallet Card & Tilt (`WalletScreen.kt`)
- Replaced side-by-side `HorizontalPager` with a true **3D Y-axis card flip** (`0° <-> 180°`, counter-rotated non-mirrored back face, camera perspective `14f * density`, horizontal drag gesture + tap flip) wrapped in `VelorixTiltCard`.

### 5.3 Unified Motion Library (`VelorixTransitions.kt`)
15 native Compose ports of `transitions.dev` tokens with reduced-motion guards: `velorixCardResize`, `VelorixNumberPopIn`, `VelorixNotificationBadge`, `VelorixTextStateSwap`, `VelorixMenuDropdown`, `MODAL_*` tokens (`VelorixBitChordModalOverlay`), `VelorixPanelReveal`, `VelorixPageSideBySide`, `VelorixIconSwap`, `VelorixSuccessCheck`, `velorixErrorShake` + `VelorixErrorMessageReveal`, `VelorixSkeletonReveal` + `VelorixSkeletonRows`, `VelorixTextsRevealLine`, `VelorixSlidingTabs`, and `VelorixTiltCard`.

### 5.4 Dual-Pass Prism Beams, Kyant Liquid Switch & Thermal Paper Receipt (`VelorixEffects.kt`, `VelorixLiquidGlass.kt`)
- **`VelorixBeamCard`**: Dual-pass rotating `SweepGradient` Prism Border Beam (`COLORFUL`, `OCEAN`, `SUNSET`, `MONO`).
- **`VelorixLiquidToggle` / `VelorixLiquidSlider`**: Optical Liquid Glass toggle (`62x28dp` track -> `50x34dp` glass lens) and slider.
- **`VelorixTransactionReceiptDialog`**: Animated `#FDFCF9` thermal paper receipt extruded from metallic slot with 22-tooth jagged tear (`VelorixTornShape`).

### 5.5 Atmospheric Esports Arena Cards & Video Auth Backdrop (`TournamentCards.kt`, `AuthScreen.kt`, `res/raw/`)
- **`VelorixAnnouncementCard`** & **`TournamentArenaCard`**: Full-bleed hero cards with frosted telemetry and capacity bars.
- **`res/raw/auth_bg_video.mp4`**: Full-bleed looping muted background video behind frosted grain-textured Auth inputs and Credential Manager Google Sign-In.

### 5.6 Interactive Mini-App Empty States (`VelorixEmptyState.kt`)
Bespoke, playable, anti-slop empty states (zero generic trophies, zero static boxes) supporting Obsidian Dark & Porcelain Light, **GFF Devanagari**, tactile haptics, and reduced-motion accessibility:
1. **`WALLET_LEDGER` (`WalletScreen`)** — TrustVest-style **draggable X-ray magnifying glass** over wireframe payment & tilted banknote cards; renders the scene twice and clips a **1.24x magnified emerald-illuminated layer** strictly inside the circular glass lens!
2. **`ARENA_LOBBIES` (`HomeScreen`)** — Live rotating **radar sweep scope** with **tap-to-ping expanding sonar rings**.
3. **`ENROLLED_PASSES` (`TournamentsScreen` Upcoming)** — **Slide-to-peel Room Pass** exposing a crisp shimmering **QR matrix**.
4. **`SCOREBOARD_ARCHIVE` (`TournamentsScreen` Completed & `TournamentHistoryScreen`)** — **Scrubbable architectural podium equalizer** with live rank pill & haptic ticks.
5. **`ROSTER_SLOTS` (`TournamentDetailsScreen`)** — **Magnetic orbiting squad constellation** with dashed tether lines reacting to drag.
6. **`LOBBY_CHAT` (`LobbyChatHud`)** — **Interactive radio signal waveform** pulsing dynamically on tap.
7. **`SUPPORT_TICKETS` (`ProfileModals`)** — **Pull-down priority dossier folder** revealing a glowing `VRX PRIORITY` ticket slip.
8. **`INBOX_ALERTS` (`NotificationOverlayAndSheet`)** — **Swipe-to-cycle alert strip deck** with spring snap-back.

### 5.7 YouTube-Style Dynamic Profile Essence & GPU Focus-Pull Transitions
- **`ProfileColorExtractor.kt` (`rememberProfileEssencePalette`)**: Zero-dependency 36-bin saturation-weighted hue histogram running on `Dispatchers.IO` across presets, Photo Picker local URIs, and Google avatars to wash the Profile header softly into `pageBg` and harmoniously tint the avatar ring, `"Change Profile Picture"` pill, `"Esports Passport"` CTA, token/streak accents, and active Profile orb ring.
- **`LiquidGlassBottomBar.kt` (`AnimatedProfileOrbContent`)**: External `Animatable` spring (`0.62f, 340f`) surviving BitChord's `contentKey` scope rebuild — smoothly morphs PFP scale/lift/ring + peak optical blur and reveals the `"Profile"` caption with blur-to-crisp vertical slide.
- **`VelorixAdaptiveLayout.kt`**: Smooth `14%/10%` directional micro-slide (`320ms cubic-bezier(0.22, 1, 0.36, 1)`) paired with GPU-side `graphicsLayer { renderEffect }` blur-to-sharp focus pull (`10.dp -> 0.dp`, `0.962f -> 1f`), eliminating mid-transition RenderNode teardown stutter.

### 5.8 Semantic Thinking Orbs & Skeleton-to-Data Blur Crossfade (`VelorixThinkingOrbs.kt`)
- Pure zero-dependency Jetpack Compose 2D Canvas port of **`Jakubantalik/thinking-orbs`** + **`yogesharc/thinking-orbs`** implementing all 9 semantic states (`WORKING`, `SEARCHING`, `SOLVING`, `LISTENING`, `CONNECTING`, `WEAVING`, `COMPOSING`, `BREATHING`, `SHAPING`) with purpose-tuned inline (`<= 28.dp`) vs. hero (`> 28.dp`) dot densities, automatic Light/Dark ink, and reduced-motion accessibility.
- **`VelorixSkeletonReveal` (`.t-skel`, upgraded)**: Continuous pulsing skeleton loop paired with a live `VelorixThinkingOrbPill` (`VelorixSkeletonTournamentFeed` / `VelorixSkeletonLedgerFeed`) that crossfades into real Firestore data via GPU-side `graphicsLayer { renderEffect }` blur-to-sharp (`3.5.dp -> 0.dp`) and subtle scale settle (`0.982f -> 1.0f`, `400ms cubic-bezier(0.22, 1, 0.36, 1)`).
- Wired across `HomeScreen`, `TournamentsScreen`, `WalletScreen` (driven by real `hasLoadedTournaments` / `hasLoadedTransactions` first-snapshot flags), `SettledMatchCard`, `AiSupportSheet` (`SOLVING`), `AuthScreen` (`CONNECTING`), `OnboardingScreen` (`WEAVING`), and `TournamentDetailsModals` (`WORKING`).
- **Admin Web Parity (`ADMIN_PROMPT.md`):** Includes the exact progressive top-nav-bar frosted fade & blur scroll transition matching the Android Profile Settings header video so scrolled content melts seamlessly beneath the sticky bar.

### 5.9 BitChord Liquid Glass Account Switcher Popup & Upgraded Frosted Modals (`BitChordAccountPopup.kt`, `VelorixLiquidGlass.kt`)
- **`BitChordAccountPopup.kt`**: Top-anchored `"Switch account"` popup built directly on the vendored BitChord optical glass engine (`Modifier.liquidGlass(...)` + `ContinuousCornerShape(28.dp)`). Mounted inside `MainActivity`'s root `Box` under `LocalAppBackdrop` (not a detached Android `Dialog` window) so live `HomeScreen` feed artwork bends and blurs directly behind the popup edges.
- Features GPU `renderEffect` blur-to-sharp spring enter/exit anchored at `TransformOrigin(0.24f, 0f)`, exit-animation tap passthrough (`enabled = visible`), `BackHandler` dismissal, adaptive Light/Dark ink, `48.dp` minimum close-button touch target, active player row with trailing checkmark, and 5 real wired action rows (`Switch account`, `Manage profile`, `Quick wallet`, `Sign out`, and `Settings` jumping directly to `ProfileSubPage.SETTINGS`). Triggered by tapping the player avatar/handle row on `HomeScreen` (`home_account_switcher_trigger`).
- **`velorixHazeFrostedSurface` & `VelorixBitChordModalOverlay`**: Upgraded to real live `dev.chrisbanes.haze` `hazeEffect` blur (graceful vertical gradient + sheen fallback when `reduceDynamicBlur` is enabled) and Apple continuous squircle corners (`ContinuousCornerShape(28.dp)`).

### 5.10 In-Tournament Context Menu, Edge Blur Chrome, Glass Back Button & Settings (`TournamentContextMenu.kt`, `BitChordEdgeChrome.kt`, `BitChordSettingsSections.kt`, `DisplayRefreshRates.kt`)
- **`TournamentContextMenu.kt`** (`HeldContextMenu.kt` + `IosMenu.kt` + `SongActionsMenu.kt`): Top-right anchored `fillMaxWidth(0.72f)` (max `290.dp`) `ContinuousCornerShape(28.dp)` menu with `bgBase @ 62%` local Haze glass (or solid `#16161A` when `reduceDynamicBlur` / `disableBlendEffects` is ON), `1.dp` white/14% hairline rim, `Modifier.blur(20.dp)` underlying content scrim, top 3-icon quick action row (`Save Match`, `Check-In`/`Join`, `Share`), 3 grouped `48.dp` action sections (*Lobby Actions*, *Room & Squad*, *Match Info & Rules*), and spring physics (`scale 0.88f -> 1f`, `dampingRatio 0.78f`, `stiffness 420f`). Triggered from the `⋮` glass button on `TournamentDetailsScreen`.
- **`BitChordEdgeChrome.kt`** (`TopFadeBlur.kt`, `FrostedTopBar.kt`, `IosSwitch.kt`): Provides `BitChordTopFadeBlur` (real dual-band GPU `RenderEffect` progressive blur reading a live `LayerBackdrop` via `Modifier.drawBackdrop` at `0.5f` resolution scale, `chromeHeight = 44.dp` + `statusBarHeight`: full-height `10.dp` band + upper-zone `24.dp` band masked with `BlendMode.DstIn` inside `CompositingStrategy.Offscreen`, max `0.22f` tint at `y = 0` fading to `0f`; gradient fallback only when API < 31, `progressiveBlur == false`, or `reduceDynamicBlur == true`; powers `VelorixTopFadeScrim` and sub-screen local `LayerBackdrop`s in `TournamentDetailsScreen`, `AppSettingsAndInfoScreen`, and `PerformanceSettingsScreen`), `BitChordGlassBackButton` (`44.dp` circular glass button with `48.dp` touch target, optional live `Backdrop` `14.dp` blur at `0.5f` scale, `bitChordInnerBevel`, and `bitChordSpecularRim`), and `BitChordIosSwitch` (`#22C55E` green active track / `#3F3F46` dark gray inactive track).
- **`BitChordSettingsSections.kt` & `DisplayRefreshRates.kt`**: Exact 6-toggle `BitChordAppearanceSettingsCard` (`Reduce animation`, `Reduce dynamic blur`, `Disable blend effects`, `Liquid Glass`, `Better Performance for Glass`, `Progressive Blur`) synced live via `velorix_prefs` -> `MainActivity` `CompositionLocalProvider`, plus the dedicated **Settings → Performance** sub-screen with `High performance mode` toggle and `60 Hz | 90 Hz | 120 Hz` pill selector applied live via `DisplayRefreshRates.apply(...)` (`preferredDisplayModeId` & `preferredRefreshRate`).

### 5.11 Liquid Glass Visual Primitives, Cover Shimmer & App Language Dialog (`BitChordGlassPrimitives.kt`, `AppLanguageDialog.kt`)
- **`BitChordGlassPrimitives.kt`**: Shared glass modifiers — `bitChordSpecularRim` (`1.dp` directional linear gradient `White 24% -> 6% -> 14%`), `bitChordInnerBevel` (`2.dp` top inner highlight `White @ 8%` + `4.dp` bottom inner shadow `Black @ 35%`), `bitChordAmbientShadow` (`24.dp` diffused black shadow @ 55%), `bitChordGlassSurface`, and `CoverPlaceholder` (`#0E1015 -> #171A21` animated shimmer behind `AsyncImage` in `TournamentCards.kt`).
- **`ContinuousCornerShape(radius: Dp)`**: Uniform G2-continuous squircle factory overload added alongside existing `CornerBasedShape` constructors.
- **`BitChordLiquidGlass.kt`**: Tuned vibrancy boost to `1.25f`, `FROST_RESOLUTION_SCALE = 0.5f` for `Better Performance for Glass`, and full monochrome dark glass handling when `LocalVelorixDisableBlendEffects` is enabled.
- **`VelorixBrandToastPill`**: Upgraded to BitChord `QueueActionNotice` frosted micro-HUD (`ContinuousCornerShape(22.dp)`, `bitChordGlassSurface`, emerald status indicator, snappy spring `0.92f -> 1f`, `2200ms` auto-dismiss).
- **`AppLanguageDialog.kt`**: 1:1 frosted glass **App Language** modal opened from **Settings → Language**, supporting 8 languages (`System Default`, `English`, `हिन्दी`, `Hinglish`, `தமிழ்`, `తెలుగు`, `বাংলা`, `मराठी`), persisted in `velorix_prefs["app_language_tag"]`, and synced natively via `AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))` (`androidx.appcompat:appcompat:1.7.0`).

### 5.12 Real-Time Admin Push Receiver & P1–P6 Priority UI (`AdminPushController.kt`, `AdminPushModels.kt`, `AdminPushOverlays.kt`, `EncryptedPrefs.kt`, `ApkUpdateDownloader.kt`)
- **Shared Live Firestore Paths**: `app_config/system_status` (P1 Maintenance kill-switch), `app_config/android_release` (P2 Mandatory / P4 Optional APK updates), `broadcasts/{broadcastId}` (P5 Manual broadcasts & floating banner), `users/{uid}/alerts/{alertId}` (P3 `WARNING` / `SUSPENDED`), and `tournaments/{matchId}/room_credentials` (P6 Live Room ID & Password unlock).
- **Strict Priority Gate (`AdminPushController`)**: Enforces `P1 > P2 > P3 (Suspended/Warning) > P4 > P5 > P6` at the root of `MainActivity` with `<1s` `addSnapshotListener` sync. Client is strictly read-only on `app_config/*`, `broadcasts/*`, and `room_credentials`; its sole write is `acknowledgedAt = serverTimestamp()` on non-`SUSPENDED` `users/{uid}/alerts/{alertId}`.
- **Keystore Deduplication (`EncryptedPrefs.kt`)**: AES-256-GCM encrypted store keeping a 100-item LRU `seenBroadcastIds` set and `dismissedUpdateVersionCode`.
- **Verified HTTPS APK Updater (`ApkUpdateDownloader.kt`)**: Enforces HTTPS-only downloads, rejects private/loopback/link-local hosts, streams `0%–100%` progress into `cacheDir/apk_updates/`, verifies SHA-256 checksum before install, checks `REQUEST_INSTALL_PACKAGES`, and launches `FileProvider`.
- **UI Compliance**: All overlays (`MaintenanceModeOverlay`, `UpdateAvailableDialog`, `AccountAlertModal`, `AdminFloatingBanner`) use `ContinuousCornerShape(28.dp)` Liquid Glass styling, honor `reduceAnimation` and `reduceDynamicBlur` (`#111216` solid fallback), lock Join/Withdraw when suspended, and persist broadcasts in `NotificationCenterDialog` with Crimson/Indigo/Magenta/Neutral tints and unread dots.

---

## 6. STUDIO WAV AUDIO SYSTEM (`audio/VelorixSoundEngine.kt` & `res/raw/`)

| Enum Event | Bundled Raw WAV Asset | Trigger |
| :--- | :--- | :--- |
| `JOIN_GROOVE` | `res/raw/sfx_billie_groove.wav` | Tournament slot locked & confirmed |
| `ROOM_STAB` | `res/raw/sfx_smooth_stab.wav` | T-15 Room ID & Password unlock |
| `DEPOSIT_POWER` | `res/raw/sfx_beatit_power.wav` | UTR submitted, streak/token credit, onboarding +10 tokens |
| `COPY_SNAP` | `res/raw/sfx_bad_snap.wav` | Dock navigation tap, Room ID/Password copy, slot matrix tap |
| `ALERT_CHIME` | `res/raw/sfx_thriller_chime.wav` | New live Firestore broadcast/notification popup |

