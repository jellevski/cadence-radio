package nl.jelle.radiomuziek.data;

import android.content.Context;
import android.net.Uri;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.DataSpec;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.datasource.TransferListener;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Isolates ordinary radio, podcast and local playback from an opaque custom transport.
 *
 * <p>Each create call owns an independent normal source. Only an exact, case-sensitive
 * {@code ytmusic} URI initializes the supplied custom factory. Its implementation and
 * instance-sharing policy are deliberately outside this class's responsibility.
 *
 * <p>The context constructor uses Media3's unmodified DefaultDataSource.Factory. The
 * other constructor allows an existing normal HTTP configuration and contract testing.
 * This is a DataSource delegate, not a BaseDataSource: response headers (including ICY),
 * redirected URIs and transfer events stay owned by the selected upstream source.
 */
@androidx.media3.common.util.UnstableApi
public final class PlaybackDataSourceFactory implements DataSource.Factory {
    private final DataSource.Factory normalFactory;
    private final Supplier<DataSource.Factory> customFactoryProvider;
    private DataSource.Factory customFactory;

    public PlaybackDataSourceFactory(Context context, Supplier<DataSource.Factory> customFactoryProvider) {
        this(new DefaultDataSource.Factory(context), customFactoryProvider);
    }

    public PlaybackDataSourceFactory(DataSource.Factory normalFactory,
            Supplier<DataSource.Factory> customFactoryProvider) {
        this.normalFactory = Objects.requireNonNull(normalFactory);
        this.customFactoryProvider = Objects.requireNonNull(customFactoryProvider);
    }

    @Override public DataSource createDataSource() {
        return new RoutingSource(normalFactory.createDataSource());
    }

    private synchronized DataSource.Factory customFactory() {
        if (customFactory == null) {
            customFactory = Objects.requireNonNull(customFactoryProvider.get());
        }
        return customFactory;
    }

    private final class RoutingSource implements DataSource {
        private final DataSource normal;
        private final List<TransferListener> listeners = new ArrayList<>();
        private DataSource custom;
        private DataSource active;

        RoutingSource(DataSource normal) { this.normal = Objects.requireNonNull(normal); }

        @Override public void addTransferListener(TransferListener listener) {
            Objects.requireNonNull(listener);
            if (listeners.contains(listener)) return;
            listeners.add(listener);
            normal.addTransferListener(listener);
            if (custom != null) custom.addTransferListener(listener);
        }

        @Override public long open(DataSpec spec) throws IOException {
            if (active != null) throw new IllegalStateException("Close the current source before reopening");
            DataSource selected = normal;
            if ("ytmusic".equals(spec.uri.getScheme())) {
                if (custom == null) {
                    custom = customFactory().createDataSource();
                    for (TransferListener listener : listeners) custom.addTransferListener(listener);
                }
                selected = custom;
            }
            active = selected;
            try {
                return selected.open(spec);
            } catch (IOException | RuntimeException | Error failure) {
                // open may acquire resources before failing. Detach even if cleanup fails,
                // preserve the original error, and allow the same router to be reopened.
                try {
                    close();
                } catch (IOException | RuntimeException | Error cleanupFailure) {
                    if (cleanupFailure != failure) failure.addSuppressed(cleanupFailure);
                }
                throw failure;
            }
        }

        @Override public int read(byte[] buffer, int offset, int length) throws IOException {
            if (active == null) throw new IllegalStateException("Source is not open");
            return active.read(buffer, offset, length);
        }

        @Override public Uri getUri() { return active == null ? null : active.getUri(); }

        @Override public Map<String, List<String>> getResponseHeaders() {
            return active == null ? Collections.emptyMap() : active.getResponseHeaders();
        }

        @Override public void close() throws IOException {
            try {
                if (active != null) active.close();
            } finally {
                active = null;
            }
        }
    }
}
