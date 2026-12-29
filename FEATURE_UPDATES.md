# MonkeyPop Feature Updates Log

Track new features, UI/UX improvements, asset updates, and tooling changes per version.
Pair with [RELEASE_FINDINGS.md](RELEASE_FINDINGS.md) (which tracks QA findings, bugs, and fixes).
Add each new version at the top.

---

## v1.0.0.12 (`versionCode 12`) — Shipped *(superseded by `v1.0.0.14` / `v1.0.0.15`)*

**Branch:** `dev` (latest shipped: `v1.0.0.14` at `a0dc38a`; `v1.0.0.15` in progress locally)

| # | Area | Status | Update / Feature | Files / Notes |
| --- | --- | --- | --- | --- |
| 1 | Gameplay UI — Board & Shooter Scale | ✅ **Done locally** *(accepted)* | Reduced bubble board and both shooter balls (current + next), ring, collisions, aiming dots, and effects by ~10%. | `BubbleSystem.kt` (`DESIGN_WIDTH` `3900f` → `4333f`). Unit tests: `135 passed`. |
| 2 | Assets — Privacy Button WebP | ✅ **Done locally** | Converted `btn_policy.png` (`1.9 MB`) → `btn_policy.webp` (`166 KB`, `-91%`); removed `.png`. | `app/src/main/res/drawable/btn_policy.webp` |
| 3 | UI Polish — Home & Map Button Consistency | ✅ **Done locally** | Losslessly cropped transparent margins and centered `btn_policy`, `btn_setting`, `btn_player`, `btn_wheel`, and `btn_daily_login` in square canvases (`96–100%` fill) so same-tier buttons match visually. | `app/src/main/res/drawable/btn_*.webp` *(Map keeps two tiers: `70dp` top feature buttons vs `50dp` bottom/back utility buttons.)* |
| 4 | Map / Profile UX — Move `Cloud Sign-In` | ✅ **Done locally** | Moved `Cloud Sign-In` retry button off `MapScreen` into the **Player Profile** dialog (`ORANGE` pill, shown only when `cloudSignInFailed` is true) with a subtle red indicator dot on `btn_player`. | `MapScreen.kt`, `MapDialogs.kt` (`PlayerNameDialogOverlay`) |
| 5 | Settings UX — Remove Home Settings & Add 3 Tabs | ✅ **Done locally** | Removed `btn_setting` from Home (`MenuScreen`). Polished 3-tab segmented pill bar (`Settings` / `Help` / `Leaderboards`) with dynamic title & close button (no Done button). **Settings:** compact labeled Music/Sound *(upgraded to 2×2 grid in #15)* + `Privacy Policy`/`Ad Privacy` links. **Help:** How to Play card, tap-to-copy Play Games User ID, version & credit. **Leaderboards:** glossy **Medals** & **High Scores** buttons wired to official Google Play Games screens. | `MenuScreen.kt`, `SettingDialog.kt` |
| 6 | Onboarding — Privacy Policy Consent Checkbox | ✅ **Done locally** | Added a 1-line `"I agree to the Privacy Policy"` checkbox + clickable link inside `ProfileNameDialog`; `ENTER` stays disabled until both a name and the checkbox are provided. | `ProfileNameDialog.kt` |
| 7 | Launch UX — Splash & Loading Screen Redesign | ✅ **Done locally** | Fixed Android 12+ icon clipping with safe-zone `drawable-nodpi/splash_logo.webp` (`768×768`, icon centered at `432×432`) on warm sunlit cream splash (`#FFF4D6`). Replaced bare green loading box with full-bleed `menu_home_day`/`night`, glowing `light_bg` + `logo`, and golden spinner. | `colors.xml`, `splash_logo.webp`, `splash_background.xml`, `values-v31/themes.xml`, `MainActivity.kt` |
| 8 | Play Games — Highest Level Leaderboard & 20 Achievements | ✅ **Done locally** | Added `res/values/games-ids.xml` (`CgkI9Nj4pPscEAIQAw` leaderboard + all 20 milestone achievements `1..2000`, `1,335/2,000` pts) + generated 20 unique 512×512 PNG medal icons (`app/build/outputs/achievement_icons/`). `PlayGamesStats` submits `completedLevels`, auto-unlocks reached milestones on cloud sync (session-deduped), and opens official Play Games UI. | `games-ids.xml`, `PlayGamesStats.kt`, `PlayGamesCloudSave.kt`, `SettingDialog.kt` |
| 9 | Game Feel — Combo / Cascade Feedback ("Juice") | ✅ **Done locally** *(ready for device test)* | Implemented all 4 items matching app's 3D sprite art: (1) Native 3D WebP floating score & praise popups — reuses existing `bonus_score_*` (`30`) + generated 3D extruded gold digit WebPs (`score_d_0..9`, `score_d_plus`) + sunburst praise WebPs (`text_great`, `text_amazing`, `text_poptastic`); (2) Escalating pop pitch (`1.0x..1.6x`) via dedicated `SoundPool` + staggered cascade pops for falling bubbles; (3) Subtle damped micro screen-shake on `5+` drops, Bomb blasts, and Fireball hits (honors `reducedMotionEnabled`); (4) Golden sparkle starburst + `MonkeyShooter` cheer bounce on `5+` combos/drops/blasts. | `text_great/amazing/poptastic.webp`, `score_d_0..9/plus.webp`, `ComboFeedbackRules.kt`, `ComboJuiceController.kt`, `MySoundManager.kt`, `BubbleSystem.kt`, `BombBubble.kt`, `GameController.kt`, `MyGame.kt`, `BasicBubble.kt`, `ComboFeedbackRulesTest.kt`. |
| 10 | Game Feel — Near-Miss "Almost There!" Save Flow | ✅ **Done locally** *(ready for device test)* | Highlights 1–2 remaining objective bubbles (lowest visible / bananas / keys) with a pulsing golden double-ring behind the save dialog (`HintEffect`, `Bubble`, `BubbleSystem`). Upgrades `ExtraMoveDialogOverlay` to show `"Almost There!"`, a golden `"Only N left!"` pill badge, and clear `"+5 Moves • X coins"` / `"Watch Ad +5"` / `"Watch Ad +5s"` buttons. | `NearMissPolicy.kt`, `HintEffect.kt`, `Bubble.kt`, `BubbleSystem.kt`, `GameHudState.kt`, `GameController.kt`, `JungleDialogComponents.kt`, `GameDialogs.kt`, `GameScreen.kt`, `NearMissPolicyTest.kt`. |
| 11 | Growth — Google Play In-App Review API + Rate Us Fallback | ✅ **Done locally** *(ready for device test)* | Added `com.google.android.play:review-ktx:2.0.2`. `InAppReviewManager` + `ReviewPolicy` silently prompt on happy 3-star wins starting at Level `10` (30-day & `+20` level cooldown, hard-capped at `3` lifetime attempts, never gates or incentivizes). Added golden **`★ Rate MonkeyPop`** fallback pill directly above `Privacy Policy` on the Settings 1st tab (`market://` with HTTPS fallback). | `app/build.gradle`, `ReviewPolicy.kt`, `InAppReviewManager.kt`, `GameController.kt`, `SettingDialog.kt`, `ReviewPolicyTest.kt`. |
| 12 | Monetization — Win Dialog Opt-In Bonus Video Ad | ✅ **Done locally** *(ready for device test)* | Added optional glossy **blue** **`Watch Ad • +2`** rewarded video button (`AdManager.Reward.BANANAS`, matching app-wide `JungleButtonStyle.BLUE`) to `WinDialogOverlay` (shown only when ads are enabled, loaded, and base reward `> 0`; never blocks `Next`/`Home`). Strictly doubles the level reward (`+2` earned + `+2` bonus = **`+4`** total) durably on `economyWorkScope` with single-claim guard, shows **`+2 Bonus Added!`** badge, and logs `coins_earned` (`source=win_bonus_ad`). Also aligned `DailyLoginDialog` (`Watch Ad`, `2× Claim (Ad)`) to **blue** and fixed `JungleWatchAdButton` disabled style (`buttonStyle`). | `WinBonusAdPolicy.kt`, `GameHudState.kt`, `GameDialogs.kt`, `DailyLoginDialog.kt`, `JungleDialogComponents.kt`, `GameScreen.kt`, `GameController.kt`, `MonkeyPopNavHost.kt`, `WinBonusAdPolicyTest.kt`. |
| 13 | Game Feel — Haptics & Settings Toggle | ✅ **Done locally** *(accepted)* | Added `VIBRATE` permission + throttled `GameHaptics` helper (`tick` on shoot/swap, `pop` on cluster/fire, `strong` on 5+ drop/bomb). Default **disabled** (`DEFAULT_HAPTICS_ENABLED = false`, `LocalGameHapticsEnabled = false`). Unlocked `UserProfileRepository.isHapticsEnabled` & `MonkeyPopNavHost` flow. Compressed `btn_haptic_on/off.png` → `.webp` (`1.6M→38K`, `1.7M→26K`, removed PNGs) in `SettingDialog` *(moved into 2×2 grid in #15)* and in-game `PauseDialogOverlay`. | `AndroidManifest.xml`, `btn_haptic_on/off.webp`, `GameHaptics.kt`, `UserProfileRepository.kt`, `GameEffects.kt`, `GameHudState.kt`, `SettingDialog.kt`, `GameDialogs.kt`, `GameScreen.kt`, `MonkeyPopNavHost.kt`, `ComboJuiceController.kt`, `BasicBubble.kt`, `HapticsPolicyTest.kt`. |
| 14 | UI Polish — App-Wide Button Color & Label Consistency | ✅ **Done locally** *(accepted)* | Standardized button semantics across all dialogs: **`GREEN`** = primary/confirm (`ENTER` moved from `RED` → `GREEN` in `ProfileNameDialog`), **`ORANGE`** = safe cancel/dismiss (`Cancel` in `DailyLoginDialog` moved from `CREAM` → `ORANGE`; `Stay` in `ExitDialog` and `Not Now` in `CloudRestoreDialog` moved from `BLUE` → `ORANGE`), **`BLUE`** = Watch Ad everywhere (`2× Claim (Ad)` renamed to `Watch Ad 2×` to match `Watch Ad`, `Watch Ad +5`, `Watch Ad +2`), **`RED`** = destructive/exit only. | `ProfileNameDialog.kt`, `ExitDialog.kt`, `MapDialogs.kt`, `DailyLoginDialog.kt`. |
| 15 | Retention — Smart Local Push Notifications | ✅ **Done locally** *(verified on device)* | Added `WorkManager` (`work-runtime-ktx:2.12.0`) + `POST_NOTIFICATIONS` + monochrome `ic_stat_monkeypop.xml` for **Daily Login / Streak**, **Daily Wheel Ready**, and **48h Comeback Nudge**. Prompts right after `ProfileNameDialog` on first install; **OFF cancels all**. 3-layer quiet-hours guard (**`22:00–07:59` → `09:00 AM` local** in Policy, Scheduler, and Worker), **max 1/day**, anti-spam 2-stage flow. Compressed `btn_bell_on/off.png` → `.webp` (`1.7M→45K`, `1.7M→32K`, removed PNGs) and redesigned Settings Tab 1 into a **premium 2×2 control grid** (`Music` / `Sound`, `Haptics` / `Reminders`) with status dots, `ON`/`OFF` micro-badges, divider, and full-width golden **`★ Rate MonkeyPop`** button. Debug-only test receiver removed after QA so `debug` == `release`. Verified all 4 reminders + fresh install + `7/7` `NotificationPolicyTest` on `RZCW217QQZH`. | `app/build.gradle`, `AndroidManifest.xml`, `ic_stat_monkeypop.xml`, `btn_bell_on/off.webp`, `NotificationPolicy.kt`, `NotificationPreferences.kt`, `SmartNotificationScheduler.kt`, `SmartNotificationWorker.kt`, `MainActivity.kt`, `MenuScreen.kt`, `MapScreen.kt`, `SettingDialog.kt`, `MonkeyPopNavHost.kt`, `NotificationPolicyTest.kt`. |
| 16 | Docs — `README.md` Updated on `dev` | ✅ **Pushed to `dev`** (`9e48087`) | Updated version to `1.0.0.12`, added `v1.0.0.12` changelog summary, and added **Smart local push notifications** timing, exact copy, and guardrail tables. Remaining local files untouched. | `README.md` |
| 17 | Growth — Play Store ASO & Graphics | ✅ **Uploaded** *(text-only live)* | Uploaded **5 localized Play Store text listings** (`en-US`, `pt-BR`, `es-419`, `hi-IN`, `id` — renamed from `id-ID`; `15/15` files verified within `30`/`80`/`4,000` char limits; updated to `600+` levels, `42` achievements, `3` leaderboards, Daily Missions; `edit 09268978195145877938`). Graphics already uploaded in Play Console (untouched). | `app/src/main/play/listings/**`, `MapScreen.kt` |

---

## Planned / Backlog (Current: `v1.0.0.15`)

| # | Category | Status | Feature / Improvement | Notes |
| --- | --- | --- | --- | --- |
| 1 | Retention | ✅ **Shipped (`v1.0.0.14`)** | Daily Missions UI & Rewards | 5 daily goals, `5/5` Bonus Chest, Room `v11` + HMAC + Cloud Save; claimed `Done` UI polish in `v1.0.0.15`. |
| 2 | Retention | **Parked (v2)** | Win-Streak Chest / Starting Boosters | Parked for Play Store **v2** to avoid over-rewarding alongside Daily Login/Wheel/Missions. |
| 3 | Retention | ✅ **Shipped** *(in `v1.0.0.12` #15)* | Smart Local Push Notifications | Daily Login/Streak, Daily Wheel Ready & 48h Comeback Nudge; prompted after `ProfileNameDialog`, `Reminders` (`btn_bell_on/off.webp`) in Settings 2×2 grid, 3-layer quiet hours `22:00–07:59` → `09:00 AM`, max 1/day. Verified on device. |
| 4 | Retention | **Parked (v2)** | Endless / Classic / Arcade Mode | Parked for Play Store **v2** (optional mode beside the `600+` levels map). |
| 5 | Game Feel & Polish | ✅ **Shipped & QA passed** | Combo / Cascade Feedback ("Juice") | Screen shake, floating `+30`/`GREAT!`/`AMAZING!`/`POPTASTIC!` popups, escalating pop pitch + staggered drop pops, sparkle burst + monkey cheer bounce. Verified on Play build. |
| 6 | Game Feel & Polish | ✅ **Shipped & QA passed** | Near-Miss "Almost There!" Save Flow | Pulsing golden highlight on 1–2 remaining targets + `"Almost There!"` badge + explicit `"+5 Moves"` / `"Watch Ad +5"` prompt. Verified on Play build. |
| 7 | Game Feel & Polish | ✅ **Shipped** *(in `v1.0.0.12` #13)* | Haptics & Aim-Assist Polish | Throttled micro-vibration on shoot/swap/pop/drop/blast with `btn_haptic_on/off.webp` toggle (default OFF) in Settings 2×2 grid & Pause dialog. *(Aim-assist ring optional later.)* |
| 8 | Growth & Acquisition | ✅ **Shipped & QA passed** | Google Play In-App Review Prompt | `review-ktx:2.0.2`, 3-star milestone trigger (Lvl 10, 30d/+20lvl cooldown, max 3), plus `★ Rate MonkeyPop` fallback above `Privacy Policy`. Verified on Play build. |
| 9 | Growth & Acquisition | ✅ **Uploaded** *(in `v1.0.0.12` #17)* | Play Store ASO & Graphics | 5 localized text listings (`en-US`, `pt-BR`, `es-419`, `hi-IN`, `id`) uploaded to Play Console (`600+` levels, `42` achievements, `3` LBs, Daily Missions); graphics untouched. |
| 10 | Growth & Acquisition | ✅ **Done locally (`v1.0.0.15`)** | Share / Challenge Link | `ShareChallenge.kt` + vector `JungleShareIcon` button on **Win** (`[Home] [Share] [Next]`) & **Profile** (`[Medals] [Scores] [Share]`); verified on `RZCW217QQZH` + `ShareChallengeTest` (`2/2`). |
| 11 | Growth & Acquisition | **Parked (v2)** | Weekly Events / Star Chest | Parked for Play Store **v2** (overlaps Daily Missions/Login/Wheel). |
| 13 | Monetization & Trust | **Pending** | `app-ads.txt` & AdMob Store Link | Verify once live on Play Store for optimal fill rate & eCPM. |
| 14 | Levels & Architecture | ✅ **Done locally (`v1.0.0.15`)** | **JSON-Only Levels (600 Verified — No `data.xml` Read)** | `app/level-index.gradle` reads only `app/levels/*.json` (`COUNT = 600`, excludes `data.xml`/`data copy.xml`). Stops players at final level after playing the interstitial ad (`"More levels coming soon!"` + `Done`), preserves legacy `601+` cloud saves, and auto-unlocks new levels when more JSON files are added. |
| 15 | Branding / LiveOps | **Parked (v2)** | **Occasional / Seasonal App Icon Switching (No New Release)** | Parked for Play Store **v2** (`<activity-alias>` icons + free Firebase Remote Config). |

---

## v1.0.0.11 (`versionCode 11`) — Released (`master` / tag `v1.0.0.11`)

**Commit:** `3aa874a` (`release/1.0.0.11` == `master`)

| # | Area | Status | Update / Feature | Files / Notes |
| --- | --- | --- | --- | --- |
| 1 | Release Automation — GPP | **Released** | Added Gradle Play Publisher (`com.github.triplet.play` `3.13.0`) locked to `internal` track with guarded optional `keystore.properties` signing and `en-US/internal.txt` release notes. | `build.gradle`, `app/build.gradle`, `.gitignore`, `app/src/main/play/release-notes/en-US/internal.txt` |
| 2 | Docs & Tracking | **Released** | Added `RELEASE_FINDINGS.md` and updated `README.md` with `v1.0.0.11` changelog, GPP setup, and live QA results. | `RELEASE_FINDINGS.md`, `README.md` |

---

## v1.0.0.10 (`versionCode 10`) — Released (`release/1.0.0.10`)

**Commit:** `b5dc548`

| # | Area | Status | Update / Feature | Files / Notes |
| --- | --- | --- | --- | --- |
| 1 | Observability — Firebase Analytics | **Released** | Wired Firebase Analytics tracking alongside Crashlytics. | Commit `d6bef5b` |

---

## v1.0.0.9 (`versionCode 9`) — Released (`release/1.0.0.9`)

**Commit:** `3c603f4`

| # | Area | Status | Update / Feature | Files / Notes |
| --- | --- | --- | --- | --- |
| 1 | Gameplay & Save Improvements | **Released** | Gameplay and save/persistence improvements. | Commit `3c603f4` |

---

## v1.0.0.8 (`versionCode 8`) — Released (`release/1.0.0.8`)

**Commit:** `992b0a7`

| # | Area | Status | Update / Feature | Files / Notes |
| --- | --- | --- | --- | --- |
| 1 | Level Catalog Expansion | **Released** | Documented/expanded levels `151` through `2000`. | Commits `cba07ee`, `992b0a7` |
