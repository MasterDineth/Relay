package app.relay.chat.engine;

import android.content.Context;
import app.relay.chat.core.model.ModelInfo;
import app.relay.chat.core.net.ApiError;
import app.relay.chat.core.net.OpenRouterApi;
import app.relay.chat.core.route.ModelRouter;
import app.relay.chat.data.SecureStore;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** The live OpenRouter model catalog: cached on disk, refreshed in the background, observable. */
public final class ModelStore {
    public interface Listener {
        void onModelsChanged();
    }

    private static final long STALE_MS = 6L * 3600_000L;

    private final SecureStore secure;
    private final File cacheFile;
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();
    private volatile List<ModelInfo> models = Collections.emptyList();
    private volatile long updatedAt;
    private volatile String lastError = "";
    private volatile boolean refreshing;

    public ModelStore(Context c, SecureStore secure) {
        this.secure = secure;
        this.cacheFile = new File(c.getApplicationContext().getFilesDir(), "models.json");
    }

    public void addListener(Listener l) {
        if (!listeners.contains(l)) listeners.add(l);
    }

    public void removeListener(Listener l) {
        listeners.remove(l);
    }

    private void notifyChanged() {
        Async.main(new Runnable() {
            @Override
            public void run() {
                for (Listener l : listeners) l.onModelsChanged();
            }
        });
    }

    public List<ModelInfo> all() {
        return models;
    }

    public long updatedAt() {
        return updatedAt;
    }

    public String lastError() {
        return lastError;
    }

    public boolean isRefreshing() {
        return refreshing;
    }

    public ModelInfo find(String id) {
        for (ModelInfo m : models) if (m.id.equals(id)) return m;
        return null;
    }

    /** Text-producing, non-router, non-expired models; free ones only unless paid models are allowed. */
    public List<ModelInfo> usable(boolean allowPaid) {
        String today = ModelRouter.today(System.currentTimeMillis());
        List<ModelInfo> out = new ArrayList<>();
        for (ModelInfo m : models) {
            if (m.isRouter() || !m.producesText() || m.isExpired(today)) continue;
            if (!allowPaid && !m.free) continue;
            out.add(m);
        }
        return out;
    }

    /** Loads the cached list (call from a background thread at startup). */
    public void loadCache() {
        if (!cacheFile.exists()) return;
        try (FileInputStream in = new FileInputStream(cacheFile)) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            List<ModelInfo> list = OpenRouterApi.parseModels(new String(bos.toByteArray(), StandardCharsets.UTF_8));
            models = list;
            updatedAt = cacheFile.lastModified();
            notifyChanged();
        } catch (IOException | ApiError e) {
            // a broken cache is simply ignored; the next refresh replaces it
        }
    }

    public void refreshIfStale() {
        if (models.isEmpty() || System.currentTimeMillis() - updatedAt > STALE_MS) refreshAsync();
    }

    public void refreshAsync() {
        if (refreshing) return;
        final String key = secure.getKey();
        if (key.isEmpty()) {
            lastError = "Add your API key first.";
            notifyChanged();
            return;
        }
        refreshing = true;
        notifyChanged();
        Async.io(new Runnable() {
            @Override
            public void run() {
                try {
                    String body = new OpenRouterApi(key).fetchModelsBody(true);
                    List<ModelInfo> list = OpenRouterApi.parseModels(body);
                    try (FileOutputStream out = new FileOutputStream(cacheFile)) {
                        out.write(body.getBytes(StandardCharsets.UTF_8));
                    } catch (IOException ignore) {
                        // cache is best effort
                    }
                    models = list;
                    updatedAt = System.currentTimeMillis();
                    lastError = "";
                } catch (ApiError e) {
                    lastError = e.userMessage();
                } finally {
                    refreshing = false;
                    notifyChanged();
                }
            }
        });
    }
}
