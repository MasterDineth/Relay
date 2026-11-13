package app.relay.chat.core.model;

/** Coarse task category used to bias model choice. */
public enum Domain {
    CHAT("Chat"), GENERAL("General"), CODE("Code"), MATH("Math & logic"), WRITING("Writing"), DOCUMENT("Documents"),
    ANALYSIS("Analysis"), TRANSLATE("Translation"), SUMMARIZE("Summary"), VISION("Vision");

    private final String label;

    Domain(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
