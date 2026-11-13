package app.relay.chat.core.docs;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Extracts readable text from .docx, .pptx and .xlsx bytes without any third-party library. */
public final class OfficeText {
    private OfficeText() {}

    private static final long MAX_ENTRY = 24L * 1024 * 1024;
    private static final long MAX_TOTAL = 64L * 1024 * 1024;
    private static final int MAX_SHEET_ROWS = 400;
    private static final int MAX_SHEET_COLS = 40;

    public static String extract(byte[] data, String ext) throws IOException {
        Map<String, String> parts = readXmlParts(data);
        switch (ext.toLowerCase(Locale.ROOT)) {
            case "docx":
                return docx(parts);
            case "pptx":
                return pptx(parts);
            case "xlsx":
                return xlsx(parts);
            default:
                throw new IOException("Unsupported Office format: " + ext);
        }
    }

    private static Map<String, String> readXmlParts(byte[] data) throws IOException {
        Map<String, String> out = new HashMap<>();
        long total = 0;
        try (ZipInputStream zin = new ZipInputStream(new ByteArrayInputStream(data), StandardCharsets.UTF_8)) {
            ZipEntry e;
            byte[] buf = new byte[16384];
            while ((e = zin.getNextEntry()) != null) {
                String name = e.getName();
                if (e.isDirectory() || !(name.endsWith(".xml") || name.endsWith(".rels"))) continue;
                // only the parts we need; skips media, embeddings and anything huge
                if (!(name.startsWith("word/") || name.startsWith("ppt/slides/") || name.startsWith("ppt/notesSlides/")
                        || name.startsWith("xl/"))) continue;
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                long size = 0;
                int n;
                while ((n = zin.read(buf)) > 0) {
                    size += n;
                    total += n;
                    if (size > MAX_ENTRY || total > MAX_TOTAL) throw new IOException("Document is too large to read");
                    bos.write(buf, 0, n);
                }
                out.put(name, new String(bos.toByteArray(), StandardCharsets.UTF_8));
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ XML scanning

    private interface Listener {
        void tag(String name, boolean closing, boolean selfClosing, String attrs);

        void text(String text);
    }

    private static void scan(String xml, Listener l) {
        int pos = 0;
        int n = xml.length();
        while (pos < n) {
            int lt = xml.indexOf('<', pos);
            if (lt < 0) {
                l.text(unescape(xml.substring(pos)));
                return;
            }
            if (lt > pos) l.text(unescape(xml.substring(pos, lt)));
            if (xml.startsWith("<!--", lt)) {
                int end = xml.indexOf("-->", lt + 4);
                pos = end < 0 ? n : end + 3;
                continue;
            }
            if (xml.startsWith("<![CDATA[", lt)) {
                int end = xml.indexOf("]]>", lt + 9);
                if (end < 0) end = n;
                l.text(xml.substring(lt + 9, end));
                pos = Math.min(n, end + 3);
                continue;
            }
            int gt = xml.indexOf('>', lt + 1);
            if (gt < 0) return;
            String inner = xml.substring(lt + 1, gt);
            pos = gt + 1;
            if (inner.startsWith("?") || inner.startsWith("!")) continue;
            boolean closing = inner.startsWith("/");
            if (closing) inner = inner.substring(1);
            boolean self = inner.endsWith("/");
            if (self) inner = inner.substring(0, inner.length() - 1);
            int sp = 0;
            while (sp < inner.length() && !Character.isWhitespace(inner.charAt(sp))) sp++;
            String name = inner.substring(0, sp);
            String attrs = sp < inner.length() ? inner.substring(sp) : "";
            l.tag(name, closing, self, attrs);
        }
    }

    static String attr(String attrs, String key) {
        int from = 0;
        while (true) {
            int i = attrs.indexOf(key, from);
            if (i < 0) return null;
            int j = i + key.length();
            boolean startOk = i == 0 || Character.isWhitespace(attrs.charAt(i - 1));
            if (startOk && j < attrs.length() && attrs.charAt(j) == '=') {
                j++;
                if (j >= attrs.length()) return null;
                char q = attrs.charAt(j);
                if (q != '"' && q != '\'') return null;
                int end = attrs.indexOf(q, j + 1);
                if (end < 0) return null;
                return unescape(attrs.substring(j + 1, end));
            }
            from = i + key.length();
        }
    }

    static String unescape(String s) {
        if (s.indexOf('&') < 0) return s;
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != '&') {
                sb.append(c);
                continue;
            }
            int semi = s.indexOf(';', i);
            if (semi < 0 || semi - i > 10) {
                sb.append(c);
                continue;
            }
            String ent = s.substring(i + 1, semi);
            String rep = null;
            switch (ent) {
                case "lt":
                    rep = "<";
                    break;
                case "gt":
                    rep = ">";
                    break;
                case "amp":
                    rep = "&";
                    break;
                case "quot":
                    rep = "\"";
                    break;
                case "apos":
                    rep = "'";
                    break;
                default:
                    if (ent.startsWith("#")) {
                        try {
                            int cp = ent.startsWith("#x") || ent.startsWith("#X")
                                    ? Integer.parseInt(ent.substring(2), 16) : Integer.parseInt(ent.substring(1));
                            rep = new String(Character.toChars(cp));
                        } catch (RuntimeException ex) {
                            rep = null;
                        }
                    }
            }
            if (rep == null) {
                sb.append(c);
            } else {
                sb.append(rep);
                i = semi;
            }
        }
        return sb.toString();
    }

    private static String localName(String qname) {
        int c = qname.indexOf(':');
        return c < 0 ? qname : qname.substring(c + 1);
    }

    // ------------------------------------------------------------------ DOCX

    private static String docx(Map<String, String> parts) throws IOException {
        String xml = parts.get("word/document.xml");
        if (xml == null) throw new IOException("Not a valid .docx file");
        final StringBuilder out = new StringBuilder();
        final boolean[] inText = {false};
        final int[] cellDepth = {0};
        scan(xml, new Listener() {
            @Override
            public void tag(String name, boolean closing, boolean selfClosing, String attrs) {
                String n = localName(name);
                if (n.equals("t")) {
                    inText[0] = !closing && !selfClosing;
                } else if (n.equals("tab") && !closing) {
                    out.append('\t');
                } else if ((n.equals("br") || n.equals("cr")) && !closing) {
                    out.append(cellDepth[0] > 0 ? " " : "\n");
                } else if (n.equals("p") && closing) {
                    out.append(cellDepth[0] > 0 ? " " : "\n");
                } else if (n.equals("tc")) {
                    if (!closing && !selfClosing) {
                        cellDepth[0]++;
                    } else if (closing) {
                        cellDepth[0] = Math.max(0, cellDepth[0] - 1);
                        endCell(out);
                    }
                } else if (n.equals("tr") && closing) {
                    endRow(out);
                }
            }

            @Override
            public void text(String text) {
                if (inText[0]) out.append(text);
            }
        });
        return tidy(out.toString());
    }

    // ------------------------------------------------------------------ PPTX

    private static String pptx(Map<String, String> parts) throws IOException {
        List<String> slideNames = new ArrayList<>();
        for (String k : parts.keySet()) {
            if (k.startsWith("ppt/slides/slide") && k.endsWith(".xml")) slideNames.add(k);
        }
        if (slideNames.isEmpty()) throw new IOException("Not a valid .pptx file");
        Collections.sort(slideNames, new Comparator<String>() {
            @Override
            public int compare(String a, String b) {
                return Integer.compare(number(a), number(b));
            }
        });
        StringBuilder out = new StringBuilder();
        int idx = 1;
        for (String name : slideNames) {
            out.append("--- Slide ").append(idx).append(" ---\n");
            out.append(drawingText(parts.get(name)));
            String notes = parts.get("ppt/notesSlides/notesSlide" + number(name) + ".xml");
            if (notes != null) {
                String nt = drawingText(notes).trim();
                if (!nt.isEmpty()) out.append("Notes: ").append(nt.replace("\n", " ")).append('\n');
            }
            out.append('\n');
            idx++;
        }
        return tidy(out.toString());
    }

    private static int number(String name) {
        int end = name.lastIndexOf('.');
        int st = end;
        while (st > 0 && Character.isDigit(name.charAt(st - 1))) st--;
        try {
            return Integer.parseInt(name.substring(st, end));
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private static String drawingText(String xml) {
        final StringBuilder out = new StringBuilder();
        final boolean[] inT = {false};
        final int[] cellDepth = {0};
        scan(xml, new Listener() {
            @Override
            public void tag(String name, boolean closing, boolean selfClosing, String attrs) {
                String n = localName(name);
                if (n.equals("t")) inT[0] = !closing && !selfClosing;
                else if (n.equals("p") && closing) out.append(cellDepth[0] > 0 ? " " : "\n");
                else if (n.equals("br") && !closing) out.append(cellDepth[0] > 0 ? " " : "\n");
                else if (n.equals("tc")) {
                    if (!closing && !selfClosing) {
                        cellDepth[0]++;
                    } else if (closing) {
                        cellDepth[0] = Math.max(0, cellDepth[0] - 1);
                        endCell(out);
                    }
                } else if (n.equals("tr") && closing) {
                    endRow(out);
                }
            }

            @Override
            public void text(String text) {
                if (inT[0]) out.append(text);
            }
        });
        return out.toString();
    }

    private static void endCell(StringBuilder out) {
        int len = out.length();
        while (len > 0 && (out.charAt(len - 1) == ' ' || out.charAt(len - 1) == '\t')) len--;
        out.setLength(len);
        out.append(" | ");
    }

    private static void endRow(StringBuilder out) {
        int len = out.length();
        if (len >= 3 && out.substring(len - 3).equals(" | ")) out.setLength(len - 3);
        out.append('\n');
    }

    // ------------------------------------------------------------------ XLSX

    private static String xlsx(Map<String, String> parts) throws IOException {
        String wb = parts.get("xl/workbook.xml");
        if (wb == null) throw new IOException("Not a valid .xlsx file");
        final List<String> shared = new ArrayList<>();
        String sst = parts.get("xl/sharedStrings.xml");
        if (sst != null) {
            final StringBuilder cur = new StringBuilder();
            final boolean[] inSi = {false};
            final boolean[] inT = {false};
            scan(sst, new Listener() {
                @Override
                public void tag(String name, boolean closing, boolean selfClosing, String attrs) {
                    String n = localName(name);
                    if (n.equals("si")) {
                        if (!closing) {
                            inSi[0] = true;
                            cur.setLength(0);
                        } else {
                            inSi[0] = false;
                            shared.add(cur.toString());
                        }
                    } else if (n.equals("t") && inSi[0]) {
                        inT[0] = !closing && !selfClosing;
                    }
                }

                @Override
                public void text(String text) {
                    if (inSi[0] && inT[0]) cur.append(text);
                }
            });
        }
        final Map<String, String> relTarget = new HashMap<>();
        String rels = parts.get("xl/_rels/workbook.xml.rels");
        if (rels != null) {
            scan(rels, new Listener() {
                @Override
                public void tag(String name, boolean closing, boolean selfClosing, String attrs) {
                    if (!closing && localName(name).equals("Relationship")) {
                        String id = attr(attrs, "Id");
                        String target = attr(attrs, "Target");
                        if (id != null && target != null) relTarget.put(id, target);
                    }
                }

                @Override
                public void text(String text) {
                }
            });
        }
        final List<String[]> sheets = new ArrayList<>(); // {name, path}
        scan(wb, new Listener() {
            @Override
            public void tag(String name, boolean closing, boolean selfClosing, String attrs) {
                if (!closing && localName(name).equals("sheet")) {
                    String sn = attr(attrs, "name");
                    String rid = attr(attrs, "r:id");
                    String target = rid == null ? null : relTarget.get(rid);
                    if (target != null) {
                        String path = target.startsWith("/") ? target.substring(1)
                                : "xl/" + target.replaceFirst("^\\./", "");
                        sheets.add(new String[]{sn == null ? "Sheet" : sn, path});
                    }
                }
            }

            @Override
            public void text(String text) {
            }
        });
        StringBuilder out = new StringBuilder();
        for (String[] sh : sheets) {
            String xml = parts.get(sh[1]);
            if (xml == null) continue;
            out.append("## ").append(sh[0]).append('\n');
            out.append(sheetText(xml, shared)).append('\n');
        }
        return tidy(out.toString());
    }

    private static String sheetText(String xml, final List<String> shared) {
        final StringBuilder out = new StringBuilder();
        final TreeMap<Integer, String> row = new TreeMap<>();
        final int[] rowsDone = {0};
        final String[] cellType = {null};
        final int[] cellCol = {0};
        final boolean[] inV = {false};
        final boolean[] inIs = {false};
        final boolean[] inT = {false};
        final StringBuilder val = new StringBuilder();
        scan(xml, new Listener() {
            @Override
            public void tag(String name, boolean closing, boolean selfClosing, String attrs) {
                String n = localName(name);
                if (n.equals("row")) {
                    if (!closing) {
                        row.clear();
                    } else {
                        if (!row.isEmpty() && rowsDone[0] < MAX_SHEET_ROWS) {
                            int last = Math.min(row.lastKey(), MAX_SHEET_COLS - 1);
                            for (int c = 0; c <= last; c++) {
                                if (c > 0) out.append(" | ");
                                String v = row.get(c);
                                out.append(v == null ? "" : v);
                            }
                            out.append('\n');
                        }
                        rowsDone[0]++;
                    }
                } else if (n.equals("c") && !closing) {
                    cellType[0] = attr(attrs, "t");
                    String ref = attr(attrs, "r");
                    cellCol[0] = ref == null ? cellCol[0] + 1 : colIndex(ref);
                    val.setLength(0);
                    if (selfClosing) return;
                } else if (n.equals("c") && closing) {
                    String v = val.toString();
                    if ("s".equals(cellType[0])) {
                        try {
                            int i = Integer.parseInt(v.trim());
                            v = i >= 0 && i < shared.size() ? shared.get(i) : "";
                        } catch (NumberFormatException e) {
                            v = "";
                        }
                    }
                    if (!v.isEmpty()) row.put(cellCol[0], v.replace("\n", " ").trim());
                } else if (n.equals("v")) {
                    inV[0] = !closing && !selfClosing;
                } else if (n.equals("is")) {
                    inIs[0] = !closing;
                } else if (n.equals("t") && inIs[0]) {
                    inT[0] = !closing && !selfClosing;
                }
            }

            @Override
            public void text(String text) {
                if (inV[0] || (inIs[0] && inT[0])) val.append(text);
            }
        });
        if (rowsDone[0] > MAX_SHEET_ROWS) out.append("... (").append(rowsDone[0] - MAX_SHEET_ROWS).append(" more rows)\n");
        return out.toString();
    }

    static int colIndex(String ref) {
        int n = 0;
        for (int i = 0; i < ref.length(); i++) {
            char c = ref.charAt(i);
            if (c >= 'A' && c <= 'Z') n = n * 26 + (c - 'A' + 1);
            else if (c >= 'a' && c <= 'z') n = n * 26 + (c - 'a' + 1);
            else break;
        }
        return Math.max(0, n - 1);
    }

    private static String tidy(String s) {
        String t = s.replace("\r", "");
        t = t.replaceAll("[ \\t]+\\n", "\n").replaceAll("\\n{3,}", "\n\n");
        t = t.replaceAll(" \\| \\n", "\n");
        return t.trim();
    }
}
