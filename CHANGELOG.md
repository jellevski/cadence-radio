# Changelog

All notable changes to Cadence are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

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
