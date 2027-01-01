<div align="center">

<img src="app/src/main/play/listings/en-US/graphics/icon/icon.png" alt="Bubble Shooter: Monkey Pop App Icon" width="112" height="112" />

# Bubble Shooter: Monkey Pop

**A vibrant jungle bubble shooter for Android with 700+ authored levels, signature mechanics, daily rewards, and Google Play Games leaderboards & cloud saves.**

Developed by **Emandi Raviteja**

[![Get it on Google Play](https://img.shields.io/badge/Google_Play-Download_Now-414141?style=for-the-badge&logo=google-play&logoColor=white)](https://play.google.com/store/apps/details?id=com.ravlal.monkeypop)
![Version](https://img.shields.io/badge/Version-1.0.0.18_(18)-2E9B12?style=for-the-badge)
![Android](https://img.shields.io/badge/Android-7.0%2B_(API_24--37)-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Levels](https://img.shields.io/badge/Levels-700%2B-F5A623?style=for-the-badge)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack_Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)

<br />

<img src="app/src/main/play/listings/en-US/graphics/feature-graphic/feature-graphic.png" alt="Bubble Shooter: Monkey Pop Feature Graphic" width="100%" />

</div>

---

## Screenshots

| Home | Jungle Map | Gameplay |
| :---: | :---: | :---: |
| <img src="app/src/main/play/listings/en-US/graphics/phone-screenshots/08_home.png" alt="Home Screen" width="220" /> | <img src="app/src/main/play/listings/en-US/graphics/phone-screenshots/02_map.png" alt="Map Screen" width="220" /> | <img src="app/src/main/play/listings/en-US/graphics/phone-screenshots/01_gameplay.png" alt="Gameplay Screen" width="220" /> |

| Daily Login | Daily Bonus Wheel | Leaderboards |
| :---: | :---: | :---: |
| <img src="app/src/main/play/listings/en-US/graphics/phone-screenshots/05b_daily_login.png" alt="Daily Login" width="220" /> | <img src="app/src/main/play/listings/en-US/graphics/phone-screenshots/05_daily_wheel.png" alt="Daily Wheel" width="220" /> | <img src="app/src/main/play/listings/en-US/graphics/phone-screenshots/06_leaderboards.png" alt="Leaderboards" width="220" /> |

---

## At a Glance

| Setting | Current Implementation |
| --- | --- |
| **Google Play Store** | [play.google.com/store/apps/details?id=com.ravlal.monkeypop](https://play.google.com/store/apps/details?id=com.ravlal.monkeypop) |
| **Application ID** | `com.ravlal.monkeypop` |
| **Version** | **`1.0.0.18`** (`versionCode 18`) |
| **Android SDK** | Min `24` (Android 7.0) · Target `36` · Compile `36` |
| **Tech Stack** | Kotlin, Jetpack Compose, Material 3, custom `RavLal-GameEngine` |
| **Levels** | **700 verified levels** (`L1–L700` JSON-only under `app/levels/`, no `data.xml`) + auto-expansion |
| **Play Games Services** | **3 Leaderboards** · **42 Achievements** (`1,175 / 2,000 pts`) · Saved Games cloud sync |
| **In-App Updates** | Google Play Flexible Updates (`app-update-ktx`) + local **What's New** dialog |
| **Database & Security** | Room + SQLCipher (encrypted, schema `12`) with Android Keystore key management |
| **Ads & Analytics** | AdMob (release default ON, debug test IDs) · UMP consent · Firebase Analytics & Crashlytics |
| **Publishing** | Direct to Google Play **Internal Testing** via Gradle Play Publisher (`3.13.0`) |
| **Orientation** | Portrait |

---

## Contents

- [Key Features](#key-features)
- [How to Play & Core Rules](#how-to-play--core-rules)
- [Economy, Rewards & Daily Loops](#economy-rewards--daily-loops)
- [Play Games Services (Leaderboards & Achievements)](#play-games-services-leaderboards--achievements)
- [In-App Updates & What's New](#in-app-updates--whats-new)
- [Levels & Authoring](#levels--authoring)
- [Interface, Day/Night & Dialogs](#interface-daynight--dialogs)
- [Persistence & Cloud Saves](#persistence--cloud-saves)
- [Advertising & Consent](#advertising--consent)
- [Smart Local Push Notifications](#smart-local-push-notifications)
- [Project Structure](#project-structure)
- [Build, Test & Publish](#build-test--publish)
- [Release History](#release-history)

---

## Key Features

- **700 Levels & Signature Mechanics:** Classic Pop & Collect plus **Paint Splash (`splash_paint`)**, **Ice Shell**, **Honey Sap (`spreading_sap`)**, **Ticking Bombs**, **Chameleon Bubbles**, **Timber Fortress Wood Blocks**, **Timed**, **Shifting Hex**, **Color Chain**, **Echo Shot**, **Gravity Flip**, **Rising Tide**, **Key Collection**, **Double Shooter**, **Moving Launcher**, **Portal Pair**, and **Moving Gate**.
- **Google Play Games Integration:** 3 live leaderboards, 42 published achievement medallions, auto cloud sync/restore across devices, and a quick **Trophy** button on the map plus **Medals** / **Scores** buttons and **Next Star Badge** goal inside the Player Profile.
- **Smart In-App Updates & Changelog:** Non-blocking Google Play Flexible background updates with a custom `v1.0.0.14 → v1.0.0.15` version transition pill, plus a local **What's New** popup after upgrading (reopenable anytime from **Settings → Help → What's New**).
- **Daily & Weekly Retention Loops:** 7-day Daily Login streak calendar, **Daily Missions + 5/5 Bonus Chest**, **Weekly Star Chest (8-week rotating missions)**, Daily Bonus Wheel (**1 free spin + up to 5 ad spins/day**), and quiet-hour-safe WorkManager reminders.
- **All-Bananas Economy & Streamlined Continue:** Consistent **bananas**-only wording throughout the UI (no `"coins"` shown to players) and a single merged out-of-moves / out-of-time continue dialog offering **60 Bananas** and **Watch Ad** side-by-side (1 each per attempt).
- **Game Feel & Accessibility:** Combo/cascade celebrations (`GREAT!` / `AMAZING!` / `POPTASTIC!`), escalating pop pitch, micro screen-shake, haptics toggle, reduced-motion & color-assist support, and automatic **Day / Night** jungle themes.
- **Encrypted Local Storage:** SQLCipher-encrypted Room database (`schema 12`) with HMAC integrity signing, settled-turn mid-level checkpoint resume, and anti-duplicate reward receipts.

---

## How to Play & Core Rules

1. Press **Play** on the Home screen. New players choose a name (`1–8` letters) and accept the Privacy Policy.
2. Pick an unlocked level on the **Jungle Map** (`10` levels per page). Completed levels can be replayed anytime for better stars and scores.
3. Aim, bounce shots off side walls, swap the current/next bubble, and activate stocked boosters (**Rainbow**, **Fireball**, **Bomb**).
4. Clear the objective before moves (or timer) run out to earn **1–3 stars**, score points, and **3 bananas** on first clear (**+10 bonus bananas** on every 10th level).
5. **Lives are disabled** — restarting or exiting never consumes a life.

| Rule | Details |
| --- | --- |
| **Matching** | Match `3+` same-color bubbles to pop; disconnected clusters drop and fall |
| **Scoring** | **`+10` points** per `BUBBLE_POP` event (`+100` challenge bonus where applicable); unused win-bonus shots emit `3` pops (`30 pts`) each |
| **Stars** | Separate progress meter: `floor((10000 / (startingMoves × 40)) × 10)` per pop. Thresholds: **1★ = 2,800** · **2★ = 7,200** · **3★ = 10,000** |
| **Total Score** | Sum of **best score per level** (anti-farm: replaying only adds the improvement `max(old, new) - old`) |
| **Last Shot Priority** | Shot & target resolution finishes before checking move exhaustion; simultaneous wins take priority |
| **Board Blocked** | Launcher obstruction ends the attempt separately (skips move-purchase offers) |
| **Extra Moves / Time** | Single merged continue popup offering **`+5` moves (or `+5s`) for `60` bananas** and **Watch Ad** side-by-side (**1 banana + 1 ad offer per attempt**, usable independently in any order; **Quit** ends immediately). Once used, only the remaining option appears on the next trigger; after both are used, it goes straight to Level Failed |
| **Pause & Resume** | Returning from background requires an explicit **Resume** tap; mid-level settled-turn checkpoints survive app restarts |

---

## Economy, Rewards & Daily Loops

All player-facing UI displays **bananas** (stored internally as `coins` / `Item.COIN` in code and DB). Every number below is verified directly against the current source constants.

### Fresh Profile Defaults

Source: [`UserProfileEntity.kt`](app/src/main/java/com/ravlal/monkeypop/data/local/UserProfileEntity.kt)

| Setting | Default |
| --- | ---: |
| Bananas (`INITIAL_COINS`) | **30** |
| Current / unlocked level | **1** |
| Boosters (Color Ball / Fireball / Bomb) | `1` / `0` / `0` |
| Daily Wheel | Ready (`wheelLastSpinTime = 0`) |
| Music / Sound | **ON** / **ON** |
| Hints / Haptics / Reminders | Default `OFF` (configurable in Settings 2×2 card grid) |

> A fresh install that restores a Google Play Games cloud save keeps the restored balance and progress instead of these defaults.

### Gameplay, Shop Prices & Recovery Rewards

Sources: [`UserProfileEntity.kt`](app/src/main/java/com/ravlal/monkeypop/data/local/UserProfileEntity.kt), [`LevelResultPolicy.kt`](app/src/main/java/com/ravlal/monkeypop/data/repository/LevelResultPolicy.kt), [`WinBonusAdPolicy.kt`](app/src/main/java/com/ravlal/monkeypop/game/WinBonusAdPolicy.kt), [`ShareChallenge.kt`](app/src/main/java/com/ravlal/monkeypop/services/share/ShareChallenge.kt)

| Item / Action | Cost / Reward | Notes |
| --- | --- | --- |
| **First-time level win** | **`+3` bananas** | Awarded once per level clear |
| **Milestone bonus (every 10th level)** | **`+10` bananas** | Stacked on first clear (`+3 + 10 = +13` total) with Map **Milestone Bonus!** popup |
| **Win Dialog Watch Ad Bonus** | **`+7` bananas** | Flat bonus on first-clear wins (`3` base + `7` bonus = **`10` total**, durable receipt) |
| **Replay win** | **`0` bananas** | Still updates best stars & high score |
| **Daily Share Challenge** | **`+10` bananas** | Once per local calendar day (clock-rollback guarded) |
| **Color / Rainbow Bubble** | **`60` bananas** | Clears adjacent connected same-color groups |
| **Fireball** | **`75` bananas** | Piercing booster |
| **Bomb** | **`90` bananas** | Pops bubbles within `2` adjacency steps |
| **5 Extra Moves / +5s Time** | **`60` bananas** or **Watch Ad** | Single merged dialog; **1 banana + 1 ad offer per attempt** (independent, any order) |
| **Shop Watch Ad** | Free → **`+25` bananas** | Up to **`5`× / day** (`125`/day max); granted only on earned-reward callback |

### 7-Day Daily Login Calendar

Source: [`DailyLoginPolicy.kt`](app/src/main/java/com/ravlal/monkeypop/data/repository/DailyLoginPolicy.kt) — resets at local midnight (`00:00`, DST-safe). Supports **Watch Ad `2×`** on Today's claim, **max `1` missed-day ad recovery per 7-day cycle**, and clock-rollback + same-boot forward-jump skew protection. **Strict Day 7 rule:** Days `1–6` must all be claimed (directly or via the 1 ad recovery) to unlock Day 7's Grand Reward; missing **`2+` days** locks Day 7 until the next cycle resets.

| Day | Free Reward | With Watch Ad `2×` | Notes |
| :---: | --- | --- | --- |
| **Day 1** | `10` Bananas | `20` Bananas | — |
| **Day 2** | `15` Bananas | `30` Bananas | — |
| **Day 3 ★** | **`1` Color Ball** | **`2` Color Balls** | Milestone |
| **Day 4** | `20` Bananas | `40` Bananas | — |
| **Day 5** | `30` Bananas | `60` Bananas | — |
| **Day 6** | `40` Bananas | `80` Bananas | — |
| **Day 7 ★** | **`75` Bananas + `1` Bomb** | **`150` Bananas + `2` Bombs** | Jackpot |

### Daily Missions & 5/5 Bonus Chest

Sources: [`DailyMissionStore.kt`](app/src/main/java/com/ravlal/monkeypop/data/repository/DailyMissionStore.kt), [`DailyMissionGenerator.kt`](app/src/main/java/com/ravlal/monkeypop/game/mission/DailyMissionGenerator.kt) — **5 deterministic missions** generated per local calendar day (resets `00:00`), synced via Play Games Cloud Save.

| Mission Kind | Target Range | Reward (Bananas) |
| --- | :---: | :---: |
| **Pop Bubbles** (`POP_BUBBLES`) | `30–90` | `2` (<50) · `3` (50–74) · `4` (≥75) |
| **Win Levels** (`WIN_LEVELS`) | `1–3` | `2`–`4` (`1 + target`) |
| **Pop Color Bubbles** (`POP_COLOR_BUBBLES`) | `20–60` | `2` (<32) · `3` (32–47) · `4` (≥48) |
| **Trigger Combos** (`TRIGGER_COMBOS`) | `3–10` | `2` (<5) · `3` (5–7) · `4` (≥8) |
| **Pure Win (No Boosters)** (`WIN_WITHOUT_BOOSTERS`) | `1–2` | **`4`** |
| **Sharp Shooter (Shot Limit)** (`WIN_WITHIN_SHOT_LIMIT`) | `12–25` shots | **`4`** |
| **Use Boosters** (`USE_BOOSTERS`) | `2–5` | `2` (<3) · `3` (3) · `4` (≥4) |
| **Collect Bananas** (`COLLECT_BANANAS`) | `5–20` | `2` (<10) · `3` (10–15) · `4` (≥16) |
| **Play Levels** (`PLAY_LEVELS`) | `2–5` | `2` (<4) · `3` (≥4) |
| **Earn Stars** (`EARN_STARS`) | `3–8` | `3` (<6) · `4` (≥6) |

| 5/5 Bonus Chest Option *(strictly either/or)* | Reward |
| --- | --- |
| **Free Claim** | **`+15` Bananas** |
| **Watch Ad** | **`+10` Bananas + `1` random booster** (`Color Ball`, `Fireball`, or `Bomb`) |

### Weekly Star Chest & 8-Week Rotating Missions

Sources: [`WeeklyStarChestPolicy.kt`](app/src/main/java/com/ravlal/monkeypop/data/repository/WeeklyStarChestPolicy.kt), [`WeeklyMissionGenerator.kt`](app/src/main/java/com/ravlal/monkeypop/game/mission/WeeklyMissionGenerator.kt) — inside the **Daily Missions → `Weekly ★` tab**. Runs **Monday `00:00` → Sunday `23:59` local time**, stored in **Room `v12` (`MIGRATION_11_12`)**, HMAC-signed, synced via Play Games Cloud Save, and clock-rollback protected.

| Weekly Chest Option *(strictly either/or, 1×/week)* | Reward |
| --- | --- |
| **Free Claim** | **`+30` Bananas** |
| **Watch Ad** | **`+30` Bananas + `1` Color Ball** |

| Week Slot | Mission Kind | Goal | Anti-Farm / Edge-Case Rule |
| :---: | --- | --- | --- |
| **0** | `EARN_STARS` | **Earn `45` Stars** | Replay-proof: counts only newly earned stars (`best - previous`) |
| **1** | `POP_BUBBLES` | **Pop `780` Bubbles** | Counts across any level play |
| **2** | `WIN_LEVELS` | **Win `20` Levels** | Any won level |
| **3** | `TRIGGER_COMBOS` | **Trigger `100` Combos** | Chained multi-pops in one shot |
| **4** | `THREE_STAR_WINS` | **Earn `20` Three-Star Wins** | Any win finished with 3★ |
| **5** | `REACH_NEXT_LEVELS` | **Reach Level `start + 12`** | Locked target at week start; counts **first clears only**. If `start + 12 > 700` (catalog cap), falls back cleanly to **`Win 12 Levels`** |
| **6** | `USE_BOOSTERS` | **Use `10` Boosters** | Color Ball, Fireball, or Bomb |
| **7** | `POP_COLOR_BUBBLES` | **Pop `250` `<Color>` Bubbles** | Rotates `Red → Blue → Green → Yellow → Purple → Pink` every 8-week cycle |

### Daily Bonus Wheel

Sources: [`PrizeManager.kt`](app/src/main/java/com/ravlal/monkeypop/shop/PrizeManager.kt), [`WheelDailyPolicy.kt`](app/src/main/java/com/ravlal/monkeypop/data/repository/WheelDailyPolicy.kt) — resets at local midnight (`00:00`, DST-safe with clock-rollback protection): **1 free spin + up to 5 rewarded-ad spins per day** (`10+` full rounds).

| Wheel Angle | Prize | Drop Weight / Odds |
| --- | --- | ---: |
| `0–71°` | **`15` Bananas** | **50%** |
| `72–143°` | **`25` Bananas** | **35%** |
| `144–215°` | **`40` Bananas** | **12%** |
| `216–287°` | **`1` Color Ball** | **2%** |
| `288–359°` | **`1` Bomb** | **1%** |

*(Weights sum to `100`.)*

---

## Play Games Services (Leaderboards & Achievements)

Configured in [`app/src/main/res/values/games-ids.xml`](app/src/main/res/values/games-ids.xml) (Project ID `995167710324`) and wired via [`PlayGamesStats.kt`](app/src/main/java/com/ravlal/monkeypop/services/cloud/PlayGamesStats.kt) and [`PlayGamesCloudSave.kt`](app/src/main/java/com/ravlal/monkeypop/services/cloud/PlayGamesCloudSave.kt). Scores and achievements sync automatically on sign-in and cloud sync.

### Active Leaderboards (3)

Tapping **Scores**, **High Scores**, or the **Map Trophy** button opens Play Games' multi-leaderboard picker (`allLeaderboardsIntent`).

| Icon | Leaderboard | Resource Name | Play Console ID | Sort |
| :---: | --- | --- | --- | --- |
| <img src="play-console/leaderboards/leaderboard_highest_level.png" width="44" alt="Highest Level" /> | **Highest Level** | `leaderboard_highest_level` | `CgkI9Nj4pPscEAIQAw` | Largest first |
| <img src="play-console/leaderboards/leaderboard_total_stars.png" width="44" alt="Total Stars" /> | **Total Stars** | `leaderboard_total_stars` | `CgkI9Nj4pPscEAIQLg` | Largest first |
| <img src="play-console/leaderboards/leaderboard_three_star_levels.png" width="44" alt="3-Star Levels" /> | **3-Star Levels** | `leaderboard_three_star_levels` | `CgkI9Nj4pPscEAIQLw` | Largest first |

### Published Achievements (42)

| Category | Count | Milestone Range | Points |
| --- | :---: | --- | :---: |
| **Level Milestones** | 20 | Level `1` → `2,000` (`First Pop` → `Eternal Jungle Master`) | **415 pts** |
| **Total Stars** | 12 | `50` → `6,000` stars (`Star Spark` → `Galaxy of Stars`) | **400 pts** |
| **3-Star Mastery** | 10 | `10` → `2,000` 3-star levels (`Perfectionist` → `Supreme Perfection`) | **360 pts** |
| **Total** | **42 / 400** | — | **1,175 / 2,000 pts** (`825 pts` free) |

### Where Players See It

| Screen | Controls |
| --- | --- |
| **Map Screen** | Gold carved-wood **Trophy** button below the Daily Wheel → All Leaderboards |
| **Player Profile Dialog** | Avatar/name + rank title, **Current Level** & **Total Stars** tiles, **3-Star Levels** & **Chapter** bars, **Next Star Badge** goal pill, **Medals** & **Scores** buttons |
| **Settings → Leaderboards Tab** | **Medals** (42 achievements) & **High Scores** (3 leaderboards) |

<details>
<summary><strong>Parked Play Games Roadmap (remaining 825 / 2,000 pts)</strong></summary>

| Planned Batch | Source Field / Status | Suggested Milestones | Points |
| --- | --- | --- | :---: |
| **Total Score** | `UserProfileEntity.totalScore` *(ready — sum of best scores per level)* | 8 badges: `10K` → `50K` → `100K` → `250K` → `500K` → `750K` → `1M` → `1.5M` | **225 pts** |
| **Banana Hoarder** | `UserProfileEntity.coins` *(ready)* | 5 badges: hold `100`, `250`, `500`, `1,000`, `2,500` bananas | **100 pts** |
| **Daily Login Loyalty** | `dailyClaimedMask`, `dailyCycle` *(ready)* | 5 badges: Day `1`, `7`, `14`, `30`, `60` | **100 pts** |
| **Skill & Win Streaks** | *needs small counter* | 6 badges: `3` / `5` / `10` / `25` streak, No-Booster Win, Timed 3★ Win | **150 pts** |
| **Quick Fun & Daily Wheel** | *small trigger* | 5 badges: First Spin, `10` / `50` Spins, First Booster Used, Custom Name | **75 pts** |
| **Future Reserve** | Keep free | For `L2,500–L5,000`, new chapters, or seasonal events | **175 pts** |
| **Total Planned** | — | **29 new badges** (`71 / 400` total) | **825 pts** |

Other parked items (`0` achievement points): **Total Score** leaderboard, **Friends** leaderboard check, **Events** counters, and optional **Recall API**.

</details>

---

## In-App Updates & What's New

No Remote Config or custom backend required — powered directly by Google Play Store + local `SharedPreferences` (`monkeypop_app_update_prefs`).

| Feature | Implementation | Behavior |
| --- | --- | --- |
| **Flexible In-App Updates** | `com.google.android.play:app-update-ktx:2.1.0` ([`InAppUpdateManager.kt`](app/src/main/java/com/ravlal/monkeypop/services/update/InAppUpdateManager.kt)) | Checks Play Store on `onResume()`. Shows a friendly Jungle prompt with a **`v1.0.0.13 → v1.0.0.14`** pill (24h dismiss cooldown, bypassed for newer versions). Downloads quietly in the background via a slim top banner, then offers **Restart & Update**. Fails silently offline or on ADB sideloads. |
| **What's New Dialog** | [`WhatsNewManager.kt`](app/src/main/java/com/ravlal/monkeypop/services/update/WhatsNewManager.kt) + [`UpdateDialogs.kt`](app/src/main/java/com/ravlal/monkeypop/ui/dialogs/UpdateDialogs.kt) | Tracks `last_seen_version_code`. Brand-new fresh installs stay silent; upgrading players see curated release notes once (including existing `v12 → v13` testers). |
| **Reopen Anytime** | **Settings → Help → What's New** ([`SettingDialog.kt`](app/src/main/java/com/ravlal/monkeypop/ui/dialogs/SettingDialog.kt)) | Golden sparkle card lets players reopen the current version's release notes anytime and return right back to the Help tab. |

> **Note:** Google Play's `AppUpdateInfo` only exposes the integer `availableVersionCode` (not the remote `versionName`), so [`UpdatePromptPolicy.formatTargetVersionLabel`](app/src/main/java/com/ravlal/monkeypop/services/update/InAppUpdateManager.kt) swaps the trailing `.<versionCode>` segment (e.g., `1.0.0.13` → `v1.0.0.14`) and safely falls back to `v<code>` if a future release changes major/minor format.

---

## Levels & Authoring

Level loading is unified by [`app/level-index.gradle`](app/level-index.gradle) and `MyLevelManager`:
- **`L1–L700` (checked & verified — JSON only):** Editable chunked JSON files under [`app/levels/`](app/levels/) (`levels_0001_0050.json` … `levels_0651_0700.json`).
- **Policy (effective `v1.0.0.15`):** **Only JSON reads are allowed (`app/levels/*.json`) — NO `data.xml` read.** The app ships **only verified JSON levels** (`700` locally for `v1.0.0.16`, `600` in live `v1.0.0.15`); any new levels must be authored and verified in JSON.
- *(Automated pre-release validation: `LevelQualityMonitorTest` checks all JSON levels for numbering, connectivity, odd-row bounds, symbols, queues, targets, duplicates, and same-mode difficulty spikes.)*

### Board Symbols

| Symbol | Meaning |
| --- | --- |
| `0` | Empty cell (`11` chars per row, alternating hex offset) |
| `r`, `y`, `b`, `g`, `p`, `k` | Red, yellow, blue, green, purple, pink bubbles |
| `x` / `X` | Small (`1` unit) / Large (`5` units) collection banana |
| `+` | Required frame cells around large collection items or large wood beams (`+O+`) |
| `o` / `O` | Small / large wood obstacle blocks |

### Chapter Overview (`L1–L2230`)

| Status | Levels | Chapter / Types | Highlights |
| :---: | --- | --- | --- |
| ✅ | `1–100` | `ice_shell` (34), `pop` (14), `shifting_hex` (14), `color_chain` (12), `echo_shot` (11), `gravity_flip` (8), `rising_tide` (7) | Opening variety curve, tutorials (`1–3, 7, 10, 12`), Ice Shell introduced at `L16` |
| ✅ | `101–150` | `collect` (24), `spreading_sap` (26) | Banana-drop chapter + **Honey Sap** (`125–150`, `L150` Royal Honeycomb finale) |
| ✅ | `151–200` | `pop` (25), `splash_paint` (25) | Alternating **Pop** & **Paint Splash** (even levels), tuned `186–200`, `L200` Rainbow Burst finale |
| ✅ | `201–300` | `pop` (50), `collect` (30), `timed` (20) | Strictly every 5th level **timed** (`45–60s`), wood & ice, balanced `24`-ball timers |
| ✅ | `301–400` | `ticking_bomb` (30), `chameleon` (30), `bomb_chameleon` (40) | Instant Game Over bombs at `0`, color-shifting chameleons, hybrid chapter |
| ✅ | `401–500` | `ticking_bomb` (25), `chameleon` (25), `bomb_chameleon` (50) | **60s timed** master mix (ice + timer + bomb + chameleon + wood) |
| ✅ | `501–600` | `obstacle` (53), `ice_shell` (22), `ticking_bomb` (9), `chameleon` (8), `bomb_chameleon` (8) | **Timber Fortress**: 100 unique silhouettes, small/large wood + locked + timed |
| ✅ | `601–650` | `key_collection` (10), `double_shooter` (30), `moving_launcher` (10) | **New Mechanics Arc I** (`v1.0.0.16`): keys & gates, two-shot pairs, gliding launcher (`aim_percent: 100`, 0 balance modes) |
| ✅ | `651–700` | `moving_launcher` (10), `portal_pair` (20), `moving_gate` (20) | **New Mechanics Arc II** (`v1.0.0.16`): horizontal portal warps, shifting wood gates (`L700` finale, 0 balance modes) |

<details>
<summary><strong>Detailed 10-Level Breakdown (L1–L700 — 700 levels, 1,415 board bananas)</strong></summary>

| Levels | Mode(s) | Targets | Shots / Time | Board Bananas / Extras | First-Win Gift |
| --- | --- | ---: | ---: | ---: | ---: |
| 1–10 | `pop` (10) | 32–50 | 12–15 | — | 2 / lvl |
| 11–20 | `ice_shell` (5), `pop` (3), `color_chain` (2) | 52–70 | 15–21 | — | 2 / lvl |
| 21–30 | `ice_shell` (4), `color_chain` (3), `shifting_hex` (2), `pop` (1) | 72–90 | 16–21 | — | 2 / lvl |
| 31–40 | `ice_shell` (3), `shifting_hex` (2), `color_chain` (2), `rising_tide` (2), `echo_shot` (1) | 92–110 | 19–22 | — | 2 / lvl |
| 41–50 | `ice_shell` (4), `shifting_hex` (2), `echo_shot` (2), `color_chain` (2) | 112–130 | 22–27 | — | 2 / lvl |
| 51–60 | `ice_shell` (4), `gravity_flip` (2), `shifting_hex` (2), `echo_shot` (1), `color_chain` (1) | 132–150 | 25–30 | — | 2 / lvl |
| 61–70 | `ice_shell` (3), `color_chain` (2), `echo_shot` (2), `gravity_flip` (1), `shifting_hex` (1), `rising_tide` (1) | 152–170 | 29–34 | — | 2 / lvl |
| 71–80 | `ice_shell` (4), `gravity_flip` (2), `shifting_hex` (2), `echo_shot` (1), `rising_tide` (1) | 172–190 | 32–35 | — | 2 / lvl |
| 81–90 | `ice_shell` (3), `echo_shot` (2), `gravity_flip` (2), `shifting_hex` (2), `rising_tide` (1) | 192–210 | 32–37 | — | 2 / lvl |
| 91–100 | `ice_shell` (4), `rising_tide` (2), `echo_shot` (2), `gravity_flip` (1), `shifting_hex` (1) | 212–230 | 36–41 | — | 2 / lvl |
| 101–110 | `collect` (10) | 5–6 | 16 | 5–6 | 2 / lvl |
| 111–120 | `collect` (10) | 7–8 | 15–16 | 7–8 | 2 / lvl |
| 121–130 | `spreading_sap` (6), `collect` (4) | 9–10 | 15–18 | 9–10 | 2 / lvl |
| 131–140 | `spreading_sap` (10) | 11–12 | 19–20 | 11–12 | 2 / lvl |
| 141–150 | `spreading_sap` (10) | 13–14 | 21–22 | 13–14 | 2 / lvl |
| 151–200 | `pop` (25), `splash_paint` (25) | 7–83 | 14–26 | 3–7 paint bubbles | 2 / lvl |
| 201–250 | `pop` (25), `collect` (15), `timed` (10) | 10–97 | 17–26 · 55–60s | 0–22 | 2 / lvl |
| 251–300 | `pop` (25), `collect` (15), `timed` (10) | 13–108 | 17–28 · 45–55s | 0–25 | 2 / lvl |
| 301–330 | `ticking_bomb` (30) | 50–83 | 17–27 | — | 2 / lvl |
| 331–360 | `chameleon` (30) | 54–81 | 19–26 | — | 2 / lvl |
| 361–400 | `bomb_chameleon` (40) | 51–79 | 19–28 | — | 2 / lvl |
| 401–420 | `ticking_bomb` (20) | 78–97 | 19–24 · 60s | — | 2 / lvl |
| 421–450 | `ticking_bomb` (5), `chameleon` (25) | 77–96 | 19–25 · 60s | — | 2 / lvl |
| 451–500 | `bomb_chameleon` (50) | 74–96 | 19–28 · 60s | — | 2 / lvl |
| 501–530 | `obstacle` (30) | 59–96 | 20–24 | `o:6–12`, `O:0–4` | 2 / lvl |
| 531–550 | `obstacle` (20) | 73–90 | 21–25 · 55–60s | `o:6–12`, `O:2–4`, `lock:0–6` | 2 / lvl |
| 551–600 | `ice_shell` (22), `ticking_bomb` (9), `chameleon` (8), `bomb_chameleon` (8), `obstacle` (3) | 69–94 | 22–31 · 50–90s | `o:6–12`, `O:2–4`, `lock:2–6` | 2 / lvl |
| 601–610 | `key_collection` (10) | 72–98 | 34–44 | keys (`z`) & gates (`Z`), tut on `L601` | 2 / lvl |
| 611–640 | `double_shooter` (30) | 102–171 | 66–98 *(pairs)* | 2 shots/turn, tut on `L611` | 2 / lvl |
| 641–660 | `moving_launcher` (20) | 57–79 | 65–88 | gliding launcher | 2 / lvl |
| 661–680 | `portal_pair` (20) | 79–122 | 45–62 | mid-board horizontal warp | 2 / lvl |
| 681–700 | `moving_gate` (20) | 90–114 | 54–64 | shifting gate (`o`) row | 2 / lvl |

**L1–L700 mode totals:** `bomb_chameleon` (98), `pop` (89), `ticking_bomb` (64), `chameleon` (63), `ice_shell` (56), `collect` (54), `obstacle` (53), `double_shooter` (30), `spreading_sap` (26), `splash_paint` (25), `moving_launcher` (20), `portal_pair` (20), `moving_gate` (20), `timed` (20), `shifting_hex` (14), `color_chain` (12), `echo_shot` (11), `key_collection` (10), `gravity_flip` (8), `rising_tide` (7).

</details>

---

## Interface, Day/Night & Dialogs

- **Button semantics:** **`GREEN`** = primary/confirm (`Play`, `Resume`, `Next`, `Update Now`, `OK`), **`ORANGE`** = safe cancel/restart (`Cancel`, `Stay`, `Not Now`, `Restart & Update`), **`BLUE`** = Watch Ad everywhere, **`RED`** = destructive/exit/close.
- **Settings (3 tabs):**
  - **Settings:** 2×2 card grid (`Music` / `Sound`, `Haptics` / `Reminders`), golden **`★ Rate MonkeyPop`**, `Ad Privacy • Privacy Policy`.
  - **Help:** How to Play, **`What's New`** (reopens current changelog), copyable `User ID`, version footer.
  - **Leaderboards:** **Medals** (42 achievements) & **High Scores** (3 leaderboards).
- **Day & Night themes:** Device-local time switches backgrounds automatically (`menu_home_*`, `map_fullscreen_*`, `gameplay_bg_*`) — **Day:** `06:00–17:59`, **Night:** `18:00–05:59`.
- **Responsive layout:** Centralized sizing in `ResponsiveMetrics.kt`; shared wooden-card dialogs in `JungleDialogComponents.kt`.

---

## Persistence & Cloud Saves

- **Local encrypted DB:** `monkeypop_secure.db` (**Room + SQLCipher**, schema **`12`**) with Android Keystore key material and HMAC-SHA256 integrity hashing (`LEGACY_VALID` v11 migration fallback included).
- **What's stored:** Player profile, wallet/boosters, per-level stars & best scores, seen tutorials, settings/accessibility prefs, wheel/login timers, Daily Missions, **Weekly Star Chest** (`weeklyStarWeekKey`, `weeklyStarsEarned`, `weeklyChestClaimed`, `weeklyStarLastSeenWeek`), economy receipts, offline attempt metrics, and settled-turn active game checkpoints.
- **Google Play Games Cloud Save:**
  - Snapshot name: `monkeypop_profile_v1` (syncs roughly every `10s` while `STARTED`, requires network + signed-in Play Games account).
  - Fresh installs can restore existing cloud saves; conflicting multi-device edits trigger an explicit **Cloud Restore** choice rather than silently overwriting progress.
  - Debug-only **Reset** in Profile resets cloud first, then local storage.

---

## Advertising & Consent

Controlled by `BuildConfig.ADS_ENABLED`, with **UMP consent** + Google Consent Mode v2 synced to Firebase Analytics.

| Build | Ad Units File | Default State |
| --- | --- | --- |
| **Debug** | `app/src/debug/res/values/ad_ids.xml` (Google test IDs) | Enabled via `monkeypopDebugAds=true` in `gradle.properties` |
| **Release** | `app/src/main/res/values/ad_ids.xml` (production IDs) | **Enabled** by default (override with `-PmonkeypopReleaseAds=false`) |

**AdMob App ID:** `ca-app-pub-4121966223103572~8985491731`

| Placement | Format | Trigger / Reward |
| --- | --- | --- |
| `Map_Banner` (`7074157619`) | Banner | Map bottom |
| `Gameplay_Banner` (`6466130445`) | Banner | Gameplay bottom |
| `Level_10_Interstitial` (`7505402454`) | Interstitial | First win on multiples of 10 |
| `Shop_Native` (`3025578889`) | Native | Shop content |
| `Extra_Moves_Rewarded` (`2532277375`) | Rewarded interstitial | `+5` moves or `+5s` (merged continue popup, once per attempt) |
| `Bananas_Rewarded` (`1712497217`) | Rewarded interstitial | `+25` bananas in Shop (up to `5`×/day), plus Daily Login `2×`/recovery, Daily Missions `5/5` chest (`+10` + 1 random booster), and Weekly Star Chest (`+30` + 1 Color Ball) |
| `Daily_Spin_Rewarded` (`9508749268`) | Rewarded interstitial | `+1` extra Daily Wheel spin (up to `5`×/day) |

*(Plus opt-in Win Dialog **`+7` Banana Bonus** video ad on first-clear wins via `WinBonusAdPolicy`.)*

---

## Smart Local Push Notifications

Powered by `WorkManager` (`2.12.0`) + `POST_NOTIFICATIONS` + `smart_notifications_prefs` (no DB migration).

| Type | Timing | Title / Message |
| --- | --- | --- |
| **Daily Login (Streak)** | Next local day `09:00 AM` | `Keep Your {N}-Day Streak!` — Claim today's Daily Login reward before it resets. |
| **Daily Login (No Streak)** | Next local day `09:00 AM` | `Daily Reward Waiting!` — Open Monkey Pop to claim today's free Daily Login bonus. |
| **Daily Wheel Ready** | Next local day `09:00 AM` | `Free Spin Ready!` — Your Daily Bonus Wheel is ready — spin for free rewards! |
| **48h Comeback Nudge** | `48h` after last open | `Miss Popping Bubbles?` — The jungle misses you! Hop back into Monkey Pop for a quick level. |

**Guardrails:** Never fires during **quiet hours (`22:00–07:59` local)**, capped at **1 notification per calendar day**, cleared on `onResume()`, and toggled via **Settings → Reminders**.

---

## Project Structure

```text
app/
  levels/                         Chunked L1–L700 JSON level definitions (source of truth)
  level-index.gradle              Compiles app/levels/*.json → levels.mpidx (no data.xml)
  src/main/
    play/
      listings/en-US/graphics/    App icon, feature graphic & 6 screenshots
      release-notes/en-US/        internal.txt (Play Store release notes)
    res/values/games-ids.xml      Play Games leaderboard & achievement IDs
    java/com/ravlal/monkeypop/
      MainActivity.kt             Lifecycle, audio, cloud sync, updates, ads
      data/                       Room + SQLCipher DB, repository, Keystore
      game/                       Engine, levels, bubbles, input, counters, FX
      services/
        ads/                      AdMob + UMP consent
        analytics/                Zero-PII Firebase Analytics
        cloud/                    Play Games cloud save, leaderboards & medals
        notifications/            WorkManager local reminders
        review/                   In-App Review API & Play Store link helper
        sound/                    Audio & music state
        timer/                    Daily wheel & login timers
        update/                   Play In-App Updates & What's New manager
      ui/
        navigation/               Menu → Map → Game routes & root overlays
        screens/                  Compose screens (Menu, Map, Game)
        dialogs/                  Shared jungle dialogs (Settings, Profile, Update, etc.)
        components/               Ads, HUD, effects, day/night helpers
        theme/                    Theme & ResponsiveMetrics.kt
  src/test/                       265 JVM unit tests (62 suites)
  src/androidTest/                Instrumentation & encrypted DB tests
play-console/leaderboards/        512×512 PNG icons for the 3 Play leaderboards
```

---

## Build, Test & Publish

### Prerequisites

- **Android Studio** with SDK supporting compile SDK `36`
- **JDK 17** and the included Gradle wrapper (`./gradlew`)
- Sibling checkout of **`RavLal-GameEngine`** at `../RavLal-GameEngine/ravlal-gameEngine`
- `playGamesProjectId=995167710324` in `gradle.properties` (or `-PplayGamesProjectId=...`)
- Local-only (git-ignored) credentials for release publishing: `keystore.properties`, `monkeypop.jks`, `play-service-account.json`

### Common Commands

```sh
# Run all JVM unit tests (265 tests)
./gradlew :app:testDebugUnitTest

# Build debug APK (uses Google test ad IDs)
./gradlew :app:assembleDebug

# Build signed, R8-minified release AAB
./gradlew :app:bundleRelease

# Upload release AAB directly to Google Play Internal Testing (uses internal.txt)
./gradlew :app:publishReleaseBundle
```

### Direct Play Store Publishing (Gradle Play Publisher)

MonkeyPop publishes **directly from Gradle to Google Play Store** — no manual Play Console AAB upload needed — using **`com.github.triplet.play` `3.13.0`** configured in [`app/build.gradle`](app/build.gradle).

| Setting | Configured Value |
| --- | --- |
| **Plugin** | `com.github.triplet.play` `3.13.0` (compatible with AGP `8.13.2`) |
| **Default Track** | `internal` (**Internal Testing**) |
| **Release Status** | `COMPLETED` (rolls out immediately to internal testers) |
| **Artifact Format** | App Bundle (`defaultToAppBundles = true` → `app/build/outputs/bundle/release/app-release.aab`) |
| **Release Notes** | [`app/src/main/play/release-notes/en-US/internal.txt`](app/src/main/play/release-notes/en-US/internal.txt) *(keep ≤ 500 chars)* |
| **Store Listings** | `app/src/main/play/listings/` (`en-US`, `pt-BR`, `es-419`, `hi-IN`, `id-ID` + icon, feature graphic, 6 screenshots) |
| **Credentials Order** | `PLAY_SERVICE_ACCOUNT_JSON` env var → `-PplayServiceAccountFile=...` → root `play-service-account.json` *(git-ignored)* |

**Locked Internal Testing release flow** *(full guide: [`RELEASE_PROCESS.md`](RELEASE_PROCESS.md))* — follow for every release:
1. Work & test on `dev` (levels, features, bug fixes).
2. Merge `dev` → `dev_audit` *(keep `dev_audit`'s separate audit `README.md`)*.
3. Audit & fix on `dev_audit` *(document in `dev_audit`'s `README.md` & `PRODUCTION_READINESS_AUDIT.md`)*.
4. Copy **only** `app/` fixes back to `dev` *(keep `dev`'s regular [`README.md`](README.md))*.
5. On `dev`: bump `versionCode` & `versionName` in [`app/build.gradle`](app/build.gradle), update [`WhatsNewManager.kt`](app/src/main/java/com/ravlal/monkeypop/services/update/WhatsNewManager.kt), [`internal.txt`](app/src/main/play/release-notes/en-US/internal.txt) (≤ 500 chars), and [`README.md`](README.md), run `./gradlew :app:testDebugUnitTest`, run `./gradlew :app:publishReleaseBundle` (**Internal Testing**), commit & push `origin/dev`, then test on device *(verify `v1.0.0.<N-1> → v1.0.0.<N>` In-App Update dialog)*.
6. Once no issues are found: create & push `test/<versionName>` from `dev`.
7. Fast-forward `master` from `test/<versionName>`, push `origin/master`, and return to `dev`.

> Keep signing keys, passwords, and `play-service-account.json` out of Git — all are listed in `.gitignore`.

---

## Release History

### `v1.0.0.20` *(Internal Testing)*

- **New `SPLASH_PAINT` (`splash_paint`) Level Type (`L152–L200` even, 25 levels):** Deterministic placement (`3 → 7` paint bubbles via `PaintSplashRules.kt`, `RAINBOW_BURST` finale on `L200`), popping splashes all 6 adjacent normal bubbles to the paint color, orbiting droplet badge + paint burst VFX, `PAINT_CHECKPOINT_FLAG` checkpoint support, pink remaining HUD pill & `"Paint Splashed!"` toast, and `PaintSplashRulesTest` (`5` tests).
- **Level Pacing & Balance (`L186–L200`, `L201–L300`):** Tuned `L186`, `L187`, `L188`, `L192`, `L195`, `L198`, `L199` (redesigned symmetrical layout, fixed `target: 77 → 82` click validation bug), and `L200`; reorganized `L201–L300` so strictly every 5th level is `timed` (`50 pop / 30 collect / 20 timed`, `45–60s`).
- **Timed Level Top HUD Redesign (`GameScreen.kt`):** Kept Score + `Best` + 3-star progress bar on timed levels, made center `LV` pill single-line, moved the countdown to a dedicated roomier sub-strip stopwatch pill (`TimedHudBadge`, matching `BalanceHud`), and synced `hudBarHeight` via `computeExtraHudHeight`.
- **Premium Extra Time / Extra Moves Dialog (`GameDialogs.kt`):** Added custom animated golden stopwatch medallion (`ExtraTimeHeroMedallion`) with rotating sunburst rays & pulsing `+5s` badge, inset cream offer card, anchored balance bar, floating `BEST` badge on the free ad option, pill-rounded single-row action buttons (`[banana] 60` / `[play] FREE`), compact glossy red `Quit` pill, and safe wooden-frame padding (`10.8%` horizontal, `16.8%` top, `9.5%` bottom).
- **Score Formatting Bug Fix (`CompactNumber.kt`):** Fixed `removeSuffix(".0K")` / `removeSuffix(".0M")` dropping the `K`/`M` suffix on exact thousands/millions (e.g., `1000` showed `"1"` instead of `"1K"`); added `CompactNumberTest`.
- **Shop Bulk Cart Purchase (`ConfirmDialogOverlay`, `EconomyPolicy`, `UserProfileRepository`):** Added a `− / qty / + / MAX` quantity selector capped by current banana balance (up to `999`), live `Total` vs `Have` summary bar, `×N` badge on both the product card and reward popup, `Buy ×N` label, and atomic single-transaction Room + receipt persistence with overflow & idempotency checks (`EconomyPolicyTest` bulk tests).
- **Clean Booster & Banana Reward Artwork (`MapDialogs.kt`):** Added `cleanRewardDrawableRes` to swap baked-count `product_*` artwork (`product_color_ball`, `product_fireball`, `product_bomb`, `product_coin_25`) to clean text-free assets (`color_bubble`, `fire_bubble`, `bomb_bubble`, `banana_coin`) whenever a custom count/label is shown, rendering short badges like `×4` inline where `X1` used to sit instead of stacking a conflicting pill.
- **Win Score Counter Audio (`calculate_score.m4a`, `MySoundManager.kt`, `MonkeyPopNavHost.kt`):** Replaced the `3.12s` (`28 KB`) score counter clip with silence-trimmed `mixkit-final-level-bonus-2061` (`1.90s`, `21 KB`, `32 kHz` AAC, `60ms` fade-out) and added `stopScoreSound()` triggered on Win `Next` / `Home` so audio never bleeds past dialog dismiss.
- **Daily Missions Bonus Buttons & Icons (`DailyMissionsDialog.kt`):** Updated Daily **5/5 Bonus** and Weekly Star Chest `WATCH AD` buttons to show `[banana] +10 + [color_bubble] 1` / `[banana] +30 + [color_bubble] 1` via `ClaimActionPill` instead of ambiguous `+10 + 1`, swapped the Weekly chest preview icon to clean `color_bubble`, and fixed mission row badges (`POP_BUBBLES` → `target_pop`, `USE_BOOSTERS` → `bomb_bubble`, `POP_COLOR_BUBBLES` fallback → `color_bubble`).
- **Pre-Release Audit Fixes (`dev_audit` → `dev`):** Cleared stale `pendingPurchaseTransactionId` on `showError` dismiss (system back & `ErrorDialogOverlay.onDismiss`) in `MapScreen.kt`, synchronized `playScoreSound()` / `stopScoreSound()` with `popPoolLock` in `MySoundManager.kt`, and removed an unused `aspectRatio` import in `GameDialogs.kt`. Verified `62` suites / `265` tests passing and `23.02 MB` R8 release APK.

### `v1.0.0.19` *(Internal Testing)*

- **Weekly Star Chest & 8-Week Rotating Missions (`Room v12`, `MIGRATION_11_12`):** Added `Weekly ★` tab in `DailyMissionsDialog` (Monday `00:00` → Sunday `23:59` local time) with 8 rotating missions, replay-proof `EARN_STARS` (newly earned stars only) & `REACH_NEXT_LEVELS` (locked `start + 12` target, first clears only, Level `700` cap fallback to `"Win 12 Levels"`), real rewarded ad wiring (`+30` free vs `+30 + 1 Color Ball` ad), HMAC v12 signing (`LEGACY_VALID` v11 fallback), Cloud Save sync, sanitization clamping, HUD badge pulse, and narrow-screen header layout polish.
- **Daily Login Strict Day 7 Streak Lock:** Day 7's Grand Reward (`75` Bananas + `1` Bomb) now requires Days `1–6` to all be claimed (1 missed day remains recoverable via Ad to unlock Day 7; `2+` missed days lock Day 7 until the next personal 7-day cycle). Synced cleanly via existing Play Games Cloud Save fields.
- **Full-App Dialog Flow & UX Hardening:** Eliminated root overlay stacking (`CloudRestore`, `WhatsNew`, `InAppUpdate` gated on safe routes & active modals; `MapScreen` 1200ms auto-prompt respects root overlays and all 11 dialog flags), fixed `MapScreen` z-order (`NewBooster` / `Error` always topmost), added HUD double-tap guards, cleared stale `pendingPurchaseTransactionId` on `Confirm` cancel (and blocked dismiss while `purchaseInFlight`), added `onDialogShow()` sound on error paths, hid parent modals while child dialogs open (no double-scrim darkening), added smooth exit animations on `ExtraMove`, `WhatsNew`, and `CloudRestore`, fixed `LossDialogOverlay` hardware Back, separated Win `Home` (returns to Map without auto-opening next level) vs `Next`, and added top-right close `×` buttons to `Privacy` and `Credits & Licenses`.
- **Merged Continue Dialog (Out of Moves / Out of Time):** Combined the separate banana and ad popups into a single `ExtraMoveDialogOverlay` with side-by-side 3D choice tiles (**`60` Bananas** + **Watch Ad**, 1 each per attempt, independent in any order; `Quit` ends immediately).
- **Pre-Release Audit Fixes & Telemetry:** Updated legacy HMAC upgrade log (`v9–v11`) and synced `schemaVersion` in `sanitizeLoadedProfile`; added idempotent booster-only retry plus `CrashReporter.recordNonFatalMessage(...)` telemetry on partial chest booster grant failures (`mission_chest_booster_*`, `weekly_chest_booster_*`); made `showAdWithFallback` retry async (with consent check + `1s` wait); fixed `GameController.onRetryAd()` consent retry and only consumes `adOfferAvailable` once an ad actually launches; added `ADS_ENABLED` guards to Daily Login ad actions; guarded `openProfile` / `openDailyLogin` / `openWheel` launcher shortcut effects against stacking on active overlays/dialogs.
- **Level 175 Balance:** Added `+6` balanced balls to Level `175` (`19 → 25`, `prgpybygprbprgygybrygrbyp`) and regenerated `levels.mpidx`.
- **All-Bananas UI Wording:** Replaced remaining user-visible `"coin"` / `"coins"` strings with `"bananas"` across `GameDialogs.kt`, `MapDialogs.kt`, and `strings.xml`.
- **README Overhaul:** Synced all reward tables (Fresh Defaults, Gameplay/Shop/Recovery, 7-Day Daily Login, Daily Missions + 5/5 Chest, Weekly Star Chest + 8-Week Rotation, and Daily Wheel odds), schema `12`, JSON-only `L1–L700`, and unit test count (`258` tests / `60` suites).

### `v1.0.0.18` (`versionCode 18`) — Internal Testing

- **Daily Spin Wheel Overhaul:** Restored original glossy `wheel.webp` artwork with repainted `15`/`25`/`40` banana & `×1` bomb wedges (untouched `Color Ball` slice), added centered `monkey_sit` hub medallion, `10+` round ease-out spin with peg-synced pointer flapper, and tightened odds (`50%` `15`, `35%` `25`, `12%` `40`, `2%` Color Ball, `1%` Bomb). Debug builds include a `BuildConfig.DEBUG`-gated 1,000 free spin test override.
- **7-Day Daily Login & Anti-Cheat:** Streamlined 9→7 day cycle (`10 / 15 / Color Ball / 20 / 30 / 40 / 75 + Bomb`), safe bitmask migration, clock rollback & same-boot monotonic skew guards, idempotent per-`(cycle, day)` receipts, and redesigned `3 + 3 + Day 7 jackpot` UI.
- **Economy, Daily Missions & Milestone Bonus:** Tightened fresh-install/shop economy (`product_coin_25`), strict either/or 5/5 Daily Missions chest (`15` bananas free vs `10` + random booster ad), and dedicated Map **Milestone Bonus!** popup every 10th level.
- **UI/UX, Share & Gameplay Polish:** Redesigned Player profile, Daily Login & Daily Missions dialogs, diversified all 700 level silhouettes, livelier `BonusBubble`/`BonusSystem` bursts, and daily share reward policy (`249/249` unit tests passed, R8 release & lintVital green).

### `v1.0.0.17` (`versionCode 17`) — Internal Testing

- **Commercial Asset & Audio Licensing Overhaul:** Replaced/regenerated all remaining inherited drawables (`148` clean non-XML assets, `0` duplicates; `17` unused removed) including booster buttons, `color_bubble`, `product_color_ball`, `fire_bubble`, `fire_flame`, `product_fireball`, `bomb_hint`, `extra_move`, `wheel_axis`, `wheel_pointer`, and tutorial cards.
- **Audio Standardization (`res/raw/`):** Standardized all `21` audio assets to `.m4a` (`2.4 MB` total) with a CC0 1.0 gameplay loop (`happy_adventure`), CC BY 3.0 menu music (`happy_and_joyful_children`), and Mixkit sound effects.
- **Credits & Licenses Dialog (`SettingDialog.kt`):** Added cards for Menu Music, Gameplay Music, Sound Effects, and Open Source Licenses (`animals-pop`, `Graph-in-Bubble-Shooter`, `naty-engine`).
- **SDK, Size & Audit Cleanup:** Upgraded `compileSdk = 36`, moved notification sync to `Dispatchers.IO`, downscaled `menu_home_day` & `board_state_field`, trimmed release APK to `23 MB`, removed stale `board_state` comment in `GameEffects.kt`, and commented out 4 `Log.d` calls in `MainActivity.kt`.
- **Verified:** `:app:testDebugUnitTest` — **`234` passed, `0` skipped, `0` failed**; `dev_audit` pre-release audit passed (`0` blockers).

### `v1.0.0.16` (`versionCode 16`) — Internal Testing

- **Adaptive Battery & Performance Tier:** Added lightweight `PerformanceTier.kt` (`HIGH` / `BALANCED` / `SAVER` based on `isLowRamDevice`, `memoryClass`, `isPowerSaveMode`, and API 29+ thermal status) with stateless refresh on resume (`MainActivity`, `MyGame`), scaled particle pools/bursts across all `10` particle systems (locked so bursts never exceed pool size), and automatic decorative-motion gating via `effectiveReducedMotion` without mutating user preferences. Added `PerformanceTierTest.kt` (`5` tests).
- **Built-in Level Quality Monitor:** Added `LevelQualityMonitorTest.kt` + `LevelCatalogTestLoader.loadJsonOnly()` (also switched `LevelProgressionTest.kt` to `loadJsonOnly()`). Hard-checks numbering, row width, odd-row col-10 == `'0'`, symbols, queues, targets, frames, keys/gates, balance rules, and hex ceiling connectivity; logs duplicate boards/silhouettes and same-mode difficulty spikes.
- **Levels `L601–L700` (100 New Verified JSON Levels, 0 Balance Modes):** Added `app/levels/levels_0601_0650.json` (`key_collection` 10, `double_shooter` 30, `moving_launcher` 10) and `app/levels/levels_0651_0700.json` (`moving_launcher` 10, `portal_pair` 20, `moving_gate` 20), all move-based with `aim_percent: 100`. Tutorials/strings verified present for all 5 modes. `GeneratedLevelCatalog.COUNT = 700`.
- **Levels `L571–L600` Difficulty Easing:** Tuned `BubbleSystem.kt` for `num in 571..600` (`bombCount = 2`, `startTimer = 9`), added `+30s` `time_limit` to all `20` timed levels (`50–60s → 80–90s`), and added `+5` moves to all `30` levels (`23–26 → 28–31`) in `app/levels/levels_0551_0600.json`.
- **Gravity Flip Ceiling & Out-of-Moves Stuck-Loss Fix (`LV 77` Report):** Added `GravityFlipRules` (`stepFlip`, `clampToCeiling`) in `RecoveryOfferPolicy.kt` + `BubbleSystem.kt` so row 0 stays flush with the ceiling bar when `mRoot <= 0`, added `OutOfMovesWatchdog` (`1.5s`) + `Bubble.finishPendingShift()` (`2.5s` loss-shift timeout) + coin-recovery timeout (`8s`) and non-silent error fallbacks in `GameController.kt`, and cleared target highlights immediately on coin/ad acceptance.
- **L1–L630 Critical Audit Fixes (`#1`, `#2`, `#3`):**
  1. **Bomb & Chameleon Checkpoint Persistence (`L301–L600`):** Encoded `isChameleon` (`0x400`) and `bombTimer` (`bits 16–23`) inside `Bubble.encodeNormalCheckpointFlags()` and bumped `GameAttemptCheckpointCodec` `VERSION` to `2` so stale pre-fix checkpoints are cleanly discarded instead of stripping bombs/chameleons.
  2. **Bomb Move-Penalty Queue Sync (`L401–L600`):** Added `BubbleQueue.trimToMax()` / `remainingCount()`, `BasicBubble.trimQueueToMoves()`, and `BubbleSystem.onMovePenaltyApplied` wired in `GameController.kt` so exploded-bomb penalties trim queued bubbles in lockstep with `level.mMove`.
  3. **Extra-Time Zero-Moves Guard (`141` timed levels):** Added `ExtraTimeRecoveryPolicy.shouldAlsoGrantMoves()` and unified coin & ad extra-time acceptance in `GameController.grantExtraTimeRecovery()` (also clearing near-miss badges and scheduling a checkpoint save) so buying/watching `+5s` at `0` moves/empty queue also grants extra moves instead of immediately losing.
- **L1–L630 High & Medium Audit Fixes (`#4`–`#9`):**
  4. **`double_shooter` Follow-Up & Refund Guard (`L611–L630`):** Added `DoubleShooterRules` (`canFireFollowUp`, `shouldRefundMoveOnUnattached`) in `RecoveryOfferPolicy.kt` + `BasicBubble.kt` so paused games hold `pendingPair`, finishing/cleared states stop firing follow-ups, and an unattached follow-up shot no longer emits `BUBBLE_RETURNED` for a free move refund.
  5. **`RISING_TIDE` Launcher Clearance Clamp (`L38–L99`):** Added `RisingTideRules.canDropRow()` in `BubbleSystem.kt` so alternating tide drops stop once `getRowOnScreen() > visibleRows` (preserving tension without crushing the board into the launcher).
  6. **Reward & Consent Retry Guards (`L1–L630`):** Added terminal-state guards (`exitRequested || winStarted || lossLifeCharged`) to `GameController.onEarnReward()` and `onLossReward()`, and made `onRetryAd()` return early when `!ConsentManager.adsConsentGranted.value` (preventing async double callbacks).
  7. **`SPREADING_SAP` Checkpoint Persistence (`L125–L150`):** Added `sapNonPopStreak` and `sapLastShotPopped` to `BubbleSystemCheckpoint`, `GameAttemptCheckpointCodec` (`VERSION = 2`), and `BubbleSystem.kt` (preventing resume-exploit countdown resets).
  8. **Extra-Time Badge & Checkpoint Hygiene (`141` timed levels):** Verified resolved by `grantExtraTimeRecovery()` (clears `extraOfferIsNearMiss`/`extraOfferBadgeText` and sets `checkpointSaveRequested = true` on both coin & ad paths).
  9. **Coin-Recovery Retry Loop Guard (`L1–L630`):** Guarded `recoveryTransactionId != null` retries in `GameController.onRetryAd()` with `awaitingMoves && !exitRequested && !winStarted && !lossLifeCharged && !mBubbleSystem.isCleared`, falling back to `onErrorQuit()` otherwise.
- **L1–L650 Final Audit Polish (`A`–`E`):**
  - **In-Flight Booster Guards (`A`):** Exposed `BoosterManager.isShotPendingOrInFlight` and checked it in `GameController.kt` (`timerExpiryPending`, `blockedCheckFrames`, `checkpointSaveRequested`, `outOfMovesWatchdog`) so mid-air boosters resolve before timer expiry, loss, or checkpointing.
  - **Pool Reset Hygiene (`C`):** Added `Bubble.resetPooledState()` and called it from `BubbleSystem.returnToPool()` to clear `sap`, `ice`, `bombTimer`, `isChameleon`, `hinted`, `targetHighlighted`, and `decoyRevealed` flags on recycled cells.
  - **`ColorBubble` Key Collection (`D`):** Updated `ColorBubble.onBubbleHit()` to collect and pop adjacent active `KeyPieceBubble` keys on color-booster matches (matching normal matches).
  - **`double_shooter` Queue Parity (`E`):** Skipped returning unattached follow-up shots to `bubbleQueue` in `BasicBubble.returnUnattachedShot()` so `queue.remaining` stays aligned with `2 × mMove` regardless of listener order.
  - *(Item `B` verified already configured: `levels_0601_0650.json` already sets `"level_tutorial"` on `L601` and `L611`.)*
- **`SHIFTING_HEX` Ring Overlap & Shift Alignment Fix (`LV 78` Report, `14` JSON Levels `23, 28, 32, 36, 42, 46, 53, 59, 65, 72, 78, 84, 90, 96`):** Extracted pure Kotlin `BubbleMotionState.kt` and wired it into `Bubble.kt` so `applyShift()` anchors to `ringToY` instead of the temporary animated `fromY`, `finishPending()` settles ring state **before** shift state (preventing queued shifts from being overwritten), `startRing()` clears/settles prior motion before capturing targets, `setBubbleColor(BLANK)` calls `finishPendingShift()`, and `setPosition()` clears stale animations. Updated `BubbleSystem.popFloater()` to compute ring positions from logical grid coordinates (`cellX(mRow, mCol)`, `(mRow - mRoot) * gridHeight + gravityOffset`) and pass explicit targets to `animateRingMove()`. Added `BubbleMotionStateTest.kt` (`7` tests).
- **Full Gameplay Mutation & Interaction Audit Fixes (`#1`–`#6`):**
  1. **Checkpoint Shrink Dangling Edges (`BubbleSystem.kt`):** Cleared `mEdges[4]` and `mEdges[5]` on the new bottom row inside `restoreCheckpoint()` before pooling removed rows so future `addRow()` calls never cross-link unrelated rows.
  2. **Booster Ceiling Detonation (`ColorBubble.kt`, `BombBubble.kt`, `BubbleSystem.kt`):** Added `BubbleSystem.nearestCellForBooster()` and overrode `onBubbleReachCeiling()` in `ColorBubble` and `BombBubble` so boosters shot up open lanes to the ceiling detonate instead of silently consuming `-1` booster.
  3. **Large Bubble Restore Offsets & Layer Idempotency (`Bubble.kt`, `LargeItemBubble.kt`, `LargeObstacleBubble.kt`):** Made `Bubble.setPosition()` `open`, tracked `visualOffsetApplied` across `setPosition()` / `onStart()` / `popLargeItem()` / `popLargeObstacle()` so checkpoint restores preserve exact visual/collision offsets, restored `mScale = 1.05f` on live `LargeObstacleBubble`, and guarded `mLayer--`/`mLayer++` transitions on `restoreCheckpoint()`.
  4. **`double_shooter` Follow-Up Guard (`GameController.kt`, `BasicBubble.kt`):** Added `GameController.shouldBlockFollowUp` (`isFinishing || awaitingMoves || mBubbleSystem.bombFailed || timerExpiryPending`) so queued follow-up shots stop firing during loss/bomb-fail/timer-expiry transitions.
  5. **`SPREADING_SAP` Cluster Fallback Masking (`BubbleSystem.kt`):** Masked `hasSap` cells to `BubbleColor.BLANK` inside `getCollidedBubble()`'s `matchingClusterAttachTarget()` call (matching `addCollidedBubble` and `addCeilingBubble`). Added regression test in `BubbleResolutionTest.kt`.
  6. **Booster Guard on Bomb/Balance Failure (`GameController.kt`):** Added `!boosterManager.isShotPendingOrInFlight` to the `balanceFailed || mBubbleSystem.bombFailed` trigger so in-flight boosters resolve consistently with timer, blocked, and checkpoint checks.
- **Blind-Spot Audit Polish (`ComboCounter` & Low-End `BonusSystem`):** Updated `ComboCounter.kt` to reset combo state instead of calling `removeFromGame()` on recoverable `GAME_OVER` (so combo banners & Daily Mission credit stay alive after extra-move/extra-time recovery), and updated `BonusSystem.kt` / `BonusBubble.kt` to share at most one firework `ParticleSystem` pool per `BubbleColor` (`fireworkBurstCount × 2` capacity) instead of allocating a full particle pool per leftover shot on win.
- **Production Readiness Audit Fixes (`dev_audit` → `dev`, `56f18eb`):**
  - Fixed `UserProfileRepository.kt` pending level-result retry overwrite race (`drainPendingRetriesOnExecutor(includeLevelResults)` + delta-merge guard).
  - Moved all `34` `>= 1 MP` WebP drawables to `res/drawable-nodpi/` to prevent `3×–4×` density upscaling on `xxhdpi`/`xxxhdpi`, switched `MapScreen.kt` backgrounds to `SampledImage(..., useRgb565 = true)`, and added `inScaled = false` to `GameScreen.kt` monkey sprite decodes.
  - Raised `ShopNativeAd.kt` CTA `minHeight` from `38dp` to `48dp`, wired `MainActivity.refreshAudioFocus()` in `MonkeyPopNavHost.kt` to release/skip audio focus when muted, eased `L182` (`16 → 18` moves) in `app/levels/levels_0151_0200.json`, and added `ProductionReadinessStressTest.kt`.
- **Verified (local):** **`234/234` unit tests passed** (`58` suites, `0` failed, `0` skipped, `0` hard level errors, `0` floating bubbles, `0` exact duplicates).

### `v1.0.0.15` (`versionCode 15`) — Internal Testing

- **JSON-Only Level Catalog (`600` verified levels — No `data.xml`):** Updated `app/level-index.gradle` to read strictly from `app/levels/*.json` (excluding `data.xml`/`data copy.xml` from app assets) and set `UserProfileEntity.TOTAL_LEVELS = GeneratedLevelCatalog.COUNT` (`600`), removing the endless `GeneratedLevels` fallback.
- **Final Level Flow & Auto-Expansion:** Beating the final level plays the interstitial ad normally, displays **`"More levels coming soon!"`** with a **`Done`** button (instead of `Next ▶`), and stops auto-opening on the Map once cleared. Kept `MAX_STORED_LEVEL` in `PackedProgress` for legacy `601+` saves, and added `LevelProgressDao.maxLevel()` so future JSON level additions automatically unlock on launch with zero code changes.
- **Daily Missions UI/UX Polish:** Removed green styling from claimed **`Done`** rows, pills, left check badges, top 5-dot bar, and legend dot in `DailyMissionsDialog.kt` — claimed items now recede as flat muted warm-stone chips/parchment cards (`#DDD2BE`/`#EFE6D5`), leaving the glossy green 3D button exclusively for actionable **`CLAIM` / `OPEN`** buttons.
- **Share / Challenge Link:** Added `ShareChallenge.kt` (native `ACTION_SEND` share sheet with Play Store link) + circular orange vector **Share** buttons (`JungleShareIcon`) on both the **Win** dialog (`[Home] [Share] [Next ▶]`) and **Profile** dialog (`[Medals] [Scores] [Share]`).
- **Release Test Stability:** Updated `AnalyticsTrackerTest` to verify variant-appropriate defaults (`!BuildConfig.DEBUG`) so `./gradlew build` (`testReleaseUnitTest`) passes cleanly alongside debug tests.
- **Crashlytics Auto-Gating & Live QA:** Added automatic `CRASHLYTICS_ENABLED` + `firebase_crashlytics_collection_enabled` manifest placeholder gating (**OFF in `debug`**, **ON in `release`**, matching `ADS_ENABLED`/`ANALYTICS_ENABLED`) in `app/build.gradle`, `AndroidManifest.xml`, `CrashReporter.kt`, and `MonkeyPopApplication.kt` so Android Studio Live Edit crashes never pollute Crashlytics. Audited Crashlytics (`0` production issues; all 4 entries were debug Live Edit noise), verified Firebase Analytics funnel (`5,020` events across `82` users; core lifecycle/gameplay/tutorial/wheel/cloud events healthy), added matching `ad_requested` logging in `BannerAd.kt`/`ShopNativeAd.kt`, added `android:appCategory="game"`, and verified AdMob UMP GDPR live (`Monkey Pop GDPR` published, *Maximize message coverage* ON, `IABTCF_CmpSdkID=300`, `0` `code=3` spam).
- **Play Store ASO (5 Locales Uploaded):** Updated all 5 localized store listings (`en-US`, `es-419`, `hi-IN`, `id`, `pt-BR`; renamed `id-ID` → `id`) to `600+` levels, `42` achievements, `3` leaderboards, and Daily Missions, validated `15/15` character limits, removed the `24s` preview video item, and committed **text-only** directly to Play Console (`edit 09268978195145877938`, graphics untouched).
- **Play Build Device QA (`#4`):** Verified **Combo Juice**, **Near-Miss `"Almost There!"`**, **In-App Review**, **Win Bonus `2×` Ad**, and **corner shot attachment** — all 5 passed on real device.
- **Performance & UI/UX Polish (`#18`, `#25`, `#32`, `#33`, `#35`):** Memoized `MapScreen` level-node lambdas, added debug-only `StrictMode` (thread & VM checks, `penaltyLog()`), added armed-booster hint pill (`"Aim & shoot · Tap booster to cancel"`), added empty/locked booster shake + haptic + Toast feedback, and upgraded low-move (`<= 3`) coral-red warning contrast + pulse on Day/Night themes.
- **Animations & Game Feel (`#36–#40`, `#44`):** Added aim-line dot shimmer, `140ms` swap-bubble curved arc, `90ms` wall-bounce squash-and-stretch, `120ms` neighbor snap ripple, and `220ms` staggered level-intro drop-in — all gated by `reducedMotionEnabled` (synced through `GameHudState`).
- **Analytics & Edge-Case Hardening (`#46`, `#50`):** Added `share_clicked` Firebase event on Win & Profile Share buttons (`source = win_dialog / profile_dialog`), added final-level (`600`) cap/replay + blank/oversized checkpoint unit tests, and guarded empty payloads in `GameAttemptCheckpointCodec.decode()`.
- **Verified (local):** `GeneratedLevelCatalog.COUNT = 600`, only `levels.mpidx` packaged, **`205` unit tests passed (`0` failed)**, `assembleDebug` succeeded, and live device checks passed on `RZCW217QQZH`.

<details>
<summary><strong>v1.0.0.14</strong> — Daily Missions, Map/HUD Refresh & Level 67 Fix</summary>

- **Daily Missions & Cloud Save:** Added Daily Missions dialog with 5 daily goals, `5/5` Bonus Chest (unlocks after claiming all 5), green jungle UI polish, and **Room `v11` + HMAC + Play Games Cloud Save** persistence.
- **Map Artwork & HUD:** Upgraded Day/Night fullscreen wide-road maps, pinned 5 matching wooden HUD booths (`Wheel`, `Shop`, `Missions`, `Leaderboard`, `Daily Login`), and refreshed the top-right banana coin pill.
- **Critical Gameplay Fix (`v1.0.0.13` family QA):** Fixed **Level 67** and all **7** `rising_tide` levels (`38, 40, 67, 80, 86, 92, 99` + generated templates) where `mRoot--` drifted against `shift(gridHeight * 0.35f)` and hid remaining bubbles above the ceiling; fixed `Bubble.shiftBubble()` to accumulate same-frame shift distances and stopped `SHIFTING_HEX` ring clears from snapping `mY` to `0f`.
- **Verified & Published:** **`202` unit tests passed (`0` failed)**; R8 release AAB (`26M`) published to Google Play **Internal Testing** (`COMPLETED`, commit `a0dc38a`).

</details>

<details>
<summary><strong>v1.0.0.13</strong> — 3 Leaderboards, 42 Medals, In-App Updates & What's New</summary>

- **Play Games Services:** Added **3 live leaderboards** (`Highest Level`, `Total Stars`, `3-Star Levels`) with custom `512×512` icons + **42 published achievements** (`1,175 / 2,000 pts`). Added Map **Trophy** button, Profile **Medals / Scores / Next Star Badge** UI, and multi-leaderboard picker.
- **In-App Updates & What's New:** Added Google Play Flexible Updates (`app-update-ktx:2.1.0`) with custom `v1.0.0.13 → v1.0.0.14` pill + slim background download banner, plus one-time **What's New** dialog on upgrade (silent for fresh installs) and **Settings → Help → What's New** entry.
- **Levels & Polish:** Split `L1–L600` into chunked JSONs under `app/levels/`, balanced **Level 601**, and smoothed shifting-ring & floater bubble pops.
- **Verified & Published:** **`197` unit tests passed (`0` failed)**; R8 release AAB (`25M`) published to Google Play **Internal Testing** (`COMPLETED`); verified on Samsung S23 (`RZCW217QQZH`).

</details>

<details>
<summary><strong>v1.0.0.12</strong> — L1–L600, Ice Shell, Honey Sap, Settings 2×2, Smart Reminders & ASO</summary>

- **Levels `L1–L600`:** Opening variety curve + `ICE_SHELL` (`L1–L100`), `SPREADING_SAP` honey chapter (`L125–L150`), `ticking_bomb` & `chameleon` (`L301–L500`), and **Timber Fortress** (`L501–L600`) with small/large wood beams & locked mixes.
- **UI & Feel:** 3-tab Settings with 2×2 card grid (`Music`/`Sound`, `Haptics`/`Reminders`), `★ Rate MonkeyPop` (In-App Review API), standardized button colors, combo/cascade juice, near-miss `"Almost There!"` save flow, Win Bonus **2× Ad**, Day/Night splash/loading screens, `.m4a` audio compression.
- **Growth & ASO:** `WorkManager` smart notifications with quiet hours (`22:00–07:59`), 5 localized Play Store listings, feature graphic, and 6 story screenshots.
- **Fixes:** ~10% board scaling, top-edge/corner shot attachment, Map bottom ad gap, `PB` → `Best` HUD rename.
- **Verified:** `182` unit tests passed (`0` failed).

</details>

<details>
<summary><strong>v1.0.0.11</strong> — GPP Internal Testing, Cloud Restore & Checkpoint Polish</summary>

- Fixed repeated Play Games sign-in dialog on cold start, eliminated 1s initial-board flash on checkpoint resume, fixed Map paging after milestone clears, hardened cloud restore conflict handling, and moved `Cloud Sign-In` retry pill to `BottomStart`.
- Added **Gradle Play Publisher (`3.13.0`)** locked to the `internal` track.
- **Verified:** `135` unit tests passed (`0` failed); verified live on Samsung S23 (`v1.0.0.10 → v1.0.0.11`).

</details>

<details>
<summary><strong>v1.0.0.10</strong> — AdMob Release Config, Firebase Analytics, Daily Wheel & WebP</summary>

- Added release/debug ad isolation, UMP consent, zero-PII Firebase Analytics (Consent Mode v2), Daily Wheel midnight resets (`1` free + `5` ad spins/day), Room schema **`10`** (`MIGRATION_9_10`), and WebP conversion of 111 drawables (`-86.4%` drawable size; AAB `41 MB → 30 MB`).
- **Verified:** `131` unit tests passed (`0` failed).

</details>

<details>
<summary><strong>v1.0.0.9</strong> — Encrypted Checkpoints, Economy Hardening & Accessibility</summary>

- Added settled-turn encrypted checkpoints, hardened economy/recovery receipts, offline attempt/accuracy metrics, and reduced-motion/color-label support.
- **Verified:** `99` unit tests + `10` connected tests passed.

</details>

<details>
<summary><strong>v1.0.0.8</strong> — Expansion to 2,230 Authored Levels</summary>

- Expanded catalog through `L2,230` (Drop Rescue, Locked, Obstacle, Mixed, Timed, Shifting Hex, Blackout Shots, Magnet Zones, Gravity Flip, Color Chain, Portal Pair, Moving Gate, Bubble Shield, Echo Shot, Decoy Bubbles, Key Collection, Double Shooter, Balance Scales, and Moving Launcher).

</details>
