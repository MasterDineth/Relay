package app.relay.chat.core.chat;

/** Local chat titles: no extra request, no quota spent. */
public final class TitleMaker {
    private TitleMaker() {}

    public static String title(String firstUserText, String fallback) {
        String t = firstUserText == null ? "" : firstUserText;
        t = t.replaceAll("(?s)<attachment .*?</attachment>", " ");
        t = t.replaceAll("(?s)```.*?```", " ");
        t = t.replaceAll("[`*_#>\\[\\]()~|]", " ");
        t = t.replaceAll("https?://\\S+", " ");
        // first non-empty line, then its first sentence
        String firstLine = "";
        for (String line : t.split("\\n")) {
            if (!line.trim().isEmpty()) {
                firstLine = line;
                break;
            }
        }
        t = firstLine.replaceAll("\\s+", " ").trim();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("[.?!](\\s|$)").matcher(t);
        if (m.find() && m.start() >= 3) t = t.substring(0, m.start());
        if (t.isEmpty()) return fallback;
        String[] words = t.split(" ");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < words.length && i < 7; i++) {
            if (sb.length() + words[i].length() > 42) break;
            if (sb.length() > 0) sb.append(' ');
            sb.append(words[i]);
        }
        String out = sb.length() == 0 ? t.substring(0, Math.min(40, t.length())) : sb.toString();
        out = out.replaceAll("[\\p{Punct}\\s]+$", "");
        if (out.isEmpty()) return fallback;
        return Character.toUpperCase(out.charAt(0)) + out.substring(1);
    }
}
