# Rain Movies Android

An industrial-level **Kotlin + Jetpack Compose** movie, series, anime & world cinema Android app adopting **Echo Music's** Pure Black OLED + Glass Design System, `FloatingNavBar`, `ChipsRow`, and grouped `SettingsScreen` architecture.

## Features

- **Echo Music UI Architecture:** Pure `#000000` OLED theme, translucent floating pill bottom nav, rounded glass cards, crisp `Inter`/`Sans` hierarchy.
- **21-Language World Cinema Hub:** Built-in zero-key international catalog (Hindi, Tamil, Telugu, Malayalam, Kannada, Punjabi, Bengali, Korean, Japanese, Chinese, Spanish, French, German, Italian, Turkish, Arabic, Persian, Russian, Portuguese, Thai, Indonesian) + optional free **TMDB v3 API Key** upgrade.
- **Dual-Engine Video Player:**
  - **Native Media3 ExoPlayer** for direct HTTPS / HLS / MP4 / Debrid streams with resume position tracking.
  - **Ad-Guard WebView Embed Player** with persistent **`Shield: Strict`** popup/ad/redirect blocker and a clean **3-dot (`⋮`) Server Menu** (`NontonGo` default, `Abyss` Hindi, `AutoEmbed`, `VidLink`, `2Embed`) + below-player **Seasons/Episodes** & **More Like This**.
- **Real Torrentio & OpenSubtitles v3:** Parses `4K/1080p/720p`, `HDR/DV`, `HEVC/AV1`, `Atmos/5.1`, seeders, size, provider & language tags with 1-click Copy Magnet / Open in VLC / Stremio.
- **Echo-Style Settings:** OLED toggle, Glass toggle, Default Server picker, Persistent Ad-Guard Shield, TMDB & Debrid keys, Backup JSON export, History clear & Reset.

## Build APK

```bash
gradle assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```
