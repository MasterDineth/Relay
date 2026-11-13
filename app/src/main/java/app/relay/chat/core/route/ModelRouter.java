package app.relay.chat.core.route;

import app.relay.chat.core.model.ModelInfo;
import app.relay.chat.core.model.RouteDecision;
import app.relay.chat.core.model.RoutePrefs;
import app.relay.chat.core.model.TaskProfile;
import app.relay.chat.core.model.Tier;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Picks a primary model plus fallbacks from the live catalog and can escalate to a stronger tier. */
public final class ModelRouter {
    private final HealthTracker health;

    public ModelRouter(HealthTracker health) {
        this.health = health == null ? new HealthTracker() : health;
    }

    private static final class Scored {
        final ModelInfo model;
        final double score;

        Scored(ModelInfo model, double score) {
            this.model = model;
            this.score = score;
        }
    }

    public static String today(long nowMs) {
        return Instant.ofEpochMilli(nowMs).atZone(ZoneOffset.UTC).toLocalDate().toString();
    }

    public RouteDecision route(List<ModelInfo> catalog, TaskProfile p, RoutePrefs prefs, Set<String> exclude, long nowMs) {
        RoutePrefs pf = prefs == null ? new RoutePrefs() : prefs;
        Set<String> ex = exclude == null ? new HashSet<String>() : exclude;
        List<Scored> ranked = rank(catalog, p, pf, ex, nowMs, true, true);
        if (ranked.isEmpty()) ranked = rank(catalog, p, pf, ex, nowMs, false, true);
        List<String> reasons = new ArrayList<>(p.reasons);
        if (ranked.isEmpty()) {
            // nothing is big enough: prefer the largest context window; the engine trims attachments to fit
            ranked = rank(catalog, p, pf, ex, nowMs, false, false);
            Collections.sort(ranked, new Comparator<Scored>() {
                @Override
                public int compare(Scored a, Scored b) {
                    int c = Integer.compare(b.model.contextLength, a.model.contextLength);
                    return c != 0 ? c : Double.compare(b.score, a.score);
                }
            });
            if (!ranked.isEmpty()) reasons.add("Largest context window available");
        }
        if (ranked.isEmpty()) {
            reasons.add("Model list unavailable \u2192 OpenRouter free router");
            return new RouteDecision(RouteDecision.FREE_ROUTER, new ArrayList<String>(), p.tier, true, reasons,
                    "Free router", false);
        }
        Scored top = ranked.get(0);
        List<String> fallbacks = new ArrayList<>();
        for (int i = 1; i < ranked.size() && fallbacks.isEmpty(); i++) {
            Scored s = ranked.get(i);
            if (!s.model.author().equals(top.model.author()) && s.score >= top.score * 0.7) fallbacks.add(s.model.id);
        }
        if (fallbacks.isEmpty() && ranked.size() > 1) fallbacks.add(ranked.get(1).model.id);
        if (!pf.allowPaid && !top.model.id.equals(RouteDecision.FREE_ROUTER)) fallbacks.add(RouteDecision.FREE_ROUTER);
        reasons.add(p.tier.label() + " tier");
        return new RouteDecision(top.model.id, fallbacks, p.tier, true, reasons, top.model.shortName(),
                top.model.supportsReasoning());
    }

    /**
     * One step up from a previous decision. {@code exclude} must contain every model already tried this turn
     * (including the one that produced the unsatisfying answer).
     */
    public RouteDecision escalate(List<ModelInfo> catalog, RouteDecision prev, TaskProfile p, RoutePrefs prefs,
                                  Set<String> exclude, long nowMs) {
        TaskProfile next = new TaskProfile();
        next.needsVision = p.needsVision;
        next.hasDocuments = p.hasDocuments;
        next.multilingual = p.multilingual;
        next.fileSkill = p.fileSkill;
        next.estimatedTokens = p.estimatedTokens;
        next.domain = p.domain;
        next.complexity = Math.max(p.complexity, 0.7);
        next.tier = prev.tier == Tier.DEEP ? Tier.DEEP : prev.tier.up();
        next.reasons.addAll(p.reasons);
        next.reasons.add("Escalated from " + prev.label);
        Set<String> ex = new HashSet<>(exclude == null ? Collections.<String>emptySet() : exclude);
        ex.add(prev.primary);
        return route(catalog, next, prefs, ex, nowMs);
    }

    private List<Scored> rank(List<ModelInfo> catalog, TaskProfile p, RoutePrefs prefs, Set<String> exclude, long nowMs,
                              boolean respectCooldown, boolean respectContext) {
        String today = today(nowMs);
        long nowSec = nowMs / 1000;
        List<Scored> out = new ArrayList<>();
        if (catalog == null) return out;
        for (ModelInfo m : catalog) {
            if (exclude.contains(m.id)) continue;
            if (!ModelScorer.eligible(m, p, prefs, today)) continue;
            if (respectContext && !ModelScorer.fitsContext(m, p)) continue;
            if (respectCooldown && health.coolingDown(m.id, nowMs)) continue;
            out.add(new Scored(m, ModelScorer.score(m, p, prefs, health.penalty(m.id, nowMs), nowSec)));
        }
        Collections.sort(out, new Comparator<Scored>() {
            @Override
            public int compare(Scored a, Scored b) {
                int c = Double.compare(b.score, a.score);
                return c != 0 ? c : a.model.id.compareTo(b.model.id);
            }
        });
        return out;
    }

    /** For tests and the model picker's "recommended" badge: ranked ids for a profile. */
    public List<String> rankedIds(List<ModelInfo> catalog, TaskProfile p, RoutePrefs prefs, long nowMs) {
        List<String> ids = new ArrayList<>();
        for (Scored s : rank(catalog, p, prefs == null ? new RoutePrefs() : prefs, new HashSet<String>(), nowMs, false, false)) {
            ids.add(s.model.id);
        }
        return ids;
    }
}
