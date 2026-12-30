# MonkeyPop Release Process (Locked Standard)

Every MonkeyPop release **must** follow this exact 7-step workflow and branch strategy.

## Branch Strategy

| Branch | Purpose |
| --- | --- |
| `dev` | Active workspace where all new levels, features, and bug fixes are built and committed |
| `dev_audit` | Pre-release quality audit branch (keeps its own audit `README.md` & `PRODUCTION_READINESS_AUDIT.md` — never mixed into `dev` or `master`) |
| `release/<versionName>` | Clean, immutable backup snapshot of each shipped release (e.g., `release/1.0.0.15`, `release/1.0.0.16`) |
| `master` | Always fast-forwarded to match the latest verified `release/<versionName>` branch |

---

## Mandatory 7-Step Workflow

### 1. Work & test on `dev`
- Ensure you are on `dev` (`git checkout dev`) for all new levels, features, and bug fixes.

### 2. Merge `dev` → `dev_audit`
- Merge `dev` into `dev_audit` before each release audit.
- **Keep `dev_audit`'s separate audit `README.md` untouched** (never overwrite it with `dev`'s regular `README.md`).

### 3. Audit & fix on `dev_audit`
- Run full quality/production-readiness audits and apply fixes on `dev_audit`.
- Log findings and fixes in `dev_audit`'s own `README.md` and `PRODUCTION_READINESS_AUDIT.md`.
- Verify unit tests and release build (`./gradlew :app:testDebugUnitTest :app:assembleRelease --no-daemon --console=plain`).

### 4. Copy fixes back to `dev`
- Cherry-pick or copy **only** code, level, asset, and test fixes (`app/`) from `dev_audit` back to `dev`.
- **Keep `dev`'s regular `README.md`** and **do not** copy `PRODUCTION_READINESS_AUDIT.md` onto `dev` or `master`.
- Push `origin/dev`.

### 5. Bump version, update notes, test & publish to Internal Testing (on `dev`)
1. Bump version in [`app/build.gradle`](app/build.gradle):
   - `versionCode <N>` (increment by 1)
   - `versionName "1.0.0.<N>"`
2. Update release notes in **both** places:
   - **In-app What's New popup:** add a `<N> to listOf(...)` entry in `ReleaseNotesCatalog` inside [`WhatsNewManager.kt`](app/src/main/java/com/ravlal/monkeypop/services/update/WhatsNewManager.kt).
   - **Play Store Internal Testing notes:** update [`internal.txt`](app/src/main/play/release-notes/en-US/internal.txt) (**must be ≤ 500 characters**).
     ```sh
     wc -m app/src/main/play/release-notes/en-US/internal.txt
     ```
3. Update [`README.md`](README.md) on `dev` with `v1.0.0.<N>` changes and verified test count.
4. Run unit tests:
   ```sh
   ./gradlew :app:testDebugUnitTest --no-daemon --console=plain
   ```
5. Publish signed R8 AAB directly to Google Play **Internal Testing**:
   ```sh
   ./gradlew :app:publishReleaseBundle --no-daemon --console=plain
   ```
   - Uses `com.github.triplet.play` (`track = internal`, `releaseStatus = COMPLETED`, `defaultToAppBundles = true`).
6. Commit only the release files on `dev` and push `origin/dev`.
7. **Test on real device:** install from Play Internal Testing and verify no issues (including the **`v1.0.0.<N-1> → v1.0.0.<N>`** In-App Update dialog).

> Never commit signing keys, passwords, or `play-service-account.json` (`keystore.properties`, `monkeypop.jks`, `play-service-account.json` are git-ignored). Also leave local `.idea/*` files and untracked planning docs untouched unless explicitly intended.

### 6. Create & push release snapshot (after QA passes)
```sh
git checkout dev
git branch release/1.0.0.<N> dev
git push -u origin release/1.0.0.<N>
```

### 7. Fast-forward `master` & return to `dev`
```sh
git fetch origin master release/1.0.0.<N>
git checkout master
git merge --ff-only release/1.0.0.<N>
git push origin master
git checkout dev
```

That keeps `dev_audit` isolated with its own audit docs, `release/1.0.0.<N>` as a clean immutable snapshot, `master` matching the latest verified release, and `dev` ready for the next version (`v1.0.0.<N+1>`).

---

## Quick Checklist Before Every Build
- [ ] On `dev`, all `dev_audit` `app/` fixes copied over (regular `README.md` kept)
- [ ] `versionCode` and `versionName` bumped in `app/build.gradle`
- [ ] `ReleaseNotesCatalog` updated in `WhatsNewManager.kt`
- [ ] `internal.txt` updated (`<= 500` chars)
- [ ] `README.md` updated on `dev`
- [ ] `:app:testDebugUnitTest` passes (`0` failures)
- [ ] `:app:publishReleaseBundle` succeeds on `internal` track
- [ ] Committed & pushed to `origin/dev`
- [ ] Tested on Internal Testing — no issues
- [ ] `release/1.0.0.<N>` created from `dev` & pushed
- [ ] `master` fast-forwarded from `release/1.0.0.<N>` & pushed
