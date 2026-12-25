# Aural v1.0.0

**Aural** is a premium, 100% offline-first Android music player crafted with **iOS Liquid Glass translucency** and **Nothing OS minimalism**. No accounts, no cloud uploads, **zero internet permission**.

## Highlights

- **Liquid Glass + Nothing OS Aesthetic**: Deep OLED black (`#000000`), crisp gallery white light mode, automatic system theme, translucent specular cards, hairline bevel borders, tabular monospace micro-labels, customizable blur intensity (Low / Medium / High), dynamic artwork palette extraction, and signature accent colors.
- **Complete Local Music Library**: Fast `MediaStore` scanner supporting **MP3, FLAC, WAV, AAC, OGG, Opus, and M4A**. Browse **All Songs, Albums, Artists, Genres, Folders, Favorites, and Playlists** plus smart playlists (**Recently Played, Most Played, Recently Added, Favorites**).
- **Rich Now Playing Experience**: Full-screen blurred artwork backdrop, smooth seek bar with elapsed & remaining time, floating mini-player above translucent bottom navigation, **synchronized LRC / embedded / manual lyrics editor**, **live FFT & harmonic waveform / spectrum / dot-matrix visualizer**, and **queue management** (play next, reorder, remove, clear upcoming, save as playlist).
- **Audio Engine & Effects**: Built on **AndroidX Media3 ExoPlayer** & **`MediaLibraryService`** for gapless playback, smooth crossfade transitions (0–12s), playback speed (0.5×–2.0×), **5-band / 10-band Equalizer** (via `DynamicsProcessing` on API 28+ where supported), built-in & custom presets, **Bass Boost**, **Treble Control**, **Spatial Virtualizer**, and **ReplayGain / LoudnessEnhancer** normalization.
- **System Integration**: Reliable foreground media playback service, notification & lock-screen controls, Bluetooth/headphone controls with auto-pause on disconnect, audio focus handling, **Android Auto** media library browse tree, and **2×2 compact + 4×2 full home screen widgets**.
- **Power Tools**: On-device metadata & artwork editor (**JAudioTagger** + local Scoped Storage override fallback), **duplicate file detection** (SHA-256 partial hash + metadata match), hidden/excluded folder management, **multi-selection**, playback history & play counts, **library statistics**, **JSON backup/restore**, **M3U / M3U8 import & export**, native audio sharing, and set-as-ringtone support.
- **Privacy & Edge-to-Edge Polish**: Zero `INTERNET` permission, Android 13+ storage & notification permission handling, edge-to-edge status bar / navigation bar / camera cutout insets, haptic feedback, and accessible contrast & scalable fonts.

## Building

Requires JDK 17+ and Android SDK 35.

```bash
./gradlew testDebugUnitTest
./gradlew assembleRelease
```

Release APK output is under `app/build/outputs/apk/release/` (R8 minified & resource-shrunk, well under 50 MB).

## Permissions

- `READ_MEDIA_AUDIO` (Android 13+) / `READ_EXTERNAL_STORAGE` (Android 8–12): Scan and play local audio files.
- `POST_NOTIFICATIONS` (Android 13+): Display foreground playback controls.
- `RECORD_AUDIO` *(optional)*: Real-time FFT capture for the audio visualizer (smooth harmonic animation works without it).
- `WRITE_SETTINGS` *(optional)*: Set a song as your device ringtone.

## Open-Source Stack

- Kotlin 2.0.21, Jetpack Compose, Material 3, Navigation Compose
- AndroidX Media3 (ExoPlayer & Session)
- Room, DataStore Preferences, Coil, Palette
- JAudioTagger 3.0.1 (LGPL v2.1), Kotlinx Coroutines & Serialization

## License

MIT License (application source). Third-party libraries retain their respective licenses listed inside **Settings → Open-Source Licenses**.
