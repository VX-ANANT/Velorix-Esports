# VELORIX ESPORTS ENGINE — TWO-WAY REAL-TIME SYNC ARCHITECTURE (`SYNC_ARCHITECTURE.md`)

<div align="center">

<img src="https://capsule-render.vercel.app/api?type=blur&color=gradient&customColorList=0,2,11,20&height=200&section=header&text=ADMIN%20%E2%86%94%20CLIENT%20SYNC%20ENGINE&fontSize=38&fontColor=ffffff&fontAlignY=38&animation=twinkling&desc=CENTRALIZED%20FIREBASE%20REALTIME%20PIPELINE%20%E2%80%A2%20OFFLINE%20ROOM%20CACHE%20%E2%80%A2%20LIFECYCLE%20SCHEDULER&descAlignY=62&descAlign=50&descSize=14" width="100%" alt="VeloRix Sync Banner" />

<p align="center">
  <img src="https://img.shields.io/badge/SYNC_CORE-FIREBASE_REALTIME_DB-FFCA28?style=for-the-badge&logo=firebase&logoColor=black" alt="Firebase RTDB" />
  <img src="https://img.shields.io/badge/PERSISTENCE-OFFLINE_FIRST_ROOM-3DDC84?style=for-the-badge&logo=android&logoColor=black" alt="Android Room" />
  <img src="https://img.shields.io/badge/OBSERVER-KOTLIN_FLOW_STATEFLOW-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="StateFlow" />
  <img src="https://img.shields.io/badge/HEALTH-AUTO_HEALING_SCHEDULER-0284C7?style=for-the-badge&logo=prometheus&logoColor=white" alt="Auto Healing" />
</p>

</div>

---

## 1. THE PROBLEM STATEMENT: KEEPING ADMIN & USER IN PERFECT HARMONY

In competitive mobile esports (Free Fire, BGMI), tournament status, prize pools, slot occupancy, room credentials, and emergency system states change dynamically within fractions of a second.

A traditional REST API architecture creates severe synchronization issues:
- **Stale Slots**: A player registers for a slot that an Admin already canceled or filled.
- **Delayed Credentials**: Room ID and Password posted by Admin take too long to reach the user, causing match disqualifications.
- **Desynchronized Maintenance**: Admin enters emergency maintenance, but user clients keep sending registration requests.

To solve this permanently, VeloRix establishes **Cloud Firestore as the #1 Primary Single Source of Truth (SSOT)** (with optional RTDB mirror for legacy/widget nodes) coupled with an **Offline-First Android Room Cache** and an **Auto-Refreshing Coroutine Lifecycle Scheduler**.

---

## 2. CLOUD FIRESTORE PRIMARY COLLECTIONS & REAL-TIME SCHEMAS

```
                                    CLOUD FIRESTORE (PRIMARY SSOT)
                                                   │
         ┌───────────────────┬─────────────────────┼────────────────────┬──────────────────┐
         │                   │                     │                    │                  │
         ▼                   ▼                     ▼                    ▼                  ▼
 ┌──────────────────┐ ┌──────────────┐ ┌─────────────────────┐ ┌────────────────┐ ┌───────────────┐
 │global_app_state/ │ │ tournaments  │ │ admin_match_rosters │ │     users      │ │ system_config │
 │     latest       │ │ + history    │ │   /{id}/players     │ │ + transactions │ │  + banners    │
 └──────────────────┘ └──────────────┘ └─────────────────────┘ └────────────────┘ └───────────────┘
```

### 2.1 `global_app_state/latest` (High-Speed Cloud Firestore Pulse)
A lightweight Cloud Firestore document monitored continuously via `addSnapshotListener` by all connected clients (`SyncManager.kt`):
```json
{
  "eventId": "evt_1732500000000_ab12c",
  "eventType": "TOURNAMENT_JOINED",
  "source": "USER_PANEL",
  "tournamentId": "VLX-01",
  "affectedUserId": "uid_abc123",
  "lastUpdatedAt": 1732500000000,
  "version": 42,
  "payload": {
    "slotNumber": 1,
    "inGameName": "VLX•SHADOW",
    "characterId": "592019481",
    "filledSlots": 12
  }
}
```

### 2.2 `tournaments/{tournament_id}`, `admin_match_rosters/{tournament_id}` & `tournament_history/{tournament_id}` (Live Roster & Settled Match Metadata)
Whenever a player joins a tournament, their complete profile (`userId`, `username`, `inGameName`, `characterId` / `gameId`, `slotNumber`, `teamName`, `ticketCode`) is automatically written **first to Cloud Firestore** across:
- `admin_match_rosters/{tournament_id}` (root doc with match metadata + inline `players.{uid}` map)
- `admin_match_rosters/{tournament_id}/players/{uid}` (subcollection)
- `tournaments/{tournament_id}/participants/{uid}` (subcollection)
- `tournaments/{tournament_id}` (inline `joinedPlayersMap.{uid}` + `filledSlots`)
- `tournament_registrations/{tournament_id}_{uid}` (flat queryable collection)
- `global_app_state/latest` (`eventType: "TOURNAMENT_JOINED"`)

The Admin Panel subscribes live via Cloud Firestore `onSnapshot` so admins never type player names manually and can select `1st`, `2nd`, `3rd`, etc. directly—including assigning the **same shared/tied position** to 1, 2, or more players:
```json
{
  "id": "tourney_ff_101",
  "title": "Free Fire Squad Master Cup",
  "gameName": "Free Fire",
  "entryFee": 50,
  "prizePool": 10000,
  "perKill": 15,
  "maxSlots": 48,
  "registeredPlayers": 34,
  "status": "COMPLETED",
  "tieBreakMode": "SPLIT_TIED_POOL",
  "roomId": "8941029",
  "roomPass": "VELO99",
  "standings": [
    {
      "rank": 1,
      "isTiedPosition": true,
      "tiedCount": 2,
      "userId": "uid_1",
      "userName": "VeloKiller",
      "gameId": "59201948",
      "slotNumber": 1,
      "kills": 8,
      "rankPrize": 400.0,
      "killPrize": 120.0,
      "prizeWon": 520.0,
      "wonAnything": true
    },
    {
      "rank": 1,
      "isTiedPosition": true,
      "tiedCount": 2,
      "userId": "uid_2",
      "userName": "ApexSniper",
      "gameId": "59201999",
      "slotNumber": 2,
      "kills": 6,
      "rankPrize": 400.0,
      "killPrize": 90.0,
      "prizeWon": 490.0,
      "wonAnything": true
    },
    {
      "rank": 14,
      "userId": "uid_14",
      "userName": "ShadowX",
      "gameId": "66102931",
      "slotNumber": 14,
      "kills": 0,
      "rankPrize": 0.0,
      "killPrize": 0.0,
      "prizeWon": 0.0,
      "wonAnything": false
    }
  ]
}
```

### 2.3 `/system_config` (Instant Killswitch & Banner Controls)
```json
{
  "isMaintenance": false,
  "maintenanceMessage": "Scheduled server upgrade for high-capacity scrims.",
  "maintenanceUntil": "19:30 IST",
  "allowedAdminUids": ["admin_master_01"],
  "upiId": "veloxyra.anant@fam",
  "upiMerchantName": "VeloRix Gaming Network"
}
```

### 2.4 `/account_deletion_requests/{uid}` & `/data_export_logs` (DPDP Act 2023 Compliance Nodes)
- **`/account_deletion_requests/{uid}`**: Real-time queue written when a player confirms permanent account deletion (`userId`, `userName`, `email`, `phone`, `reason`, `status: "PENDING"`, `requestedAt`). Also flags `/users/{uid}/deletionRequested = true`.
- **`/data_export_logs/{exportId}`**: Audit record written whenever a player exports their portable JSON archive via the native Android Share Sheet.

### 2.5 `/banners/{bannerId}` & `/notifications/{notifId}` (Live Board UI Announcement Card)
The Android Home screen renders a compact, dismissible **Board UI Announcement Card** with blur/scale/fade entrance & exit animations and Light/Dark theme adaptation. It displays **only real Firebase data** (zero fallback/mock items) whenever an Admin publishes either:
- A `/banners/{bannerId}` document with `active: true` and `category` (or `badgeText`) containing `"ANNOUNCEMENT"`, `"BROADCAST"`, `"ALERT"`, or `"NOTICE"`:
```json
{
  "id": "ann_20261209_01",
  "title": "Season 4 Squad Scrims Open",
  "subtitle": "Register before 8 PM IST to lock your slot and earn bonus tokens.",
  "ctaText": "View Tournament",
  "category": "ANNOUNCEMENT",
  "badgeText": "ANNOUNCEMENT",
  "actionType": "TOURNAMENT",
  "targetId": "tourney_ff_101",
  "active": true,
  "order": 1
}
```
- Or an unread `/notifications/{notifId}` broadcast with `type` in `["ANNOUNCEMENT", "BROADCAST", "SYSTEM", "UPDATE"]`.
- Dismissals are stored per unique `id` on-device, so generating a new `id` cleanly surfaces the next announcement to all players. See [`ADMIN_PROMPT.md`](./ADMIN_PROMPT.md) for the complete Admin Panel prompt specification.

---

## 3. THREE-TIER SYNCHRONIZATION PIPELINE

```
Admin Action (Web/App)
       │
       ▼
Firebase Realtime Database (Instant Atomic Write)
       │
       ├──► Tier 1: Realtime WebSocket (Firebase ValueEventListener)
       │       • Pushes JSON delta directly to active clients within 50ms.
       │
       ├──► Tier 2: Lifecycle Resume Interceptor (SyncManager.kt)
       │       • Fires every time app moves from background to foreground.
       │       • Detects state changes while user was away in WhatsApp or Free Fire.
       │
       └──► Tier 3: Coroutine Periodic Poller (SyncManager.kt)
               • Silent background loop runs every 35 seconds.
               • Guarantees data freshness even across flaky 3G/4G cellular links.
```

---

## 4. CODE IMPLEMENTATION & CONCURRENCY CONTROLS

### 4.1 SyncManager Lifecycle Scheduler (`SyncManager.kt`)
The scheduler is initialized once in `MainActivity.kt` and managed with non-blocking Kotlin Coroutines:

```kotlin
class SyncManager private constructor(private val context: Context) {
    private val schedulerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var periodicJob: Job? = null
    private var lastSyncTime = 0L
    private val DEBOUNCE_THRESHOLD_MS = 1000L

    fun setupLifecycleScheduler(application: Application) {
        application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity: Activity) {
                // Instantly sync when user returns to the app
                triggerDataSynchronization("APP_FOREGROUND_RESUME")
            }
            override fun onActivityPaused(activity: Activity) { /* Safe pause */ }
            // ...
        })
        startPeriodicPolling(intervalSeconds = 35)
    }

    fun triggerDataSynchronization(origin: String) {
        val now = System.currentTimeMillis()
        if (now - lastSyncTime < DEBOUNCE_THRESHOLD_MS) return // Spam protection
        lastSyncTime = now

        schedulerScope.launch {
            try {
                PlatformRepository.getInstance(context).syncAllDataFromRemote()
            } catch (e: Exception) {
                Log.w("SyncManager", "Sync cycle failed gracefully: ${e.message}")
            }
        }
    }
}
```

### 4.2 Concurrency & Mutex Locks
To avoid race conditions during tournament enrollment and wallet operations, `PlatformViewModel.kt` coordinates state modifications with dedicated coroutine mutex locks:
- `joinMutex.withLock`: Guarantees only one slot registration executes at any instant per player.
- `depositMutex.withLock`: Prevents duplicate wallet deposit submissions.
- `ongoingRegistrations: ConcurrentHashMap`: In-memory thread-safe tracker preventing double-click submissions.

---

## 5. ADMIN SITUATION TESTER & HEALTH TELEMETRY

Admins and developers can monitor and debug the two-way sync in real-time within the app:
1. Log in with `velorixtest@gmail.com` or launch from the top-bar Admin Gear.
2. Open **Admin Situation Tester Sheet** (`AdminSituationTesterSheet.kt`).
3. View the **SyncManager Scheduler Monitor**:
   - Status: `ACTIVE` / `SYNCING...`
   - Interval: `35s | On App Open & Resume`
   - Last Sync: Calculated dynamically (e.g., `4s ago`).
   - "Test Immediate Auto-Refresh Cycle" button: Triggers on-demand force-refresh with haptic feedback.

---

## 6. EXTERNAL REFERENCES & TECHNICAL DOCUMENTATION

1. **Firebase Realtime Database Structure Guide**: [https://firebase.google.com/docs/database/web/structure-data](https://firebase.google.com/docs/database/web/structure-data)
2. **Android Room Architecture Guide**: [https://developer.android.com/training/data-storage/room](https://developer.android.com/training/data-storage/room)
3. **Kotlin Structured Concurrency & SupervisorJob**: [https://kotlinlang.org/docs/coroutines-basics.html#structured-concurrency](https://kotlinlang.org/docs/coroutines-basics.html#structured-concurrency)
4. **Android ActivityLifecycleCallbacks**: [https://developer.android.com/reference/android/app/Application.ActivityLifecycleCallbacks](https://developer.android.com/reference/android/app/Application.ActivityLifecycleCallbacks)
5. **StateFlow and SharedFlow**: [https://developer.android.com/kotlin/flow/stateflow-and-sharedflow](https://developer.android.com/kotlin/flow/stateflow-and-sharedflow)

---

<div align="center">
  <b>VeloRix Two-Way Sync System • Realtime Reliability for Competitive Gaming</b>
</div>
