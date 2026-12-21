# Changelog

All notable changes to Cadence are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [7.4.2] - 2026-12-21

`versionCode` 78

### Fixed
- YouTube Music: each track now gets its own streaming data source, so jumping to the next track or picking another song no longer fails with a "Source error" (`IllegalStateException` from a shared `DefaultDataSource`).
- YouTube Music: progressive streams are fetched with a dedicated HttpURLConnection range source instead of Media3's DefaultHttpDataSource, which was receiving HTTP 403 from the stream server.
- YouTube Music: a rejected progressive stream URL (HTTP 403/410) is retried once with a fresh resolve and otherwise falls back to SABR instead of failing the track; cancelled track loads no longer start a stray fallback session.

### Tests
- Added an Android instrumentation test guarding independent streaming sources for consecutive YouTube Music tracks.

## [7.4.1] - 2026-12-20

`versionCode` 77

### Fixed
- Preserve ICY metadata headers, effective redirect URLs and transfer accounting for radio streams, with independent data sources for overlapping loads.
- Bound radio reconnects and fallbacks; respect pause, stop, media changes and player handover instead of reviving stale retries.
- Avoid stream restarts on unrelated preference edits.
- Make podcast download, recording-rule and wishlist mutations atomic; preserve custom recording titles after incomplete discovery.
- Make parallel RSS date parsing safe and prevent limited feed refreshes from truncating larger episode caches.
- Finalize recording sessions before replacement/service stop and retain captured bytes when storage fails.
- Match standard M3U imports using actual library filenames, preserve literal plus signs and reject ambiguous title matches.
- Scope album-art state to its URI and explicitly opt internal components into the pinned Media3 API.

### Tests
- Add deterministic repository/recovery/recording regression probes and real Android transport/MP3+ICY integration tests.
- Compile Android integration tests and run lint in CI; retain the existing player and production dependency versions.

## [7.4.0] - 2026-12-05

`versionCode` 76

### Added
- **Smarter Music Screen:** Added a search bar paired with a single filter button that opens a modal bottom sheet for view mode, sort order, favourites-only filtering, and genre filtering.
- **YouTube Music Track Actions:** Added an overflow menu on YouTube Music tracks to add to queue, toggle favourite, or share.
- **Responsive YouTube Music Player:** Updated the YouTube Music player layout to adapt cleanly across screen sizes.

### Removed
- Removed a duplicate "recently played" card from the Music screen.

## Earlier Milestones

### [7.0.0]
- Added the personalization layer: Light/Dark/System themes, 8 accent colours, adjustable corner radius, font scale and font family selection, compact mode, AMOLED black mode, dynamic Material You colours, navigation label and mini-player toggles, and configurable start tab.

### [6.9.0]
- Enabled R8 code minification and resource shrinking (`isMinifyEnabled = true`, `isShrinkResources = true`) for release builds to reduce APK size and cold-start overhead.

### Earlier Releases
- Added podcast RSS subscriptions, featured catalog, iTunes search, background episode downloads, new-episode notifications, and per-episode resume positions.
- Added local on-device music library browsing via `MediaStore`, playlists, M3U/M3U8 import and export via SAF, and audio equalizer support.
