package app.relay.chat.core.route;

import java.util.Locale;

/**
 * Watches the first characters of a streamed answer. A non-deep model that decides the request needs more
 * reasoning replies with {@link #MARKER}; the engine then aborts and re-runs on a stronger model.
 * Text is held back only while it could still turn into the marker, so normal answers start instantly.
 */
public final class EscalationDetector {
    public static final String MARKER = "[[ESCALATE]]";

    public enum State { HOLD, PASS, ESCALATE }

    public static final class Result {
        public final State state;
        /** Text that is now safe to show (empty while holding or escalating). */
        public final String flush;

        Result(State state, String flush) {
            this.state = state;
            this.flush = flush;
        }
    }

    private final StringBuilder held = new StringBuilder();
    private boolean decided;

    public Result feed(String delta) {
        if (delta == null || delta.isEmpty()) return new Result(decided ? State.PASS : State.HOLD, "");
        if (decided) return new Result(State.PASS, delta);
        held.append(delta);
        String probe = lstrip(held.toString()).toUpperCase(Locale.ROOT);
        if (probe.startsWith(MARKER)) return new Result(State.ESCALATE, "");
        if (MARKER.startsWith(probe)) return new Result(State.HOLD, "");
        decided = true;
        String out = held.toString();
        held.setLength(0);
        return new Result(State.PASS, out);
    }

    /** Call when the stream ends: releases anything still held (it never became the marker). */
    public String finish() {
        if (decided || held.length() == 0) return "";
        decided = true;
        String out = held.toString();
        held.setLength(0);
        return out;
    }

    private static String lstrip(String s) {
        int i = 0;
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
        return s.substring(i);
    }
}
