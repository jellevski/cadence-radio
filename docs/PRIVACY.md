# Privacy Policy

**Effective date:** 2026-12-05
**Application:** Cadence (`nl.jelle.radiomuziek`)

Cadence is built with a privacy-by-design approach. Your listening activity, library, and personal settings belong exclusively to you.

## 1. No Data Collection, Ads, or Analytics

- **No accounts:** Cadence does not require registration, login, email addresses, or user profiles.
- **No advertisements:** The app contains no ad networks, banners, sponsored links, or ad-targeting identifiers.
- **No analytics or telemetry:** Cadence does not include Firebase Analytics, crash-reporting telemetry, usage trackers, or third-party tracking SDKs.
- **No developer-operated servers:** By design, no personal data, listening history, or usage metrics are transmitted to the developer or any central server.

## 2. On-Device Storage Only

All user data created or imported in Cadence is stored strictly locally on your Android device (with `android:allowBackup="false"` configured in the manifest):

- Favourite radio stations, custom station URLs, and playback history.
- Local music library index references, playlists, and imported/exported M3U/M3U8 files.
- Podcast subscriptions, downloaded episodes, and per-episode resume positions.
- Radio recording schedules, wishlist artist/track rules, and recorded audio files.
- Appearance, personalization, equalizer, and language preferences.

## 3. Permissions Explained

Cadence requests only the Android permissions needed for its playback, recording, alarm, and local library features:

- **Internet & Network Access (`INTERNET`, `ACCESS_NETWORK_STATE`, `CHANGE_WIFI_MULTICAST_STATE`):** Required to stream live internet radio, fetch podcast RSS feeds and episode audio, retrieve optional program guides (EPG), perform optional YouTube Music lookups, and discover Chromecast receivers on your local network via mDNS.
- **Notifications (`POST_NOTIFICATIONS`):** Used to display media playback controls, active recording indicators, podcast download progress, new-episode alerts, and radio alarm notifications.
- **Exact Alarms & Wake Screen (`SCHEDULE_EXACT_ALARM`, `USE_FULL_SCREEN_INTENT`, `RECEIVE_BOOT_COMPLETED`):** Used so scheduled radio recordings and radio alarms trigger accurately at the configured time, display the alarm screen over the lock screen when ringing, and reschedule pending alarms/recordings after a device reboot.
- **Foreground Services & Wake Lock (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `FOREGROUND_SERVICE_DATA_SYNC`, `WAKE_LOCK`):** Required by Android so audio playback, background radio recordings (including wishlist monitoring), and podcast downloads continue reliably when the app is not in the foreground.
- **Local Media & Audio Hardware (`READ_MEDIA_AUDIO`, `READ_EXTERNAL_STORAGE` / `WRITE_EXTERNAL_STORAGE` on older Android versions, `BLUETOOTH` / `BLUETOOTH_CONNECT`, `MODIFY_AUDIO_SETTINGS`):** Used to scan and play your on-device music files, save recordings, detect connected Bluetooth audio devices, and apply equalizer settings.

## 4. Third-Party Services Contacted

Because Cadence connects directly from your device to audio and content sources without proxying through a developer backend, your device communicates directly with the following third parties when you use the corresponding features:

- **Radio stream hosts and broadcasters:** When you play, record, or monitor a radio station, your device connects directly to that station's stream server (and, for supported Dutch stations, broadcaster websites such as NPO and Talpa endpoints to fetch EPG program schedules).
- **Podcast RSS feeds and media hosts:** When you subscribe to, refresh, or download a podcast, your device connects directly to the publisher's RSS feed and audio/artwork CDN. When searching for podcasts, queries are sent to the public Apple iTunes Search API (`itunes.apple.com`).
- **YouTube Music endpoints:** When you actively use the optional YouTube Music search or playback feature, your device connects directly to YouTube Music (`music.youtube.com` / `www.youtube.com` InnerTube endpoints).
- **Chromecast receivers (optional):** When casting audio on your local network, Google Cast / Google Play Services Cast framework communicates with compatible receivers on your network.

Each third-party stream host, podcast publisher, or media platform operates under its own privacy policy and server logging practices (such as standard HTTP request metadata like your IP address and User-Agent).

## 5. Contact and Transparency

Cadence is open-source software licensed under the MIT License. You can inspect the complete source code in this repository to verify all network requests, permissions, and storage behaviour.
