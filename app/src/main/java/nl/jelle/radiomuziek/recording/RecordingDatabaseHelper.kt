package nl.jelle.radiomuziek.recording

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.net.Uri
import java.util.Locale

/**
 * SQLite database helper voor het beheren en indexeren van alle opnameresultaten
 * (zowel radio-opnames, wishlist-opnames als extern gemaakte opnames).
 */
class RecordingDatabaseHelper private constructor(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        const val DATABASE_NAME = "radiomuziek_recording_results.db"
        const val DATABASE_VERSION = 1

        const val TABLE_RECORDING_RESULTS = "recording_results"

        const val COL_ROW_ID = "_id"
        const val COL_RESULT_ID = "result_id"
        const val COL_TITLE = "title"
        const val COL_CUSTOM_TITLE = "custom_title"
        const val COL_STATION_NAME = "station_name"
        const val COL_FILE_PATH = "file_path"
        const val COL_URI_STRING = "uri_string"
        const val COL_DATE_EPOCH_MS = "date_epoch_ms"
        const val COL_DURATION_MS = "duration_ms"
        const val COL_SIZE_BYTES = "size_bytes"
        const val COL_SOURCE = "source"
        const val COL_IS_WISHLIST = "is_wishlist"
        const val COL_WISHLIST_ARTIST = "wishlist_artist"
        const val COL_WISHLIST_TITLE = "wishlist_title"
        const val COL_MIME_TYPE = "mime_type"
        const val COL_CREATED_EPOCH_MS = "created_epoch_ms"

        @Volatile
        private var instance: RecordingDatabaseHelper? = null

        fun getInstance(context: Context): RecordingDatabaseHelper {
            return instance ?: synchronized(this) {
                instance ?: RecordingDatabaseHelper(context.applicationContext).also { instance = it }
            }
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_RECORDING_RESULTS (
                $COL_ROW_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_RESULT_ID TEXT UNIQUE NOT NULL,
                $COL_TITLE TEXT NOT NULL,
                $COL_CUSTOM_TITLE TEXT,
                $COL_STATION_NAME TEXT,
                $COL_FILE_PATH TEXT,
                $COL_URI_STRING TEXT NOT NULL,
                $COL_DATE_EPOCH_MS INTEGER NOT NULL,
                $COL_DURATION_MS INTEGER NOT NULL DEFAULT 0,
                $COL_SIZE_BYTES INTEGER NOT NULL DEFAULT 0,
                $COL_SOURCE TEXT NOT NULL DEFAULT 'RADIO',
                $COL_IS_WISHLIST INTEGER NOT NULL DEFAULT 0,
                $COL_WISHLIST_ARTIST TEXT,
                $COL_WISHLIST_TITLE TEXT,
                $COL_MIME_TYPE TEXT,
                $COL_CREATED_EPOCH_MS INTEGER NOT NULL
            );
            """.trimIndent()
        )

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_rec_date ON $TABLE_RECORDING_RESULTS($COL_DATE_EPOCH_MS DESC);")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_rec_title ON $TABLE_RECORDING_RESULTS($COL_TITLE);")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_rec_source ON $TABLE_RECORDING_RESULTS($COL_SOURCE);")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_rec_uri ON $TABLE_RECORDING_RESULTS($COL_URI_STRING);")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_RECORDING_RESULTS")
        onCreate(db)
    }

    /**
     * Voegt een opnameresultaat toe of werkt een bestaande bij op basis van result_id.
     */
    fun insertOrUpdate(file: RecordedFile): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_RESULT_ID, file.id)
            put(COL_TITLE, file.title)
            if (file.customTitle != null) {
                put(COL_CUSTOM_TITLE, file.customTitle)
            }
            put(COL_STATION_NAME, file.stationName)
            put(COL_FILE_PATH, file.filePath)
            put(COL_URI_STRING, file.uriString)
            put(COL_DATE_EPOCH_MS, file.dateEpochMs)
            put(COL_DURATION_MS, file.durationMs)
            put(COL_SIZE_BYTES, file.sizeBytes)
            put(COL_SOURCE, file.source.name)
            put(COL_IS_WISHLIST, if (file.isWishlist) 1 else 0)
            put(COL_WISHLIST_ARTIST, file.wishlistArtist)
            put(COL_WISHLIST_TITLE, file.wishlistTitle)
            put(COL_MIME_TYPE, file.mimeType)
            put(COL_CREATED_EPOCH_MS, System.currentTimeMillis())
        }

        return db.insertWithOnConflict(
            TABLE_RECORDING_RESULTS,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    /**
     * Voegt een lijst van opnames toe in één database-transactie.
     */
    fun insertOrUpdateBatch(files: List<RecordedFile>) {
        if (files.isEmpty()) return
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (file in files) {
                insertOrUpdate(file)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /**
     * Haalt alle opnameresultaten op gesorteerd op datum aflopend.
     */
    fun getAll(): List<RecordedFile> {
        val list = mutableListOf<RecordedFile>()
        val db = readableDatabase
        db.query(
            TABLE_RECORDING_RESULTS,
            null,
            null,
            null,
            null,
            null,
            "$COL_DATE_EPOCH_MS DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursorToRecordedFile(cursor))
            }
        }
        return list
    }

    /**
     * Haalt één opname op aan de hand van het unieke ID.
     */
    fun getById(id: String): RecordedFile? {
        val db = readableDatabase
        db.query(
            TABLE_RECORDING_RESULTS,
            null,
            "$COL_RESULT_ID = ?",
            arrayOf(id),
            null,
            null,
            null
        ).use { cursor ->
            if (cursor.moveToNext()) {
                return cursorToRecordedFile(cursor)
            }
        }
        return null
    }

    /**
     * Haalt een opname op aan de hand van de URI string.
     */
    fun getByUri(uriString: String): RecordedFile? {
        val db = readableDatabase
        db.query(
            TABLE_RECORDING_RESULTS,
            null,
            "$COL_URI_STRING = ?",
            arrayOf(uriString),
            null,
            null,
            null
        ).use { cursor ->
            if (cursor.moveToNext()) {
                return cursorToRecordedFile(cursor)
            }
        }
        return null
    }

    /**
     * Werkt de aangepaste titel (hernoemen) bij van een opname.
     */
    fun updateCustomTitle(id: String, newTitle: String, newPath: String? = null, newUri: String? = null): Boolean {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_CUSTOM_TITLE, newTitle.trim())
            if (!newPath.isNullOrBlank()) put(COL_FILE_PATH, newPath)
            if (!newUri.isNullOrBlank()) put(COL_URI_STRING, newUri)
        }
        val rows = db.update(
            TABLE_RECORDING_RESULTS,
            values,
            "$COL_RESULT_ID = ?",
            arrayOf(id)
        )
        return rows > 0
    }

    /**
     * Verwijdert een opnameresultaat aan de hand van ID.
     */
    fun deleteById(id: String): Boolean {
        val db = writableDatabase
        val rows = db.delete(
            TABLE_RECORDING_RESULTS,
            "$COL_RESULT_ID = ?",
            arrayOf(id)
        )
        return rows > 0
    }

    /**
     * Verwijdert een opnameresultaat aan de hand van URI.
     */
    fun deleteByUri(uriString: String): Boolean {
        val db = writableDatabase
        val rows = db.delete(
            TABLE_RECORDING_RESULTS,
            "$COL_URI_STRING = ?",
            arrayOf(uriString)
        )
        return rows > 0
    }

    /**
     * Verwijdert een opnameresultaat aan de hand van bestandspad.
     */
    fun deleteByFilePath(filePath: String): Boolean {
        val db = writableDatabase
        val rows = db.delete(
            TABLE_RECORDING_RESULTS,
            "$COL_FILE_PATH = ?",
            arrayOf(filePath)
        )
        return rows > 0
    }

    /**
     * Synchroniseert de database met de actueel op het apparaat aangetroffen bestanden.
     * Behoudt aangepaste titels (customTitle) en ruimt verwijderde bestanden op.
     */
    fun syncWithDiscovered(
        discoveredFiles: List<RecordedFile>,
        discoveryComplete: Boolean = false
    ): List<RecordedFile> {
        val db = writableDatabase
        val existingMap = mutableMapOf<String, RecordedFile>()

        val activeIds = mutableSetOf<String>()
        val mergedList = mutableListOf<RecordedFile>()

        db.beginTransaction()
        try {
            getAll().forEach { existingMap[it.id] = it }
            for (discovered in discoveredFiles) {
                val existing = existingMap[discovered.id]
                    ?: existingMap.values.find { existing ->
                        existing.uriString == discovered.uriString ||
                            (existing.filePath.isNotEmpty() && existing.filePath == discovered.filePath) ||
                            sameLegacyMediaId(existing.uriString, discovered.uriString)
                    }

                val merged = if (existing != null) {
                    val existingVolumeUri = existing.uriString
                        .takeIf { it.startsWith("content://media/") && "/audio/media/" in it && "/external/audio/" !in it }
                    val discoveredIsMergedExternalAlias = discovered.uriString == "content://media/external/audio/media/${discovered.id}"
                    discovered.copy(
                        id = existing.id,
                        uriString = if (existingVolumeUri != null && discoveredIsMergedExternalAlias) existing.uriString else discovered.uriString,
                        customTitle = existing.customTitle ?: discovered.customTitle,
                        source = if (existing.source == RecordingSource.EXTERNAL && discovered.source != RecordingSource.EXTERNAL) discovered.source else existing.source,
                        durationMs = if (discovered.durationMs > 0) discovered.durationMs else existing.durationMs
                    )
                } else {
                    discovered
                }

                activeIds.add(merged.id)
                insertOrUpdate(merged)
                mergedList.add(merged)
            }

            // Ruim items op die fysiek niet meer bestaan
            if (discoveryComplete) {
                val allInDb = existingMap.keys
                for (id in allInDb) {
                    if (!activeIds.contains(id)) {
                        deleteById(id)
                    }
                }
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }

        // Partial inventories add/update discoveries, but keep unseen records visible.
        return getAll().sortedByDescending { it.dateEpochMs }
    }

    private fun legacyMergedExternalId(uri: String): String? {
        val parsed = runCatching { Uri.parse(uri) }.getOrNull() ?: return null
        val segments = parsed.pathSegments
        return if (segments.size >= 4 && segments[0] == "external" && segments[1] == "audio" && segments[2] == "media") {
            segments[3]
        } else null
    }

    private fun sameLegacyMediaId(existingUri: String, discoveredUri: String): Boolean {
        val legacy = legacyMergedExternalId(existingUri) ?: return false
        return legacy == mediaStoreId(discoveredUri)
    }

    private fun mediaStoreId(uri: String): String? {
        val parsed = runCatching { Uri.parse(uri) }.getOrNull() ?: return null
        val segments = parsed.pathSegments
        return if (segments.size >= 4 && segments[1] == "audio" && segments[2] == "media") segments[3] else null
    }

    /**
     * Filtert en sorteert opnames direct vanuit de database of in-memory.
     */
    fun queryRecordings(
        query: String? = null,
        sortOrder: RecordingSortOrder = RecordingSortOrder.DATE_DESC,
        filterSource: RecordingSourceFilter = RecordingSourceFilter.ALL
    ): List<RecordedFile> {
        val all = getAll()

        val filteredBySource = when (filterSource) {
            RecordingSourceFilter.ALL -> all
            RecordingSourceFilter.RADIO -> all.filter { it.source == RecordingSource.RADIO }
            RecordingSourceFilter.WISHLIST -> all.filter { it.source == RecordingSource.WISHLIST }
            RecordingSourceFilter.EXTERNAL -> all.filter { it.source == RecordingSource.EXTERNAL }
        }

        val filteredByQuery = if (query.isNullOrBlank()) {
            filteredBySource
        } else {
            val q = query.trim().lowercase(Locale.ROOT)
            filteredBySource.filter { file ->
                file.displayTitle.lowercase(Locale.ROOT).contains(q) ||
                        file.stationName.lowercase(Locale.ROOT).contains(q) ||
                        file.wishlistArtist?.lowercase(Locale.ROOT)?.contains(q) == true ||
                        file.wishlistTitle?.lowercase(Locale.ROOT)?.contains(q) == true ||
                        file.filePath.lowercase(Locale.ROOT).contains(q)
            }
        }

        return when (sortOrder) {
            RecordingSortOrder.DATE_DESC -> filteredByQuery.sortedByDescending { it.dateEpochMs }
            RecordingSortOrder.DATE_ASC -> filteredByQuery.sortedBy { it.dateEpochMs }
            RecordingSortOrder.TITLE_ASC -> filteredByQuery.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayTitle })
            RecordingSortOrder.TITLE_DESC -> filteredByQuery.sortedWith(compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.displayTitle })
            RecordingSortOrder.SIZE_DESC -> filteredByQuery.sortedByDescending { it.sizeBytes }
            RecordingSortOrder.DURATION_DESC -> filteredByQuery.sortedByDescending { it.durationMs }
        }
    }

    private fun cursorToRecordedFile(cursor: Cursor): RecordedFile {
        val id = cursor.getString(cursor.getColumnIndexOrThrow(COL_RESULT_ID))
        val title = cursor.getString(cursor.getColumnIndexOrThrow(COL_TITLE))
        val customTitle = cursor.getString(cursor.getColumnIndexOrThrow(COL_CUSTOM_TITLE))
        val stationName = cursor.getString(cursor.getColumnIndexOrThrow(COL_STATION_NAME)) ?: "Radio"
        val filePath = cursor.getString(cursor.getColumnIndexOrThrow(COL_FILE_PATH)) ?: ""
        val uriString = cursor.getString(cursor.getColumnIndexOrThrow(COL_URI_STRING))
        val dateEpochMs = cursor.getLong(cursor.getColumnIndexOrThrow(COL_DATE_EPOCH_MS))
        val durationMs = cursor.getLong(cursor.getColumnIndexOrThrow(COL_DURATION_MS))
        val sizeBytes = cursor.getLong(cursor.getColumnIndexOrThrow(COL_SIZE_BYTES))
        val sourceStr = cursor.getString(cursor.getColumnIndexOrThrow(COL_SOURCE)) ?: RecordingSource.RADIO.name
        val isWishlist = cursor.getInt(cursor.getColumnIndexOrThrow(COL_IS_WISHLIST)) == 1
        val wishlistArtist = cursor.getString(cursor.getColumnIndexOrThrow(COL_WISHLIST_ARTIST))
        val wishlistTitle = cursor.getString(cursor.getColumnIndexOrThrow(COL_WISHLIST_TITLE))
        val mimeType = cursor.getString(cursor.getColumnIndexOrThrow(COL_MIME_TYPE))

        val source = try {
            RecordingSource.valueOf(sourceStr)
        } catch (_: Exception) {
            if (isWishlist) RecordingSource.WISHLIST else RecordingSource.RADIO
        }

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
