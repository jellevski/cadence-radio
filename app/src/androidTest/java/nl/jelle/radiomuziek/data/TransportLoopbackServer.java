package nl.jelle.radiomuziek.data;

import androidx.test.platform.app.InstrumentationRegistry;
import java.io.BufferedReader;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManagerFactory;

/**
 * Real loopback HTTP over TLS. Only this fixture's certificate is trusted, only while
 * the fixture is open; the production cleartext policy and hostname checks stay intact.
 * The checked-in private key/password are PUBLIC TEST FIXTURE DATA, not credentials.
 */
final class TransportLoopbackServer implements Closeable {
    static final byte[] PLAYLIST = bytes("#EXTM3U\n#EXTINF:1,\nchunk.ts\n");
    final List<String> paths = Collections.synchronizedList(new ArrayList<>());
    final List<Map<String, String>> requests = Collections.synchronizedList(new ArrayList<>());
    private final SSLServerSocket server;
    private final SSLSocketFactory previousClientFactory;
    private final Thread worker;
    private final byte[] icyWire;
    private final int icyMetaInt;
    private volatile boolean closing;
    private volatile Throwable failure;

    TransportLoopbackServer(byte[] icyWire) throws Exception {
        this(icyWire, 4);
    }

    TransportLoopbackServer(byte[] icyWire, int icyMetaInt) throws Exception {
        if (icyMetaInt <= 0) throw new IllegalArgumentException("ICY interval must be positive");
        this.icyMetaInt = icyMetaInt;
        this.icyWire = icyWire;
        char[] password = "transport-test".toCharArray();
        KeyStore store = KeyStore.getInstance("PKCS12");
        try (InputStream input = InstrumentationRegistry.getInstrumentation().getContext()
                .getAssets().open("transport-loopback.p12")) {
            store.load(input, password);
        }
        KeyManagerFactory keys = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        keys.init(store, password);
        TrustManagerFactory trust = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        trust.init(store);
        SSLContext serverTls = SSLContext.getInstance("TLS");
        serverTls.init(keys.getKeyManagers(), null, null);
        server = (SSLServerSocket) serverTls.getServerSocketFactory().createServerSocket(
            0, 8, InetAddress.getByName("127.0.0.1"));
        SSLContext clientTls = SSLContext.getInstance("TLS");
        clientTls.init(null, trust.getTrustManagers(), null);
        previousClientFactory = HttpsURLConnection.getDefaultSSLSocketFactory();
        HttpsURLConnection.setDefaultSSLSocketFactory(clientTls.getSocketFactory());
        worker = new Thread(this::serve, "transport-loopback-test");
        worker.setDaemon(true);
        worker.start();
    }

    String url(String path) { return "https://127.0.0.1:" + server.getLocalPort() + path; }

    private void serve() {
        try {
            while (!closing) {
                try (Socket socket = server.accept()) {
                    socket.setSoTimeout(5000);
                    respond(socket);
                }
            }
        } catch (SocketException e) {
            if (!closing) failure = e;
        } catch (Throwable e) {
            failure = e;
        }
    }

    private void respond(Socket socket) throws IOException {
        BufferedReader input = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
        String first = input.readLine();
        if (first == null) throw new IOException("Empty HTTP request");
        String path = first.split(" ")[1];
        Map<String, String> headers = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        String line;
        while ((line = input.readLine()) != null && !line.isEmpty()) {
            int colon = line.indexOf(':');
            if (colon > 0) headers.put(line.substring(0, colon), line.substring(colon + 1).trim());
        }
        paths.add(path);
        requests.add(headers);
        String status = "200 OK";
        String extra = "";
        String contentType = "audio/mpeg";
        byte[] body;
        switch (path) {
            case "/radio":
                status = "302 Found";
                extra = "Location: /resolved/radio.mp3\r\n";
                body = new byte[0];
                break;
            case "/resolved/radio.mp3":
                extra = "Icy-MetaInt: " + icyMetaInt + "\r\n";
                body = icyWire;
                break;
            case "/hls/start.m3u8":
                status = "302 Found";
                extra = "Location: /resolved/master.m3u8\r\n";
                body = new byte[0];
                break;
            case "/resolved/master.m3u8":
                contentType = "application/vnd.apple.mpegurl";
                body = PLAYLIST;
                break;
            case "/resolved/chunk.ts":
                contentType = "video/mp2t";
                body = bytes("CHUNK");
                break;
            case "/podcast":
                if ("bytes=2-4".equals(headers.get("Range"))) {
                    status = "206 Partial Content";
                    extra = "Content-Range: bytes 2-4/7\r\n";
                    body = bytes("DCA");
                } else body = bytes("PODCAST");
                break;
            default:
                status = "404 Not Found";
                body = new byte[0];
        }
        OutputStream output = socket.getOutputStream();
        output.write(bytes("HTTP/1.1 " + status + "\r\nContent-Type: " + contentType
            + "\r\nContent-Length: " + body.length + "\r\nConnection: close\r\n" + extra + "\r\n"));
        output.write(body);
        output.flush();
    }

    private static byte[] bytes(String s) { return s.getBytes(StandardCharsets.UTF_8); }

    @Override public void close() throws IOException {
        closing = true;
        try {
            server.close();
            try {
                worker.join(6000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException(e);
            }
            if (worker.isAlive()) throw new IOException("Loopback worker did not stop");
            if (failure != null) throw new IOException("Loopback server failed", failure);
        } finally {
            HttpsURLConnection.setDefaultSSLSocketFactory(previousClientFactory);
        }
    }
}
