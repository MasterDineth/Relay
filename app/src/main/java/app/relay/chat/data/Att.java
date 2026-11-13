package app.relay.chat.data;

import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** An attachment: a photo or document the user added, or a file the app generated for an answer. */
public final class Att {
    public static final String IMAGE = "image";
    public static final String DOC = "doc";
    /** A generated or exported file (Word, slides, PDF, sheet, text) that belongs to an assistant message. */
    public static final String FILE = "file";

    public String kind = DOC;
    public String name = "";
    public String path = "";
    public String mime = "";
    public long size;
    /** Short description for cards, e.g. "3 slides" or "12 pages". */
    public String summary = "";
    /** Sidecar file holding extracted text of a document (never shown, only sent to the model). */
    public String textPath = "";
    public int chars;

    public boolean isImage() {
        return IMAGE.equals(kind);
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("kind", kind).put("name", name).put("path", path).put("mime", mime).put("size", size)
                    .put("summary", summary).put("textPath", textPath).put("chars", chars);
        } catch (JSONException ignore) {
            // keys are constants: cannot fail
        }
        return o;
    }

    public static Att fromJson(JSONObject o) {
        Att a = new Att();
        a.kind = o.optString("kind", DOC);
        a.name = o.optString("name", "");
        a.path = o.optString("path", "");
        a.mime = o.optString("mime", "");
        a.size = o.optLong("size", 0);
        a.summary = o.optString("summary", "");
        a.textPath = o.optString("textPath", "");
        a.chars = o.optInt("chars", 0);
        return a;
    }

    public static String toJson(List<Att> list) {
        JSONArray arr = new JSONArray();
        for (Att a : list) arr.put(a.toJson());
        return arr.toString();
    }

    public static List<Att> listFromJson(String json) {
        List<Att> out = new ArrayList<>();
        if (json == null || json.isEmpty()) return out;
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null) out.add(fromJson(o));
            }
        } catch (JSONException ignore) {
            // corrupted row: treat as no attachments
        }
        return out;
    }
}
