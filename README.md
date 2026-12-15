# Moments

An open-source Android album viewer inspired by a living **creeper vine** — where your photo albums branch organically along a central winding stem, paired with dates and places across the vine.

## Project Roadmap

1. **Phase 1 — Interactive HTML5 Prototype (`/prototype`)** *(Current)*
   - Mobile-first UI prototype capturing the creeper-vine alternating album timeline.
   - Dynamic SVG cubic-Bezier vine & curved branch stems with botanical leaf nodes.
   - Album detail sheet, swipeable full-screen photo lightbox, search/filters, light/dark themes, and local photo upload persisted in IndexedDB.
2. **Phase 2 — Native Android App (Kotlin + Jetpack Compose)** *(Next)*
   - Port the creeper vine `Canvas` / `Path` renderer and alternating timeline layout to Jetpack Compose.
   - Integrate Android `MediaStore` / Photo Picker (`ActivityResultContracts.PickMultipleVisualMedia`) and Coil for fast local image loading.
   - Local album metadata persistence with Room + Material 3 dynamic theming.

## Previewing the HTML Prototype

Open `prototype/index.html` directly in a browser, or serve the `prototype/` directory with any static file server:

```bash
cd prototype
npx serve .
```

## License

MIT — see [LICENSE](LICENSE).
