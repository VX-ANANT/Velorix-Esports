# Velorix Esports — Firebase Admin ↔ User Sync Contract (Spark Plan)

Single source of truth connecting the native Android app (`VX-ANANT/Velorix-Esports`) and the Web Admin Panel (`VX-ANANT/web-velorix-admin` / `https://admin-velorix.vercel.app`) on the **free Firebase Spark plan** (zero Cloud Functions).

---

## 1. Core Endpoints & Identifiers

| Resource | Value |
|---|---|
| Named Firestore Database ID | `ai-studio-android-velorixt-44205b64-b2ad-4a79-9df2-675b470d5c36` |
| Firebase Realtime Database URL | `https://velorix-tournaments-default-rtdb.asia-southeast1.firebasedatabase.app` |
| Android Package Name | `com.tournaments.velorix` |
| Schema Version (`SUPPORTED_SCHEMA_VERSION`) | `1` |
| FCM Topics | `velorix_all_players`, `velorix_hourly_invites` |
| Verified Admin Emails | `anantisback47@gmail.com`, `service.veloxyra@gmail.com` |

> **Admin Check Parity:**
> - **Firestore (`firestore.rules`)**: requires `email_verified == true` AND email in `['anantisback47@gmail.com', 'service.veloxyra@gmail.com']`.
> - **RTDB (`database.rules.json`)**: accepts the same two verified emails plus custom claims (`admin`, `super_admin`, `role === 'admin'`) and `admins/{uid}`.
> - **Android (`VelorixModels.kt`)**: `ADMIN_EMAILS` + `isAdminEmail(email)` checks only the two verified admin emails (case-insensitive, trimmed). UI call sites (`MainActivity`, `ProfileAndTicketsScreen`, `TournamentDetailsModals`) additionally check `profile.role == "ADMIN"` for founder/admin controls.

> **Important:** Every Firestore SDK call in `web-velorix-admin` **must** pass the named database ID `ai-studio-android-velorixt-44205b64-b2ad-4a79-9df2-675b470d5c36` — NOT `(default)`.

---

## 2. Remote Configuration Documents (Dual-Write Recommended)

The Android app reads three configuration documents. When updating maintenance mode or minimum supported app version in `web-velorix-admin`, **dual-write** both corresponding documents so UI state, maintenance gate, and skew diagnostics stay aligned.

### 2.1 `system_config/global` (`SystemAppConfig`)
Parsed defensively by `FirestoreSafeParsers.systemConfig`:

> **URL Validation (`safeHttpsUrl`)**: Every admin-configured URL (`discordUrl`, `instagramUrl`, `xUrl`, `githubUrl`, `telegramUrl`, `whatsappUrl`, `youtubeUrl`, `patreonUrl`, `termsUrl`, `privacyUrl`) **must** use `https://`. Non-HTTPS schemes (`http://`, `intent://`, `file://`, `javascript:`, `tel:`), blank strings, or malformed hosts are rejected and fall back to the field default (or `""` for optional URLs), both during parsing (`FirestoreSafeParsers.systemConfig`) and before launching `Intent.ACTION_VIEW` (`openProfileExternalUrl`).

| Field | Type | Default | Constraints / Aliases |
|---|---|---|---|
| `upiId` | `string` | `"veloxyra.anant@fam"` | Fallback `DEFAULT_UPI_ID` |
| `merchantName` | `string` | `"Velorix Esports"` | Alias: `upiMerchantName` |
| `maintenanceMode` | `bool` | `false` | Alias: `isMaintenance`. **Dual-write to `app_config/system_status`** |
| `maintenanceMessage` | `string` | `"Scheduled arena server maintenance in progress."` | **Dual-write to `app_config/system_status`** |
| `minAppVersionCode` | `int` | `1` | Alias: `minSupportedVersionCode`. **Dual-write to `app_config/android_release`** |
| `latestVersionCode` | `int` | `minAppVersionCode` | Alias: `latestVersion` |
| `schemaVersion` | `int` | `1` | Compared to `VelorixSkewGuard.SUPPORTED_SCHEMA_VERSION` |
| `macrodroidEnabled` | `bool` | `true` | Payment webhook indicator |
| `supportEmail` | `string` | `"service.veloxyra@gmail.com"` | Support & legal contact |
| `discordUrl` | `string` | `"https://discord.gg/ghvrpQAAC2"` | Community link (`https://` only via `safeHttpsUrl`) |
| `instagramUrl` | `string` | `"https://instagram.com/anant_sgh"` | Social link (`https://` only via `safeHttpsUrl`) |
| `xUrl` | `string` | `"https://x.com/Anant__sgh"` | Social link (`https://` only via `safeHttpsUrl`) |
| `githubUrl` | `string` | `"https://github.com/VX-ANANT/Velorix-Esports"` | Repo & `gitdiagram.com` derivation (`https://` only via `safeHttpsUrl`) |
| `telegramUrl` | `string` | `""` | Optional (`https://` only via `safeHttpsUrl`) |
| `whatsappUrl` | `string` | `""` | Optional (`https://` only via `safeHttpsUrl`) |
| `youtubeUrl` | `string` | `""` | Optional (`https://` only via `safeHttpsUrl`) |
| `patreonUrl` | `string` | `"https://patreon.com/Anant_sgh"` | Backing link (`https://` only via `safeHttpsUrl`) |
| `termsUrl` | `string` | `""` | Optional legal URL (`https://` only via `safeHttpsUrl`) |
| `privacyUrl` | `string` | `""` | Optional legal URL (`https://` only via `safeHttpsUrl`) |
| `minDeposit` | `number` | `10.0` | Clamped `1.0..50000.0` |
| `maxDeposit` | `number` | `50000.0` | Clamped `minDeposit..50000.0` |
| `minWithdrawal` | `number` | `50.0` | Clamped `50.0..10000.0` (matches `firestore.rules`) |
| `maxWithdrawal` | `number` | `10000.0` | Clamped `minWithdrawal..10000.0` (matches `firestore.rules`) |
| `bonusCapRatio` | `number` | `0.20` | Clamped `0.0..1.0` (fraction of entry fee) |
| `dailyCheckInTokens` | `int` | `10` | `>= 0` (rule-enforced `10` on Spark plan) |
| `tokensPerBonusVt` | `int` | `10` | `>= 1` (rule-enforced `10` on Spark plan) |
| `restrictedStates` | `string[] \| string` | `RESTRICTED_STATES` | Accepts array or comma-separated string. **Fail-closed:** explicit empty `[]` falls back to `RESTRICTED_STATES` |
| `depositsEnabled` | `bool` | `true` | Remote feature toggle |
| `withdrawalsEnabled` | `bool` | `true` | Remote feature toggle |
| `referralsEnabled` | `bool` | `true` | Remote feature toggle |
| `hourlyInvitesEnabled` | `bool` | `true` | Remote feature toggle |
| `promoCodesEnabled` | `bool` | `false` | Remote feature toggle |
| `aiSentinelEnabled` | `bool` | `false` | Remote feature toggle |
| `updatedAt` | `timestamp` | serverTimestamp | Used for skew clock alignment |

### 2.2 `app_config/system_status` (P1 Maintenance Gate)
- `maintenanceMode` (`isMaintenance`): `bool`
- `title`: `string`
- `message` (`maintenanceMessage`): `string`
- `estimatedResumeAt` (`maintenanceUntil`): `number` (epoch ms) or `timestamp`
- `allowAdminBypass`: `bool` (verified admin emails bypass the gate on Android)

### 2.3 `app_config/android_release` (P2/P4 Force/Soft Update Gate)
- `latestVersionCode` (`latestVersion`): `int`
- `latestVersionName`: `string`
- `minSupportedVersionCode`: `int`
- `isMandatory` (`forceUpdate`): `bool`
- `apkDownloadUrl`: `string`
- `apkSizeMb` (`apkSize`): `string`
- `sha256Checksum`: `string`
- `releaseTitle`: `string`
- `changelog`: `string[]` or newline-delimited `string`
- `pushedAt`: `number` (epoch ms) or `timestamp`

---

## 3. Firestore Collections & Subcollections

| Path | Key Fields & Parser Aliases | Access Summary |
|---|---|---|
| `users/{uid}` | `username` (`fullName`/`name`), `email`, `balance` (`depositBalance`/`playableBalance`/`walletBalance`), `winningBalance` (`winnings`), `bonusBalance` (`bonus`), `tokens` (`combatTokens`), `loginStreak`, `lastLoginClaimDate`, `freeFireId` (`gameUid`/`uid`), `inGameName` (`ign`), `bio`, `upiId`, `lastWithdrawalRequestId`, `referralCode`, `referredBy`, `referralCount` (`activeDownlines`), `referralEarnings`, `matchesPlayed`, `totalKills` (`kills`), `totalWins` (`wins`), `role`, `banned`, `banReason`, `suspended`, `suspendReason`, `status` (`BANNED`/`SUSPENDED`), `suspendedUntil`, `state`, `ageVerified`, `legalConsentAccepted`, `coolingOffUntil`, `createdAt`, `updatedAt` | `get`: owner/admin; `list`: admin; `update`: admin or safe owner transitions; `delete`: admin or unrestricted owner (`!isAccountRestricted`) |
| `users/{uid}/private/fcm_tokens` | `tokens[]`, `platform`, `appVersion`, `updatedAt` | Owner or admin |
| `users/{uid}/alerts/{alertId}` | `id`, `severity` (`INFO`/`WARNING`/`SUSPENDED`), `title`, `message`, `requiresAcknowledgement`, `acknowledgedAt` | Owner read; owner can only set `acknowledgedAt` on non-`SUSPENDED` alerts |
| `tournaments/{id}` | `title` (`name`), `game` (`gameTitle`), `format` (`mode`), `mapType` (`map`), `perspective` (`division`), `entryFee` (`entry_fee`/`fee`), `prizePool` (`prize_pool`/`prize`), `rank1Prize..rank3Prize`, `rank4To10Prize`, `prizeSlabs[]`, `killBounty` (`perKill`), `maxSlots` (2..100), `filledSlots`, `dateTimeStr` (`schedule`/`matchTime`), `startTimeMillis` (`scheduledAt`/`startTime`), `status` (`UPCOMING`/`LOBBY_LOCKED`/`LIVE_SCRIM`/`VERIFICATION`/`COMPLETED`/`CANCELLED`), `roomId`, `roomPassword` (`roomPass`), `rules` (`manualRules`), `customRuleBadge` (`tieBreakMode`), `bannerUrl`, `createdAt`, `updatedAt` | Read: signed-in; Create/Delete: admin; Update: admin or atomic `filledSlots` ±1 |
| `tournaments/{id}/participants/{uid}` | `userId`, `username`, `inGameName` (`ign`), `freeFireId` (`gameUid`), `slotNumber` (`slot`), `kills`, `rank` (`position`), `prizeWon` (`prize`/`winnings`), `checkedIn`, `verified`, `paid`, `paymentStatus` (`PAID`/`FREE`/`REFUNDED`), `resultFinalized`, `feePaid`, `joinedAt` | Atomic join with `filledSlots` +1 & wallet deduction |
| `tournaments/{id}/lobby_messages/{msgId}` | `userId` (`senderId`), `username` (`senderName`), `inGameName` (`ign`), `slotNumber`, `channel` (`ALL`/`SQUAD`/`TACTICAL`/`PINNED`), `text` (`message`, ≤500), `isPinned`, `isSystemBot`, `createdAt` | Read: signed-in; Create: owner; Update/Delete: admin |
| `tournaments/{id}/room_credentials/{credId}` | `roomId`, `roomPassword` (`roomPass`), `publishedAt`, `publishedByAdmin`, `revoked` | Read: admin or paid/non-refunded participant; Write: admin |
| `transactions/{txId}` | `userId`, `type` (`DEPOSIT`/`WITHDRAWAL`/`ENTRY_FEE`/`PRIZE`/`REFUND`/`TOKEN_CONVERSION`/`DAILY_REWARD`/`REFERRAL_BONUS`), `amount`, `status` (`COMPLETED`/`PENDING`/`FAILED`), `title` (`detail`/`description`), `referenceId`, `utrNumber`, `createdAt` | Read: owner/admin; Admin writes all types |
| `deposit_orders/{orderId}` | `userId`, `orderCode` (`paymentId`), `baseAmount` (`amount`, 10..50000), `exactAmount`, `upiId`, `status` (`PENDING` → `UTR_SUBMITTED`/`CANCELLED`; admin → `COMPLETED`/`REJECTED`/`EXPIRED`), `utrNumber` (12 digits), `createdAt`, `updatedAt` | Read: owner/admin; Admin completes/credits |
| `withdrawal_requests/{reqId}` | `userId`, `amount` (50..10000), `upiId` (`payoutReference`), `status` (`PENDING` → admin `PAID`/`REJECTED`), `createdAt`, `updatedAt` | Create requires unrestricted owner, atomic `winningBalance` deduction, and `users/{uid}.lastWithdrawalRequestId == reqId` |
| `support_tickets/{ticketId}` | `userId`, `ticketCode`, `category` (`SUPPORT`/`BAN_APPEAL`/`DEPOSIT_DISPUTE`/`WITHDRAWAL`/`MATCH_DISPUTE`), `subject`, `message`, `status` (`OPEN`/`IN_REVIEW`/`RESOLVED`), `adminReply`, `createdAt`, `updatedAt` | Create: owner (`OPEN`); Update/Delete: admin |
| `banners/{bannerId}` | `title`, `subtitle` (`description`/`message`), `actionLabel` (`ctaText`), `actionType`, `imageUrl` (`bannerUrl`/`image`), `active`, `createdAt` | Read: signed-in; Write: admin |
| `leaderboard/{entryId}` | `userId`, `username` (`name`), `game` (`gameTitle`), `wins`, `kills`, `earnings` (`totalEarnings`/`prizeWon`/`winnings`), `updatedAt` | Read: signed-in; Write: admin |
| `notifications/{notifId}` | `userId`, `isBroadcast`, `title`, `body` (`message`), `type`, `actionRoute` (`deepLinkRoute`/`route`), `tournamentId`, `createdAt` | Read: owner/broadcast/admin; Admin writes broadcasts |
| `broadcasts/{broadcastId}` | `id`, `status` (non-`DRAFT`/`ARCHIVED`/`DELETED`), `targetAudience` (`ALL_USERS`/`SPECIFIC_USER`/`TOURNAMENT`), `targetId`, `category`, `title`, `message`, `bannerImageUrl`, `deepLinkRoute`, `showFloatingBanner`, `createdAt` | Scoped read; Write: admin |

---

## 4. Firebase Realtime Database (Artwork Storage)

- **Primary path:** `media_banners/tournaments/{sanitizedId}`
- **Sanitizer (`TournamentArtworkResolver.sanitizeMediaKey`):**
  Trim → replace `[^a-zA-Z0-9_-]+` with `_` → collapse `_+` → trim `_` → max 96 chars → fallback `"asset"`.
- **Payload shape:**
  ```json
  {
    "dataUrl": "data:image/webp;base64,...",
    "mimeType": "image/webp",
    "tournamentId": "raw_tournament_id",
    "updatedAt": 1735123456789
  }
  ```
- **Limits & Rules:** `dataUrl` string length **≤ 450,000** chars. `.read`: `auth != null`. `.write`: admin only.

---

## 5. Spark-Plan Atomic Transaction & Security Rules

1. **Restricted Account Guard (`isAccountRestricted`):** Users with `banned == true`, `suspended == true`, case-insensitive `status` in `['BANNED', 'SUSPENDED']`, or future `suspendedUntil` (`int`/`float` epoch ms or `timestamp`) cannot self-delete `users/{uid}` or create `withdrawal_requests`.
2. **Monotonic `coolingOffUntil`:** Users can extend `coolingOffUntil` (type-guarded for `int`/`float`, `timestamp`, and `null`/missing) but cannot clear or reduce an active timer.
3. **Atomic Tournament Join:** Client must batch `tournaments/{id}.filledSlots + 1`, `participants/{uid}` creation, and `users/{uid}` wallet deduction (`>= entryFee - 0.01`).
4. **Atomic Withdrawal Request (`lastWithdrawalRequestId` lock):** Client must batch `withdrawal_requests/{reqId}` creation (`50..10000` VT) with matching `users/{uid}.winningBalance` deduction (`>= amount - 0.01`) **and** set `users/{uid}.lastWithdrawalRequestId = reqId`, preventing multi-withdrawal batch replay.
5. **Fixed Rule-Enforced Rates (Spark Plan):**
   - Daily Check-In: strictly `+10` tokens per claim (`lastLoginClaimDate != previous`). *Note: `updatedAt` cooldown is intentionally omitted so profile edits don't block legitimate claims; future hardening should introduce a dedicated `lastLoginClaimAt` server timestamp field.*
   - Token Conversion: multiples of `10` tokens → `1` VT `bonusBalance` per 10 tokens (compared via `math.abs(...) <= 0.001` for IEEE-754 safety).

---

## 6. Admin Panel (`web-velorix-admin`) Settings UI Checklist

Map each section directly to `system_config/global` (+ dual-writes where noted):

- [ ] **Maintenance & System Status** (`maintenanceMode`, `maintenanceMessage`, `title`, `estimatedResumeAt`, `allowAdminBypass`) → dual-write `system_config/global` + `app_config/system_status`
- [ ] **Android Release & Version Gate** (`latestVersionCode`, `latestVersionName`, `minSupportedVersionCode`, `isMandatory`, `apkDownloadUrl`, `apkSizeMb`, `sha256Checksum`, `releaseTitle`, `changelog`, `schemaVersion`) → dual-write `system_config/global` + `app_config/android_release`
- [ ] **Payments & UPI** (`upiId`, `merchantName`, `macrodroidEnabled`, `minDeposit`, `maxDeposit`, `minWithdrawal`, `maxWithdrawal`)
- [ ] **Economy & Compliance** (`bonusCapRatio`, `dailyCheckInTokens` [read-only 10 on Spark], `tokensPerBonusVt` [read-only 10 on Spark], `restrictedStates`)
- [ ] **Feature Toggles** (`depositsEnabled`, `withdrawalsEnabled`, `referralsEnabled`, `hourlyInvitesEnabled`, `promoCodesEnabled`, `aiSentinelEnabled`)
- [ ] **Support, Social & Legal Links** (`supportEmail`, `discordUrl`, `instagramUrl`, `xUrl`, `githubUrl`, `telegramUrl`, `whatsappUrl`, `youtubeUrl`, `patreonUrl`, `termsUrl`, `privacyUrl`)
- [ ] **Home Banners** (`banners/{id}` including `imageUrl`)
- [ ] **Tournament Artwork Uploader** (compress & write `<= 450 KB` base64 `dataUrl` to RTDB `media_banners/tournaments/{sanitizedId}`)
