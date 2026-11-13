package app.relay.chat.core.route;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import app.relay.chat.core.model.Domain;
import app.relay.chat.core.model.ModelInfo;
import app.relay.chat.core.model.RouteDecision;
import app.relay.chat.core.model.RoutePrefs;
import app.relay.chat.core.model.TaskProfile;
import app.relay.chat.core.model.Tier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;

public class RouterTest {
    static final long NOW = 1_790_000_000_000L; // Sep 2026
    static final long RECENT = NOW / 1000 - 60L * 86400;

    List<ModelInfo> catalog;
    HealthTracker health;
    ModelRouter router;

    static ModelInfo model(String id, String name, int ctx, boolean free, String inputs, String params, long created) {
        try {
            JSONObject o = new JSONObject();
            o.put("id", id);
            o.put("name", name);
            o.put("context_length", ctx);
            o.put("created", created);
            JSONObject arch = new JSONObject();
            arch.put("input_modalities", new JSONArray(Arrays.asList(inputs.split(","))));
            arch.put("output_modalities", new JSONArray(Arrays.asList("text")));
            o.put("architecture", arch);
            JSONObject pricing = new JSONObject();
            pricing.put("prompt", free ? "0" : "0.000003");
            pricing.put("completion", free ? "0" : "0.000015");
            o.put("pricing", pricing);
            o.put("supported_parameters", new JSONArray(params.isEmpty() ? new ArrayList<String>() : Arrays.asList(params.split(","))));
            return ModelInfo.fromJson(o);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Before
    public void setUp() {
        catalog = new ArrayList<>();
        catalog.add(model("meta-llama/llama-3.3-70b-instruct:free", "Meta: Llama 3.3 70B Instruct (free)", 131072, true, "text", "tools,temperature", RECENT));
        catalog.add(model("qwen/qwen3-235b-a22b:free", "Qwen: Qwen3 235B A22B (free)", 131072, true, "text", "reasoning,include_reasoning,tools", RECENT));
        catalog.add(model("deepseek/deepseek-r1-0528:free", "DeepSeek: R1 0528 (free)", 163840, true, "text", "reasoning,include_reasoning", RECENT));
        catalog.add(model("google/gemma-3-27b-it:free", "Google: Gemma 3 27B (free)", 96000, true, "text,image", "temperature", RECENT));
        catalog.add(model("mistralai/mistral-small-3.2-24b-instruct:free", "Mistral: Mistral Small 3.2 24B (free)", 131072, true, "text,image", "tools", RECENT));
        catalog.add(model("meta-llama/llama-3.2-3b-instruct:free", "Meta: Llama 3.2 3B Instruct (free)", 131072, true, "text", "", RECENT));
        catalog.add(model("openai/gpt-oss-120b:free", "OpenAI: gpt-oss-120b (free)", 131072, true, "text", "reasoning,tools", RECENT));
        catalog.add(model("qwen/qwen3-coder:free", "Qwen: Qwen3 Coder 480B A35B (free)", 262144, true, "text", "tools", RECENT));
        catalog.add(model("nvidia/nemotron-nano-9b-v2:free", "NVIDIA: Nemotron Nano 9B V2 (free)", 128000, true, "text", "reasoning", RECENT));
        catalog.add(model("z-ai/glm-4.5-air:free", "Z.AI: GLM 4.5 Air (free)", 131072, true, "text", "reasoning,tools", RECENT));
        catalog.add(model("qwen/qwen2.5-vl-72b-instruct:free", "Qwen: Qwen2.5 VL 72B Instruct (free)", 32768, true, "text,image", "", RECENT - 400L * 86400));
        catalog.add(model("meta-llama/llama-guard-4-12b:free", "Meta: Llama Guard 4 12B (free)", 163840, true, "text", "", RECENT));
        catalog.add(model("openrouter/free", "Free Models Router", 200000, true, "text,image", "", RECENT));
        catalog.add(model("anthropic/claude-sonnet-x", "Anthropic: Claude Sonnet X", 200000, false, "text,image", "reasoning,tools", RECENT));
        health = new HealthTracker();
        router = new ModelRouter(health);
    }

    static TaskProfile profile(String text) {
        TaskProfiler.Input in = new TaskProfiler.Input();
        in.text = text;
        return TaskProfiler.profile(in, new RoutePrefs());
    }

    @Test
    public void parsesModelMetadata() {
        ModelInfo qwen = catalog.get(1);
        assertTrue(qwen.free);
        assertEquals(235.0, qwen.paramsB, 0.01);
        assertEquals(22.0, qwen.activeB, 0.01);
        assertTrue(qwen.supportsReasoning());
        assertEquals("Qwen3 235B A22B", qwen.shortName());
        assertEquals("131k", qwen.contextLabel());
        ModelInfo gemma = catalog.get(3);
        assertTrue(gemma.supportsImages());
        assertEquals(27.0, gemma.paramsB, 0.01);
        assertFalse(catalog.get(13).free);
        assertEquals("qwen", qwen.author());
    }

    @Test
    public void parsesSizesFromAwkwardNames() {
        assertEquals(70.0, ModelInfo.fromJson(json("a/llama-3.3-70b-instruct")).paramsB, 0.01);
        assertEquals(56.0, ModelInfo.fromJson(json("mistralai/mixtral-8x7b-instruct")).paramsB, 0.01);
        assertEquals(0.0, ModelInfo.fromJson(json("deepseek/deepseek-r1-0528")).paramsB, 0.01);
        assertEquals(1.0, ModelInfo.fromJson(json("meta/llama-3.2-1b-instruct")).paramsB, 0.01);
    }

    static JSONObject json(String id) {
        try {
            JSONObject o = new JSONObject();
            o.put("id", id);
            return o;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    public void nullFieldsDoNotBecomeTheStringNull() throws Exception {
        JSONObject o = new JSONObject("{\"id\":\"x/y\",\"name\":null,\"description\":null,\"expiration_date\":null}");
        ModelInfo m = ModelInfo.fromJson(o);
        assertEquals("x/y", m.name);
        assertEquals("", m.description);
        assertEquals("", m.expiration);
    }

    @Test
    public void greetingIsFastAndPicksASmallModel() {
        TaskProfile p = profile("hi there");
        assertEquals(Tier.FAST, p.tier);
        assertEquals(Domain.CHAT, p.domain);
        RouteDecision d = router.route(catalog, p, new RoutePrefs(), null, NOW);
        assertEquals("meta-llama/llama-3.2-3b-instruct:free", d.primary);
    }

    @Test
    public void guardAndRoutersAndPaidModelsAreNeverPrimary() {
        for (String text : new String[]{"hi", "Explain the trade-offs of microservices vs monolith in depth, step by step",
                "Fix this bug:\n```java\nint x = null;\n```"}) {
            RouteDecision d = router.route(catalog, profile(text), new RoutePrefs(), null, NOW);
            assertFalse(d.primary, d.primary.contains("guard"));
            assertFalse(d.primary, d.primary.startsWith("openrouter/"));
            assertFalse(d.primary, d.primary.startsWith("anthropic/"));
        }
    }

    @Test
    public void codeProblemsGoToACoderOrStrongModel() {
        TaskProfile p = profile("My app crashes with this stack trace, please debug it:\n"
                + "Exception in thread \"main\" java.lang.NullPointerException\n\tat app.Main.run(Main.java:42)\n```java\nString s = null;\ns.length();\n```");
        assertEquals(Domain.CODE, p.domain);
        assertNotEquals(Tier.FAST, p.tier);
        RouteDecision d = router.route(catalog, p, new RoutePrefs(), null, NOW);
        assertEquals("qwen/qwen3-coder:free", d.primary);
    }

    @Test
    public void hardMathGoesDeepToAReasoningModel() {
        TaskProfile p = profile("Prove that the square root of 2 is irrational.");
        assertEquals(Domain.MATH, p.domain);
        assertEquals(Tier.DEEP, p.tier);
        RouteDecision d = router.route(catalog, p, new RoutePrefs(), null, NOW);
        ModelInfo chosen = find(d.primary);
        assertTrue(d.primary, chosen.supportsReasoning());
        assertTrue(d.reasoningCapable);
    }

    @Test
    public void photosOnlyReachVisionModels() {
        TaskProfiler.Input in = new TaskProfiler.Input();
        in.text = "What is in this picture?";
        in.imageCount = 1;
        TaskProfile p = TaskProfiler.profile(in, new RoutePrefs());
        assertTrue(p.needsVision);
        assertEquals(Domain.VISION, p.domain);
        RouteDecision d = router.route(catalog, p, new RoutePrefs(), null, NOW);
        for (String id : d.modelIds()) {
            if (id.equals(RouteDecision.FREE_ROUTER)) continue;
            assertTrue(id, find(id).supportsImages());
        }
        assertTrue(find(d.primary).supportsImages());
    }

    @Test
    public void fallbacksAreFewDistinctAndEndWithTheFreeRouter() {
        RouteDecision d = router.route(catalog, profile("Compare REST and GraphQL for a mobile backend."), new RoutePrefs(), null, NOW);
        List<String> ids = d.modelIds();
        assertTrue(ids.toString(), ids.size() >= 2 && ids.size() <= 3);
        assertEquals(ids.size(), new HashSet<>(ids).size());
        assertEquals(RouteDecision.FREE_ROUTER, ids.get(ids.size() - 1));
        if (ids.size() == 3) assertNotEquals(find(ids.get(0)).author(), find(ids.get(1)).author());
    }

    @Test
    public void allowingPaidModelsMakesThemEligible() {
        RoutePrefs prefs = new RoutePrefs(RoutePrefs.Bias.QUALITY, true, true);
        List<String> ranked = router.rankedIds(catalog, profile("Design a fault tolerant architecture and justify each trade-off in depth"), prefs, NOW);
        assertTrue(ranked.toString(), ranked.contains("anthropic/claude-sonnet-x"));
        RouteDecision d = router.route(catalog, profile("hello"), prefs, null, NOW);
        assertFalse(d.modelIds().contains(RouteDecision.FREE_ROUTER));
    }

    @Test
    public void rateLimitedModelsAreSkippedUntilCooldownEnds() {
        TaskProfile p = profile("hi there");
        String first = router.route(catalog, p, new RoutePrefs(), null, NOW).primary;
        health.failure(first, 429, 0, NOW);
        String second = router.route(catalog, p, new RoutePrefs(), null, NOW + 1000).primary;
        assertNotEquals(first, second);
        String later = router.route(catalog, p, new RoutePrefs(), null, NOW + 40 * 60_000).primary;
        assertEquals(first, later);
    }

    @Test
    public void bigPromptsOnlyUseModelsThatFit() {
        TaskProfiler.Input in = new TaskProfiler.Input();
        in.text = "Summarize the attached report";
        in.docChars = 500_000; // ~125k tokens: only 163k and 262k windows fit
        TaskProfile p = TaskProfiler.profile(in, new RoutePrefs());
        RouteDecision d = router.route(catalog, p, new RoutePrefs(), null, NOW);
        assertTrue(d.primary, find(d.primary).contextLength >= 160_000);
    }

    @Test
    public void whenNothingFitsTheLargestWindowWins() {
        TaskProfiler.Input in = new TaskProfiler.Input();
        in.text = "Summarize the attached report";
        in.docChars = 900_000; // ~225k tokens: larger than every window
        TaskProfile p = TaskProfiler.profile(in, new RoutePrefs());
        RouteDecision d = router.route(catalog, p, new RoutePrefs(), null, NOW);
        assertEquals("qwen/qwen3-coder:free", d.primary);
    }

    @Test
    public void escalationMovesUpAndNeverRepeatsAModel() {
        TaskProfile p = profile("hi there");
        RouteDecision first = router.route(catalog, p, new RoutePrefs(), null, NOW);
        assertEquals(Tier.FAST, first.tier);
        HashSet<String> tried = new HashSet<>(first.modelIds());
        RouteDecision second = router.escalate(catalog, first, p, new RoutePrefs(), tried, NOW);
        assertEquals(Tier.BALANCED, second.tier);
        assertFalse(tried.contains(second.primary));
        tried.addAll(second.modelIds());
        RouteDecision third = router.escalate(catalog, second, p, new RoutePrefs(), tried, NOW);
        assertEquals(Tier.DEEP, third.tier);
        assertTrue(find(third.primary).supportsReasoning());
        tried.addAll(third.modelIds());
        RouteDecision fourth = router.escalate(catalog, third, p, new RoutePrefs(), tried, NOW);
        assertEquals(Tier.DEEP, fourth.tier);
        assertNotEquals(third.primary, fourth.primary);
    }

    @Test
    public void emptyCatalogFallsBackToTheFreeRouter() {
        RouteDecision d = router.route(new ArrayList<ModelInfo>(), profile("hello"), new RoutePrefs(), null, NOW);
        assertEquals(RouteDecision.FREE_ROUTER, d.primary);
        assertEquals(1, d.modelIds().size());
    }

    @Test
    public void blockedModelsAreNeverChosen() {
        RoutePrefs prefs = new RoutePrefs().withBlocked(new HashSet<>(Arrays.asList("meta-llama/llama-3.2-3b-instruct:free")));
        RouteDecision d = router.route(catalog, profile("hi there"), prefs, null, NOW);
        assertNotEquals("meta-llama/llama-3.2-3b-instruct:free", d.primary);
    }

    @Test
    public void biasChangesTierThresholds() {
        String text = "Explain how DNS resolution works and compare recursive and iterative queries";
        TaskProfiler.Input in = new TaskProfiler.Input();
        in.text = text;
        Tier speed = TaskProfiler.profile(in, new RoutePrefs(RoutePrefs.Bias.SPEED, false, true)).tier;
        Tier quality = TaskProfiler.profile(in, new RoutePrefs(RoutePrefs.Bias.QUALITY, false, true)).tier;
        assertTrue(speed.ordinal() <= quality.ordinal());
    }

    @Test
    public void explicitDeepRequestForcesDeepTier() {
        assertEquals(Tier.DEEP, profile("Please think deeply about whether to rent or buy a house in 2027").tier);
    }

    @Test
    public void terseFollowUpInheritsPreviousComplexity() {
        TaskProfiler.Input in = new TaskProfiler.Input();
        in.text = "why?";
        in.prevComplexity = 0.8;
        TaskProfile p = TaskProfiler.profile(in, new RoutePrefs());
        assertTrue(p.complexity >= 0.5);
        assertNotEquals(Tier.FAST, p.tier);
    }

    @Test
    public void documentSkillAvoidsTinyModels() {
        TaskProfiler.Input in = new TaskProfiler.Input();
        in.text = "make a short word document about recycling";
        in.fileSkill = true;
        TaskProfile p = TaskProfiler.profile(in, new RoutePrefs());
        assertEquals(Domain.DOCUMENT, p.domain);
        RouteDecision d = router.route(catalog, p, new RoutePrefs(), null, NOW);
        assertNotEquals("meta-llama/llama-3.2-3b-instruct:free", d.primary);
    }

    @Test
    public void escalationMarkerDetection() {
        EscalationDetector det = new EscalationDetector();
        assertEquals(EscalationDetector.State.HOLD, det.feed("[[ESC").state);
        assertEquals(EscalationDetector.State.ESCALATE, det.feed("ALATE]]").state);

        EscalationDetector pass = new EscalationDetector();
        assertEquals(EscalationDetector.State.HOLD, pass.feed("  [").state);
        EscalationDetector.Result r = pass.feed("x is a list");
        assertEquals(EscalationDetector.State.PASS, r.state);
        assertEquals("  [x is a list", r.flush);
        assertEquals("more", pass.feed("more").flush);

        EscalationDetector plain = new EscalationDetector();
        EscalationDetector.Result first = plain.feed("Hello");
        assertEquals(EscalationDetector.State.PASS, first.state);
        assertEquals("Hello", first.flush);

        EscalationDetector shortStream = new EscalationDetector();
        shortStream.feed("[[ES");
        assertEquals("[[ES", shortStream.finish());

        EscalationDetector lower = new EscalationDetector();
        assertEquals(EscalationDetector.State.ESCALATE, lower.feed("\n[[escalate]]").state);
    }

    @Test
    public void healthPenaltyDecays() {
        health.failure("a/b", 500, 0, NOW);
        assertTrue(health.coolingDown("a/b", NOW + 1000));
        assertFalse(health.coolingDown("a/b", NOW + 4 * 60_000));
        double early = health.penalty("a/b", NOW + 1000);
        double late = health.penalty("a/b", NOW + 30 * 60_000);
        assertTrue(early > late);
        health.success("a/b", NOW + 30 * 60_000);
    }

    private ModelInfo find(String id) {
        for (ModelInfo m : catalog) if (m.id.equals(id)) return m;
        throw new AssertionError("unknown model " + id);
    }
}
