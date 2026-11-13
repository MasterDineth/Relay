package app.relay.chat.core.net;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import app.relay.chat.core.model.ModelInfo;
import app.relay.chat.core.model.Tier;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/** Talks to a local mock server that mimics OpenRouter's wire format. */
public class OpenRouterApiTest {
    HttpServer server;
    String base;
    final AtomicReference<String> lastBody = new AtomicReference<>("");
    final AtomicReference<String> lastAuth = new AtomicReference<>("");

    interface Responder {
        void respond(HttpExchange ex) throws IOException;
    }

    void route(String path, Responder r) {
        server.createContext(path, ex -> {
            lastAuth.set(String.valueOf(ex.getRequestHeaders().getFirst("Authorization")));
            byte[] req = ex.getRequestBody().readAllBytes();
            lastBody.set(new String(req, StandardCharsets.UTF_8));
            try {
                r.respond(ex);
            } finally {
                ex.close();
            }
        });
    }

    static void send(HttpExchange ex, int code, String type, String body) throws IOException {
        byte[] b = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", type);
        ex.sendResponseHeaders(code, b.length == 0 ? -1 : b.length);
        if (b.length > 0) {
            try (OutputStream o = ex.getResponseBody()) {
                o.write(b);
            }
        }
    }

    static void sse(HttpExchange ex, String... events) throws IOException {
        StringBuilder sb = new StringBuilder(": OPENROUTER PROCESSING\n\n");
        for (String e : events) sb.append("data: ").append(e).append("\n\n");
        send(ex, 200, "text/event-stream", sb.toString());
    }

    @Before
    public void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        base = "http://127.0.0.1:" + server.getAddress().getPort() + "/api/v1";
    }

    @After
    public void stop() {
        server.stop(0);
    }

    OpenRouterApi api() {
        return new OpenRouterApi("sk-test", base, "https://example.com", "Relay");
    }

    static class Collector implements ChatStreamReader.Handler {
        final StringBuilder content = new StringBuilder();
        final StringBuilder reasoning = new StringBuilder();
        final List<String> models = new ArrayList<>();
        int prompt, completion;
        double cost;

        public void onModel(String m) {
            models.add(m);
        }

        public void onContent(String d) {
            content.append(d);
        }

        public void onReasoning(String d) {
            reasoning.append(d);
        }

        public void onUsage(int p, int c, double k) {
            prompt = p;
            completion = c;
            cost = k;
        }
    }

    JSONObject body(String model) throws Exception {
        JSONArray msgs = new JSONArray().put(new JSONObject().put("role", "user").put("content", "hi"));
        return ChatRequest.build(Arrays.asList(model), msgs, Tier.FAST, null);
    }

    @Test
    public void streamsContentReasoningAndUsage() throws Exception {
        route("/api/v1/chat/completions", ex -> sse(ex,
                "{\"id\":\"1\",\"model\":\"qwen/qwen3:free\",\"choices\":[{\"delta\":{\"role\":\"assistant\",\"content\":\"\",\"reasoning\":\"think \"}}]}",
                "{\"choices\":[{\"delta\":{\"reasoning\":\"more\"}}]}",
                "{\"choices\":[{\"delta\":{\"content\":\"Hel\"}}]}",
                "{\"choices\":[{\"delta\":{\"content\":\"lo\"},\"finish_reason\":null}]}",
                "{\"choices\":[{\"delta\":{\"content\":\"\"},\"finish_reason\":\"stop\"}],\"usage\":{\"prompt_tokens\":5,\"completion_tokens\":2,\"cost\":0}}",
                "[DONE]"));
        Collector c = new Collector();
        ChatStreamReader r = api().streamChat(body("a/b"), c, new CancelToken());
        assertEquals("Hello", c.content.toString());
        assertEquals("think more", c.reasoning.toString());
        assertEquals(Arrays.asList("qwen/qwen3:free"), c.models);
        assertEquals("stop", r.finishReason);
        assertEquals(5, c.prompt);
        assertEquals(2, c.completion);
        assertEquals("Bearer sk-test", lastAuth.get());
        assertTrue(lastBody.get().contains("\"stream\":true"));
    }

    @Test
    public void nullDeltaFieldsDoNotLeakTheWordNull() throws Exception {
        route("/api/v1/chat/completions", ex -> sse(ex,
                "{\"choices\":[{\"delta\":{\"content\":null,\"reasoning\":null}}]}",
                "{\"choices\":[{\"delta\":{\"content\":\"ok\"},\"finish_reason\":\"stop\"}]}", "[DONE]"));
        Collector c = new Collector();
        api().streamChat(body("a/b"), c, null);
        assertEquals("ok", c.content.toString());
        assertEquals("", c.reasoning.toString());
    }

    @Test
    public void httpErrorsAreClassified() throws Exception {
        String[][] cases = {
                {"401", "{\"error\":{\"code\":401,\"message\":\"No auth credentials found\"}}", "AUTH"},
                {"402", "{\"error\":{\"code\":402,\"message\":\"Insufficient credits\"}}", "CREDITS"},
                {"429", "{\"error\":{\"code\":429,\"message\":\"Rate limit exceeded: free-models-per-day\"}}", "DAILY_LIMIT"},
                {"429", "{\"error\":{\"code\":429,\"message\":\"Provider returned error\"}}", "RATE_LIMIT"},
                {"404", "{\"error\":{\"code\":404,\"message\":\"No endpoints found matching your data policy\"}}", "DATA_POLICY"},
                {"404", "{\"error\":{\"code\":404,\"message\":\"No endpoints found for x\"}}", "MODEL_UNAVAILABLE"},
                {"400", "{\"error\":{\"code\":400,\"message\":\"This model's maximum context length is 8192 tokens\"}}", "CONTEXT_TOO_LONG"},
                {"503", "{\"error\":{\"code\":503,\"message\":\"Service unavailable\"}}", "SERVER"},
                {"502", "not json at all", "SERVER"},
        };
        for (String[] cs : cases) {
            final int code = Integer.parseInt(cs[0]);
            final String payload = cs[1];
            try {
                server.removeContext("/api/v1/chat/completions");
            } catch (IllegalArgumentException firstRound) {
                // nothing registered yet
            }
            route("/api/v1/chat/completions", ex -> send(ex, code, "application/json", payload));
            try {
                api().streamChat(body("a/b"), new Collector(), null);
                fail("expected error for " + cs[2]);
            } catch (ApiError e) {
                assertEquals(cs[1], ApiError.Kind.valueOf(cs[2]), e.kind);
            }
        }
    }

    @Test
    public void retryAfterHeaderIsRead() throws Exception {
        route("/api/v1/chat/completions", ex -> {
            ex.getResponseHeaders().add("Retry-After", "7");
            send(ex, 429, "application/json", "{\"error\":{\"code\":429,\"message\":\"slow down\"}}");
        });
        try {
            api().streamChat(body("a/b"), new Collector(), null);
            fail();
        } catch (ApiError e) {
            assertEquals(ApiError.Kind.RATE_LIMIT, e.kind);
            assertEquals(7000, e.retryAfterMs);
            assertTrue(e.allowsFailover());
            assertFalse(e.isFatal());
        }
    }

    @Test
    public void midStreamErrorChunkIsReported() throws Exception {
        route("/api/v1/chat/completions", ex -> sse(ex,
                "{\"choices\":[{\"delta\":{\"content\":\"par\"}}]}",
                "{\"error\":{\"code\":502,\"message\":\"Provider returned error\"},\"choices\":[{\"delta\":{\"content\":\"\"},\"finish_reason\":\"error\"}]}"));
        Collector c = new Collector();
        try {
            api().streamChat(body("a/b"), c, null);
            fail();
        } catch (ApiError e) {
            assertEquals(ApiError.Kind.SERVER, e.kind);
            assertEquals("par", c.content.toString());
        }
    }

    @Test
    public void finishReasonErrorWithoutErrorObject() throws Exception {
        route("/api/v1/chat/completions", ex -> sse(ex,
                "{\"choices\":[{\"delta\":{\"content\":\"\"},\"finish_reason\":\"error\"}]}", "[DONE]"));
        try {
            api().streamChat(body("a/b"), new Collector(), null);
            fail();
        } catch (ApiError e) {
            assertEquals(ApiError.Kind.SERVER, e.kind);
        }
    }

    @Test
    public void providerThatIgnoresStreamingStillWorks() throws Exception {
        route("/api/v1/chat/completions", ex -> send(ex, 200, "application/json",
                "{\"model\":\"x/y\",\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"whole answer\"},\"finish_reason\":\"stop\"}]}"));
        Collector c = new Collector();
        ChatStreamReader r = api().streamChat(body("a/b"), c, null);
        assertEquals("whole answer", c.content.toString());
        assertEquals("stop", r.finishReason);
    }

    @Test
    public void droppedConnectionAfterContentIsAnError() throws Exception {
        route("/api/v1/chat/completions", ex -> sse(ex,
                "{\"choices\":[{\"delta\":{\"content\":\"partial\"}}]}"));
        Collector c = new Collector();
        try {
            api().streamChat(body("a/b"), c, null);
            fail();
        } catch (ApiError e) {
            assertEquals(ApiError.Kind.NETWORK, e.kind);
            assertEquals("partial", c.content.toString());
        }
    }

    @Test
    public void cancelBeforeStartIsReportedAsCancelled() throws Exception {
        route("/api/v1/chat/completions", ex -> sse(ex, "[DONE]"));
        CancelToken t = new CancelToken();
        t.cancel();
        try {
            api().streamChat(body("a/b"), new Collector(), t);
            fail();
        } catch (ApiError e) {
            assertEquals(ApiError.Kind.CANCELLED, e.kind);
            assertTrue(e.isFatal());
        }
    }

    @Test
    public void listModelsPrefersUserListAndFallsBack() throws Exception {
        final String userList = "{\"data\":[{\"id\":\"a/one:free\",\"name\":\"A: One (free)\",\"context_length\":8000,"
                + "\"architecture\":{\"input_modalities\":[\"text\"],\"output_modalities\":[\"text\"]},\"pricing\":{\"prompt\":\"0\",\"completion\":\"0\"}}]}";
        route("/api/v1/models/user", ex -> send(ex, 200, "application/json", userList));
        List<ModelInfo> list = api().listModels(true);
        assertEquals(1, list.size());
        assertEquals("a/one:free", list.get(0).id);
        assertTrue(list.get(0).free);

        server.removeContext("/api/v1/models/user");
        route("/api/v1/models/user", ex -> send(ex, 404, "application/json", "{\"error\":{\"code\":404,\"message\":\"nope\"}}"));
        route("/api/v1/models", ex -> send(ex, 200, "application/json",
                "{\"data\":[{\"id\":\"b/two\"},{\"id\":\"\"},{\"name\":\"no id\"}]}"));
        List<ModelInfo> fallback = api().listModels(true);
        assertEquals(1, fallback.size());
        assertEquals("b/two", fallback.get(0).id);
    }

    @Test
    public void keyInfoParses() throws Exception {
        route("/api/v1/key", ex -> send(ex, 200, "application/json",
                "{\"data\":{\"label\":\"sk-or-v1-abc...xyz\",\"usage\":1.25,\"limit\":null,\"is_free_tier\":true}}"));
        KeyInfo k = api().keyInfo();
        assertEquals(1.25, k.usage, 0.0001);
        assertTrue(k.freeTier);
        assertTrue(Double.isNaN(k.limit));
    }

    @Test
    public void badKeyOnKeyInfoIsAuthError() throws Exception {
        route("/api/v1/key", ex -> send(ex, 401, "application/json", "{\"error\":{\"code\":401,\"message\":\"User not found.\"}}"));
        try {
            api().keyInfo();
            fail();
        } catch (ApiError e) {
            assertEquals(ApiError.Kind.AUTH, e.kind);
            assertTrue(e.isFatal());
            assertTrue(e.userMessage().contains("API key"));
        }
    }

    @Test
    public void unreachableServerIsANetworkError() throws Exception {
        OpenRouterApi dead = new OpenRouterApi("k", "http://127.0.0.1:1/api/v1", "", "");
        try {
            dead.keyInfo();
            fail();
        } catch (ApiError e) {
            assertEquals(ApiError.Kind.NETWORK, e.kind);
        }
    }

    @Test
    public void requestBodyUsesModelsArrayForFallbacksAndReasoningOnlyWhenSupported() throws Exception {
        JSONArray msgs = new JSONArray().put(new JSONObject().put("role", "user").put("content", "x"));
        JSONObject single = ChatRequest.build(Arrays.asList("a/b"), msgs, Tier.DEEP, null);
        assertEquals("a/b", single.getString("model"));
        assertFalse(single.has("models"));
        assertFalse(single.has("reasoning"));
        JSONObject multi = ChatRequest.build(Arrays.asList("a/b", "c/d", "openrouter/free"), msgs, Tier.FAST, null);
        assertFalse(multi.has("model"));
        assertEquals(3, multi.getJSONArray("models").length());

        JSONObject m = new JSONObject().put("id", "q/r").put("supported_parameters", new JSONArray().put("reasoning"));
        ModelInfo info = ModelInfo.fromJson(m);
        assertEquals("high", ChatRequest.build(Arrays.asList("q/r"), msgs, Tier.DEEP, info).getJSONObject("reasoning").getString("effort"));
        assertEquals("low", ChatRequest.build(Arrays.asList("q/r"), msgs, Tier.FAST, info).getJSONObject("reasoning").getString("effort"));
        assertNull(ChatRequest.reasoning(null, Tier.DEEP));
    }
}
