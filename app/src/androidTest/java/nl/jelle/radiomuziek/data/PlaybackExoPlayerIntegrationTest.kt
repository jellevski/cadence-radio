package nl.jelle.radiomuziek.data

import androidx.media3.common.MediaItem
import androidx.media3.common.Metadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.extractor.metadata.icy.IcyInfo
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.ByteArrayOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** Actual Android extractor -> decoder -> playback timeline; not a host decoder projection. */
@RunWith(AndroidJUnit4::class)
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class PlaybackExoPlayerIntegrationTest {
    @Test fun realMp3WithIcyMetadataReachesPlaybackAndCleanEof() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val audio = instrumentation.context.assets.open("transport-tone.mp3").use { it.readBytes() }
        val interval = 16_000
        val title = "Cadence fixture"
        val metadata = "StreamTitle='$title';".toByteArray(Charsets.UTF_8)
        val blockCount = (metadata.size + 15) / 16
        val paddedMetadata = metadata.copyOf(blockCount * 16)
        val wire = ByteArrayOutputStream()
        var offset = 0
        while (offset < audio.size) {
            val count = minOf(interval, audio.size - offset)
            wire.write(audio, offset, count)
            offset += count
            if (count == interval) {
                wire.write(blockCount)
                wire.write(paddedMetadata)
            }
        }
        val playerRef = AtomicReference<ExoPlayer?>()
        val failure = AtomicReference<PlaybackException?>()
        val played = AtomicBoolean(false)
        val receivedTitle = AtomicReference<String?>()
        val endPosition = AtomicLong()
        val ended = CountDownLatch(1)
        TransportLoopbackServer(wire.toByteArray(), interval).use { server ->
            try {
                instrumentation.runOnMainSync {
                    val factory = PlaybackDataSourceFactory(context) {
                        throw AssertionError("Ordinary radio initialized the custom transport")
                    }
                    val player = ExoPlayer.Builder(context)
                        .setMediaSourceFactory(DefaultMediaSourceFactory(factory)).build()
                    playerRef.set(player)
                    player.addListener(object : Player.Listener {
                        override fun onIsPlayingChanged(isPlaying: Boolean) {
                            if (isPlaying) played.set(true)
                        }
                        override fun onMetadata(metadata: Metadata) {
                            for (i in 0 until metadata.length()) {
                                val entry = metadata[i]
                                if (entry is IcyInfo) receivedTitle.set(entry.title)
                            }
                        }
                        override fun onPlayerError(error: PlaybackException) {
                            failure.set(error)
                            ended.countDown()
                        }
                        override fun onPlaybackStateChanged(playbackState: Int) {
                            if (playbackState == Player.STATE_ENDED) {
                                endPosition.set(player.currentPosition)
                                ended.countDown()
                            }
                        }
                    })
                    player.setMediaItem(MediaItem.fromUri(server.url("/radio")))
                    player.prepare()
                    player.play()
                }
                assertTrue("Actual decoder/playback did not finish within the deadline", ended.await(35, TimeUnit.SECONDS))
                assertNull("Actual Android playback failed: ${failure.get()}", failure.get())
                assertTrue("No playing state was observed", played.get())
                assertEquals("ICY metadata must be extracted separately from MP3 audio", title, receivedTitle.get())
                assertTrue("The synthetic 12-second fixture was not played through", endPosition.get() >= 10_000L)
                assertTrue(server.requests.isNotEmpty())
                for (request in server.requests) assertEquals("1", request["Icy-MetaData"])
                println("ANDROID_EXO title=${receivedTitle.get()} positionMs=${endPosition.get()} cleanEof=true")
            } finally {
                instrumentation.runOnMainSync { playerRef.getAndSet(null)?.release() }
            }
        }
    }
}
