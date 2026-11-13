package app.relay.chat.core.md;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Small, dependency-free Markdown parser (CommonMark / GFM subset).
 * Every document writer (DOCX, PPTX, XLSX, PDF) shares this single AST, so output is consistent.
 * Pure Java: no Android imports, fully unit-testable on the JVM.
 */
public final class Md {
    private Md() {}

    // ------------------------------------------------------------------ AST

    /** A run of inline text with flat style flags. A hard line break is a run whose text is "\n". */
    public static final class Run {
        public static final String BREAK_TEXT = "\n";
        public final String text;
        public final boolean bold, italic, code, strike;
        public final String link; // nullable

        public Run(String text, boolean bold, boolean italic, boolean code, boolean strike, String link) {
            this.text = text;
            this.bold = bold;
            this.italic = italic;
            this.code = code;
            this.strike = strike;
            this.link = link;
        }

        public boolean isBreak() {
            return BREAK_TEXT.equals(text);
        }

        boolean sameStyle(Run o) {
            return bold == o.bold && italic == o.italic && code == o.code && strike == o.strike
                    && (link == null ? o.link == null : link.equals(o.link));
        }
    }

    public abstract static class Block {
    }

    public static final class Heading extends Block {
        public final int level;
        public final List<Run> runs;

        Heading(int level, List<Run> runs) {
            this.level = level;
            this.runs = runs;
        }
    }

    public static final class Para extends Block {
        public final List<Run> runs;

        Para(List<Run> runs) {
            this.runs = runs;
        }
    }

    public static final class Code extends Block {
        public final String lang;
        public final String text;

        Code(String lang, String text) {
            this.lang = lang;
            this.text = text;
        }
    }

    public static final class Quote extends Block {
        public final List<Block> blocks;

        Quote(List<Block> blocks) {
            this.blocks = blocks;
        }
    }

    public static final class Rule extends Block {
    }

    public static final class Item {
        public final List<Block> blocks;
        public final Boolean checked; // null when not a task item

        Item(List<Block> blocks, Boolean checked) {
            this.blocks = blocks;
            this.checked = checked;
        }
    }

    public static final class ListBlock extends Block {
        public final boolean ordered;
        public final int start;
        public final List<Item> items;

        ListBlock(boolean ordered, int start, List<Item> items) {
            this.ordered = ordered;
            this.start = start;
            this.items = items;
        }
    }

    public static final class Table extends Block {
        public final List<List<Run>> header;
        public final List<List<List<Run>>> rows;
        /** 0 = none, 1 = left, 2 = center, 3 = right */
        public final int[] align;

        Table(List<List<Run>> header, List<List<List<Run>>> rows, int[] align) {
            this.header = header;
            this.rows = rows;
            this.align = align;
        }

        public int columns() {
            return header.size();
        }
    }

    // ------------------------------------------------------------------ public API

    public static List<Block> parse(String markdown) {
        if (markdown == null) return new ArrayList<>();
        String norm = markdown.replace("\r\n", "\n").replace('\r', '\n');
        List<String> lines = new ArrayList<>(Arrays.asList(norm.split("\n", -1)));
        for (int i = 0; i < lines.size(); i++) {
            String l = lines.get(i);
            if (l.indexOf('\t') >= 0) lines.set(i, l.replace("\t", "    "));
        }
        return parseBlocks(lines);
    }

    public static List<Run> parseInline(String s) {
        List<Atom> atoms = scan(s == null ? "" : s);
        resolve(atoms);
        return toRuns(atoms);
    }

    public static String plain(List<Run> runs) {
        StringBuilder sb = new StringBuilder();
        for (Run r : runs) sb.append(r.text);
        return sb.toString();
    }

    /** Plain text of any block (used for summaries and tests). */
    public static String plain(Block b) {
        StringBuilder sb = new StringBuilder();
        appendPlain(b, sb);
        return sb.toString().trim();
    }

    private static void appendPlain(Block b, StringBuilder sb) {
        if (b instanceof Heading) sb.append(plain(((Heading) b).runs)).append('\n');
        else if (b instanceof Para) sb.append(plain(((Para) b).runs)).append('\n');
        else if (b instanceof Code) sb.append(((Code) b).text).append('\n');
        else if (b instanceof Quote) {
            for (Block c : ((Quote) b).blocks) appendPlain(c, sb);
        } else if (b instanceof ListBlock) {
            for (Item it : ((ListBlock) b).items) for (Block c : it.blocks) appendPlain(c, sb);
        } else if (b instanceof Table) {
            Table t = (Table) b;
            for (List<Run> c : t.header) sb.append(plain(c)).append('\t');
            sb.append('\n');
            for (List<List<Run>> r : t.rows) {
                for (List<Run> c : r) sb.append(plain(c)).append('\t');
                sb.append('\n');
            }
        }
    }

    // ------------------------------------------------------------------ block parsing

    private static final Pattern HEADING = Pattern.compile("^ {0,3}(#{1,6})[ \\t]+(.*)$");
    private static final Pattern RULE = Pattern.compile("^ {0,3}([-*_])(?:[ \\t]*\\1){2,}[ \\t]*$");
    private static final Pattern FENCE = Pattern.compile("^( {0,3})(`{3,}|~{3,})(.*)$");
    private static final Pattern QUOTE = Pattern.compile("^ {0,3}>[ ]?(.*)$");
    private static final Pattern LIST = Pattern.compile("^( *)([-*+]|\\d{1,9}[.)])(?:( +)(.*))?$");
    private static final Pattern DELIM_ROW =
            Pattern.compile("^ {0,3}\\|?[ \\t]*:?-+:?[ \\t]*(\\|[ \\t]*:?-+:?[ \\t]*)*\\|?[ \\t]*$");
    private static final Pattern TASK = Pattern.compile("^\\[([ xX])\\](?:[ \\t]+(.*))?$");

    private static List<Block> parseBlocks(List<String> lines) {
        List<Block> out = new ArrayList<>();
        int n = lines.size();
        int i = 0;
        while (i < n) {
            String line = lines.get(i);
            if (isBlank(line)) {
                i++;
                continue;
            }
            Matcher fm = FENCE.matcher(line);
            if (fm.matches() && fenceOk(fm)) {
                i = parseFence(lines, i, fm, out);
                continue;
            }
            Matcher hm = HEADING.matcher(line);
            if (hm.matches()) {
                out.add(new Heading(hm.group(1).length(), parseInline(cleanHeading(hm.group(2)))));
                i++;
                continue;
            }
            if (RULE.matcher(line).matches()) {
                out.add(new Rule());
                i++;
                continue;
            }
            if (QUOTE.matcher(line).matches()) {
                i = parseQuote(lines, i, out);
                continue;
            }
            if (LIST.matcher(line).matches()) {
                i = parseList(lines, i, out);
                continue;
            }
            if (isTableAt(lines, i)) {
                i = parseTable(lines, i, out);
                continue;
            }
            i = parseParagraph(lines, i, out);
        }
        return out;
    }

    private static String cleanHeading(String s) {
        String t = s.replaceAll("[ \\t]+#+[ \\t]*$", "");
        if (t.matches("^#+$")) return "";
        return t.trim();
    }

    private static boolean fenceOk(Matcher fm) {
        String fence = fm.group(2);
        String info = fm.group(3);
        return fence.charAt(0) != '`' || info.indexOf('`') < 0;
    }

    private static boolean isBlank(String s) {
        for (int i = 0; i < s.length(); i++) if (!Character.isWhitespace(s.charAt(i))) return false;
        return true;
    }

    private static int indentOf(String s) {
        int k = 0;
        while (k < s.length() && s.charAt(k) == ' ') k++;
        return k;
    }

    private static String stripIndent(String s, int n) {
        int k = 0;
        while (k < n && k < s.length() && s.charAt(k) == ' ') k++;
        return s.substring(k);
    }

    private static boolean startsBlock(List<String> lines, int idx) {
        String l = lines.get(idx);
        Matcher fm = FENCE.matcher(l);
        if (fm.matches() && fenceOk(fm)) return true;
        if (HEADING.matcher(l).matches()) return true;
        if (RULE.matcher(l).matches()) return true;
        if (QUOTE.matcher(l).matches()) return true;
        Matcher m = LIST.matcher(l);
        if (m.matches() && m.group(4) != null && !m.group(4).isEmpty() && m.group(1).length() <= 3) {
            String marker = m.group(2);
            if (!Character.isDigit(marker.charAt(0))) return true;
            return parseIntSafe(marker.substring(0, marker.length() - 1), 0) == 1;
        }
        return isTableAt(lines, idx);
    }

    private static int parseIntSafe(String s, int dflt) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return dflt;
        }
    }

    private static int parseFence(List<String> lines, int i, Matcher fm, List<Block> out) {
        int indent = fm.group(1).length();
        String fence = fm.group(2);
        char ch = fence.charAt(0);
        int len = fence.length();
        String info = fm.group(3).trim();
        String lang = info.isEmpty() ? "" : info.split("\\s+")[0];
        StringBuilder sb = new StringBuilder();
        int j = i + 1;
        boolean first = true;
        while (j < lines.size()) {
            String l = lines.get(j);
            if (isClosingFence(l, ch, len)) {
                j++;
                break;
            }
            if (!first) sb.append('\n');
            first = false;
            sb.append(stripIndent(l, indent));
            j++;
        }
        out.add(new Code(lang, sb.toString()));
        return j;
    }

    private static boolean isClosingFence(String l, char ch, int len) {
        int k = indentOf(l);
        if (k > 3) return false;
        int c = 0;
        while (k < l.length() && l.charAt(k) == ch) {
            k++;
            c++;
        }
        if (c < len) return false;
        while (k < l.length()) {
            if (!Character.isWhitespace(l.charAt(k))) return false;
            k++;
        }
        return true;
    }

    private static int parseQuote(List<String> lines, int i, List<Block> out) {
        List<String> inner = new ArrayList<>();
        int j = i;
        while (j < lines.size()) {
            Matcher qm = QUOTE.matcher(lines.get(j));
            if (qm.matches()) {
                inner.add(qm.group(1));
                j++;
                continue;
            }
            String l = lines.get(j);
            if (!isBlank(l) && !startsBlock(lines, j) && !inner.isEmpty() && !isBlank(inner.get(inner.size() - 1))) {
                inner.add(l);
                j++;
                continue;
            }
            break;
        }
        out.add(new Quote(parseBlocks(inner)));
        return j;
    }

    private static int parseList(List<String> lines, int i, List<Block> out) {
        int n = lines.size();
        Matcher first = LIST.matcher(lines.get(i));
        first.matches();
        int baseIndent = first.group(1).length();
        String marker0 = first.group(2);
        boolean ordered = Character.isDigit(marker0.charAt(0));
        int start = ordered ? parseIntSafe(marker0.substring(0, marker0.length() - 1), 1) : 1;
        List<Item> items = new ArrayList<>();
        int j = i;
        while (j < n) {
            Matcher m = LIST.matcher(lines.get(j));
            if (!m.matches()) break;
            String marker = m.group(2);
            boolean ord = Character.isDigit(marker.charAt(0));
            if (ord != ordered) break;
            int indent = m.group(1).length();
            if (!items.isEmpty() && indent > baseIndent + 3) break;
            String spaces = m.group(3) == null ? "" : m.group(3);
            String rest = m.group(4) == null ? "" : m.group(4);
            int gap = (!rest.isEmpty() && spaces.length() >= 1 && spaces.length() <= 4) ? spaces.length() : 1;
            int contentIndent = indent + marker.length() + gap;
            List<String> itemLines = new ArrayList<>();
            itemLines.add(rest);
            j++;
            while (j < n) {
                String l = lines.get(j);
                if (isBlank(l)) {
                    int k = j + 1;
                    while (k < n && isBlank(lines.get(k))) k++;
                    if (k < n && indentOf(lines.get(k)) >= contentIndent) {
                        for (int b = j; b < k; b++) itemLines.add("");
                        j = k;
                        continue;
                    }
                    break;
                }
                int ind = indentOf(l);
                if (ind >= contentIndent) {
                    itemLines.add(stripIndent(l, contentIndent));
                    j++;
                    continue;
                }
                if (LIST.matcher(l).matches() || startsBlock(lines, j)) break;
                String last = itemLines.get(itemLines.size() - 1);
                if (!isBlank(last)) {
                    itemLines.add(l.trim());
                    j++;
                    continue;
                }
                break;
            }
            Boolean checked = null;
            Matcher tm = TASK.matcher(itemLines.get(0));
            if (tm.matches()) {
                checked = !tm.group(1).equals(" ");
                itemLines.set(0, tm.group(2) == null ? "" : tm.group(2));
            }
            items.add(new Item(parseBlocks(itemLines), checked));
            int k = j;
            while (k < n && isBlank(lines.get(k))) k++;
            if (k > j && k < n) {
                Matcher nm = LIST.matcher(lines.get(k));
                if (nm.matches() && Character.isDigit(nm.group(2).charAt(0)) == ordered
                        && nm.group(1).length() <= baseIndent + 3) {
                    j = k;
                }
            }
        }
        out.add(new ListBlock(ordered, start, items));
        return j;
    }

    private static boolean isTableAt(List<String> lines, int i) {
        if (i + 1 >= lines.size()) return false;
        String head = lines.get(i);
        if (head.indexOf('|') < 0) return false;
        String delim = lines.get(i + 1);
        if (!DELIM_ROW.matcher(delim).matches()) return false;
        return splitRow(head).size() == splitRow(delim).size();
    }

    static List<String> splitRow(String line) {
        String s = line.trim();
        if (s.startsWith("|")) s = s.substring(1);
        if (s.endsWith("|") && !s.endsWith("\\|")) s = s.substring(0, s.length() - 1);
        List<String> cells = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (int k = 0; k < s.length(); k++) {
            char c = s.charAt(k);
            if (c == '\\' && k + 1 < s.length() && s.charAt(k + 1) == '|') {
                cur.append('|');
                k++;
                continue;
            }
            if (c == '|') {
                cells.add(cur.toString().trim());
                cur.setLength(0);
                continue;
            }
            cur.append(c);
        }
        cells.add(cur.toString().trim());
        return cells;
    }

    private static int parseTable(List<String> lines, int i, List<Block> out) {
        List<String> hc = splitRow(lines.get(i));
        List<String> dc = splitRow(lines.get(i + 1));
        List<List<String>> rawRows = new ArrayList<>();
        int j = i + 2;
        while (j < lines.size()) {
            String l = lines.get(j);
            if (isBlank(l) || l.indexOf('|') < 0) break;
            rawRows.add(splitRow(l));
            j++;
        }
        int cols = hc.size();
        for (List<String> r : rawRows) cols = Math.max(cols, r.size());
        int[] align = new int[cols];
        for (int c = 0; c < dc.size() && c < cols; c++) {
            String d = dc.get(c);
            boolean l = d.startsWith(":");
            boolean r = d.endsWith(":");
            align[c] = (l && r) ? 2 : r ? 3 : l ? 1 : 0;
        }
        List<List<Run>> header = new ArrayList<>();
        for (int c = 0; c < cols; c++) header.add(parseInline(c < hc.size() ? hc.get(c) : ""));
        List<List<List<Run>>> rows = new ArrayList<>();
        for (List<String> r : rawRows) {
            List<List<Run>> row = new ArrayList<>();
            for (int c = 0; c < cols; c++) row.add(parseInline(c < r.size() ? r.get(c) : ""));
            rows.add(row);
        }
        out.add(new Table(header, rows, align));
        return j;
    }

    private static int parseParagraph(List<String> lines, int i, List<Block> out) {
        StringBuilder sb = new StringBuilder();
        int j = i;
        while (j < lines.size()) {
            String l = lines.get(j);
            if (isBlank(l)) break;
            if (j > i && startsBlock(lines, j)) break;
            if (sb.length() > 0) sb.append('\n');
            sb.append(stripIndent(l, l.length()));
            j++;
        }
        List<Run> runs = parseInline(sb.toString());
        if (!runs.isEmpty()) out.add(new Para(runs));
        return j;
    }

    // ------------------------------------------------------------------ inline parsing

    private static final int T_TEXT = 0, T_DELIM = 1, T_CODE = 2, T_LINK = 3, T_BREAK = 4;
    private static final int S_BOLD = 1, S_ITALIC = 2, S_STRIKE = 4;

    private static final class Atom {
        int type;
        String text = "";
        char ch;
        int count, orig;
        boolean canOpen, canClose;
        int style;
        String url;
        List<Run> inner;
    }

    private static boolean isWs(char c) {
        return Character.isWhitespace(c) || c == '\u00A0';
    }

    private static boolean isPunct(char c) {
        switch (Character.getType(c)) {
            case Character.CONNECTOR_PUNCTUATION:
            case Character.DASH_PUNCTUATION:
            case Character.START_PUNCTUATION:
            case Character.END_PUNCTUATION:
            case Character.INITIAL_QUOTE_PUNCTUATION:
            case Character.FINAL_QUOTE_PUNCTUATION:
            case Character.OTHER_PUNCTUATION:
            case Character.MATH_SYMBOL:
            case Character.CURRENCY_SYMBOL:
            case Character.MODIFIER_SYMBOL:
            case Character.OTHER_SYMBOL:
                return true;
            default:
                return false;
        }
    }

    private static boolean isAsciiPunct(char c) {
        return c < 128 && !Character.isLetterOrDigit(c) && c > 32 && c != 127;
    }

    private static final String[] HTML_DROP = {"p", "div", "span", "b", "strong", "i", "em", "u", "sup", "sub",
            "small", "center", "br", "hr"};

    private static List<Atom> scan(String s) {
        List<Atom> atoms = new ArrayList<>();
        StringBuilder text = new StringBuilder();
        int n = s.length();
        int i = 0;
        while (i < n) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < n) {
                char d = s.charAt(i + 1);
                if (d == '\n') {
                    flush(atoms, text);
                    atoms.add(breakAtom());
                    i += 2;
                    continue;
                }
                if (isAsciiPunct(d)) {
                    text.append(d);
                    i += 2;
                    continue;
                }
                text.append(c);
                i++;
                continue;
            }
            if (c == '`') {
                int k = 0;
                while (i + k < n && s.charAt(i + k) == '`') k++;
                int close = findBacktickClose(s, i + k, k);
                if (close >= 0) {
                    flush(atoms, text);
                    String content = s.substring(i + k, close).replace('\n', ' ');
                    if (content.length() >= 2 && content.startsWith(" ") && content.endsWith(" ")
                            && !content.trim().isEmpty()) {
                        content = content.substring(1, content.length() - 1);
                    }
                    Atom a = new Atom();
                    a.type = T_CODE;
                    a.text = content;
                    atoms.add(a);
                    i = close + k;
                } else {
                    for (int q = 0; q < k; q++) text.append('`');
                    i += k;
                }
                continue;
            }
            if (c == '*' || c == '_' || c == '~') {
                int k = 0;
                while (i + k < n && s.charAt(i + k) == c) k++;
                char prev = i == 0 ? ' ' : s.charAt(i - 1);
                char next = i + k >= n ? ' ' : s.charAt(i + k);
                boolean prevWs = isWs(prev), nextWs = isWs(next);
                boolean prevP = isPunct(prev), nextP = isPunct(next);
                boolean left = !nextWs && (!nextP || prevWs || prevP);
                boolean right = !prevWs && (!prevP || nextWs || nextP);
                Atom a = new Atom();
                a.type = T_DELIM;
                a.ch = c;
                a.count = k;
                a.orig = k;
                if (c == '_') {
                    a.canOpen = left && (!right || prevP);
                    a.canClose = right && (!left || nextP);
                } else if (c == '~') {
                    a.canOpen = left && k == 2;
                    a.canClose = right && k == 2;
                } else {
                    a.canOpen = left;
                    a.canClose = right;
                }
                flush(atoms, text);
                atoms.add(a);
                i += k;
                continue;
            }
            if (c == '!' && i + 1 < n && s.charAt(i + 1) == '[') {
                int close = findBracketClose(s, i + 1);
                if (close > 0) {
                    int end = closeParen(s, close);
                    if (end > 0) {
                        flush(atoms, text);
                        Atom a = new Atom();
                        a.type = T_TEXT;
                        a.text = decode(s.substring(i + 2, close));
                        a.style = S_ITALIC;
                        atoms.add(a);
                        i = end;
                        continue;
                    }
                }
                text.append(c);
                i++;
                continue;
            }
            if (c == '[') {
                int close = findBracketClose(s, i);
                if (close > 0 && close + 1 < n && s.charAt(close + 1) == '(') {
                    int end = closeParen(s, close);
                    if (end > 0) {
                        String url = parseDest(s, close + 2);
                        flush(atoms, text);
                        Atom a = new Atom();
                        a.type = T_LINK;
                        a.url = url;
                        a.inner = parseInline(s.substring(i + 1, close));
                        atoms.add(a);
                        i = end;
                        continue;
                    }
                }
                text.append(c);
                i++;
                continue;
            }
            if (c == '<') {
                int gt = s.indexOf('>', i + 1);
                if (gt > i + 1 && gt - i < 2000) {
                    String inner = s.substring(i + 1, gt);
                    if (inner.matches("(?i)(https?://|mailto:)[^\\s<>]+")) {
                        flush(atoms, text);
                        Atom a = new Atom();
                        a.type = T_LINK;
                        a.url = inner;
                        a.inner = new ArrayList<>();
                        a.inner.add(new Run(inner, false, false, false, false, null));
                        atoms.add(a);
                        i = gt + 1;
                        continue;
                    }
                    String tag = inner.trim().toLowerCase();
                    if (tag.startsWith("/")) tag = tag.substring(1);
                    if (tag.endsWith("/")) tag = tag.substring(0, tag.length() - 1).trim();
                    int sp = tag.indexOf(' ');
                    String name = sp > 0 ? tag.substring(0, sp) : tag;
                    boolean known = false;
                    for (String h : HTML_DROP) if (h.equals(name)) known = true;
                    if (known) {
                        if (name.equals("br") && !inner.startsWith("/")) {
                            flush(atoms, text);
                            atoms.add(breakAtom());
                        }
                        i = gt + 1;
                        continue;
                    }
                }
                text.append(c);
                i++;
                continue;
            }
            if (c == '\n') {
                int len = text.length();
                int sp = 0;
                while (len - 1 - sp >= 0 && text.charAt(len - 1 - sp) == ' ') sp++;
                if (sp >= 2) {
                    text.setLength(len - sp);
                    flush(atoms, text);
                    atoms.add(breakAtom());
                } else {
                    text.setLength(len - sp);
                    text.append(' ');
                }
                i++;
                while (i < n && s.charAt(i) == ' ') i++;
                continue;
            }
            text.append(c);
            i++;
        }
        flush(atoms, text);
        return atoms;
    }

    private static Atom breakAtom() {
        Atom a = new Atom();
        a.type = T_BREAK;
        return a;
    }

    private static void flush(List<Atom> atoms, StringBuilder text) {
        if (text.length() == 0) return;
        Atom a = new Atom();
        a.type = T_TEXT;
        a.text = decode(text.toString());
        atoms.add(a);
        text.setLength(0);
    }

    private static String decode(String s) {
        if (s.indexOf('&') < 0) return s;
        return s.replace("&nbsp;", "\u00A0").replace("&lt;", "<").replace("&gt;", ">")
                .replace("&quot;", "\"").replace("&#39;", "'").replace("&apos;", "'").replace("&amp;", "&");
    }

    private static int findBacktickClose(String s, int from, int k) {
        int n = s.length();
        int i = from;
        while (i < n) {
            if (s.charAt(i) == '`') {
                int run = 0;
                while (i + run < n && s.charAt(i + run) == '`') run++;
                if (run == k) return i;
                i += run;
            } else {
                i++;
            }
        }
        return -1;
    }

    /** Index of the ']' that closes the '[' at position open, or -1. */
    private static int findBracketClose(String s, int open) {
        int depth = 0;
        int n = s.length();
        for (int i = open; i < n; i++) {
            char c = s.charAt(i);
            if (c == '\\') {
                i++;
                continue;
            }
            if (c == '`') {
                int k = 0;
                while (i + k < n && s.charAt(i + k) == '`') k++;
                int close = findBacktickClose(s, i + k, k);
                if (close >= 0) {
                    i = close + k - 1;
                } else {
                    i += k - 1;
                }
                continue;
            }
            if (c == '[') depth++;
            else if (c == ']') {
                depth--;
                if (depth == 0) return i;
            }
        }
        return -1;
    }

    /** Given the index of ']' followed by '(', returns the index just after the closing ')' or -1. */
    private static int closeParen(String s, int closeBracket) {
        int n = s.length();
        int p = closeBracket + 2;
        while (p < n && s.charAt(p) == ' ') p++;
        if (p < n && s.charAt(p) == '<') {
            int e = s.indexOf('>', p);
            if (e < 0) return -1;
            p = e + 1;
        } else {
            int depth = 0;
            while (p < n) {
                char ch = s.charAt(p);
                if (ch == '\\' && p + 1 < n) {
                    p += 2;
                    continue;
                }
                if (ch == '(') depth++;
                else if (ch == ')') {
                    if (depth == 0) break;
                    depth--;
                } else if (Character.isWhitespace(ch) && depth == 0) break;
                p++;
            }
        }
        while (p < n && s.charAt(p) == ' ') p++;
        if (p < n && (s.charAt(p) == '"' || s.charAt(p) == '\'')) {
            char q = s.charAt(p);
            int e = s.indexOf(q, p + 1);
            if (e < 0) return -1;
            p = e + 1;
            while (p < n && s.charAt(p) == ' ') p++;
        }
        if (p < n && s.charAt(p) == ')') return p + 1;
        return -1;
    }

    private static String parseDest(String s, int from) {
        int n = s.length();
        int p = from;
        while (p < n && s.charAt(p) == ' ') p++;
        if (p < n && s.charAt(p) == '<') {
            int e = s.indexOf('>', p);
            return e < 0 ? "" : s.substring(p + 1, e);
        }
        int depth = 0;
        int st = p;
        while (p < n) {
            char ch = s.charAt(p);
            if (ch == '\\' && p + 1 < n) {
                p += 2;
                continue;
            }
            if (ch == '(') depth++;
            else if (ch == ')') {
                if (depth == 0) break;
                depth--;
            } else if (Character.isWhitespace(ch) && depth == 0) break;
            p++;
        }
        return s.substring(st, p).replace("\\", "");
    }

    private static void resolve(List<Atom> atoms) {
        for (int ci = 0; ci < atoms.size(); ci++) {
            Atom c = atoms.get(ci);
            if (c.type != T_DELIM || !c.canClose || c.count <= 0) continue;
            int oi = ci - 1;
            Atom o = null;
            while (oi >= 0) {
                Atom cand = atoms.get(oi);
                if (cand.type == T_DELIM && cand.ch == c.ch && cand.canOpen && cand.count > 0) {
                    boolean oddMatch = (cand.canClose || c.canOpen)
                            && ((cand.orig + c.orig) % 3 == 0)
                            && !(cand.orig % 3 == 0 && c.orig % 3 == 0);
                    if (!oddMatch) {
                        o = cand;
                        break;
                    }
                }
                oi--;
            }
            if (o == null) continue;
            int use;
            if (c.ch == '~') {
                if (o.count < 2 || c.count < 2) continue;
                use = 2;
            } else {
                use = (o.count >= 2 && c.count >= 2) ? 2 : 1;
            }
            int bit = c.ch == '~' ? S_STRIKE : (use == 2 ? S_BOLD : S_ITALIC);
            for (int k = oi + 1; k < ci; k++) {
                Atom mid = atoms.get(k);
                mid.style |= bit;
                if (mid.type == T_DELIM) {
                    mid.canOpen = false;
                    mid.canClose = false;
                }
            }
            o.count -= use;
            c.count -= use;
            if (c.count > 0) ci--; // re-process the same closer
        }
    }

    private static List<Run> toRuns(List<Atom> atoms) {
        List<Run> raw = new ArrayList<>();
        for (Atom a : atoms) {
            boolean b = (a.style & S_BOLD) != 0, it = (a.style & S_ITALIC) != 0, st = (a.style & S_STRIKE) != 0;
            switch (a.type) {
                case T_TEXT:
                    if (!a.text.isEmpty()) raw.add(new Run(a.text, b, it, false, st, null));
                    break;
                case T_CODE:
                    raw.add(new Run(a.text, b, it, true, st, null));
                    break;
                case T_LINK:
                    for (Run r : a.inner) {
                        raw.add(new Run(r.text, r.bold || b, r.italic || it, r.code, r.strike || st, a.url));
                    }
                    break;
                case T_BREAK:
                    raw.add(new Run(Run.BREAK_TEXT, false, false, false, false, null));
                    break;
                case T_DELIM:
                    if (a.count > 0) {
                        StringBuilder sb = new StringBuilder();
                        for (int k = 0; k < a.count; k++) sb.append(a.ch);
                        raw.add(new Run(sb.toString(), b, it, false, st, null));
                    }
                    break;
                default:
                    break;
            }
        }
        List<Run> merged = new ArrayList<>();
        for (Run r : raw) {
            if (!merged.isEmpty() && !r.isBreak()) {
                Run last = merged.get(merged.size() - 1);
                if (!last.isBreak() && last.sameStyle(r)) {
                    merged.set(merged.size() - 1, new Run(last.text + r.text, last.bold, last.italic, last.code,
                            last.strike, last.link));
                    continue;
                }
            }
            merged.add(r);
        }
        // trim the outer edges
        if (!merged.isEmpty()) {
            Run f = merged.get(0);
            if (!f.code && !f.isBreak()) {
                String t = f.text.replaceAll("^\\s+", "");
                merged.set(0, new Run(t, f.bold, f.italic, f.code, f.strike, f.link));
            }
            int li = merged.size() - 1;
            Run l = merged.get(li);
            if (!l.code && !l.isBreak()) {
                String t = l.text.replaceAll("\\s+$", "");
                merged.set(li, new Run(t, l.bold, l.italic, l.code, l.strike, l.link));
            }
            List<Run> clean = new ArrayList<>();
            for (Run r : merged) if (!r.text.isEmpty()) clean.add(r);
            return clean;
        }
        return merged;
    }
}
