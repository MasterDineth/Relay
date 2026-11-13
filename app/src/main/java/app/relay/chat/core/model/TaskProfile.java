package app.relay.chat.core.model;

import java.util.ArrayList;
import java.util.List;

/** What the router learned about a request. Explainable: every decision carries human-readable reasons. */
public final class TaskProfile {
    public boolean needsVision;
    public boolean hasDocuments;
    public boolean multilingual;
    public boolean fileSkill;          // a document-creation skill is active
    public int estimatedTokens;        // prompt + history + attachments
    public Domain domain = Domain.GENERAL;
    public double complexity;          // 0..1
    public Tier tier = Tier.BALANCED;
    public final List<String> reasons = new ArrayList<>();

    public String reasonsLine() {
        StringBuilder sb = new StringBuilder();
        for (String r : reasons) {
            if (sb.length() > 0) sb.append(" \u00B7 ");
            sb.append(r);
        }
        return sb.toString();
    }
}
