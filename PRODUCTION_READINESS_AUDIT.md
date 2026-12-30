# Monkey Pop — Production Readiness Audit (`v1.0.0.15` → Pre-`v1.0.0.16`)

- **Branch audited:** `audit/complete-game-quality-audit_v1.0.0.15` (branched from `dev` @ `efcfc6e`; `master` / `release/1.0.0.15` untouched @ `15577fd`)
- **App ID / Version:** `com.ravlal.monkeypop` (`versionCode 15`, `versionName "1.0.0.15"`, not bumped during audit)
- **SDK Config:** `minSdk = 24`, `targetSdk = 36`, `compileSdk = 37`, AGP `8.13.2`, Kotlin `2.3.10`, JVM `17`
- **Audit Date:** `2026-12-30`

> **Release Recommendation:** **READY FOR INTERNAL / CLOSED TESTING (`v1.0.0.16` RC), NOT YET UNIVERSAL-DEVICE-CERTIFIED**
> Automated unit/stress tests (`234/234` debug & release), R8 release packaging (`24.34 MB` APK), `lintVitalRelease`, 16 KB ELF alignment, and all `700` JSON level invariant checks pass with zero P0/P1 code blockers. Real-device testing on low-RAM (`2–3 GB`), mid-range, foldable/tablet (`sw >= 600dp`), and high-refresh devices—plus Play Games/AdMob/UMP live verification—remains required before broad production rollout.

---

## 1. Status Summary Across All Audit Areas

| # | Audit Area | Status | Highest Finding | Notes |
|---|---|---|---|---|
| 1 | Architecture & Build Config | `PASS` (with warnings) | P2 | AGP `8.13.2` tested up to `compileSdk 36.1`, project uses `37`. `GeneratedLevels.kt` & `LegacyDataMigrator.kt` unused in prod (P3). |
| 2 | Level Catalog & Mechanics (`L1–L700`) | `PASS` (bounded) | P2 | `0` hard errors, `0` exact duplicates, `0` tight-move warnings. `27` silhouette-dup groups, `6` difficulty spikes (`L180->L182 collect`). Automated winning-path solver covers `POP_BUBBLE`/`COLLECT_ITEM` basic boards only — NOT all 19 mechanics. |
| 3 | Core Gameplay & Engine | `PASS` | — | Prior fixes in `efcfc6e` (`BubbleMotionState` for `SHIFTING_HEX`, checkpoint v2, boosters, sap masking, `ComboCounter`, shared `BonusSystem` firework pools) + `InputController` threading audit clean. |
| 4 | UI, Insets & Screen Compatibility | `PASS` (needs device QA) | P2 | `statusBars`/`navigationBars`/`displayCutout` handled across screens. `ResponsiveMetrics` caps OS `fontScale` at `1.25x` (prevents clipping, trades off giant-text reflow). `screenOrientation="portrait"` is ignored on API 36 `sw >= 600dp` large screens (`ResponsiveMetrics` has centered 1:2 board fallback). |
| 5 | Performance, Memory & Drawables | `PASS` (improved) | P1→FIXED | Fixed `MapScreen` opaque `map_fullscreen_day/night` (`painterResource` → `SampledImage RGB_565`) and `GameScreen` monkey sprites (`inScaled = false`). `34` drawables in `res/drawable/` are `>= 1 MP` (`menu_home_day.webp` is `4012×5483`); moving static assets to `drawable-nodpi/` at target sizes remains a P2 optimization. |
| 6 | Database, SQLCipher & Cloud Save | `PASS` (improved) | P2→FIXED | Fixed `pendingLevelResults` retry overwrite race in `UserProfileRepository`. Room migrations `2→11`, AES-256-GCM Keystore wrapping, HMAC integrity checks, and conflict-safe `CloudSavePolicy` verified clean. `exportSchema = false` noted (P3). |
| 7 | Lifecycle & Process Death | `PASS` | P2 | `MainActivity`, `MyGame`, `LivesTimer` (monotonic + clock-skew guard), and `ActiveGameCheckpoint` verified. `SmartNotificationScheduler.syncAndSchedule` runs WorkManager enqueue on main thread in `onStop()` (P3). |
| 8 | Network, Ads, UMP & Offline | `PASS` | — | `AdManager` (exponential backoff, `NetworkCallback` retry, clean `destroy()`), `ConsentManager` (UMP-gated, offline retry), `InAppUpdateManager`, `InAppReviewManager` all guarded offline and on destroyed Activity. |
| 9 | Security & Privacy | `PASS` | P3 | `backup_rules.xml` & `data_extraction_rules.xml` exclude encrypted DB, `-shm`/`-wal`, `monkeypop_keystore_meta.xml`, and `play_games_cloud_sync.xml`. `PendingIntent` uses `FLAG_IMMUTABLE`. Zero WebViews. Zero-PII `AnalyticsTracker`. `app/google-services.json` is not gitignored (normal for Firebase Android client config; signing/service-account files ARE gitignored). |
| 10 | Audio, Haptics & Accessibility | `PASS` (improved) | P2/P3 | Raised `ShopNativeAd` CTA `minHeight` from `38dp` to `48dp`. `BubbleSystem` `Log.d` guarded one-shot. `MainActivity.requestGameAudioFocus()` requests `AUDIOFOCUS_GAIN` even when music & sound are muted (P2 polish). `GameHaptics` KDoc says default `false` while migration defaults `1` (P3). |
| 11 | Stress & Unit Testing | `PASS` | — | Added `ProductionReadinessStressTest` (10,000-frame `BubbleMotionState` stress test + policy/overflow invariants). Debug & Release unit suites both pass `234/234`. |
| 12 | Instrumented / On-Device Perf & Profiler | `NOT TESTED` | — | Requires real Android devices / emulators (`2 GB`, `3–4 GB`, `6–8 GB`, `12 GB+`, tablet/foldable, API 24 & API 36). |
| 13 | Release Build, R8 & 16 KB Alignment | `PASS` | P2 | `:app:assembleRelease` succeeded (`24.34 MB` APK, `assets/levels.mpidx` = `142.5 KB`, `data.xml` NOT packaged). `lintVitalRelease`, R8 shrinking, Art profile compilation, and `zipalign -c -P 16 -v 4` (all 12 `.so` libs OK) passed. |

---

## 2. Verified Fixes Applied in This Audit Pass

### Pass 1 (`c752d0f`)
1. **[P2 — Data Integrity] `UserProfileRepository.kt` (`pendingLevelResults` retry race)**
   - **Root cause:** `update()` called `drainPendingRetriesOnExecutor()` *before* `dao.upsertProfile(signed)`, where `signed` had been captured before the retry ran — silently overwriting retried level-win rewards/unlocks on disk. Additionally, `drainPendingLevelResultsOnExecutor()` replaced `_profileFlow.value = signed` unconditionally even if a concurrent main-thread `update()` ran during the DB transaction.
   - **Fix:** Split `drainPendingRetriesOnExecutor(includeLevelResults: Boolean = true)` so `update()` writes `signed` first and calls `drainPendingLevelResultsOnExecutor()` afterward; guarded `_profileFlow.value` publication with identity check (`_profileFlow.value === current`) and delta merge fallback when concurrent edits occurred.
2. **[P1/P2 — Low-RAM OOM Protection] `MapScreen.kt`**
   - **Root cause:** Opaque `map_fullscreen_day.webp` / `map_fullscreen_night.webp` (`941×1672`, `hasAlpha: no`) sit in `res/drawable/` (not `drawable-nodpi/`) and were loaded via raw `painterResource(...)`, allowing density upscaling on `xxhdpi`/`xxxhdpi` phones.
   - **Fix:** Switched to `SampledImage(..., useRgb565 = true)` (`inScaled = false`, `RGB_565`).
3. **[P2 — High-DPI Bitmap RAM] `GameScreen.kt`**
   - **Root cause:** 4 `BitmapFactory.decodeResource` calls for `monkey_sit` / `home_monkey_catch` set `inSampleSize = 4` without `inScaled = false`, causing unnecessary density upscaling on high-DPI phones.
   - **Fix:** Added `inScaled = false` to all 4 `BitmapFactory.Options` blocks.
4. **[P2/P3 — Accessibility Touch Target] `ShopNativeAd.kt`**
   - **Root cause:** Native ad CTA button used `minHeight = dp(38)` (< `48dp` minimum recommended touch target).
   - **Fix:** Increased to `minHeight = dp(48)`.
5. **[Test Coverage] `ProductionReadinessStressTest.kt`**
   - Added deterministic randomized 10,000-frame `BubbleMotionState` stress test plus invariants for `PerformancePolicy`, `AdRetryPolicy`, `CloudSyncBackoff`, `CloudSavePolicy`, and `LevelResultPolicy` saturation near `Int.MAX_VALUE`/`Long.MAX_VALUE`.

### Pass 2 (P2 Hardening)
6. **[P2 — High-DPI RAM & GPU Cache] `app/src/main/res/drawable-nodpi/` (`34` assets)**
   - **Root cause:** `34` `>= 1 MP` WebP/PNG assets sat in `res/drawable/` (treated as `mdpi` 160 dpi), allowing Android to upscale them `3×–4×` on `xxhdpi`/`xxxhdpi` devices.
   - **Fix:** Moved all `34` assets via `git mv` into `app/src/main/res/drawable-nodpi/` with zero resource-ID changes or collisions. *(Note: downscaling the underlying `menu_home_day.webp` `4012×5483` pixel file remains an optional future disk-size win.)*
7. **[P2 — Audio Focus UX] `MainActivity.kt` & `MonkeyPopNavHost.kt`**
   - **Root cause:** `requestGameAudioFocus()` always requested `AUDIOFOCUS_GAIN`, pausing Spotify/podcasts even when both game music and sound were muted.
   - **Fix:** Added `MainActivity.refreshAudioFocus()` (abandons focus when `!musicState && !soundState`, requests focus only when resumed and audio is enabled) and wired it into startup, `onResume()`, cloud restore, debug reset, and all Music/Sound toggles.
8. **[P2 — Difficulty Transition] `app/levels/levels_0151_0200.json` (`L182`)**
   - **Root cause:** `L182` (`collect`, 5 colors, 82 cells) dropped from `26` moves on the deliberate 3-color `L180` breather down to `16` moves.
   - **Fix:** Eased `L182` player queue from `16` → `18` moves (`"prpbygpybrbpgrybry"`).

*(Earlier fixes already committed on this branch via `efcfc6e` include `PerformanceTier`, `L601–L700`, `L571–L600` easing, `LV 77`, `SHIFTING_HEX`/`BubbleMotionState`, gameplay mutation audit fixes `#1–#6`, `ComboCounter`, and shared `BonusSystem` firework pools.)*

---

## 3. Exact Build & Test Results

| Check | Command | Result |
|---|---|---|
| Debug Unit Tests | `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` | `PASS` — `58` suites, `234` tests, `0` skipped, `0` failed, `0` errors |
| Release Unit Tests | `./gradlew :app:testReleaseUnitTest --no-daemon --console=plain` | `PASS` — `58` suites, `234` tests, `0` skipped, `0` failed, `0` errors (pass 1; pass 2 compiled & passed release APK build) |
| Release APK + R8 + LintVital | `./gradlew :app:testDebugUnitTest :app:assembleRelease --no-daemon --console=plain` | `PASS` — `BUILD SUCCESSFUL` (`3m 37s`), `app-release.apk` = `24.34 MB` |
| Packaged Assets Check | ZIP inspection of `app-release.apk` | `PASS` — `data.xml` absent, `assets/levels.mpidx` = `142,506 bytes` (`700` levels) |
| 16 KB Page-Size Alignment | `zipalign -c -P 16 -v 4 app-release.apk` | `PASS` — all `12` `.so` entries `(OK)`, `Verification successful` |
| Real Device / Emulator UI & Perf | — | `NOT TESTED` (no physical device fleet / Perfetto traces captured in this session) |
| Play Store Publish / AAB Upload | — | `BLOCKED / SKIPPED` (intentionally not executed during audit) |

### `LevelQualityMonitorTest` Diagnostics (`700` JSON Levels)
- **Hard errors:** `0`
- **Exact duplicate board groups:** `0`
- **Tight-move warnings:** `0`
- **Duplicate silhouette groups:** `27` (`L301–L400` and `L401–L500` each cycle 10 silhouettes; 7 pairs in `L114–L162`)
- **Difficulty-spike warnings:** `6` (feature-intro/breather transitions)
  - `L57->L60 (ice_shell): colors 4->6, cells 144->150, moves 28->30`
  - `L56->L61 (color_chain): colors 4->6, cells 142->152, moves 25->29`
  - `L55->L62 (echo_shot): colors 4->6, cells 140->154, moves 25->30`
  - `L58->L64 (gravity_flip): colors 4->6, cells 146->158, moves 26->31`
  - `L59->L65 (shifting_hex): colors 4->6, cells 148->160, moves 26->31`
  - `L180->L182 (collect): colors 3->5, cells 70->82, moves 26->18` *(eased from `16` → `18`; `L180` is an intentional 3-color breather)*

---

## 4. Prioritized Open Backlog & Known Risks

### P0 / P1 (Release Blockers in Code)
- None remaining in inspected code.

### P2 (Recommended Follow-Ups Before Broad 100M+ Scale)
1. **Asset Source Downscaling:** All `34` `>= 1 MP` drawables are now in `drawable-nodpi/` (preventing upscaling); optionally pre-downscaling `menu_home_day.webp` (`4012×5483`) and `board_state.webp` (`4308×408`) will further cut cold decode time.
2. **AGP / `compileSdk` Alignment:** Upgrade AGP beyond `8.13.2` when stable support for `compileSdk 37` ships (or align `compileSdk` to `36`).
3. **Level Silhouette Variety:** Expand unique silhouettes across `L301–L500`.
4. **Full-Mechanic Solvability Simulation:** `GeneratedWinningPathValidator` currently solves basic `POP_BUBBLE` / `COLLECT_ITEM` boards only. Full replay/solver coverage for `spreading_sap`, `ticking_bomb`, `chameleon`, `bomb_chameleon`, `ice_shell`, `portal_pair`, `moving_gate`, `shifting_hex`, `gravity_flip`, `rising_tide`, `key_collection`, `color_chain`, `echo_shot`, and `timed` levels is not mathematically proven.
5. **Large Font Scale (`> 1.25x`):** `ResponsiveMetrics` caps OS font scaling at `1.25x` to avoid HUD clipping; consider reflowable dialogs for `1.5x–2.0x`.

### P3 (Hygiene / Cleanup)
- Dead/legacy files still present in repo: `app/src/main/assets/data.xml` (excluded from APK), `app/src/main/assets/data copy.xml` (excluded from APK), `LegacyDataMigrator.kt` (unused import in `UserProfileRepository.kt`), `GeneratedLevels.kt` (tests-only).
- `MonkeyPopDatabase` sets `exportSchema = false`; enable schema export to support automated Room `MigrationTestHelper` tests.
- `SmartNotificationScheduler.syncAndSchedule` runs WorkManager enqueue in `MainActivity.onStop()`; offloading to `Dispatchers.IO` avoids rare main-thread binder stalls.
- `GameHaptics.kt` KDoc says default `false`, whereas `MIGRATION_4_5` defaults `hapticsEnabled = 1`.
- `app/google-services.json` is tracked/unignored (normal for Firebase Android client config; verify API key restrictions in Google Cloud Console).

---

## 5. Manual Verification Checklist (Required Before `v1.0.0.16` Production Rollout)

- [ ] **Low-RAM (`2–3 GB`, API 24–29):** Cold launch → Home → Map scroll → Level start → Win/Loss → Rewarded ad → Shop (`ShopNativeAd`) — verify zero OOMs, ANRs, or jank.
- [ ] **High-DPI (`xxhdpi`/`xxxhdpi`, `6–12 GB+`) & 90/120 Hz:** Confirm `MapScreen` background and `monkey_sit`/`home_monkey_catch` sprites look crisp with zero blur/artifacts after `RGB_565` / `inScaled = false`.
- [ ] **Tablet & Foldable (`sw >= 600dp`, portrait & landscape, API 36):** Verify API 36 forced rotation/resizability renders centered 1:2 board cleanly with zero clipped HUD or broken touch coordinates.
- [ ] **Notch / Punch-hole / Gesture Navigation:** Check `MenuScreen`, `MapScreen`, `GameScreen`, `GameDialogs` safe areas on `19.5:9` and `20:9` displays.
- [ ] **Cloud Save & Play Games (live credentials):** Fresh install restore prompt, two-device conflict dialog, offline launch → reconnect backoff sync.
- [ ] **Ads & UMP Consent (release build):** EEA consent form flow, privacy options reopen in Settings, rewarded extra-move recovery, banner load/retry, native CTA tap accuracy (`48dp`).
- [ ] **Gameplay Spot-Check:** Play `L77` (`gravity_flip`), `L78` (`shifting_hex`), `L182` (`collect` spike), `L601`, `L650`, `L700` end-to-end including pause/resume/process-kill checkpoint restore.
