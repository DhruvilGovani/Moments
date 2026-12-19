<p align="center">
  <img src="assets/icon.jpg" width="96" alt="Moments App Icon" />
</p>

<h1 align="center">Moments</h1>

<p align="center">
  An open-source, offline-first Android album viewer inspired by a living <strong>botanical creeper vine</strong>.<br />
  Your photos and videos branch alternately along a scroll-growing stem, paired with warm archival typography, subtle ambient particles, and calm, private local storage.
</p>

---

## Screenshots

| Paper Light Timeline | Night Garden Mode | Herbarium (All Albums) | Garden Preferences |
| :---: | :---: | :---: | :---: |
| <img src="assets/timeline-light.jpg" width="210" alt="Moments Paper Light Timeline" /> | <img src="assets/timeline-dark.jpg" width="210" alt="Moments Night Garden Mode" /> | <img src="assets/herbarium-dark.jpg" width="210" alt="Moments Herbarium Album Grid" /> | <img src="assets/settings-light.jpg" width="210" alt="Moments Garden Preferences" /> |

---

## Features

- **Living Creeper Vine Timeline** — Alternating photo and video cards grow along a live scroll-driven `Canvas` stem with sprouting leaves and a pulsing scrubber bud.
- **Smart Uncrop Focus** — Scrubber-focused items smoothly expand to their natural aspect ratio (and reveal your handwritten note) without jarring scroll lag or flicker.
- **Photo & Video Support** — Multi-select unlimited photos and videos with automatic EXIF / `MediaStore` date & timestamp reading, video frame thumbnails, inline muted/unmuted auto-play previews, and a fullscreen lightbox viewer with zoom, swipe, edit, and delete.
- **Herbarium (All Albums)** — Two-column pressed-album grid with elongated covers, custom drag-and-pinch cover area cropping, active card color fill (Forest green in light mode, Gold leaf in dark mode), **pencil button to edit**, and **long-press + drag to rearrange** (persisted in Room).
- **Mica Glass Navigation Pill** — Translucent Windows 11–style Mica glass pill powered by Haze with a stacked mini album-cover switcher (or hide it completely for a standalone floating Herbarium button).
- **Two Hand-Crafted Themes** — **Paper Light** (warm archival paper with soft sunlight dust & petals) and **Night Garden** (deep forest dark mode with floating golden fireflies).
- **Editable & Hideable Text Boxes** — Tap inline metadata boxes to edit them, or toggle *Show Hidden & Edit Boxes* to hide/unhide individual elements and reclaim layout space.
- **Garden Preferences & More Options** — Clean two-page settings dialog with *Reverse Vine Order*, *Hide Android Nav Bar*, *Hide Moment Titles*, *Disable Nav Pill*, *Disable Fireflies & Feathers*, *Preview Videos Muted*, *Auto-Play Videos*, and *Always Expand Media*.
- **Left-Aligned Mini Creeper About Screen** — Shows live device garden stats, open-source credits, a long-pressable version chip that copies build diagnostics, and a 5-tap `Spa` emblem Easter egg.
- **Update-Safe Local Persistence** — Explicit Room migrations preserve your albums, order, cover crops, and notes across APK updates.

---

## Privacy

Moments is **100% offline** by design:
- Zero telemetry, analytics, or crash tracking
- Zero automatic geolocation or background uploads
- All albums, metadata, and preferences stay strictly on your device

---

## Tech Stack

- **Kotlin** & **Jetpack Compose** (Material 3, edge-to-edge)
- **Bundled Typography** — Cormorant Garamond, Caveat, and Plus Jakarta Sans (offline variable fonts)
- **Room** — Local database with explicit schema migrations
- **Coil** (`coil-compose`, `coil-video`) — Async image & video frame decoding
- **Media3 ExoPlayer** (`TextureView`) — Clipped inline and fullscreen video playback
- **Haze (`1.1.1`)** — Real-time backdrop blur for Mica glass controls
- **AndroidX ExifInterface** — EXIF date & orientation reading

---

## Building the APK

### GitHub Actions (Recommended)
This repository ships with [`.github/workflows/android-apk.yml`](.github/workflows/android-apk.yml):
1. Push or upload the project to GitHub.
2. Open the **Actions** tab and run the **Android APK** workflow (or push to `main`).
3. Download the signed, updatable `Moments.apk` artifact (`moments-debug.keystore` is cached across runs so updates install cleanly over older builds). Publishing a GitHub Release also builds and attaches `Moments.apk` automatically.

### Local Build
Open the project in Android Studio (AGP / JDK 17, `minSdk 26`, `compileSdk 35`) or run:

```bash
./gradlew assembleDebug
```

---

## Developer

**Dhruvil Govani** (Sole Developer)

- GitHub: [DhruvilGovani](https://github.com/DhruvilGovani)
- Instagram: [@pvtt_dhruvil](https://instagram.com/pvtt_dhruvil)
- Telegram: [@DhruvilGovani](https://t.me/DhruvilGovani)

---

## License

MIT License — see [LICENSE](LICENSE).

---

<p align="center"><em>Made with love.</em></p>
