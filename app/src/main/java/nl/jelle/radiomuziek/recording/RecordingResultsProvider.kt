package nl.jelle.radiomuziek.recording

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri

/**
 * Android ContentProvider voor het extern en intern beschikbaar stellen van opnameresultaten.
 * Biedt gestandaardiseerde CRUD-toegang tot de opnamedatabase (RecordingDatabaseHelper).
 */
class RecordingResultsProvider : ContentProvider() {

    companion object {
        const val AUTHORITY = "nl.jelle.radiomuziek.results"
        val CONTENT_URI: Uri = Uri.parse("content://$AUTHORITY/recordings")

        const val MIME_TYPE_DIR = "vnd.android.cursor.dir/vnd.nl.jelle.radiomuziek.recording"
        const val MIME_TYPE_ITEM = "vnd.android.cursor.item/vnd.nl.jelle.radiomuziek.recording"

        private const val CODE_RECORDINGS = 1
        private const val CODE_RECORDING_ITEM = 2
        private const val CODE_RECORDINGS_SEARCH = 3

        private val URI_MATCHER = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(AUTHORITY, "recordings", CODE_RECORDINGS)
            addURI(AUTHORITY, "recordings/*", CODE_RECORDING_ITEM)
            addURI(AUTHORITY, "recordings/search/*", CODE_RECORDINGS_SEARCH)
        }
    }

    private var dbHelper: RecordingDatabaseHelper? = null

    override fun onCreate(): Boolean {
        val ctx = context ?: return false
        dbHelper = RecordingDatabaseHelper.getInstance(ctx)
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? {
        val db = dbHelper?.readableDatabase ?: return null

        val cursor = when (URI_MATCHER.match(uri)) {
            CODE_RECORDINGS -> {
                db.query(
                    RecordingDatabaseHelper.TABLE_RECORDING_RESULTS,
                    projection,
                    selection,
                    selectionArgs,
                    null,
                    null,
                    sortOrder ?: "${RecordingDatabaseHelper.COL_DATE_EPOCH_MS} DESC"
                )
            }
            CODE_RECORDING_ITEM -> {
                val id = uri.lastPathSegment ?: return null
                val itemSelection = "${RecordingDatabaseHelper.COL_RESULT_ID} = ?"
                db.query(
                    RecordingDatabaseHelper.TABLE_RECORDING_RESULTS,
                    projection,
                    itemSelection,
                    arrayOf(id),
                    null,
                    null,
                    sortOrder
                )
            }
            CODE_RECORDINGS_SEARCH -> {
                val queryTerm = uri.lastPathSegment ?: ""
                val searchSelection = "${RecordingDatabaseHelper.COL_TITLE} LIKE ? OR ${RecordingDatabaseHelper.COL_CUSTOM_TITLE} LIKE ? OR ${RecordingDatabaseHelper.COL_STATION_NAME} LIKE ?"
                val searchArgs = arrayOf("%$queryTerm%", "%$queryTerm%", "%$queryTerm%")
                db.query(
                    RecordingDatabaseHelper.TABLE_RECORDING_RESULTS,
                    projection,
                    searchSelection,
                    searchArgs,
                    null,
                    null,
                    sortOrder ?: "${RecordingDatabaseHelper.COL_DATE_EPOCH_MS} DESC"
                )
            }
            else -> null
        }

        cursor?.setNotificationUri(context?.contentResolver, uri)
        return cursor
    }

    override fun getType(uri: Uri): String? {
        return when (URI_MATCHER.match(uri)) {
            CODE_RECORDINGS, CODE_RECORDINGS_SEARCH -> MIME_TYPE_DIR
            CODE_RECORDING_ITEM -> MIME_TYPE_ITEM
            else -> null
        }
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        val db = dbHelper?.writableDatabase ?: return null
        val rowId = db.insertWithOnConflict(
            RecordingDatabaseHelper.TABLE_RECORDING_RESULTS,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )

        if (rowId > 0) {
            val resultUri = ContentUris.withAppendedId(CONTENT_URI, rowId)
            context?.contentResolver?.notifyChange(uri, null)
            return resultUri
        }
        return null
    }

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int {
        val db = dbHelper?.writableDatabase ?: return 0

        val count = when (URI_MATCHER.match(uri)) {
            CODE_RECORDINGS -> db.update(
                RecordingDatabaseHelper.TABLE_RECORDING_RESULTS,
                values,
                selection,
                selectionArgs
            )
            CODE_RECORDING_ITEM -> {
                val id = uri.lastPathSegment ?: return 0
                db.update(
                    RecordingDatabaseHelper.TABLE_RECORDING_RESULTS,
                    values,
                    "${RecordingDatabaseHelper.COL_RESULT_ID} = ?",
                    arrayOf(id)
                )
            }
            else -> 0
        }

        if (count > 0) {
            context?.contentResolver?.notifyChange(uri, null)
        }
        return count
    }

    override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int {
        val db = dbHelper?.writableDatabase ?: return 0

        val count = when (URI_MATCHER.match(uri)) {
            CODE_RECORDINGS -> db.delete(
                RecordingDatabaseHelper.TABLE_RECORDING_RESULTS,
                selection,
                selectionArgs
            )
            CODE_RECORDING_ITEM -> {
                val id = uri.lastPathSegment ?: return 0
                db.delete(
                    RecordingDatabaseHelper.TABLE_RECORDING_RESULTS,
                    "${RecordingDatabaseHelper.COL_RESULT_ID} = ?",
                    arrayOf(id)
                )
            }
            else -> 0
        }

        if (count > 0) {
            context?.contentResolver?.notifyChange(uri, null)
        }
        return count
    }
}
