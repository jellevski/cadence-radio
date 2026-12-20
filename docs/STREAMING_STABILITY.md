# Streaming and data reliability acceptance criteria

Baseline: `d1ce0b292f6b1fa48beacc1c288115c992c2ad07` (Cadence 7.4.0).

This change addresses observed transport and state-management defects, not a
blanket promise that every upstream radio server or Android device is reliable.
Media3 remains pinned to 1.4.1. Stream URLs, user data and signing identity must be
preserved. The existing custom media-scheme implementation is out of scope.

| Requirement | Expected behavior | Verification |
| --- | --- | --- |
| FR-01 Transport | Ordinary HTTP, podcast and local sources preserve ICY/HTTP headers, redirect URI and transfer events. Concurrent sources never share mutable read/close state. | Actual production-factory contract checks; on-Android ICY/redirect tests. |
| FR-02 Preferences | Unrelated DataStore edits do not restart a working radio fallback. | Duplicate preference emissions; genuine preference change still applies. |
| FR-03 Recovery | Retry budget includes fallback switches, survives a brief READY state and resets only after stable playback. Old jobs cannot restart paused/stopped/replaced media or another player. Clean radio EOF reconnects within the same budget. | Deterministic time/state regression tests and available Android lifecycle tests. |
| FR-04 Persistent lists | Concurrent download, recording-rule and wishlist updates do not overwrite unrelated successful writes. In-memory views follow committed state. | Forced add/add and add/delete interleavings against production mutations. |
| FR-05 Discovery | Failed or partial discovery does not delete custom recording metadata. Actual deletion is reconciled only from sufficient evidence. | Permission/null/partial scan regressions, complete-scan deletion control. |
| FR-06 Podcast dates/cache | Concurrent date parsing gives exact correct epochs; limited background queries do not truncate the detail cache. | Mixed-timezone stress, 30-to-250 and 250-to-30 fetch/cache tests. |
| FR-07 Playlists | Standard M3U paths match actual MediaStore display filenames. Exact content URIs win; artist/title fallback is unambiguous. Literal plus and percent escapes are handled correctly. | M3uTrackMatcherTest and existing M3uParserTest; library DISPLAY_NAME plumbing. |
| FR-08 Recording lifecycle | Every HTTP/error/EOF/stop path finalizes its own session. Old cleanup cannot stop a replacement, and failed storage cannot silently discard captured bytes. | HTTP503/blocked-read/replacement/storage regression witnesses; device checks where available. |

## Verification commands

Use the repository-pinned Gradle 8.13 and SDK 36:

```sh
./gradlew --max-workers=2 testDebugUnitTest assembleDebug lintDebug
./gradlew --max-workers=2 assembleDebugAndroidTest
ANDROID_SERIAL=emulator-5580 ./gradlew connectedDebugAndroidTest
```

A successful compile is not proof of clean radio output. Inspect decoded duration,
decoder errors and actual ICY metadata delivery. FFmpeg can return exit zero even
when it logged invalid audio packets or stopped before the requested duration.

Keep regression witnesses (pre-fix red and post-fix green), local build/test/lint,
emulator observations, physical-device observations and remote CI separate.
Record exact artifact digest and package certificate for Android checks. Never
uninstall or clear data to bypass a signer mismatch.

## Scope limits

Physical-phone network handovers, Bluetooth, Android Auto, Chromecast and every
catalog station require their own observed checks. A host probe or emulator test
does not certify them. No performance or battery gain is claimed without comparable
before/after measurements. The final change report must list checks that could not
run and any remaining audit findings.
