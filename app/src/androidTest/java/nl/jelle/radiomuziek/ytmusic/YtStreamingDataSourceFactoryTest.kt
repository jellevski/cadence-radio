package nl.jelle.radiomuziek.ytmusic

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertNotSame
import org.junit.Test

/**
 * Een YtStreamingDataSource deelt zijn DefaultDataSource. ExoPlayer maakt per
 * nummer een eigen media source; twee nummers mogen dus nooit dezelfde bron
 * krijgen, anders breekt DefaultDataSource.open bij het wisselen van nummer.
 */
class YtStreamingDataSourceFactoryTest {

    @Test
    fun createsIndependentStreamingSourceForEveryTrack() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val factory = YtDataSources.factory(context)

        val first = factory.createDataSource()
        val second = factory.createDataSource()

        assertNotSame("Every track must get its own YtStreamingDataSource", first, second)
    }
}
