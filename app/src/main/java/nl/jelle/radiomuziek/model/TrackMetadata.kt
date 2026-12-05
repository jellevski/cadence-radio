package nl.jelle.radiomuziek.model

import android.content.IntentSender

/**
 * Model voor metadata van een lokaal muziekbestand uit MediaStore (ID3 tags).
 * Bevat de bewerkbare velden: titel, artiest, album, genre, jaartal,
 * evenals alleen-lezen systeeminformatie zoals duur en URI.
 */
data class TrackMetadata(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val year: Int?,
    val durationMs: Long,
    val contentUri: String,
    val relativePath: String? = null,
    val displayName: String? = null
)

/**
 * Resultaat van het opslaan van trackmetadata in MediaStore.
 */
sealed class SaveMetadataResult {
    /** Metadata is succesvol bijgewerkt in MediaStore. */
    data object Success : SaveMetadataResult()

    /**
     * Schrijven vereist gebruikersbevestiging via de officiële MediaStore flow
     * (MediaStore.createWriteRequest op API 30+ of RecoverableSecurityException op API 29).
     */
    data class RequiresUserConsent(val intentSender: IntentSender) : SaveMetadataResult()

    /**
     * Schrijfrechten ontbreken of zijn door de gebruiker geweigerd.
     */
    data class PermissionDenied(val message: String) : SaveMetadataResult()

    /**
     * Er is een fout opgetreden tijdens het bijwerken.
     */
    data class Error(val message: String, val cause: Throwable? = null) : SaveMetadataResult()
}
