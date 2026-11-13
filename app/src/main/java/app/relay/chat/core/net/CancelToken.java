package app.relay.chat.core.net;

import java.net.HttpURLConnection;

/** Lets another thread abort a blocking request (closing the socket makes the read fail immediately). */
public final class CancelToken {
    private volatile boolean cancelled;
    private volatile HttpURLConnection connection;

    public boolean isCancelled() {
        return cancelled;
    }

    void attach(HttpURLConnection c) {
        connection = c;
        if (cancelled) c.disconnect();
    }

    public void cancel() {
        cancelled = true;
        HttpURLConnection c = connection;
        if (c != null) {
            try {
                c.disconnect();
            } catch (RuntimeException ignore) {
                // already closed
            }
        }
    }
}
