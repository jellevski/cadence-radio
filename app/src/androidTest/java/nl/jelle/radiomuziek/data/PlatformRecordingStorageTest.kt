package nl.jelle.radiomuziek.data

import android.os.Environment
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/** Pins real Android volume classification; host doubles must reflect these boundaries. */
class PlatformRecordingStorageTest {
    @Test fun internalAndRelativeRecordingPathsAreNotExternalMountPoints() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals(Environment.MEDIA_UNKNOWN,
            Environment.getExternalStorageState(File("Music/Opnames/missing-fixture.mp3")))
        assertEquals(Environment.MEDIA_UNKNOWN,
            Environment.getExternalStorageState(File(context.filesDir, "Opnames/missing-fixture.mp3")))
        val external = context.getExternalFilesDir(null)
        assertNotNull("The selected emulator must expose primary external storage", external)
        assertEquals(Environment.MEDIA_MOUNTED, Environment.getExternalStorageState(external!!))
    }

    @Test fun mergedMediaStoreQueryExposesTheConcreteOriginVolume() {
        org.junit.Assume.assumeTrue(android.os.Build.VERSION.SDK_INT >= 29)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val resolver = instrumentation.targetContext.contentResolver
        val media = android.provider.MediaStore.Audio.Media.getContentUri(android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val values = android.content.ContentValues().apply {
            put(android.provider.MediaStore.Audio.Media.DISPLAY_NAME, "cadence-storage-${java.util.UUID.randomUUID()}.mp3")
            put(android.provider.MediaStore.Audio.Media.MIME_TYPE, "audio/mpeg")
            put(android.provider.MediaStore.Audio.Media.RELATIVE_PATH, "Music/Opnames")
            put(android.provider.MediaStore.Audio.Media.IS_PENDING, 1)
        }
        val created = requireNotNull(resolver.insert(media, values))
        try {
            instrumentation.context.assets.open("transport-tone.mp3").use { input ->
                requireNotNull(resolver.openOutputStream(created)).use { output -> input.copyTo(output) }
            }
            assertEquals(1, resolver.update(created, android.content.ContentValues().apply {
                put(android.provider.MediaStore.Audio.Media.IS_PENDING, 0)
            }, null, null))
            val id = android.content.ContentUris.parseId(created)
            requireNotNull(resolver.query(android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                arrayOf(android.provider.MediaStore.Audio.Media._ID, android.provider.MediaStore.MediaColumns.VOLUME_NAME),
                "${android.provider.MediaStore.Audio.Media._ID} = ?", arrayOf(id.toString()), null)).use { cursor ->
                org.junit.Assert.assertTrue("The app-owned fixture must be discoverable through merged external", cursor.moveToFirst())
                val volume = cursor.getString(cursor.getColumnIndexOrThrow(android.provider.MediaStore.MediaColumns.VOLUME_NAME))
                assertEquals(android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY, volume)
                assertEquals(created, android.content.ContentUris.withAppendedId(
                    android.provider.MediaStore.Audio.Media.getContentUri(volume), id))
            }
        } finally {
            assertEquals("Only remove this test's own MediaStore row", 1, resolver.delete(created, null, null))
        }
    }
}
