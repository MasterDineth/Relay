package app.relay.chat.core.route;

import app.relay.chat.core.model.Domain;
import app.relay.chat.core.model.ModelInfo;
import app.relay.chat.core.model.RoutePrefs;
import app.relay.chat.core.model.TaskProfile;
import app.relay.chat.core.model.Tier;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Scores catalog models for a task. Uses real benchmark numbers when OpenRouter supplies them and falls back
 * to name-derived heuristics (parameter count, MoE active size, family reputation, recency) otherwise.
 */
public final class ModelScorer {
    private ModelScorer() {}

    private static final Pattern EXCLUDE = Pattern.compile("(?i)(guard|embed|rerank|whisper|moderation|safeguard|audio-preview|"
            + "image-gen|imagen|lyria|deep-research|prover)|\\b(veo|sora|ocr|tts)\\b|(^|[-/])(base|pt)($|[-:])");
    private static final Pattern RP = Pattern.compile("(?i)(uncensored|abliterated|roleplay|erotic|-rp\\b|lumimaid|mythomax|noromaid|storywriter)");
    private static final Pattern SMALL_HINT = Pattern.compile("(flash|mini|lite|small|nano|haiku|instant|tiny|air|compact)");
    private static final Pattern BIG_HINT = Pattern.compile("(\\bpro\\b|large|\\bmax\\b|plus|ultra|opus|sonnet|maverick)");
    private static final Pattern VISION_HINT = Pattern.compile("(\\bvl\\b|-vl|vision|gemma-3|llama-4|pixtral|gemini|llava|mistral-small-3|molmo|internvl)");
    private static final Pattern MULTILINGUAL = Pattern.compile("(qwen|gemma|glm|aya|command|llama-3|mistral|gemini|deepseek|kimi)");
    private static final Pattern CODER = Pattern.compile("(coder|codestral|devstral|-code\\b)");

    public static boolean eligible(ModelInfo m, TaskProfile p, RoutePrefs prefs, String today) {
        if (m.isRouter() || !m.producesText() || !m.inputModalities.contains("text")) return false;
        if (!prefs.allowPaid && !m.free) return false;
        if (prefs.blocked.contains(m.id) || m.isExpired(today)) return false;
        if (EXCLUDE.matcher(m.id + " " + m.name).find() || RP.matcher(m.id).find()) return false;
        return !(p.needsVision && !m.supportsImages());
    }

    public static boolean fitsContext(ModelInfo m, TaskProfile p) {
        return m.contextLength <= 0 || m.contextLength >= p.estimatedTokens * 1.25 + 1500;
    }

    private static double log2(double v) {
        return Math.log(v) / Math.log(2);
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static boolean has(String hay, String needle) {
        return hay.contains(needle);
    }

    /** Estimated capability, 5..98. */
    public static double strength(ModelInfo m, long nowSec) {
        String n = (m.id + " " + m.name).toLowerCase(Locale.ROOT);
        if (!Double.isNaN(m.intelligence)) {
            return clamp(25 + 0.95 * clamp(m.intelligence, 0, 100), 5, 98);
        }
        double s;
        if (m.paramsB > 0) {
            double eff = m.activeB > 0 ? Math.sqrt(m.paramsB * m.activeB) : m.paramsB;
            s = 22 + 11 * log2(Math.max(1, eff));
        } else if (BIG_HINT.matcher(n).find()) {
            s = 68;
        } else if (SMALL_HINT.matcher(n).find()) {
            s = 47;
        } else {
            s = 52;
        }
        s += familyPrior(n);
        if (m.created > 0) {
            double ageDays = (nowSec - m.created) / 86400.0;
            if (ageDays < 180) s += 3;
            else if (ageDays < 365) s += 1;
            else if (ageDays > 730) s -= 4;
        }
        return clamp(s, 5, 98);
    }

    private static double familyPrior(String n) {
        if (has(n, "gpt-oss")) return 8;
        if (has(n, "deepseek")) return (has(n, "r1") || has(n, "v3")) ? 8 : 5;
        if (has(n, "qwen3")) return 6;
        if (has(n, "qwq")) return 4;
        if (has(n, "qwen")) return 2;
        if (has(n, "kimi")) return 6;
        if (has(n, "glm")) return 5;
        if (has(n, "minimax")) return 5;
        if (has(n, "gemini")) return 6;
        if (has(n, "gemma-3n")) return -3;
        if (has(n, "gemma-3")) return 3;
        if (has(n, "llama-4")) return 3;
        if (has(n, "llama-3.3")) return 3;
        if (has(n, "llama-3.1")) return 1;
        if (has(n, "magistral")) return 4;
        if (has(n, "ministral")) return -2;
        if (has(n, "mistral-large") || has(n, "mistral-medium")) return 2;
        if (has(n, "mistral-small")) return 1;
        if (has(n, "nemotron")) return 4;
        if (has(n, "step")) return 3;
        if (has(n, "hermes")) return 1;
        if (has(n, "dolphin")) return -4;
        return 0;
    }

    /** Estimated responsiveness, 5..98 (higher = faster). Uses active parameters for mixture-of-experts. */
    public static double speed(ModelInfo m) {
        String n = (m.id + " " + m.name).toLowerCase(Locale.ROOT);
        double eff;
        if (m.activeB > 0) eff = m.activeB;
        else if (m.paramsB > 0) eff = m.paramsB;
        else if (SMALL_HINT.matcher(n).find()) eff = 8;
        else if (BIG_HINT.matcher(n).find()) eff = 90;
        else eff = 30;
        double sp = 100 - 11 * log2(Math.max(1, eff));
        if (m.reasoningMandatory || m.looksLikeReasoner()) sp -= 30;
        else if (m.supportedParams.contains("reasoning")) sp -= 6;
        if (has(n, "flash") || has(n, "lite") || has(n, "mini") || has(n, "nano") || has(n, "instant")
                || has(n, "turbo") || has(n, "small")) sp += 8;
        return clamp(sp, 5, 98);
    }

    public static double score(ModelInfo m, TaskProfile p, RoutePrefs prefs, double healthPenalty, long nowSec) {
        String n = (m.id + " " + m.name).toLowerCase(Locale.ROOT);
        double st = strength(m, nowSec);
        double sp = speed(m);
        if (p.domain == Domain.CODE && !Double.isNaN(m.coding)) {
            st = 0.5 * st + 0.5 * clamp(25 + 0.95 * clamp(m.coding, 0, 100), 5, 98);
        }
        double wSpeed = p.tier == Tier.FAST ? 0.60 : p.tier == Tier.BALANCED ? 0.35 : 0.10;
        double wStrength = 1.0 - wSpeed;
        if (prefs.bias == RoutePrefs.Bias.SPEED) {
            wSpeed = Math.min(0.9, wSpeed + 0.10);
            wStrength = 1.0 - wSpeed;
        } else if (prefs.bias == RoutePrefs.Bias.QUALITY) {
            wSpeed = Math.max(0.05, wSpeed - 0.10);
            wStrength = 1.0 - wSpeed;
        }
        double s = wSpeed * sp + wStrength * st;
        boolean reasoner = m.supportsReasoning();
        if (p.tier == Tier.DEEP && reasoner) s += 14;
        if (p.tier == Tier.BALANCED && reasoner && (p.domain == Domain.MATH || p.domain == Domain.ANALYSIS)) s += 6;
        if (p.tier == Tier.FAST && (m.reasoningMandatory || m.looksLikeReasoner())) s -= 14;
        switch (p.domain) {
            case CODE:
                if (CODER.matcher(n).find()) s += 8;
                break;
            case MATH:
                if (reasoner) s += 8;
                break;
            case DOCUMENT:
                if (st < 55) s -= 10;
                if (m.contextLength >= 100_000) s += 2;
                break;
            case VISION:
                if (VISION_HINT.matcher(n).find()) s += 4;
                break;
            case TRANSLATE:
                if (MULTILINGUAL.matcher(n).find()) s += 4;
                break;
            default:
                break;
        }
        if (p.multilingual && MULTILINGUAL.matcher(n).find()) s += 4;
        if (prefs.favorites.contains(m.id)) s += 5;
        return s - healthPenalty;
    }
}
