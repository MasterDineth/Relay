package app.relay.chat.core.docs;

/** Tiny XML helpers shared by the OOXML writers. */
final class Xml {
    private Xml() {}

    static final String DECL = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n";

    /** Escapes text for element content / attribute values and drops characters that are illegal in XML 1.0. */
    static String esc(String s) {
        if (s == null || s.isEmpty()) return "";
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&':
                    sb.append("&amp;");
                    break;
                case '<':
                    sb.append("&lt;");
                    break;
                case '>':
                    sb.append("&gt;");
                    break;
                case '"':
                    sb.append("&quot;");
                    break;
                default:
                    if (c == 0x9 || c == 0xA || c == 0xD || (c >= 0x20 && c <= 0xD7FF)
                            || (c >= 0xE000 && c <= 0xFFFD)) {
                        sb.append(c);
                    } else if (Character.isHighSurrogate(c) && i + 1 < s.length()
                            && Character.isLowSurrogate(s.charAt(i + 1))) {
                        sb.append(c).append(s.charAt(i + 1));
                        i++;
                    }
                    // everything else (control chars, lone surrogates, 0xFFFE/0xFFFF) is dropped
            }
        }
        return sb.toString();
    }

    /** Hex colour without '#', upper-case, 6 digits; falls back to the supplied default. */
    static String hex(String c, String dflt) {
        if (c == null) return dflt;
        String t = c.trim();
        if (t.startsWith("#")) t = t.substring(1);
        if (t.matches("[0-9a-fA-F]{6}")) return t.toUpperCase();
        return dflt;
    }

    static boolean safeUrl(String url) {
        if (url == null) return false;
        String u = url.trim().toLowerCase();
        return u.startsWith("http://") || u.startsWith("https://") || u.startsWith("mailto:");
    }
}
