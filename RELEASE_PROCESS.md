# MonkeyPop Release Process (Locked Standard)

Every MonkeyPop release **must** follow this exact 6-step workflow and branch strategy.

## Branch Strategy

| Branch | Purpose |
| --- | --- |
| `dev` | Active workspace where all new levels, features, and bug fixes are built and committed |
| `release/<versionName>` | Clean, immutable backup snapshot of each shipped release (e.g., `release/1.0.0.13`, `release/1.0.0.14`) |
| `master` | Always fast-forwarded to match the latest released `release/<versionName>` branch |

---

## Mandatory Step-by-Step Workflow

### 1. Do all new work on `dev`
- Ensure you are on `dev` (`git checkout dev`) for all new levels, features, and bug fixes.

### 2. Bump version in [`app/build.gradle`](app/build.gradle)
- `versionCode <N>` (increment by 1)
- `versionName "1.0.0.<N>"`

### 3. Update release notes (2 places) + [`README.md`](README.md)
1. **In-app What's New popup:** add a `<N> to listOf(...)` entry in `ReleaseNotesCatalog` inside [`WhatsNewManager.kt`](app/src/main/java/com/ravlal/monkeypop/services/update/WhatsNewManager.kt).
2. **Play Store Internal Testing notes:** update [`internal.txt`](app/src/main/play/release-notes/en-US/internal.txt) (**must be ≤ 500 characters**).
   ```sh
   wc -m app/src/main/play/release-notes/en-US/internal.txt
   ```
3. **Documentation:** update [`README.md`](README.md) with `v1.0.0.<N>` changes (version badge, **At a Glance** table, and **Release History**).

### 4. Run unit tests
```sh
./gradlew :app:testDebugUnitTest
```
All tests must pass before publishing.

### 5. Publish to Google Play Internal Testing
```sh
./gradlew :app:publishReleaseBundle
```
- Uses `com.github.triplet.play` (`track = internal`, `releaseStatus = COMPLETED`, `defaultToAppBundles = true`).
- **Post-publish smoke check:** once live on Internal Testing, open the existing Play-installed previous version (`v1.0.0.<N-1>`) and verify the new **`v1.0.0.<N-1> → v1.0.0.<N>`** In-App Update dialog appears.

### 6. Commit, branch, merge & push
1. Commit `v1.0.0.<N>` on `dev`.
2. Create `release/1.0.0.<N>` from `dev`.
3. Fast-forward `master` from `release/1.0.0.<N>`.
4. Push `dev`, `release/1.0.0.<N>`, and `master` to `origin`.
5. Return to `dev` for future work.

```sh
git checkout dev
git commit -m "Release v1.0.0.<N>: <short summary>"
git checkout -b release/1.0.0.<N>
git checkout master
git merge --ff-only release/1.0.0.<N>
git push origin dev release/1.0.0.<N> master
git checkout dev
```

> Never commit signing keys or credentials (`keystore.properties`, `monkeypop.jks`, `play-service-account.json`) — keep them git-ignored.

---

## Copy-Paste Example: `v1.0.0.14`

1. Do all new work on `dev` (levels, features, bug fixes).
2. Bump version in [`app/build.gradle`](app/build.gradle):
   - `versionCode 14`
   - `versionName "1.0.0.14"`
3. Update release notes:
   - In-app popup: add `14 to listOf(...)` in `ReleaseNotesCatalog` ([`WhatsNewManager.kt`](app/src/main/java/com/ravlal/monkeypop/services/update/WhatsNewManager.kt))
   - Play Store notes: update [`internal.txt`](app/src/main/play/release-notes/en-US/internal.txt) (`≤ 500` chars)
   - Update [`README.md`](README.md) with `v1.0.0.14` changes
4. Test:
   ```sh
   ./gradlew :app:testDebugUnitTest
   ```
5. Publish to Internal Testing:
   ```sh
   ./gradlew :app:publishReleaseBundle
   ```
   Once live, open the existing Play-installed `v13` app and confirm the **`v1.0.0.13 → v1.0.0.14`** update dialog.
6. Commit, branch, merge & push:
   ```sh
   git checkout dev
   git commit -m "Release v1.0.0.14: <short summary>"
   git checkout -b release/1.0.0.14
   git checkout master
   git merge --ff-only release/1.0.0.14
   git push origin dev release/1.0.0.14 master
   git checkout dev
   ```

That keeps `release/1.0.0.13` as a clean backup snapshot of `v13`, `dev` as the active workspace, and `master` always matching the latest release.
