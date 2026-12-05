package nl.jelle.radiomuziek.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.model.RadioStation
import nl.jelle.radiomuziek.recording.RecordedFile
import nl.jelle.radiomuziek.recording.RecordingUtils
import java.util.Locale

/**
 * Hulpfuncties voor het delen van radiozenders, audio-opnames en muziektracks
 * via het standaard Android Sharesheet (Intent.ACTION_SEND).
 * Voldoet aan Fase F13 (Audials Play equivalentie).
 */
object ShareUtils {

    /**
     * Genereert een vriendelijke Nederlandstalige deeltekst voor een radiozender.
     * Pure functie voor betrouwbare en deterministische unit testing.
     */
    fun buildStationShareText(station: RadioStation, currentTrack: String? = null): String {
        return if (!currentTrack.isNullOrBlank()) {
            "Luister naar ${station.name} via Radio en Muziek!\nNu live: $currentTrack\nStream: ${station.streamUrl}"
        } else if (station.description.isNotBlank()) {
            "Luister naar ${station.name} (${station.description}) via Radio en Muziek!\nStream: ${station.streamUrl}"
        } else {
            "Luister naar ${station.name} via Radio en Muziek!\nStream: ${station.streamUrl}"
        }
    }

    /**
     * Deelt een radiozender via Android Share Intent (tekst/link).
     */
    fun shareRadioStation(context: Context, station: RadioStation, currentTrack: String? = null) {
        val text = buildStationShareText(station, currentTrack)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_station_subject, station.name))
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(
            shareIntent,
            context.getString(R.string.share_station_chooser_title)
        )
        context.startActivity(chooser)
    }

    /**
     * Deelt zendertekst wanneer alleen losse titelinformatie beschikbaar is.
     */
    fun shareStationText(
        context: Context,
        stationName: String,
        description: String? = null,
        currentTrack: String? = null
    ) {
        val text = if (!currentTrack.isNullOrBlank()) {
            "Luister naar $stationName via Radio en Muziek!\nNu live: $currentTrack"
        } else if (!description.isNullOrBlank()) {
            "Luister naar $stationName ($description) via Radio en Muziek!"
        } else {
            "Luister naar $stationName via Radio en Muziek!"
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_station_subject, stationName))
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(
            shareIntent,
            context.getString(R.string.share_station_chooser_title)
        )
        context.startActivity(chooser)
    }

    /**
     * Genereert een beschrijving voor een opgenomen audiobestand.
     * Pure functie voor deterministische unit tests.
     */
    fun buildRecordingShareText(file: RecordedFile): String {
        return "Opname van ${file.stationName}: \"${file.displayTitle}\" via Radio en Muziek"
    }

    /**
     * Deelt een opgenomen audiobestand veilig via FileProvider en Android Share Intent.
     */
    fun shareRecordedFile(context: Context, file: RecordedFile) {
        val shareUri = RecordingUtils.getShareableUri(context, file)
        val mime = file.mimeType?.takeIf { it.isNotBlank() } ?: "audio/*"

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, shareUri)
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_recording_subject, file.displayTitle))
            putExtra(Intent.EXTRA_TEXT, buildRecordingShareText(file))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(
            shareIntent,
            context.getString(R.string.share_recording_chooser_title)
        )
        context.startActivity(chooser)
    }

    /**
     * Deelt een muziektrack (lokaal nummer) via Android Share.
     */
    fun shareTrack(
        context: Context,
        trackTitle: String,
        trackArtist: String,
        uriString: String? = null
    ) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            if (!uriString.isNullOrBlank() && uriString.startsWith("content://")) {
                type = "audio/*"
                putExtra(Intent.EXTRA_STREAM, Uri.parse(uriString))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                type = "text/plain"
            }
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_track_subject, trackTitle))
            putExtra(
                Intent.EXTRA_TEXT,
                context.getString(R.string.share_track_text, trackTitle, trackArtist)
            )
        }
        val chooser = Intent.createChooser(
            shareIntent,
            context.getString(R.string.share_chooser_title)
        )
        context.startActivity(chooser)
    }

    /**
     * Formatteert een bestandsgrootte in bytes naar een overzichtelijke eenheid (B, KB, MB, GB).
     * Gebruikt de Duitse/Nederlandse decimaalnotatie (komma). Pure functie voor unit testing.
     */
    fun formatStorageSize(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0

        return when {
            bytes < 1024L -> "$bytes B"
            bytes < mb.toLong() -> String.format(Locale.GERMAN, "%.1f KB", bytes / kb)
            bytes < gb.toLong() -> String.format(Locale.GERMAN, "%.1f MB", bytes / mb)
            else -> String.format(Locale.GERMAN, "%.2f GB", bytes / gb)
        }
    }

    /**
     * Berekent het aantal bestanden en de totale bestandsgrootte van een verzameling opnames.
     */
    fun countRecordedFilesStats(files: List<RecordedFile>): Pair<Int, Long> {
        return files.size to files.sumOf { it.sizeBytes }
    }
}
