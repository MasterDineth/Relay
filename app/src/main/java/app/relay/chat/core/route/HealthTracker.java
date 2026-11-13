package app.relay.chat.core.route;

import java.util.HashMap;
import java.util.Map;

/**
 * Remembers which models recently failed so the router stops picking them. Rate limits cool a model down
 * for a minute (or the server's Retry-After), outages for a few minutes; penalties decay over ten minutes.
 */
public final class HealthTracker {
    private static final class Entry {
        double fail;
        long lastFail;
        long cooldownUntil;
    }

    private final Map<String, Entry> map = new HashMap<>();

    public synchronized void success(String id, long now) {
        Entry e = map.get(id);
        if (e == null) return;
        e.fail = Math.max(0, decayed(e, now) - 15);
        e.lastFail = now;
        if (e.fail < 1 && now >= e.cooldownUntil) map.remove(id);
    }

    public synchronized void failure(String id, int httpCode, long retryAfterMs, long now) {
        double add;
        long cool;
        if (httpCode == 429) {
            add = 25;
            cool = retryAfterMs > 0 ? Math.min(retryAfterMs, 10 * 60_000L) : 60_000L;
        } else if (httpCode == 404 || httpCode == 400) {
            add = 30;
            cool = 30 * 60_000L;
        } else if (httpCode == 0 || httpCode == 408 || httpCode >= 500) {
            add = 20;
            cool = 3 * 60_000L;
        } else {
            add = 10;
            cool = 0;
        }
        Entry e = map.get(id);
        if (e == null) {
            e = new Entry();
            map.put(id, e);
        }
        e.fail = Math.min(100, decayed(e, now) + add);
        e.lastFail = now;
        e.cooldownUntil = Math.max(e.cooldownUntil, now + cool);
    }

    public synchronized boolean coolingDown(String id, long now) {
        Entry e = map.get(id);
        return e != null && now < e.cooldownUntil;
    }

    /** 0..60 points subtracted from a model's routing score. */
    public synchronized double penalty(String id, long now) {
        Entry e = map.get(id);
        if (e == null) return 0;
        return Math.min(60, decayed(e, now) * 0.6);
    }

    public synchronized void clear() {
        map.clear();
    }

    private static double decayed(Entry e, long now) {
        double dt = Math.max(0, now - e.lastFail);
        return e.fail * Math.exp(-dt / 600_000.0);
    }
}
