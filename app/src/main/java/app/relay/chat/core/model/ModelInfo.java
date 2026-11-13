package app.relay.chat.core.model;

import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/** One entry of OpenRouter's /models catalog, reduced to what routing and the picker need. */
public final class ModelInfo {
    public final String id;
    public final String name;
    public final String description;
    public final int contextLength;
    public final long created;
    public final Set<String> inputModalities;
    public final Set<String> outputModalities;
    public final Set<String> supportedParams;
    public final boolean free;
    public final double promptPrice;       // USD per token, NaN when unknown
    public final double completionPrice;
    public final double intelligence;      // Artificial Analysis index when OpenRouter provides it, else NaN
    public final double coding;
    public final boolean reasoningMandatory;
    public final String expiration;        // yyyy-MM-dd or ""
    public final double paramsB;           // total parameters in billions parsed from the name, 0 = unknown
    public final double activeB;           // active parameters (MoE), 0 = unknown

    private ModelInfo(String id, String name, String description, int contextLength, long created,
                      Set<String> in, Set<String> out, Set<String> params, boolean free, double pp, double cp,
                      double intelligence, double coding, boolean mandatory, String expiration) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.contextLength = contextLength;
        this.created = created;
        this.inputModalities = in;
        this.outputModalities = out;
        this.supportedParams = params;
        this.free = free;
        this.promptPrice = pp;
        this.completionPrice = cp;
        this.intelligence = intelligence;
        this.coding = coding;
        this.reasoningMandatory = mandatory;
        this.expiration = expiration;
        double[] sizes = parseSizes((id + " " + name).toLowerCase(Locale.ROOT));
        this.paramsB = sizes[0];
        this.activeB = sizes[1];
    }

    // ------------------------------------------------------------------ parsing

    static String str(JSONObject o, String key, String dflt) {
        if (o == null || !o.has(key) || o.isNull(key)) return dflt;
        return o.optString(key, dflt);
    }

    private static Set<String> lowerSet(JSONArray arr) {
        Set<String> s = new HashSet<>();
        if (arr == null) return s;
        for (int i = 0; i < arr.length(); i++) {
            if (arr.isNull(i)) continue;
            s.add(arr.optString(i, "").toLowerCase(Locale.ROOT));
        }
        s.remove("");
        return s;
    }

    private static double price(JSONObject pricing, String key) {
        if (pricing == null || !pricing.has(key) || pricing.isNull(key)) return Double.NaN;
        try {
            return Double.parseDouble(pricing.optString(key, "NaN").trim());
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    private static double bench(JSONObject benchmarks, String needle) {
        if (benchmarks == null) return Double.NaN;
        JSONObject aa = benchmarks.optJSONObject("artificial_analysis");
        JSONObject src = aa != null ? aa : benchmarks;
        java.util.Iterator<String> it = src.keys();
        while (it.hasNext()) {
            String k = it.next();
            if (k.toLowerCase(Locale.ROOT).contains(needle) && !src.isNull(k)) {
                double v = src.optDouble(k, Double.NaN);
                if (!Double.isNaN(v)) return v;
            }
        }
        return Double.NaN;
    }

    /** Returns null for entries without an id. Never throws on odd shapes. */
    public static ModelInfo fromJson(JSONObject o) {
        if (o == null) return null;
        String id = str(o, "id", "");
        if (id.isEmpty()) return null;
        JSONObject arch = o.optJSONObject("architecture");
        Set<String> in = lowerSet(arch == null ? null : arch.optJSONArray("input_modalities"));
        Set<String> out = lowerSet(arch == null ? null : arch.optJSONArray("output_modalities"));
        if (in.isEmpty() || out.isEmpty()) {
            String modality = str(arch, "modality", "text->text").toLowerCase(Locale.ROOT);
            String[] sides = modality.split("->");
            if (in.isEmpty()) {
                in.add("text");
                if (sides[0].contains("image")) in.add("image");
                if (sides[0].contains("file")) in.add("file");
            }
            if (out.isEmpty()) {
                out.add("text");
                if (sides.length > 1 && sides[1].contains("image")) out.add("image");
            }
        }
        JSONObject pricing = o.optJSONObject("pricing");
        double pp = price(pricing, "prompt");
        double cp = price(pricing, "completion");
        double rp = price(pricing, "request");
        boolean free = pp == 0 && cp == 0 && (Double.isNaN(rp) || rp == 0);
        Set<String> params = lowerSet(o.optJSONArray("supported_parameters"));
        JSONObject reasoning = o.optJSONObject("reasoning");
        boolean mandatory = reasoning != null && (reasoning.optBoolean("mandatory", false)
                || reasoning.optBoolean("is_mandatory", false));
        JSONObject benchmarks = o.optJSONObject("benchmarks");
        String name = str(o, "name", id);
        return new ModelInfo(id, name, str(o, "description", ""), o.optInt("context_length", 0), o.optLong("created", 0),
                Collections.unmodifiableSet(in), Collections.unmodifiableSet(out), Collections.unmodifiableSet(params),
                free, pp, cp, bench(benchmarks, "intelligence"), bench(benchmarks, "coding"), mandatory,
                str(o, "expiration_date", ""));
    }

    // ------------------------------------------------------------------ derived properties

    public boolean supportsImages() {
        return inputModalities.contains("image");
    }

    public boolean producesText() {
        return outputModalities.contains("text");
    }

    public boolean supportsReasoning() {
        return supportedParams.contains("reasoning") || supportedParams.contains("include_reasoning")
                || reasoningMandatory || looksLikeReasoner();
    }

    public boolean supportsTools() {
        return supportedParams.contains("tools");
    }

    public boolean isRouter() {
        return id.startsWith("openrouter/");
    }

    public String author() {
        int slash = id.indexOf('/');
        return slash < 0 ? "" : id.substring(0, slash);
    }

    public boolean looksLikeReasoner() {
        String n = (id + " " + name).toLowerCase(Locale.ROOT);
        return n.contains("thinking") || n.contains("-r1") || n.contains("reasoner") || n.contains("qwq")
                || n.contains("magistral") || n.matches(".*\\b(o1|o3|o4)(-|\\b).*");
    }

    public boolean isExpired(String today) {
        return !expiration.isEmpty() && expiration.compareTo(today) < 0;
    }

    /** "Qwen3 235B A22B" instead of "Qwen: Qwen3 235B A22B (free)". */
    public String shortName() {
        String n = name;
        int colon = n.indexOf(':');
        if (colon > 0 && colon < n.length() - 1 && colon < 24) n = n.substring(colon + 1).trim();
        n = n.replaceAll("(?i)\\s*\\((free|beta|preview)\\)\\s*$", "").trim();
        return n.isEmpty() ? id : n;
    }

    public String contextLabel() {
        if (contextLength <= 0) return "";
        if (contextLength >= 1_000_000) return String.format(Locale.ROOT, "%.1fM", contextLength / 1_000_000.0).replace(".0M", "M");
        return (contextLength / 1000) + "k";
    }

    // ------------------------------------------------------------------ name heuristics

    private static final Pattern SIZE = Pattern.compile("(?<![a-z0-9.])(\\d+(?:\\.\\d+)?)b(?![a-z0-9])");
    private static final Pattern ACTIVE = Pattern.compile("(?<![a-z0-9])a(\\d+(?:\\.\\d+)?)b(?![a-z0-9])");
    private static final Pattern MIXTURE = Pattern.compile("(?<![a-z0-9])(\\d+)x(\\d+(?:\\.\\d+)?)b(?![a-z0-9])");

    /** {total, active} in billions; zeros when the name carries no size. */
    static double[] parseSizes(String lower) {
        double total = 0;
        double active = 0;
        Matcher mx = MIXTURE.matcher(lower);
        if (mx.find()) {
            double n = Double.parseDouble(mx.group(1));
            double each = Double.parseDouble(mx.group(2));
            total = n * each;
            active = Math.min(total, 2 * each);
        }
        Matcher a = ACTIVE.matcher(lower);
        if (a.find()) active = Double.parseDouble(a.group(1));
        Matcher m = SIZE.matcher(lower);
        double best = 0;
        while (m.find()) {
            double v = Double.parseDouble(m.group(1));
            // skip the active-parameter token ("a22b" is excluded by the lookbehind) and absurd values
            if (v <= 3000) best = Math.max(best, v);
        }
        if (total == 0) total = best;
        if (active > total) active = 0;
        return new double[]{total, active};
    }
}
