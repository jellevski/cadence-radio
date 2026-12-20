package nl.jelle.radiomuziek.data;

import static org.junit.Assert.*;

import android.net.Uri;
import androidx.media3.datasource.BaseDataSource;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.DataSpec;
import androidx.media3.datasource.TransferListener;
import androidx.media3.exoplayer.source.PlaybackIcyReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.Test;

/** Run on Android, or with the standalone evidence harness and real Media3 AARs. */
public class PlaybackDataSourceFactoryTest {
    private static byte[] bytes(String value) { return value.getBytes(StandardCharsets.UTF_8); }

    private static byte[] icyWire() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(bytes("ABCD"));
        out.write(1);
        out.write(bytes("StreamTitle='X';"));
        out.write(bytes("EFGH"));
        out.write(0);
        return out.toByteArray();
    }

    private static PlaybackDataSourceFactory factory(DataSource.Factory normal) {
        return new PlaybackDataSourceFactory(normal, () -> {
            throw new AssertionError("Ordinary playback must not initialize the custom factory");
        });
    }

    @Test public void radioHeadersReachRealIcyReader() throws Exception {
        byte[] wire = icyWire();
        DataSource source = factory(() -> new MemorySource(wire)).createDataSource();
        Counter counter = new Counter();
        source.addTransferListener(counter);
        source.open(new DataSpec(Uri.parse("https://entry.example/radio")));
        try {
            PlaybackIcyReader.Result result = PlaybackIcyReader.read(source);
            System.out.println("RADIO headers=" + source.getResponseHeaders()
                + " audioBytes=" + result.audio.length + " metadata=" + result.metadata
                + " transferredBytes=" + counter.bytes + " resolvedUri=" + source.getUri());
            assertArrayEquals("ICY metadata must not reach the audio extractor", bytes("ABCDEFGH"), result.audio);
            assertEquals(Collections.singletonList("StreamTitle='X';"), result.metadata);
            assertEquals("4", source.getResponseHeaders().get("ICY-METAINT").get(0));
            assertEquals("audio/mpeg", source.getResponseHeaders().get("content-type").get(0));
            assertEquals(Uri.parse("https://resolved.example/live.mp3"), source.getUri());
            assertEquals(wire.length, counter.bytes);
        } finally {
            source.close();
        }
        assertEquals(1, counter.initializing);
        assertEquals(1, counter.starts);
        assertEquals(1, counter.ends);
        assertNull(source.getUri());
        assertTrue(source.getResponseHeaders().isEmpty());
    }

    @Test public void exactCustomSchemeIsLazyAndOrdinarySchemesNeverTouchIt() throws Exception {
        java.util.concurrent.atomic.AtomicInteger providers = new java.util.concurrent.atomic.AtomicInteger();
        java.util.concurrent.atomic.AtomicInteger customSources = new java.util.concurrent.atomic.AtomicInteger();
        PlaybackDataSourceFactory factory = new PlaybackDataSourceFactory(
            () -> new MemorySource(bytes("normal")), () -> {
                providers.incrementAndGet();
                return () -> { customSources.incrementAndGet(); return new MemorySource(bytes("custom")); };
            });
        DataSource first = factory.createDataSource();
        DataSource second = factory.createDataSource();
        assertNotSame(first, second);
        assertEquals(0, providers.get());
        Counter counter = new Counter();
        first.addTransferListener(counter);
        first.addTransferListener(counter); // Registration is idempotent, as in Media3.
        for (String uri : Arrays.asList("http://example/radio", "https://example/podcast",
                "file:///music/local.mp3", "content://media/audio/1", "asset:///audio.mp3",
                "rawresource:///1", "data:audio/mpeg;base64,QQ==", "ytmusicx://item", "YTMUSIC://item")) {
            first.open(new DataSpec(Uri.parse(uri)));
            assertArrayEquals(bytes("normal"), readAll(first));
            first.close();
        }
        assertEquals(0, providers.get());
        assertEquals(0, customSources.get());
        int normalBytes = counter.bytes;
        first.open(new DataSpec(Uri.parse("ytmusic://opaque-item")));
        Counter late = new Counter();
        first.addTransferListener(late);
        assertArrayEquals(bytes("custom"), readAll(first));
        first.close();
        assertEquals(1, providers.get());
        assertEquals(1, customSources.get());
        assertEquals(normalBytes + bytes("custom").length, counter.bytes);
        assertEquals(bytes("custom").length, late.bytes);
        second.open(new DataSpec(Uri.parse("ytmusic://another-opaque-item")));
        assertArrayEquals(bytes("custom"), readAll(second));
        second.close();
        assertEquals(1, providers.get());
        assertEquals(2, customSources.get());
        first.open(new DataSpec(Uri.parse("https://example/back-to-radio")));
        assertArrayEquals(bytes("normal"), readAll(first));
        first.close();
        assertEquals(normalBytes + bytes("customnormal").length, counter.bytes);
        assertEquals(bytes("customnormal").length, late.bytes);
    }

    @Test public void failedOpenCleansUpAndPreservesOriginalFailureBeforeReopen() throws Exception {
        final IOException openFailure = new IOException("open failed after acquiring a resource");
        final IOException closeFailure = new IOException("cleanup failed");
        MemorySource upstream = new MemorySource(bytes("recovered")) {
            boolean fail = true;
            @Override public long open(DataSpec spec) throws IOException {
                long length = super.open(spec);
                if (fail) { fail = false; throw openFailure; }
                return length;
            }
            @Override public void close() throws IOException {
                super.close();
                if (closeCalls == 1) throw closeFailure;
            }
        };
        DataSource source = factory(() -> upstream).createDataSource();
        try {
            source.open(new DataSpec(Uri.parse("https://example/fails")));
            fail("Expected open failure");
        } catch (IOException actual) {
            assertSame(openFailure, actual);
            assertArrayEquals(new Throwable[] { closeFailure }, actual.getSuppressed());
        }
        assertEquals(1, upstream.closeCalls);
        assertNull(source.getUri());
        assertTrue(source.getResponseHeaders().isEmpty());
        source.close(); // ExoPlayer may still close after a failed open; cleanup is idempotent.
        assertEquals(1, upstream.closeCalls);
        source.open(new DataSpec(Uri.parse("https://example/recovered")));
        assertArrayEquals(bytes("recovered"), readAll(source));
        source.close();
        assertEquals(2, upstream.closeCalls);
    }

    @Test public void runtimeOpenFailureAlsoCleansUpAndAllowsLocalReopen() throws Exception {
        RuntimeException failure = new IllegalArgumentException("malformed local resource");
        MemorySource upstream = new MemorySource(bytes("local")) {
            boolean fail = true;
            @Override public long open(DataSpec spec) throws IOException {
                long length = super.open(spec);
                if (fail) { fail = false; throw failure; }
                return length;
            }
        };
        DataSource source = factory(() -> upstream).createDataSource();
        try {
            source.open(new DataSpec(Uri.parse("content://example/fails")));
            fail("Expected runtime open failure");
        } catch (RuntimeException actual) {
            assertSame(failure, actual);
        }
        assertEquals(1, upstream.closeCalls);
        assertNull(source.getUri());
        source.open(new DataSpec(Uri.parse("file:///local/retry")));
        assertArrayEquals(bytes("local"), readAll(source));
        source.close();
    }

    private static PlaybackDataSourceFactory realFactory() {
        return new PlaybackDataSourceFactory(
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().getTargetContext(),
            () -> { throw new AssertionError("Real ordinary transport must not initialize custom sources"); });
    }

    private static String header(DataSource source, String name) {
        for (Map.Entry<String, List<String>> entry : source.getResponseHeaders().entrySet()) {
            if (name.equalsIgnoreCase(entry.getKey())) return entry.getValue().get(0);
        }
        return null;
    }

    @Test public void realDefaultDataSourcePreservesRedirectIcyHeadersAndTransferEvents() throws Exception {
        byte[] wire = icyWire();
        try (TransportLoopbackServer server = new TransportLoopbackServer(wire)) {
            DataSource source = realFactory().createDataSource();
            Counter counter = new Counter();
            source.addTransferListener(counter);
            DataSpec spec = new DataSpec.Builder().setUri(server.url("/radio"))
                .setHttpRequestHeaders(Collections.singletonMap("Icy-MetaData", "1")).build();
            assertEquals(wire.length, source.open(spec));
            try {
                assertEquals(server.url("/resolved/radio.mp3"), source.getUri().toString());
                assertEquals("audio/mpeg", header(source, "Content-Type"));
                assertEquals("4", header(source, "icy-metaint"));
                PlaybackIcyReader.Result result = PlaybackIcyReader.read(source);
                assertArrayEquals(bytes("ABCDEFGH"), result.audio);
                assertEquals(Collections.singletonList("StreamTitle='X';"), result.metadata);
                assertEquals(wire.length, counter.bytes);
                System.out.println("LOOPBACK ICY audioBytes=" + result.audio.length + " metadata=" + result.metadata
                    + " transferredBytes=" + counter.bytes + " redirectedUri=" + source.getUri());
            } finally { source.close(); }
            assertEquals(Arrays.asList("/radio", "/resolved/radio.mp3"), server.paths);
            for (Map<String, String> request : server.requests) assertEquals("1", request.get("Icy-MetaData"));
            assertEquals(1, counter.initializing);
            assertEquals(1, counter.starts);
            assertEquals(1, counter.ends);
            assertNull(source.getUri());
            assertTrue(source.getResponseHeaders().isEmpty());
        }
    }

    @Test public void actualHlsFactoryCreatesIndependentManifestAndChunkSources() throws Exception {
        try (TransportLoopbackServer server = new TransportLoopbackServer(icyWire())) {
            androidx.media3.exoplayer.hls.DefaultHlsDataSourceFactory hls =
                new androidx.media3.exoplayer.hls.DefaultHlsDataSourceFactory(realFactory());
            DataSource manifest = hls.createDataSource(androidx.media3.common.C.DATA_TYPE_MANIFEST);
            DataSource chunk = hls.createDataSource(androidx.media3.common.C.DATA_TYPE_MEDIA);
            assertNotSame(manifest, chunk);
            Counter manifestCounter = new Counter();
            manifest.addTransferListener(manifestCounter);
            manifest.open(new DataSpec(Uri.parse(server.url("/hls/start.m3u8"))));
            try {
                String redirected = server.url("/resolved/master.m3u8");
                assertEquals(redirected, manifest.getUri().toString());
                byte[] prefix = new byte[4];
                assertEquals(prefix.length, manifest.read(prefix, 0, prefix.length));
                String chunkUri = new java.net.URI(manifest.getUri().toString()).resolve("chunk.ts").toString();
                chunk.open(new DataSpec(Uri.parse(chunkUri)));
                try { assertArrayEquals(bytes("CHUNK"), readAll(chunk)); }
                finally { chunk.close(); }
                assertEquals(redirected, manifest.getUri().toString());
                assertEquals("application/vnd.apple.mpegurl", header(manifest, "Content-Type"));
                ByteArrayOutputStream complete = new ByteArrayOutputStream();
                complete.write(prefix);
                complete.write(readAll(manifest));
                assertArrayEquals(TransportLoopbackServer.PLAYLIST, complete.toByteArray());
                assertEquals(TransportLoopbackServer.PLAYLIST.length, manifestCounter.bytes);
            } finally { manifest.close(); }
            assertEquals(1, manifestCounter.ends);
            assertEquals(Arrays.asList("/hls/start.m3u8", "/resolved/master.m3u8", "/resolved/chunk.ts"), server.paths);
        }
    }

    @Test public void actualDefaultSourceSupportsPodcastRangesEofAndReopenAfterHttpFailure() throws Exception {
        try (TransportLoopbackServer server = new TransportLoopbackServer(icyWire())) {
            DataSource source = realFactory().createDataSource();
            try {
                source.open(new DataSpec(Uri.parse(server.url("/missing"))));
                fail("Expected HTTP 404");
            } catch (androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException expected) {
                assertEquals(404, expected.responseCode);
            }
            assertNull(source.getUri());
            assertTrue(source.getResponseHeaders().isEmpty());
            source.close();
            DataSpec range = new DataSpec.Builder().setUri(server.url("/podcast")).setPosition(2).setLength(3)
                .setKey("podcast-cache-key").setHttpRequestHeaders(Collections.singletonMap("X-Transport-Test", "range")).build();
            assertEquals(3, source.open(range));
            try {
                byte[] buffer = new byte[] { 9, 9, 9, 9, 9 };
                assertEquals(0, source.read(buffer, 1, 0));
                assertEquals(3, source.read(buffer, 1, 3));
                assertArrayEquals(new byte[] { 9, 'D', 'C', 'A', 9 }, buffer);
                assertEquals(-1, source.read(buffer, 0, buffer.length));
                assertEquals("bytes 2-4/7", header(source, "Content-Range"));
            } finally { source.close(); }
            assertEquals("bytes=2-4", server.requests.get(1).get("Range"));
            assertEquals("range", server.requests.get(1).get("X-Transport-Test"));
            source.open(new DataSpec(Uri.parse(server.url("/podcast"))));
            try { assertArrayEquals(bytes("PODCAST"), readAll(source)); }
            finally { source.close(); }
        }
    }

    @Test public void actualDefaultSourceSupportsLocalFileRangesAndSwitchingBackToNetwork() throws Exception {
        android.content.Context context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().getTargetContext();
        java.io.File file = java.io.File.createTempFile("transport-", ".mp3", context.getCacheDir());
        try {
            try (java.io.FileOutputStream output = new java.io.FileOutputStream(file)) { output.write(bytes("LOCAL-AUDIO")); }
            DataSource source = realFactory().createDataSource();
            Counter counter = new Counter();
            source.addTransferListener(counter);
            DataSpec range = new DataSpec.Builder().setUri(Uri.fromFile(file)).setPosition(6).setLength(5).build();
            assertEquals(5, source.open(range));
            try {
                assertEquals(Uri.fromFile(file), source.getUri());
                assertTrue(source.getResponseHeaders().isEmpty());
                assertArrayEquals(bytes("AUDIO"), readAll(source));
                assertEquals(5, counter.bytes);
            } finally { source.close(); }
            source.open(new DataSpec(Uri.fromFile(file)));
            try { assertArrayEquals(bytes("LOCAL-AUDIO"), readAll(source)); }
            finally { source.close(); }
            try (TransportLoopbackServer server = new TransportLoopbackServer(icyWire())) {
                source.open(new DataSpec(Uri.parse(server.url("/podcast"))));
                try { assertArrayEquals(bytes("PODCAST"), readAll(source)); }
                finally { source.close(); }
            }
            assertEquals(3, counter.ends);
        } finally { assertTrue("Remove local fixture", file.delete()); }
    }

    @Test public void closeFailureDetachesAndDoubleOpenCannotReplaceAnActiveSource() throws Exception {
        IOException failure = new IOException("close failed");
        MemorySource upstream = new MemorySource(bytes("unchanged")) {
            @Override public void close() throws IOException {
                super.close();
                if (closeCalls == 1) throw failure;
            }
        };
        DataSource source = factory(() -> upstream).createDataSource();
        source.open(new DataSpec(Uri.parse("https://example/first")));
        try {
            source.open(new DataSpec(Uri.parse("https://example/second")));
            fail("Double open must not overwrite live transport state");
        } catch (IllegalStateException expected) { assertNotNull(source.getUri()); }
        assertArrayEquals(bytes("unchanged"), readAll(source));
        try { source.close(); fail("Expected close failure"); }
        catch (IOException actual) { assertSame(failure, actual); }
        assertNull(source.getUri());
        assertTrue(source.getResponseHeaders().isEmpty());
        source.close();
        assertEquals(1, upstream.closeCalls);
        try { source.read(new byte[1], 0, 1); fail("Closed read must fail"); }
        catch (IllegalStateException expected) { assertEquals(1, upstream.closeCalls); }
        source.open(new DataSpec(Uri.parse("https://example/reopen")));
        assertArrayEquals(bytes("unchanged"), readAll(source));
        source.close();
    }

    private static byte[] readAll(DataSource source) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[3];
        int count;
        while ((count = source.read(buffer, 0, buffer.length)) != -1) out.write(buffer, 0, count);
        return out.toByteArray();
    }

    private static class MemorySource extends BaseDataSource {
        private final byte[] payload;
        private boolean opened;
        private int position;
        int closeCalls;
        MemorySource(byte[] payload) { super(true); this.payload = payload; }
        @Override public long open(DataSpec spec) throws IOException {
            transferInitializing(spec);
            position = (int) spec.position;
            opened = true;
            transferStarted(spec);
            return payload.length - position;
        }
        @Override public int read(byte[] buffer, int offset, int length) {
            if (!opened) throw new IllegalStateException("closed");
            if (length == 0) return 0;
            if (position == payload.length) return -1;
            int count = Math.min(length, payload.length - position);
            System.arraycopy(payload, position, buffer, offset, count);
            position += count;
            bytesTransferred(count);
            return count;
        }
        @Override public Uri getUri() {
            return opened ? Uri.parse("https://resolved.example/live.mp3") : null;
        }
        @Override public Map<String, List<String>> getResponseHeaders() {
            if (!opened) return Collections.emptyMap();
            Map<String, List<String>> headers = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            headers.put("icy-metaint", Collections.singletonList("4"));
            headers.put("Content-Type", Collections.singletonList("audio/mpeg"));
            return headers;
        }
        @Override public void close() throws IOException {
            closeCalls++;
            if (opened) { opened = false; transferEnded(); }
        }
    }

    private static final class Counter implements TransferListener {
        int initializing, starts, bytes, ends;
        @Override public void onTransferInitializing(DataSource source, DataSpec spec, boolean network) { initializing++; }
        @Override public void onTransferStart(DataSource source, DataSpec spec, boolean network) { starts++; }
        @Override public void onBytesTransferred(DataSource source, DataSpec spec, boolean network, int count) { bytes += count; }
        @Override public void onTransferEnd(DataSource source, DataSpec spec, boolean network) { ends++; }
    }
}
