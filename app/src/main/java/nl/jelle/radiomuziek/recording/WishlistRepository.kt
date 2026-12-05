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

    suspend fun saveWishlistItem(item: WishlistItem) = withContext(Dispatchers.IO) {
        val current = getWishlistItems().toMutableList()
        val index = current.indexOfFirst { it.id == item.id }
        if (index >= 0) {
            current[index] = item
        } else {
            current.add(0, item)
        }
        val serialized = WishlistSerializer.serializeWishlist(current)
        context.dataStore.edit { preferences ->
            preferences[KEY_WISHLIST_ITEMS] = serialized
        }
    }

    suspend fun deleteWishlistItem(itemId: String) = withContext(Dispatchers.IO) {
        val current = getWishlistItems().filterNot { it.id == itemId }
        val serialized = WishlistSerializer.serializeWishlist(current)
        context.dataStore.edit { preferences ->
            preferences[KEY_WISHLIST_ITEMS] = serialized
        }
    }

    suspend fun toggleWishlistItemEnabled(itemId: String): Boolean = withContext(Dispatchers.IO) {
        val current = getWishlistItems().toMutableList()
        val index = current.indexOfFirst { it.id == itemId }
        var newState = true
        if (index >= 0) {
            val item = current[index]
            newState = !item.enabled
            current[index] = item.copy(enabled = newState)
            val serialized = WishlistSerializer.serializeWishlist(current)
            context.dataStore.edit { preferences ->
                preferences[KEY_WISHLIST_ITEMS] = serialized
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
        val current = getWishlistItems().toMutableList()
        val index = current.indexOfFirst { it.id == itemId }
        if (index >= 0) {
            val item = current[index]
            current[index] = item.copy(
                matchCount = item.matchCount + 1,
                lastMatchedEpochMs = System.currentTimeMillis()
            )
            val serialized = WishlistSerializer.serializeWishlist(current)
            context.dataStore.edit { preferences ->
                preferences[KEY_WISHLIST_ITEMS] = serialized
            }
        }
    }

    suspend fun getRecordedWishlistFiles(): List<RecordedWishlistFile> = withContext(Dispatchers.IO) {
        val preferences = context.dataStore.data.first()
        val raw = preferences[KEY_RECORDED_WISHLIST_FILES]
        WishlistSerializer.deserializeRecordedFileList(raw).sortedByDescending { it.dateEpochMs }
    }

    suspend fun addRecordedWishlistFile(file: RecordedWishlistFile) = withContext(Dispatchers.IO) {
        val current = getRecordedWishlistFiles().toMutableList()
        val existingIndex = current.indexOfFirst { it.id == file.id || it.filePath == file.filePath }
        if (existingIndex >= 0) {
            current[existingIndex] = file
        } else {
            current.add(0, file)
        }
        val serialized = WishlistSerializer.serializeRecordedFileList(current)
        context.dataStore.edit { preferences ->
            preferences[KEY_RECORDED_WISHLIST_FILES] = serialized
        }
    }

    suspend fun removeRecordedWishlistFile(idOrFilePath: String) = withContext(Dispatchers.IO) {
        val current = getRecordedWishlistFiles().filterNot {
            it.id == idOrFilePath || it.filePath == idOrFilePath
        }
        val serialized = WishlistSerializer.serializeRecordedFileList(current)
        context.dataStore.edit { preferences ->
            preferences[KEY_RECORDED_WISHLIST_FILES] = serialized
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
