# Zelfstandige dataregressies (zonder Gradle)

```sh
python3 tests/data-regression/run.py --case all --out /absoluut/pad/naar/nieuwe-outputmap
```

Gebruik een **nieuwe outputmap per run**: fixtures schrijven echte tijdelijke bestanden en feedcaches in `<out>/runtime`. De runner gebruikt uitsluitend reeds gecachte Kotlin/JVM-artifacts onder `~/.gradle/caches/modules-2/files-2.1`, plus `java` en `javac`; geen downloads, Gradle of dependencywijzigingen. Compiler- en runtimecommands, compileruitvoer, resultaten en een manifest met SHA-256 van iedere gecompileerde bron worden opgeslagen onder `--out`. Ontbrekende artifacts verhinderen uitvoering; dat is geen geslaagde test.

## Bewijslagen

- **Echte productiecode, rechtstreeks gecompileerd:** PodcastRepository, PodcastFeedParser, PodcastModels, RecordingRepository, RecordingReceiver, RecordingDatabaseHelper, RecordingModels, RecordingRuleSerializer, JsonMiniParser, WishlistRepository, WishlistModels, WishlistSerializer, RecordingUtils en SearchUtils. Geen kopieën van de te testen algoritmen.
- **Echte JVM/fixture-I/O:** XmlPullParser/kxml, JSON, coroutines, lokale bestanden en HTTP-server op `127.0.0.1`. Feedtests inspecteren ook de werkelijk geschreven JSON-cache.
- **Expliciete doubles:** Android Context/ContentResolver/MediaStore/Environment/Uri/Log; DataStore met geserialiseerde copy-on-edit, mislukte commits en coroutinebarrières; map-backed SQLite; scheduler-callregistratie; PreferencesRepository-progress.
- **Niet bewezen:** Android-toestelgedrag, echte DataStore-diskpersistentie/crashherstel, SQLite-SQL/transaction-isolatie, daadwerkelijke MediaStore-volumes/permissies, AlarmManager, service-lifecycle, UI of volledige app-compilatie. Nieuwe repo-instanties lezen dezelfde DataStore-double; alleen de feedcache heeft hier echte schijfheropening. Gradle en Android-verificatie blijven bij de ouderagent.

## Assertions

`--case` accepteert `all` of één van deze elf groepen:

| Groep | Gedrag |
| --- | --- |
| `podcast-atomic` | Geforceerde add/add-interleaving, beide records in gecommitteerde voorkeuren en downloadmapping. |
| `podcast-delete` | Add/delete, onveranderde oude mapsnapshot, geen ghost-publicatie bij falende save/delete-commit. |
| `rules` | Add/add, add/delete, toggle/save, executed/save behouden andere regels. |
| `wishlist` | Add/add, add/delete, toggle/save, match/save; opgenomen historie add/add en add/delete. |
| `scheduler` | Vertraagde post-commit-save kan latere delete/cancel niet ongedaan maken. |
| `receiver` | Echte RecordingReceiver: geforceerde oude read → delete/veldbewerking → afronding, ook STOP; omgekeerde queued-volgorde; actuele herhaalregel; geblokkeerde scheduling versus delete/disable in andere repo; behoud nextFrom en geen herplanning bij stop van herhaalregel. |
| `scan-paths` | SDK28/33-double: relatieve MediaStore-paden, filesDir en cacheDir geven MEDIA_UNKNOWN maar verhinderen complete lege inventaris niet; losgekoppelde absolute externe paden en benoemde volume-URI blijven behouden. |
| `scan` | SDK28/33-double: null query, SecurityException, falende halve cursor, ontbrekende app-opslag, ontbrekende permissie, unmounted opslag; SDK33 ook verdwenen benoemd MediaStore-volume. Gebruikerstitel blijft na herstel; complete inventaris ruimt werkelijk verdwenen en laatste record op. |
| `parser` | 8 threads / 16.000 publieke RSS-parses; alle epochs exact tegen constanten, inclusief offsets, zone-afkorting en datum zonder weekdag; ongeldige/lege datumfallback. Exceptions tellen als fout. |
| `feeds` | 30→250 en 250→30, flow/fetch, geheugen en schijfheropening, geforceerde kleine refresh, oudere repo-instance versus grotere schijfcache; limieten 1/30/0/-1 en HTTP503-cache/downloadfallbacks. |
| `feed-parallel` | Een geblokkeerde feed mag een andere feed niet blokkeren. |

Elke groep gebruikt `check`; een fout leidt tot **niet-nul exitcode**, niet tot een geslaagde defectprobe. Parallelle RSS-fouten zijn schema-afhankelijk; alleen exact nul is acceptabel voor de fix.

## Baseline reproduceren zonder reset of productiewijzigingen

Vanuit deze worktree, met zelfgekozen bestaande outputdirectory en lege baseline-directory:

```sh
git archive --format=tar --output=/absoluut/baseline.tar d1ce0b2 app/src/main/java/nl/jelle/radiomuziek
tar -xf /absoluut/baseline.tar -C /absoluut/baseline-source
python3 tests/data-regression/run.py --case all --source-root /absoluut/baseline-source --out /absoluut/baseline-red
```

Dezelfde actuele assertions compileren dan de exacte productieblobs uit het archief. Bij de hervatting faalden acht van negen groepen op baseline (exit 1), waaronder 1.107 verkeerde epochs. Een daaropvolgende scherpere assertie tegen de gedeeltelijke fix bewees nog een echt cachedefect: een oudere instance schreef slechts 30 van 80 items terug op schijf (exit 1). De capaciteitskeuze bij refresh leest daarom de laatste gedeelde schijfcache in plaats van alleen de oude instance-snapshot.

Lokale ruwe evidence van deze hervatting staat buiten de productrepo onder `../evidence/data/`: `12-resumed-initial`, `13-expanded-red` (ondanks de naam exit 0; vond het verborgen schijfdefect niet), `14-disk-snapshot-red` en `15-baseline-red`. Het manifest en `results.txt` zijn doorslaggevend, niet een directorynaam.

## Lokale verificatie vóór deze review

```sh
python3 tests/data-regression/run.py --case feeds --out /home/henkie/.hermes/work/cadence-radio/evidence/data/16-disk-snapshot-green
python3 tests/data-regression/run.py --case all --out /home/henkie/.hermes/work/cadence-radio/evidence/data/17-final-green
git diff --check
```

Waargenomen: gerichte feedgroep `SUITE groups=1 failed=0`; volledige suite `SUITE groups=9 failed=0`; RSS-stress `threads=8 parses=16000 wrong_epochs=0`; alle commands exit 0. De volledige suite omvat de schijfinventarisassertie die vóór de laatste productiepatch nog `expected=80 actual=30` gaf. Dit is JVM-regressiebewijs onder bovenstaande doubles, geen Android- of Gradle-GREEN.

## FR5 + begrensde FR4-review op baseline f3f0ba1

De oude Environment-double gaf dezelfde mountstatus voor elk File, waardoor een productiefout onzichtbaar bleef. Nu geven relatieve en interne paden MEDIA_UNKNOWN, en alleen geregistreerde externe roots hun eigen mountstatus. Context-fixtures hebben afzonderlijke interne files/cache- en externe mappen. Productie sluit relatieve MediaStore-paden en canoniek begrensde files/cache-paden uit van de bestandssysteem-volumecheck; de onafhankelijke benoemde MediaStore-volumecheck blijft staan.

RecordingReceiver compileert nu ook rechtstreeks als productiebron. Intent/BroadcastReceiver, alarm/service/activity, scheduler en een deterministisch gequeue-de MainDispatcher zijn expliciete doubles. De runner registreert een MainDispatcherFactory via ServiceLoader en schakelt de Android-fast-loader uit, omdat de Android-stubs anders diens platformdetectie activeren. Dit test caller-, DataStore- en bijeffectvolgorde, niet AlarmManager, Looper of service-lifecycle. De scheduler-double berekent geen uitvoertijdstippen; assertions inspecteren actuele payloads, ordering en nextFrom.

Ruwe logs, commands en bronchecksums staan onder `/home/henkie/.hermes/work/cadence-radio/evidence/data/`:

- `review-fr5-realistic-red`: realistische fixture tegen ongewijzigde productiebron uit git-archive van f3f0ba1; relatieve/files/cache-gevallen falen met onterecht `recording-volume-unmounted`, exit 1; echte externe controls blijven behouden.
- `review-fr5-green`: gerichte padgroep na FR5-fix, exit 0.
- `review-fr4-red`: alleen een fixture-initialisatiefout (ontbrekende Main dispatcher), **geen gedrags-RED**.
- `review-fr4-behavior-red`: echte nog ongewijzigde RecordingReceiver faalt op beide stale writes, veldverlies, stale herhaalpayload en herplanning na delete/disable, exit 1.
- `review-fr4-green`: gerichte receivergroep na de productiepatch, exit 0.
- `review-final-green`: volledige actuele suite met de negen bestaande en twee nieuwe groepen. Zie `results.txt` en `manifest.json` voor de waargenomen uitslag.

Reproduceer de huidige assertions tegen de gearchiveerde bron met:

```sh
python3 tests/data-regression/run.py --case receiver --source-root /home/henkie/.hermes/work/cadence-radio/evidence/data/review-baseline-source --out /absoluut/nieuw/receiver-red
python3 tests/data-regression/run.py --case scan-paths --source-root /home/henkie/.hermes/work/cadence-radio/evidence/data/review-baseline-source --out /absoluut/nieuw/paths-red
python3 tests/data-regression/run.py --case all --out /absoluut/nieuw/final-green
```

Afzonderlijk ouderbewijs, door de integrator gemeld: emulator API35 `PlatformRecordingStorageTest`, 1 Android-test geslaagd; `evidence/android/storage-platform-instrumentation.log`. De platformprobe vond MEDIA_UNKNOWN voor `Music/Opnames/missing-fixture.mp3` en `File(context.filesDir, "Opnames/missing-fixture.mp3")`, tegenover MEDIA_MOUNTED voor `getExternalFilesDir(null)`. Dit ondersteunt die fixturegrens; de hier uitgevoerde regressies zelf blijven JVM-doubles. Er is in deze worktree geen Gradle/device-test of push uitgevoerd. De bestaande eenmaal-afgeleverde alarm-/stop-UX is niet herontworpen.
