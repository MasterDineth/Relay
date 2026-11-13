package app.relay.chat.core.net;

import app.relay.chat.core.model.ModelInfo;
import app.relay.chat.core.model.Tier;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Builds the JSON body for POST /chat/completions. */
public final class ChatRequest {
    private ChatRequest() {}

    /**
     * @param modelIds ordered ids; more than one enables OpenRouter's server-side fallback ("models" array)
     * @param primary  catalog entry of the first id (may be null), used to decide whether to send reasoning options
     */
    public static JSONObject build(List<String> modelIds, JSONArray messages, Tier tier, ModelInfo primary)
            throws JSONException {
        JSONObject o = new JSONObject();
        if (modelIds.size() == 1) {
            o.put("model", modelIds.get(0));
        } else {
            o.put("models", new JSONArray(modelIds));
        }
        o.put("messages", messages);
        o.put("stream", true);
        JSONObject reasoning = reasoning(primary, tier);
        if (reasoning != null) o.put("reasoning", reasoning);
        return o;
    }

    /** Reasoning effort follows the routing tier; models that don't accept the parameter get none. */
    static JSONObject reasoning(ModelInfo m, Tier tier) throws JSONException {
        if (m == null || !m.supportedParams.contains("reasoning")) return null;
        JSONObject r = new JSONObject();
        r.put("effort", tier == Tier.FAST ? "low" : tier == Tier.BALANCED ? "medium" : "high");
        return r;
    }
}
