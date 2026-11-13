package app.relay.chat.core.net;

import org.json.JSONObject;

/** Result of GET /key: who the API key belongs to and how much it has used. */
public final class KeyInfo {
    public final String label;
    public final double usage;
    public final double limit; // NaN when unlimited
    public final boolean freeTier;

    KeyInfo(String label, double usage, double limit, boolean freeTier) {
        this.label = label;
        this.usage = usage;
        this.limit = limit;
        this.freeTier = freeTier;
    }

    static KeyInfo fromJson(JSONObject root) {
        JSONObject d = root.optJSONObject("data");
        if (d == null) d = root;
        String label = d.has("label") && !d.isNull("label") ? d.optString("label", "") : "";
        double limit = d.has("limit") && !d.isNull("limit") ? d.optDouble("limit", Double.NaN) : Double.NaN;
        return new KeyInfo(label, d.optDouble("usage", 0), limit, d.optBoolean("is_free_tier", false));
    }
}
