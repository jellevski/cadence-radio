package nl.jelle.radiomuziek.recording

import android.content.Intent
import com.sun.net.httpserver.HttpServer
import nl.jelle.radiomuziek.data.RadioCatalog
import nl.jelle.radiomuziek.data.RadioStation
import org.junit.*
import org.junit.Assert.*
import java.net.InetSocketAddress
import java.util.concurrent.TimeUnit

class RecordingServiceRegressionTest {
    private lateinit var service: RecordingService
    private lateinit var repo: RecordingRepository
    private val servers = mutableListOf<HttpServer>()
    private val streamGates = mutableListOf<java.util.concurrent.CountDownLatch>()

    @Before fun setup() {
        RecordingRepository.instance = RecordingRepository()
        repo = RecordingRepository.instance
        RadioCatalog.stations.clear()
        service = RecordingService().also { it.onCreate() }
    }
    @After fun teardown() {
        repo.indexGate?.complete(Unit)
        streamGates.forEach { it.countDown() }
        val field = RecordingService::class.java.getDeclaredField("recordingJob").apply { isAccessible = true }
        val pending = field.get(service) as? kotlinx.coroutines.Job
        service.onDestroy()
        servers.forEach { it.stop(0) }
        kotlinx.coroutines.runBlocking { kotlinx.coroutines.withTimeout(20_000) { pending?.join() } }
    }

    private fun blockedStation(id: String): java.util.concurrent.atomic.AtomicInteger {
        val connected = java.util.concurrent.atomic.AtomicInteger()
        val gate = java.util.concurrent.CountDownLatch(1).also { streamGates += it }
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/stream") { exchange ->
            connected.incrementAndGet()
            exchange.sendResponseHeaders(200, 0)
            exchange.responseBody.use { out ->
                out.write(byteArrayOf(1,2,3,4)); out.flush()
                gate.await(30, TimeUnit.SECONDS)
            }
        }
        server.start(); servers += server
        RadioCatalog.stations[id] = RadioStation(id, "http://127.0.0.1:${server.address.port}/stream")
        return connected
    }
    private fun parts() = service.root.walkTopDown().filter { it.isFile && it.extension == "part" }.toList()
    private fun stop(startId: Int = 2) {
        service.onStartCommand(Intent().apply { action = RecordingService.ACTION_STOP_RECORDING }, 0, startId)
    }

    private fun station(id: String, status: Int = 200, bytes: ByteArray = byteArrayOf(1,2,3)): HttpServer {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/stream") { exchange ->
            exchange.sendResponseHeaders(status, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start(); servers += server
        RadioCatalog.stations[id] = RadioStation(id, "http://127.0.0.1:${server.address.port}/stream")
        return server
    }
    private fun start(id: String, startId: Int = 1) {
        service.onStartCommand(Intent().apply {
            action = RecordingService.ACTION_START_RECORDING
            putExtra(RecordingService.EXTRA_STATION_ID, id)
            putExtra(RecordingService.EXTRA_STATION_NAME, id)
            putExtra(RecordingService.EXTRA_END_EPOCH_MS, System.currentTimeMillis() + 60_000L)
        }, 0, startId)
        assertTrue("foreground promotion must be synchronous", service.events.firstOrNull() == "foreground")
    }
    private fun await(message: String, timeoutMs: Long = 2000, condition: () -> Boolean) {
        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs)
        while (!condition() && System.nanoTime() < deadline) Thread.sleep(5)
        assertTrue(message, condition())
    }
    @Test fun blockedReadStopClosesIoAndIndexesBytes() {
        blockedStation("A")
        start("A")
        await("first bytes must reach the real temporary file") { parts().any { it.length() == 4L } }
        val beforeStop = System.nanoTime()
        stop()
        assertTrue("main-thread stop callback must not wait for blocking close", System.nanoTime() - beforeStop < TimeUnit.SECONDS.toNanos(1))
        await("stop closes IO within the existing 15s read timeout and indexes before service stop", 20_000) {
            service.stoppedIds.isNotEmpty() && repo.recorded.size == 1
        }
        assertFalse(repo.active.isRecording)
        assertFalse(service.foreground)
        assertTrue(service.powerManager.locks.none { it.isHeld })
        assertEquals(4L, repo.recorded.single().sizeBytes)
    }

    @Test fun replacementWaitsForFinalizationAndCannotBeStoppedByA() {
        blockedStation("A")
        val bConnections = blockedStation("B")
        start("A")
        await("A bytes") { parts().any { it.length() == 4L } }
        val gate = kotlinx.coroutines.CompletableDeferred<Unit>()
        repo.indexGate = gate
        start("B", 2)
        assertTrue("replacement must unblock A and start finalization", repo.indexEntered.await(20, TimeUnit.SECONDS))
        assertEquals("B must wait until A finalization is joined", 0, bConnections.get())
        assertTrue(service.foreground)
        assertTrue("A must not stop the B start request", service.stoppedIds.isEmpty())
        gate.complete(Unit)
        await("B must become current after A has completed") {
            repo.active.stationName == "B" && bConnections.get() == 1 && parts().any { it.length() == 4L }
        }
        assertEquals("A must be indexed before B starts using resources", listOf("A"), repo.recorded.map { it.stationName })
        assertTrue("late A cleanup must not remove B foreground", service.foreground)
        assertEquals(1, service.powerManager.locks.count { it.isHeld })
        assertTrue(service.stoppedIds.isEmpty())
        stop(3)
        await("B stop finishes both recordings", 20_000) { repo.recorded.size == 2 && service.stoppedIds.isNotEmpty() }
        assertEquals("only the latest stop command may stop the service", listOf(3), service.stoppedIds)
    }

    @Test fun eofIndexesBeforeCleanup() {
        station("eof")
        repo.indexGate = kotlinx.coroutines.CompletableDeferred()
        start("eof")
        assertTrue(repo.indexEntered.await(2, TimeUnit.SECONDS))
        assertTrue("foreground must survive indexing", service.foreground)
        assertTrue(service.stoppedIds.isEmpty())
        assertTrue(service.powerManager.locks.any { it.isHeld })
        repo.indexGate!!.complete(Unit)
        await("EOF completes") { service.stoppedIds.isNotEmpty() }
        assertEquals(3L, repo.recorded.single().sizeBytes)
        assertTrue(parts().isEmpty())
        assertFalse(repo.active.isRecording)
        assertTrue(service.powerManager.locks.none { it.isHeld })
    }

    @Test fun unknownStationReleasesOwner() {
        start("missing")
        await("missing station cleanup") { service.stoppedIds.isNotEmpty() }
        assertFalse(repo.active.isRecording)
        assertFalse(service.foreground)
        assertTrue(service.powerManager.locks.none { it.isHeld })
    }

    @Test fun malformedUrlReleasesOwner() {
        RadioCatalog.stations["bad"] = RadioStation("bad", "not-a-url")
        start("bad")
        await("malformed URL cleanup") { service.stoppedIds.isNotEmpty() }
        assertFalse(repo.active.isRecording)
        assertTrue(service.powerManager.locks.none { it.isHeld })
    }

    @Test fun nullMediaOutputFallsBackWithoutPublishingEmptyEntry() {
        service.contentResolver.nullOutput = true
        station("null-output"); start("null-output")
        await("fallback finalizes") { service.stoppedIds.isNotEmpty() }
        assertEquals(3L, repo.recorded.single().sizeBytes)
        assertTrue(repo.recorded.single().uriString.startsWith("file:"))
        assertTrue(service.contentResolver.entries.isEmpty())
        assertEquals(1, service.contentResolver.deleted.size)
        assertTrue(parts().isEmpty())
    }

    @Test fun failedMediaWriteDeletesPartialRowAndFallsBack() {
        service.contentResolver.failWrite = true
        station("write-error"); start("write-error")
        await("write fallback finalizes") { service.stoppedIds.isNotEmpty() }
        assertTrue(repo.recorded.single().uriString.startsWith("file:"))
        assertTrue(service.contentResolver.entries.isEmpty())
        assertEquals(1, service.contentResolver.deleted.size)
    }

    @Test fun failedPublishDeletesPendingRowAndFallsBack() {
        service.contentResolver.failPublish = true
        station("publish-error"); start("publish-error")
        await("publish fallback finalizes") { service.stoppedIds.isNotEmpty() }
        assertTrue(repo.recorded.single().uriString.startsWith("file:"))
        assertTrue(service.contentResolver.entries.isEmpty())
        assertEquals(1, service.contentResolver.deleted.size)
    }

    @Test fun bothStorageFailuresRetainReceivedBytes() {
        service.contentResolver.failInsert = true
        service.externalDir = java.io.File(service.root, "blocked").apply { writeText("not a directory") }
        station("storage-error"); start("storage-error")
        await("storage failure still cleans up") { service.stoppedIds.isNotEmpty() }
        assertTrue(repo.recorded.isEmpty())
        assertArrayEquals(byteArrayOf(1,2,3), parts().single().readBytes())
        assertFalse(repo.active.isRecording)
        assertTrue(service.powerManager.locks.none { it.isHeld })
    }

    @Test fun indexFailureRetainsRecoverySource() {
        repo.failIndex = true
        station("index-error"); start("index-error")
        await("index failure cleanup") { service.stoppedIds.isNotEmpty() }
        assertTrue(repo.recorded.isEmpty())
        assertArrayEquals(byteArrayOf(1,2,3), parts().single().readBytes())
        assertTrue(service.contentResolver.entries.values.any { it.toByteArray().contentEquals(byteArrayOf(1,2,3)) })
    }

    @Test fun destroyDuringBlockedReadStillFinalizes() {
        blockedStation("destroy"); start("destroy")
        await("bytes before destroy") { parts().any { it.length() == 4L } }
        repo.indexGate = kotlinx.coroutines.CompletableDeferred()
        service.onDestroy()
        assertTrue("destroy closes IO within existing read timeout", repo.indexEntered.await(20, TimeUnit.SECONDS))
        assertTrue(repo.recorded.isEmpty())
        repo.indexGate!!.complete(Unit)
        await("destroy finalization persists") { repo.recorded.size == 1 && !repo.active.isRecording }
        assertTrue(service.powerManager.locks.none { it.isHeld })
    }

    @Test fun queuedReplacementStoppedBeforeItStartsStillWaitsForA() {
        blockedStation("A"); val bConnections = blockedStation("B")
        start("A")
        await("A bytes") { parts().any { it.length() == 4L } }
        repo.indexGate = kotlinx.coroutines.CompletableDeferred()
        start("B", 2)
        assertTrue(repo.indexEntered.await(20, TimeUnit.SECONDS))
        stop(3); stop(4)
        assertTrue("stop cannot skip A indexing", service.stoppedIds.isEmpty())
        repo.indexGate!!.complete(Unit)
        await("latest stop completes after A") { service.stoppedIds.isNotEmpty() }
        assertEquals(0, bConnections.get())
        assertEquals(listOf("A"), repo.recorded.map { it.stationName })
        assertEquals(listOf(4), service.stoppedIds)
        assertTrue(service.powerManager.locks.none { it.isHeld })
    }

    @Test fun http503AlwaysClearsOwner() {
        station("unavailable", 503)
        start("unavailable")
        await("HTTP503 must stop service and release active state") { service.stoppedIds.isNotEmpty() }
        assertFalse(repo.active.isRecording)
        assertFalse(service.foreground)
        assertTrue(service.powerManager.locks.none { it.isHeld })
        assertTrue(repo.recorded.isEmpty())
    }
}
