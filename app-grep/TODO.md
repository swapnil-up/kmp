# app-grep Build Progress

## Status: V1.1 — theme + contacts fix deployed

## What's fixed (v1.1)
- Forced dark theme always (no more light/dark mismatch on night-mode devices)
- Manifest uses `Theme.Material.NoActionBar` (dark, matches Compose theme)
- Edge-to-edge with dark status/nav bars
- Contact permission check simplified (removed broken `checkPermission` gate)
- App results no longer show raw package names as subtitles
- App results capped to 15, better sort (exact → starts-with → contains)

## Completed (v1)
- [x] Scaffold app from template
- [x] shared/build.gradle.kts — updated deps
- [x] search/SearchResult.kt, SearchAction.kt, SearchProvider.kt, SearchEngine.kt
- [x] search/ActionDispatcher.kt (expect/actual)
- [x] search/providers/CalculatorProvider.kt, WebSearchProvider.kt (commonMain)
- [x] search/providers/AndroidContactSearchProvider.kt, AndroidAppSearchProvider.kt (androidMain)
- [x] ui/theme/GrepTheme.kt — forced dark, monospace
- [x] ui/HomeScreen.kt, SearchOverlay.kt, ResultItem.kt
- [x] di/AppModule.kt, AndroidModule.kt
- [x] App.kt — HomeScreen ↔ SearchOverlay toggle
- [x] GrepApp.kt, MainActivity.kt — Koin + permissions + edge-to-edge
- [x] AndroidManifest.xml — HOME+DEFAULT launcher intent filter
- [x] BUILD SUCCESSFUL → deployed to device

## V2 Ideas
- [ ] Favorites row on home screen (pinned apps)
- [ ] File search provider
- [ ] Unit conversion provider
- [ ] Gesture support (swipe to close, back button)
- [ ] Contact photo thumbnails
- [ ] Search result caching
- [ ] Adaptive ranking based on usage frequency
- [ ] Plugin system
