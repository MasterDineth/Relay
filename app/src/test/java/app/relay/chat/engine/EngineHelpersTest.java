package app.relay.chat.engine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import app.relay.chat.core.model.RouteDecision;
import app.relay.chat.core.model.Tier;
import app.relay.chat.data.Msg;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import org.junit.Test;

public class EngineHelpersTest {

    @Test
    public void prettifyTurnsModelIdsIntoReadableNames() {
        assertEquals("Llama 3.3 70b instruct", ChatEngine.prettify("meta-llama/llama-3.3-70b-instruct:free"));
        assertEquals("Model", ChatEngine.prettify(""));
        assertEquals("Free", ChatEngine.prettify("openrouter/free"));
    }

    @Test
    public void uniqueFileNeverOverwrites() throws IOException {
        File dir = Files.createTempDirectory("relay").toFile();
        try {
            File first = ChatEngine.uniqueFile(dir, "Plan.docx");
            assertEquals("Plan.docx", first.getName());
            assertTrue(first.createNewFile());
            File second = ChatEngine.uniqueFile(dir, "Plan.docx");
            assertEquals("Plan (2).docx", second.getName());
            assertTrue(second.createNewFile());
            assertEquals("Plan (3).docx", ChatEngine.uniqueFile(dir, "Plan.docx").getName());
            assertEquals("notes", ChatEngine.uniqueFile(dir, "notes").getName());
        } finally {
            File[] kids = dir.listFiles();
            if (kids != null) for (File k : kids) k.delete();
            dir.delete();
        }
    }

    @Test
    public void routeJsonRoundTripsIntoADecision() {
        Msg m = new Msg();
        m.modelId = "qwen/qwen3-235b-a22b:free";
        m.modelLabel = "Qwen3 235B";
        m.tier = "DEEP";
        m.route = "{\"auto\":true,\"tier\":\"DEEP\",\"primary\":\"a/b:free\",\"label\":\"A B\",\"fallbacks\":[\"c/d:free\",\"openrouter/free\"],"
                + "\"reasons\":[\"Math or logic\",\"Deep tier\"],\"actual\":\"qwen/qwen3-235b-a22b:free\",\"actualLabel\":\"Qwen3 235B\",\"reasoning\":true}";
        RouteDecision d = ChatEngine.decisionFromRoute(m);
        assertEquals("qwen/qwen3-235b-a22b:free", d.primary);
        assertEquals(Tier.DEEP, d.tier);
        assertEquals("Qwen3 235B", d.label);
        assertEquals(2, d.fallbacks.size());
        assertEquals(2, d.reasons.size());
        assertTrue(d.reasoningCapable);
    }

    @Test
    public void brokenRouteJsonStillGivesAUsableDecision() {
        Msg m = new Msg();
        m.route = "not json";
        m.tier = "FAST";
        RouteDecision d = ChatEngine.decisionFromRoute(m);
        assertEquals(RouteDecision.FREE_ROUTER, d.primary);
        assertEquals(Tier.FAST, d.tier);
        Msg empty = new Msg();
        assertEquals(Tier.BALANCED, ChatEngine.decisionFromRoute(empty).tier);
    }
}
