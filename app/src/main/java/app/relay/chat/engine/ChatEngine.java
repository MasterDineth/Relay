package app.relay.chat.engine;

import android.content.Context;
import app.relay.chat.core.chat.PromptBuilder;
import app.relay.chat.core.chat.Skills;
import app.relay.chat.core.chat.TitleMaker;
import app.relay.chat.core.docs.DocStyle;
import app.relay.chat.core.docs.Docs;
import app.relay.chat.core.docs.FileBlocks;
import app.relay.chat.core.model.ModelInfo;
import app.relay.chat.core.model.RouteDecision;
import app.relay.chat.core.model.RoutePrefs;
import app.relay.chat.core.model.TaskProfile;
import app.relay.chat.core.model.Tier;
import app.relay.chat.core.net.ApiError;
import app.relay.chat.core.net.CancelToken;
import app.relay.chat.core.net.ChatRequest;
import app.relay.chat.core.net.ChatStreamReader;
import app.relay.chat.core.net.OpenRouterApi;
import app.relay.chat.core.route.EscalationDetector;
import app.relay.chat.core.route.HealthTracker;
import app.relay.chat.core.route.ModelRouter;
import app.relay.chat.core.route.TaskProfiler;
import app.relay.chat.core.route.Tokens;
import app.relay.chat.data.Att;
import app.relay.chat.data.Chat;
import app.relay.chat.data.Msg;
import app.relay.chat.data.Prefs;
import app.relay.chat.data.SecureStore;
import app.relay.chat.data.ChatStore;
import app.relay.chat.data.UsageLog;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * The whole generation pipeline: profile the request, pick a model, stream the answer, recover from failures,
 * escalate when more reasoning is needed, turn file blocks into real files and name the chat.
 * One request per attempt and no extra "judge" calls, because free tiers are rate limited.
 */
public final class ChatEngine {
    public interface Listener {
        void onRunning(long chatId, boolean running);

        void onQuota(int requestsToday);
    }

    public interface ExportCallback {
        void onDone(Att file);

        void onError(String message);
    }

    private static final class Job {
        volatile boolean stopped;
        volatile CancelToken token;
    }

    private final Context app;
    private final ChatStore store;
    private final Prefs prefs;
    private final SecureStore secure;
    private final ModelStore models;
    private final HealthTracker health = new HealthTracker();
    private final ModelRouter router = new ModelRouter(health);
    private final PdfExporter pdf = new PdfExporter();
    private final Map<Long, Job> jobs = new ConcurrentHashMap<>();
    private volatile Listener listener;
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();

    public ChatEngine(Context c, ChatStore store, Prefs prefs, SecureStore secure, ModelStore models) {
        this.app = c.getApplicationContext();
        this.store = store;
        this.prefs = prefs;
        this.secure = secure;
        this.models = models;
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void addListener(Listener l) {
        if (l != null && !listeners.contains(l)) listeners.add(l);
    }

    public void removeListener(Listener l) {
        listeners.remove(l);
    }

    public boolean isRunning(long chatId) {
        return jobs.containsKey(chatId);
    }

    public void stop(long chatId) {
        Job j = jobs.get(chatId);
        if (j == null) return;
        j.stopped = true;
        CancelToken t = j.token;
        if (t != null) t.cancel();
    }

    private void running(long chatId, boolean on) {
        Listener l = listener;
        if (l != null) l.onRunning(chatId, on);
        for (Listener item : listeners) {
            item.onRunning(chatId, on);
        }
    }

    // ------------------------------------------------------------------ entry points

    public void send(final long chatId, final String text, final List<Att> atts, final Set<String> forcedSkills) {
        final Job job = new Job();
        if (jobs.putIfAbsent(chatId, job) != null) return;
        running(chatId, true);
        Async.io(new Runnable() {
            @Override
            public void run() {
                try {
                    Msg user = new Msg();
                    user.chatId = chatId;
                    user.role = Msg.USER;
                    user.content = text == null ? "" : text.trim();
                    user.setAtts(atts == null ? new ArrayList<Att>() : atts);
                    user.route = userRoute(forcedSkills, 0);
                    user = store.saveMessage(user, true);
                    new Run(chatId, user, job, null, false).execute();
                } catch (RuntimeException e) {
                    // never leave the UI stuck in "generating"
                } finally {
                    jobs.remove(chatId);
                    running(chatId, false);
                }
            }
        });
    }

    /** Re-answers from the user message before {@code msgId}; with {@code escalate} it moves up one tier first. */
    public void regenerate(final long chatId, final long msgId, final boolean escalate) {
        final Job job = new Job();
        if (jobs.putIfAbsent(chatId, job) != null) return;
        running(chatId, true);
        Async.io(new Runnable() {
            @Override
            public void run() {
                try {
                    List<Msg> all = store.messages(chatId);
                    int idx = -1;
                    for (int i = 0; i < all.size(); i++) if (all.get(i).id == msgId) idx = i;
                    if (idx < 0) return;
                    Msg target = all.get(idx);
                    Msg user = null;
                    RouteDecision prev = null;
                    if (target.isUser()) {
                        user = target;
                    } else {
                        for (int i = idx - 1; i >= 0; i--) {
                            if (all.get(i).isUser()) {
                                user = all.get(i);
                                break;
                            }
                        }
                        if (escalate) prev = decisionFromRoute(target);
                    }
                    if (user == null) return;
                    long deleteFrom = target.isUser() ? (idx + 1 < all.size() ? all.get(idx + 1).id : 0) : target.id;
                    if (deleteFrom > 0) store.deleteFrom(chatId, deleteFrom);
                    new Run(chatId, user, job, prev, escalate).execute();
                } catch (RuntimeException e) {
                    // see send()
                } finally {
                    jobs.remove(chatId);
                    running(chatId, false);
                }
            }
        });
    }

    /** Turns an answer into a file (docx, pdf, pptx, xlsx, md, txt) without any network request. */
    public void exportMessage(final long chatId, final long msgId, final String type, final ExportCallback cb) {
        Async.io(new Runnable() {
            @Override
            public void run() {
                String error = null;
                Att made = null;
                try {
                    Msg m = store.getMessage(chatId, msgId);
                    if (m == null) throw new IOException("That message is gone.");
                    String md = FileBlocks.textOnly(m.content);
                    if (md.isEmpty()) throw new IOException("There is nothing to export.");
                    Chat c = store.getChat(chatId);
                    String title = headingOf(md);
                    if (title.isEmpty() && c != null) title = c.title;
                    if (title.isEmpty()) title = "Relay answer";
                    DocStyle st = docStyle();
                    st.title(title);
                    Docs.Out o = Docs.create(title, type, md, st, pdf);
                    File f = ChatFiles.unique(FileOps.chatDir(app, chatId), o.fileName);
                    write(f, o.bytes);
                    made = fileAtt(f, o);
                    List<Att> atts = m.atts();
                    atts.add(made);
                    m.setAtts(atts);
                    store.saveMessage(m, true);
                } catch (Exception e) {
                    error = e.getMessage() == null || e.getMessage().isEmpty() ? "Couldn't create the file." : e.getMessage();
                }
                final Att fa = made;
                final String fe = error;
                Async.main(new Runnable() {
                    @Override
                    public void run() {
                        if (fe != null || fa == null) cb.onError(fe == null ? "Couldn't create the file." : fe);
                        else cb.onDone(fa);
                    }
                });
            }
        });
    }

    // ------------------------------------------------------------------ pure helpers (unit tested)

    /** "meta-llama/llama-3.3-70b-instruct:free" becomes "Llama 3.3 70b instruct". */
    public static String prettify(String id) {
        if (id == null || id.isEmpty()) return "Model";
        String s = id;
        int colon = s.indexOf(':');
        if (colon > 0) s = s.substring(0, colon);
        int slash = s.indexOf('/');
        if (slash >= 0 && slash < s.length() - 1) s = s.substring(slash + 1);
        s = s.replace('-', ' ').replace('_', ' ').trim();
        if (s.isEmpty()) return "Model";
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    static File uniqueFile(File dir, String name) {
        return ChatFiles.unique(dir, name);
    }

    /** Rebuilds the decision that produced a stored answer (used by "Think harder"). */
    static RouteDecision decisionFromRoute(Msg m) {
        JSONObject j;
        try {
            j = new JSONObject(m.route == null ? "" : m.route);
        } catch (JSONException e) {
            j = new JSONObject();
        }
        Tier tier = Tier.parse(j.optString("tier", ""), Tier.parse(m.tier, Tier.BALANCED));
        String primary = m.modelId == null ? "" : m.modelId;
        if (primary.isEmpty()) primary = j.optString("actual", "");
        if (primary.isEmpty()) primary = j.optString("primary", "");
        if (primary.isEmpty()) primary = RouteDecision.FREE_ROUTER;
        String label = m.modelLabel == null ? "" : m.modelLabel;
        if (label.isEmpty()) label = j.optString("label", "");
        if (label.isEmpty()) label = prettify(primary);
        return new RouteDecision(primary, strings(j.optJSONArray("fallbacks")), tier, j.optBoolean("auto", true),
                strings(j.optJSONArray("reasons")), label, j.optBoolean("reasoning", false));
    }

    private static List<String> strings(JSONArray arr) {
        List<String> out = new ArrayList<>();
        if (arr == null) return out;
        for (int i = 0; i < arr.length(); i++) {
            String s = arr.optString(i, "");
            if (!s.isEmpty()) out.add(s);
        }
        return out;
    }

    private static String userRoute(Set<String> skills, double complexity) {
        try {
            JSONObject o = new JSONObject();
            o.put("skills", new JSONArray(skills == null ? new ArrayList<String>() : new ArrayList<>(skills)));
            o.put("complexity", complexity);
            return o.toString();
        } catch (JSONException e) {
            return "";
        }
    }

    private static Set<String> userSkills(Msg user) {
        Set<String> out = new LinkedHashSet<>();
        try {
            out.addAll(strings(new JSONObject(user.route).optJSONArray("skills")));
        } catch (JSONException ignore) {
            // none stored
        }
        return out;
    }

    private static double complexityOf(Msg user) {
        try {
            return new JSONObject(user.route).optDouble("complexity", 0);
        } catch (JSONException e) {
            return 0;
        }
    }

    private static String headingOf(String md) {
        for (String line : md.split("\n")) {
            String t = line.trim();
            if (t.startsWith("#")) return t.replaceAll("^#+\\s*", "").replaceAll("[*_`]", "").trim();
            if (!t.isEmpty()) break;
        }
        return "";
    }

    private DocStyle docStyle() {
        DocStyle st = new DocStyle();
        String accent = prefs.accent();
        switch (accent) {
            case "teal":
                st.accent("12B5A0");
                break;
            case "violet":
                st.accent("8B4DFF");
                break;
            case "amber":
                st.accent("D98A00");
                break;
            case "rose":
                st.accent("E0356F");
                break;
            default:
                st.accent("2B59FF");
        }
        String country = Locale.getDefault().getCountry();
        st.letter("US".equals(country) || "CA".equals(country) || "MX".equals(country) || "PH".equals(country));
        return st;
    }

    private static void write(File f, byte[] data) throws IOException {
        try (FileOutputStream out = new FileOutputStream(f)) {
            out.write(data);
        }
    }

    private static Att fileAtt(File f, Docs.Out o) {
        Att a = new Att();
        a.kind = Att.FILE;
        a.name = f.getName();
        a.path = f.getAbsolutePath();
        a.mime = o.mime;
        a.size = f.length();
        a.summary = o.summary + " \u00B7 " + AttachmentProcessor.readable(f.length());
        return a;
    }

    // ------------------------------------------------------------------ one generation

    private enum Kind { SUCCESS, STOPPED, ESCALATE, FAILED }

    private static final class Outcome {
        final Kind kind;
        final ApiError error;

        Outcome(Kind kind, ApiError error) {
            this.kind = kind;
            this.error = error;
        }
    }

    private final class Run {
        final long chatId;
        final Msg user;
        final Job job;
        final RouteDecision prev;
        final boolean escalateFirst;

        Chat chat;
        List<Msg> history = new ArrayList<>();
        Set<String> skills = new LinkedHashSet<>();
        TaskProfile profile;
        RouteDecision decision;
        Msg out;
        long started;
        long lastPublish;
        String actual = "";
        String finishReason = "";
        boolean escalateRequested;
        String escalatedFrom = "";
        final StringBuilder content = new StringBuilder();
        final StringBuilder reasoning = new StringBuilder();
        final Set<String> tried = new HashSet<>();

        Run(long chatId, Msg user, Job job, RouteDecision prev, boolean escalateFirst) {
            this.chatId = chatId;
            this.user = user;
            this.job = job;
            this.prev = prev;
            this.escalateFirst = escalateFirst;
        }

        void execute() {
            started = System.currentTimeMillis();
            chat = store.getChat(chatId);
            if (chat == null) return;
            for (Msg m : store.messages(chatId)) {
                if (m.id >= user.id) break;
                history.add(m);
            }
            skills.addAll(userSkills(user));
            if (prefs.autoSkills()) skills.addAll(Skills.detect(user.content));
            profile = buildProfile();
            Msg u = user.copy();
            u.route = userRoute(skills, profile.complexity);
            store.saveMessage(u, true);
            chooseFirstDecision();
            out = new Msg();
            out.chatId = chatId;
            out.role = Msg.ASSISTANT;
            out.status = Msg.STREAMING;
            out.created = System.currentTimeMillis();
            applyDecision();
            out = store.saveMessage(out, true);

            if (secure.getKey().isEmpty()) {
                fail(ApiError.of(ApiError.Kind.AUTH, "No key"));
                return;
            }
            if (!decision.auto && profile.needsVision) {
                ModelInfo mi = models.find(decision.primary);
                if (mi != null && !mi.supportsImages()) {
                    failMessage("Can't read photos", decision.label + " can't see photos. Pick a vision model, or switch to Auto.");
                    return;
                }
            }
            loop();
        }

        TaskProfile buildProfile() {
            TaskProfiler.Input in = new TaskProfiler.Input();
            in.text = user.content;
            for (Att a : user.atts()) {
                if (a.isImage()) in.imageCount++;
                else if (Att.DOC.equals(a.kind)) in.docChars += a.chars;
            }
            int hist = 0;
            double prevComplexity = 0;
            for (Msg m : history) {
                hist += Tokens.estimate(m.content);
                if (m.isUser()) prevComplexity = complexityOf(m);
            }
            in.historyTokens = hist;
            in.prevComplexity = prevComplexity;
            in.fileSkill = !skills.isEmpty();
            TaskProfile p = TaskProfiler.profile(in, prefs.routePrefs());
            boolean isManual = !chat.isAuto() || (!prefs.autoRoute() && !prefs.manualModel().isEmpty());
            if (isManual && escalateFirst) p.tier = Tier.DEEP;
            return p;
        }

        void chooseFirstDecision() {
            long now = System.currentTimeMillis();
            boolean isManual = !chat.isAuto() || (!prefs.autoRoute() && !prefs.manualModel().isEmpty());
            String targetModel = !chat.isAuto() ? chat.manualModel : prefs.manualModel();
            if (isManual && !targetModel.isEmpty()) {
                ModelInfo mi = models.find(targetModel);
                String label = mi != null ? mi.shortName() : prettify(targetModel);
                decision = new RouteDecision(targetModel, new ArrayList<String>(), profile.tier, false,
                        Arrays.asList("Chosen by you"), label, mi != null && mi.supportsReasoning());
            } else if (escalateFirst && prev != null) {
                tried.add(prev.primary);
                decision = router.escalate(models.all(), prev, profile, prefs.routePrefs(), tried, now);
                escalatedFrom = prev.label;
            } else {
                decision = router.route(models.all(), profile, prefs.routePrefs(), tried, now);
            }
        }

        void applyDecision() {
            out.modelId = decision.primary;
            out.modelLabel = decision.label;
            out.tier = decision.tier.name();
            out.escalatedFrom = escalatedFrom;
            out.route = routeJson();
        }

        String routeJson() {
            try {
                JSONObject o = new JSONObject();
                o.put("auto", decision.auto);
                o.put("tier", decision.tier.name());
                o.put("primary", decision.primary);
                o.put("label", decision.label);
                o.put("fallbacks", new JSONArray(decision.fallbacks));
                o.put("reasons", new JSONArray(decision.reasons));
                o.put("actual", actual);
                o.put("reasoning", decision.reasoningCapable);
                o.put("domain", profile.domain.label());
                o.put("complexity", profile.complexity);
                return o.toString();
            } catch (JSONException e) {
                return "";
            }
        }

        // ---------------------------------------------------------------- attempts

        void loop() {
            boolean auto = decision.auto;
            int maxAttempts = auto ? 4 : 1;
            int attempt = 0;
            int escalations = 0;
            int shrinks = 0;
            double ctxFactor = 1.0;
            while (true) {
                if (job.stopped) {
                    finishStopped();
                    return;
                }
                boolean canSelfEscalate = auto && prefs.selfEscalation() && decision.tier != Tier.DEEP && escalations < 2;
                Outcome o = attemptOnce(ctxFactor, canSelfEscalate);
                switch (o.kind) {
                    case SUCCESS:
                        finishOk();
                        return;
                    case STOPPED:
                        finishStopped();
                        return;
                    case ESCALATE: {
                        escalations++;
                        tried.addAll(decision.modelIds());
                        escalatedFrom = decision.label;
                        decision = router.escalate(models.all(), decision, profile, prefs.routePrefs(), tried, System.currentTimeMillis());
                        actual = "";
                        applyDecision();
                        out.content = "";
                        out.reasoning = "";
                        out = store.saveMessage(out, false);
                        continue;
                    }
                    default:
                        break;
                }
                ApiError e = o.error;
                recordFailure(e);
                if (job.stopped) {
                    finishStopped();
                    return;
                }
                if (e.kind == ApiError.Kind.CONTEXT_TOO_LONG && shrinks < 2) {
                    shrinks++;
                    ctxFactor *= 0.55;
                    continue;
                }
                attempt++;
                boolean partial = content.length() > 0;
                if (!auto || e.isFatal() || !e.allowsFailover() || attempt >= maxAttempts || partial) {
                    fail(e);
                    return;
                }
                tried.addAll(failedIds());
                RouteDecision next = router.route(models.all(), profile, prefs.routePrefs(), tried, System.currentTimeMillis());
                if (next.primary.equals(decision.primary)) {
                    fail(e);
                    return;
                }
                decision = next;
                actual = "";
                applyDecision();
                out = store.saveMessage(out, false);
            }
        }

        Set<String> failedIds() {
            Set<String> ids = new HashSet<>();
            if (!actual.isEmpty()) ids.add(actual);
            else ids.addAll(decision.modelIds());
            return ids;
        }

        void recordFailure(ApiError e) {
            long now = System.currentTimeMillis();
            for (String id : failedIds()) {
                if (!id.equals(RouteDecision.FREE_ROUTER)) health.failure(id, e.http, e.retryAfterMs, now);
            }
        }

        Outcome attemptOnce(double ctxFactor, boolean allowSelfEscalation) {
            content.setLength(0);
            reasoning.setLength(0);
            out.error = "";
            actual = "";
            finishReason = "";
            escalateRequested = false;

            ModelInfo primary = models.find(decision.primary);
            JSONObject body;
            try {
                JSONArray msgs = buildMessages(primary, ctxFactor, allowSelfEscalation);
                body = ChatRequest.build(decision.modelIds(), msgs, decision.tier, primary);
            } catch (Exception e) {
                return new Outcome(Kind.FAILED, ApiError.of(ApiError.Kind.UNKNOWN, "Couldn't prepare the request."));
            }
            final CancelToken token = new CancelToken();
            job.token = token;
            if (job.stopped) return new Outcome(Kind.STOPPED, null);
            final EscalationDetector det = allowSelfEscalation ? new EscalationDetector() : null;
            Listener l = listener;
            int n = prefs.countRequest();
            if (l != null) l.onQuota(n);
            for (Listener item : listeners) {
                item.onQuota(n);
            }

            ChatStreamReader.Handler handler = new ChatStreamReader.Handler() {
                @Override
                public void onModel(String modelId) {
                    if (modelId.equals(actual)) return;
                    actual = modelId;
                    ModelInfo mi = models.find(modelId);
                    out.modelId = modelId;
                    out.modelLabel = mi != null ? mi.shortName() : prettify(modelId);
                    out.route = routeJson();
                    publish(false);
                }

                @Override
                public void onContent(String delta) {
                    if (det != null && !escalateRequested) {
                        EscalationDetector.Result r = det.feed(delta);
                        if (r.state == EscalationDetector.State.ESCALATE) {
                            escalateRequested = true;
                            token.cancel();
                        } else if (r.state == EscalationDetector.State.PASS) {
                            append(r.flush);
                        }
                    } else if (!escalateRequested) {
                        append(delta);
                    }
                }

                @Override
                public void onReasoning(String delta) {
                    if (!prefs.showReasoning() || escalateRequested) return;
                    reasoning.append(delta);
                    maybePublish();
                }

                @Override
                public void onUsage(int promptTokens, int completionTokens, double cost) {
                    out.promptTokens = promptTokens;
                    out.completionTokens = completionTokens;
                    out.cost = cost;
                }
            };
            try {
                ChatStreamReader r = new OpenRouterApi(secure.getKey()).streamChat(body, handler, token);
                if (det != null) {
                    String rest = det.finish();
                    if (!rest.isEmpty()) append(rest);
                }
                finishReason = r.finishReason == null ? "" : r.finishReason;
                if (content.toString().trim().isEmpty()) {
                    return new Outcome(Kind.FAILED, ApiError.of(ApiError.Kind.EMPTY, "Empty answer"));
                }
                String served = actual.isEmpty() ? decision.primary : actual;
                health.success(served, System.currentTimeMillis());
                return new Outcome(Kind.SUCCESS, null);
            } catch (ApiError e) {
                if (escalateRequested) return new Outcome(Kind.ESCALATE, null);
                if (e.kind == ApiError.Kind.CANCELLED || job.stopped) return new Outcome(Kind.STOPPED, null);
                return new Outcome(Kind.FAILED, e);
            }
        }

        void append(String delta) {
            content.append(delta);
            maybePublish();
        }

        void maybePublish() {
            long now = System.nanoTime() / 1_000_000L;
            if (now - lastPublish < 60) return;
            publish(false);
        }

        void publish(boolean persist) {
            lastPublish = System.nanoTime() / 1_000_000L;
            out.content = content.toString();
            out.reasoning = reasoning.toString();
            out.durationMs = System.currentTimeMillis() - started;
            out = store.saveMessage(out, persist);
        }

        // ---------------------------------------------------------------- request building

        JSONArray buildMessages(ModelInfo primary, double ctxFactor, boolean escalationRule) throws Exception {
            int ctx = primary != null && primary.contextLength > 0 ? primary.contextLength : 32000;
            int budget = (int) Math.max(2000, Math.min(ctx * 0.8 - 2000, 180000) * ctxFactor);
            String system = PromptBuilder.system(prefs.instructions(), skills, escalationRule, decision.tier,
                    LocalDate.now().toString());
            List<PromptBuilder.Turn> turns = new ArrayList<>();
            for (Msg m : history) {
                if (m.isUser()) {
                    StringBuilder sb = new StringBuilder();
                    for (Att a : m.atts()) {
                        if (Att.DOC.equals(a.kind)) {
                            String t = AttachmentProcessor.text(a);
                            boolean cut = t.length() > 12000;
                            if (cut) t = t.substring(0, 12000);
                            if (!t.isEmpty()) sb.append(PromptBuilder.attachmentBlock(a.name, t, cut));
                        } else if (a.isImage()) {
                            sb.append("[A photo was attached to this message.]\n");
                        }
                    }
                    turns.add(PromptBuilder.Turn.user(sb + m.content, null));
                } else if (!m.content.trim().isEmpty()) {
                    turns.add(PromptBuilder.Turn.assistant(m.content));
                }
            }
            List<Att> docs = new ArrayList<>();
            List<String> images = new ArrayList<>();
            for (Att a : user.atts()) {
                if (Att.DOC.equals(a.kind)) docs.add(a);
                else if (a.isImage() && images.size() < 4) images.add(ImageUtil.dataUrl(a));
            }
            int docChars = (int) Math.max(2000, budget * 3.5 * 0.7);
            StringBuilder sb = new StringBuilder();
            for (Att a : docs) {
                String t = AttachmentProcessor.text(a);
                int allowed = Math.max(1000, docChars / Math.max(1, docs.size()));
                boolean cut = t.length() > allowed;
                if (cut) t = t.substring(0, allowed);
                sb.append(PromptBuilder.attachmentBlock(a.name, t, cut));
            }
            PromptBuilder.Turn current = PromptBuilder.Turn.user(sb + user.content, images);
            return PromptBuilder.messages(system, turns, current, budget);
        }

        // ---------------------------------------------------------------- endings

        void finishOk() {
            materializeFiles();
            recordUsageTelemetry();
            out.status = Msg.DONE;
            publish(true);
            if (chat.title.isEmpty()) {
                String fallback = "New chat";
                for (Att a : user.atts()) {
                    fallback = a.name;
                    break;
                }
                store.renameChat(chatId, TitleMaker.title(user.content, fallback));
            }
        }

        void recordUsageTelemetry() {
            try {
                long ts = out.created > 0 ? out.created : System.currentTimeMillis();
                String mId = actual.isEmpty() ? (decision != null ? decision.primary : "") : actual;
                if (mId.isEmpty()) mId = out.modelId != null ? out.modelId : "";
                ModelInfo mi = models != null ? models.find(mId) : null;
                String mName = mi != null ? mi.shortName() : (out.modelLabel != null && !out.modelLabel.isEmpty() ? out.modelLabel : prettify(mId));

                int inTok = out.promptTokens;
                if (inTok <= 0) {
                    inTok = Tokens.estimate(user != null ? user.content : "");
                }
                int outTok = out.completionTokens;
                if (outTok <= 0) {
                    outTok = Tokens.estimate(content.toString());
                }
                int reasonTok = 0;
                if (reasoning.length() > 0) {
                    reasonTok = Tokens.estimate(reasoning.toString());
                }

                boolean free = (mi != null && mi.free) || mId.endsWith(":free") || (out.cost <= 0.000001 && (mi == null || mi.promptPrice <= 0));
                double cost = out.cost;
                if (cost <= 0.0 && !free && mi != null && (!Double.isNaN(mi.promptPrice) || !Double.isNaN(mi.completionPrice))) {
                    double pp = Double.isNaN(mi.promptPrice) ? 0.0 : mi.promptPrice;
                    double cp = Double.isNaN(mi.completionPrice) ? 0.0 : mi.completionPrice;
                    cost = (inTok * pp) + (outTok * cp);
                }
                if (free) {
                    cost = 0.0;
                }

                out.promptTokens = inTok;
                out.completionTokens = outTok;
                out.cost = cost;

                UsageLog log = new UsageLog(ts, mId, mName, free, inTok, outTok, reasonTok, cost);
                store.recordUsage(log);
            } catch (Exception ignore) {
            }
        }

        void finishStopped() {
            out.status = Msg.STOPPED;
            publish(true);
        }

        void fail(ApiError e) {
            failMessage(e.title(), e.userMessage());
        }

        void failMessage(String title, String message) {
            out.status = Msg.ERROR;
            out.error = title + "\n" + message;
            publish(true);
        }

        void materializeFiles() {
            String text = content.toString();
            if (!FileBlocks.containsBlock(text)) return;
            List<Att> made = new ArrayList<>(out.atts());
            File dir = FileOps.chatDir(app, chatId);
            DocStyle st = docStyle();
            StringBuilder problems = new StringBuilder();
            for (FileBlocks.Part p : FileBlocks.parse(text)) {
                if (!p.isFile) continue;
                if (!p.closed) {
                    if (problems.length() > 0) problems.append('\n');
                    problems.append("The answer was cut off before \"").append(p.name).append("\" was finished.");
                    continue;
                }
                try {
                    Docs.Out o = Docs.create(p.name, p.type, p.text, st, pdf);
                    File f = ChatFiles.unique(dir, o.fileName);
                    write(f, o.bytes);
                    made.add(fileAtt(f, o));
                } catch (Exception e) {
                    Att bad = new Att();
                    bad.kind = Att.FILE;
                    bad.name = p.name;
                    bad.path = "";
                    bad.summary = "Couldn't create this file";
                    made.add(bad);
                    if (problems.length() > 0) problems.append('\n');
                    problems.append("Couldn't create ").append(p.name).append('.');
                }
            }
            out.setAtts(made);
            if (problems.length() > 0 && out.error.isEmpty()) out.error = "File problem\n" + problems;
        }
    }

    /** Test hook: routing preferences snapshot as the engine would use them. */
    RoutePrefs routePrefs() {
        return prefs.routePrefs();
    }
}
