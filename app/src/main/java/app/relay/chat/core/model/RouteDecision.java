package app.relay.chat.core.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Outcome of routing: which model to try first, who backs it up, and why. */
public final class RouteDecision {
    public static final String FREE_ROUTER = "openrouter/free";

    public final String primary;
    public final List<String> fallbacks;
    public final Tier tier;
    public final boolean auto;
    public final List<String> reasons;
    /** Short label for the UI, e.g. "Qwen3 235B". */
    public final String label;
    public final boolean reasoningCapable;

    public RouteDecision(String primary, List<String> fallbacks, Tier tier, boolean auto, List<String> reasons,
                         String label, boolean reasoningCapable) {
        this.primary = primary;
        this.fallbacks = Collections.unmodifiableList(new ArrayList<>(fallbacks));
        this.tier = tier;
        this.auto = auto;
        this.reasons = Collections.unmodifiableList(new ArrayList<>(reasons));
        this.label = label;
        this.reasoningCapable = reasoningCapable;
    }

    /** Ordered ids for OpenRouter's server-side fallback (primary first). */
    public List<String> modelIds() {
        List<String> ids = new ArrayList<>();
        ids.add(primary);
        for (String f : fallbacks) if (!ids.contains(f)) ids.add(f);
        return ids;
    }

    public String reasonsLine() {
        StringBuilder sb = new StringBuilder();
        for (String r : reasons) {
            if (sb.length() > 0) sb.append(" \u00B7 ");
            sb.append(r);
        }
        return sb.toString();
    }
}
