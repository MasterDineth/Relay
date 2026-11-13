package app.relay.chat.core.net;

import app.relay.chat.core.model.ModelInfo;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Thin, dependency-free OpenRouter client built on HttpURLConnection. Safe to call from any background thread. */
public final class OpenRouterApi {
    public static final String DEFAULT_BASE = "https://openrouter.ai/api/v1";

    private final String key;
    private final String base;
    private final String referer;
    private final String title;

    public OpenRouterApi(String key, String base, String referer, String title) {
        this.key = key == null ? "" : key.trim();
        this.base = (base == null || base.isEmpty() ? DEFAULT_BASE : base).replaceAll("/+$", "");
        this.referer = referer == null ? "" : referer;
        this.title = title == null ? "" : title;
    }

    public OpenRouterApi(String key) {
        this(key, DEFAULT_BASE, "https://github.com/relay-app", "Relay");
    }

    private HttpURLConnection open(String path, String method, int connectMs, int readMs) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(base + path).openConnection();
        c.setRequestMethod(method);
        c.setConnectTimeout(connectMs);
        c.setReadTimeout(readMs);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("Authorization", "Bearer " + key);
        c.setRequestProperty("Accept-Encoding", "identity"); // keeps SSE unbuffered
        c.setRequestProperty("User-Agent", "Relay/1.0 (Android)");
        if (!referer.isEmpty()) c.setRequestProperty("HTTP-Referer", referer);
        if (!title.isEmpty()) c.setRequestProperty("X-Title", title);
        return c;
    }

    // ------------------------------------------------------------------ simple GETs

    private String get(String path, int readMs, CancelToken cancel) throws ApiError {
        HttpURLConnection c = null;
        try {
            c = open(path, "GET", 15_000, readMs);
            c.setRequestProperty("Accept", "application/json");
            if (cancel != null) cancel.attach(c);
            int code = c.getResponseCode();
            if (code >= 400) throw ApiError.fromHttp(code, readAll(c.getErrorStream(), 200_000), c.getHeaderField("Retry-After"));
            return readAll(c.getInputStream(), 20_000_000);
        } catch (ApiError e) {
            throw e;
        } catch (IOException e) {
            throw mapIo(e, cancel);
        } finally {
            if (c != null) c.disconnect();
        }
    }

    public KeyInfo keyInfo() throws ApiError {
        try {
            return KeyInfo.fromJson(new JSONObject(get("/key", 20_000, null)));
        } catch (JSONException e) {
            throw ApiError.of(ApiError.Kind.UNKNOWN, "Unexpected response from OpenRouter");
        }
    }

    /**
     * Lists text-capable models. When {@code userScoped} is set, tries /models/user first (respects the account's
     * privacy and provider settings) and quietly falls back to the public /models list.
     */
    public List<ModelInfo> listModels(boolean userScoped) throws ApiError {
        return parseModels(fetchModelsBody(userScoped));
    }

    /** Raw JSON of the model list (so callers can cache it). Same fallback rules as {@link #listModels}. */
    public String fetchModelsBody(boolean userScoped) throws ApiError {
        ApiError first = null;
        if (userScoped) {
            try {
                return get("/models/user", 40_000, null);
            } catch (ApiError e) {
                if (e.kind == ApiError.Kind.AUTH || e.kind == ApiError.Kind.NETWORK || e.kind == ApiError.Kind.TIMEOUT) throw e;
                first = e;
            }
        }
        try {
            return get("/models", 40_000, null);
        } catch (ApiError e) {
            throw first != null && e.kind == ApiError.Kind.UNKNOWN ? first : e;
        }
    }

    public static List<ModelInfo> parseModels(String body) throws ApiError {
        List<ModelInfo> out = new ArrayList<>();
        try {
            JSONObject root = new JSONObject(body);
            JSONArray data = root.optJSONArray("data");
            if (data == null) throw ApiError.of(ApiError.Kind.UNKNOWN, "Model list was empty");
            for (int i = 0; i < data.length(); i++) {
                ModelInfo m = ModelInfo.fromJson(data.optJSONObject(i));
                if (m != null) out.add(m);
            }
        } catch (JSONException e) {
            throw ApiError.of(ApiError.Kind.UNKNOWN, "Unexpected model list from OpenRouter");
        }
        return out;
    }

    // ------------------------------------------------------------------ chat streaming

    /**
     * Streams a chat completion. Returns the reader (finish reason, character count) when the stream ended normally;
     * throws {@link ApiError} for HTTP errors, mid-stream errors, cancellation and dropped connections.
     */
    public ChatStreamReader streamChat(JSONObject body, ChatStreamReader.Handler handler, CancelToken cancel)
            throws ApiError {
        HttpURLConnection c = null;
        ChatStreamReader reader = new ChatStreamReader(handler);
        try {
            byte[] payload = body.toString().getBytes(StandardCharsets.UTF_8);
            c = open("/chat/completions", "POST", 20_000, 90_000);
            c.setRequestProperty("Content-Type", "application/json");
            c.setRequestProperty("Accept", "text/event-stream");
            c.setDoOutput(true);
            c.setFixedLengthStreamingMode(payload.length);
            if (cancel != null) {
                cancel.attach(c);
                if (cancel.isCancelled()) throw ApiError.of(ApiError.Kind.CANCELLED, "Stopped");
            }
            try (OutputStream out = c.getOutputStream()) {
                out.write(payload);
            }
            if (cancel != null && cancel.isCancelled()) throw ApiError.of(ApiError.Kind.CANCELLED, "Stopped");
            int code = c.getResponseCode();
            if (cancel != null && cancel.isCancelled()) throw ApiError.of(ApiError.Kind.CANCELLED, "Stopped");
            if (code >= 400) throw ApiError.fromHttp(code, readAll(c.getErrorStream(), 200_000), c.getHeaderField("Retry-After"));
            String type = c.getContentType();
            try (InputStream in = c.getInputStream()) {
                if (type != null && type.toLowerCase().contains("application/json")) {
                    // provider ignored stream=true: treat the single JSON document as one chunk
                    reader.onData(readAll(in, 20_000_000));
                } else {
                    SseParser.parse(in, reader);
                }
            } catch (ChatStreamReader.Stop stop) {
                // fall through: reader.error is set
            }
            if (reader.error != null) throw reader.error;
            if (cancel != null && cancel.isCancelled()) throw ApiError.of(ApiError.Kind.CANCELLED, "Stopped");
            if (reader.finishReason == null && reader.chunks > 0 && reader.contentChars > 0) {
                throw ApiError.of(ApiError.Kind.NETWORK, "The connection dropped before the answer finished.");
            }
            return reader;
        } catch (ApiError e) {
            throw e;
        } catch (IOException e) {
            throw mapIo(e, cancel);
        } finally {
            if (c != null) c.disconnect();
        }
    }

    // ------------------------------------------------------------------ helpers

    private static ApiError mapIo(IOException e, CancelToken cancel) {
        if (cancel != null && cancel.isCancelled()) return ApiError.of(ApiError.Kind.CANCELLED, "Stopped");
        if (e instanceof SocketTimeoutException) return ApiError.of(ApiError.Kind.TIMEOUT, "Timed out");
        String m = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        return ApiError.of(ApiError.Kind.NETWORK, m);
    }

    static String readAll(InputStream in, int limit) throws IOException {
        if (in == null) return "";
        try (InputStream s = in) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = s.read(buf)) > 0) {
                if (bos.size() + n > limit) break;
                bos.write(buf, 0, n);
            }
            return new String(bos.toByteArray(), StandardCharsets.UTF_8);
        }
    }
}
