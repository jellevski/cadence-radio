# Cadence Radio 7.4.1 — eindrapport

Datum: 20 december 2026
Branch: `fix/cadence-stability`
HEAD: `aa8675f`
Baseline: `d1ce0b2`

## Resultaat

De radio-afspeelketen is hersteld rond een concrete transportfout: gewone HTTP-datasources verloren ICY-responseheaders, waardoor ICY-metadata tussen MP3/AAC-bytes kon eindigen. De normale transporttak gebruikt nu onafhankelijke Media3-datasources per aanvraag en bewaart headers, redirects, transfer-events en cleanup bij mislukte opens. De bestaande custom `ytmusic`-tak is niet aangepast.

Daarnaast zijn herstelgedrag, bitratewijzigingen, opslagraces, RSS-datumparsing, feed-cachecapaciteit, M3U-import, opnamefinalisatie, MediaStore-volumeherkomst en stale alarm-updates verbeterd.

## Belangrijkste wijzigingen

- ICY/header/redirect/transfer-contract behouden in `PlaybackDataSourceFactory`.
- Radio retries begrensd tot één gedeeld budget van vijf pogingen; fallback, EOF, pause, stop, mediawissel en player/Cast-overdracht zijn aan identiteit en gebruikersintentie gebonden.
- Radioherstel tijdens clean EOF/IDLE wordt niet meer als definitieve gebruikerspauze aan wishlist-opname gemeld; lopende retries laten de opname doorlopen.
- Bitratewijzigingen gelden ook tijdens buffering en een lopende retry; pauze blijft pauze.
- Herstelmeldingen verdwijnen zodra de radio weer daadwerkelijk speelt; het retrybudget blijft intern intact.
- Podcast-, opname- en wishlist-mutaties zijn atomair gemaakt.
- RSS-inputformatters zijn thread-safe; feed-cachecapaciteit wordt niet meer door een oudere instance verkleind.
- Onvolledige MediaStore-/filesystem-discovery verwijdert geen records of custom titles.
- API29+ bewaart concrete MediaStore-volumeherkomst; ontbrekende/merged volume-identiteit maakt de scan conservatief incompleet. Nieuwe opnames gebruiken `external_primary`.
- RecordingService-finalisatie is sessiegebonden en behoudt herstelbytes bij opslagproblemen.
- M3U-import gebruikt echte `DISPLAY_NAME`, exact content-URI krijgt voorrang en ambigue matches worden overgeslagen.
- CI compileert Android-tests en draait `lintDebug`.

## Verificatie — geobserveerd

| Gate | Resultaat | Bewijs |
|---|---:|---|
| Gradle debug unit tests | 233 tests, 0 failures/errors/skips | `evidence/final-build-3.log`, JUnit XML |
| Android lint debug | 0 errors, 370 warnings | `app/build/reports/lint-results-debug.xml` |
| Debug APK | gebouwd | `app/build/outputs/apk/debug/app-debug.apk` |
| Android test APK | gebouwd | `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk` |
| Release APK + R8 | gebouwd | `app/build/outputs/apk/release/app-release.apk` |
| Transport/recovery standalone | 9 transporttests, 43 recoverytests groen | `evidence/transport`, `evidence/recovery/final-after-stale-banner.log` |
| Data regressies | 14 groepen groen; RSS 0/16.000 verkeerde epochs | `evidence/data/29-final-volume-green` |
| Recording regressies | 13 tests groen | `evidence/recording/14-final-volume` |
| Android instrumentation | 12 tests groen | `evidence/android/final-debug-instrumentation-4.log` |
| Android MP3/ICY | echte ExoPlayer extractor/decoder, metadata en EOF groen | `PlaybackExoPlayerIntegrationTest`, Android instrumentation log |
| Release smoke | PLAYING voorgrond, PLAYING na Home, PAUSED na widgetactie | `evidence/android/16-release-smoke-final/manifest.json` |

### APK-hashes

- Debug: `607be091d4ae8866a91330941db13e26d6028248091acafea1b53ca52c68582d`
- Release: `165ff0d460521bd5a42a91ef5bcd2dcca72b91c8e95a476077ea7c4d562d9306`
- Certificaat: `bd394883ef7f566deccca44b6717c97ab81f031c347186fa245f5a049e85a0b0`

De release-APK is op `emulator-5580` geïnstalleerd; de geïnstalleerde bytes kwamen overeen met de lokale release-hash. De UI-screenshot toont Cadence Home met NPO Radio 1 als laatst afgespeelde zender, zonder foutmodal of crash. De emulator draait zonder audio-uitvoer.

## Grenzen / niet bewezen

- Geen fysieke telefoon getest; hoorbare continuïteit, Bluetooth, Android Auto en Chromecast zijn niet bewezen.
- Geen echte SD-kaart fysiek losgekoppeld; volumeherkomst is getest met realistische productiefixtures en een Android MediaStore-platformtest op de emulator.
- Geen prestatie-, batterij- of geheugentoename geclaimd; daarvoor ontbreekt een vergelijkbare voor/na-meting.
- De host/live-radio smoke is afhankelijk van NPO's actuele upstream en bewijst geen universele stationkwaliteit.
- De release is lokaal debug-gesigned omdat geen upload-keystore aanwezig is; dit is geen Play Store-publicatieartefact.
- GitHub CI/PR is pas geverifieerd nadat de branch en PR remote zijn aangemaakt.
