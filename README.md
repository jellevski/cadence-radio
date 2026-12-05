# Cadence

Open-source radio, music & podcast player for Android.

[![Build](https://github.com/jellevski/cadence-radio/actions/workflows/build.yml/badge.svg)](https://github.com/jellevski/cadence-radio/actions/workflows/build.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
![Platform: Android](https://img.shields.io/badge/Platform-Android-3DDC84.svg)
![Language: Kotlin](https://img.shields.io/badge/Language-Kotlin-7F52FF.svg)
![UI: Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4.svg)
![Min SDK: 26](https://img.shields.io/badge/Min%20SDK-26-brightgreen.svg)
![Version: 7.4.0](https://img.shields.io/badge/Version-7.4.0-orange.svg)

Cadence is a privacy-first audio player for Android that brings live internet radio, podcasts, local music, stream recording, and optional YouTube Music playback together in a single clean Material 3 app. It requires no user accounts, displays no ads, includes no analytics or tracking SDKs, and keeps all preferences, favourites, playlists, schedules, and recordings strictly on your device.

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/home.png" width="200" alt="Home" /><br />Home</td>
    <td align="center"><img src="docs/screenshots/radio.png" width="200" alt="Radio" /><br />Radio</td>
    <td align="center"><img src="docs/screenshots/now-playing.png" width="200" alt="Now Playing" /><br />Now Playing</td>
    <td align="center"><img src="docs/screenshots/podcasts.png" width="200" alt="Podcasts" /><br />Podcasts</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/music.png" width="200" alt="Music" /><br />Music</td>
    <td align="center"><img src="docs/screenshots/settings.png" width="200" alt="Settings" /><br />Settings</td>
    <td align="center"><img src="docs/screenshots/personalization.png" width="200" alt="Personalization" /><br />Personalization</td>
    <td></td>
  </tr>
</table>

## Features

### Live Radio
- Curated catalog of 1,077 radio stations across regional and themed groups (Netherlands, United Kingdom, United States, and Christmas), plus support for adding custom stations.
- Fast search and filtering by station name, description, genre, and region.
- Electronic Program Guide (EPG) schedules where available (supported Dutch NPO and Talpa stations).
- Tuned streaming buffer via ExoPlayer `DefaultLoadControl` (60s–300s forward buffer with a 30s back-buffer) and automatic stream reconnection.

### Podcasts
- RSS feed subscriptions with a built-in featured catalog and podcast search.
- Automatic background downloads for subscribed shows.
- New-episode notifications.
- Per-episode playback position resume.

### Local Music
- Browse and play your on-device audio library via Android `MediaStore`, including built-in equalizer and audio effects.
- Create and manage local playlists.
- Import and export M3U / M3U8 playlists through the system file picker (Storage Access Framework / SAF).

### YouTube Music
- Search tracks, manage playback queues, and save favourites.
- **Disclaimer:** This feature uses an unofficial InnerTube client approach without official API support and may stop working or be removed in future releases.

### Recordings
- Live radio stream capture alongside scheduled and multi-station recordings.
- Smart "wishlist" song-hunter that monitors station metadata in the background and automatically records matching artist or track titles when they air.

### Widgets
- Four adaptive home-screen widgets: Standard (`4x2`), Transparent (`4x2`), Card (`4x3`), and Small (`2x1`).

### Android Auto and Chromecast
- Android Auto integration backed by a Media3 `MediaLibraryService` browse tree.
- Chromecast playback via `CastPlayer` and `MediaRouter`.

### Sleep Timer and Radio Alarm
- Built-in sleep timer to stop playback automatically after a chosen duration.
- Radio alarm clock with exact-alarm scheduling and a full-screen lock-screen wake view.

### Personalization
- Light, Dark, and System theme modes.
- 8 accent colours (`Mint`, `Ocean`, `Violet`, `Sunset`, `Rose`, `Lime`, `Gold`, `Graphite`).
- Adjustable corner radius, font scale, and font family (`System`, `Sans`, `Serif`, `Mono`).
- Compact mode, AMOLED pure black dark theme, and dynamic Material You colours.
- Toggles for navigation labels, mini-player visibility, and configurable start tab.

### Internationalization
- Full in-app language support for Dutch (`nl`), English (`en`), and Spanish (`es`).

## Install

Download the latest signed APK from [GitHub Releases](https://github.com/jellevski/cadence-radio/releases/latest).

An Android App Bundle (`.aab`) is also produced for distribution via Google Play.

## Build from Source

### Requirements
- JDK 17 or newer
- Android SDK Platform 36 (`compileSdk = 36`)
- Android Studio (or Android SDK command-line tools)

### Setup and Commands

Ensure `local.properties` in the project root points to your local Android SDK installation:

```properties
sdk.dir=/path/to/Android/Sdk
```

Build a debug APK, release APK, or release App Bundle using the Gradle wrapper:

```bash
./gradlew assembleDebug
./gradlew assembleRelease
./gradlew bundleRelease
```

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose & Material 3
- **Media & Casting:** AndroidX Media3 / ExoPlayer (`exoplayer`, `exoplayer-hls`, `session`, `ui`, `cast`), MediaRouter, Google Cast Framework
- **Persistence:** AndroidX DataStore (Preferences)
- **SDK Targets:** `compileSdk` 36, `targetSdk` 36, `minSdk` 26
- **Release Optimization:** R8 code shrinking, resource shrinking, and baseline profile

## Privacy

Cadence is built on a privacy-by-design model:

- No user accounts or sign-in required.
- No advertisements or sponsored content.
- No analytics, telemetry, or third-party tracking SDKs.
- All favourites, playlists, schedules, preferences, and recordings are stored strictly on-device.

Read the full privacy policy in [docs/PRIVACY.md](docs/PRIVACY.md).

## Project Structure

```text
app/src/main/java/nl/jelle/radiomuziek/
├── alarm/       # Alarm ring helper utilities
├── audio/       # Equalizer and audio effects manager
├── cast/        # Chromecast availability and options provider
├── data/        # Radio catalog, local music, metadata, preferences, stream validation
├── i18n/        # In-app language switcher (nl, en, es)
├── model/       # Domain, customization, equalizer, playlist, and theme models
├── podcast/     # Podcast catalog, RSS parser, downloads, and episode checker
├── recording/   # Live/scheduled/mass/wishlist recording services and EPG repository
├── service/     # Media3 PlaybackService, Android Auto media tree, boot/BT receivers
├── ui/          # Jetpack Compose screens, components, theme, help, and ViewModels
├── util/        # M3U/M3U8 parser, search helpers, and sharing utilities
├── widget/      # Home-screen widget providers (standard, transparent, card, small)
└── ytmusic/     # Unofficial YouTube Music InnerTube client and models
```

## Contributing

Contributions are welcome. Please read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request.

## Support the Project

If you find Cadence useful and want to support ongoing development, you can contribute using any of the addresses below:

| Asset | Address |
| --- | --- |
| Bitcoin (BTC) | `bc1qdx8rqluh9ux7c0ew6hqrf2sgmqzvqsudlvpvqn` |
| Ethereum / EVM (ETH, USDT-ERC20) | `0x5123318D0594E4A467e95608D0a15188887A6abA` |
| Litecoin (LTC) | `ltc1qhnukely4yr32t9yqkwucnl7hrwm4ax6m05nhlq` |
| Monero (XMR) | `48b98pe6JxmbmQ9biQLa1GZ9Vu7PCqrp8hYhK4Q2GmPEScrrZ3WGvurRgPktAvJbaaTVfCUNBuYmfcMyBrSqZ2w96dfJohb` |

Bitcoin (BTC):
```text
bc1qdx8rqluh9ux7c0ew6hqrf2sgmqzvqsudlvpvqn
```

Ethereum / EVM (ETH, USDT-ERC20):
```text
0x5123318D0594E4A467e95608D0a15188887A6abA
```

Litecoin (LTC):
```text
ltc1qhnukely4yr32t9yqkwucnl7hrwm4ax6m05nhlq
```

Monero (XMR):
```text
48b98pe6JxmbmQ9biQLa1GZ9Vu7PCqrp8hYhK4Q2GmPEScrrZ3WGvurRgPktAvJbaaTVfCUNBuYmfcMyBrSqZ2w96dfJohb
```

## License

Cadence is licensed under the MIT License. See [LICENSE](LICENSE) for the full text.

## Disclaimer

Cadence is an independent, unofficial open-source project and is not affiliated with, endorsed by, or connected to YouTube, Google, any radio station, or any podcast publisher. The optional YouTube Music integration relies on an unofficial client mechanism intended strictly for personal use, may violate YouTube's Terms of Service, and may stop functioning or be removed at any time. Users are solely responsible for obeying their local laws and respecting the copyrights and terms of rights holders.
