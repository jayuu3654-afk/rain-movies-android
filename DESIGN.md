# RainMoviesAndroid — Design System & Phased Architecture Blueprint

Inspired by **Echo Music** (`Echo-Music-Private-my-custom-branch`) architectural rigor and custom aesthetic — adapted for a full-stack Android streaming app.

> [!NOTE]
> Never try to build all phases in one prompt. Every phase below must compile (`gradle assembleDebug`) and be honestly verified before starting the next phase.

---

## 1. Multi-Module Architecture Roadmap

| Module | Role | Phase |
| --- | --- | --- |
| `:core` | Pure Kotlin utilities: `AppResult<T>`, `UiState<T>`, `AppError`, retry/backoff, time/size formatters | Phase 1 (Active) |
| `:domain` | Pure Kotlin domain enums, contracts (`ThemeMode`, `DownloadLimit`, `SortOption`), repository interfaces | Phase 1 (Active) |
| `:data` *(planned extraction)* | Room DB, DataStore prefs, backup JSON import/export, offline cache | Phase 2 |
| `:provider-cinemeta` *(planned)* | Cinemeta catalog/search/meta adapter with pagination & caching | Phase 2 |
| `:provider-streams` *(planned)* | Torrentio / Debrid / ServerEngine adapters + subtitle providers | Phase 2 |
| `:playback` *(planned)* | Media3 ExoPlayer foreground service, MediaSession, PiP, gestures, download manager | Phase 5 |
| `:app` | Compose UI, Navigation, DI container, Design System, Feature Screens | Phases 3–6 |

---

## 2. Design Tokens & Visual Language

### Theme Modes (Echo Music Style)
1. **OLED Dark (`oled`, default):** `#000000` canvas, `#0A0A0D` surface, `#17171C` translucent card base, `#1FFFFFFF` hairline border, `#F5F5F7` primary ink, `#9A9AA3` secondary ink.
2. **Charcoal Dark (`charcoal`):** `#0E0E12` canvas, `#16161B` surface, softer contrast for non-OLED LCDs.
3. **Nothing Monochrome (`nothing`, planned Phase 3):** `#000000` canvas, `#111111` bento cards, `#2A2A2D` `1.dp` borders, `#D71921` accent strictly for active dots/progress/indicators.

### Accent Roles
- `RainBlue` (`#2997FF`) — primary interactive highlights, active chips, resume bars
- `RainEmerald` (`#34D399`) — cached/verified/downloaded status
- `RainAmber` (`#FBBF24`) — ratings, HD/4K tags
- `RainRed` (`#EF4444`) — errors, destructive actions, Nothing accent option

### Geometry & Surfaces
- Cards: `RoundedCornerShape(20.dp)` to `24.dp`, flat elevation (`0.dp`), translucent surface fill + `1.dp` hairline border.
- Floating Bottom Bar: pill shape (`CircleShape`), translucent backdrop/blur fallback on API < 31.
- Settings Groups: iOS-style grouped cards with `24.dp` corners (Echo Music pattern) + account/backup header first.
- Touch targets: minimum `48.dp` on all action icons and rows, with `contentDescription`.

### Required UI States on Every Screen
Every screen must handle all four `UiState<T>` branches cleanly:
- `Loading` (shimmer/skeleton, never blank black screen)
- `Success` (content + pull-to-refresh where applicable)
- `Empty` (clear message + primary action button)
- `Error` (human message + working Retry button)

---

## 3. Phase Checklist (Credit-Safe Execution)

- **Phase 0 — Blueprint (`DESIGN.md`)** ✅ Done
- **Phase 1 — Core & Domain Foundation (`:core`, `:domain`, enhanced `LocalDatabase` + `AppSettings`)** 🔄 In progress
  - Pure Kotlin `:core` (`AppResult`, `UiState`, `AppError`, `FormatUtils`, `RetryPolicy`)
  - Pure Kotlin `:domain` (`ThemeMode`, `DownloadLimit`, `CollectionModel`, `HistorySummary`, repository interfaces)
  - Enhanced `LocalDatabase`: recent searches, custom collections, watched episodes, backup export **and** import
  - Enhanced `AppSettings`: `themeMode`, `autoPlayNext`, `defaultPlaybackSpeed`, `maxDownloadCount`
- **Phase 2 — Backend & Provider Layer** ⏳ Pending
  - Wire Supabase sync contract (matching `Rain movies/supabase/schema.sql`) + optional sign-in
  - Isolate Cinemeta, Torrentio, OpenSubtitles, ServerEngine with caching, pagination, debouncing
- **Phase 3 — Design System & Shared UI Kit** ⏳ Pending
  - `Nothing` theme mode tokens, skeleton loaders, `StateViews` (Empty/Error/Loading), grouped Settings components, live theme preview card
- **Phase 4 — Feature Screens Deep Upgrade (one slice at a time)** ⏳ Pending
  - 4a: Home (real Continue Watching progress, genre shelves, pull-to-refresh)
  - 4b: Search (debounced, recent searches from `LocalDatabase`, filters/sort)
  - 4c: Detail (watched-episode badges, collection picker, cast/related, offline queue)
  - 4d: Library (Watchlist, Custom Collections, History, Downloads manager)
  - 4e: Settings (live preview card, grouped lists, search in Settings, backup import/export UI)
- **Phase 5 — Media Engine (`:playback`)** ⏳ Pending
  - Media3 ExoPlayer service, PiP, gesture brightness/volume/seek, subtitle/audio tracks, speed, resume sync
- **Phase 6 — Verification & Delivery** ⏳ Pending
  - Full `./gradlew assembleDebug` / `lint` pass, honest status summary, GitHub push
