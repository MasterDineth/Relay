package app.relay.chat.core.docs;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Parses the in-band file protocol: a model writes {@code <file name="Report.docx"> ...markdown... </file>}
 * and the app turns that block into a real document. Works with any model (no tool calling needed) and
 * costs no extra request. Streaming-safe: an unclosed block is reported with closed == false.
 */
public final class FileBlocks {
    private FileBlocks() {}

    public static final class Part {
        public final boolean isFile;
        /** Text for text parts; raw document source for file parts. */
        public final String text;
        public final String name;     // file parts: sanitized file name (with extension)
        public final String type;     // file parts: normalised format (docx, pptx, ...)
        public final boolean closed;  // file parts: </file> seen

        Part(boolean isFile, String text, String name, String type, boolean closed) {
            this.isFile = isFile;
            this.text = text;
            this.name = name;
            this.type = type;
            this.closed = closed;
        }
    }

    public static boolean containsBlock(String raw) {
        return raw != null && indexOfOpen(raw, 0) >= 0;
    }

    /** Splits assistant output into text parts and file parts, in order. */
    public static List<Part> parse(String raw) {
        List<Part> parts = new ArrayList<>();
        if (raw == null || raw.isEmpty()) return parts;
        int pos = 0;
        while (pos < raw.length()) {
            int open = indexOfOpen(raw, pos);
            if (open < 0) {
                addText(parts, raw.substring(pos), true);
                break;
            }
            String before = raw.substring(pos, open);
            int gt = raw.indexOf('>', open);
            if (gt < 0) {
                // the opening tag itself is still streaming in: show nothing for it
                addText(parts, before, false);
                break;
            }
            String attrs = raw.substring(open + 5, gt);
            int bodyStart = gt + 1;
            int close = indexOfIgnoreCase(raw, "</file>", bodyStart);
            String body;
            boolean closed;
            int next;
            if (close < 0) {
                body = raw.substring(bodyStart);
                closed = false;
                next = raw.length();
            } else {
                body = raw.substring(bodyStart, close);
                closed = true;
                next = close + 7;
            }
            // drop a code fence that wraps the whole block (```xml <file ...> ... </file> ```), but only when it is a real
            // unmatched opener: a closing fence of an earlier code block must stay
            if (closed && endsWithFenceOpener(before) && fenceLines(before) % 2 == 1
                    && skipLeadingFenceCloser(raw, next) != next) {
                before = stripTrailingFenceOpener(before);
                next = skipLeadingFenceCloser(raw, next);
            }
            addText(parts, before, false);
            String name = attr(attrs, "name");
            if (name == null) name = attr(attrs, "filename");
            String type = attr(attrs, "type");
            if (type == null) type = attr(attrs, "format");
            String cleanName = FileNames.sanitize(name, type);
            parts.add(new Part(true, unwrapFence(body), cleanName, FileNames.extension(cleanName), closed));
            pos = next;
        }
        return parts;
    }

    /** Text with every file block removed (used for titles, notifications, copy-as-text). */
    public static String textOnly(String raw) {
        StringBuilder sb = new StringBuilder();
        for (Part p : parse(raw)) if (!p.isFile) sb.append(p.text);
        return sb.toString().trim();
    }

    // ------------------------------------------------------------------ helpers

    private static void addText(List<Part> parts, String text, boolean holdPartialTag) {
        String t = text;
        if (holdPartialTag) {
            int hold = partialTagLength(t);
            if (hold > 0) t = t.substring(0, t.length() - hold);
        }
        if (t.isEmpty()) return;
        parts.add(new Part(false, t, null, null, true));
    }

    /** Number of trailing chars that could be the start of "<file" (hidden while streaming). */
    static int partialTagLength(String s) {
        String tag = "<file";
        int max = Math.min(tag.length() - 1, s.length());
        for (int len = max; len >= 1; len--) {
            String tail = s.substring(s.length() - len).toLowerCase(Locale.ROOT);
            if (tag.startsWith(tail)) return len;
        }
        return 0;
    }

    private static int indexOfOpen(String s, int from) {
        int i = from;
        while (true) {
            i = indexOfIgnoreCase(s, "<file", i);
            if (i < 0) return -1;
            int after = i + 5;
            if (after >= s.length()) return i; // "<file" at the very end: treat as opening tag
            char c = s.charAt(after);
            if (c == ' ' || c == '>' || c == '\n' || c == '\t' || c == '\r') return i;
            i = after;
        }
    }

    private static int indexOfIgnoreCase(String s, String needle, int from) {
        int n = needle.length();
        for (int i = Math.max(0, from); i + n <= s.length(); i++) {
            if (s.regionMatches(true, i, needle, 0, n)) return i;
        }
        return -1;
    }

    static String attr(String attrs, String key) {
        String lower = attrs.toLowerCase(Locale.ROOT);
        int from = 0;
        while (true) {
            int i = lower.indexOf(key, from);
            if (i < 0) return null;
            boolean startOk = i == 0 || Character.isWhitespace(lower.charAt(i - 1));
            int j = i + key.length();
            while (j < attrs.length() && attrs.charAt(j) == ' ') j++;
            if (startOk && j < attrs.length() && attrs.charAt(j) == '=') {
                j++;
                while (j < attrs.length() && attrs.charAt(j) == ' ') j++;
                if (j >= attrs.length()) return "";
                char q = attrs.charAt(j);
                if (q == '"' || q == '\'' || q == '\u201C' || q == '\u2018') {
                    char endQ = q == '\u201C' ? '\u201D' : q == '\u2018' ? '\u2019' : q;
                    int end = attrs.indexOf(endQ, j + 1);
                    if (end < 0) end = attrs.length();
                    return attrs.substring(j + 1, end);
                }
                int end = j;
                while (end < attrs.length() && !Character.isWhitespace(attrs.charAt(end)) && attrs.charAt(end) != '/') end++;
                return attrs.substring(j, end);
            }
            from = i + key.length();
        }
    }

    private static int fenceLines(String s) {
        int n = 0;
        for (String line : s.split("\n", -1)) if (line.trim().startsWith("```")) n++;
        return n;
    }

    private static boolean endsWithFenceOpener(String before) {
        int e = before.length();
        while (e > 0 && Character.isWhitespace(before.charAt(e - 1))) e--;
        if (e == 0) return false;
        int nl = before.lastIndexOf('\n', e - 1);
        String lastLine = before.substring(nl + 1, e).trim();
        return lastLine.startsWith("```") && !lastLine.substring(3).contains("`");
    }

    private static String stripTrailingFenceOpener(String before) {
        int e = before.length();
        while (e > 0 && (before.charAt(e - 1) == ' ' || before.charAt(e - 1) == '\t'
                || before.charAt(e - 1) == '\n' || before.charAt(e - 1) == '\r')) {
            e--;
        }
        if (e == 0) return before;
        int nl = before.lastIndexOf('\n', e - 1);
        String lastLine = before.substring(nl + 1, e).trim();
        if (lastLine.startsWith("```") && !lastLine.substring(3).contains("`")) {
            return nl < 0 ? "" : before.substring(0, nl + 1);
        }
        return before;
    }

    private static int skipLeadingFenceCloser(String raw, int next) {
        int i = next;
        while (i < raw.length() && (raw.charAt(i) == ' ' || raw.charAt(i) == '\t')) i++;
        if (i < raw.length() && raw.charAt(i) == '\r') i++;
        if (i < raw.length() && raw.charAt(i) == '\n') {
            int j = i + 1;
            if (raw.startsWith("```", j)) {
                int k = j + 3;
                while (k < raw.length() && raw.charAt(k) == '`') k++;
                while (k < raw.length() && (raw.charAt(k) == ' ' || raw.charAt(k) == '\t')) k++;
                if (k >= raw.length() || raw.charAt(k) == '\n' || raw.charAt(k) == '\r') return k;
            }
        }
        return next;
    }

    /** If the whole body is a single fenced block, return its content; otherwise the trimmed body. */
    static String unwrapFence(String body) {
        String t = body.replace("\r\n", "\n");
        t = t.replaceAll("^\\s*\n", "").replaceAll("\\s+$", "");
        String[] lines = t.split("\n", -1);
        if (lines.length >= 2) {
            String first = lines[0].trim();
            String last = lines[lines.length - 1].trim();
            if (first.startsWith("```") && last.equals("```")) {
                boolean inner = false;
                for (int i = 1; i < lines.length - 1; i++) if (lines[i].trim().startsWith("```")) inner = true;
                if (!inner) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 1; i < lines.length - 1; i++) {
                        if (i > 1) sb.append('\n');
                        sb.append(lines[i]);
                    }
                    return sb.toString();
                }
            }
        }
        return t;
    }
}
