# Bubble Shooter: Monkey Pop

An Android jungle bubble shooter developed by **Emandi Raviteja**, with over 2,200 authored levels, banana currency, boosters, daily spins, and Google Play Games cloud saves.

This README describes the checked-in implementation. Historical plans and previous balancing values are not the current rules. Level tables below are extracted from `app/src/main/assets/data.xml`; regenerate them after changing that file.

## Contents

- [Current status](#current-status)
- [Player flow](#player-flow)
- [Gameplay rules](#gameplay-rules)
- [Economy and rewards](#economy-and-rewards)
- [Levels and authoring](#levels-and-authoring)
- [Interface and dialogs](#interface-and-dialogs)
- [Profile, persistence, and cloud saves](#profile-persistence-and-cloud-saves)
- [Advertising](#advertising)
- [Smart local push notifications](#smart-local-push-notifications)
- [Project structure](#project-structure)
- [Build and configuration](#build-and-configuration)
- [Verification and release checklist](#verification-and-release-checklist)
- [Complete level catalog](#complete-level-catalog)

## Current status

| Setting | Current implementation |
|---|---|
| Application ID | `com.ravlal.monkeypop` |
| Version | `1.0.0.12`, version code `12` |
| Android SDK | Minimum 24; target 36; compile 37 |
| Language / UI | Kotlin, Jetpack Compose, custom RavLal game engine |
| Levels | 2,230 authored XML levels; higher levels use deterministic generation |
| Modes | Pop, collect, timed, and multiple special-mechanic combinations |
| Lives | Disabled for current gameplay; legacy fields and timer code retained |
| Advertising | Enabled by default in release builds (`-PmonkeypopReleaseAds=false` to disable); debug uses Google test ad units only |
| Cloud save | Google Play Games Saved Games integration; requires configuration, sign-in, and network |
| Local database | Room + SQLCipher, schema version 10 |
| Orientation | Portrait requested in manifest; actual OS/device behavior can differ |

## Player flow

1. Open the menu. Music and sound follow saved preferences.
2. Press Play. A new player must enter a name before entering the map: letters only, 1–8 characters. The stored placeholder is `Player` until a name is accepted.
3. The map presents ten levels per page, stars, current-level monkey marker, banana balance, settings, profile, shop, and daily wheel.
4. Select an unlocked level → review the level popup → Play → level-start objective → tutorial if applicable and not already seen.
5. Aim, shoot, swap the queued bubbles, and optionally use stocked boosters.
6. On success: finish the bonus animation → record score, stars, first-win bananas, and next unlocked level → show the completion dialog.
7. Next returns to the map. Replay remains available for completed levels.
8. On exhausted moves: follow the continuation flow below. A blocked launcher has a separate loss reason.
9. Restart creates a fresh attempt; quit returns to the map. Neither consumes lives in the current version.

## Gameplay rules

| Area | Rule |
|---|---|
| Normal shot | Aim and release to shoot; matching groups of at least three same-color bubbles pop |
| Wall shot | Bubbles can bounce off side walls |
| Attachment | Shots attach to the staggered board grid; collision, ceiling, and occupied-slot handling live in the bubble/player code |
| Floating groups | Bubbles disconnected from the supported board fall |
| Queue | XML `player` defines the starting shot count and color sequence; runtime queue handling adapts to remaining board colors |
| Swap | Swap current and next bubble when gameplay permits; no move purchase is involved |
| Input | Game-thread input queue and in-flight guards serialize gameplay actions |
| Pop objective | Clear the pop board; the upper-right counter represents remaining targets, not shots |
| Collection objective | Reach the item target; the HUD shows collected/required |
| Moves | Launcher count represents remaining shots; it is separate from target count |
| Last shot | The shot and target resolution must finish before declaring exhausted moves; a simultaneous win takes priority |
| Board blocked | A launcher obstruction can end an attempt even with moves remaining; shown as a separate loss reason |
| Pause | Settings/pause stops active gameplay; returning after backgrounding requires an explicit Resume tap |
| Restart / exit | Existing game instance is stopped and a new attempt starts with fresh transient state |
| Final level | Progress caps at 150; completing it does not create level 151 |

### Extra moves

| Order | Trigger | Offer / outcome |
|---|---|---|
| 1 | Initial moves exhausted, balance ≥50 | Buy **5 moves for 50 bananas**, once per attempt |
| 2 | Skip purchase, insufficient balance, or purchased moves exhausted | Offer **5 rewarded-ad moves**, once per attempt |
| 3 | Ad offer declined, or granted ad moves exhausted | Game Over |
| Ad unavailable | Ad cannot load/show, including current disabled mode | Error/retry/quit flow; no free reward |

At exactly 50 bananas, a purchase leaves zero. At 49, no purchase is available. The balance is checked again at purchase time. Both offer flags reset for a new attempt. Board-blocked loss bypasses the exhausted-moves purchase sequence.

### Score, stars, and bonus animation

- Each `BUBBLE_POP` event adds **10 score points**. Score is not banana currency.
- Stars use a separate progress meter: each pop event adds `floor((10000 / (startingMoves × 40)) × 10)` progress points.
- Thresholds: **1 star = 2800**, **2 stars = 7200**, **3 stars = 10000**.
- Unused queued bubbles enter the win bonus animation; each bonus explosion emits three pop events (30 score points). They do not grant a second banana reward.
- Replays retain the better star count and high score. Total stars and total score aggregate saved level results.
- Collection targets are objective counts; collecting an item does not itself credit the wallet with that many bananas.

## Economy and rewards

The UI presents the wallet as **bananas**; the code and database still call it `coins` / `Item.COIN`. These are the same balance.

### Fresh profile defaults

| Value | Default |
|---|---:|
| Bananas | **50** |
| Unlocked/current level | **1** |
| Rainbow/color boosters | 0 |
| Fire boosters | 0 |
| Bomb boosters | 0 |
| Completed levels, stars, scores | None / 0 |
| Seen tutorials | None |
| Daily wheel | Ready (`wheelLastSpinTime = 0`) |
| Music / sound | On |
| Hints / vibration | Disabled during current testing; controls hidden |
| Legacy stored lives | 5, but not an active gameplay limit |
| Profile name | `Player`, name entry still required |

A fresh installation that restores a cloud profile uses the restored balance and progress, not these defaults.

### First-completion reward

Every newly completed level awards **2 bananas**, including milestone levels. Replays award 0 bananas. A first clear on each multiple of 10 shows a milestone celebration; it does not add coins. The first 100 levels therefore award 200 bananas. Starting balance plus these first-win rewards is 250 before spending, wheel prizes, or ad rewards.

**Replay reward: 0 bananas**, even if the replay improves stars or score. Completion is tracked by a recorded level result, including a zero-star win. Duplicate completion callbacks must not grant repeated currency.

### Shop and boosters

| Item | Price | Granted quantity / effect |
|---|---:|---|
| Color / rainbow bubble | 50 bananas | 1 booster; removes connected same-color groups adjacent to its impact position |
| Fireball | 60 bananas | 1 piercing booster |
| Bomb | 70 bananas | 1 booster; pops nearby bubbles up to two adjacency steps from impact |
| Five extra moves | 50 bananas | 5 moves, offered during an exhausted-moves attempt |
| Watch Ad for bananas | No banana cost | 50 bananas after earned reward callback; currently unavailable |

Purchases deduct currency and add stock through the repository. Zero stock must not activate a booster. Applicable first-time booster tutorials grant one tutorial booster once per level tutorial; seen-tutorial state prevents repeated claims.

### Daily wheel

| Wheel segment | Prize |
|---|---|
| 0–71° | 1 fireball |
| 72–143° | 1 bomb |
| 144–215° | 50 bananas |
| 216–287° | 1 color bubble |
| 288–359° | 150 bananas |

The normal spin is ready initially and after the 24-hour cooldown (the implementation checks elapsed time strictly greater than 24 hours). A successful spin ad triggers an extra spin; it does not guarantee a specific prize. Ad spins are unavailable while ads are disabled.

## Levels and authoring

Source of truth: [`app/src/main/assets/data.xml`](app/src/main/assets/data.xml). `data copy.xml` is not the file loaded by `MyLevelManager`.

- Each level has `level_type`, `target`, `player`, and `bubble`; `level_tutorial` is optional.
- `player` length determines starting moves.
- Every board row contains **11 characters**. The grid uses alternating horizontal offsets.
- Levels 1–100 have increasing pop targets and distinct occupied-cell silhouettes checked by `LevelProgressionTest`. Pattern families may recur; distinct geometry does not prove identical player difficulty or guaranteed solvability.
- Difficulty also depends on color distribution, access routes, supported groups, queue order, and shot budget. More targets alone is not a measured difficulty rating.
- Collection targets are validated separately; they are not required to increase under the first-100 pop progression rule.
- Tall boards are handled by runtime board shifting. Do not assume every XML row fits onscreen simultaneously.

| Symbol | Meaning |
|---|---|
| `0` | Empty cell |
| `r`, `y`, `b`, `g`, `p`, `k` | Red, yellow, blue, green, purple, pink |
| `x` | Small collection item, worth 1 objective unit |
| `X` | Large collection item, worth 5 objective units |
| `+` | Required frame cells around a large item |

The parser also recognizes legacy obstacle/locked symbols. Pop levels are explicitly restricted to empty cells and six normal colors. Large collection items require a valid six-cell frame; orphan or overlapping frames are rejected.

Tutorial identifiers supported by the level model cover shooting, bouncing, switching, collection, boosters, locked bubbles, and obstacles. See `LevelTutorial.kt` and `MyLevel.kt` when authoring identifiers.

### Current ten-level overview

Ranges are measured from the current XML, not historical design estimates. For collection levels, target units differ from the number of occupied board cells.

| Levels | Mode | Targets | Starting shots | Rows | Normal colors used |
|---|---|---:|---:|---:|---:|
| 1–10 | Pop | 32–50 | 12–15 | 5–7 | 3 |
| 11–20 | Pop | 52–70 | 15–18 | 8–10 | 4 |
| 21–30 | Pop | 72–90 | 17–19 | 10–13 | 4–5 |
| 31–40 | Pop | 92–110 | 19–22 | 13–16 | 5–6 |
| 41–50 | Pop | 112–130 | 21–26 | 16–18 | 4–6 |
| 51–60 | Pop | 132–150 | 26–30 | 19–21 | 4–6 |
| 61–70 | Pop | 152–170 | 30–33 | 21–24 | 6 |
| 71–80 | Pop | 172–190 | 33–34 | 24–27 | 6 |
| 81–90 | Pop | 192–210 | 33–35 | 27–29 | 6 |
| 91–100 | Pop | 212–230 | 35–40 | 30–32 | 6 |
| 101–110 | Collect | 7–8 | 11–15 | 9–10 | 3–4 |
| 111–120 | Collect | 8–10 | 10–16 | 9–12 | 3–4 |
| 121–130 | Collect | 9–12 | 9–17 | 11–12 | 4 |
| 131–140 | Collect | 10–15 | 8–17 | 12–14 | 3–4 |
| 141–150 | Collect | 14–16 | 12–22 | 13–15 | 4 |

## Interface and dialogs

| Screen / dialog | Purpose |
|---|---|
| Menu | Enter game, settings, version/developer label, exit |
| Profile-name popup | Required first entry, 1–8 letters |
| Map | Ten levels per page, range navigation, level states, current-level monkey animation |
| Level selection | Selected level details and Play |
| Start / tutorial | Level number, objective, optional instructional image |
| Gameplay HUD | Score/stars, objective counter, shooter/next bubble, moves, boosters, pause |
| Pause | Resume, restart, home/quit flow, music and sound icons |
| Completion | Level number, score, earned stars, actual first-win banana reward, Next |
| Loss | Exhausted-moves or board-blocked result, retry/home actions |
| Buy moves | Five moves for 50 bananas |
| Ad continuation / ad error | Rewarded continuation and retry/quit handling |
| Shop / purchase / prize | Products, purchase confirmation, obtained item feedback |
| Daily bonus | Wheel, spin result, optional rewarded extra spin |
| Profile | Player identity/progress and debug-only reset |
| Settings / exit | Music and sound controls; exit confirmation |

Shared jungle components provide boards, buttons, and close controls. Green denotes primary play/resume/next/spin actions; blue is used for home/watch-ad actions; red for destructive/quit actions. Home/retry use icon controls where implemented. Responsive sizing is centralized in `ResponsiveMetrics.kt`.

### Day and night

Device-local time controls menu, map, and gameplay backgrounds:

| Theme | Time |
|---|---|
| Day | 06:00–17:59 |
| Night | 18:00–05:59 |

Updates occur on resume, time ticks, clock changes, and timezone changes. Background families are `menu_home_*`, `map_fullscreen_*`, and `gameplay_bg_*`.

## Profile, persistence, and cloud saves

### Local storage

`UserProfileRepository` manages one `user_profile` row in `monkeypop_secure.db`. Gameplay reads an in-memory synchronized profile; persistence is queued. The local database is encrypted using SQLCipher, with key material managed through Android Keystore. Integrity metadata is also stored. This is client-side protection, not a server-authoritative economy.

| Data group | Stored values |
|---|---|
| Identity | Player name, name-completed flag, creation/update timestamps, schema version |
| Wallet / inventory | Bananas, color bubbles, fireballs, bombs |
| Progress | Current unlocked level, per-level stars, per-level high scores, aggregate stars/score |
| Tutorials | Seen level tutorial IDs |
| Preferences | Music, sound, accessibility settings |
| Active attempt | Settled-turn board checkpoint, queue state, moves, score, objective, and timer |
| Offline metrics | Aggregate attempt and shot-accuracy counters |
| Timers | Wheel last-spin timestamp; retained lives state/timing |
| Integrity | Local integrity hash |

Level definitions stay in assets, not in each player's profile. Room schema version 9 includes encrypted economy receipts, recovery state, offline attempt metrics, active-game checkpoints, and accessibility preferences. Migrations preserve wallet, inventory, and progress and are covered by encrypted database device tests. Version 1 still uses the existing destructive fallback.

### Cloud behavior

- Snapshot name: `monkeypop_profile_v1`.
- Sync checks run while the activity is STARTED, approximately every 10 seconds plus request time.
- Network, configured Play Games project, and authenticated player are required.
- A fresh local profile can restore an existing cloud profile. The same Google Play Games account must be used on both devices.
- Local changes can upload when the remote save has not diverged from the last known synced version.
- If both devices changed independently, the implementation reports a conflict rather than adding balances or silently choosing the highest level.
- Explicit cloud restore reads and validates the selected remote profile and replaces the local profile after checks.
- Account-switch, unsupported-format, oversized-save, timeout, and conflict paths can prevent syncing.
- Clearing data or uninstalling does not erase an already uploaded cloud snapshot. Reinstalling can restore it, but unsynced local progress is not guaranteed to survive.
- Cloud saves contain profile progress, not a complete mid-shot board simulation. Do not promise resumption of an interrupted shot after process death.

### Reset for testing

The profile dialog exposes reset only in a debuggable build. Confirm the destructive reset before proceeding. A reset requires online authenticated cloud access: write a fresh cloud profile first, then durably replace the unchanged local profile and update sync tracking. It returns to level 1, 50 bananas, zero boosters, no results/tutorial history, and default settings/name state. Subsequent gameplay saves normally.

If reset fails, inspect the reported state; do not assume both copies were replaced. Another device with unsynced changes may produce a conflict instead of automatically adopting the reset.

## Advertising

**All seven placements are currently disabled in both build variants.** Debug is always off. Release stays off by default; enable it only for a publishing build with `-PmonkeypopReleaseAds=true`. The implementation and identifiers remain configured.

The generated `BuildConfig.ADS_ENABLED` flag controls the SDK, fullscreen ads, banners, and native ads. Debug resources use Google test unit IDs; release resources use the supplied production IDs.

The switch prevents explicit SDK initialization, requests, fullscreen display, banner composition, and native composition. Ad offer buttons/dialogs are still present: pressing Watch Ad can enter the unavailable/retry flow. Rewards are not granted merely because ads are disabled.

| Placement | Format | Trigger / location | Reward |
|---|---|---|---|
| Map_Banner | Banner | Map bottom | None |
| Gameplay_Banner | Banner | Gameplay bottom | None |
| Level_10_Interstitial | Interstitial | First rewarded completion of a level divisible by 10, before result display | None |
| Shop_Native | Native advanced | Shop content | None |
| Extra_Moves_Rewarded | Rewarded interstitial | Once-per-attempt continuation offer | 5 moves |
| Bananas_Rewarded | Rewarded interstitial | Shop banana offer | 50 bananas |
| Daily_Spin_Rewarded | Rewarded interstitial | Daily wheel extra spin | 1 spin |

“Every ten levels” means first completion of levels 10, 20, 30, etc.; it is not every ten attempts. Replays with zero completion reward do not trigger that interstitial. An unavailable interstitial continues directly to the result.

Rewards are granted only through the earned-reward callback, not from opening or dismissing an ad. Failed or early-dismissed rewarded ads do not earn rewards.

| Build | Resource file |
|---|---|
| Debug | `app/src/debug/res/values/ad_ids.xml` — Google test units |
| Release/default | `app/src/main/res/values/ad_ids.xml` — production units |

Application ID: `ca-app-pub-4121966223103572~8985491731`.

| Resource | Production ad unit ID |
|---|---|
| `ad_map_banner` | `ca-app-pub-4121966223103572/7074157619` |
| `ad_game_banner` | `ca-app-pub-4121966223103572/6466130445` |
| `ad_level_interstitial` | `ca-app-pub-4121966223103572/7505402454` |
| `ad_shop_native` | `ca-app-pub-4121966223103572/3025578889` |
| `ad_reward_moves` | `ca-app-pub-4121966223103572/2532277375` |
| `ad_reward_bananas` | `ca-app-pub-4121966223103572/1712497217` |
| `ad_reward_spin` | `ca-app-pub-4121966223103572/9508749268` |

Ad IDs are identifiers, not signing secrets. Before re-enabling production ads, validate reward flows, consent/privacy requirements, placement safety, and release configuration. This README does not certify production ad readiness.

## Smart local push notifications

Local reminders use `WorkManager` (`androidx.work:work-runtime-ktx:2.12.0`) with `POST_NOTIFICATIONS` and a lightweight `SharedPreferences` snapshot (`smart_notifications_prefs`, no Room migration). Both `debug` and `release` use the exact same scheduling path.

### Notification messages & timing

| # | Type | When it fires | Title | Body | Condition / priority |
|---:|---|---|---|---|---|
| 1 | Daily Login (Streak) | Next local day at **09:00 AM** after leaving the app (stage 1) | `Keep Your {N}-Day Streak!` | `Claim today's Daily Login reward before it resets.` | `loginAvailableOnClose` or `streakCount > 0` (preferred over Wheel at same time) |
| 2 | Daily Login (No Streak) | Next local day at **09:00 AM** after leaving the app (stage 1) | `Daily Reward Waiting!` | `Open Monkey Pop to claim today's free Daily Login bonus.` | `loginAvailableOnClose` when `streakCount == 0` |
| 3 | Daily Wheel Ready | Next local day at **09:00 AM** after leaving the app (stage 1) | `Free Spin Ready!` | `Your Daily Bonus Wheel is ready — spin for free rewards!` | Used when Daily Login is already claimed and no active streak is prioritized |
| 4 | 48h Comeback Nudge | **48 hours** after `lastOpenedMillis` (stage 2, shifted if in quiet hours) | `Miss Popping Bubbles?` | `The jungle misses you! Hop back into Monkey Pop for a quick level.` | Sent once after stage 1 if the player still hasn't returned; stops afterward until app is reopened |

### Guardrails & controls

| Rule | Behavior |
|---|---|
| First-install prompt | Requests `POST_NOTIFICATIONS` right after saving in `ProfileNameDialog` on Android 13+; auto-enables on API 24–32 with Settings toggle available |
| Settings toggle | **Settings → Reminders** (`btn_bell_on` / `btn_bell_off`); when **OFF**, all pending work is canceled and any active notification is cleared immediately |
| Quiet hours guard | **Never fires `22:00–07:59` local time**; shifts to **`09:00 AM` local** (`>= 22:00` → next morning, `< 08:00` → same morning). Enforced in `NotificationPolicy`, `SmartNotificationScheduler`, and `SmartNotificationWorker` (covers Doze delays) |
| Max per day / anti-spam | Hard-capped at **1 notification per local calendar day** (`lastSentEpochDay`). At most 1 daily reward reminder → 1 48h comeback nudge → silence until the player returns |
| App reopen reset | `onResume()` clears active reminder and resets `sentSinceLastOpen = false`; `onStop()` snapshots Wheel/Login/streak state and reschedules the single unique job (`monkeypop_smart_reminder`) |
| Lives full reminder | Not scheduled (lives limit is currently disabled) |

## Project structure

```text
app/src/main/
  assets/data.xml                 All 150 level definitions
  java/com/ravlal/monkeypop/
    MainActivity.kt               Activity, audio focus, cloud sync, ad initialization
    MonkeyPopApplication.kt       Application startup
    data/local/                  Room entity, DAO, database, legacy import
    data/repository/             Profile operations, wallet, inventory, results
    data/security/               Keystore-backed local protection
    game/                        Engine coordination and events
      level/                     XML loading and validation
      bubble/                    Board, grid, bubble types
      player/                    Shooter, queue, aim, boosters
      input/                     Serialized input handling
      counter/                   Score, targets, moves, combo, stars
      bonus/                     Completion bonus animation
      effect/                    Pop, fall, score, item, win effects
    services/ads/                Ad loading, display, reward callbacks
    services/cloud/              Profile encoding, snapshots, restore/reset
    services/sound/              Sound/music state and playback
    services/timer/              Daily wheel and retained lives timers
    shop/                        Product and prize definitions
    ui/navigation/               Menu → map → game routes and actions
    ui/screens/                  Compose screens
    ui/dialogs/                  Shared jungle dialogs
    ui/components/               Ads, effects, time-of-day helpers
    ui/state/                    Gameplay-to-Compose state
    ui/theme/                    Theme and responsive metrics
  res/                           Drawables, audio, strings, manifest-related XML
app/src/debug/res/values/         Debug ad overrides
app/src/test/                    JVM tests
app/src/androidTest/             Instrumentation tests
```

### Where to edit rules

| Change | Source |
|---|---|
| Fresh balance, inventory, prices, total levels, wheel rewards | `data/local/UserProfileEntity.kt` |
| First-win reward tiers | `ui/state/GameHudState.kt` → `WinDialogData.coinRewardForLevel` |
| Replay reward/progress policy | `data/repository/UserProfileRepository.kt` → `recordLevelResult` |
| Levels, patterns, targets, starting queues | `app/src/main/assets/data.xml` |
| XML constraints | `game/level/MyLevelManager.kt` |
| Win/loss/continuation ordering | `game/GameController.kt` |
| Score/star calculation | `game/counter/ScoreCounter.kt`, `ProgressBarCounter.kt` |
| Cloud conflict/restore/reset | `services/cloud/PlayGamesCloudSave.kt` |
| Ads on/off | `services/ads/AdManager.kt` |
| Day/night cutoffs | `ui/components/TimeOfDay.kt` |
| Dialog styling / responsive sizing | `ui/dialogs/JungleDialogComponents.kt`, `ui/theme/ResponsiveMetrics.kt` |

## Build and configuration

### Prerequisites

- Android Studio and an Android SDK installation supporting this project's compile SDK.
- JDK 17 and the checked-in Gradle wrapper.
- A sibling checkout of RavLal-GameEngine. `settings.gradle` currently includes the local module at `../RavLal-GameEngine/ravlal-gameEngine`; a checkout of this repository alone is insufficient.
- Dependency access to Google Maven, Maven Central, and JitPack.
- Appropriate Firebase configuration for the Google Services / Crashlytics plugins.
- For cloud tests: a real Play Games project, Saved Games enabled, Android OAuth credentials matching the package and signing certificate, and authorized test accounts.

Supply the numeric Play Games project ID using the Gradle property `playGamesProjectId` (or `-PplayGamesProjectId=YOUR_NUMERIC_ID`). The Cloud project name and OAuth client ID are different identifiers.

```sh
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
./gradlew :app:compileReleaseKotlin
./gradlew :app:bundleRelease
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`.
Release bundle output directory: `app/build/outputs/bundle/release/`.

Release compilation is not the same as signed publishing. Configure signing separately; the current release block has minification disabled. Keep signing keys, passwords, service-account credentials, and local machine paths out of a public GitHub commit. Review the staged file list before pushing; this documentation does not publish the repository or add a license.

## Verification and release checklist

Existing targeted JVM test classes:

| Test | Focus |
|---|---|
| `LevelProgressionTest` | First 100 pop targets, row geometry, valid queues, unique silhouettes, ceiling connectivity |
| `BubbleQueueTest` | Shooter queue behavior |
| `AdConfigurationTest` | Ad resource configuration |
| `TimeOfDayTest` | Day/night boundaries |
| `ResponsiveMetricsTest` | Responsive size calculations |

Automated checks do not establish that every level is solvable or that all device edge cases are fixed. Before a testing release:

- Play last-shot wins, last-shot boosters, zero-stock boosters, rapid taps, and repeated swaps.
- Check wall/ceiling collision, tight attachment slots, falling groups, tall-board shifting, and blocked-launcher loss.
- Verify exact 50/49 banana purchase boundaries, each continuation only once, replay rewards zero, and no duplicate result credit.
- Pause during shots/effects; background, lock, receive a call, return, and explicitly resume.
- Restart/quit during animations; confirm no stale shot, result, sound, or dialog reaches the next attempt.
- Test small phones, system insets, cutouts, map page boundaries, and the final level.
- Verify fresh-profile naming/defaults, completed-level replay, wheel cooldown, and first-time tutorial rewards.
- Test two-device cloud restore, offline progress, conflicting edits, account changes, reset, and reinstall only after confirming a successful sync.
- Keep ads off for current testing. When re-enabled, use debug test IDs and exercise load failure, early close, earned rewards, and no duplicate callbacks.

## Complete level catalog

Targets, shots, rows, colors, and pattern labels below are read from the bundled XML. Pattern names come from XML comments and are design labels, not difficulty scores. Banana rewards apply only to first completion.

| Level | Pattern label | Mode | Target | Shots | Rows | Colors | First-win bananas | Tutorial |
|---:|---|---|---:|---:|---:|---:|---:|---|
| 1 | Zigzag Trail 1 | pop | 32 | 12 | 5 | 3 | 2 | shoot |
| 2 | Stepping Stones 2 | pop | 34 | 12 | 5 | 3 | 2 | bounce |
| 3 | Twin Peaks 3 | pop | 36 | 12 | 5 | 3 | 2 | switch |
| 4 | Jungle Waves 4 | pop | 38 | 12 | 6 | 3 | 2 | — |
| 5 | Broken Gates 5 | pop | 40 | 12 | 6 | 3 | 2 | — |
| 6 | Arrow Trail 6 | pop | 42 | 12 | 6 | 3 | 2 | — |
| 7 | Sawtooth 7 | pop | 44 | 14 | 7 | 3 | 2 | color_bubble |
| 8 | Canopy Arch 8 | pop | 46 | 14 | 7 | 3 | 2 | — |
| 9 | S Curve 9 | pop | 48 | 14 | 7 | 3 | 2 | — |
| 10 | Diamond Path 10 | pop | 50 | 15 | 7 | 3 | 2 | fire_bubble |
| 11 | Zigzag Trail 11 | pop | 52 | 15 | 8 | 4 | 2 | — |
| 12 | Stepping Stones 12 | pop | 54 | 15 | 8 | 4 | 2 | bomb_bubble |
| 13 | Twin Peaks 13 | pop | 56 | 16 | 8 | 4 | 2 | — |
| 14 | Jungle Waves 14 | pop | 58 | 17 | 8 | 4 | 2 | — |
| 15 | Broken Gates 15 | pop | 60 | 18 | 9 | 4 | 2 | — |
| 16 | Arrow Trail 16 | pop | 62 | 18 | 9 | 4 | 3 | — |
| 17 | Sawtooth 17 | pop | 64 | 18 | 9 | 4 | 3 | — |
| 18 | Canopy Arch 18 | pop | 66 | 18 | 10 | 4 | 3 | — |
| 19 | S Curve 19 | pop | 68 | 18 | 10 | 4 | 3 | — |
| 20 | Diamond Path 20 | pop | 70 | 18 | 10 | 4 | 3 | — |
| 21 | Zigzag Trail 21 | pop | 72 | 17 | 10 | 4 | 3 | — |
| 22 | Stepping Stones 22 | pop | 74 | 17 | 11 | 4 | 3 | — |
| 23 | Twin Peaks 23 | pop | 76 | 17 | 11 | 4 | 3 | — |
| 24 | Jungle Waves 24 | pop | 78 | 17 | 11 | 4 | 3 | — |
| 25 | Broken Gates 25 | pop | 80 | 18 | 12 | 4 | 3 | — |
| 26 | Arrow Trail 26 | pop | 82 | 19 | 12 | 4 | 3 | — |
| 27 | Sawtooth 27 | pop | 84 | 19 | 12 | 4 | 3 | — |
| 28 | Canopy Arch 28 | pop | 86 | 19 | 12 | 4 | 3 | — |
| 29 | S Curve 29 | pop | 88 | 19 | 13 | 4 | 3 | — |
| 30 | Diamond Path 30 | pop | 90 | 19 | 13 | 5 | 3 | — |
| 31 | Zigzag Trail 31 | pop | 92 | 19 | 13 | 5 | 4 | — |
| 32 | Stepping Stones 32 | pop | 94 | 20 | 13 | 5 | 4 | — |
| 33 | Twin Peaks 33 | pop | 96 | 20 | 14 | 5 | 4 | — |
| 34 | Jungle Waves 34 | pop | 98 | 20 | 14 | 5 | 4 | — |
| 35 | Broken Gates 35 | pop | 100 | 20 | 14 | 5 | 4 | — |
| 36 | Arrow Trail 36 | pop | 102 | 20 | 15 | 5 | 4 | — |
| 37 | Sawtooth 37 | pop | 104 | 20 | 15 | 5 | 4 | — |
| 38 | Canopy Arch 38 | pop | 106 | 20 | 15 | 5 | 4 | — |
| 39 | S Curve 39 | pop | 108 | 21 | 15 | 5 | 4 | — |
| 40 | Diamond Path 40 | pop | 110 | 22 | 16 | 6 | 4 | — |
| 41 | Zigzag Trail 41 | pop | 112 | 21 | 16 | 6 | 4 | — |
| 42 | Stepping Stones 42 | pop | 114 | 22 | 16 | 6 | 4 | — |
| 43 | Twin Peaks 43 | pop | 116 | 24 | 16 | 6 | 4 | — |
| 44 | Jungle Waves 44 | pop | 118 | 24 | 17 | 6 | 4 | — |
| 45 | Broken Gates 45 | pop | 120 | 24 | 17 | 6 | 4 | — |
| 46 | Arrow Trail 46 | pop | 122 | 24 | 17 | 6 | 5 | — |
| 47 | Sawtooth 47 | pop | 124 | 25 | 18 | 6 | 5 | — |
| 48 | Canopy Arch 48 | pop | 126 | 26 | 18 | 6 | 5 | — |
| 49 | S Curve 49 | pop | 128 | 26 | 18 | 6 | 5 | — |
| 50 | Diamond Path 50 | pop | 130 | 26 | 18 | 4 | 5 | — |
| 51 | Zigzag Trail 51 | pop | 132 | 26 | 19 | 4 | 5 | — |
| 52 | Stepping Stones 52 | pop | 134 | 26 | 19 | 4 | 5 | — |
| 53 | Twin Peaks 53 | pop | 136 | 26 | 19 | 4 | 5 | — |
| 54 | Jungle Waves 54 | pop | 138 | 26 | 20 | 4 | 5 | — |
| 55 | Broken Gates 55 | pop | 140 | 26 | 20 | 4 | 5 | — |
| 56 | Arrow Trail 56 | pop | 142 | 26 | 20 | 4 | 5 | — |
| 57 | Sawtooth 57 | pop | 144 | 26 | 20 | 4 | 5 | — |
| 58 | Canopy Arch 58 | pop | 146 | 26 | 21 | 4 | 5 | — |
| 59 | S Curve 59 | pop | 148 | 26 | 21 | 4 | 5 | — |
| 60 | Diamond Path 60 | pop | 150 | 30 | 21 | 6 | 5 | — |
| 61 | Zigzag Trail 61 | pop | 152 | 30 | 21 | 6 | 5 | — |
| 62 | Stepping Stones 62 | pop | 154 | 31 | 22 | 6 | 5 | — |
| 63 | Twin Peaks 63 | pop | 156 | 31 | 22 | 6 | 5 | — |
| 64 | Jungle Waves 64 | pop | 158 | 31 | 22 | 6 | 5 | — |
| 65 | Broken Gates 65 | pop | 160 | 31 | 23 | 6 | 5 | — |
| 66 | Arrow Trail 66 | pop | 162 | 32 | 23 | 6 | 5 | — |
| 67 | Sawtooth 67 | pop | 164 | 32 | 23 | 6 | 5 | — |
| 68 | Canopy Arch 68 | pop | 166 | 33 | 23 | 6 | 5 | — |
| 69 | S Curve 69 | pop | 168 | 33 | 24 | 6 | 5 | — |
| 70 | Diamond Path 70 | pop | 170 | 33 | 24 | 6 | 5 | — |
| 71 | Zigzag Trail 71 | pop | 172 | 33 | 24 | 6 | 5 | — |
| 72 | Stepping Stones 72 | pop | 174 | 33 | 24 | 6 | 5 | — |
| 73 | Twin Peaks 73 | pop | 176 | 33 | 25 | 6 | 5 | — |
| 74 | Jungle Waves 74 | pop | 178 | 33 | 25 | 6 | 5 | — |
| 75 | Broken Gates 75 | pop | 180 | 33 | 25 | 6 | 5 | — |
| 76 | Arrow Trail 76 | pop | 182 | 33 | 26 | 6 | 5 | — |
| 77 | Sawtooth 77 | pop | 184 | 33 | 26 | 6 | 5 | — |
| 78 | Canopy Arch 78 | pop | 186 | 33 | 26 | 6 | 5 | — |
| 79 | S Curve 79 | pop | 188 | 33 | 26 | 6 | 5 | — |
| 80 | Diamond Path 80 | pop | 190 | 34 | 27 | 6 | 5 | — |
| 81 | Zigzag Trail 81 | pop | 192 | 33 | 27 | 6 | 5 | — |
| 82 | Stepping Stones 82 | pop | 194 | 34 | 27 | 6 | 5 | — |
| 83 | Twin Peaks 83 | pop | 196 | 34 | 28 | 6 | 5 | — |
| 84 | Jungle Waves 84 | pop | 198 | 35 | 28 | 6 | 5 | — |
| 85 | Broken Gates 85 | pop | 200 | 35 | 28 | 6 | 5 | — |
| 86 | Arrow Trail 86 | pop | 202 | 35 | 28 | 6 | 5 | — |
| 87 | Sawtooth 87 | pop | 204 | 35 | 29 | 6 | 5 | — |
| 88 | Canopy Arch 88 | pop | 206 | 35 | 29 | 6 | 5 | — |
| 89 | S Curve 89 | pop | 208 | 35 | 29 | 6 | 5 | — |
| 90 | Diamond Path 90 | pop | 210 | 35 | 29 | 6 | 5 | — |
| 91 | Zigzag Trail 91 | pop | 212 | 35 | 30 | 6 | 5 | — |
| 92 | Stepping Stones 92 | pop | 214 | 37 | 30 | 6 | 5 | — |
| 93 | Twin Peaks 93 | pop | 216 | 37 | 30 | 6 | 5 | — |
| 94 | Jungle Waves 94 | pop | 218 | 37 | 31 | 6 | 5 | — |
| 95 | Broken Gates 95 | pop | 220 | 38 | 31 | 6 | 5 | — |
| 96 | Arrow Trail 96 | pop | 222 | 38 | 31 | 6 | 5 | — |
| 97 | Sawtooth 97 | pop | 224 | 38 | 31 | 6 | 5 | — |
| 98 | Canopy Arch 98 | pop | 226 | 39 | 32 | 6 | 5 | — |
| 99 | S Curve 99 | pop | 228 | 39 | 32 | 6 | 5 | — |
| 100 | Diamond Path 100 | pop | 230 | 40 | 32 | 6 | 5 | — |
| 101 | Orchid Gate | collect | 7 | 11 | 9 | 3 | 5 | collect_items |
| 102 | Twin Falls | collect | 8 | 15 | 9 | 3 | 5 | — |
| 103 | Jewel Kite | collect | 7 | 15 | 10 | 3 | 5 | — |
| 104 | Crab Cove | collect | 8 | 15 | 9 | 3 | 5 | — |
| 105 | Hanging Bells | collect | 8 | 15 | 9 | 4 | 5 | — |
| 106 | Lotus Pool | collect | 7 | 15 | 10 | 4 | 5 | — |
| 107 | Jaguar Paw | collect | 7 | 15 | 9 | 4 | 5 | — |
| 108 | Crescent Bend | collect | 8 | 15 | 10 | 4 | 5 | — |
| 109 | Sunbird | collect | 8 | 15 | 10 | 4 | 5 | — |
| 110 | Crown Bridge | collect | 8 | 15 | 10 | 4 | 5 | — |
| 111 | Vine Steps | collect | 10 | 14 | 11 | 4 | 5 | — |
| 112 | Emerald Arch | collect | 10 | 16 | 11 | 4 | 5 | — |
| 113 | Honeycomb | collect | 8 | 10 | 9 | 3 | 5 | — |
| 114 | Firefly Wings | collect | 10 | 14 | 11 | 4 | 5 | — |
| 115 | Fern Spiral | collect | 10 | 15 | 11 | 4 | 5 | — |
| 116 | Canyon Fork | collect | 9 | 14 | 12 | 4 | 5 | — |
| 117 | Ruby Lantern | collect | 10 | 14 | 11 | 4 | 5 | — |
| 118 | River Delta | collect | 9 | 14 | 11 | 4 | 5 | — |
| 119 | Parrot Crest | collect | 10 | 16 | 12 | 4 | 5 | — |
| 120 | Sun Temple | collect | 9 | 14 | 11 | 4 | 5 | — |
| 121 | Crystal Mask | collect | 12 | 15 | 11 | 4 | 5 | — |
| 122 | Jungle Drum | collect | 11 | 15 | 12 | 4 | 5 | — |
| 123 | Serpent Trail | collect | 10 | 13 | 11 | 4 | 5 | — |
| 124 | Wildflower | collect | 9 | 9 | 12 | 4 | 5 | — |
| 125 | Double Helix | collect | 11 | 13 | 12 | 4 | 5 | — |
| 126 | Cloud Palace | collect | 12 | 15 | 11 | 4 | 5 | — |
| 127 | Arrowhead | collect | 11 | 16 | 11 | 4 | 5 | — |
| 128 | Palm Grove | collect | 11 | 17 | 12 | 4 | 5 | — |
| 129 | Hidden Lagoon | collect | 12 | 13 | 11 | 4 | 5 | — |
| 130 | Tiger Stripes | collect | 12 | 17 | 11 | 4 | 5 | — |
| 131 | Bamboo Towers | collect | 15 | 17 | 13 | 4 | 5 | — |
| 132 | Rainbow Reef | collect | 14 | 14 | 14 | 4 | 5 | — |
| 133 | Moth Wings | collect | 14 | 13 | 13 | 4 | 5 | — |
| 134 | Rope Ladder | collect | 13 | 16 | 13 | 4 | 5 | — |
| 135 | Midnight Owl | collect | 14 | 17 | 14 | 4 | 5 | — |
| 136 | Water Lily | collect | 12 | 12 | 13 | 4 | 5 | — |
| 137 | Ruby Rapids | collect | 10 | 8 | 12 | 3 | 5 | — |
| 138 | Sapphire Maze | collect | 13 | 16 | 14 | 4 | 5 | — |
| 139 | Golden Idol | collect | 15 | 15 | 14 | 4 | 5 | — |
| 140 | Twin Temples | collect | 14 | 16 | 13 | 4 | 5 | — |
| 141 | Storm Peak | collect | 14 | 17 | 14 | 4 | 5 | — |
| 142 | Canopy Labyrinth | collect | 15 | 15 | 13 | 4 | 5 | — |
| 143 | Viper Pass | collect | 14 | 16 | 13 | 4 | 5 | — |
| 144 | Crystal Cavern | collect | 15 | 14 | 14 | 4 | 5 | — |
| 145 | Thunder Wings | collect | 15 | 19 | 13 | 4 | 5 | — |
| 146 | Sunken City | collect | 15 | 22 | 13 | 4 | 5 | — |
| 147 | Moonstone Crown | collect | 15 | 15 | 14 | 4 | 5 | — |
| 148 | Guardian Gates | collect | 14 | 16 | 14 | 4 | 5 | — |
| 149 | Royal Orchard | collect | 16 | 17 | 13 | 4 | 5 | — |
| 150 | Monkey Kingdom | collect | 14 | 12 | 15 | 4 | 5 | — |

## v1.0.0.8 changelog

- Expanded the authored level catalog through level 2,230, including Key Collection, Double Shooter, Balance, Moving Launcher, and combined challenge types.
- Levels 151–2,230 cover the added and expanded challenge sets listed below.
- Added debug-only access to every map level with a level-number jump. Release progression remains locked normally.
- Added level generation and progress storage updates, plus gameplay and layout fixes.

### Level catalog update

| Levels | Count | Level types |
|---|---:|---|
| 151–300 | 150 | Alternating Pop and Collect |
| 301–400 | 100 | Drop Rescue |
| 401–500 | 100 | Locked |
| 501–600 | 100 | Obstacle |
| 601–750 | 150 | Mixed |
| 751–850 | 100 | Timed |
| 851–1,000 | 150 | Mixed Pop, Collect, Rescue, Locked, Obstacle and Timed |
| 1,001–1,200 | 200 | Mixed classic types with Shifting Hex, Blackout Shots and Magnet Zones |
| 1,201–1,425 | 225 | Shifting Hex, Blackout Shots and Magnet Zones |
| 1,426–1,725 | 300 | Shifting Hex, Blackout Shots and Magnet Zones |
| 1,726–1,735 | 10 | Gravity Flip |
| 1,736–1,745 | 10 | Color Chain |
| 1,746–1,755 | 10 | Portal Pair |
| 1,756–1,785 | 30 | Moving Gate |
| 1,786–1,790 | 5 | Bubble Shield |
| 1,791–1,795 | 5 | Echo Shot |
| 1,796–1,845 | 50 | Decoy Bubbles |
| 1,846–1,945 | 100 | Decoy Bubbles + Moving Gate + Timer |
| 1,946–2,000 | 55 | Magnet Zones, Collect + Moving Gate + Timer |
| 2,001–2,020 | 20 | Key Collection |
| 2,021–2,080 | 60 | Double Shooter |
| 2,081–2,110 | 30 | Balance the Scales |
| 2,111–2,140 | 30 | Moving Launcher |
| 2,141–2,160 | 20 | Moving Launcher + Balance |
| 2,161–2,200 | 40 | Double Shooter + Balance |
| 2,201–2,230 | 30 | Moving Launcher + Double Shooter + Balance |

## v1.0.0.9 changelog

- Added encrypted settled-turn game checkpoints and resume after an app restart, including board state, special bubbles, queue strategy, moves, score, objectives, timer, and recovery-offer limits.
- Hardened coin, booster, level-reward, and recovery transactions against duplicate grants, negative balances, interrupted writes, and replayed results.
- Added local offline attempt and shot-accuracy metrics; no remote analytics collection.
- Added persistent reduced-motion and color-label support. Their Settings controls are currently hidden for testing; hints and vibration are disabled.
- Added a deterministic five-mission-per-day generator. Debug builds log the generated mission preview to Logcat under `DailyMissionPreview`; this is a generator preview, not a completed daily-challenge UI or reward flow.
- Ads remain disabled by default in both build variants.
- Verification: 99 unit tests passed; 10 connected tests passed on both the emulator and Samsung S23; debug APK build passed. The latest Logcat-preview change was build-verified.

## v1.0.0.10 changelog

- Added release-ready advertising configuration: production AdMob units are enabled by default in release builds (override with `-PmonkeypopReleaseAds=false`), while debug builds are isolated to Google test ad units via `app/src/debug/res/values/ad_ids.xml`.
- Added UMP consent handling, Privacy Options access, Privacy Policy link in Settings, and improved rewarded-ad retry handling.
- Wired zero-PII Firebase Analytics across lifecycle, navigation, level funnel, gameplay, boosters, economy, shop, daily login, wheel, ads, Play Games cloud save, settings, migration, and non-fatal errors via `AnalyticsTracker` and `FirebaseAnalyticsEvents`. Collection stays disabled in `AndroidManifest.xml` and is enabled dynamically by `BuildConfig.ANALYTICS_ENABLED` (default `false` in debug, override with `-PmonkeypopDebugAnalytics=true`; default `true` in release, override with `-PmonkeypopReleaseAnalytics=false`), with Google Consent Mode v2 synced from UMP.
- Added a release-like debug test mode with Google test ad units and normal level locks; debug level jump and test reset are hidden in this mode.
- Aligned the Daily Bonus Wheel with Daily Login using local midnight resets (`00:00` DST-safe) and clock-rollback protection: **1 free spin + up to 5 rewarded-ad spins per day**, `X / 5 left today` counter, disabled **Watch Ad** button with live countdown once exhausted, and reward celebration even if the dialog closes mid-commit.
- Upgraded Room + SQLCipher schema to version `10` (`MIGRATION_9_10`: `wheelAdSpinsUsed`, `wheelAdSpinsDay`) with HMAC-SHA256 signing, seamless one-time v9→v10 hash re-signing, and backwards-compatible cloud save encoding (`optInt`/`optLong`).
- Added Play Games sign-in retry pill on the map, reward celebrations for Daily Login (1×, 2×, recovery) and More Coins ads, and hardened `isStorageReady()` guards in `UserProfileRepository`.
- Fixed gameplay banner layout spacing so the shooter stays aligned with the bottom banner container.
- Added signing keystore (`*.jks`, `*.keystore`), `/app/release/`, and `.kotlin/` to `.gitignore`.
- Converted 111 drawable PNG/JPG assets to WebP (`cwebp -q 85 -alpha_q 95 -m 4`), reducing drawable size from `17.38 MB` to `2.37 MB` (`-86.4%`) and `app-release.aab` from `41 MB` to `30 MB` (`-27%`). Launcher icons and `home_play.gif` remain unchanged.
- Preserved the existing local profile and banana balance during upgrade; no wallet reset is part of this release.
- Verification: `131` unit tests passed (`0` failed); R8-minified release AAB built with zero missing rules; deployed and verified cleanly on Samsung S23 (`RZCW217QQZH`).

## v1.0.0.11 changelog

- Fixed repeated Google Play Games sign-in dialog on cold starts by persisting `auto_signin_attempted` in `play_games_cloud_sync` `SharedPreferences` and clearing the retry pill state on `Synced`/`Restored`/`RestoreAvailable`.
- Eliminated the 1-second initial-board flash when resuming mid-level from an active checkpoint by preloading and decoding `GameAttemptCheckpoint` on `Dispatchers.IO` before constructing `MyGame`, restoring synchronously inside `GameController.onStart()` before the first frame (skipped on Restart via `sessionKey == 0`).
- Fixed Map chapter paging staying stuck on levels `1–10` after clearing milestone Level 10 and returning from the interstitial ad by persisting `savedUnlockedPage` alongside `savedPage` and resolving via `LevelMapPaging.resolvePage(...)`.
- Hardened Play Games cloud restore: routed auto and manual sign-in callbacks through shared `handleSyncResult(...)` (handling `Conflict` and `Restored` instead of dropping them), removed the one-shot `conflictReported` lock, added `CloudRestoreGuard.isFresh(...)` and `CloudRestoreGuard.hasSameRestoreState(...)` so onboarding/metadata writes cannot block restore, and added Crashlytics non-fatal logging (`cloud_restore_failed`, `cloud_restore_stale_local`, `cloud_restore_storage_unavailable`).
- Fixed `Cloud Sign-In` retry pill overlapping the `1–10` chapter pager on the Map by moving it to `Alignment.BottomStart` above the Settings button with cutout insets; verified zero overlap across phone, small phone, and landscape previews.
- Added Gradle Play Publisher (`com.github.triplet.play` `3.13.0`, compatible with AGP `8.13.2`) locked to the `internal` track with guarded optional `keystore.properties` release signing, `app/src/main/play/release-notes/en-US/internal.txt` release notes, and `.gitignore` entries for `keystore.properties`, `play-service-account.json`, and `wordslist-*.json`.
- Verification: `135` unit tests passed (`0` failed); R8-minified release AAB built and verified live via Play Store Internal Testing update (`v1.0.0.10` → `v1.0.0.11`) on Samsung S23 (`RZCW217QQZH`) — `#1` cold-start sign-in once, `#2` checkpoint resume with no board flash, `#4` milestone Level 70 → `71–80` + Level 71 auto-open, `#5` Play Games cloud sign-in/sync (after registering Play App Signing V3.0 SHA-1 `35:91:43:...` in Google Cloud & Play Games Services), and `#6` retry pill positioning all **PASS**. (`#3` AdMob UMP `code=3` remains open for 24h CDN propagation / `v1.0.0.12` dedupe.)

## v1.0.0.12 changelog

- **Gameplay & bug fixes:**
  - Scaled bubble board and shooter/ring/collision/aiming geometry by ~10% (`BubbleSystem.DESIGN_WIDTH` `3900f` → `4333f`).
  - Fixed disappearing-ball edge attachment via `BubbleResolution.matchingClusterAttachTarget(...)` (`ShotAttachmentFallbackTest`).
  - Removed the `12dp` green gap above the Map bottom banner ad (`MapScreen.kt`).
- **UI, onboarding & polish:**
  - Standardized button semantics across dialogs: **`GREEN`** primary/confirm (`ENTER` moved from `RED`), **`ORANGE`** safe cancel/dismiss (`Cancel` in Daily Login, `Stay` in Exit, `Not Now` in Cloud Restore), **`BLUE`** Watch Ad everywhere (`2× Claim (Ad)` → `Watch Ad 2×`), **`RED`** destructive/exit only.
  - Redesigned **Settings** into 3 tabs (`Settings` / `Help` / `Leaderboards`), removed Settings button from Home, moved `Cloud Sign-In` retry pill into Profile, and added a `"I agree to the Privacy Policy"` checkbox in `ProfileNameDialog`.
  - Upgraded **Settings Tab 1** to a premium **2×2 card grid** (`Music` / `Sound`, `Haptics` / `Reminders`) with status dots, `ON`/`OFF` micro-badges, full-width glossy golden **`★ Rate MonkeyPop`** button, and `Ad Privacy • Privacy Policy` links.
  - Redesigned Android 12+ splash and full-bleed loading screen (`splash_logo.webp`, `menu_home_day`/`night`, `light_bg`, `logo`, golden spinner).
  - Converted and square-balanced button assets to WebP (`btn_policy`, `btn_setting`, `btn_player`, `btn_wheel`, `btn_daily_login`, `btn_haptic_on/off`, `btn_bell_on/off`).
- **Game feel, growth & monetization:**
  - Added combo/cascade juice (`GREAT!`/`AMAZING!`/`POPTASTIC!` + 3D gold score digits, escalating pop pitch, micro screen-shake, sparkle burst + monkey cheer).
  - Added near-miss `"Almost There!"` save flow with pulsing golden target highlights and explicit `"+5 Moves"` / `"Watch Ad +5"` prompts.
  - Added throttled gameplay **Haptics** (`VIBRATE`, `GameHaptics`, default **OFF**) with `btn_haptic_on/off.webp` toggle in Settings and Pause dialog.
  - Added **Google Play In-App Review API** (`review-ktx:2.0.2`, 3-star milestones starting Level 10, 30d/`+20` lvl cooldown, max 3) + **`★ Rate MonkeyPop`** fallback.
  - Added opt-in **Win Dialog 2× Bonus Video Ad** (`WinBonusAdPolicy`, blue `Watch Ad • +N`, durable single-claim grant).
  - Added **Play Games Highest Level Leaderboard & 20 milestone achievements** (`games-ids.xml`, `PlayGamesStats`).
- **Retention & Play Store ASO:**
  - Added `WorkManager` (`2.12.0`) + `POST_NOTIFICATIONS` + monochrome `ic_stat_monkeypop.xml` for **Daily Login / Streak**, **Daily Wheel Ready**, and **48h Comeback Nudge** with 3-layer quiet hours (`22:00–07:59` → `09:00 AM` local), max 1/day cap, first-install prompt after `ProfileNameDialog`, and Settings **Reminders** toggle (see table above).
  - Added 5 localized Play Store listings (`en-US`, `pt-BR`, `es-419`, `hi-IN`, `id-ID`), `512×512` `icon.png`, `1024×500` `feature-graphic.png`, and 6 framed `1080×1920` ad-free story screenshots under `app/src/main/play/listings/`.
- **Verification:** Unit tests + R8-minified signed `app-release.aab` verified for `release/1.0.0.12`.

## Parked for future releases (Google Play Games Services)

Free Play Games Services additions saved for upcoming releases (after `v1.0.0.12`):

- **Extra Leaderboards** (via `allLeaderboardsIntent`): `Total Stars` and `High Score` (total or best single-level score).
- **Skill-based Achievements** (`665 / 2,000` points remaining): incremental (*Pop 1,000 / 10,000 bubbles*, *Play 7 days in a row*, *Spin Daily Wheel 10 times*) and one-shot (*First 3-Star level*, *10 levels with 3 stars*, *Win without using a booster*).
- **Friends Leaderboards:** verify the built-in `All / Friends` toggle once published.
- **Events:** aggregate Play Console gameplay counters (bubbles popped, boosters used).
- **Play Games Recall API** *(optional)*: cross-device continuity even without manual sign-in.

