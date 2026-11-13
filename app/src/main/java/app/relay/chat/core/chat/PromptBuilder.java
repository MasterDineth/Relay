package app.relay.chat.core.chat;

import app.relay.chat.core.docs.FileBlocks;
import app.relay.chat.core.model.Tier;
import app.relay.chat.core.route.EscalationDetector;
import app.relay.chat.core.route.Tokens;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Assembles the system prompt and the message array sent to the model, trimming history to a token budget. */
public final class PromptBuilder {
    private PromptBuilder() {}

    public static final class Turn {
        public final String role; // "user" or "assistant"
        public final String text;
        public final List<String> imageDataUrls;

        public Turn(String role, String text, List<String> imageDataUrls) {
            this.role = role;
            this.text = text == null ? "" : text;
            this.imageDataUrls = imageDataUrls == null ? Collections.<String>emptyList() : imageDataUrls;
        }

        public static Turn user(String text, List<String> images) {
            return new Turn("user", text, images);
        }

        public static Turn assistant(String text) {
            return new Turn("assistant", text, null);
        }
    }

    public static String system(String customInstructions, Collection<String> skillIds, boolean escalationRule, Tier tier,
                                String todayIso) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are Relay, a helpful assistant inside a mobile chat app. Be accurate and concise, and answer in the "
                + "user's language. Format with Markdown: short paragraphs, lists when they help, fenced code blocks with a "
                + "language tag, tables only for real tabular data. If you are unsure, say so instead of guessing.");
        if (todayIso != null && !todayIso.isEmpty()) sb.append(" Today's date is ").append(todayIso).append('.');
        if (customInstructions != null && !customInstructions.trim().isEmpty()) {
            sb.append("\n\nThe user's standing instructions:\n").append(customInstructions.trim());
        }
        String skills = Skills.systemSection(skillIds);
        if (!skills.isEmpty()) sb.append("\n\n").append(skills);
        if (escalationRule && tier != Tier.DEEP) {
            sb.append("\n\nTriage: if (and only if) this request truly needs long multi-step reasoning, rigorous proofs or "
                    + "careful debugging that you cannot do reliably, reply with exactly ").append(EscalationDetector.MARKER)
                    .append(" and nothing else; a stronger model will take over. Never use it for simple questions, chat, "
                            + "writing, summaries or translation.");
        }
        return sb.toString();
    }

    /** Replaces the content of every file block with a stub, keeping the file names. */
    public static String compactFiles(String text) {
        if (!FileBlocks.containsBlock(text)) return text;
        StringBuilder sb = new StringBuilder();
        for (FileBlocks.Part p : FileBlocks.parse(text)) {
            if (p.isFile) {
                sb.append("<file name=\"").append(p.name).append("\">[content omitted: already delivered to the user]</file>");
            } else {
                sb.append(p.text);
            }
        }
        return sb.toString();
    }

    /**
     * @param budgetTokens maximum estimated tokens for system + history + current turn (history is dropped oldest-first)
     */
    public static JSONArray messages(String system, List<Turn> history, Turn current, int budgetTokens) throws JSONException {
        int used = Tokens.estimate(system) + estimate(current) + 16;
        List<Turn> kept = new ArrayList<>();
        int assistantSeen = 0;
        for (int i = history.size() - 1; i >= 0; i--) {
            Turn t = history.get(i);
            Turn use = t;
            if (t.role.equals("assistant")) {
                assistantSeen++;
                if (assistantSeen > 2) use = Turn.assistant(compactFiles(t.text));
            } else if (!t.imageDataUrls.isEmpty()) {
                use = Turn.user(t.text + "\n[A photo was attached to this earlier message.]", null);
            }
            int cost = estimate(use) + 8;
            if (used + cost > budgetTokens && !kept.isEmpty()) break;
            if (used + cost > budgetTokens && kept.isEmpty() && used > budgetTokens) break;
            used += cost;
            kept.add(use);
        }
        Collections.reverse(kept);
        // a conversation must not start with an assistant message
        while (!kept.isEmpty() && kept.get(0).role.equals("assistant")) kept.remove(0);

        JSONArray arr = new JSONArray();
        arr.put(new JSONObject().put("role", "system").put("content", system));
        for (Turn t : kept) arr.put(toJson(t));
        arr.put(toJson(current));
        return arr;
    }

    private static int estimate(Turn t) {
        return Tokens.estimate(t.text) + t.imageDataUrls.size() * 800;
    }

    private static JSONObject toJson(Turn t) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("role", t.role);
        if (t.imageDataUrls.isEmpty()) {
            o.put("content", t.text);
        } else {
            JSONArray parts = new JSONArray();
            parts.put(new JSONObject().put("type", "text").put("text", t.text.isEmpty() ? "Describe this image." : t.text));
            for (String url : t.imageDataUrls) {
                parts.put(new JSONObject().put("type", "image_url").put("image_url", new JSONObject().put("url", url)));
            }
            o.put("content", parts);
        }
        return o;
    }

    /** Wraps extracted attachment text so the model can tell it apart from the user's own words. */
    public static String attachmentBlock(String name, String text, boolean truncated) {
        return "<attachment name=\"" + name.replace("\"", "'") + "\">\n" + text
                + (truncated ? "\n[...truncated to fit the model's context window]" : "") + "\n</attachment>\n\n";
    }
}
