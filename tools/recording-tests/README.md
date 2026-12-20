# RecordingService: zelfstandige regressies

Dit harnas compileert de **volledige actuele productiecode** van `RecordingService.kt`,
`RecordingModels.kt` en `RecordingUtils.kt`. Alleen Android-, catalogus- en repositorygrenzen
zijn expliciete testdoubles; HTTP gebruikt echte loopbackverbindingen en tijdelijke bestanden.
Geen Gradle, APK-build, ADB of emulator is gebruikt. Repository/DataStore-productiecode valt
buiten deze lane en wordt niet gewijzigd of door deze tests gevalideerd.

## Exact uitvoeren

```sh
cd /home/henkie/.hermes/work/cadence-radio/recording
python3 tools/run_recording_regressions.py --label 09-full-verification
# Optioneel één regressie, met dezelfde compiler en productiebronnen:
python3 tools/run_recording_regressions.py --case http503AlwaysClearsOwner --label http503-only
```

Geen downloads: het script vereist de reeds aanwezige Gradle-cache voor Kotlin compiler/stdlib
2.2.0, Kotlin script runtime 2.2.0, reflect 1.6.10, coroutines-core-jvm 1.8.1,
annotations 13.0 en trove4j 1.0.20181211. JUnit 4.13.2 en Hamcrest 1.3 worden gelezen uit
`../evidence/m3u/lib`; ontbrekende jars veroorzaken een expliciete fout. Java target: 17.
`--evidence-dir` kan de uitvoermap veranderen. `compile.log`, `results.log`, `manifest.json`
en de gecompileerde jar staan per label onder `../evidence/recording/`.
De manifest bevat de exacte compiler- en JVM-opdrachten.

## Bewijs van deze hervatting

- `05-resume-baseline`: 3 tests, 2 lifecycle-fouten; bestaande HTTP503-fix behouden.
- `06-storage-red`: opslagfaaltest rood doordat de ontvangen `.part` verdwijnt.
- `07-expanded-red`: 13 tests, 11 fouten, waaronder EOF/indexeerbarrière,
  sessievervanging, ontbrekende zender en opslag-/indexeerfalen.
- `08-lifecycle-finalization-check`: 13 tests, 4 fouten op de aanvankelijk zelfgekozen
  twee-secondenlimiet voor geblokkeerde reads.
- `09-full-verification`: **13 tests geslaagd**, JUnit-tijd 75.748 seconden.
  Dekking: HTTP503, EOF, ontbrekende zender, ongeldige URL, stop, vervangen A/B,
  stop van nog wachtende vervanging, destroy, nul-outputstream, schrijf-/publicatiefout,
  dubbele opslagfout en indexeerfout.

## Garanties en grenzen

- Foreground-promotie gebeurt synchroon vóór join/netwerkwerk; de test controleert de
  callback-volgorde, niet de echte Android foreground-deadline/OS-handhaving.
- Elke sessie heeft eigen input/verbinding/wakelock. Cleanup controleert de actuele Job
  onder dezelfde lock als START/STOP. Een opvolger joint de volledige finalisatie van zijn
  voorganger, ook wanneer de opvolger al vóór dispatch gecanceld wordt.
- Stop/destroy cancellen de Job en starten disconnect/close op IO, nooit blokkerend op de
  servicecallback. De host-JDK sluit een gelezen HTTP-stream niet onmiddellijk: disconnect
  wacht zelf op de read-lock. De bestaande **15.000 ms** netwerkreadtimeout blijft ongewijzigd.
  Daarom wachten cancellation-regressies maximaal 20 s en blijft de server 30 s geblokkeerd:
  server-EOF mag de cancellation-proef niet stilletjes laten slagen. Ook wordt gecontroleerd
  dat de STOP-callback in minder dan 1 s terugkeert. Dit bewijst **geen onmiddellijke socketabort**.
- Opslag en indexering worden inline in non-cancellable finalisatie afgewacht vóór stop.
  MediaStore-nulloutput, falende copy en mislukte publicatie worden niet als succes aangemerkt;
  een gedeeltelijke MediaStore-rij wordt verwijderd voordat fallback wordt geprobeerd.
- Pas na geslaagde opslag én indexering wordt de bron verwijderd. Bij dubbele opslagfout
  of indexeerfout blijft het niet-lege `.part` behouden en wordt het herstelpad gelogd.
  Fallback overschrijft geen bestaande opname met dezelfde naam. Automatische herimport van
  herstelbestanden is niet toegevoegd; cache-opruiming/OS-proceskill valt buiten deze garantie.
- De testteardown joint nog lopende sessies na het vrijgeven van netwerk-/indexeerbarrières,
  zodat late workers niet de volgende repositoryfixture kunnen vervuilen.
- Android-specifieke HttpURLConnection-cancellation, echte MediaStore, DataStore/SQLite,
  OS-destroy/proceskill en wake-lock/FGS-handhaving vereisen integratie/device-QA door de parent.
  Emulator-5580 is niet aangeraakt. Geen parent-Gradle-testintegratie of dependency-/configwijziging.
