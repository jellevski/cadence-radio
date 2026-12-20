package androidx.media3.exoplayer.source;

import androidx.media3.datasource.DataSource;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Test-only access to the actual Media3 1.4.1 package-private ICY reader. */
public final class PlaybackIcyReader {
    private PlaybackIcyReader() {}

    public static final class Result {
        public byte[] audio;
        public final List<String> metadata = new ArrayList<>();
    }

    public static Result read(DataSource source) throws IOException {
        Result result = new Result();
        DataSource reader = source;
        for (Map.Entry<String, List<String>> entry : source.getResponseHeaders().entrySet()) {
            if ("icy-metaint".equalsIgnoreCase(entry.getKey())) {
                reader = new IcyDataSource(source, Integer.parseInt(entry.getValue().get(0)),
                    metadata -> result.metadata.add(new String(metadata.getData(), 0,
                        metadata.limit(), StandardCharsets.UTF_8)));
                break;
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[3];
        int count;
        while ((count = reader.read(buffer, 0, buffer.length)) != -1) {
            out.write(buffer, 0, count);
        }
        result.audio = out.toByteArray();
        return result;
    }
}
