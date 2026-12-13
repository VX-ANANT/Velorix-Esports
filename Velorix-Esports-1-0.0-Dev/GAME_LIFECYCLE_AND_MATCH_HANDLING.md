# VELORIX ESPORTS ENGINE — MATCH HANDLING & GAME LIFECYCLE (`GAME_LIFECYCLE_AND_MATCH_HANDLING.md`)

<div align="center">

<img src="https://capsule-render.vercel.app/api?type=blur&color=gradient&customColorList=0,2,11,20&height=200&section=header&text=MATCH%20HANDLING%20%26%20LIFECYCLE&fontSize=38&fontColor=ffffff&fontAlignY=38&animation=twinkling&desc=UPCOMING%20%E2%80%A2%20LIVE%20SCRIMS%20%E2%80%A2%20COMPLETED%20PODIUM%20%E2%80%A2%20ROOM%20DB%20CACHING&descAlignY=62&descAlign=50&descSize=14" width="100%" alt="VeloRix Match Lifecycle Banner" />

<p align="center">
  <img src="https://img.shields.io/badge/MATCH_TABS-UPCOMING%20%7C%20LIVE%20%7C%20COMPLETED-00E676?style=for-the-badge&logo=target&logoColor=black" alt="Match Tabs" />
  <img src="https://img.shields.io/badge/UI_CANVAS-JETPACK_COMPOSE_M3-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Compose UI" />
  <img src="https://img.shields.io/badge/OFFLINE_CACHE-ROOM_MATCH_DAO-7F52FF?style=for-the-badge&logo=sqlite&logoColor=white" alt="Room Cache" />
  <img src="https://img.shields.io/badge/DATA_STREAM-STATEFLOW_PIPELINE-FFCA28?style=for-the-badge&logo=kotlin&logoColor=black" alt="StateFlow" />
</p>

</div>

---

## 1. THREE-PHASE TOURNAMENT STATE TOPOLOGY

The VeloRix tournament hub groups matches into three intuitive, distinct operational phases within the UI (`MatchesScreen.kt` and `HomeScreen.kt`):

```
┌────────────────────────────────────────────────────────────────────────┐
│                        TOURNAMENT SEGREGATION TABS                     │
├─────────────────────┬────────────────────┬─────────────────────────────┤
│ 1. UPCOMING         │ 2. LIVE / ONGOING  │ 3. COMPLETED                │
├─────────────────────┼────────────────────┼─────────────────────────────┤
│ • Registration Open │ • Match In-Flight  │ • Results Settled           │
│ • Real-time Ticker  │ • Room Details Live│ • Winner Podium (1st,2nd,3rd│
│ • Slot Selection    │ • Spectator Mode   │ • Kill Bounty Breakdown     │
│ • Escrow Staging    │ • Active Sentry    │ • Historical Room Cache     │
└─────────────────────┴────────────────────┴─────────────────────────────┘
```

---

## 2. PHASE 1: UPCOMING GAMES (REGISTRATION & STAGING)

### 2.1 UI Presentation & Interaction
- **Tournament Card**: Displays Game Title (Free Fire / BGMI), Match Type (Solo/Duo/Squad), Map (Bermuda, Purgatory, Erangel), Entry Fee, Prize Pool, and Total Slots Occupied (e.g. `34/48 Filled`).
- **Countdown Ticker**: Real-time ticker counting down to scheduled start time (`02h : 14m : 30s`).
- **One-Tap Slot Matrix**:
  - Displays visual grid of room slots (Slot 1 to 48).
  - Green indicator = Available; Red avatar = Occupied.
  - Selecting an open slot locks it with `joinMutex` and deducts the entry fee into escrow.

### 2.2 Local Caching & Synchronization:
- Upcoming matches are streamed continuously from Firebase RTDB `/tournaments` node with `status == "UPCOMING"`.
- Inserted into Room SQLite table `tournaments` via `TournamentDao.upsertTournaments()`.
- Users can view registered matches even when completely offline or in flight mode.

---

## 3. PHASE 2: LIVE / ONGOING GAMES (CUSTOM ROOM & SCRIMS)

### 3.1 Transition to Live
- When start time arrives or Admin flips tournament status to `LIVE_SCRIM` or `ONGOING`:
  - Match card shifts seamlessly from the **Upcoming** tab to the **Live** tab.
  - Status badge pulses with tactical neon red indicator: `● LIVE SCRIMS IN PROGRESS`.

### 3.2 Participant Experience vs Spectator Experience:
```
                                [USER OPENS LIVE MATCH CARD]
                                              │
                    ┌─────────────────────────┴─────────────────────────┐
                    ▼ Registered Participant                            ▼ Spectator / Non-Participant
      ┌──────────────────────────────────┐                ┌──────────────────────────────────┐
      │  • Revealed Room ID & Password   │                │  • Watch Live Stream (YouTube)   │
      │  • One-Tap Copy with Haptic Snap │                │  • View Registered Rosters       │
      │  • Deep-Link: "Launch Game App"  │                │  • View Prize Pool Distribution  │
      │  • Emergency Admin Live Chat     │                │  • Registration Disabled Notice  │
      └──────────────────────────────────┘                └──────────────────────────────────┘
```

### 3.3 Dynamic Credential Security:
- Non-registered players **cannot** view Room ID and Passwords. Security rules and client composables mask credentials for unauthorized UIDs to prevent uninvited room crashing.

---

## 4. PHASE 3: COMPLETED GAMES (MULTI-POSITION STANDINGS & PAYOUT HISTORY)

### 4.1 Transition & Result Archival
- Upon match conclusion, the Admin declares full match standings (`#1` through `#N`) in the Admin Panel.
- Tournament status transitions to `COMPLETED` and the complete `standings` / `finalLeaderboard` payload is synchronized to `/tournaments/{id}` and `/completed_tournaments/{id}` in both RTDB and Firestore.
- Match card moves automatically to the **Completed** tab.

### 4.2 Cybernetic Podium & Full Participant Standings (`#1..#N`):
- **Top 3 Podium & Multi-Rank Slabs**:
  - **1st Place (Gold)**: Trophy icon, Winner IGN, Kills, `rankPrize`, `killPrize`, Total `prizeWon`.
  - **2nd Place (Silver)**: Silver badge, Runner-up IGN, Kills, `rankPrize`, `killPrize`, Total `prizeWon`.
  - **3rd Place (Bronze) & Additional Rank Winners**: Supports any number of placement prize slabs (Top 3, Top 5, Top 10) plus per-kill bounties.
- **Every Joined Participant Tracked**:
  - Every registered user receives their exact final position (`#1..#N`), kill count, `rankPrize`, `killPrize`, `prizeWon`, and `wonAnything: Boolean` (`true` if `prizeWon > 0`, `false` if `₹0`).
  - Even if a participant finishes with `₹0` prize, their `MatchStat` (`status = "PARTICIPATED"`) and final rank are permanently recorded in their profile and match history.

### 4.3 Automated Multi-Winner Wallet Reconciliation & Single Notification:
- Simultaneously, all participants with `prizeWon > 0` (placement winners + kill-bounty winners) have their `winningBalance` (`walletBalance`) credited atomically with a `WINNINGS` ledger entry.
- A **single deduplicated notification** (`notif_result_{tournamentId}`) is dispatched to each participant summarizing their exact rank, kills, and prize (e.g., *"You finished #4 with 3 kills and won ₹45!"* or *"You finished #14 with 0 kills. View full standings."*).

---

## 5. ROOM DATABASE & FIREBASE SYNC LIFECYCLE

```
┌────────────────────────────────────────────────────────────────────────┐
│                        DATA PERSISTENCE STRATEGY                       │
├──────────────────┬──────────────────┬──────────────────────────────────┤
│ Match Category   │ Room DB Lifespan │ Firebase RTDB Listener Policy    │
├──────────────────┼──────────────────┼──────────────────────────────────┤
│ **Upcoming**     │ Persisted & fresh│ Real-time ValueEventListener.    │
│                  │ on every delta   │ Active connection for live slots.│
├──────────────────┼──────────────────┼──────────────────────────────────┤
│ **Live / Scrim** │ Cached in memory │ Sub-15ms WebSocket listener for  │
│                  │ and SQLite       │ room ID and emergency alerts.    │
├──────────────────┼──────────────────┼──────────────────────────────────┤
│ **Completed**    │ Retained in Room │ Listener detached after settle.  │
│                  │ for offline read │ Loaded on-demand via paginated   │
│                  │ & history stats  │ REST snapshot to conserve data.  │
└──────────────────┴──────────────────┴──────────────────────────────────┘
```

---

<sub>Authored and Maintained for the **VeloRix Esports Engine** by **VX-ANANT**.</sub>
