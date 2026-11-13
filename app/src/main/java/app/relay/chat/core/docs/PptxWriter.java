package app.relay.chat.core.docs;

import app.relay.chat.core.md.Md;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Converts Markdown into a clean 16:9 .pptx. Slides are separated by "---" lines; if there are none,
 * top-level headings (# / ##) start new slides. "Notes:" paragraphs become speaker notes.
 */
public final class PptxWriter {
    private PptxWriter() {}

    public static byte[] build(String markdown, DocStyle style) {
        return new Builder(style == null ? new DocStyle() : style).build(markdown);
    }

    public static int countSlides(String markdown) {
        return new Builder(new DocStyle()).plan(markdown).size();
    }

    // ------------------------------------------------------------------ model

    private static final int K_TITLE = 0, K_SECTION = 1, K_BODY = 2, K_FLOW = 3;
    private static final int P_PARA = 0, P_LIST = 1, P_TABLE = 2, P_CODE = 3, P_QUOTE = 4, P_HEAD = 5;
    private static final double AVAIL_PT = PptxParts.BODY_H / 12700.0;
    private static final double GAP_PT = 12;
    private static final Pattern NOTES = Pattern.compile("(?is)^\\s*(speaker\\s+)?notes?\\s*:\\s*(.*)$");
    private static final Pattern RULE = Pattern.compile("^ {0,3}([-*_])(?:[ \\t]*\\1){2,}[ \\t]*$");

    private static final class Piece {
        int type;
        Md.Block block;           // PARA, QUOTE, HEAD
        List<Md.Item> items;      // LIST slice
        boolean ordered;
        int start = 1;
        Md.Table table;           // TABLE slice (header always repeated)
        int fromRow, toRow;
        String code;              // CODE slice
        int sizePt;
        double heightPt;
    }

    private static final class Slide {
        int kind;
        List<Md.Run> titleRuns = new ArrayList<>();
        List<Md.Block> sub = new ArrayList<>();      // subtitle blocks (TITLE / SECTION)
        List<Md.Run> lead;                            // BODY: optional lead paragraph
        List<Md.Item> items;                          // BODY: list slice
        boolean ordered;
        int start = 1;
        List<Piece> pieces = new ArrayList<>();       // FLOW
        String notes;
    }

    private static final class SlideOut {
        String xml;
        List<String> links = new ArrayList<>();
        int layout;
        String notes;
    }

    // ------------------------------------------------------------------ builder

    private static final class Builder {
        final DocStyle st;
        final String accent;
        final String font;
        final String mono;
        int shapeId;
        List<String> links;

        Builder(DocStyle st) {
            this.st = st;
            this.accent = Xml.hex(st.accent, "2B59FF");
            this.font = st.bodyFont;
            this.mono = st.monoFont;
        }

        // ---------------------------------------------------------------- planning

        List<Slide> plan(String markdown) {
            List<List<Md.Block>> groups = new ArrayList<>();
            for (String raw : splitSlides(markdown == null ? "" : markdown)) {
                List<Md.Block> bl = Md.parse(raw);
                if (!bl.isEmpty()) groups.add(bl);
            }
            if (groups.size() == 1) {
                List<List<Md.Block>> byHeading = splitByHeadings(groups.get(0));
                if (byHeading.size() > 1) groups = byHeading;
            }
            List<Slide> out = new ArrayList<>();
            for (int i = 0; i < groups.size(); i++) planSlide(groups.get(i), i, groups.size(), out);
            if (out.isEmpty()) {
                Slide s = new Slide();
                s.kind = K_TITLE;
                s.titleRuns.add(new Md.Run("Presentation", false, false, false, false, null));
                out.add(s);
            }
            return out;
        }

        static List<String> splitSlides(String md) {
            String[] lines = md.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
            List<String> out = new ArrayList<>();
            StringBuilder cur = new StringBuilder();
            char fenceCh = 0;
            int fenceLen = 0;
            for (String line : lines) {
                String t = line.replaceAll("^ {0,3}", "");
                if (fenceCh == 0) {
                    int run = leadingRun(t, '`');
                    char ch = '`';
                    if (run < 3) {
                        run = leadingRun(t, '~');
                        ch = '~';
                    }
                    if (run >= 3) {
                        fenceCh = ch;
                        fenceLen = run;
                    }
                } else {
                    int run = leadingRun(t, fenceCh);
                    if (run >= fenceLen && t.substring(run).trim().isEmpty()) fenceCh = 0;
                }
                if (fenceCh == 0 && RULE.matcher(line).matches()) {
                    out.add(cur.toString());
                    cur.setLength(0);
                    continue;
                }
                cur.append(line).append('\n');
            }
            out.add(cur.toString());
            return out;
        }

        static int leadingRun(String s, char c) {
            int k = 0;
            while (k < s.length() && s.charAt(k) == c) k++;
            return k;
        }

        static List<List<Md.Block>> splitByHeadings(List<Md.Block> blocks) {
            int heads = 0;
            for (Md.Block b : blocks) if (b instanceof Md.Heading && ((Md.Heading) b).level <= 2) heads++;
            List<List<Md.Block>> out = new ArrayList<>();
            if (heads < 2) {
                out.add(blocks);
                return out;
            }
            List<Md.Block> cur = new ArrayList<>();
            for (Md.Block b : blocks) {
                if (b instanceof Md.Heading && ((Md.Heading) b).level <= 2 && !cur.isEmpty()) {
                    out.add(cur);
                    cur = new ArrayList<>();
                }
                cur.add(b);
            }
            if (!cur.isEmpty()) out.add(cur);
            return out;
        }

        static boolean isNotesBlock(Md.Block b) {
            String text = null;
            if (b instanceof Md.Para) text = Md.plain(((Md.Para) b).runs);
            else if (b instanceof Md.Quote && !((Md.Quote) b).blocks.isEmpty()
                    && ((Md.Quote) b).blocks.get(0) instanceof Md.Para) {
                text = Md.plain(((Md.Para) ((Md.Quote) b).blocks.get(0)).runs);
            }
            return text != null && NOTES.matcher(text).matches();
        }

        static String notesText(List<Md.Block> blocks) {
            StringBuilder sb = new StringBuilder();
            boolean first = true;
            for (Md.Block b : blocks) {
                String t;
                if (b instanceof Md.Quote) {
                    StringBuilder q = new StringBuilder();
                    for (Md.Block c : ((Md.Quote) b).blocks) appendNotes(c, q);
                    t = q.toString().trim();
                } else {
                    StringBuilder q = new StringBuilder();
                    appendNotes(b, q);
                    t = q.toString().trim();
                }
                if (first) {
                    java.util.regex.Matcher m = NOTES.matcher(t);
                    if (m.matches()) t = m.group(2).trim();
                    first = false;
                }
                if (!t.isEmpty()) {
                    if (sb.length() > 0) sb.append('\n');
                    sb.append(t);
                }
            }
            return sb.toString();
        }

        static void appendNotes(Md.Block b, StringBuilder sb) {
            if (b instanceof Md.ListBlock) {
                for (Md.Item it : ((Md.ListBlock) b).items) {
                    sb.append("- ");
                    StringBuilder inner = new StringBuilder();
                    for (Md.Block c : it.blocks) appendNotes(c, inner);
                    sb.append(inner.toString().trim().replace("\n", " ")).append('\n');
                }
            } else {
                sb.append(Md.plain(b)).append('\n');
            }
        }

        void planSlide(List<Md.Block> blocks, int index, int total, List<Slide> out) {
            int ni = -1;
            for (int k = 0; k < blocks.size(); k++) {
                if (isNotesBlock(blocks.get(k))) {
                    ni = k;
                    break;
                }
            }
            List<Md.Block> content = ni < 0 ? blocks : blocks.subList(0, ni);
            String notes = ni < 0 ? null : notesText(blocks.subList(ni, blocks.size()));
            if (content.isEmpty()) return;

            Md.Heading title = content.get(0) instanceof Md.Heading ? (Md.Heading) content.get(0) : null;
            List<Md.Block> rest = title == null ? content : content.subList(1, content.size());

            boolean simple = true;
            for (Md.Block b : rest) if (!(b instanceof Md.Para || b instanceof Md.Heading)) simple = false;

            if (title != null && index == 0 && title.level <= 2 && simple && rest.size() <= 3) {
                Slide s = new Slide();
                s.kind = K_TITLE;
                s.titleRuns = title.runs;
                s.sub = new ArrayList<>(rest);
                s.notes = notes;
                out.add(s);
                return;
            }
            if (title != null && index > 0 && title.level <= 2 && (rest.isEmpty()
                    || (rest.size() == 1 && rest.get(0) instanceof Md.Para && title.level == 1
                    && Md.plain(rest.get(0)).length() <= 120))) {
                Slide s = new Slide();
                s.kind = K_SECTION;
                s.titleRuns = title.runs;
                s.sub = new ArrayList<>(rest);
                s.notes = notes;
                out.add(s);
                return;
            }

            List<Md.Run> titleRuns = title == null ? new ArrayList<Md.Run>() : title.runs;
            int lists = 0, paras = 0, others = 0;
            for (Md.Block b : rest) {
                if (b instanceof Md.ListBlock) lists++;
                else if (b instanceof Md.Para) paras++;
                else others++;
            }
            boolean paraBeforeList = true;
            if (paras == 1 && lists == 1) paraBeforeList = rest.get(0) instanceof Md.Para;
            if (lists == 1 && others == 0 && paras <= 1 && paraBeforeList) {
                Md.ListBlock lb = null;
                List<Md.Run> lead = null;
                for (Md.Block b : rest) {
                    if (b instanceof Md.ListBlock) lb = (Md.ListBlock) b;
                    else lead = ((Md.Para) b).runs;
                }
                planBody(titleRuns, lead, lb, notes, out);
                return;
            }
            planFlow(titleRuns, rest, notes, out);
        }

        // ---- list slides

        void planBody(List<Md.Run> titleRuns, List<Md.Run> lead, Md.ListBlock lb, String notes, List<Slide> out) {
            double leadPt = lead == null ? 0 : estLines(Md.plain(lead), widthPt(), 20) * 20 * 1.2 + 10;
            List<List<Md.Item>> chunks = chunkItems(lb.items, leadPt, true);
            int startNum = lb.start;
            for (int c = 0; c < chunks.size(); c++) {
                Slide s = new Slide();
                s.kind = K_BODY;
                s.titleRuns = c == 0 ? titleRuns : contTitle(titleRuns);
                s.lead = c == 0 ? lead : null;
                s.items = chunks.get(c);
                s.ordered = lb.ordered;
                s.start = startNum;
                startNum += chunks.get(c).size();
                s.notes = c == 0 ? notes : null;
                out.add(s);
            }
        }

        double itemWeightPt(Md.Item it, int size) {
            double[] acc = new double[2];
            countItem(it, 0, size, acc);
            return acc[0] * size * 1.2 + acc[1] * size * 0.45;
        }

        /** Splits list items into slide-sized chunks; when balance is set, chunks get roughly equal weight. */
        List<List<Md.Item>> chunkItems(List<Md.Item> items, double leadPt, boolean balance) {
            final int cap = 20;
            int n = 1;
            double cur = leadPt;
            double total = leadPt;
            for (Md.Item it : items) {
                double w = itemWeightPt(it, cap);
                total += w;
                if (cur > 0 && cur + w > AVAIL_PT) {
                    n++;
                    cur = 0;
                }
                cur += w;
            }
            List<List<Md.Item>> chunks = new ArrayList<>();
            if (n == 1) {
                chunks.add(new ArrayList<>(items));
                return chunks;
            }
            double limit = balance ? Math.min(AVAIL_PT, total / n * 1.12) : AVAIL_PT;
            List<Md.Item> list = new ArrayList<>();
            cur = leadPt;
            for (Md.Item it : items) {
                double w = itemWeightPt(it, cap);
                if (!list.isEmpty() && cur + w > limit) {
                    chunks.add(list);
                    list = new ArrayList<>();
                    cur = 0;
                }
                list.add(it);
                cur += w;
            }
            if (!list.isEmpty()) chunks.add(list);
            return chunks;
        }

        static List<Md.Run> contTitle(List<Md.Run> t) {
            List<Md.Run> r = new ArrayList<>(t);
            r.add(new Md.Run(" (cont.)", false, false, false, false, null));
            return r;
        }

        static double widthPt() {
            return PptxParts.CONTENT_W / 12700.0;
        }

        void countItem(Md.Item it, int level, double size, double[] acc) {
            double sz = Math.max(12, size - 2 * level);
            double w = widthPt() - 24 - level * 27;
            for (Md.Block b : it.blocks) {
                if (b instanceof Md.Para) {
                    acc[0] += estLines(Md.plain(((Md.Para) b).runs), w, sz);
                    acc[1] += 1;
                } else if (b instanceof Md.ListBlock) {
                    for (Md.Item sub : ((Md.ListBlock) b).items) countItem(sub, level + 1, size, acc);
                } else {
                    acc[0] += 2;
                    acc[1] += 1;
                }
            }
            if (it.blocks.isEmpty()) {
                acc[0] += 1;
                acc[1] += 1;
            }
        }

        int fitListSize(List<Md.Item> items, double leadLines, double availPt) {
            int[] sizes = {28, 26, 24, 22, 20, 18, 16, 14};
            for (int s : sizes) {
                double[] acc = new double[2];
                for (Md.Item it : items) countItem(it, 0, s, acc);
                double lines = acc[0] + leadLines;
                double h = lines * s * 1.2 + acc[1] * s * 0.45;
                if (h <= availPt) return s;
            }
            return 14;
        }

        // ---- flow slides

        void planFlow(List<Md.Run> titleRuns, List<Md.Block> blocks, String notes, List<Slide> out) {
            List<Piece> pieces = new ArrayList<>();
            for (Md.Block b : blocks) pieces.addAll(piecesFor(b));
            Slide cur = flowSlide(titleRuns, notes);
            double used = 0;
            for (Piece p : pieces) {
                if (!cur.pieces.isEmpty() && used + p.heightPt + GAP_PT > AVAIL_PT) {
                    out.add(cur);
                    cur = flowSlide(contTitle(titleRuns), null);
                    used = 0;
                }
                cur.pieces.add(p);
                used += p.heightPt + GAP_PT;
            }
            out.add(cur);
        }

        Slide flowSlide(List<Md.Run> titleRuns, String notes) {
            Slide s = new Slide();
            s.kind = K_FLOW;
            s.titleRuns = titleRuns;
            s.notes = notes;
            return s;
        }

        List<Piece> piecesFor(Md.Block b) {
            List<Piece> out = new ArrayList<>();
            double w = widthPt();
            if (b instanceof Md.Para) {
                Piece p = new Piece();
                p.type = P_PARA;
                p.block = b;
                p.sizePt = 22;
                p.heightPt = runsLines(((Md.Para) b).runs, w, 22) * 22 * 1.2 + 6;
                out.add(p);
            } else if (b instanceof Md.Heading) {
                Piece p = new Piece();
                p.type = P_HEAD;
                p.block = b;
                p.sizePt = 26;
                p.heightPt = runsLines(((Md.Heading) b).runs, w, 26) * 26 * 1.2 + 6;
                out.add(p);
            } else if (b instanceof Md.Quote) {
                StringBuilder sb = new StringBuilder();
                for (Md.Block c : ((Md.Quote) b).blocks) sb.append(Md.plain(c)).append('\n');
                Piece p = new Piece();
                p.type = P_QUOTE;
                p.block = b;
                p.sizePt = 22;
                p.heightPt = estLines(sb.toString().trim(), w - 48, 22) * 22 * 1.25 + 28;
                out.add(p);
            } else if (b instanceof Md.ListBlock) {
                Md.ListBlock lb = (Md.ListBlock) b;
                int startNum = lb.start;
                for (List<Md.Item> chunk : chunkItems(lb.items, 0, false)) {
                    out.add(listPiece(lb, chunk, startNum));
                    startNum += chunk.size();
                }
            } else if (b instanceof Md.Code) {
                String[] lines = ((Md.Code) b).text.split("\n", -1);
                int perSlide = 15;
                for (int i = 0; i < lines.length; i += perSlide) {
                    int end = Math.min(lines.length, i + perSlide);
                    StringBuilder sb = new StringBuilder();
                    for (int k = i; k < end; k++) {
                        if (k > i) sb.append('\n');
                        sb.append(lines[k]);
                    }
                    Piece p = new Piece();
                    p.type = P_CODE;
                    p.code = sb.toString();
                    p.sizePt = 14;
                    double cpl = Math.max(20, (w - 24) / (14 * 0.6));
                    double n = 0;
                    for (int k = i; k < end; k++) n += Math.max(1, Math.ceil(visualLen(lines[k]) / cpl));
                    p.heightPt = n * 14 * 1.2 + 24;
                    out.add(p);
                }
            } else if (b instanceof Md.Table) {
                tablePieces((Md.Table) b, out);
            }
            return out;
        }

        Piece listPiece(Md.ListBlock lb, List<Md.Item> items, int start) {
            Piece p = new Piece();
            p.type = P_LIST;
            p.items = items;
            p.ordered = lb.ordered;
            p.start = start;
            p.sizePt = fitListSize(items, 0, AVAIL_PT);
            double[] acc = new double[2];
            for (Md.Item it : items) countItem(it, 0, p.sizePt, acc);
            p.heightPt = acc[0] * p.sizePt * 1.2 + acc[1] * p.sizePt * 0.45;
            return p;
        }

        int tableFont(Md.Table t) {
            int cols = t.columns();
            return cols > 6 ? 12 : cols > 4 ? 14 : 16;
        }

        double[] colWeights(Md.Table t) {
            int cols = t.columns();
            double[] wts = new double[cols];
            for (int c = 0; c < cols; c++) wts[c] = Math.max(6, Math.min(40, Md.plain(t.header.get(c)).length()));
            for (List<List<Md.Run>> row : t.rows) {
                for (int c = 0; c < cols && c < row.size(); c++) {
                    wts[c] = Math.max(wts[c], Math.max(6, Math.min(40, Md.plain(row.get(c)).length())));
                }
            }
            return wts;
        }

        double rowHeight(Md.Table t, List<List<Md.Run>> cells, double[] colW, int font) {
            double lines = 1;
            for (int c = 0; c < colW.length && c < cells.size(); c++) {
                lines = Math.max(lines, runsLines(cells.get(c), colW[c] - 14, font));
            }
            return lines * font * 1.2 + 12;
        }

        double[] colWidthsPt(Md.Table t) {
            double[] wts = colWeights(t);
            double sum = 0;
            for (double w : wts) sum += w;
            double[] out = new double[wts.length];
            for (int i = 0; i < out.length; i++) out[i] = widthPt() * wts[i] / sum;
            return out;
        }

        void tablePieces(Md.Table t, List<Piece> out) {
            if (t.columns() == 0) return;
            int font = tableFont(t);
            double[] cw = colWidthsPt(t);
            double headH = rowHeight(t, t.header, cw, font);
            int i = 0;
            int n = t.rows.size();
            do {
                double h = headH;
                int from = i;
                while (i < n) {
                    double rh = rowHeight(t, t.rows.get(i), cw, font);
                    if (i > from && h + rh > AVAIL_PT) break;
                    h += rh;
                    i++;
                }
                Piece p = new Piece();
                p.type = P_TABLE;
                p.table = t;
                p.fromRow = from;
                p.toRow = i;
                p.sizePt = font;
                p.heightPt = h;
                out.add(p);
            } while (i < n);
        }

        // ---------------------------------------------------------------- estimation helpers

        static double visualLen(String s) {
            double n = 0;
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                n += (c >= 0x2E80 && c <= 0xFFEF) ? 2 : 1;
            }
            return n;
        }

        static double estLines(String text, double widthPt, double fontPt) {
            double perLine = Math.max(8, widthPt / (fontPt * 0.52));
            double lines = 0;
            for (String seg : text.split("\n", -1)) lines += Math.max(1, Math.ceil(visualLen(seg) / perLine));
            return lines;
        }

        static double runsLines(List<Md.Run> runs, double widthPt, double fontPt) {
            return estLines(Md.plain(runs), widthPt, fontPt);
        }

        // ---------------------------------------------------------------- rendering

        byte[] build(String markdown) {
            List<Slide> slides = plan(markdown);
            List<SlideOut> outs = new ArrayList<>();
            for (int i = 0; i < slides.size(); i++) outs.add(render(slides.get(i), i + 1));
            boolean anyNotes = false;
            for (SlideOut o : outs) if (o.notes != null && !o.notes.isEmpty()) anyNotes = true;

            ZipOut zip = new ZipOut();
            String now = Instant.now().truncatedTo(ChronoUnit.SECONDS).toString();
            String title = st.title.isEmpty() ? firstTitle(slides) : st.title;

            StringBuilder ct = new StringBuilder(Xml.DECL);
            ct.append("<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">")
                    .append("<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>")
                    .append("<Default Extension=\"xml\" ContentType=\"application/xml\"/>");
            String pml = "application/vnd.openxmlformats-officedocument.presentationml.";
            ct.append("<Override PartName=\"/ppt/presentation.xml\" ContentType=\"").append(pml).append("presentation.main+xml\"/>");
            ct.append("<Override PartName=\"/ppt/slideMasters/slideMaster1.xml\" ContentType=\"").append(pml).append("slideMaster+xml\"/>");
            for (int i = 1; i <= PptxParts.LAYOUT_NAMES.length; i++) {
                ct.append("<Override PartName=\"/ppt/slideLayouts/slideLayout").append(i).append(".xml\" ContentType=\"")
                        .append(pml).append("slideLayout+xml\"/>");
            }
            for (int i = 1; i <= outs.size(); i++) {
                ct.append("<Override PartName=\"/ppt/slides/slide").append(i).append(".xml\" ContentType=\"").append(pml).append("slide+xml\"/>");
                if (outs.get(i - 1).notes != null && !outs.get(i - 1).notes.isEmpty()) {
                    ct.append("<Override PartName=\"/ppt/notesSlides/notesSlide").append(i).append(".xml\" ContentType=\"")
                            .append(pml).append("notesSlide+xml\"/>");
                }
            }
            if (anyNotes) {
                ct.append("<Override PartName=\"/ppt/notesMasters/notesMaster1.xml\" ContentType=\"").append(pml).append("notesMaster+xml\"/>");
                ct.append("<Override PartName=\"/ppt/theme/theme2.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.theme+xml\"/>");
            }
            ct.append("<Override PartName=\"/ppt/theme/theme1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.theme+xml\"/>")
                    .append("<Override PartName=\"/ppt/presProps.xml\" ContentType=\"").append(pml).append("presProps+xml\"/>")
                    .append("<Override PartName=\"/ppt/tableStyles.xml\" ContentType=\"").append(pml).append("tableStyles+xml\"/>")
                    .append("<Override PartName=\"/docProps/core.xml\" ContentType=\"application/vnd.openxmlformats-package.core-properties+xml\"/>")
                    .append("<Override PartName=\"/docProps/app.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.extended-properties+xml\"/>")
                    .append("</Types>");
            zip.add("[Content_Types].xml", ct.toString());

            String R = PptxParts.NS_R;
            zip.add("_rels/.rels", Xml.DECL + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                    + "<Relationship Id=\"rId1\" Type=\"" + R + "/officeDocument\" Target=\"ppt/presentation.xml\"/>"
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
                    + "<Application>Relay</Application><Slides>" + outs.size() + "</Slides></Properties>");

            StringBuilder pres = new StringBuilder(Xml.DECL);
            pres.append("<p:presentation ").append(PptxParts.NS_ALL).append(" saveSubsetFonts=\"1\">");
            pres.append("<p:sldMasterIdLst><p:sldMasterId id=\"2147483648\" r:id=\"rId1\"/></p:sldMasterIdLst>");
            int relCursor = outs.size() + 2;
            int rPresProps = relCursor++, rTable = relCursor++, rTheme = relCursor++;
            int rNotes = anyNotes ? relCursor++ : -1;
            if (anyNotes) pres.append("<p:notesMasterIdLst><p:notesMasterId r:id=\"rId").append(rNotes).append("\"/></p:notesMasterIdLst>");
            pres.append("<p:sldIdLst>");
            for (int i = 1; i <= outs.size(); i++) pres.append("<p:sldId id=\"").append(255 + i).append("\" r:id=\"rId").append(i + 1).append("\"/>");
            pres.append("</p:sldIdLst><p:sldSz cx=\"").append(PptxParts.SLIDE_W).append("\" cy=\"").append(PptxParts.SLIDE_H)
                    .append("\"/><p:notesSz cx=\"6858000\" cy=\"9144000\"/></p:presentation>");
            zip.add("ppt/presentation.xml", pres.toString());

            StringBuilder prels = new StringBuilder(Xml.DECL);
            prels.append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">");
            prels.append("<Relationship Id=\"rId1\" Type=\"").append(R).append("/slideMaster\" Target=\"slideMasters/slideMaster1.xml\"/>");
            for (int i = 1; i <= outs.size(); i++) {
                prels.append("<Relationship Id=\"rId").append(i + 1).append("\" Type=\"").append(R)
                        .append("/slide\" Target=\"slides/slide").append(i).append(".xml\"/>");
            }
            prels.append("<Relationship Id=\"rId").append(rPresProps).append("\" Type=\"").append(R).append("/presProps\" Target=\"presProps.xml\"/>");
            prels.append("<Relationship Id=\"rId").append(rTable).append("\" Type=\"").append(R).append("/tableStyles\" Target=\"tableStyles.xml\"/>");
            prels.append("<Relationship Id=\"rId").append(rTheme).append("\" Type=\"").append(R).append("/theme\" Target=\"theme/theme1.xml\"/>");
            if (anyNotes) prels.append("<Relationship Id=\"rId").append(rNotes).append("\" Type=\"").append(R)
                    .append("/notesMaster\" Target=\"notesMasters/notesMaster1.xml\"/>");
            prels.append("</Relationships>");
            zip.add("ppt/_rels/presentation.xml.rels", prels.toString());

            zip.add("ppt/presProps.xml", Xml.DECL + "<p:presentationPr " + PptxParts.NS_ALL + "/>");
            zip.add("ppt/tableStyles.xml", Xml.DECL + "<a:tblStyleLst xmlns:a=\"" + PptxParts.NS_A + "\" def=\"{5C22544A-7EE6-4342-B048-85BDC9FD1C3A}\"/>");
            zip.add("ppt/theme/theme1.xml", PptxParts.theme("Relay", accent, font));
            if (anyNotes) zip.add("ppt/theme/theme2.xml", PptxParts.theme("Relay Notes", accent, font));
            zip.add("ppt/slideMasters/slideMaster1.xml", PptxParts.master(PptxParts.LAYOUT_NAMES.length));
            zip.add("ppt/slideMasters/_rels/slideMaster1.xml.rels", PptxParts.masterRels(PptxParts.LAYOUT_NAMES.length));
            for (int i = 1; i <= PptxParts.LAYOUT_NAMES.length; i++) {
                zip.add("ppt/slideLayouts/slideLayout" + i + ".xml", PptxParts.layout(i, accent));
                zip.add("ppt/slideLayouts/_rels/slideLayout" + i + ".xml.rels", PptxParts.layoutRels());
            }
            if (anyNotes) {
                zip.add("ppt/notesMasters/notesMaster1.xml", PptxParts.notesMaster());
                zip.add("ppt/notesMasters/_rels/notesMaster1.xml.rels", Xml.DECL
                        + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                        + "<Relationship Id=\"rId1\" Type=\"" + R + "/theme\" Target=\"../theme/theme2.xml\"/></Relationships>");
            }
            for (int i = 1; i <= outs.size(); i++) {
                SlideOut o = outs.get(i - 1);
                boolean hasNotes = o.notes != null && !o.notes.isEmpty();
                zip.add("ppt/slides/slide" + i + ".xml", o.xml);
                StringBuilder srels = new StringBuilder(Xml.DECL);
                srels.append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">");
                srels.append("<Relationship Id=\"rId1\" Type=\"").append(R).append("/slideLayout\" Target=\"../slideLayouts/slideLayout")
                        .append(o.layout).append(".xml\"/>");
                if (hasNotes) srels.append("<Relationship Id=\"rId2\" Type=\"").append(R)
                        .append("/notesSlide\" Target=\"../notesSlides/notesSlide").append(i).append(".xml\"/>");
                for (int k = 0; k < o.links.size(); k++) {
                    srels.append("<Relationship Id=\"rId").append(10 + k).append("\" Type=\"").append(R)
                            .append("/hyperlink\" Target=\"").append(Xml.esc(o.links.get(k))).append("\" TargetMode=\"External\"/>");
                }
                srels.append("</Relationships>");
                zip.add("ppt/slides/_rels/slide" + i + ".xml.rels", srels.toString());
                if (hasNotes) {
                    zip.add("ppt/notesSlides/notesSlide" + i + ".xml", PptxParts.notesSlide(o.notes));
                    zip.add("ppt/notesSlides/_rels/notesSlide" + i + ".xml.rels", Xml.DECL
                            + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                            + "<Relationship Id=\"rId1\" Type=\"" + R + "/notesMaster\" Target=\"../notesMasters/notesMaster1.xml\"/>"
                            + "<Relationship Id=\"rId2\" Type=\"" + R + "/slide\" Target=\"../slides/slide" + i + ".xml\"/></Relationships>");
                }
            }
            return zip.finish();
        }

        static String firstTitle(List<Slide> slides) {
            for (Slide s : slides) {
                String t = Md.plain(s.titleRuns);
                if (!t.isEmpty()) return t;
            }
            return "Presentation";
        }

        SlideOut render(Slide s, int number) {
            links = new ArrayList<>();
            shapeId = 1;
            StringBuilder shapes = new StringBuilder();
            int layout;
            switch (s.kind) {
                case K_TITLE: {
                    layout = PptxParts.L_TITLE;
                    int len = Md.plain(s.titleRuns).length();
                    int sz = len <= 40 ? 48 : len <= 70 ? 40 : 32;
                    shapes.append(phShape("Title", "type=\"ctrTitle\"", titleParas(s.titleRuns, sz, "FFFFFF")));
                    if (!s.sub.isEmpty()) {
                        shapes.append(phShape("Subtitle", "type=\"subTitle\" idx=\"1\"", subParas(s.sub, 24, "B8C0CC")));
                    }
                    break;
                }
                case K_SECTION: {
                    layout = PptxParts.L_SECTION;
                    int len = Md.plain(s.titleRuns).length();
                    int sz = len <= 40 ? 40 : len <= 70 ? 34 : 28;
                    shapes.append(phShape("Title", "type=\"title\"", titleParas(s.titleRuns, sz, "FFFFFF")));
                    if (!s.sub.isEmpty()) {
                        shapes.append(phShape("Text", "type=\"body\" idx=\"1\"", subParas(s.sub, 22, "FFFFFF")));
                    }
                    break;
                }
                case K_BODY: {
                    layout = PptxParts.L_CONTENT;
                    if (!s.titleRuns.isEmpty()) {
                        shapes.append(phShape("Title", "type=\"title\"", titleParas(s.titleRuns, titleSize(s.titleRuns), null)));
                    }
                    double leadLines = s.lead == null ? 0 : runsLines(s.lead, widthPt(), 18);
                    int size = fitListSize(s.items, leadLines, AVAIL_PT);
                    StringBuilder paras = new StringBuilder();
                    if (s.lead != null) paras.append(plainPara(s.lead, size, "4A5260"));
                    listParas(s.items, s.ordered, s.start, 0, size, 0, paras);
                    shapes.append(phShape("Content", "idx=\"1\"", paras.toString()));
                    shapes.append(slideNumber(number));
                    break;
                }
                default: {
                    layout = PptxParts.L_TITLE_ONLY;
                    if (!s.titleRuns.isEmpty()) {
                        shapes.append(phShape("Title", "type=\"title\"", titleParas(s.titleRuns, titleSize(s.titleRuns), null)));
                    }
                    long y = PptxParts.BODY_Y;
                    for (Piece p : s.pieces) {
                        shapes.append(pieceShape(p, y));
                        y += (long) ((p.heightPt + GAP_PT) * 12700);
                    }
                    shapes.append(slideNumber(number));
                    break;
                }
            }
            SlideOut o = new SlideOut();
            o.layout = layout;
            o.links = links;
            o.notes = s.notes;
            o.xml = Xml.DECL + "<p:sld " + PptxParts.NS_ALL + "><p:cSld><p:spTree>" + PptxParts.GROUP_HEAD + shapes
                    + "</p:spTree></p:cSld><p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr></p:sld>";
            return o;
        }

        static int titleSize(List<Md.Run> t) {
            int len = Md.plain(t).length();
            return len <= 40 ? 32 : len <= 60 ? 28 : 24;
        }

        String phShape(String name, String phAttrs, String paragraphs) {
            int id = ++shapeId;
            return "<p:sp><p:nvSpPr><p:cNvPr id=\"" + id + "\" name=\"" + name + " " + (id - 1) + "\"/><p:cNvSpPr><a:spLocks noGrp=\"1\"/>"
                    + "</p:cNvSpPr><p:nvPr><p:ph " + phAttrs + "/></p:nvPr></p:nvSpPr><p:spPr/><p:txBody><a:bodyPr/><a:lstStyle/>"
                    + paragraphs + "</p:txBody></p:sp>";
        }

        String slideNumber(int n) {
            int id = ++shapeId;
            return "<p:sp><p:nvSpPr><p:cNvPr id=\"" + id + "\" name=\"Slide Number Placeholder " + (id - 1) + "\"/><p:cNvSpPr><a:spLocks noGrp=\"1\"/>"
                    + "</p:cNvSpPr><p:nvPr><p:ph type=\"sldNum\" sz=\"quarter\" idx=\"12\"/></p:nvPr></p:nvSpPr><p:spPr/><p:txBody><a:bodyPr/><a:lstStyle/>"
                    + "<a:p><a:fld id=\"{B6F15528-21DE-4FAA-801E-634DDDAF4B2B}\" type=\"slidenum\"><a:rPr lang=\"en-US\"/><a:t>" + n
                    + "</a:t></a:fld><a:endParaRPr lang=\"en-US\"/></a:p></p:txBody></p:sp>";
        }

        // ---- paragraphs

        String titleParas(List<Md.Run> runs, int sz, String color) {
            return "<a:p>" + runsXml(runs, sz, color, true, false, false) + "</a:p>";
        }

        String subParas(List<Md.Block> blocks, int sz, String color) {
            StringBuilder sb = new StringBuilder();
            for (Md.Block b : blocks) {
                List<Md.Run> runs = b instanceof Md.Para ? ((Md.Para) b).runs : ((Md.Heading) b).runs;
                sb.append("<a:p><a:pPr marL=\"0\" indent=\"0\"><a:spcBef><a:spcPts val=\"600\"/></a:spcBef><a:buNone/></a:pPr>")
                        .append(runsXml(runs, sz, color, false, false, false)).append("</a:p>");
            }
            return sb.toString();
        }

        String plainPara(List<Md.Run> runs, int sz, String color) {
            return "<a:p><a:pPr marL=\"0\" indent=\"0\"><a:spcBef><a:spcPts val=\"0\"/></a:spcBef><a:spcAft><a:spcPts val=\"600\"/></a:spcAft><a:buNone/></a:pPr>"
                    + runsXml(runs, sz, color, false, false, false) + "</a:p>";
        }

        void listParas(List<Md.Item> items, boolean ordered, int start, int level, int size, int parentMar,
                       StringBuilder out) {
            int sz = Math.max(14, size - 2 * level);
            int hang = ordered ? 502920 : 292608;
            int marL = parentMar + hang;
            int num = start;
            for (Md.Item it : items) {
                boolean first = true;
                if (it.blocks.isEmpty()) {
                    out.append("<a:p>").append(bulletPPr(level, marL, hang, ordered, num, it.checked))
                            .append("<a:endParaRPr lang=\"en-US\" sz=\"").append(sz * 100).append("\"/></a:p>");
                }
                for (Md.Block b : it.blocks) {
                    if (b instanceof Md.Para) {
                        List<Md.Run> runs = ((Md.Para) b).runs;
                        if (first) {
                            List<Md.Run> withBox = runs;
                            if (it.checked != null) {
                                withBox = new ArrayList<>();
                                withBox.add(new Md.Run(it.checked ? "\u2611 " : "\u2610 ", false, false, false, false, null));
                                withBox.addAll(runs);
                            }
                            out.append("<a:p>").append(bulletPPr(level, marL, hang, ordered, num, it.checked))
                                    .append(runsXml(withBox, sz, null, false, false, false)).append("</a:p>");
                        } else {
                            out.append("<a:p><a:pPr marL=\"").append(marL).append("\" indent=\"0\" lvl=\"")
                                    .append(Math.min(level, 8))
                                    .append("\"><a:spcBef><a:spcPts val=\"300\"/></a:spcBef><a:buNone/></a:pPr>")
                                    .append(runsXml(runs, sz, null, false, false, false)).append("</a:p>");
                        }
                        first = false;
                    } else if (b instanceof Md.ListBlock) {
                        Md.ListBlock sub = (Md.ListBlock) b;
                        listParas(sub.items, sub.ordered, sub.start, level + 1, size, marL, out);
                        first = false;
                    } else if (b instanceof Md.Code) {
                        out.append("<a:p><a:pPr marL=\"").append(marL).append("\" indent=\"0\"><a:buNone/></a:pPr>")
                                .append(codeRun(((Md.Code) b).text.replace("\n", " "), sz - 2)).append("</a:p>");
                        first = false;
                    }
                }
                num++;
            }
        }

        String bulletPPr(int level, int marL, int hang, boolean ordered, int num, Boolean checked) {
            StringBuilder sb = new StringBuilder("<a:pPr marL=\"").append(marL).append("\" indent=\"-").append(hang)
                    .append("\" lvl=\"").append(Math.min(level, 8)).append("\"><a:spcBef><a:spcPts val=\"600\"/></a:spcBef>");
            if (checked != null) {
                sb.append("<a:buNone/>");
            } else if (ordered) {
                String[] types = {"arabicPeriod", "alphaLcPeriod", "romanLcPeriod"};
                sb.append("<a:buClr><a:srgbClr val=\"").append(accent).append("\"/></a:buClr><a:buFont typeface=\"+mj-lt\"/>")
                        .append("<a:buAutoNum type=\"").append(types[level % 3]).append('"');
                if (num != 1) sb.append(" startAt=\"").append(num).append('"');
                sb.append("/>");
            } else {
                String[] chars = {"\u2022", "\u2013", "\u25AA"};
                sb.append("<a:buClr><a:srgbClr val=\"").append(accent).append("\"/></a:buClr><a:buFont typeface=\"Arial\"/>")
                        .append("<a:buChar char=\"").append(chars[level % 3]).append("\"/>");
            }
            return sb.append("</a:pPr>").toString();
        }

        // ---- runs

        String runsXml(List<Md.Run> runs, int sz, String color, boolean bold, boolean italic, boolean allCode) {
            StringBuilder sb = new StringBuilder();
            for (Md.Run r : runs) {
                if (r.isBreak()) {
                    sb.append("<a:br><a:rPr lang=\"en-US\" sz=\"").append(sz * 100).append("\"/></a:br>");
                    continue;
                }
                if (r.text.isEmpty()) continue;
                boolean hasLink = r.link != null && Xml.safeUrl(r.link);
                // On coloured slides (explicit text colour) a real hyperlink would be drawn in the theme link
                // colour, which can equal the background; keep it as plain underlined text there.
                boolean linked = hasLink && color == null;
                StringBuilder attrs = new StringBuilder(" lang=\"en-US\" sz=\"").append(sz * 100).append('"');
                if (bold || r.bold) attrs.append(" b=\"1\"");
                if (italic || r.italic) attrs.append(" i=\"1\"");
                if (r.strike) attrs.append(" strike=\"sngStrike\"");
                if (hasLink) attrs.append(" u=\"sng\"");
                attrs.append(" dirty=\"0\"");
                String fill = null;
                if (color != null) fill = color;
                else if (linked || r.code || allCode) fill = accent;
                sb.append("<a:r><a:rPr").append(attrs).append('>');
                if (fill != null) sb.append("<a:solidFill><a:srgbClr val=\"").append(fill).append("\"/></a:solidFill>");
                if (r.code || allCode) {
                    sb.append("<a:latin typeface=\"").append(Xml.esc(mono)).append("\"/><a:cs typeface=\"").append(Xml.esc(mono)).append("\"/>");
                }
                if (linked) {
                    int idx = links.indexOf(r.link.trim());
                    if (idx < 0) {
                        links.add(r.link.trim());
                        idx = links.size() - 1;
                    }
                    sb.append("<a:hlinkClick r:id=\"rId").append(10 + idx).append("\"/>");
                }
                sb.append("</a:rPr><a:t>").append(Xml.esc(r.text.replace("\n", " "))).append("</a:t></a:r>");
            }
            return sb.toString();
        }

        String codeRun(String text, int sz) {
            return "<a:r><a:rPr lang=\"en-US\" sz=\"" + (sz * 100) + "\" dirty=\"0\"><a:latin typeface=\"" + Xml.esc(mono)
                    + "\"/><a:cs typeface=\"" + Xml.esc(mono) + "\"/></a:rPr><a:t>" + Xml.esc(text) + "</a:t></a:r>";
        }

        // ---- flow pieces

        String pieceShape(Piece p, long y) {
            long x = PptxParts.MARGIN_X;
            long w = PptxParts.CONTENT_W;
            long h = (long) (p.heightPt * 12700);
            switch (p.type) {
                case P_PARA: {
                    String para = "<a:p><a:pPr marL=\"0\" indent=\"0\"><a:buNone/></a:pPr>"
                            + runsXml(((Md.Para) p.block).runs, p.sizePt, null, false, false, false) + "</a:p>";
                    return textBox("Text", x, y, w, h, para, null, false, 0);
                }
                case P_HEAD: {
                    String para = "<a:p><a:pPr marL=\"0\" indent=\"0\"><a:buNone/></a:pPr>"
                            + runsXml(((Md.Heading) p.block).runs, p.sizePt, null, true, false, false) + "</a:p>";
                    return textBox("Heading", x, y, w, h, para, null, false, 0);
                }
                case P_QUOTE: {
                    StringBuilder paras = new StringBuilder();
                    for (Md.Block c : ((Md.Quote) p.block).blocks) {
                        if (c instanceof Md.Para) {
                            paras.append("<a:p><a:pPr marL=\"0\" indent=\"0\"><a:buNone/></a:pPr>")
                                    .append(runsXml(((Md.Para) c).runs, p.sizePt, "4A5260", false, true, false)).append("</a:p>");
                        }
                    }
                    if (paras.length() == 0) paras.append("<a:p><a:endParaRPr lang=\"en-US\"/></a:p>");
                    return textBox("Quote", x, y, w, h, paras.toString(), "F3F5F8", true, 152400);
                }
                case P_LIST: {
                    StringBuilder paras = new StringBuilder();
                    listParas(p.items, p.ordered, p.start, 0, p.sizePt, 0, paras);
                    return textBox("List", x, y, w, h, paras.toString(), null, false, 0);
                }
                case P_CODE: {
                    StringBuilder paras = new StringBuilder();
                    for (String line : p.code.split("\n", -1)) {
                        paras.append("<a:p><a:pPr marL=\"0\" indent=\"0\"><a:buNone/></a:pPr>");
                        if (line.isEmpty()) {
                            paras.append("<a:endParaRPr lang=\"en-US\" sz=\"").append(p.sizePt * 100).append("\"/>");
                        } else {
                            paras.append(codeRun(line, p.sizePt));
                        }
                        paras.append("</a:p>");
                    }
                    return textBox("Code", x, y, w, h, paras.toString(), "F3F5F8", true, 152400);
                }
                case P_TABLE:
                    return tableShape(p, y);
                default:
                    return "";
            }
        }

        String textBox(String name, long x, long y, long w, long h, String paragraphs, String fill, boolean round, int inset) {
            int id = ++shapeId;
            return "<p:sp><p:nvSpPr><p:cNvPr id=\"" + id + "\" name=\"" + name + " " + (id - 1) + "\"/><p:cNvSpPr txBox=\"1\"/><p:nvPr/></p:nvSpPr>"
                    + "<p:spPr><a:xfrm><a:off x=\"" + x + "\" y=\"" + y + "\"/><a:ext cx=\"" + w + "\" cy=\"" + h + "\"/></a:xfrm>"
                    + "<a:prstGeom prst=\"" + (round ? "roundRect" : "rect") + "\"><a:avLst>"
                    + (round ? "<a:gd name=\"adj\" fmla=\"val 6000\"/>" : "") + "</a:avLst></a:prstGeom>"
                    + (fill == null ? "<a:noFill/>" : "<a:solidFill><a:srgbClr val=\"" + fill + "\"/></a:solidFill>")
                    + "</p:spPr><p:txBody><a:bodyPr wrap=\"square\" lIns=\"" + inset + "\" tIns=\"" + inset + "\" rIns=\"" + inset
                    + "\" bIns=\"" + inset + "\" rtlCol=\"0\" anchor=\"t\"><a:noAutofit/></a:bodyPr><a:lstStyle/>"
                    + paragraphs + "</p:txBody></p:sp>";
        }

        String tableShape(Piece p, long y) {
            Md.Table t = p.table;
            int cols = t.columns();
            double[] cwPt = colWidthsPt(t);
            long total = PptxParts.CONTENT_W;
            long[] cw = new long[cols];
            long used = 0;
            for (int c = 0; c < cols; c++) {
                cw[c] = c == cols - 1 ? total - used : (long) (cwPt[c] / widthPt() * total);
                used += cw[c];
            }
            int font = p.sizePt;
            int id = ++shapeId;
            long x = PptxParts.MARGIN_X;
            StringBuilder sb = new StringBuilder();
            sb.append("<p:graphicFrame><p:nvGraphicFramePr><p:cNvPr id=\"").append(id).append("\" name=\"Table ").append(id - 1)
                    .append("\"/><p:cNvGraphicFramePr><a:graphicFrameLocks noGrp=\"1\"/></p:cNvGraphicFramePr><p:nvPr/></p:nvGraphicFramePr>")
                    .append("<p:xfrm><a:off x=\"").append(x).append("\" y=\"").append(y).append("\"/><a:ext cx=\"").append(total)
                    .append("\" cy=\"").append((long) (p.heightPt * 12700)).append("\"/></p:xfrm><a:graphic>")
                    .append("<a:graphicData uri=\"http://schemas.openxmlformats.org/drawingml/2006/table\"><a:tbl><a:tblPr firstRow=\"1\"/><a:tblGrid>");
            for (int c = 0; c < cols; c++) sb.append("<a:gridCol w=\"").append(cw[c]).append("\"/>");
            sb.append("</a:tblGrid>");
            sb.append(tableRow(t, t.header, cwPt, cw, font, true));
            for (int r = p.fromRow; r < p.toRow; r++) sb.append(tableRow(t, t.rows.get(r), cwPt, cw, font, false));
            sb.append("</a:tbl></a:graphicData></a:graphic></p:graphicFrame>");
            return sb.toString();
        }

        String tableRow(Md.Table t, List<List<Md.Run>> cells, double[] cwPt, long[] cw, int font, boolean header) {
            double h = rowHeight(t, cells, cwPt, font);
            StringBuilder sb = new StringBuilder("<a:tr h=\"").append((long) (h * 12700)).append("\">");
            for (int c = 0; c < cw.length; c++) {
                List<Md.Run> runs = c < cells.size() ? cells.get(c) : new ArrayList<Md.Run>();
                int a = c < t.align.length ? t.align[c] : 0;
                String algn = a == 2 ? " algn=\"ctr\"" : a == 3 ? " algn=\"r\"" : "";
                sb.append("<a:tc><a:txBody><a:bodyPr/><a:lstStyle/><a:p><a:pPr").append(algn).append("/>");
                String rx = runsXml(runs, font, null, header, false, false);
                if (rx.isEmpty()) rx = "<a:endParaRPr lang=\"en-US\" sz=\"" + (font * 100) + "\"/>";
                sb.append(rx).append("</a:p></a:txBody><a:tcPr marL=\"91440\" marR=\"91440\" marT=\"45720\" marB=\"45720\" anchor=\"ctr\">")
                        .append("<a:lnL w=\"0\"><a:noFill/></a:lnL><a:lnR w=\"0\"><a:noFill/></a:lnR><a:lnT w=\"0\"><a:noFill/></a:lnT>")
                        .append("<a:lnB w=\"9525\"><a:solidFill><a:srgbClr val=\"D0D5DD\"/></a:solidFill></a:lnB>")
                        .append(header ? "<a:solidFill><a:srgbClr val=\"EEF1F6\"/></a:solidFill>" : "<a:noFill/>")
                        .append("</a:tcPr></a:tc>");
            }
            return sb.append("</a:tr>").toString();
        }
    }
}
