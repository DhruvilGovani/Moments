# AGENTS.md — Moments

Guide for any AI agent working on **Moments** (`com.moments.app`). Check the repo itself for the tech stack, dependencies, folder structure, and current code — this file covers **how I work**, **rules**, **what's already decided**, and **gotchas not to regress**.

---

## 1. How I Work & How to Talk to Me

- **I'm a vibe coder.** Keep responses plain, simple, and direct — skip fluff, long preambles, and technical jargon.
- **After edits, keep your summary short and structured like this:**
  - **What changed / fixed:** plain summary of what was added, changed, or whether the bug was solved.
  - **What caused it:** *(bugs only)* brief, plain-English reason.
  - **How to verify:** small bullet pointers on how I can check the changes on my phone/app.
  - **Heads up / advice:** anything to watch out for later, plus optional UI/feature advice.
- **Visual & reference-driven:** I frequently share screenshots, screen recordings, or reference UIs. Study them closely and match layout, spacing, proportions, colors, typography, and motion feel accurately.
- **Iterative & fast:** I often send compact batches of 2–4 UI/feature tweaks at a time. Execute them cleanly together.
- **Network drops:** If I simply say **"continue"**, pick up immediately from the exact step where you left off.
- **When I use `/grill-me` or `/plan`:** Ask focused questions before writing code (multiple at a time is fine, with a `(Recommended)` option first).
- **When I ask for ideas or options** (e.g., architecture, online sync, redesigns): explain the options first and **do NOT start coding** until I give the green light.

---

## 2. GitHub & Delivery Workflow

- **Commit directly to GitHub `main` branch** once changes are made and verified — keep it chill, clean, and concise with clear commit messages.
- **Never rename existing files in `assets/`** unless I explicitly ask — replace them in place so README/store links stay intact.
- **Keep version locked at `v1.1`** (in `app/build.gradle.kts`, `MomentDialogs.kt` footer, and `AboutScreen.kt` fallback). Only bump the version when I explicitly ask, ask for a changelog/new README, or prep a release.

---

## 3. Engineering, UI & Privacy Rules

- **Performance first:** Never sacrifice smoothness for visuals. Drive vine/particle animations in the draw phase (`Canvas`), avoid per-frame allocations, debounce scroll focus, and keep file/crypto I/O off the main thread.
- **Motion & polish:** Punchy, springy/jellyish interactions, clean typography, zero typos, and consistent spacing.
- **100% offline & private:** Never add telemetry, analytics, crash tracking, automatic geolocation, or background uploads.
- **Never wipe user albums on update:** Never use `.fallbackToDestructiveMigration()` in Room. Always write an explicit `Migration` when changing database entities so updating the APK keeps all albums, photos, videos, order, cover crops, and notes intact.
- **Before every commit/handoff, verify:**
  - Balanced delimiters (`{}`, `()`, `[]`) with string-aware comment handling.
  - Zero duplicate imports and no missing imports (especially `.dp`, `.sp`, `Icons.Rounded.*`, custom helpers).
  - Matching callback parameters across `MainActivity.kt`, `MomentsScreen.kt`, and dialogs.
  - Clearly state if the current environment has no Android SDK / Gradle compiler (APKs compile on GitHub Actions).

---

## 4. Project Identity, Store & CI Notes

- **App Name:** Moments
- **Package Name (`applicationId`):** `com.moments.app` *(all lowercase `m` — case-sensitive for Android & Orion)*
- **Current Version:** `v1.1` (`versionCode` auto-increments via GitHub Actions `run_number`)
- **Sole Developer:** Dhruvil Govani — GitHub: `DhruvilGovani/Moments` • Instagram: `@pvtt_dhruvil` • Telegram: `@DhruvilGovani`
- **Orion Store Listing:** package `com.moments.app`, release keyword `apk` (matches `Moments.apk`), icon `assets/icon.svg` on `main`.
- **Updatable APK signing:** `.github/workflows/android-apk.yml` caches `app/moments-debug.keystore` (`moments-debug-keystore-v2`) and auto-attaches `Moments.apk` on published GitHub Releases (`gh release upload --clobber`). Don't break the keystore cache key or APK updates will fail to install over older builds.

---

## 5. Key Decisions & Removed Stuff

- **Zero demo data** on fresh install (clean empty-garden state after first DB emit).
- **Privacy-first Private Albums Vault:** Importing into a Private Album copies & encrypts photos/videos locally inside Moments so originals can be deleted or re-hidden in Google Photos without disappearing. **No `FLAG_SECURE`** (screenshots stay allowed — privacy job, not high-security). Auto-locks on background (`ON_STOP`) or exiting Private Herbarium. `AboutScreen` stats never include private album counts.
- **Herbarium controls:** Elongated cover cards with custom drag-and-pinch crop, active color fill (`Forest` light / `GoldLeaf` dark, no white border or tick), **pencil icon to edit**, and **long-press + drag to reorder**.
- **2-page fixed-height Settings (`436.dp`):** *Garden Preferences* (5 rows, tagline beside `Done`, no eyebrow) + *More Options* (scrollable toggles including *Enable Private Albums*).
- **About screen:** Left-aligned mini creeper following dark/light mode automatically (no top-right toggle), 5× tap launcher icon Easter egg, long-press version chip to copy build info.
- **Removed / Reverted:**
  - `index.html` prototype removed so GitHub Languages stays pure Kotlin.
  - Earlier Firebase/Cloudinary server sync code was fully reverted — do not re-add.
- **Shared Albums (both steps done):**
  - *Step 1:* Offline `.moments` ZIP export/import (full quality + >100 MB warning, Private warning + receiver chooses Normal/Private, Share Sheet + Save File + open `.moments` files directly).
  - *Step 2:* Pure Google Drive (BYO-15GB, zero Firebase) live two-way sync via Drive link + QR code (`moments://join?folder=...`), member-only Drive permissions, conflict-free per-moment JSON under `_moments/`, themed **Members** menu on shared albums, and **Gardener** (folder owner) add/kick controls. Each uploader's photos/videos count against their own 15 GB Drive. `INTERNET` permission is strictly for user-initiated Drive sync (zero telemetry/background uploads).

---

## 6. Known Gotchas (Do Not Regress)

- **Dark mode text turning black:** Always wrap full screens in `Surface(color = bgColor, contentColor = MaterialTheme.colorScheme.onBackground)` — plain `Box(background)` does not set `LocalContentColor`.
- **Octagon/hexagon inside circular buttons:** `shadowElevation` / `Modifier.shadow(..., CircleShape)` bleeds polygonal shadows through translucent fills on Android Skia. Keep `shadowElevation = 0.dp` on translucent circular buttons and Mica pills.
- **Haze API:** Use `.haze(state)` and `.hazeChild(state, style)` — NOT `hazeSource` / `hazeEffect`.
- **Fullscreen Lightbox clipping & overlapping buttons:** Keep `LightboxOverlay` as an in-activity `Box` with `BackHandler` (a separate `Dialog` loses edge-to-edge insets), and use fixed `38.dp` `Box` buttons (M3 `IconButton` forces a `48.dp` min size).
- **Scrubber "expanding war" oscillation:** Keep `settledFocusedIndex` debounced on scroll idle (~90ms rest delay).
- **0.5s "empty garden" flash on launch:** Keep `isLoading = true` until Room emits its first value.
- **App icon turning gold in dark mode:** In `AboutScreen.kt`, use fixed `MomentsPalette.Forest` (`#2D4739`) + untinted `Image(painterResource(R.drawable.ic_launcher_foreground))` scaled `1.5f` — NOT `MaterialTheme.colorScheme.primary` / `onPrimary`.
- **Photo Picker triggering Private Vault auto-lock:** System Photo Picker fires `ON_STOP`; keep `suppressAutoLockForPicker()` wired before every picker launch so adding private media/covers doesn't lock you out.
- **Lifecycle observer:** Observe `this@MainActivity.lifecycle` directly in `MainActivity.kt` (no `lifecycle-runtime-compose` dependency).
- **Fonts:** Never replace bundled TTFs in `res/font/` with unverified downloadable Google Fonts certs.
