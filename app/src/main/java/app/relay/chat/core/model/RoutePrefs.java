package app.relay.chat.core.model;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** User-controlled knobs for the automatic router. */
public final class RoutePrefs {
    public enum Bias { SPEED, BALANCED, QUALITY }

    public Bias bias = Bias.BALANCED;
    /** When false, Auto only ever picks models whose prompt and completion price are zero. */
    public boolean allowPaid = false;
    /** Ask non-deep models to hand over hard requests via the escalation marker. */
    public boolean selfEscalation = true;
    public Set<String> favorites = Collections.emptySet();
    public Set<String> blocked = Collections.emptySet();
    public boolean autoRoute = true;
    public String manualModel = "";

    public RoutePrefs() {}

    public RoutePrefs(Bias bias, boolean allowPaid, boolean selfEscalation) {
        this.bias = bias;
        this.allowPaid = allowPaid;
        this.selfEscalation = selfEscalation;
    }

    public RoutePrefs withBlocked(Set<String> b) {
        this.blocked = b == null ? new HashSet<String>() : b;
        return this;
    }

    public RoutePrefs withFavorites(Set<String> f) {
        this.favorites = f == null ? new HashSet<String>() : f;
        return this;
    }
}
