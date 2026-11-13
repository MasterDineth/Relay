package app.relay.chat.core.model;

/** How much thinking a request deserves. Escalation moves one step to the right. */
public enum Tier {
    FAST("Fast"), BALANCED("Balanced"), DEEP("Deep");

    private final String label;

    Tier(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public Tier up() {
        return this == FAST ? BALANCED : DEEP;
    }

    public static Tier parse(String s, Tier dflt) {
        if (s == null) return dflt;
        for (Tier t : values()) if (t.name().equalsIgnoreCase(s)) return t;
        return dflt;
    }
}
