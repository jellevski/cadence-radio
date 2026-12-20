package nl.jelle.radiomuziek.recording

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import nl.jelle.radiomuziek.data.dataStore

/**
 * DataStore-repository voor het persistent beheren van de wishlist (gewenste artiesten/nummers),
 * de globale auto-opname instelling en de geschiedenis van opgenomen wishlist-items.
 */
class WishlistRepository(private val context: Context) {

    companion object {
        private val KEY_WISHLIST_ITEMS = stringPreferencesKey("pref_wishlist_items_json")
        private val KEY_WISHLIST_AUTO_RECORDING = booleanPreferencesKey("pref_wishlist_auto_recording_enabled")
        private val KEY_RECORDED_WISHLIST_FILES = stringPreferencesKey("pref_recorded_wishlist_files_json")

        @Volatile
        private var INSTANCE: WishlistRepository? = null

        fun getInstance(context: Context): WishlistRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: WishlistRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    val wishlistItemsFlow: Flow<List<WishlistItem>> = context.dataStore.data.map { preferences ->
        val raw = preferences[KEY_WISHLIST_ITEMS]
        WishlistSerializer.deserializeWishlist(raw)
    }

    val autoRecordingEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_WISHLIST_AUTO_RECORDING] ?: true
    }

    val recordedWishlistFilesFlow: Flow<List<RecordedWishlistFile>> = context.dataStore.data.map { preferences ->
        val raw = preferences[KEY_RECORDED_WISHLIST_FILES]
        WishlistSerializer.deserializeRecordedFileList(raw).sortedByDescending { it.dateEpochMs }
    }

    suspend fun getWishlistItems(): List<WishlistItem> = withContext(Dispatchers.IO) {
        val preferences = context.dataStore.data.first()
        val raw = preferences[KEY_WISHLIST_ITEMS]
        WishlistSerializer.deserializeWishlist(raw)
    }

    private suspend fun mutateWishlist(transform: (List<WishlistItem>) -> List<WishlistItem>) {
        context.dataStore.edit { preferences ->
            val current = WishlistSerializer.deserializeWishlist(preferences[KEY_WISHLIST_ITEMS])
            preferences[KEY_WISHLIST_ITEMS] = WishlistSerializer.serializeWishlist(transform(current))
        }
    }

    suspend fun saveWishlistItem(item: WishlistItem) = withContext(Dispatchers.IO) {
        mutateWishlist { current ->
            if (current.any { it.id == item.id }) current.map { if (it.id == item.id) item else it }
            else listOf(item) + current
        }
    }

    suspend fun deleteWishlistItem(itemId: String) = withContext(Dispatchers.IO) {
        mutateWishlist { current -> current.filterNot { it.id == itemId } }
    }

    suspend fun toggleWishlistItemEnabled(itemId: String): Boolean = withContext(Dispatchers.IO) {
        var newState = true
        mutateWishlist { current ->
            current.map { item ->
                if (item.id == itemId) {
                    newState = !item.enabled
                    item.copy(enabled = newState)
                } else item
            }
        }
        newState
    }

    suspend fun isAutoRecordingEnabled(): Boolean = withContext(Dispatchers.IO) {
        val preferences = context.dataStore.data.first()
        preferences[KEY_WISHLIST_AUTO_RECORDING] ?: true
    }

    suspend fun setAutoRecordingEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
        context.dataStore.edit { preferences ->
            preferences[KEY_WISHLIST_AUTO_RECORDING] = enabled
        }
    }

    suspend fun recordMatch(itemId: String) = withContext(Dispatchers.IO) {
        mutateWishlist { current ->
            current.map { item ->
                if (item.id == itemId) item.copy(
                    matchCount = item.matchCount + 1,
                    lastMatchedEpochMs = System.currentTimeMillis()
                ) else item
            }
        }
    }

    suspend fun getRecordedWishlistFiles(): List<RecordedWishlistFile> = withContext(Dispatchers.IO) {
        val preferences = context.dataStore.data.first()
        val raw = preferences[KEY_RECORDED_WISHLIST_FILES]
        WishlistSerializer.deserializeRecordedFileList(raw).sortedByDescending { it.dateEpochMs }
    }

    private suspend fun mutateRecordedFiles(transform: (List<RecordedWishlistFile>) -> List<RecordedWishlistFile>) {
        context.dataStore.edit { preferences ->
            val current = WishlistSerializer.deserializeRecordedFileList(preferences[KEY_RECORDED_WISHLIST_FILES])
            preferences[KEY_RECORDED_WISHLIST_FILES] = WishlistSerializer.serializeRecordedFileList(transform(current))
        }
    }

    suspend fun addRecordedWishlistFile(file: RecordedWishlistFile) = withContext(Dispatchers.IO) {
        mutateRecordedFiles { current ->
            val existing = current.indexOfFirst { it.id == file.id || it.filePath == file.filePath }
            if (existing >= 0) current.mapIndexed { index, item -> if (index == existing) file else item }
            else listOf(file) + current
        }
    }

    suspend fun removeRecordedWishlistFile(idOrFilePath: String) = withContext(Dispatchers.IO) {
        mutateRecordedFiles { current ->
            current.filterNot { it.id == idOrFilePath || it.filePath == idOrFilePath }
        }
    }

    /**
     * Zoekt in de actieve wishlist-items naar een overeenkomst met de opgegeven stream-metadata.
     */
    suspend fun findMatchingItem(streamTitle: String?, streamArtist: String?): WishlistItem? {
        val items = getWishlistItems()
        return items.firstOrNull { it.enabled && it.matches(streamTitle, streamArtist) }
    }
}
