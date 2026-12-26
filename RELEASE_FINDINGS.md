# MonkeyPop Release Findings & Fixes Log

Track real-device QA findings, root causes, and fix status per release version.
Add each new release section below (newest at the top).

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
**Included Fixes:**
- Finding #1 — Play Games auto sign-in attempted once (persisted in `play_games_cloud_sync`).
- Finding #2 — Checkpoint restored synchronously before the first rendered frame (no initial-board flash).
- Finding #4 — Map advances cleanly past milestone chapters (Level 10 → 11–20) after interstitial ads.
- Finding #5 — Cloud restore hardening (`handleSyncResult`, removed `conflictReported` lock, `CloudRestoreGuard`, Crashlytics restore errors). *(Play Console config also published with `Monkey Pop Play Store` `8A:A0:...` set for new installs.)*
- Finding #6 — `Cloud Sign-In` retry pill moved above Settings (`Alignment.BottomStart`), clear of `1–10` pager on all form factors.

**Still Open / Deferred:**
- Finding #3 — AdMob UMP `code=3` log noise (verify CDN propagation on `v1.0.0.11` live test; optional `ConsentManager.kt` dedupe if still noisy).
- Pre-production cleanup (future release): Reset Room DB to `version = 1` (keeping `UserProfileEntity.CURRENT_SCHEMA_VERSION` / `CloudProfileCodec`), add `android:appCategory="game"`, clean up `hapticsEnabled` mapping, Daily Missions UI & rewards (Phase 7), and review Firebase Analytics funnel & Crashlytics data.
