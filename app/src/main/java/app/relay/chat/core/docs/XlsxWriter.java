package app.relay.chat.core.docs;

import app.relay.chat.core.md.Md;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Converts Markdown tables (one "## Sheet name" heading per sheet) or CSV-like text into a real .xlsx.
 * Cells are typed (numbers, percentages, currency, ISO dates, formulas); header rows are styled and frozen.
 */
public final class XlsxWriter {
    private XlsxWriter() {}

    public static byte[] build(String markdown, DocStyle style) {
        return new Builder(style == null ? new DocStyle() : style).build(markdown);
    }

    public static int countSheets(String markdown) {
        return new Builder(new DocStyle()).plan(markdown).size();
    }

    // style indices into cellXfs
    private static final int S_DEFAULT = 0, S_HEADER = 1, S_INT = 2, S_DEC = 3, S_PCT0 = 4, S_PCT2 = 5, S_CUR = 6,
            S_DATE = 7, S_TITLE = 8;

    private static final int C_TEXT = 0, C_NUM = 1, C_FORMULA = 2;

    private static final class Cell {
        int type;
        String text = "";
        double num;
        int style;
    }

    private static final class Sheet {
        String name;
        final List<List<Cell>> rows = new ArrayList<>();
        boolean headerFirstRow;
        int maxCols;
    }

    private static final Pattern NUM = Pattern.compile("^[-+]?(\\d{1,3}(,\\d{3})+|\\d+)(\\.\\d+)?$");
    private static final Pattern ISO_DATE = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");
    private static final int MAX_ROWS = 20000;

    private static final class Builder {
        final DocStyle st;
        String workbookTitle = "";

        Builder(DocStyle st) {
            this.st = st;
        }

        // ---------------------------------------------------------------- planning

        List<Sheet> plan(String markdown) {
            List<Sheet> sheets = new ArrayList<>();
            List<Md.Block> blocks = Md.parse(markdown == null ? "" : markdown);
            if (blocks.isEmpty()) return sheets;

            int otherHeadings = 0;
            for (int i = 1; i < blocks.size(); i++) {
                Md.Block b = blocks.get(i);
                if (b instanceof Md.Heading && ((Md.Heading) b).level <= 3) otherHeadings++;
            }
            int startAt = 0;
            if (blocks.get(0) instanceof Md.Heading && ((Md.Heading) blocks.get(0)).level == 1 && otherHeadings > 0) {
                workbookTitle = Md.plain(((Md.Heading) blocks.get(0)).runs);
                startAt = 1;
            }

            String pendingName = null;
            Sheet cur = null;
            for (int i = startAt; i < blocks.size(); i++) {
                Md.Block b = blocks.get(i);
                if (b instanceof Md.Heading && ((Md.Heading) b).level <= 3) {
                    pendingName = Md.plain(((Md.Heading) b).runs);
                    cur = null;
                    continue;
                }
                if (cur == null) {
                    cur = new Sheet();
                    cur.name = uniqueName(pendingName == null ? "Sheet" + (sheets.size() + 1) : pendingName, sheets);
                    sheets.add(cur);
                    pendingName = null;
                }
                addBlock(cur, b);
            }
            if (sheets.isEmpty() && pendingName != null) {
                Sheet s = new Sheet();
                s.name = uniqueName(pendingName, sheets);
                sheets.add(s);
            }
            for (Sheet s : sheets) {
                for (List<Cell> r : s.rows) s.maxCols = Math.max(s.maxCols, r.size());
            }
            return sheets;
        }

        void addBlock(Sheet s, Md.Block b) {
            if (s.rows.size() > MAX_ROWS) return;
            if (b instanceof Md.Table) {
                Md.Table t = (Md.Table) b;
                if (!s.rows.isEmpty()) s.rows.add(new ArrayList<Cell>());
                if (s.rows.isEmpty()) s.headerFirstRow = true;
                List<Cell> head = new ArrayList<>();
                for (List<Md.Run> c : t.header) {
                    Cell cell = textCell(Md.plain(c));
                    cell.style = S_HEADER;
                    head.add(cell);
                }
                s.rows.add(head);
                for (List<List<Md.Run>> r : t.rows) {
                    List<Cell> row = new ArrayList<>();
                    for (List<Md.Run> c : r) row.add(typedCell(Md.plain(c)));
                    s.rows.add(row);
                    if (s.rows.size() > MAX_ROWS) break;
                }
            } else if (b instanceof Md.Code) {
                Md.Code c = (Md.Code) b;
                List<List<String>> grid = csvGrid(c.text);
                if (grid != null) {
                    if (!s.rows.isEmpty()) s.rows.add(new ArrayList<Cell>());
                    boolean first = s.rows.isEmpty();
                    if (first) s.headerFirstRow = true;
                    for (int r = 0; r < grid.size(); r++) {
                        List<Cell> row = new ArrayList<>();
                        for (String v : grid.get(r)) {
                            if (r == 0) {
                                Cell cell = textCell(v);
                                cell.style = S_HEADER;
                                row.add(cell);
                            } else {
                                row.add(typedCell(v));
                            }
                        }
                        s.rows.add(row);
                    }
                } else {
                    for (String line : c.text.split("\n", -1)) addTextRow(s, line, S_DEFAULT);
                }
            } else if (b instanceof Md.Para) {
                addTextRow(s, Md.plain(((Md.Para) b).runs), S_DEFAULT);
            } else if (b instanceof Md.Heading) {
                addTextRow(s, Md.plain(((Md.Heading) b).runs), S_TITLE);
            } else if (b instanceof Md.ListBlock) {
                for (Md.Item it : ((Md.ListBlock) b).items) {
                    StringBuilder sb = new StringBuilder();
                    for (Md.Block c : it.blocks) sb.append(Md.plain(c)).append(' ');
                    addTextRow(s, "\u2022 " + sb.toString().trim(), S_DEFAULT);
                }
            } else if (b instanceof Md.Quote) {
                for (Md.Block c : ((Md.Quote) b).blocks) addBlock(s, c);
            }
        }

        void addTextRow(Sheet s, String text, int style) {
            List<Cell> row = new ArrayList<>();
            Cell c = textCell(text);
            c.style = style;
            row.add(c);
            s.rows.add(row);
        }

        /** Returns a grid when the text looks like CSV/TSV (consistent delimiter count on every line), else null. */
        static List<List<String>> csvGrid(String text) {
            String[] lines = text.split("\n", -1);
            List<String> nonEmpty = new ArrayList<>();
            for (String l : lines) if (!l.trim().isEmpty()) nonEmpty.add(l);
            if (nonEmpty.size() < 2) return null;
            for (char delim : new char[]{',', '\t', ';'}) {
                List<List<String>> grid = new ArrayList<>();
                int cols = -1;
                boolean ok = true;
                for (String l : nonEmpty) {
                    List<String> cells = splitCsv(l, delim);
                    if (cols < 0) cols = cells.size();
                    if (cells.size() != cols) {
                        ok = false;
                        break;
                    }
                    grid.add(cells);
                }
                if (ok && cols >= 2) return grid;
            }
            return null;
        }

        static List<String> splitCsv(String line, char delim) {
            List<String> out = new ArrayList<>();
            StringBuilder cur = new StringBuilder();
            boolean q = false;
            for (int i = 0; i < line.length(); i++) {
                char c = line.charAt(i);
                if (q) {
                    if (c == '"') {
                        if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                            cur.append('"');
                            i++;
                        } else {
                            q = false;
                        }
                    } else {
                        cur.append(c);
                    }
                } else if (c == '"') {
                    q = true;
                } else if (c == delim) {
                    out.add(cur.toString().trim());
                    cur.setLength(0);
                } else {
                    cur.append(c);
                }
            }
            out.add(cur.toString().trim());
            return out;
        }

        static String uniqueName(String raw, List<Sheet> existing) {
            String base = raw.replaceAll("[\\[\\]:*?/\\\\]", " ").replaceAll("\\s+", " ").trim();
            if (base.isEmpty()) base = "Sheet";
            if (base.startsWith("'")) base = base.substring(1);
            if (base.endsWith("'")) base = base.substring(0, base.length() - 1);
            if (base.length() > 31) base = base.substring(0, 31).trim();
            Set<String> used = new HashSet<>();
            for (Sheet s : existing) used.add(s.name.toLowerCase(Locale.ROOT));
            String name = base;
            int n = 2;
            while (used.contains(name.toLowerCase(Locale.ROOT))) {
                String suffix = " (" + n++ + ")";
                name = (base.length() + suffix.length() > 31 ? base.substring(0, 31 - suffix.length()) : base) + suffix;
            }
            return name;
        }

        // ---------------------------------------------------------------- cell typing

        static Cell textCell(String t) {
            Cell c = new Cell();
            c.type = C_TEXT;
            c.text = t;
            return c;
        }

        static Cell typedCell(String raw) {
            String t = raw == null ? "" : raw.trim();
            if (t.isEmpty()) return textCell("");
            if (t.startsWith("=") && t.length() > 1) {
                Cell c = new Cell();
                c.type = C_FORMULA;
                c.text = t.substring(1);
                return c;
            }
            if (ISO_DATE.matcher(t).matches()) {
                try {
                    LocalDate d = LocalDate.parse(t);
                    Cell c = new Cell();
                    c.type = C_NUM;
                    c.num = d.toEpochDay() + 25569;
                    c.style = S_DATE;
                    return c;
                } catch (RuntimeException ignore) {
                    return textCell(t);
                }
            }
            String v = t;
            boolean neg = false;
            if (v.startsWith("(") && v.endsWith(")")) {
                neg = true;
                v = v.substring(1, v.length() - 1).trim();
            }
            boolean currency = false;
            if (v.startsWith("-$") || v.startsWith("+$")) {
                neg = neg || v.charAt(0) == '-';
                v = v.substring(2).trim();
                currency = true;
            } else if (v.startsWith("$")) {
                v = v.substring(1).trim();
                currency = true;
            }
            boolean pct = false;
            if (v.endsWith("%")) {
                pct = true;
                v = v.substring(0, v.length() - 1).trim();
            }
            Matcher m = NUM.matcher(v);
            if (!m.matches()) return textCell(t);
            String digits = v.replace(",", "").replace("+", "").replace("-", "");
            if (digits.length() > 15) return textCell(t);
            if (digits.length() > 1 && digits.startsWith("0") && !digits.startsWith("0.")) return textCell(t);
            double d;
            try {
                d = Double.parseDouble(v.replace(",", ""));
            } catch (NumberFormatException e) {
                return textCell(t);
            }
            if (neg) d = -Math.abs(d);
            boolean hasDecimal = v.contains(".");
            boolean hasCommas = v.contains(",");
            Cell c = new Cell();
            c.type = C_NUM;
            if (pct) {
                c.num = d / 100.0;
                c.style = hasDecimal ? S_PCT2 : S_PCT0;
            } else if (currency) {
                c.num = d;
                c.style = S_CUR;
            } else {
                c.num = d;
                c.style = hasCommas ? (hasDecimal ? S_DEC : S_INT) : S_DEFAULT;
            }
            return c;
        }

        // ---------------------------------------------------------------- package

        static String colName(int index) {
            StringBuilder sb = new StringBuilder();
            int n = index + 1;
            while (n > 0) {
                int rem = (n - 1) % 26;
                sb.insert(0, (char) ('A' + rem));
                n = (n - 1) / 26;
            }
            return sb.toString();
        }

        static String numStr(double d) {
            if (d == Math.rint(d) && Math.abs(d) < 1e15) return Long.toString((long) d);
            return Double.toString(d);
        }

        byte[] build(String markdown) {
            List<Sheet> sheets = plan(markdown);
            if (sheets.isEmpty()) {
                Sheet s = new Sheet();
                s.name = "Sheet1";
                s.rows.add(new ArrayList<Cell>());
                sheets.add(s);
            }
            String R = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
            String now = Instant.now().truncatedTo(ChronoUnit.SECONDS).toString();
            String title = st.title.isEmpty() ? (workbookTitle.isEmpty() ? "Workbook" : workbookTitle) : st.title;
            String sml = "application/vnd.openxmlformats-officedocument.spreadsheetml.";

            ZipOut zip = new ZipOut();
            StringBuilder ct = new StringBuilder(Xml.DECL);
            ct.append("<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">")
                    .append("<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>")
                    .append("<Default Extension=\"xml\" ContentType=\"application/xml\"/>")
                    .append("<Override PartName=\"/xl/workbook.xml\" ContentType=\"").append(sml).append("sheet.main+xml\"/>");
            for (int i = 1; i <= sheets.size(); i++) {
                ct.append("<Override PartName=\"/xl/worksheets/sheet").append(i).append(".xml\" ContentType=\"").append(sml).append("worksheet+xml\"/>");
            }
            ct.append("<Override PartName=\"/xl/styles.xml\" ContentType=\"").append(sml).append("styles+xml\"/>")
                    .append("<Override PartName=\"/docProps/core.xml\" ContentType=\"application/vnd.openxmlformats-package.core-properties+xml\"/>")
                    .append("<Override PartName=\"/docProps/app.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.extended-properties+xml\"/>")
                    .append("</Types>");
            zip.add("[Content_Types].xml", ct.toString());
            zip.add("_rels/.rels", Xml.DECL + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                    + "<Relationship Id=\"rId1\" Type=\"" + R + "/officeDocument\" Target=\"xl/workbook.xml\"/>"
                    + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties\" Target=\"docProps/core.xml\"/>"
                    + "<Relationship Id=\"rId3\" Type=\"" + R + "/extended-properties\" Target=\"docProps/app.xml\"/></Relationships>");
            zip.add("docProps/core.xml", Xml.DECL + "<cp:coreProperties xmlns:cp=\"http://schemas.openxmlformats.org/package/2006/metadata/core-properties\""
                    + " xmlns:dc=\"http://purl.org/dc/elements/1.1/\" xmlns:dcterms=\"http://purl.org/dc/terms/\""
                    + " xmlns:dcmitype=\"http://purl.org/dc/dcmitype/\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\">"
                    + "<dc:title>" + Xml.esc(title) + "</dc:title><dc:creator>" + Xml.esc(st.author) + "</dc:creator>"
                    + "<cp:lastModifiedBy>" + Xml.esc(st.author) + "</cp:lastModifiedBy>"
                    + "<dcterms:created xsi:type=\"dcterms:W3CDTF\">" + now + "</dcterms:created>"
                    + "<dcterms:modified xsi:type=\"dcterms:W3CDTF\">" + now + "</dcterms:modified></cp:coreProperties>");
            zip.add("docProps/app.xml", Xml.DECL + "<Properties xmlns=\"http://schemas.openxmlformats.org/officeDocument/2006/extended-properties\">"
                    + "<Application>Relay</Application></Properties>");

            StringBuilder wb = new StringBuilder(Xml.DECL);
            wb.append("<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"").append(R).append("\">")
                    .append("<bookViews><workbookView xWindow=\"0\" yWindow=\"0\" windowWidth=\"24000\" windowHeight=\"12000\"/></bookViews><sheets>");
            StringBuilder wrels = new StringBuilder(Xml.DECL);
            wrels.append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">");
            for (int i = 1; i <= sheets.size(); i++) {
                wb.append("<sheet name=\"").append(Xml.esc(sheets.get(i - 1).name)).append("\" sheetId=\"").append(i)
                        .append("\" r:id=\"rId").append(i).append("\"/>");
                wrels.append("<Relationship Id=\"rId").append(i).append("\" Type=\"").append(R)
                        .append("/worksheet\" Target=\"worksheets/sheet").append(i).append(".xml\"/>");
            }
            wb.append("</sheets><calcPr calcId=\"191029\" fullCalcOnLoad=\"1\"/></workbook>");
            wrels.append("<Relationship Id=\"rId").append(sheets.size() + 1).append("\" Type=\"").append(R)
                    .append("/styles\" Target=\"styles.xml\"/></Relationships>");
            zip.add("xl/workbook.xml", wb.toString());
            zip.add("xl/_rels/workbook.xml.rels", wrels.toString());
            zip.add("xl/styles.xml", stylesXml());
            for (int i = 1; i <= sheets.size(); i++) zip.add("xl/worksheets/sheet" + i + ".xml", sheetXml(sheets.get(i - 1), i == 1));
            return zip.finish();
        }

        String sheetXml(Sheet s, boolean selected) {
            int maxCols = Math.max(1, s.maxCols);
            int rowsN = Math.max(1, s.rows.size());
            StringBuilder sb = new StringBuilder(Xml.DECL);
            sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" ")
                    .append("xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">");
            sb.append("<dimension ref=\"A1:").append(colName(maxCols - 1)).append(rowsN).append("\"/>");
            sb.append("<sheetViews><sheetView workbookViewId=\"0\"").append(selected ? " tabSelected=\"1\"" : "").append('>');
            if (s.headerFirstRow) {
                sb.append("<pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/>")
                        .append("<selection pane=\"bottomLeft\" activeCell=\"A2\" sqref=\"A2\"/>");
            }
            sb.append("</sheetView></sheetViews><sheetFormatPr defaultRowHeight=\"15\"/>");
            double[] widths = new double[maxCols];
            for (List<Cell> row : s.rows) {
                for (int c = 0; c < row.size(); c++) {
                    Cell cell = row.get(c);
                    String shown = cell.type == C_NUM ? numStr(cell.num) : cell.text;
                    if (cell.type == C_TEXT && row.size() == 1) continue; // single-cell text rows may overflow freely
                    widths[c] = Math.max(widths[c], visualLen(shown));
                }
            }
            sb.append("<cols>");
            for (int c = 0; c < maxCols; c++) {
                double w = Math.max(8, Math.min(60, widths[c] * 1.15 + 3));
                sb.append("<col min=\"").append(c + 1).append("\" max=\"").append(c + 1).append("\" width=\"")
                        .append(String.format(Locale.ROOT, "%.2f", w)).append("\" customWidth=\"1\"/>");
            }
            sb.append("</cols><sheetData>");
            for (int r = 0; r < s.rows.size(); r++) {
                List<Cell> row = s.rows.get(r);
                if (row.isEmpty()) continue;
                int rn = r + 1;
                sb.append("<row r=\"").append(rn).append("\">");
                for (int c = 0; c < row.size(); c++) {
                    Cell cell = row.get(c);
                    String ref = colName(c) + rn;
                    if (cell.type == C_TEXT) {
                        if (cell.text.isEmpty() && cell.style == S_DEFAULT) continue;
                        sb.append("<c r=\"").append(ref).append('"');
                        if (cell.style != 0) sb.append(" s=\"").append(cell.style).append('"');
                        sb.append(" t=\"inlineStr\"><is><t xml:space=\"preserve\">").append(Xml.esc(cell.text)).append("</t></is></c>");
                    } else if (cell.type == C_NUM) {
                        sb.append("<c r=\"").append(ref).append('"');
                        if (cell.style != 0) sb.append(" s=\"").append(cell.style).append('"');
                        sb.append("><v>").append(numStr(cell.num)).append("</v></c>");
                    } else {
                        sb.append("<c r=\"").append(ref).append("\"><f>").append(Xml.esc(cell.text)).append("</f></c>");
                    }
                }
                sb.append("</row>");
            }
            sb.append("</sheetData><pageMargins left=\"0.7\" right=\"0.7\" top=\"0.75\" bottom=\"0.75\" header=\"0.3\" footer=\"0.3\"/></worksheet>");
            return sb.toString();
        }

        static double visualLen(String s) {
            double n = 0;
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                n += (c >= 0x2E80 && c <= 0xFFEF) ? 2 : 1;
            }
            return n;
        }

        String stylesXml() {
            String f = Xml.esc(st.bodyFont);
            return Xml.DECL + "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
                    + "<numFmts count=\"2\"><numFmt numFmtId=\"164\" formatCode=\"&quot;$&quot;#,##0.00\"/>"
                    + "<numFmt numFmtId=\"165\" formatCode=\"yyyy\\-mm\\-dd\"/></numFmts>"
                    + "<fonts count=\"2\"><font><sz val=\"11\"/><color rgb=\"FF0E1116\"/><name val=\"" + f + "\"/><family val=\"2\"/></font>"
                    + "<font><b/><sz val=\"11\"/><color rgb=\"FF0E1116\"/><name val=\"" + f + "\"/><family val=\"2\"/></font></fonts>"
                    + "<fills count=\"3\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill>"
                    + "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFEEF1F6\"/><bgColor indexed=\"64\"/></patternFill></fill></fills>"
                    + "<borders count=\"2\"><border><left/><right/><top/><bottom/><diagonal/></border>"
                    + "<border><left/><right/><top/><bottom style=\"thin\"><color rgb=\"FFC8CDD6\"/></bottom><diagonal/></border></borders>"
                    + "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>"
                    + "<cellXfs count=\"9\">"
                    + "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>"
                    + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"1\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment vertical=\"center\"/></xf>"
                    + "<xf numFmtId=\"3\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>"
                    + "<xf numFmtId=\"4\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>"
                    + "<xf numFmtId=\"9\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>"
                    + "<xf numFmtId=\"10\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>"
                    + "<xf numFmtId=\"164\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>"
                    + "<xf numFmtId=\"165\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>"
                    + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>"
                    + "</cellXfs><cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles></styleSheet>";
        }
    }
}
