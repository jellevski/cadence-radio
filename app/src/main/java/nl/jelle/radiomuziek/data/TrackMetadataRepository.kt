package nl.jelle.radiomuziek.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import nl.jelle.radiomuziek.model.SaveMetadataResult
import nl.jelle.radiomuziek.model.TrackMetadata

/**
 * Repository voor het uitlezen en bijwerken van metadata van lokale muziekbestanden via MediaStore.
 * Ondersteunt de officiële Scoped Storage aanvraagflow (MediaStore.createWriteRequest) op Android 11+ (API 30+)
 * en RecoverableSecurityException op Android 10 (API 29).
 */
class TrackMetadataRepository(private val context: Context) {

    /**
     * Leest de metadata van een specifiek muzieknummer uit via MediaStore.Audio.Media.
     */
    suspend fun getTrackMetadata(trackId: Long): TrackMetadata? = withContext(Dispatchers.IO) {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val isApi30Plus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
        val isApi29Plus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

        val projection = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DISPLAY_NAME
        ).apply {
            if (isApi30Plus) {
                add(MediaStore.Audio.Media.GENRE)
            }
            if (isApi29Plus) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                add(MediaStore.Audio.Media.DATA)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media._ID} = ?"
        val selectionArgs = arrayOf(trackId.toString())

        try {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                selectionArgs,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                    val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
                    val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                    val nameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                    val genreCol = if (isApi30Plus) cursor.getColumnIndex(MediaStore.Audio.Media.GENRE) else -1
                    val relPathCol = if (isApi29Plus) cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH) else -1
                    val dataCol = if (!isApi29Plus) cursor.getColumnIndex(MediaStore.Audio.Media.DATA) else -1

                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol) ?: ""
                    val artist = cursor.getString(artistCol) ?: ""
                    val album = cursor.getString(albumCol) ?: ""
                    val year = if (!cursor.isNull(yearCol)) {
                        val y = cursor.getInt(yearCol)
                        if (y > 0) y else null
                    } else null
                    val durationMs = cursor.getLong(durationCol)
                    val displayName = if (nameCol >= 0 && !cursor.isNull(nameCol)) cursor.getString(nameCol) else null
                    val path = if (relPathCol >= 0 && !cursor.isNull(relPathCol)) {
                        cursor.getString(relPathCol)
                    } else if (dataCol >= 0 && !cursor.isNull(dataCol)) {
                        cursor.getString(dataCol)
                    } else null

                    val rawGenre = if (genreCol >= 0 && !cursor.isNull(genreCol)) {
                        cursor.getString(genreCol)
                    } else null

                    val genre = if (!rawGenre.isNullOrBlank()) {
                        rawGenre
                    } else {
                        getGenreLegacy(id) ?: ""
                    }

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    ).toString()

                    return@withContext TrackMetadata(
                        id = id,
                        title = title,
                        artist = artist,
                        album = album,
                        genre = genre,
                        year = year,
                        durationMs = durationMs,
                        contentUri = contentUri,
                        relativePath = path,
                        displayName = displayName
                    )
                }
            }
        } catch (_: Exception) {
            // Behandel permissiefouten of query-uitzonderingen netjes
        }

        null
    }

    /**
     * Slaat gewijzigde metadata op via MediaStore (ContentResolver.update).
     * Wanneer MediaStore schrijven weigert vanwege Scoped Storage (API 30+),
     * wordt MediaStore.createWriteRequest gebruikt om een IntentSender terug te geven voor
     * de officiële systeemdialoog.
     */
    suspend fun updateTrackMetadata(metadata: TrackMetadata): SaveMetadataResult = withContext(Dispatchers.IO) {
        // Op API < 30 is de traditionele WRITE_EXTERNAL_STORAGE runtime-permissie vereist
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            val hasWritePermission = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasWritePermission) {
                return@withContext SaveMetadataResult.PermissionDenied(
                    "WRITE_EXTERNAL_STORAGE permissie ontbreekt."
                )
            }
        }

        val trackUri = ContentUris.withAppendedId(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            metadata.id
        )

        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.TITLE, metadata.title.trim())
            put(MediaStore.Audio.Media.ARTIST, metadata.artist.trim())
            put(MediaStore.Audio.Media.ALBUM, metadata.album.trim())
            if (metadata.year != null && metadata.year > 0) {
                put(MediaStore.Audio.Media.YEAR, metadata.year)
            } else {
                putNull(MediaStore.Audio.Media.YEAR)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                put(MediaStore.Audio.Media.GENRE, metadata.genre.trim())
            }
        }

        try {
            val rows = try {
                context.contentResolver.update(trackUri, values, null, null)
            } catch (argEx: IllegalArgumentException) {
                // Sommige apparaten/ROMs kunnen de GENRE-kolom afwijzen in ContentValues
                if (values.containsKey(MediaStore.Audio.Media.GENRE)) {
                    values.remove(MediaStore.Audio.Media.GENRE)
                    context.contentResolver.update(trackUri, values, null, null)
                } else {
                    throw argEx
                }
            }

            if (rows > 0) {
                SaveMetadataResult.Success
            } else {
                SaveMetadataResult.Error("Nummer (ID: ${metadata.id}) niet gevonden in MediaStore om bij te werken.")
            }
        } catch (secEx: SecurityException) {
            // Android 11+ (API 30+) Scoped Storage schrijfaanvraag
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                try {
                    val writeRequest = MediaStore.createWriteRequest(
                        context.contentResolver,
                        listOf(trackUri)
                    )
                    SaveMetadataResult.RequiresUserConsent(writeRequest.intentSender)
                } catch (createEx: Exception) {
                    SaveMetadataResult.Error(
                        "Kon MediaStore schrijfaanvraag niet aanmaken: ${createEx.localizedMessage}",
                        createEx
                    )
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && secEx is android.app.RecoverableSecurityException) {
                // Android 10 (API 29) RecoverableSecurityException
                SaveMetadataResult.RequiresUserConsent(secEx.userAction.actionIntent.intentSender)
            } else {
                SaveMetadataResult.PermissionDenied(
                    "Geen schrijfrechten voor dit audiobestand: ${secEx.localizedMessage}"
                )
            }
        } catch (e: Exception) {
            SaveMetadataResult.Error(
                "Onverwachte fout bij opslaan van metadata: ${e.localizedMessage}",
                e
            )
        }
    }

    /**
     * Vraagt het genre op via de legacy MediaStore.Audio.Genres tabel (voor Android < 11).
     */
    private fun getGenreLegacy(trackId: Long): String? {
        return try {
            val uri = MediaStore.Audio.Genres.getContentUriForAudioId("external", trackId.toInt())
            context.contentResolver.query(
                uri,
                arrayOf(MediaStore.Audio.Genres.NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val col = cursor.getColumnIndex(MediaStore.Audio.Genres.NAME)
                    if (col >= 0) cursor.getString(col) else null
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }
}
