package app.relay.chat.core.net;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Minimal Server-Sent-Events reader: every {@code data:} line is delivered immediately; comments are ignored. */
public final class SseParser {
    private SseParser() {}

    public interface Listener {
        void onData(String data) throws IOException;
    }

    /** Returns when the stream ends or "[DONE]" arrives. */
    public static void parse(InputStream in, Listener listener) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8), 8192);
        String line;
        while ((line = reader.readLine()) != null) {
            if (line.isEmpty() || line.charAt(0) == ':') continue;
            if (!line.startsWith("data:")) continue;
            String data = line.substring(5);
            if (data.startsWith(" ")) data = data.substring(1);
            if (data.equals("[DONE]")) return;
            if (!data.isEmpty()) listener.onData(data);
        }
    }
}
