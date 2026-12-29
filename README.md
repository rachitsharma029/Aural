<p align="center">
  <img src="assets/aural_icon.png" width="112" height="112" alt="Aural Icon" />
</p>

<h1 align="center">Aural v1.0.0</h1>

<p align="center">
  A minimal, 120Hz local-first Android music player in crisp <strong>Pure Black &amp; Crimson Red</strong> — selectable app icon colors, custom accents, HD vector icons, smooth spring animations, and zero clutter.
</p>

<p align="center">
  <a href="https://github.com/rachitsharma029/Aural/releases/latest"><strong>Download Latest APK</strong></a> ·
  <a href="https://github.com/rachitsharma029/Aural"><strong>GitHub</strong></a> ·
  <a href="https://instagram.com/rachitsharma029"><strong>Instagram</strong></a>
</p>

<p align="center">
  <a href="https://buymeachai.ezee.li/rachitsharma029">
    <img src="https://buymeachai.ezee.li/assets/images/buymeachai-button.png" alt="Buy Me A Chai" height="48" />
  </a>
</p>

---

## Highlights

- **Minimal Red & Black Default UI**: Pure AMOLED `#000000` black with vivid `#FF1F3D` crimson accents by default — switch anytime between **Red, Amber, Violet, Azure, Cyan, Emerald, Rose, Artwork Dynamic, or Material You** plus Dark, Light, and System themes.
- **7 HD App Icon Colors**: Matte **Black** (with crimson red bars) by default — switch anytime in **Settings → Appearance → App Icon Color** (**Black, Red, Amber, Violet, Azure, Cyan, Emerald** — adaptive + Android 13+ monochrome).
- **120Hz High Refresh & Fluid Motion**: Requests the highest display refresh rate (90Hz / 120Hz / 144Hz), GPU-accelerated spring press animations on every option, smooth directional transitions, and gesture-driven predictive back animation.
- **Focused 4-Tab Layout**: **Home, Library, Search, and Settings** — profile identity and compact listening stats sit right inside Settings with zero duplicated clutter.
- **Complete Local Library**: Fast `MediaStore` scanner for **MP3, FLAC, WAV, AAC, OGG, Opus, and M4A** with Albums, Artists, Genres, Folders, Favorites, and Playlists.
- **Now Playing & AudioFX**: Synced LRC / embedded / manual lyrics editor, live FFT & waveform/spectrum/dot-matrix visualizer, queue controls, gapless playback, crossfade, playback speed (0.5×–2.0×), 5/10-band Equalizer, Bass Boost, Treble, Virtualizer, and Volume Normalization.
- **In-App Check for Update**: Check GitHub Releases directly from **Settings → Check for Update** and install updates cleanly right over your existing app without uninstalling.
- **System Integration & Tools**: Android Auto browse tree, 5 pure-black home screen widgets, metadata & artwork editor, duplicate file detection, hidden folders, JSON backup/restore, M3U import/export, share & ringtone support.

## Download & Support

Grab the latest APK from [GitHub Releases](https://github.com/rachitsharma029/Aural/releases/latest).

If you enjoy Aural, consider supporting development:

[![Buy Me A Chai](https://buymeachai.ezee.li/assets/images/buymeachai-button.png)](https://buymeachai.ezee.li/rachitsharma029)

## Developer

- **Developer:** [@rachitsharma029](https://github.com/rachitsharma029/Aural)
- **Instagram:** [@rachitsharma029](https://instagram.com/rachitsharma029)

## Permissions

- `READ_MEDIA_AUDIO` (Android 13+) / `READ_EXTERNAL_STORAGE` (Android 7–12): Scan and play local music files.
- `POST_NOTIFICATIONS` (Android 13+): Show lock-screen playback controls.
- `INTERNET`: Used **only** when you manually tap **Check for Update** (no accounts, no ads, no analytics, no telemetry).
- `RECORD_AUDIO` *(optional)*: Live FFT visualizer capture.
- `WRITE_SETTINGS` *(optional)*: Set a song as your ringtone.

## Building

Requires JDK 17+ and Android SDK 35.

```bash
./gradlew testDebugUnitTest
./gradlew assembleRelease
```

Release APK output is generated under `app/build/outputs/apk/release/`.

## License

MIT License — see [LICENSE](LICENSE). Third-party open-source licenses are listed inside **Settings → About → Open-Source Licenses**.
