# Monkey Pop — `dev_audit` (`v1.0.0.15` Audit Findings & Fixes)

> **Branch-only README.** This `README.md` belongs strictly to **`dev_audit`** (branched from `dev` @ `efcfc6e` to audit `v1.0.0.15` before cutting `v1.0.0.16`). Do **not** merge this `README.md` into `dev` or `master` — keep `dev`'s regular `README.md` on those branches.

- **App / Audited Version:** `com.ravlal.monkeypop` (`versionCode 15`, `versionName "1.0.0.15"`)
- **Branch:** `dev_audit`
- **Base Commit (`dev`):** `efcfc6e`
- **Full Audit Report:** [`PRODUCTION_READINESS_AUDIT.md`](PRODUCTION_READINESS_AUDIT.md)

---

## `v1.0.0.17` Pre-Release Audit Pass (`fc2ca49`)

**Verdict: PASS — 0 blockers (`P0`/`P1`/`P2`).**

| Check | Result |
|---|---|
| **`:app:testDebugUnitTest :app:assembleRelease`** | `BUILD SUCCESSFUL` (`234` passed, `0` skipped, `0` failed; R8 + `lintVitalRelease` clean) |
| **Release APK Size** | **`23 MB`** (down from `24.34 MB` in `v1.0.0.16`) |
| **Packaged `assets/`** | Only `levels.mpidx` (`142,508 B`) + baseline profiles (`data.xml` / `data copy.xml` excluded) |
| **Audio (`res/raw/`)** | `21/21` uniform `.m4a` (`2.4 MB`), 1:1 match with `R.raw.*` refs (`0` orphans, `0` missing) |
| **Drawables (`res/drawable*`)** | `148` non-XML assets, `0` duplicates, `0` broken refs to deleted files; all assets cleared/regenerated |
| **Credits & Fonts** | Menu Music (CC BY 3.0), Gameplay Music (CC0 1.0), SFX (Mixkit), `animals-pop` & `Graph-in-Bubble-Shooter` (MIT, Oscar Liang), `naty-engine` (MIT, NativeGame), `baloo.ttf` (OFL 1.1), `supplycenter.ttf` (100% Free commercial) |
| **SDK** | `minSdk 24`, `compileSdk 36`, `targetSdk 36` |

### Fixes Applied (`dev_audit` → `dev`)

| # | Severity | File | Change |
|---|---|---|---|
| 1 | `P3` | `GameEffects.kt:673` | Removed stale `(e.g. board_state 4308x408)` comment |
| 2 | `P3` | `MainActivity.kt` | Commented out 4 `Log.d("PlayGamesCloudSave", ...)` lines (L167, L387, L404, L410); `Log.w` preserved |

---

## What Was Found & Fixed on `dev_audit`

### Pass 1 (`c752d0f`)

| # | Severity | Area | Finding (Root Cause) | Fix Applied |
|---|---|---|---|---|
| 1 | `P2` | Data Integrity (`UserProfileRepository.kt`) | `update()` drained `pendingLevelResults` *before* writing the pre-retry `signed` snapshot, silently overwriting retried win rewards/unlocks on disk; retry completion also overwrote `_profileFlow` unconditionally. | Split `drainPendingRetriesOnExecutor(includeLevelResults)` so `update()` writes first and drains level results afterward, and guarded `_profileFlow` publication with identity check + delta merge fallback. |
| 2 | `P1/P2` | Low-RAM / High-DPI (`MapScreen.kt`) | Opaque `map_fullscreen_day.webp` / `map_fullscreen_night.webp` (`941×1672`) were loaded with raw `painterResource(...)`, allowing density upscaling on `xxhdpi`/`xxxhdpi` devices. | Switched to `SampledImage(..., useRgb565 = true)` (`inScaled = false`, `RGB_565`). |
| 3 | `P2` | Bitmap RAM (`GameScreen.kt`) | 4 `BitmapFactory.decodeResource` calls for `monkey_sit` / `home_monkey_catch` set `inSampleSize = 4` without `inScaled = false`. | Added `inScaled = false` to all 4 `BitmapFactory.Options` blocks. |
| 4 | `P2/P3` | Accessibility (`ShopNativeAd.kt`) | Native ad CTA button `minHeight` was `dp(38)` (< `48dp` minimum recommended touch target). | Raised `minHeight` to `dp(48)`. |
| 5 | Test | Stress & Invariants (`ProductionReadinessStressTest.kt`) | No randomized motion stress test or unified policy invariant suite. | Added 10,000-frame `BubbleMotionState` randomized stress test plus invariants for `PerformancePolicy`, `AdRetryPolicy`, `CloudSyncBackoff`, `CloudSavePolicy`, and `LevelResultPolicy` overflow saturation. |

### Pass 2 (`729f832`)

| # | Severity | Area | Finding (Root Cause) | Fix Applied |
|---|---|---|---|---|
| 6 | `P2` | High-DPI RAM & GPU Cache (`res/drawable-nodpi/`) | `34` `>= 1 MP` WebP assets sat in `res/drawable/` (treated as `mdpi` 160 dpi), allowing Android to upscale them `3×–4×` on `xxhdpi`/`xxxhdpi` phones. | Moved all `34` assets via `git mv` into `app/src/main/res/drawable-nodpi/` (zero resource-ID changes or collisions). |
| 7 | `P2` | Audio Focus UX (`MainActivity.kt`, `MonkeyPopNavHost.kt`) | `requestGameAudioFocus()` always requested `AUDIOFOCUS_GAIN`, pausing Spotify/podcasts even when both game music and sound were muted. | Added `MainActivity.refreshAudioFocus()` (abandons focus when muted; requests focus only when resumed and audio is enabled) wired into startup, `onResume()`, cloud restore, debug reset, and all Music/Sound toggles. |
| 8 | `P2` | Level Difficulty (`app/levels/levels_0151_0200.json`) | `L182` (`collect`, 5 colors, 82 cells) dropped from `26` moves on the deliberate 3-color `L180` breather down to `16` moves. | Eased `L182` move budget from `16` → `18` (`"prpbygpybrbpgrybry"`). |

---

## Verification Summary (`v1.0.0.15` Audit)

- **Debug Unit Tests (`:app:testDebugUnitTest`):** `58` suites, **`234` passed**, `0` skipped, `0` failed, `0` errors
- **Release Unit Tests (`:app:testReleaseUnitTest`, pass 1):** `58` suites, **`234` passed**, `0` skipped, `0` failed, `0` errors
- **Release APK (`:app:assembleRelease`, pass 2):** `BUILD SUCCESSFUL` (`3m 37s`), **`24.34 MB`**, R8 + `lintVitalRelease` clean, `assets/levels.mpidx` = **`142,506 bytes`** (`700` levels), `data.xml` **not packaged**
- **16 KB Alignment (`zipalign -c -P 16 -v 4`, pass 1):** All `12` `.so` libraries `(OK)`
- **Level Quality Monitor (`700` JSON levels):** `0` hard errors, `0` exact duplicates, `0` tight-move warnings (`27` silhouette-dup groups and `6` intentional breather/feature-intro spikes logged in `PRODUCTION_READINESS_AUDIT.md`)

---

## Open Follow-Ups (Not Blockers for `v1.0.0.16` Internal Testing)

- **Real-device QA (required before broad rollout):** `2–3 GB` low-RAM phone, API 36 tablet/foldable (`sw >= 600dp`), notch/gesture navigation, live AdMob/UMP & Play Games sync/conflict flows.
- **Optional `P2`:** Pre-downscale `menu_home_day.webp` (`4012×5483`) / `board_state.webp` (`4308×408`), align AGP with `compileSdk 37`, expand `L301–L500` silhouettes, extend solver beyond basic `POP_BUBBLE`/`COLLECT_ITEM`, reflow dialogs for `> 1.25x` OS font scale.
- **Optional `P3`:** Remove unused `data.xml`, `data copy.xml`, `LegacyDataMigrator.kt`, `GeneratedLevels.kt` (tests-only); enable Room `exportSchema`; offload `SmartNotificationScheduler.syncAndSchedule` from main thread in `onStop()`; align `GameHaptics.kt` KDoc default with `MIGRATION_4_5`.
