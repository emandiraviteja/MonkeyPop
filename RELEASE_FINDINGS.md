# MonkeyPop Release Findings & Fixes Log

Track real-device QA findings, root causes, and fix status per release version.
Add each new release section below (newest at the top).

---

## v1.0.0.15 (`versionCode 15`) — Internal Testing

**Build / Branch:** `release/1.0.0.15` (from `dev`)  
**Status Legend:** ✅ Done · 🔵 Progress · 🟠 Hold · ⚪ Not started

| # | Status | Area | Item | Source Doc | Priority / Note |
| --- | --- | --- | --- | --- | --- |
| 2 | 🟠 Hold | **QA / Monetization** | **AdMob `app-ads.txt` & Play Store app link** once live in production | `FEATURE_UPDATES.md` (#13) | Waiting for production launch |

### Done (`v1.0.0.15`)

| # | Status | Area | Item | Source Doc | Priority / Note |
| --- | --- | --- | --- | --- | --- |
| 1 | ✅ Done | **QA / Play Console** | **Verify AdMob UMP GDPR form** (`code=3` in `ConsentManager`) & confirm no spam | `RELEASE_FINDINGS.md` (#3) | Verified live on `RZCW217QQZH`: `Monkey Pop GDPR` Published & ON, **Allow Google to maximize message coverage** checked ON (fallback consent active), UMP returned cleanly (`IABTCF_CmpSdkID=300`, `gdprApplies=0`), **0 `code=3` errors / 0 spam** across 2 resumes |
| 3 | ✅ Done | **Play Store ASO** | Upload the **5 localized text listings** (`en-US`, `hi-IN`, `id`, `pt-BR`, `es-419`); graphics ✅ already done | `FEATURE_UPDATES.md` (#17) | **Committed text-only** (`edit 09268978195145877938`; graphics untouched); `600+` levels, `42` achievements, `3` LBs, Daily Missions |
| 4 | ✅ Done | **Device QA** | Check **Combo Juice**, **Near-Miss "Almost There!"**, **In-App Review**, **Win Bonus 2× Ad**, **corner shot attachment** on Play build | `FEATURE_UPDATES.md` (#9–#12), `RELEASE_FINDINGS.md` (#2) | All 5 verified & passed on real Play build |
| 5 | ✅ Done *(local)* | **Growth** | **Share / Challenge Link** (*"I beat Level 50 — can you?"*) | `FEATURE_UPDATES.md` (#10) | `ShareChallenge.kt` + Win & Profile orange Share buttons + `ShareChallengeTest` (`2/2` passed); verified live on `RZCW217QQZH` |
| 8 | ✅ Done | **Pre-Production Cleanup** | **`android:appCategory="game"`** ✅ added; **`hapticsEnabled` cloud mapping** ✅ verified (`CloudProfileCodec.kt:47,91`); **Room DB kept at `v11`** (do NOT reset — testers already have `v11`); **Crashlytics** ✅ reviewed (`0` prod issues) & auto-gated OFF in debug / ON in release; **Firebase Analytics funnel** ✅ verified (`5,020` events, core funnel healthy) + added `AD_REQUESTED` symmetry in `BannerAd`/`ShopNativeAd` | `RELEASE_FINDINGS.md` (`v1.0.0.11`) | Ready for Production |
| 9 | ✅ Done | **Repo Hygiene** | Committed **`RELEASE_PROCESS.md`** and synced stale statuses across docs | Docs | Shipped with `v1.0.0.15` |
| L | ✅ Done | **Levels** (`v1.0.0.15`) | **JSON-Only Level Catalog (`600` verified levels — NO `data.xml` read)**; future levels added in `app/levels/*.json` auto-unlock with zero code changes | `README.md`, `FEATURE_UPDATES.md` (#14) | Verified: `GeneratedLevelCatalog.COUNT = 600`, only `levels.mpidx` packaged, `205/205` tests + `assembleDebug` passed |

### Play Store Release v2 (Parked)

| # | Status | Area | Item | Source Doc | Why Parked |
| --- | --- | --- | --- | --- | --- |
| 1 | 🟠 Hold *(v2)* | **Play Games (`825 pts` free)** | Optional **29 new achievements** (Total Score `225`, Banana Hoarder `100`, Daily Login `100`, Win Streaks `150`, Wheel/Quick Fun `75`, Reserve `175`) + **`Total Score` leaderboard** + **Friends** toggle + **Events** | `README.md` (Parked) | `42` medals & `3` LBs already ✅ Done |
| 2 | 🟠 Hold *(v2)* | **Retention** | **Win-Streak Chest / Starting Boosters** (consecutive wins grant free boosters) | `FEATURE_UPDATES.md` (#2) | Protect ad economy alongside Daily Login/Wheel/Missions |
| 3 | 🟠 Hold *(v2)* | **Growth** | **Weekly Star Chest** (collect e.g. 20 stars → Jungle Chest) | `FEATURE_UPDATES.md` (#11) | Overlaps Daily Missions/Login/Wheel |
| 4 | 🟠 Hold *(v2)* | **Branding / LiveOps** | **Seasonal / Occasion App Icon Switching** (`<activity-alias>` + Firebase Remote Config — free Spark plan) | `FEATURE_UPDATES.md` (#15) | Parked for Play Store **v2** (avoid launcher/shortcut churn in v1) |
| 5 | 🟠 Hold *(v2)* | **Accessibility & Perf** | **Phase 15:** low-end profiling, full **TalkBack** walkthrough, frame-time/memory check | `PREMIUM_GAME_IMPLEMENTATION_PLAN.md` (Phase 15) | Revisit only if **Android Vitals** shows slow frames/memory warnings or a player reports a TalkBack issue |
| 6 | 🟠 Hold *(v2)* | **Game Modes** | **Endless / Classic / Arcade Mode** | `FEATURE_UPDATES.md` (#4) | Optional extra mode beside the `600+` levels map |
| 7 | 🟠 Hold *(v2)* | **Animations & Game Feel** | **Remaining-Moves Celebration (`#41`)** — convert leftover moves at win into quick bonus pops/fireballs + tap-to-skip | `v1.0.0.15` edge-case/polish audit | End-of-level state machine/timing change; park for v2 polish (respect `reducedMotion`) |
| 8 | 🟠 Hold *(v2)* | **Level Balance / Analytics** | **Early-Level Pacing Review (`#47`)** — inspect per-level `level_won`/`level_lost`/`moves_remaining` and tune `L1–L30` JSONs | `v1.0.0.15` Analytics audit (`97.8%` win rate on `82` early users) | Wait for more post-launch real-player data before tightening moves |

---

## v1.0.0.14 (`versionCode 14`) — Released (Internal Testing)

**Build / Branch:** `release/1.0.0.14` (published to Google Play `internal` track `[completed]`; `202/202` unit tests passed)

| # | Status | Area | Item | Source / Notes |
| --- | --- | --- | --- | --- |
| 1 | ✅ Done | **Retention (#7)** | **Daily Missions UI & Rewards** (`5` daily goals, `5/5` Bonus Chest after 5th claim, green jungle UI polish, `AllMissionsDoneCard`, bonus-shot guard, **Room `v11` + HMAC + Play Games Cloud Save**) | `FEATURE_UPDATES.md` (#1), `DailyMissionPolicyTest`, `CloudSavePolicyTest` |
| 2 | ✅ Done | **Map & HUD Refresh** | **Day/Night fullscreen wide-road maps**, 5 pinned wooden jungle HUD booths (`Wheel`, `Shop`, `Missions`, `Leaderboard`, `Daily Login`), refreshed **banana coin pill** (`board_state_field.webp` + `banana_coin.webp`), uniform `BounceImageButton` pulse | Verified live on `RZCW217QQZH` (`1080×2340`) |
| 3 | ✅ Done | **Core Gameplay Fix** | **Level 67 & all `rising_tide` soft-lock fix** (`38, 40, 67, 80, 86, 92, 99` + generated templates): `mRoot--` paired with `shift(gridHeight)`, `Bubble.shiftBubble()` accumulates same-frame shifts, `setBubbleColor(BLANK)` checks `mShiftDown \|\| mShiftUp` | See `v1.0.0.13` Finding #1 below |
| 4 | ✅ Done | **Release & QA** | **`v1.0.0.14` published & verified** on Google Play Internal Testing (`26M` R8 AAB, Crashlytics mapping uploaded, `WhatsNewManager` + `internal.txt` updated) | All QA checks passed |

---

## v1.0.0.13 (`versionCode 13`)

**Build / Branch:** `release/1.0.0.13` (`c753a40`; fix shipped in `release/1.0.0.14`)  
**Reported by:** Family testing (screenshot of Level 67)

| # | Area | Severity | Status | Finding | Root Cause / Fix Plan |
| --- | --- | --- | --- | --- | --- |
| 1 | Core Gameplay — `RISING_TIDE` Soft-Lock (Level 67 & all `rising_tide` levels) | High | **Shipped in `v1.0.0.14`** | On **Level 67** (`rising_tide`), the entire board appeared **100% empty** (0 visible bubbles) while the top-right target still showed **`29` remaining**, score **`1.6K`** (3 stars lit), and **`5` shots left** — soft-locking the player with nothing to hit. Affects all **7** authored `rising_tide` levels (**38, 40, 67, 80, 86, 92, 99**) plus generated levels templated from them. | **(1)** `BubbleSystem.kt`: `LevelType.RISING_TIDE` decremented `mRoot--` (1 full row) every 2 shots while only calling `shift(gridHeight * 0.35f)`, losing `0.65` row per trigger until `mRoot` hit `0` and all remaining bubbles sat culled above `-mHeight * 0.72f`. Fixed to `shift(gridHeight)` so `mRoot` and `mY` stay locked (`(row - mRoot) * gridHeight + gravityOffset`). **(2)** `Bubble.kt`: `shiftBubble()` overwrote `mShiftPosition = mY + shiftDistance` instead of accumulating onto an active shift (dropping pending row scrolls when `shiftBubble()` and `applyLevelMechanicShot()` ran in the same frame for `RISING_TIDE`/`GRAVITY_FLIP`), and `setBubbleColor(BLANK)` checked `isShifting` (which includes `SHIFTING_HEX` `ringMillis > 0L` when `mShiftPosition == 0f`) instead of `mShiftDown \|\| mShiftUp`. **Verified:** `0` analyzer errors, `:app:testDebugUnitTest` (`202 passed, 0 skipped, 0 failed`). |

---

## v1.0.0.12 (`versionCode 12`)

**Build / Branch:** `dev` (uncommitted local edits)

| # | Area | Severity | Status | Finding | Root Cause / Fix Plan |
| --- | --- | --- | --- | --- | --- |
| 1 | Win Dialog UX | Low | **Fixed locally** *(uncommitted)* | Clearing Level 90 displayed `"10-level milestone!"` on `WinDialogOverlay`, which looked confusing/wrong on higher multiples of 10. | `LevelResultPolicy.kt` sets `milestoneReached = firstClear && level % 10 == 0` (used to pace milestone interstitials in `GameController.kt`). Removed the hardcoded `"10-level milestone!"` `Text` from `WinDialogOverlay` in `GameDialogs.kt` while preserving `milestoneReached` ad pacing. |
| 2 | Core Gameplay — Shot Attachment & Pathing | High | **Fixed locally** *(uncommitted — ready for device test)* | Launched bubbles occasionally vanish mid-flight or disappear without attaching/detonating (`DOUBLE_SHOOTER` follow-ups lost, `BombBubble`/`ColorBubble` silently consumed, Fireball stopping mid-air at side walls). **100% reproducible** across all 2,230 levels: **985** `NO_COLLIDED_SLOT` + **118** `NO_CEILING_SLOT` failures in 14 opening shots/level simulation (widened side gutter from `DESIGN_WIDTH = 4333f` exposed bank shots hitting packed `col 0`/`col 10` edge bubbles). Confirmed on user's `09:26` screenshot: last `1`-move blue bank shot hits `(0,0)` BLUE where all 6 neighbors are null/occupied, triggering `returnUnattachedShot()` in an endless loop; raw Euclidean fallback would also pick `(3,0)` under RED instead of `(0,2)` next to the BLUE cluster. | Fixed across 6 files + 7 regression unit tests (`ShotAttachmentFallbackTest.kt`): **(1)** `BubbleResolution.kt` — added `matchingClusterAttachTarget(...)` (local same-color BFS `maxDepth = 3`, preferring visible open cells adjacent to the aimed cluster so matching corner shots like `(0,0)` BLUE attach at `(0,2)` and pop the cluster instead of warping to `(3,0)` under RED), tiered `nearestAttachableFallback(...)` (visible occupied-adjacent → any occupied-adjacent → visible open → any open), and `ceilingAttachTarget(...)`. **(2)** `BubbleSystem.kt` — removed unsafe `row[0].mY` cull in `firstContact()` and used `minSegY..maxSegY`; added `isVisibleCell`/`hasOccupiedNeighbor`, `matchingClusterAttachTarget` + `nearestAttachableFallback` + `addRow()` fallback in `getCollidedBubble()` and clamped `safeRoot` + `ceilingAttachTarget` + `addRow()` in `addCeilingBubble()`. **(3)** `PlayerBubble.kt` — added `sampleDistances` cumulative interpolation (fixes zero-length `PORTAL_PAIR` jump inflation), made piercing Fireball trace full path to ceiling and step along real segment direction across wall bounces, guarded `MAGNET_ZONES` `vy <= -0.18f`, clamped wall-bounce start & capped `bounces < 64` (reflect inward instead of breaking with `hit = null`). **(4)** `BasicBubble.kt` — retries `addCeilingBubble(...)` before `returnUnattachedShot()`, logs warning, and always calls `bubbleQueue.returnBubble(...)` (prevents `DOUBLE_SHOOTER` `followUpFlying` loss). **(5)** `BombBubble.kt` & `ColorBubble.kt` — fallback `getCollidedBubble(this, bubble) ?: bubble` so packed-board boosters always detonate. **Verified:** `:app:testDebugUnitTest` (`157 passed, 0 skipped, 0 failed`), `31,220` simulated shots across all `2,230` levels (`unattached=0, timeouts=0`), re-deployed to `RZCW217QQZH`. |

---

## v1.0.0.10 (`versionCode 10`)

**Build / Branch:** `release/1.0.0.10` (`b5dc548` + local fix for Finding #1)  
**Test Device:** Samsung S23 (`RZCW217QQZH`) — Play Store Internal Testing build  

| # | Area | Severity | Status | Finding | Root Cause / Fix Plan |
| --- | --- | --- | --- | --- | --- |
| 1 | Play Games Sign-In | High | **Fixed locally** *(uncommitted in `MainActivity.kt`)* | Closing and reopening the app continuously pops up the Google Play Games **"Select a Play Games profile"** dialog. Logcat showed `Sign-in authenticated: false`. | `signInRequested` was only an in-memory local variable in `MainActivity.startGameServices()`, resetting to `false` on every cold start. Fixed by persisting `auto_signin_attempted` in `play_games_cloud_sync` `SharedPreferences`, auto-prompting once, and showing the Map retry pill thereafter. *(Also confirm whether tapping **Continue** stays signed in — if not, check Play App Signing SHA-1 in Google Cloud / Play Games Services.)* |
| 2 | Gameplay Checkpoint Resume UX | Medium | **Fixed locally** *(uncommitted)* | After closing mid-level and reopening, the level loads for ~1 second showing the **initial authored board**, then suddenly changes the bubbles/balls to where the player left off. | `GameRoute` now preloads & decodes `GameAttemptCheckpoint` on `Dispatchers.IO` alongside level loading *before* creating `MyGame`/`GameView`, and `GameController.onStart()` restores the board, queue/balls, and HUD synchronously before the first rendered frame. Restart clears the preloaded checkpoint (`sessionKey == 0`). |
| 3 | AdMob UMP Consent | Low *(console / log noise)* | **Open** *(parked — verify propagation)* | Logcat logged `[ump_info_update_failed] code=3: no form(s) configured for app ID ca-app-pub-4121966223103572~8985491731` on launch and resume. | `Monkey Pop GDPR` is **Published** for **Bubble Shooter** (modified `Dec 26, 2026`, matching App ID `ca-app-pub-4121966223103572~8985491731`). Likely AdMob CDN propagation delay (15 min–24h). **Code follow-up:** Deduplicate `code=3` non-fatal logging in `ConsentManager.kt` so it doesn't spam Crashlytics/Analytics on every `onResume()`. |
| 4 | Map Chapter Advance After Milestone (Level 10 → 11) | High | **Fixed locally** *(uncommitted)* | After completing Level 10 and watching the automatic milestone interstitial video ad, returning to the Map still showed **levels 1–10** instead of advancing to **11–20**, and did not auto-open Level 11. | `MapScreen` used `rememberSaveable(unlockedPage) { mutableIntStateOf(unlockedPage) }`. In Compose `runtime-saveable`, restoring from the navigation back stack's `SavedStateRegistry` does **not** validate restored values against changed `inputs`, so the saved `page = 0` overrode the new `unlockedPage = 1` (and skipped `LaunchedEffect(Unit)`'s `page == unlockedPage` auto-prompt). Fixed by saving `lastUnlockedPage` alongside `page` and resolving via `LevelMapPaging.resolvePage(...)` on the first frame. |
| 5 | Cloud Restore on Reinstall (Release) | High | **Fixed locally** *(uncommitted — verify on Play Store release)* | After completing 13 levels on the release build, uninstalling, reinstalling, and signing in with Google Play Games, the game still started at **Level 1**. | **Confirmed via Play Store screenshot:** the **`Cloud Sign-In`** pill was visible on the Map (`playGamesSignInFailed = true`), meaning the Play Store build failed Play Games auth — add the **Play App Signing SHA-1** under **Play Console → Play Games Services → Configuration → Credentials**. Also fixed 4 real restore bugs in code (`MainActivity`, `PlayGamesCloudSave`, `CloudSavePolicy`, `UserProfileRepository`) so restores won't silently drop `Conflict` or fail on unrelated field writes. |
| 6 | Map UI — `Cloud Sign-In` Pill Overlap | Medium | **Fixed locally** *(uncommitted)* | On the Map screen when Play Games sign-in fails, the **`Cloud Sign-In`** pill is drawn directly on top of the green **`1–10`** chapter pager bar at bottom center. | Both `MapPageSelector` and the `cloudSignInFailed` pill used `Alignment.BottomCenter` with `padding(bottom = dimens.spacing.sm)`. Moved the pill to `Alignment.BottomStart` above the Settings button (`bottom = dimens.button.round + dimens.spacing.sm * 2`) with cutout inset so `< 1–10 >` and Level 1 stay completely unobstructed. |

### Detailed Notes

#### Finding #1 — Repeated Play Games sign-in prompt
- **Files changed:** `app/src/main/java/com/ravlal/monkeypop/MainActivity.kt`
- **Verification:** `:app:testDebugUnitTest :app:assembleDebug` passed (`131 passed, 0 skipped, 0 failed`).
- **Pending:** Commit & push with the rest of the `v1.0.0.10` fix batch; verify on the Play Store build that tapping **Continue** authenticates cleanly.

#### Finding #2 — Visible board flash on checkpoint restore
- **Files changed:** `app/src/main/java/com/ravlal/monkeypop/ui/navigation/MonkeyPopNavHost.kt` (`GameRoute` / `GameRouteContent`), `app/src/main/java/com/ravlal/monkeypop/game/MyGame.kt`, `app/src/main/java/com/ravlal/monkeypop/game/GameController.kt`
- **Fix applied:** Preload & decode `GameAttemptCheckpoint` on `Dispatchers.IO` alongside `levelManager.getLevel(level)` before creating `MyGame`, initialize `GameHudState` with checkpoint moves/score/keys immediately, and call `restoreCheckpoint(preloaded)` synchronously inside `GameController.onStart()` before the first rendered frame (with `balanceLimit` republished after restore and `sessionKey == 0` guard so Restart starts fresh).
- **Verification:** `:app:testDebugUnitTest :app:assembleDebug` passed (`131 passed, 0 skipped, 0 failed`).
- **Pending:** Commit & push with the rest of the `v1.0.0.10` fix batch; smoke-test mid-level close & reopen on device.

#### Finding #3 — AdMob UMP `code=3`
- **Console check:** Confirm `Monkey Pop GDPR` resolves after propagation and Privacy Policy URL (`https://ravitejaemandi.blogspot.com/2026/12/privacy-policy-for-monkey-pop.html`) is saved.
- **Files to consider:** `app/src/main/java/com/ravlal/monkeypop/services/ads/ConsentManager.kt`

#### Finding #4 — Map stuck on levels 1–10 after clearing Level 10
- **Files changed:** `app/src/main/java/com/ravlal/monkeypop/ui/screens/LevelMapPaging.kt`, `app/src/main/java/com/ravlal/monkeypop/ui/screens/MapScreen.kt`, `app/src/test/java/com/ravlal/monkeypop/LevelMapPagingTest.kt`
- **Root cause:** Compose `rememberSaveable(unlockedPage)` restores the saved `page` (`0`) from `NavHost`'s back stack `SavedStateRegistry` without re-validating changed `inputs` (`unlockedPage = 1`), leaving the map on page `0` (levels 1–10) after clearing any milestone level (10, 20, 30, …) and preventing the 1.2s auto-open dialog from running.
- **Fix applied:** Added `LevelMapPaging.resolvePage(savedPage, savedUnlockedPage, currentUnlockedPage, maxPage)` and persisted `savedUnlockedPage` alongside `savedPage` in `MapScreen` so chapter unlocks (and cloud restores) immediately jump to the new chapter on the first frame while keeping manual browsing intact when the unlocked chapter hasn't changed. Updated the 1.2s auto-prompt check to compare live `savedPage == LevelMapPaging.pageFor(state.currentLevel)`.
- **Verification:** `:app:testDebugUnitTest :app:assembleDebug` passed (`133 passed, 0 skipped, 0 failed`).
- **Pending:** Commit & push with the rest of the `v1.0.0.10` fix batch; verify on device after clearing a milestone level (10 → 11) that the Map opens directly on levels 11–20 and auto-prompts Level 11 (or Daily Wheel if ready).

#### Finding #5 — Release reinstall loads Level 1 after Google Sign-In
- **Files changed:** `app/src/main/java/com/ravlal/monkeypop/services/cloud/CloudSavePolicy.kt`, `app/src/main/java/com/ravlal/monkeypop/services/cloud/PlayGamesCloudSave.kt`, `app/src/main/java/com/ravlal/monkeypop/data/repository/UserProfileRepository.kt`, `app/src/main/java/com/ravlal/monkeypop/MainActivity.kt`, `app/src/test/java/com/ravlal/monkeypop/CloudSavePolicyTest.kt`
- **Root causes fixed:**
  1. `MainActivity` auto `signIn()` and `retryPlayGamesSignIn()` callbacks now route through shared `handleSyncResult(...)` so `Result.Conflict`, `Result.Restored`, `Result.RestoreAvailable`, and `Result.Synced` are all handled consistently; auto `signIn()` wakes the sync loop afterward, and manual retry resets prompt suppression (`restorePromptShown` / `conflictToastShown`).
  2. Removed the one-shot `conflictReported` lock inside `PlayGamesCloudSave.conflict()` that turned every later `Conflict` into `Unavailable` for the rest of the session; duplicate dialog/toast suppression is now handled solely in `MainActivity`.
  3. Added `CloudRestoreGuard.isFresh(...)` (ignores name entry, audio/accessibility prefs, and tutorial flags) and `CloudRestoreGuard.hasSameRestoreState(...)` (checks progression/economy/daily/wheel state only, ignoring `updatedAt`, name, prefs, lives ticks, and tutorial flags) so **Load Cloud** does not fail when unrelated metadata changes while the dialog is open.
  4. Added Crashlytics non-fatal reporting (`cloud_restore_failed`, `cloud_restore_stale_local`, `cloud_restore_storage_unavailable`) and reset `restorePromptShown = false` when a restore attempt fails so release issues are immediately visible in Crashlytics and users can retry.
- **R8 check:** Verified `PlayGamesCloudSave`, `CloudProfileCodec.decode`, and `game_services_project_id` / `txt_cloud_*` strings are preserved in `app/build/outputs/mapping/release/mapping.txt` and `resources.txt` (`PackedProgress` and `CloudSavePolicy` are inlined normally).
- **Confirmed & verified live on Play Store (`2026-12-26 20:30`):** Root cause on release was **Play Games Services config still in `Draft`** with **Debug (`F7:31:...`)** selected for `Use for new installs` instead of **Monkey Pop Play Store (`8A:A0:C6:FC:D7:16:00:0C:51:9F:B4:8E:4F:AE:84:48:83:C2:1A:1F`)**. After switching **Use for new installs** to **Monkey Pop Play Store** and publishing Play Games Services, fresh Play Store install (`installerPackageName=com.android.vending`, `v1.0.0.10`) logged `PlayGamesCloudSave: Sync status: RestoreAvailable` at `20:30:38.467` and restored directly to **Level 67** (chapter `61–70`, 61/62/63/66 at 3 stars, 68–70 locked, `100K` bananas, no `Cloud Sign-In` pill).
- **Code hardening also included locally:** The 4 cloud-restore fixes above prevent silent dropped `Conflict` results, `conflictReported` lockouts, and false restore failures on unrelated metadata changes once shipped in the next AAB.

#### Finding #6 — `Cloud Sign-In` pill overlaps chapter pager on Map
- **Files changed:** `app/src/main/java/com/ravlal/monkeypop/ui/screens/MapScreen.kt`
- **Root cause:** Both `MapPageSelector` (`< 1–10 >`) and the `cloudSignInFailed` retry pill were anchored at `Alignment.BottomCenter` with `padding(bottom = dimens.spacing.sm)`.
- **Fix applied:** Moved the `Cloud Sign-In` pill to `Alignment.BottomStart` above the Settings button (`start = dimens.spacing.sm`, `bottom = dimens.button.round + dimens.spacing.sm * 2`) with `displayCutout.only(WindowInsetsSides.Start)` inset and slightly higher surface opacity (`0xF2FFF4D2`).

---

## v1.0.0.11 (`versionCode 11`) — Testing Build

**Build / Branch:** `release/1.0.0.11` (from `dev` with `v1.0.0.10` Findings #1, #2, #4, #5, #6 fixed)  
**Test Device:** Samsung S23 (`RZCW217QQZH`) — Play Store Internal Testing update (`10` → `11`, `installerPackageName=com.android.vending`)  

### Live QA Verification Status
| # | Area | Status | Verification Notes |
| --- | --- | --- | --- |
| 1 | Play Games auto sign-in once | **PASS** | Cold restart (`21:56:52`, `PID=14597`) logged `Sync status: NotSignedIn` without re-prompting the sign-in dialog. |
| 2 | Mid-level checkpoint resume (no flash) | **PASS** | Verified live on `v1.0.0.11` — resuming mid-level shows the saved board state with no initial-board flash. |
| 3 | AdMob UMP consent (`code=3`) | **Open** | Still logged `[ump_info_update_failed] code=3` at `21:53:23`, `21:53:36`, and `21:56:52` for `ca-app-pub-4121966223103572~8985491731`. Also fired twice when sign-in dialog closed (optional dedupe in `ConsentManager.kt`). |
| 4 | Map chapter advance past milestone | **PASS** | Verified live on `v1.0.0.11`: cleared Level 70 → milestone interstitial `AdActivity` played & closed (`22:10:53`) → Level 70 cleared → Next jumped directly to chapter **`71–80`** (`Level 80, locked` visible) and **auto-opened the `Level 71` popup**. Cloud synced (`22:11:40.501`). |
| 5 | Play Games cloud sign-in & sync | **PASS** | Play Store `v1.0.0.11` APK uses V3.0 signer SHA-1 `35:91:43:B7:2B:85:6E:95:CB:AC:94:0C:BD:0C:84:71:B7:E8:CB:93` (+ V3.2 Hybrid PQC signer). Initially returned `DEVELOPER_ERROR (10002)`. Added matching Android OAuth client in `wordslist-a3bcb` (`995167710324`) and Play Games Services (`Use for new installs`, anti-piracy `Off`), published, tapped `Cloud Sign-In` → logged `Post manual sign-in sync status: Synced` (`22:04:44.407`) and cleared pill. |
| 6 | Map `Cloud Sign-In` pill overlap | **PASS** | Verified live on S23: `Cloud Sign-In` (`[28,1792][348,1936]`) sits cleanly above `Settings` (`[28,1964][172,2108]`), zero overlap with chapter pager or Level 61. |

**Included Fixes:**
- Finding #1 — Play Games auto sign-in attempted once (persisted in `play_games_cloud_sync`).
- Finding #2 — Checkpoint restored synchronously before the first rendered frame (no initial-board flash).
- Finding #4 — Map advances cleanly past milestone chapters (Level 10 → 11–20) after interstitial ads.
- Finding #5 — Cloud restore hardening (`handleSyncResult`, removed `conflictReported` lock, `CloudRestoreGuard`, Crashlytics restore errors). *(Play Console config updated with V3.0 signer `35:91:43:...` set for new installs alongside `8A:A0:...`.)*
- Finding #6 — `Cloud Sign-In` retry pill moved above Settings (`Alignment.BottomStart`), clear of `1–10` pager on all form factors.

**Still Open / Deferred:**
- Finding #3 — AdMob UMP `code=3` log noise (still firing on `onResume`, including after closing interstitial `AdActivity` at `22:11:28.803`; verify AdMob Privacy & messaging form + dedupe in `ConsentManager.kt` for `v1.0.0.12`).
- Pre-production cleanup (future release): Reset Room DB to `version = 1` (keeping `UserProfileEntity.CURRENT_SCHEMA_VERSION` / `CloudProfileCodec`), add `android:appCategory="game"`, clean up `hapticsEnabled` mapping, Daily Missions UI & rewards (Phase 7), and review Firebase Analytics funnel & Crashlytics data.

---

## v1.0.0.12 (`versionCode 12`) — In Progress

> *(Historical note: `FEATURE_UPDATES.md` was removed from the working tree after v1.0.0.16 and remains in Git history.)*

| # | Area | Severity | Status | Finding / Fix | Notes |
| --- | --- | --- | --- | --- | --- |
| 1 | Home & Map UI — Unequal Button Sizes | Low | **Fixed locally** *(uncommitted)* | Circular buttons on Home and Map looked inconsistent in size (`btn_player` filled only `86%×88%` of `1312×1199`, `btn_setting` `93%×93%`, `btn_wheel` `94%×99%`, vs `btn_policy`/`btn_shop` `~99–100%`). | Cropped transparent margins and centered `btn_policy`, `btn_setting`, `btn_player`, `btn_wheel`, and `btn_daily_login` in square WebP canvases (`96–100%` fill). `btn_policy.png` converted to `166 KB` WebP. |
| 2 | AdMob UMP — Dedupe `code=3` Logging | Low | **Fixed locally** *(uncommitted)* | `ump_info_update_failed` (`code=3`) re-fired on every `onResume()` / ad close when `lastUpdateSucceeded` was `false`. | Added session-scoped `misconfiguredThisSession` skip for `code=3` and per-code Crashlytics/log dedupe in `ConsentManager.kt`. *(Still re-verify AdMob GDPR form after propagation.)* |

