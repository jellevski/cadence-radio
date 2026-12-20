package nl.jelle.radiomuziek.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import nl.jelle.radiomuziek.model.AlbumSummary
import nl.jelle.radiomuziek.model.SortOrder
import nl.jelle.radiomuziek.model.Track
import nl.jelle.radiomuziek.util.SearchUtils

/**
 * Laadt en filtert lokale audiobestanden uit de Android MediaStore (/sdcard/Music).
 */
class MusicRepository(private val context: Context) {

    suspend fun loadTracks(sortOrder: SortOrder = SortOrder.TITLE): List<Track> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<Track>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val isApi30Plus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

        val projection = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DISPLAY_NAME
        ).apply {
            // ALBUM_ARTIST bestaat als kolomconstante pas sinds API 30; op oudere
            // Android-versies valt de MediaStore-provider terug op gewone ARTIST.
            if (isApi30Plus) {
                add(MediaStore.Audio.Media.GENRE)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"

        try {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                null,
                null
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val yearColumn = cursor.getColumnIndex(MediaStore.Audio.Media.YEAR)
                val dateAddedColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
                val displayNameColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                val genreColumn = if (isApi30Plus) cursor.getColumnIndex(MediaStore.Audio.Media.GENRE) else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val title = cursor.getString(titleColumn) ?: "Onbekend nummer"
                    val artist = cursor.getString(artistColumn) ?: "Onbekende artiest"
                    val album = cursor.getString(albumColumn) ?: "Onbekend album"
                    val durationMs = cursor.getLong(durationColumn)
                    val albumId = cursor.getLong(albumIdColumn)
                    val contentUri = ContentUris.withAppendedId(
                        collection,
                        id
                    ).toString()

                    val albumArtUri = if (albumId > 0) {
                        ContentUris.withAppendedId(
                            Uri.parse("content://media/external/audio/albumart"),
                            albumId
                        ).toString()
                    } else {
                        null
                    }

                    val year = if (yearColumn >= 0) {
                        cursor.getInt(yearColumn).takeIf { it > 0 }
                    } else {
                        null
                    }
                    val dateAddedSec = if (dateAddedColumn >= 0) cursor.getLong(dateAddedColumn) else 0L
                    // GENRE is pas vanaf API 30 een kolom in MediaStore.Audio.Media; op
                    // oudere versies valt dit terug op null (geen legacy Genres-tabel-join
                    // per track, dat zou N losse queries kosten voor elke rij).
                    val genre = if (genreColumn >= 0) {
                        cursor.getString(genreColumn)?.takeIf { it.isNotBlank() }
                    } else {
                        null
                    }

                    // Negeer zeer korte geluiden (< 1 seconde) zoals ringtones/notificaties
                    if (durationMs > 1000) {
                        tracks.add(
                            Track(
                                id = id,
                                title = title.trim(),
                                artist = artist.trim(),
                                album = album.trim(),
                                durationMs = durationMs,
                                contentUri = contentUri,
                                albumArtUri = albumArtUri,
                                genre = genre,
                                year = year,
                                albumArtist = artist.trim(),
                                dateAddedSec = dateAddedSec,
                                displayName = if (displayNameColumn >= 0) cursor.getString(displayNameColumn) else null
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            // Behandel permissiefouten of ontbrekende kolommen netjes door lege lijst terug te geven,
            // maar log de fout zodat een "muziek laadt niet"-klacht traceerbaar is i.p.v. stil.
            android.util.Log.w("MusicRepository", "loadTracks() faalde bij MediaStore-query", e)
        }

        sortTracks(tracks, sortOrder)
    }

    fun sortTracks(tracks: List<Track>, sortOrder: SortOrder): List<Track> {
        return when (sortOrder) {
            SortOrder.TITLE -> tracks.sortedWith(
                compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            )
            SortOrder.ARTIST -> tracks.sortedWith(
                compareBy<Track, String>(String.CASE_INSENSITIVE_ORDER) { it.artist }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            )
            SortOrder.ALBUM -> tracks.sortedWith(
                compareBy<Track, String>(String.CASE_INSENSITIVE_ORDER) { it.album }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            )
        }
    }

    /**
     * Filtert de tracklijst op titel, artiest en album met case-insensitive en diakriet-tolerante zoeklogica.
     */
    fun filterTracks(tracks: List<Track>, query: String): List<Track> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return tracks
        return tracks.filter { track ->
            SearchUtils.matches(track.title, trimmed) ||
                SearchUtils.matches(track.artist, trimmed) ||
                SearchUtils.matches(track.album, trimmed)
        }
    }

    /**
     * Groepeert tracks op (album, albumArtist) tot [AlbumSummary]-rijen voor de
     * albumweergave. Pure functie, geen IO: werkt op een reeds geladen tracklijst
     * zodat dit los van MediaStore unit-testbaar is.
     */
    fun groupIntoAlbums(tracks: List<Track>): List<AlbumSummary> = Companion.groupIntoAlbums(tracks)

    /**
     * Filtert tracks op een set geselecteerde genres (case-insensitive). Lege set
     * betekent "geen filter" (alle tracks). Tracks zonder genre vallen altijd buiten
     * een actief filter — ze zijn niet toe te wijzen aan een gekozen genre.
     */
    fun filterByGenres(tracks: List<Track>, selectedGenres: Set<String>): List<Track> =
        Companion.filterByGenres(tracks, selectedGenres)

    /**
     * Unieke, alfabetisch gesorteerde genre-lijst uit een tracklijst, voor de
     * genre-filterchips in MusicScreen (zelfde patroon als RadioScreen).
     */
    fun availableGenres(tracks: List<Track>): List<String> = Companion.availableGenres(tracks)

    /**
     * Laatste N tracks op toevoegingsdatum (aflopend), voor de "Onlangs toegevoegd"-
     * sectie. Tracks zonder dateAddedSec (0L, oude Android-versie zonder kolom) komen
     * altijd achteraan, nooit onterecht vooraan.
     */
    fun recentlyAdded(tracks: List<Track>, limit: Int = 20): List<Track> =
        Companion.recentlyAdded(tracks, limit)

    companion object {
        /**
         * Pure, context-vrije implementatie zodat JVM-tests deze zonder
         * Context/Robolectric-mock kunnen aanroepen (zie [MusicRepositoryAlbumGroupingTest]).
         */
        fun groupIntoAlbums(tracks: List<Track>): List<AlbumSummary> {
            return tracks
                .groupBy { (it.album.ifBlank { "Onbekend album" }) to (it.albumArtist?.ifBlank { null } ?: it.artist) }
                .map { (key, groupTracks) ->
                    val (album, albumArtist) = key
                    AlbumSummary(
                        album = album,
                        albumArtist = albumArtist,
                        trackCount = groupTracks.size,
                        totalDurationMs = groupTracks.sumOf { it.durationMs },
                        albumArtUri = groupTracks.firstOrNull { it.albumArtUri != null }?.albumArtUri,
                        year = groupTracks.mapNotNull { it.year }.minOrNull()
                    )
                }
                .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.album })
        }

        fun filterByGenres(tracks: List<Track>, selectedGenres: Set<String>): List<Track> {
            if (selectedGenres.isEmpty()) return tracks
            return tracks.filter { track ->
                val genre = track.genre ?: return@filter false
                selectedGenres.any { it.equals(genre, ignoreCase = true) }
            }
        }

        fun availableGenres(tracks: List<Track>): List<String> {
            return tracks.mapNotNull { it.genre }
                .distinctBy { it.lowercase() }
                .sortedWith(String.CASE_INSENSITIVE_ORDER)
        }

        fun recentlyAdded(tracks: List<Track>, limit: Int = 20): List<Track> {
            return tracks
                .sortedByDescending { it.dateAddedSec }
                .take(limit)
        }
    }
}
