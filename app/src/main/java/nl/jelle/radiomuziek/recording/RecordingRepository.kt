package nl.jelle.radiomuziek.recording

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import nl.jelle.radiomuziek.data.dataStore
import java.io.File

/**
 * Repository voor het beheren van opnameregels in DataStore, de status van lopende opnames,
 * en het uitlezen, synchroniseren, hernoemen en verwijderen van opnames via de Resultaten-DB
 * en MediaStore (inclusief opnames die buiten de app zijn gemaakt).
 */
class RecordingRepository(private val context: Context) {

    private val dbHelper: RecordingDatabaseHelper = RecordingDatabaseHelper.getInstance(context)

    companion object {
        private val KEY_RECORDING_RULES = stringPreferencesKey("pref_recording_rules_json")
        private val KEY_LAST_RECORDED_FILE = stringPreferencesKey("pref_last_recorded_file_json")

        @Volatile
        private var INSTANCE: RecordingRepository? = null

        fun getInstance(context: Context): RecordingRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: RecordingRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val _activeRecordingState = MutableStateFlow(ActiveRecordingState())
    val activeRecordingState: StateFlow<ActiveRecordingState> = _activeRecordingState.asStateFlow()

    fun setActiveRecording(state: ActiveRecordingState) {
        _activeRecordingState.value = state
    }

    fun clearActiveRecording() {
        _activeRecordingState.value = ActiveRecordingState()
    }

    val rulesFlow: Flow<List<RecordingRule>> = context.dataStore.data.map { preferences ->
        val rawJson = preferences[KEY_RECORDING_RULES]
        RecordingRuleSerializer.deserializeList(rawJson)
    }

    suspend fun getAllRules(): List<RecordingRule> {
        val preferences = context.dataStore.data.first()
        val rawJson = preferences[KEY_RECORDING_RULES]
        return RecordingRuleSerializer.deserializeList(rawJson)
    }

    suspend fun saveRule(rule: RecordingRule) {
        val current = getAllRules().toMutableList()
        val index = current.indexOfFirst { it.id == rule.id }
        if (index >= 0) {
            current[index] = rule
        } else {
            current.add(rule)
        }
        val serialized = RecordingRuleSerializer.serializeList(current)
        context.dataStore.edit { preferences ->
            preferences[KEY_RECORDING_RULES] = serialized
        }
        if (rule.enabled) {
            RecordingScheduler.scheduleRule(context, rule)
        } else {
            RecordingScheduler.cancelRule(context, rule.id)
        }
    }

    suspend fun toggleRule(ruleId: String, enabled: Boolean) {
        val rule = getAllRules().firstOrNull { it.id == ruleId } ?: return
        saveRule(rule.copy(enabled = enabled))
    }

    suspend fun deleteRule(ruleId: String) {
        val current = getAllRules().filterNot { it.id == ruleId }
        val serialized = RecordingRuleSerializer.serializeList(current)
        context.dataStore.edit { preferences ->
            preferences[KEY_RECORDING_RULES] = serialized
        }
        RecordingScheduler.cancelRule(context, ruleId)
    }

    suspend fun setLastRecordedFile(file: RecordedFile) {
        // 1. Opslaan in DataStore
        val serialized = serializeRecordedFile(file)
        context.dataStore.edit { preferences ->
            preferences[KEY_LAST_RECORDED_FILE] = serialized
        }

        // 2. Direct invoegen/bijwerken in de Resultaten-database
        withContext(Dispatchers.IO) {
            dbHelper.insertOrUpdate(file)
            try {
                context.contentResolver.notifyChange(RecordingResultsProvider.CONTENT_URI, null)
            } catch (_: Exception) {
            }
        }
    }

    suspend fun getLastRecordedFile(): RecordedFile? {
        val preferences = context.dataStore.data.first()
        val raw = preferences[KEY_LAST_RECORDED_FILE] ?: return null
        return deserializeRecordedFile(raw)
    }

    /**
     * Leest alle voltooide opnamebestanden in uit:
     * 1. MediaStore (in-app radio-opnames én opnames gemaakt buiten de app via MediaStore.Audio)
     * 2. App-specifieke fallback mappen (getExternalFilesDir("Opnames") / "Recordings")
     * 3. Openbare opnamemappen (Environment.DIRECTORY_RECORDINGS en Music/Opnames)
     *
     * Synchroniseert vervolgens met de Resultaten-DB (RecordingDatabaseHelper)
     * zodat aangepaste titels behouden blijven en verwijderde bestanden worden opgeruimd.
     */
    suspend fun loadRecordedFiles(): List<RecordedFile> = withContext(Dispatchers.IO) {
        val discovered = mutableListOf<RecordedFile>()
        val seenPaths = mutableSetOf<String>()
        val seenUris = mutableSetOf<String>()

        // 1. Uitlezen via MediaStore
        try {
            val isLegacy = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
            val queryUri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

            val projection = if (isLegacy) {
                arrayOf(
                    MediaStore.Audio.Media._ID,
                    MediaStore.Audio.Media.TITLE,
                    MediaStore.Audio.Media.ARTIST,
                    MediaStore.Audio.Media.DATA,
                    MediaStore.Audio.Media.SIZE,
                    MediaStore.Audio.Media.DURATION,
                    MediaStore.Audio.Media.DATE_MODIFIED,
                    MediaStore.Audio.Media.MIME_TYPE
                )
            } else {
                arrayOf(
                    MediaStore.Audio.Media._ID,
                    MediaStore.Audio.Media.TITLE,
                    MediaStore.Audio.Media.ARTIST,
                    MediaStore.Audio.Media.SIZE,
                    MediaStore.Audio.Media.DURATION,
                    MediaStore.Audio.Media.DATE_MODIFIED,
                    MediaStore.Audio.Media.MIME_TYPE,
                    MediaStore.Audio.Media.RELATIVE_PATH
                )
            }

            // Uitgebreide selectie: in-app opnames (%Music/Opnames%), algemene opnamemappen (%Recordings%),
            // spraakrecorders (%SoundRecorder%, %VoiceRecorder%) en IS_RECORDING flag.
            val (selection, selectionArgs) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val sel = "(${MediaStore.Audio.Media.RELATIVE_PATH} LIKE ? OR " +
                        "${MediaStore.Audio.Media.RELATIVE_PATH} LIKE ? OR " +
                        "${MediaStore.Audio.Media.RELATIVE_PATH} LIKE ? OR " +
                        "${MediaStore.Audio.Media.RELATIVE_PATH} LIKE ? OR " +
                        "${MediaStore.Audio.Media.IS_RECORDING} != 0)"
                val args = arrayOf("%Music/Opnames%", "%Recordings%", "%VoiceRecorder%", "%SoundRecorder%")
                Pair(sel, args)
            } else {
                val sel = "(${MediaStore.Audio.Media.DATA} LIKE ? OR " +
                        "${MediaStore.Audio.Media.DATA} LIKE ? OR " +
                        "${MediaStore.Audio.Media.DATA} LIKE ? OR " +
                        "${MediaStore.Audio.Media.DATA} LIKE ?)"
                val args = arrayOf("%/Music/Opnames/%", "%/Recordings/%", "%/VoiceRecorder/%", "%/SoundRecorder/%")
                Pair(sel, args)
            }

            context.contentResolver.query(
                queryUri,
                projection,
                selection,
                selectionArgs,
                "${MediaStore.Audio.Media.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val dataCol = if (isLegacy) cursor.getColumnIndex(MediaStore.Audio.Media.DATA) else -1
                val relPathCol = if (!isLegacy) cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH) else -1
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
                val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val rawTitle = cursor.getString(titleCol) ?: "Opname"
                    val artist = cursor.getString(artistCol)
                    val path = if (dataCol >= 0) cursor.getString(dataCol) ?: "" else ""
                    val relativePath = if (relPathCol >= 0) cursor.getString(relPathCol) else null
                    val size = cursor.getLong(sizeCol)
                    val duration = cursor.getLong(durationCol)
                    val dateSec = cursor.getLong(dateCol)
                    val mimeType = if (mimeCol >= 0) cursor.getString(mimeCol) else null

                    val file = if (path.isNotEmpty()) File(path) else null
                    val hasFile = file == null || (file.exists() && file.length() > 0)
                    if (hasFile) {
                        val contentUri = ContentUris.withAppendedId(queryUri, id).toString()
                        val uniqueKey = if (path.isNotEmpty()) path else contentUri

                        if (seenPaths.add(uniqueKey) && seenUris.add(contentUri)) {
                            val filenameForCheck = file?.name ?: rawTitle
                            val isWishlist = RecordingUtils.isWishlistFilename(filenameForCheck)
                            val wishlistDetails = if (isWishlist) RecordingUtils.parseWishlistDetailsFromFilename(filenameForCheck) else null
                            val displayTitle = if (wishlistDetails != null) "${wishlistDetails.first} - ${wishlistDetails.second}" else rawTitle

                            val (source, stationName) = RecordingUtils.classifySource(
                                filename = filenameForCheck,
                                path = path,
                                relativePath = relativePath,
                                isWishlist = isWishlist,
                                mediaStoreArtist = artist
                            )

                            discovered.add(
                                RecordedFile(
                                    id = id.toString(),
                                    title = displayTitle,
                                    stationName = stationName,
                                    filePath = path,
                                    uriString = contentUri,
                                    dateEpochMs = dateSec * 1000L,
                                    durationMs = duration,
                                    sizeBytes = size,
                                    isWishlist = isWishlist,
                                    wishlistArtist = wishlistDetails?.first,
                                    wishlistTitle = wishlistDetails?.second,
                                    source = source,
                                    mimeType = mimeType
                                )
                            )
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }

        // 2. Uitlezen uit app-specifieke en openbare opslaglocaties (fallback en direct bestandssysteem)
        val directoriesToScan = mutableListOf<File>()

        try {
            context.getExternalFilesDir("Opnames")?.let { directoriesToScan.add(it) }
            context.getExternalFilesDir("Recordings")?.let { directoriesToScan.add(it) }
            context.filesDir.resolve("Opnames").let { if (it.exists()) directoriesToScan.add(it) }

            // Publieke Android mappen
            try {
                val extRecordings = Environment.getExternalStoragePublicDirectory("Recordings")
                if (extRecordings != null && extRecordings.exists()) directoriesToScan.add(extRecordings)
            } catch (_: Exception) {}

            try {
                val musicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
                if (musicDir != null && musicDir.exists()) {
                    val musicOpnames = File(musicDir, "Opnames")
                    if (musicOpnames.exists()) directoriesToScan.add(musicOpnames)
                    val musicRecordings = File(musicDir, "Recordings")
                    if (musicRecordings.exists()) directoriesToScan.add(musicRecordings)
                }
            } catch (_: Exception) {}
        } catch (_: Exception) {}

        for (dir in directoriesToScan) {
            try {
                if (dir.exists() && dir.isDirectory) {
                    val files = dir.listFiles { f ->
                        f.isFile && RecordingUtils.isSupportedAudioExtension(f.extension)
                    } ?: emptyArray()

                    for (f in files) {
                        if (f.length() > 0 && seenPaths.add(f.absolutePath)) {
                            val nameWithoutExt = f.nameWithoutExtension
                            val isWishlist = RecordingUtils.isWishlistFilename(f.name)
                            val wishlistDetails = if (isWishlist) RecordingUtils.parseWishlistDetailsFromFilename(f.name) else null
                            val displayTitle = if (wishlistDetails != null) "${wishlistDetails.first} - ${wishlistDetails.second}" else nameWithoutExt

                            val (source, stationName) = RecordingUtils.classifySource(
                                filename = f.name,
                                path = f.absolutePath,
                                relativePath = null,
                                isWishlist = isWishlist,
                                mediaStoreArtist = null
                            )

                            val fileUri = Uri.fromFile(f).toString()
                            seenUris.add(fileUri)

                            discovered.add(
                                RecordedFile(
                                    id = f.absolutePath.hashCode().toString(),
                                    title = displayTitle,
                                    stationName = stationName,
                                    filePath = f.absolutePath,
                                    uriString = fileUri,
                                    dateEpochMs = f.lastModified(),
                                    durationMs = 0L,
                                    sizeBytes = f.length(),
                                    isWishlist = isWishlist,
                                    wishlistArtist = wishlistDetails?.first,
                                    wishlistTitle = wishlistDetails?.second,
                                    source = source,
                                    mimeType = RecordingUtils.detectMimeType(f.extension)
                                )
                            )
                        }
                    }
                }
            } catch (_: Exception) {}
        }

        // 3. Synchroniseren met de Resultaten-DB (RecordingDatabaseHelper)
        val syncedList = dbHelper.syncWithDiscovered(discovered)
        syncedList.sortedByDescending { it.dateEpochMs }
    }

    /**
     * Hernoemt een opname (zowel weergavetitel in de database als fysiek bestand/MediaStore metadata waar mogelijk).
     */
    suspend fun renameRecordedFile(file: RecordedFile, newTitle: String): Boolean = withContext(Dispatchers.IO) {
        val cleanTitle = newTitle.trim()
        if (cleanTitle.isBlank()) return@withContext false

        var updatedPath = file.filePath
        var updatedUri = file.uriString

        // 1. Probeer fysiek bestand op te schijf te hernoemen
        if (file.filePath.isNotBlank()) {
            try {
                val currentFile = File(file.filePath)
                if (currentFile.exists()) {
                    val ext = currentFile.extension.ifBlank { "mp3" }
                    val newFileName = "${RecordingUtils.toSlug(cleanTitle)}.$ext"
                    val parent = currentFile.parentFile
                    if (parent != null) {
                        val targetFile = File(parent, newFileName)
                        if (!targetFile.exists() && currentFile.renameTo(targetFile)) {
                            updatedPath = targetFile.absolutePath
                            if (file.uriString.startsWith("file://")) {
                                updatedUri = Uri.fromFile(targetFile).toString()
                            }
                        }
                    }
                }
            } catch (_: Exception) {}
        }

        // 2. Probeer MediaStore TITLE en DISPLAY_NAME bij te werken indien content:// URI
        if (file.uriString.startsWith("content://")) {
            try {
                val contentUri = Uri.parse(file.uriString)
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.TITLE, cleanTitle)
                }
                context.contentResolver.update(contentUri, values, null, null)
            } catch (_: Exception) {}
        }

        // 3. Altijd bijwerken in de Resultaten-DB
        val success = dbHelper.updateCustomTitle(
            id = file.id,
            newTitle = cleanTitle,
            newPath = if (updatedPath != file.filePath) updatedPath else null,
            newUri = if (updatedUri != file.uriString) updatedUri else null
        )

        try {
            context.contentResolver.notifyChange(RecordingResultsProvider.CONTENT_URI, null)
        } catch (_: Exception) {}

        success
    }

    /**
     * Verwijdert een opname permanent (fysiek bestand, MediaStore-verwijzing en database-rij).
     */
    suspend fun deleteRecordedFile(file: RecordedFile): Boolean = withContext(Dispatchers.IO) {
        // 1. Verwijder fysiek bestand
        if (file.filePath.isNotBlank()) {
            try {
                val f = File(file.filePath)
                if (f.exists()) {
                    f.delete()
                }
            } catch (_: Exception) {}
        }

        // 2. Verwijder via MediaStore
        if (file.uriString.startsWith("content://")) {
            try {
                context.contentResolver.delete(Uri.parse(file.uriString), null, null)
            } catch (_: Exception) {}
        }

        // 3. Verwijder uit Resultaten-DB
        val deleted = dbHelper.deleteById(file.id) || dbHelper.deleteByUri(file.uriString)

        try {
            context.contentResolver.notifyChange(RecordingResultsProvider.CONTENT_URI, null)
        } catch (_: Exception) {}

        deleted
    }

    /**
     * Direct zoeken en sorteren binnen de opnames via de Resultaten-DB.
     */
    fun searchAndSortRecordings(
        query: String? = null,
        sortOrder: RecordingSortOrder = RecordingSortOrder.DATE_DESC,
        filterSource: RecordingSourceFilter = RecordingSourceFilter.ALL
    ): List<RecordedFile> {
        return dbHelper.queryRecordings(query, sortOrder, filterSource)
    }

    private fun serializeRecordedFile(file: RecordedFile): String {
        return buildString {
            append("{")
            append("\"id\":\"").append(file.id).append("\",")
            append("\"title\":\"").append(file.title).append("\",")
            append("\"stationName\":\"").append(file.stationName).append("\",")
            append("\"filePath\":\"").append(file.filePath).append("\",")
            append("\"uriString\":\"").append(file.uriString).append("\",")
            append("\"dateEpochMs\":").append(file.dateEpochMs).append(",")
            append("\"durationMs\":").append(file.durationMs).append(",")
            append("\"sizeBytes\":").append(file.sizeBytes).append(",")
            append("\"isWishlist\":").append(if (file.isWishlist) "true" else "false").append(",")
            append("\"source\":\"").append(file.source.name).append("\"")
            if (file.customTitle != null) append(",\"customTitle\":\"").append(file.customTitle).append("\"")
            if (file.wishlistArtist != null) append(",\"wishlistArtist\":\"").append(file.wishlistArtist).append("\"")
            if (file.wishlistTitle != null) append(",\"wishlistTitle\":\"").append(file.wishlistTitle).append("\"")
            if (file.mimeType != null) append(",\"mimeType\":\"").append(file.mimeType).append("\"")
            append("}")
        }
    }

    private fun deserializeRecordedFile(raw: String): RecordedFile? {
        val node = try {
            JsonMiniParser.parse(raw) as? JsonNode.ObjectNode ?: return null
        } catch (_: Exception) {
            return null
        }
        val id = node.getString("id") ?: return null
        val title = node.getString("title") ?: return null
        val stationName = node.getString("stationName") ?: return null
        val filePath = node.getString("filePath") ?: return null
        val uriString = node.getString("uriString") ?: return null
        val dateEpochMs = node.getLong("dateEpochMs") ?: 0L
        val durationMs = node.getLong("durationMs") ?: 0L
        val sizeBytes = node.getLong("sizeBytes") ?: 0L
        val isWishlist = node.getBoolean("isWishlist") ?: false
        val sourceStr = node.getString("source") ?: (if (isWishlist) RecordingSource.WISHLIST.name else RecordingSource.RADIO.name)
        val source = try { RecordingSource.valueOf(sourceStr) } catch (_: Exception) { RecordingSource.RADIO }
        val customTitle = node.getString("customTitle")
        val wishlistArtist = node.getString("wishlistArtist")
        val wishlistTitle = node.getString("wishlistTitle")
        val mimeType = node.getString("mimeType")

        return RecordedFile(
            id = id,
            title = title,
            stationName = stationName,
            filePath = filePath,
            uriString = uriString,
            dateEpochMs = dateEpochMs,
            durationMs = durationMs,
            sizeBytes = sizeBytes,
            isWishlist = isWishlist,
            wishlistArtist = wishlistArtist,
            wishlistTitle = wishlistTitle,
            source = source,
            customTitle = customTitle,
            mimeType = mimeType
        )
    }
}
