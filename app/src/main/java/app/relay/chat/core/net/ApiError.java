package app.relay.chat.core.net;

import java.util.Locale;
import org.json.JSONObject;

/** Every way a request to OpenRouter can fail, classified so the UI and the router can react sensibly. */
public final class ApiError extends Exception {
    public enum Kind {
        NETWORK, TIMEOUT, AUTH, CREDITS, RATE_LIMIT, DAILY_LIMIT, MODEL_UNAVAILABLE, DATA_POLICY, CONTEXT_TOO_LONG,
        BAD_REQUEST, MODERATION, SERVER, EMPTY, CANCELLED, UNKNOWN
    }

    public final Kind kind;
    public final int http;
    public final long retryAfterMs;
    public final String detail;

    public ApiError(Kind kind, int http, String detail, long retryAfterMs) {
        super(detail == null ? kind.name() : detail);
        this.kind = kind;
        this.http = http;
        this.detail = detail == null ? "" : detail;
        this.retryAfterMs = retryAfterMs;
    }

    public static ApiError of(Kind kind, String detail) {
        return new ApiError(kind, 0, detail, 0);
    }

    // ------------------------------------------------------------------ parsing

    /** Builds an error from an HTTP status and (possibly empty / non-JSON) response body. */
    public static ApiError fromHttp(int status, String body, String retryAfterHeader) {
        String message = "";
        int code = status;
        JSONObject err = null;
        if (body != null && !body.trim().isEmpty()) {
            try {
                JSONObject root = new JSONObject(body);
                err = root.optJSONObject("error");
                if (err == null && root.has("message")) {
                    message = root.optString("message", "");
                }
            } catch (Exception ignore) {
                message = body.length() > 300 ? body.substring(0, 300) : body;
            }
        }
        long retry = parseRetryAfter(retryAfterHeader);
        if (err != null) {
            ApiError e = fromErrorObject(err, status);
            return e.retryAfterMs > 0 || retry == 0 ? e : new ApiError(e.kind, e.http, e.detail, retry);
        }
        return classify(code, message, retry);
    }

    /** Builds an error from an OpenRouter {"error": {...}} object (HTTP body or mid-stream chunk). */
    public static ApiError fromErrorObject(JSONObject err, int fallbackStatus) {
        int code = fallbackStatus;
        String message = "";
        long retry = 0;
        if (err != null) {
            code = err.optInt("code", fallbackStatus);
            if (err.has("message") && !err.isNull("message")) message = err.optString("message", "");
            JSONObject meta = err.optJSONObject("metadata");
            if (meta != null) {
                String raw = meta.has("raw") && !meta.isNull("raw") ? meta.optString("raw", "") : "";
                if (!raw.isEmpty() && (message.isEmpty() || message.toLowerCase(Locale.ROOT).contains("provider returned error"))) {
                    message = raw.length() > 400 ? raw.substring(0, 400) : raw;
                } else if (!raw.isEmpty() && !message.contains(raw) && raw.length() < 160) {
                    message = message + " (" + raw + ")";
                }
                JSONObject headers = meta.optJSONObject("headers");
                if (headers != null) {
                    double reset = headers.optDouble("X-RateLimit-Reset", Double.NaN);
                    if (!Double.isNaN(reset) && reset > 1e11) {
                        long wait = (long) reset - System.currentTimeMillis();
                        if (wait > 0 && wait < 3600_000L) retry = wait;
                    }
                }
            }
        }
        return classify(code, message, retry);
    }

    static ApiError classify(int code, String message, long retryAfterMs) {
        String m = message == null ? "" : message.toLowerCase(Locale.ROOT);
        Kind kind;
        if (code == 401 || m.contains("no auth credentials") || m.contains("invalid api key") || m.contains("user not found")) {
            kind = Kind.AUTH;
        } else if (code == 402 || m.contains("insufficient credits") || m.contains("negative balance")) {
            kind = Kind.CREDITS;
        } else if (code == 429) {
            kind = (m.contains("free-models-per-day") || m.contains("per day") || m.contains("daily")) ? Kind.DAILY_LIMIT : Kind.RATE_LIMIT;
        } else if (code == 404 && (m.contains("data policy") || m.contains("privacy"))) {
            kind = Kind.DATA_POLICY;
        } else if (code == 404 || m.contains("no endpoints found") || m.contains("model not found") || m.contains("is not a valid model")) {
            kind = Kind.MODEL_UNAVAILABLE;
        } else if (m.contains("context length") || m.contains("maximum context") || m.contains("too many tokens")
                || m.contains("input is too long") || m.contains("context window") || m.contains("prompt is too long")) {
            kind = Kind.CONTEXT_TOO_LONG;
        } else if (code == 403 || m.contains("flagged") || m.contains("moderation")) {
            kind = Kind.MODERATION;
        } else if (code == 408 || m.contains("timed out") || m.contains("timeout")) {
            kind = Kind.TIMEOUT;
        } else if (code == 400 || code == 422) {
            kind = Kind.BAD_REQUEST;
        } else if (code >= 500 || m.contains("provider returned error") || m.contains("overloaded")) {
            kind = Kind.SERVER;
        } else {
            kind = Kind.UNKNOWN;
        }
        return new ApiError(kind, code, message, retryAfterMs);
    }

    static long parseRetryAfter(String header) {
        if (header == null || header.trim().isEmpty()) return 0;
        try {
            double seconds = Double.parseDouble(header.trim());
            return (long) Math.min(seconds * 1000, 3600_000);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ------------------------------------------------------------------ behaviour

    /** True when trying a different model could succeed. */
    public boolean allowsFailover() {
        switch (kind) {
            case RATE_LIMIT:
            case MODEL_UNAVAILABLE:
            case SERVER:
            case TIMEOUT:
            case EMPTY:
            case DATA_POLICY:
                return true;
            default:
                return false;
        }
    }

    /** True for errors that mean "stop and tell the user", never retry. */
    public boolean isFatal() {
        return kind == Kind.AUTH || kind == Kind.CREDITS || kind == Kind.DAILY_LIMIT || kind == Kind.CANCELLED;
    }

    public String title() {
        switch (kind) {
            case AUTH:
                return "API key problem";
            case CREDITS:
                return "Balance problem";
            case RATE_LIMIT:
                return "Model is busy";
            case DAILY_LIMIT:
                return "Daily free limit reached";
            case MODEL_UNAVAILABLE:
                return "Model unavailable";
            case DATA_POLICY:
                return "Privacy settings block this model";
            case CONTEXT_TOO_LONG:
                return "Conversation too long";
            case MODERATION:
                return "Flagged by moderation";
            case NETWORK:
                return "No connection";
            case TIMEOUT:
                return "Took too long";
            case EMPTY:
                return "Empty answer";
            case CANCELLED:
                return "Stopped";
            default:
                return "Something went wrong";
        }
    }

    public String userMessage() {
        switch (kind) {
            case AUTH:
                return "OpenRouter rejected your API key. Check it in Settings.";
            case CREDITS:
                return "OpenRouter reports a negative or too-low balance. Even free models need a non-negative balance; "
                        + "fix it at openrouter.ai/credits.";
            case RATE_LIMIT:
                return "This model is rate limited right now. Try again in a moment or pick another model.";
            case DAILY_LIMIT:
                return "You've used today's free requests. The limit resets daily (UTC); adding credits to your "
                        + "OpenRouter account raises it.";
            case MODEL_UNAVAILABLE:
                return "That model has no available provider right now.";
            case DATA_POLICY:
                return "Your OpenRouter privacy settings exclude this model. Allow free models that may log prompts at "
                        + "openrouter.ai/settings/privacy, then retry.";
            case CONTEXT_TOO_LONG:
                return "This conversation is too long for the model. Start a new chat or pick a model with a larger context.";
            case MODERATION:
                return "The provider's moderation flagged this input." + suffix();
            case BAD_REQUEST:
                return "OpenRouter rejected the request." + suffix();
            case NETWORK:
                return "Can't reach OpenRouter. Check your connection and try again.";
            case TIMEOUT:
                return "The model took too long to answer. Try again or pick a faster model.";
            case SERVER:
                return "The provider had a hiccup. Try again, or pick another model." + suffix();
            case EMPTY:
                return "The model returned an empty answer.";
            case CANCELLED:
                return "Stopped.";
            default:
                return "Something went wrong." + suffix();
        }
    }

    private String suffix() {
        if (detail.isEmpty()) return "";
        String d = detail.length() > 220 ? detail.substring(0, 220) + "\u2026" : detail;
        return " (" + d + ")";
    }
}
