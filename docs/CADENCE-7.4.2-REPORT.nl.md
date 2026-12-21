# Cadence Radio 7.4.2 — release-rapport

Datum: 21 december 2026
Branch: `fix/cadence-yt-switch`
Versie: 7.4.2 (`versionCode` 78)

## Resultaat

YouTube Music werkte niet meer bij het wisselen van nummer of zodra de streamserver de VISIONOS-URL weigerde. Twee oorzaken zijn verholpen:

1. **Gedeelde databron tussen nummers.** `YtStreamingDataSourceFactory` gaf voor elk nummer dezelfde `YtStreamingDataSource`-instantie terug, met één gedeelde `DefaultDataSource`. Zodra ExoPlayer het volgende nummer ging openen terwijl de vorige load nog actief was, faalde `DefaultDataSource.open` met een `IllegalStateException` en stopte de speler met "Source error". Elke media source (nummer) krijgt nu een eigen bron; ExoPlayer hergebruikt die instantie nog steeds voor heropeningen (seek/rebuffer) van hetzelfde nummer.
2. **HTTP 403 op de progressieve stream.** De VISIONOS-stream werd opgehaald via Media3's `DefaultHttpDataSource`. Die kreeg van de googlevideo-server systematisch HTTP 403, terwijl exact dezelfde HTTP-verzoeken via een gewone `HttpURLConnection` wel 200/206 kregen. De progressieve route gebruikt nu een kleine eigen range-GET-bron (`ProgressiveAudioDataSource`) met dezelfde `HttpURLConnection`-aanroep als de werkende resolve- en zoekclient. Bij HTTP 403/410 volgt één nieuwe resolve (andere edge-server); blijft het misgaan, dan valt de bron alsnog terug op SABR in plaats van het nummer te laten stranden. Afgebroken loads (thread interrupt bij nummerwissel) starten geen overbodige SABR-sessie meer.

## Bestanden

- `app/src/main/java/nl/jelle/radiomuziek/ytmusic/YtResolvingDataSource.kt`
- `app/src/androidTest/java/nl/jelle/radiomuziek/ytmusic/YtStreamingDataSourceFactoryTest.kt`
- `CHANGELOG.md`, `app/build.gradle.kts`

## Verificatie — geobserveerd

| Gate | Resultaat | Bewijs |
|---|---:|---|
| Gradle debug unit tests | 233 tests, 0 failures/errors/skips | `app/build/test-results/testDebugUnitTest/*.xml` |
| Android lint debug | 0 errors, 370 warnings, 5 info | `app/build/reports/lint-results-debug.xml` |
| Android instrumentation | 13 tests groen (incl. nieuwe bron-isolatietest) | `:app:connectedDebugAndroidTest` |
| Release APK + R8 | gebouwd, debug-signed | `app/build/outputs/apk/release/app-release.apk` |
| Release AAB | gebouwd | `app/build/outputs/bundle/release/app-release.aab` |
| Emulator release-smoke | track gezocht en gestart, twee keer Next, `PLAYING` met toenemende positie | `emulator-5580`, logcat |
| Release APK installatie | geïnstalleerde bytes = lokale hash | `/tmp/installed742.apk` |

### Hashes

- Release APK: `393fefd8cd686c1b70956523dcf98bd8a7e4cfe07e634003c8c318a98bdcb8a4`
- Release AAB: `d3b07fe6cc2425a65b2a5427b15098321524823db76e69a45aafe500ad201451`
- Certificaat SHA-256: `bd394883ef7f566deccca44b6717c97ab81f031c347186fa245f5a049e85a0b0` (zelfde debug-key als 7.4.1)

### Emulator-bewijs (release 7.4.2)

- `YtDs open ytmusic://audio/rqCP4Invnrs` → `progressief: url#15618 len=4332688` → speler `PLAYING` (00:07 / 04:27, Pause-knop).
- `Next` → `progressief: url#38624 len=6336571` → "Hypnotised (EP Mix)" `PLAYING` 00:06 / 06:31.
- Nogmaals `Next` → `progressief: url#45240 len=4577397` → "Everglow" `PLAYING` 00:08 / 04:42.
- Geen `Playback error` of `Source error` in logcat tijdens deze stappen.

## Grenzen / niet bewezen

- Geen fysiek toestel getest; de emulator draait met `-no-audio`, dus hoorbare weergave is niet bewezen.
- YouTube's googlevideo-controles verschillen per edge/server; de 403-fallback en herresolve zijn geïmplementeerd en de fout kwam tijdens de bouw aantoonbaar voor, maar de herresolve-tak zelf is niet met een kunstmatige 403-end-to-end getest.
- De SABR-terugvalroute is bestaand gedrag en stopt zonder geaccepteerd attestation-token na circa 70 seconden; dat is niet in deze release opgelost.
- Geen Play Store-publicatie; de release is lokaal debug-gesigned zoals bij 7.4.1.
