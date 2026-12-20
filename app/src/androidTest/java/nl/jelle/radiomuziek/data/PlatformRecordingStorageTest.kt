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
}
