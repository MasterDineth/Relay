package app.relay.chat.core.net;

import java.io.IOException;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Decodes OpenAI-compatible streaming chunks as sent by OpenRouter (content, reasoning, usage, mid-stream errors). */
public final class ChatStreamReader implements SseParser.Listener {
    public interface Handler {
        void onModel(String modelId);

        void onContent(String delta);

        void onReasoning(String delta);

        void onUsage(int promptTokens, int completionTokens, double cost);
    }

    /** Thrown inside the parse loop to stop reading once an error chunk arrived. */
    static final class Stop extends IOException {
        Stop() {
            super("stream stopped");
        }
    }

    private final Handler handler;
    private String model = "";
    public String finishReason;
    public ApiError error;
    public int chunks;
    public int contentChars;

    public ChatStreamReader(Handler handler) {
        this.handler = handler;
    }

    static String strOrNull(JSONObject o, String key) {
        if (o == null || !o.has(key) || o.isNull(key)) return null;
        Object v = o.opt(key);
        return v instanceof String ? (String) v : null;
    }

    @Override
    public void onData(String data) throws IOException {
        JSONObject j;
        try {
            j = new JSONObject(data);
        } catch (JSONException e) {
            return; // keep-alive or partial garbage: ignore
        }
        chunks++;
        if (j.has("error") && !j.isNull("error")) {
            JSONObject err = j.optJSONObject("error");
            error = ApiError.fromErrorObject(err, 502);
            throw new Stop();
        }
        String m = strOrNull(j, "model");
        if (m != null && !m.isEmpty() && !m.equals(model)) {
            model = m;
            handler.onModel(m);
        }
        JSONArray choices = j.optJSONArray("choices");
        if (choices != null && choices.length() > 0) {
            JSONObject c = choices.optJSONObject(0);
            if (c != null) readChoice(c);
        }
        JSONObject usage = j.optJSONObject("usage");
        if (usage != null) {
            handler.onUsage(usage.optInt("prompt_tokens", 0), usage.optInt("completion_tokens", 0),
                    usage.optDouble("cost", 0));
        }
    }

    private void readChoice(JSONObject c) throws IOException {
        JSONObject delta = c.optJSONObject("delta");
        if (delta == null) delta = c.optJSONObject("message"); // some providers send one whole message
        if (delta != null) {
            String content = strOrNull(delta, "content");
            if (content != null && !content.isEmpty()) {
                contentChars += content.length();
                handler.onContent(content);
            }
            String reasoning = strOrNull(delta, "reasoning");
            if (reasoning == null || reasoning.isEmpty()) reasoning = strOrNull(delta, "reasoning_content");
            if (reasoning == null || reasoning.isEmpty()) reasoning = fromDetails(delta.optJSONArray("reasoning_details"));
            if (reasoning != null && !reasoning.isEmpty()) handler.onReasoning(reasoning);
        }
        String fr = strOrNull(c, "finish_reason");
        if (fr != null && !fr.isEmpty()) {
            finishReason = fr;
            if (fr.equals("error")) {
                JSONObject err = c.optJSONObject("error");
                error = err != null ? ApiError.fromErrorObject(err, 502)
                        : ApiError.of(ApiError.Kind.SERVER, "The provider ended the stream with an error.");
                throw new Stop();
            }
        }
    }

    private static String fromDetails(JSONArray details) {
        if (details == null) return null;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < details.length(); i++) {
            JSONObject d = details.optJSONObject(i);
            if (d == null) continue;
            String t = strOrNull(d, "text");
            if (t == null) t = strOrNull(d, "summary");
            if (t != null) sb.append(t);
        }
        return sb.length() == 0 ? null : sb.toString();
    }
}
