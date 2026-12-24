# Monkey Pop

## v1.0.0.8

Monkey Pop is an Android bubble shooter with **2,230 authored levels**. Later level numbers use deterministic generation. The level definitions are in [`app/src/main/assets/data.xml`](app/src/main/assets/data.xml).

| Levels | Count | Level types |
|---|---:|---|
| 1–100 | 100 | Pop |
| 101–150 | 50 | Collect |
| 151–300 | 150 | Pop, Collect |
| 301–600 | 300 | Drop Rescue, Locked, Obstacle |
| 601–750 | 150 | Mixed |
| 751–850 | 100 | Timed |
| 851–1,000 | 150 | Pop, Collect, Drop Rescue, Locked, Obstacle, Mixed, Timed |
| 1,001–1,200 | 200 | Classic types, Shifting Hex, Blackout Shots, Magnet Zones |
| 1,201–1,725 | 525 | Shifting Hex, Blackout Shots, Magnet Zones |
| 1,726–1,845 | 120 | Gravity Flip, Color Chain, Portal Pair, Moving Gate, Bubble Shield, Echo Shot, Decoy Bubbles |
| 1,846–1,945 | 100 | Decoy Bubbles + Moving Gate + Timer |
| 1,946–2,000 | 55 | Magnet Zones, Collect + Moving Gate + Timer |
| 2,001–2,020 | 20 | Key Collection |
| 2,021–2,080 | 60 | Double Shooter |
| 2,081–2,110 | 30 | Balance the Scales |
| 2,111–2,140 | 30 | Moving Launcher |
| 2,141–2,160 | 20 | Moving Launcher + Balance |
| 2,161–2,200 | 40 | Double Shooter + Balance |
| 2,201–2,230 | 30 | Moving Launcher + Double Shooter + Balance |

**Testing:** Debug builds unlock every map level. Tap the level range to jump to any level. Playing a future level for testing does not advance saved progress. Release builds use normal progression.

**Build:** Open the project in Android Studio or run `./gradlew :app:assembleDebug`. Package ID is `com.ravlal.monkeypop`. Minimum Android API is 24.
