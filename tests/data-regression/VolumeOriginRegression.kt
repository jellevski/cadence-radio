package regression

import android.content.Context
import android.database.MapCursor
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import nl.jelle.radiomuziek.recording.*
import java.io.File

private const val PRIMARY = "external_primary"
private const val CARD = "1234-abcd"
private fun row(id: Long, volume: String?) = mapOf(
    "_id" to id, "volume_name" to volume, "title" to "Recording $id",
    "artist" to "Station", "size" to 12L, "duration" to 1000L,
    "date_modified" to id, "mime_type" to "audio/mpeg", "relative_path" to "Music/Opnames/"
)
private fun mediaInventory(c: Context, rows: List<Map<String, Any?>>) {
    c.contentResolver.queryWithProjection = { uri, projection ->
        check(uri.toString() == MediaStore.Audio.Media.EXTERNAL_CONTENT_URI.toString())
        // A merged query returns only mounted volumes, and only projected columns.
        val columns = requireNotNull(projection).toList()
        MapCursor(rows.filter { it["volume_name"] in c.mountedVolumes }
            .map { it.filterKeys { key -> key in columns } }, projection = columns)
    }
}
private fun clear(db: RecordingDatabaseHelper) = db.getAll().forEach { db.deleteById(it.id) }

suspend fun scanOrigin(root: File) {
    val c = context(root)
    val repo = RecordingRepository(c)
    val db = RecordingDatabaseHelper.getInstance(c)
    Environment.root = File(root, "public").also { it.mkdirs() }
    Environment.state = Environment.MEDIA_MOUNTED
    for (sdk in listOf(29, 33)) {
        Build.VERSION.SDK_INT = sdk
        clear(db)
        c.mountedVolumes = setOf(PRIMARY, CARD)
        mediaInventory(c, listOf(row(1, PRIMARY), row(2, CARD)))
        val first = repo.loadRecordedFiles()
        check(first.map { it.id }.toSet() == setOf("1", "2"))
        check(db.updateCustomTitle("2", "Mijn SD-opname"))

        c.mountedVolumes = setOf(PRIMARY) // primary remains mounted; merged query succeeds
        val detached = repo.loadRecordedFiles()
        check(db.getById("2")?.customTitle == "Mijn SD-opname") {
            "SDK=$sdk real discover -> SD detach discarded title; ingress URI=${first.first { it.id == "2" }.uriString} remaining=${detached.map { it.id }}"
        }
        check(!repo.discoveryStatus.value.complete)
        check("missing-volume:$CARD" in repo.discoveryStatus.value.issues)
        check(detached.map { it.id }.toSet() == setOf("1", "2"))

        c.mountedVolumes = setOf(PRIMARY, CARD)
        val restored = repo.loadRecordedFiles()
        check(repo.discoveryStatus.value.complete)
        check(restored.size == 2 && restored.map { it.id }.toSet() == first.map { it.id }.toSet())
        check(restored.first { it.id == "2" }.customTitle == "Mijn SD-opname")
        check(restored.first { it.id == "2" }.uriString == "content://media/$CARD/audio/media/2")
        check(restored.first { it.id == "1" }.uriString == "content://media/$PRIMARY/audio/media/1")
        check(db.getAll().none { it.uriString.startsWith("content://media/external/") })
        println("PASS SDK=$sdk real discovery -> detach -> restore retains origin, id and customTitle without aliases")
    }
    // Independent fully reachable primary scans must still prune, including last-empty.
    clear(db)
    c.mountedVolumes = setOf(PRIMARY)
    mediaInventory(c, listOf(row(11, PRIMARY), row(12, PRIMARY)))
    repo.loadRecordedFiles()
    check(repo.discoveryStatus.value.complete)
    check(db.updateCustomTitle("12", "Last primary"))
    mediaInventory(c, listOf(row(12, PRIMARY)))
    repo.loadRecordedFiles()
    check(repo.discoveryStatus.value.complete && db.getById("11") == null)
    check(db.getById("12")?.customTitle == "Last primary")
    mediaInventory(c, emptyList())
    repo.loadRecordedFiles()
    check(repo.discoveryStatus.value.complete && db.getAll().isEmpty())
    println("PASS known-primary complete scans prune deleted records, including last-empty")
}

suspend fun scanOriginMigration(root: File) {
    val c = context(root)
    val repo = RecordingRepository(c)
    val db = RecordingDatabaseHelper.getInstance(c)
    Environment.root = File(root, "public").also { it.mkdirs() }
    Environment.state = Environment.MEDIA_MOUNTED
    val failures = mutableListOf<String>()
    for (legacyId in listOf("42", "legacy-filename-hash")) {
        try {
            Build.VERSION.SDK_INT = 33
            clear(db)
            c.mountedVolumes = setOf(PRIMARY, CARD)
            db.insertOrUpdate(recorded(legacyId, "Music/Opnames/old.mp3").copy(
                uriString = "content://media/external/audio/media/42", source = RecordingSource.RADIO))
            check(db.updateCustomTitle(legacyId, "Legacy user title"))
            mediaInventory(c, listOf(row(42, CARD)))
            val migrated = repo.loadRecordedFiles().single()
            check(migrated.id == legacyId && migrated.customTitle == "Legacy user title") {
                "migration must preserve legacy id=$legacyId and title; actual=$migrated"
            }
            check(migrated.uriString == "content://media/$CARD/audio/media/42")
        check(migrated.source == RecordingSource.RADIO)
            check(!repo.discoveryStatus.value.complete) { "legacy alias migration must be conservative on first origin discovery" }
            c.mountedVolumes = setOf(PRIMARY)
            repo.loadRecordedFiles()
            check(db.getAll().single().customTitle == "Legacy user title")
            c.mountedVolumes = setOf(PRIMARY, CARD)
            val restored = RecordingRepository(c).loadRecordedFiles().single()
            check(restored.id == legacyId && restored.customTitle == "Legacy user title")
            check(restored.uriString == migrated.uriString)
            println("PASS legacy alias id=$legacyId migrates origin and survives detach/restore without duplicates")
        } catch (e: IllegalStateException) {
            failures += e.message ?: e.toString()
        }
    }
    try {
        clear(db)
        c.mountedVolumes = setOf(PRIMARY)
        db.insertOrUpdate(recorded("unknown-history").copy(uriString = "content://media/external/audio/media/77"))
        check(db.updateCustomTitle("unknown-history", "Unknown origin title"))
        mediaInventory(c, emptyList())
        val unknown = repo.loadRecordedFiles()
        check(unknown.singleOrNull()?.customTitle == "Unknown origin title" && !repo.discoveryStatus.value.complete) {
            "legacy external alias without history must not be pruned or called complete"
        }
        check(repo.discoveryStatus.value.issues.any { it == "missing-volume-origin" })
        c.mountedVolumes = setOf(PRIMARY, CARD)
        mediaInventory(c, listOf(row(77, CARD)))
        val found = repo.loadRecordedFiles().single()
        check(found.id == "unknown-history" && found.customTitle == "Unknown origin title") { "rediscovery lost legacy id/title: $found" }
        check(found.uriString == "content://media/$CARD/audio/media/77") { "rediscovery did not assign origin: ${found.uriString}" }
        val resolvedRepo = RecordingRepository(c)
        val resolved = resolvedRepo.loadRecordedFiles().single()
        check(resolved.uriString == found.uriString && resolvedRepo.discoveryStatus.value.complete) {
            "resolved scan not complete: resolved=$resolved status=${resolvedRepo.discoveryStatus.value}"
        }
        println("PASS ambiguous legacy alias retained until rediscovered with actual volume origin")
    } catch (e: IllegalStateException) {
        failures += e.message ?: e.toString()
    }
    check(failures.isEmpty()) { failures.joinToString("\n") }
}

suspend fun scanOriginMissing(root: File) {
    val c = context(root)
    val repo = RecordingRepository(c)
    val db = RecordingDatabaseHelper.getInstance(c)
    Build.VERSION.SDK_INT = 33
    Environment.root = File(root, "public").also { it.mkdirs() }
    Environment.state = Environment.MEDIA_MOUNTED
    for (mode in listOf("missing-column-empty", "missing-column-row", "null", "empty", "blank", "synthetic-external")) {
        clear(db)
        db.insertOrUpdate(recorded("500").copy(uriString = "content://media/$PRIMARY/audio/media/500"))
        check(db.updateCustomTitle("500", "Known origin title"))
        val volume = when (mode) { "empty" -> ""; "blank" -> " "; "synthetic-external" -> "external"; else -> null }
        c.contentResolver.queryWithProjection = { _, projection ->
            check("volume_name" in requireNotNull(projection))
            val columns = projection.filterNot { mode.startsWith("missing-column") && it == "volume_name" }
            MapCursor(if (mode == "missing-column-empty") emptyList() else listOf(row(500, volume)), projection = columns)
        }
        repo.loadRecordedFiles()
        check(!repo.discoveryStatus.value.complete) { "$mode must report incomplete origin" }
        check(db.getAll().single().customTitle == "Known origin title")
        check(db.getAll().single().uriString == "content://media/$PRIMARY/audio/media/500") {
            "$mode must not downgrade an existing known-volume URI"
        }
        println("PASS $mode conservatively retains known origin and title")
    }
    clear(db)
    Build.VERSION.SDK_INT = 26
    c.contentResolver.queryWithProjection = { _, projection ->
        check("volume_name" !in requireNotNull(projection))
        MapCursor(listOf(row(26, null)), projection = projection.toList())
    }
    val legacy = repo.loadRecordedFiles().single()
    check(repo.discoveryStatus.value.complete && legacy.uriString == "content://media/external/audio/media/26")
    println("PASS SDK26 legacy discovery does not require or project volume_name")
}