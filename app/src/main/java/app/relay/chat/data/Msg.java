package app.relay.chat.data;

import java.util.List;

/** One chat message. Mutable on purpose (it streams), so the store always hands out copies. */
public final class Msg {
    public static final String USER = "user";
    public static final String ASSISTANT = "assistant";

    public static final String DONE = "done";
    public static final String STREAMING = "streaming";
    public static final String ERROR = "error";
    public static final String STOPPED = "stopped";

    public long id;
    public long chatId;
    public String role = USER;
    public String content = "";
    public String reasoning = "";
    public String status = DONE;
    public String error = "";
    public String modelId = "";
    public String modelLabel = "";
    public String tier = "";
    /** JSON describing how the model was chosen (see ChatEngine.routeJson). */
    public String route = "";
    public String attsJson = "[]";
    /** Label of the model this answer escalated from, or "". */
    public String escalatedFrom = "";
    public long created;
    public int promptTokens;
    public int completionTokens;
    public double cost;
    public long durationMs;

    public boolean isUser() {
        return USER.equals(role);
    }

    public boolean isStreaming() {
        return STREAMING.equals(status);
    }

    public List<Att> atts() {
        return Att.listFromJson(attsJson);
    }

    public void setAtts(List<Att> list) {
        attsJson = Att.toJson(list);
    }

    public Msg copy() {
        Msg m = new Msg();
        m.id = id;
        m.chatId = chatId;
        m.role = role;
        m.content = content;
        m.reasoning = reasoning;
        m.status = status;
        m.error = error;
        m.modelId = modelId;
        m.modelLabel = modelLabel;
        m.tier = tier;
        m.route = route;
        m.attsJson = attsJson;
        m.escalatedFrom = escalatedFrom;
        m.created = created;
        m.promptTokens = promptTokens;
        m.completionTokens = completionTokens;
        m.cost = cost;
        m.durationMs = durationMs;
        return m;
    }
}
