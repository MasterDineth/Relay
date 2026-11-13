package app.relay.chat.core.docs;

import app.relay.chat.core.md.Md;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/** Converts Markdown into a clean, standards-compliant .docx using only java.util.zip. */
public final class DocxWriter {
    private DocxWriter() {}

    public static byte[] build(String markdown, DocStyle style) {
        return new Builder(style == null ? new DocStyle() : style).build(markdown);
    }

    private static final String NS_W = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";
    private static final String NS_R = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
    private static final String INK = "0E1116";
    private static final String GREY = "5B6472";

    /** Paragraph properties emitted in schema order. */
    private static final class PPr {
        String style;
        boolean keepNext;
        int numId = -1;
        int ilvl;
        String bottomBorder;
        int before = -1, after = -1;
        int left = -1, hanging = -1;
        String jc;

        PPr(String style) {
            this.style = style;
        }

        String xml() {
            StringBuilder sb = new StringBuilder("<w:pPr>");
            if (style != null) sb.append("<w:pStyle w:val=\"").append(style).append("\"/>");
            if (keepNext) sb.append("<w:keepNext/>");
            if (numId >= 0) {
                sb.append("<w:numPr><w:ilvl w:val=\"").append(ilvl).append("\"/><w:numId w:val=\"").append(numId)
                        .append("\"/></w:numPr>");
            }
            if (bottomBorder != null) {
                sb.append("<w:pBdr><w:bottom w:val=\"single\" w:sz=\"6\" w:space=\"1\" w:color=\"")
                        .append(bottomBorder).append("\"/></w:pBdr>");
            }
            if (before >= 0 || after >= 0) {
                sb.append("<w:spacing");
                if (before >= 0) sb.append(" w:before=\"").append(before).append('"');
                if (after >= 0) sb.append(" w:after=\"").append(after).append('"');
                sb.append("/>");
            }
            if (left >= 0 || hanging >= 0) {
                sb.append("<w:ind");
                if (left >= 0) sb.append(" w:left=\"").append(left).append('"');
                if (hanging >= 0) sb.append(" w:hanging=\"").append(hanging).append('"');
                sb.append("/>");
            }
            if (jc != null) sb.append("<w:jc w:val=\"").append(jc).append("\"/>");
            sb.append("</w:pPr>");
            return sb.toString();
        }
    }

    private static final class Builder {
        final DocStyle st;
        final StringBuilder body = new StringBuilder(16 * 1024);
        final List<int[]> orderedNums = new ArrayList<>(); // {numId, level, start}
        final List<String> linkTargets = new ArrayList<>();
        int nextNum = 2; // numId 1 is the shared bullet list
        int headingShift;
        boolean firstBlockIsTitle;
        final int pageW, pageH, textW;
        String accent;

        Builder(DocStyle st) {
            this.st = st;
            this.accent = Xml.hex(st.accent, "2B59FF");
            this.pageW = st.letter ? 12240 : 11906;
            this.pageH = st.letter ? 15840 : 16838;
            this.textW = pageW - 2880;
        }

        byte[] build(String markdown) {
            List<Md.Block> blocks = Md.parse(markdown);
            int h1 = 0;
            for (Md.Block b : blocks) if (b instanceof Md.Heading && ((Md.Heading) b).level == 1) h1++;
            firstBlockIsTitle = !blocks.isEmpty() && blocks.get(0) instanceof Md.Heading
                    && ((Md.Heading) blocks.get(0)).level == 1;
            headingShift = (firstBlockIsTitle && h1 == 1) ? 1 : 0;
            String docTitle = st.title;
            if (docTitle.isEmpty() && !blocks.isEmpty() && blocks.get(0) instanceof Md.Heading) {
                docTitle = Md.plain(((Md.Heading) blocks.get(0)).runs);
            }
            if (docTitle.isEmpty()) docTitle = "Document";

            for (int i = 0; i < blocks.size(); i++) block(blocks.get(i), 0, false, i == 0);
            if (body.length() == 0) body.append("<w:p/>");

            String documentXml = Xml.DECL + "<w:document xmlns:w=\"" + NS_W + "\" xmlns:r=\"" + NS_R + "\"><w:body>"
                    + body
                    + "<w:sectPr><w:footerReference w:type=\"default\" r:id=\"rId4\"/>"
                    + "<w:pgSz w:w=\"" + pageW + "\" w:h=\"" + pageH + "\"/>"
                    + "<w:pgMar w:top=\"1440\" w:right=\"1440\" w:bottom=\"1440\" w:left=\"1440\" w:header=\"708\""
                    + " w:footer=\"708\" w:gutter=\"0\"/></w:sectPr></w:body></w:document>";

            StringBuilder rels = new StringBuilder(Xml.DECL);
            rels.append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">");
            rels.append(rel("rId1", "styles", "styles.xml"));
            rels.append(rel("rId2", "numbering", "numbering.xml"));
            rels.append(rel("rId3", "settings", "settings.xml"));
            rels.append(rel("rId4", "footer", "footer1.xml"));
            for (int i = 0; i < linkTargets.size(); i++) {
                rels.append("<Relationship Id=\"rId").append(100 + i).append("\" Type=\"").append(NS_R)
                        .append("/hyperlink\" Target=\"").append(Xml.esc(linkTargets.get(i)))
                        .append("\" TargetMode=\"External\"/>");
            }
            rels.append("</Relationships>");

            String now = Instant.now().truncatedTo(ChronoUnit.SECONDS).toString();
            return new ZipOut()
                    .add("[Content_Types].xml", contentTypes())
                    .add("_rels/.rels", rootRels())
                    .add("docProps/core.xml", coreXml(docTitle, now))
                    .add("docProps/app.xml", appXml())
                    .add("word/document.xml", documentXml)
                    .add("word/_rels/document.xml.rels", rels.toString())
                    .add("word/styles.xml", stylesXml())
                    .add("word/numbering.xml", numberingXml())
                    .add("word/settings.xml", settingsXml())
                    .add("word/footer1.xml", footerXml())
                    .finish();
        }

        static String rel(String id, String type, String target) {
            return "<Relationship Id=\"" + id + "\" Type=\"" + NS_R + "/" + type + "\" Target=\"" + target + "\"/>";
        }

        // ---------------------------------------------------------------- blocks

        void block(Md.Block b, int depth, boolean quote, boolean first) {
            if (b instanceof Md.Heading) {
                Md.Heading h = (Md.Heading) b;
                String styleId;
                if (first && h.level == 1) {
                    styleId = "Title";
                } else {
                    int lvl = Math.max(1, Math.min(4, h.level - headingShift));
                    styleId = "Heading" + lvl;
                }
                body.append(paragraph(new PPr(styleId), h.runs, false));
            } else if (b instanceof Md.Para) {
                PPr p = new PPr(quote ? "Quote" : null);
                if (depth > 0) p.left = 720 * depth;
                body.append(paragraph(p, ((Md.Para) b).runs, false));
            } else if (b instanceof Md.Code) {
                codeBlock((Md.Code) b, depth);
            } else if (b instanceof Md.Quote) {
                for (Md.Block c : ((Md.Quote) b).blocks) block(c, depth, true, false);
            } else if (b instanceof Md.Rule) {
                PPr p = new PPr(null);
                p.bottomBorder = "C8CDD6";
                p.before = 120;
                p.after = 120;
                body.append("<w:p>").append(p.xml()).append("</w:p>");
            } else if (b instanceof Md.ListBlock) {
                list((Md.ListBlock) b, depth);
            } else if (b instanceof Md.Table) {
                table((Md.Table) b);
            }
        }

        void codeBlock(Md.Code c, int depth) {
            String[] lines = c.text.split("\n", -1);
            for (int i = 0; i < lines.length; i++) {
                PPr p = new PPr("CodeBlock");
                if (i == 0) p.before = 120;
                if (i == lines.length - 1) p.after = 160;
                if (depth > 0) p.left = 720 * depth + 180;
                body.append("<w:p>").append(p.xml());
                if (!lines[i].isEmpty()) {
                    body.append("<w:r><w:t xml:space=\"preserve\">").append(Xml.esc(lines[i])).append("</w:t></w:r>");
                }
                body.append("</w:p>");
            }
        }

        void list(Md.ListBlock l, int depth) {
            int numId = 1;
            int ilvl = Math.min(depth, 8);
            if (l.ordered) {
                numId = nextNum++;
                orderedNums.add(new int[]{numId, ilvl, l.start});
            }
            for (Md.Item it : l.items) {
                boolean firstDone = false;
                if (it.blocks.isEmpty() || !(it.blocks.get(0) instanceof Md.Para)) {
                    // empty item or an item that starts with a nested block: emit an empty marker paragraph
                    body.append(itemParagraph(numId, ilvl, it.checked, new ArrayList<Md.Run>()));
                    firstDone = true;
                }
                for (Md.Block b : it.blocks) {
                    if (!firstDone && b instanceof Md.Para) {
                        body.append(itemParagraph(numId, ilvl, it.checked, ((Md.Para) b).runs));
                        firstDone = true;
                    } else if (b instanceof Md.ListBlock) {
                        list((Md.ListBlock) b, depth + 1);
                    } else if (b instanceof Md.Para) {
                        PPr p = new PPr("ListParagraph");
                        p.left = 720 * (ilvl + 1);
                        body.append(paragraph(p, ((Md.Para) b).runs, false));
                    } else {
                        block(b, depth + 1, false, false);
                    }
                }
            }
        }

        String itemParagraph(int numId, int ilvl, Boolean checked, List<Md.Run> runs) {
            PPr p = new PPr("ListParagraph");
            StringBuilder sb = new StringBuilder("<w:p>");
            if (checked != null) {
                p.left = 720 * (ilvl + 1);
                p.hanging = 360;
                sb.append(p.xml());
                sb.append("<w:r><w:t>").append(checked ? "\u2611" : "\u2610").append("</w:t></w:r><w:r><w:tab/></w:r>");
            } else {
                p.numId = numId;
                p.ilvl = ilvl;
                sb.append(p.xml());
            }
            for (Md.Run r : runs) sb.append(run(r, false));
            return sb.append("</w:p>").toString();
        }

        String paragraph(PPr p, List<Md.Run> runs, boolean forceBold) {
            StringBuilder sb = new StringBuilder("<w:p>").append(p.xml());
            for (Md.Run r : runs) sb.append(run(r, forceBold));
            return sb.append("</w:p>").toString();
        }

        String run(Md.Run r, boolean forceBold) {
            if (r.isBreak()) return "<w:r><w:br/></w:r>";
            String text = r.text.replace("\n", " ");
            boolean linked = r.link != null && Xml.safeUrl(r.link);
            StringBuilder rpr = new StringBuilder();
            if (linked) rpr.append("<w:rStyle w:val=\"Hyperlink\"/>");
            else if (r.code) rpr.append("<w:rStyle w:val=\"CodeChar\"/>");
            if (forceBold || r.bold) rpr.append("<w:b/><w:bCs/>");
            if (r.italic) rpr.append("<w:i/><w:iCs/>");
            if (r.strike) rpr.append("<w:strike/>");
            String run = "<w:r>" + (rpr.length() > 0 ? "<w:rPr>" + rpr + "</w:rPr>" : "")
                    + "<w:t xml:space=\"preserve\">" + Xml.esc(text) + "</w:t></w:r>";
            if (linked) {
                int idx = linkTargets.indexOf(r.link.trim());
                if (idx < 0) {
                    linkTargets.add(r.link.trim());
                    idx = linkTargets.size() - 1;
                }
                return "<w:hyperlink r:id=\"rId" + (100 + idx) + "\" w:history=\"1\">" + run + "</w:hyperlink>";
            }
            return run;
        }

        void table(Md.Table t) {
            int cols = t.columns();
            if (cols == 0) return;
            int[] weight = new int[cols];
            for (int c = 0; c < cols; c++) weight[c] = Math.max(6, Math.min(40, Md.plain(t.header.get(c)).length()));
            for (List<List<Md.Run>> row : t.rows) {
                for (int c = 0; c < cols && c < row.size(); c++) {
                    weight[c] = Math.max(weight[c], Math.max(6, Math.min(40, Md.plain(row.get(c)).length())));
                }
            }
            int sum = 0;
            for (int w : weight) sum += w;
            int[] width = new int[cols];
            int used = 0;
            for (int c = 0; c < cols; c++) {
                width[c] = c == cols - 1 ? textW - used : (int) Math.round((double) textW * weight[c] / sum);
                used += width[c];
            }
            body.append("<w:tbl><w:tblPr><w:tblW w:w=\"").append(textW).append("\" w:type=\"dxa\"/>")
                    .append("<w:tblBorders>");
            for (String side : new String[]{"top", "left", "bottom", "right", "insideH", "insideV"}) {
                body.append("<w:").append(side).append(" w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"D0D5DD\"/>");
            }
            body.append("</w:tblBorders><w:tblLayout w:type=\"fixed\"/><w:tblCellMar>")
                    .append("<w:top w:w=\"40\" w:type=\"dxa\"/><w:left w:w=\"100\" w:type=\"dxa\"/>")
                    .append("<w:bottom w:w=\"40\" w:type=\"dxa\"/><w:right w:w=\"100\" w:type=\"dxa\"/>")
                    .append("</w:tblCellMar><w:tblLook w:val=\"04A0\" w:firstRow=\"1\" w:lastRow=\"0\" w:firstColumn=\"0\"")
                    .append(" w:lastColumn=\"0\" w:noHBand=\"0\" w:noVBand=\"1\"/></w:tblPr><w:tblGrid>");
            for (int c = 0; c < cols; c++) body.append("<w:gridCol w:w=\"").append(width[c]).append("\"/>");
            body.append("</w:tblGrid>");
            tableRow(t, t.header, width, true);
            for (List<List<Md.Run>> row : t.rows) tableRow(t, row, width, false);
            body.append("</w:tbl>");
            body.append("<w:p><w:pPr><w:spacing w:after=\"0\" w:line=\"120\" w:lineRule=\"exact\"/></w:pPr></w:p>");
        }

        void tableRow(Md.Table t, List<List<Md.Run>> cells, int[] width, boolean header) {
            body.append("<w:tr><w:trPr><w:cantSplit/>").append(header ? "<w:tblHeader/>" : "").append("</w:trPr>");
            for (int c = 0; c < width.length; c++) {
                body.append("<w:tc><w:tcPr><w:tcW w:w=\"").append(width[c]).append("\" w:type=\"dxa\"/>");
                if (header) body.append("<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"EEF1F6\"/>");
                body.append("</w:tcPr>");
                PPr p = new PPr("TableText");
                int a = c < t.align.length ? t.align[c] : 0;
                if (a == 2) p.jc = "center";
                else if (a == 3) p.jc = "right";
                List<Md.Run> runs = c < cells.size() ? cells.get(c) : new ArrayList<Md.Run>();
                body.append(paragraph(p, runs, header));
                body.append("</w:tc>");
            }
            body.append("</w:tr>");
        }

        // ---------------------------------------------------------------- package parts

        String contentTypes() {
            return Xml.DECL + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                    + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                    + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                    + "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>"
                    + "<Override PartName=\"/word/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml\"/>"
                    + "<Override PartName=\"/word/numbering.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.numbering+xml\"/>"
                    + "<Override PartName=\"/word/settings.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.settings+xml\"/>"
                    + "<Override PartName=\"/word/footer1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.footer+xml\"/>"
                    + "<Override PartName=\"/docProps/core.xml\" ContentType=\"application/vnd.openxmlformats-package.core-properties+xml\"/>"
                    + "<Override PartName=\"/docProps/app.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.extended-properties+xml\"/>"
                    + "</Types>";
        }

        String rootRels() {
            return Xml.DECL + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                    + "<Relationship Id=\"rId1\" Type=\"" + NS_R + "/officeDocument\" Target=\"word/document.xml\"/>"
                    + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties\" Target=\"docProps/core.xml\"/>"
                    + "<Relationship Id=\"rId3\" Type=\"" + NS_R + "/extended-properties\" Target=\"docProps/app.xml\"/>"
                    + "</Relationships>";
        }

        String coreXml(String title, String now) {
            return Xml.DECL + "<cp:coreProperties xmlns:cp=\"http://schemas.openxmlformats.org/package/2006/metadata/core-properties\""
                    + " xmlns:dc=\"http://purl.org/dc/elements/1.1/\" xmlns:dcterms=\"http://purl.org/dc/terms/\""
                    + " xmlns:dcmitype=\"http://purl.org/dc/dcmitype/\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\">"
                    + "<dc:title>" + Xml.esc(title) + "</dc:title><dc:creator>" + Xml.esc(st.author) + "</dc:creator>"
                    + "<cp:lastModifiedBy>" + Xml.esc(st.author) + "</cp:lastModifiedBy>"
                    + "<dcterms:created xsi:type=\"dcterms:W3CDTF\">" + now + "</dcterms:created>"
                    + "<dcterms:modified xsi:type=\"dcterms:W3CDTF\">" + now + "</dcterms:modified></cp:coreProperties>";
        }

        String appXml() {
            return Xml.DECL + "<Properties xmlns=\"http://schemas.openxmlformats.org/officeDocument/2006/extended-properties\">"
                    + "<Application>Relay</Application></Properties>";
        }

        String settingsXml() {
            return Xml.DECL + "<w:settings xmlns:w=\"" + NS_W + "\"><w:zoom w:percent=\"100\"/>"
                    + "<w:defaultTabStop w:val=\"720\"/><w:characterSpacingControl w:val=\"doNotCompress\"/>"
                    + "<w:compat><w:compatSetting w:name=\"compatibilityMode\" w:uri=\"http://schemas.microsoft.com/office/word\" w:val=\"15\"/></w:compat>"
                    + "</w:settings>";
        }

        String footerXml() {
            return Xml.DECL + "<w:ftr xmlns:w=\"" + NS_W + "\" xmlns:r=\"" + NS_R + "\"><w:p><w:pPr><w:pStyle w:val=\"Footer\"/>"
                    + "<w:jc w:val=\"center\"/></w:pPr><w:r><w:fldChar w:fldCharType=\"begin\"/></w:r>"
                    + "<w:r><w:instrText xml:space=\"preserve\"> PAGE </w:instrText></w:r>"
                    + "<w:r><w:fldChar w:fldCharType=\"separate\"/></w:r><w:r><w:t>1</w:t></w:r>"
                    + "<w:r><w:fldChar w:fldCharType=\"end\"/></w:r></w:p></w:ftr>";
        }

        String numberingXml() {
            StringBuilder sb = new StringBuilder(Xml.DECL);
            sb.append("<w:numbering xmlns:w=\"").append(NS_W).append("\">");
            String[] bullets = {"\u2022", "\u25E6", "\u25AA"};
            sb.append("<w:abstractNum w:abstractNumId=\"0\"><w:multiLevelType w:val=\"hybridMultilevel\"/>");
            for (int l = 0; l < 9; l++) {
                sb.append("<w:lvl w:ilvl=\"").append(l).append("\"><w:start w:val=\"1\"/><w:numFmt w:val=\"bullet\"/>")
                        .append("<w:lvlText w:val=\"").append(bullets[l % 3]).append("\"/><w:lvlJc w:val=\"left\"/>")
                        .append("<w:pPr><w:ind w:left=\"").append(720 * (l + 1)).append("\" w:hanging=\"360\"/></w:pPr></w:lvl>");
            }
            sb.append("</w:abstractNum>");
            String[] fmts = {"decimal", "lowerLetter", "lowerRoman"};
            sb.append("<w:abstractNum w:abstractNumId=\"1\"><w:multiLevelType w:val=\"hybridMultilevel\"/>");
            for (int l = 0; l < 9; l++) {
                sb.append("<w:lvl w:ilvl=\"").append(l).append("\"><w:start w:val=\"1\"/><w:numFmt w:val=\"")
                        .append(fmts[l % 3]).append("\"/><w:lvlText w:val=\"%").append(l + 1)
                        .append(".\"/><w:lvlJc w:val=\"left\"/><w:pPr><w:ind w:left=\"").append(720 * (l + 1))
                        .append("\" w:hanging=\"360\"/></w:pPr></w:lvl>");
            }
            sb.append("</w:abstractNum>");
            sb.append("<w:num w:numId=\"1\"><w:abstractNumId w:val=\"0\"/></w:num>");
            for (int[] n : orderedNums) {
                sb.append("<w:num w:numId=\"").append(n[0]).append("\"><w:abstractNumId w:val=\"1\"/>")
                        .append("<w:lvlOverride w:ilvl=\"").append(n[1]).append("\"><w:startOverride w:val=\"")
                        .append(n[2]).append("\"/></w:lvlOverride></w:num>");
            }
            return sb.append("</w:numbering>").toString();
        }

        String stylesXml() {
            String hf = Xml.esc(st.headingFont), bf = Xml.esc(st.bodyFont), mf = Xml.esc(st.monoFont);
            StringBuilder s = new StringBuilder(Xml.DECL);
            s.append("<w:styles xmlns:w=\"").append(NS_W).append("\">");
            s.append("<w:docDefaults><w:rPrDefault><w:rPr><w:rFonts w:ascii=\"").append(bf).append("\" w:hAnsi=\"")
                    .append(bf).append("\" w:eastAsia=\"").append(bf).append("\" w:cs=\"").append(bf).append("\"/>")
                    .append("<w:sz w:val=\"22\"/><w:szCs w:val=\"22\"/><w:lang w:val=\"en-US\" w:eastAsia=\"en-US\" w:bidi=\"ar-SA\"/>")
                    .append("</w:rPr></w:rPrDefault><w:pPrDefault><w:pPr><w:spacing w:after=\"140\" w:line=\"276\" w:lineRule=\"auto\"/>")
                    .append("</w:pPr></w:pPrDefault></w:docDefaults>");
            s.append("<w:style w:type=\"paragraph\" w:default=\"1\" w:styleId=\"Normal\"><w:name w:val=\"Normal\"/><w:qFormat/></w:style>");
            s.append("<w:style w:type=\"character\" w:default=\"1\" w:styleId=\"DefaultParagraphFont\"><w:name w:val=\"Default Paragraph Font\"/>")
                    .append("<w:uiPriority w:val=\"1\"/><w:semiHidden/><w:unhideWhenUsed/></w:style>");
            s.append("<w:style w:type=\"table\" w:default=\"1\" w:styleId=\"TableNormal\"><w:name w:val=\"Normal Table\"/>")
                    .append("<w:uiPriority w:val=\"99\"/><w:semiHidden/><w:unhideWhenUsed/><w:tblPr><w:tblInd w:w=\"0\" w:type=\"dxa\"/>")
                    .append("<w:tblCellMar><w:top w:w=\"0\" w:type=\"dxa\"/><w:left w:w=\"108\" w:type=\"dxa\"/>")
                    .append("<w:bottom w:w=\"0\" w:type=\"dxa\"/><w:right w:w=\"108\" w:type=\"dxa\"/></w:tblCellMar></w:tblPr></w:style>");
            s.append("<w:style w:type=\"numbering\" w:default=\"1\" w:styleId=\"NoList\"><w:name w:val=\"No List\"/>")
                    .append("<w:uiPriority w:val=\"99\"/><w:semiHidden/><w:unhideWhenUsed/></w:style>");
            s.append(headingStyle("Title", "Title", 52, INK, hf, 0, 0, 240, null, true, 10));
            s.append(headingStyle("Heading1", "heading 1", 36, INK, hf, 0, 360, 120, "E3E6EC", false, 9));
            s.append(headingStyle("Heading2", "heading 2", 28, accent, hf, 1, 280, 100, null, false, 9));
            s.append(headingStyle("Heading3", "heading 3", 24, INK, hf, 2, 220, 80, null, false, 9));
            s.append(headingStyle("Heading4", "heading 4", 22, GREY, hf, 3, 180, 60, null, false, 9));
            s.append("<w:style w:type=\"paragraph\" w:styleId=\"ListParagraph\"><w:name w:val=\"List Paragraph\"/><w:basedOn w:val=\"Normal\"/>")
                    .append("<w:uiPriority w:val=\"34\"/><w:qFormat/><w:pPr><w:spacing w:after=\"60\"/><w:ind w:left=\"720\"/></w:pPr></w:style>");
            s.append("<w:style w:type=\"paragraph\" w:styleId=\"Quote\"><w:name w:val=\"Quote\"/><w:basedOn w:val=\"Normal\"/>")
                    .append("<w:uiPriority w:val=\"29\"/><w:qFormat/><w:pPr><w:pBdr><w:left w:val=\"single\" w:sz=\"18\" w:space=\"10\" w:color=\"")
                    .append(accent).append("\"/></w:pBdr><w:spacing w:before=\"120\" w:after=\"120\"/><w:ind w:left=\"360\"/></w:pPr>")
                    .append("<w:rPr><w:i/><w:iCs/><w:color w:val=\"4A5260\"/></w:rPr></w:style>");
            s.append("<w:style w:type=\"paragraph\" w:styleId=\"CodeBlock\"><w:name w:val=\"Code Block\"/><w:basedOn w:val=\"Normal\"/>")
                    .append("<w:uiPriority w:val=\"35\"/><w:qFormat/><w:pPr><w:pBdr><w:left w:val=\"single\" w:sz=\"18\" w:space=\"8\" w:color=\"")
                    .append(accent).append("\"/></w:pBdr><w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"F3F5F8\"/>")
                    .append("<w:spacing w:before=\"0\" w:after=\"0\" w:line=\"250\" w:lineRule=\"auto\"/><w:ind w:left=\"180\" w:right=\"180\"/></w:pPr>")
                    .append("<w:rPr><w:rFonts w:ascii=\"").append(mf).append("\" w:hAnsi=\"").append(mf).append("\" w:cs=\"").append(mf)
                    .append("\"/><w:sz w:val=\"19\"/><w:szCs w:val=\"19\"/></w:rPr></w:style>");
            s.append("<w:style w:type=\"paragraph\" w:styleId=\"TableText\"><w:name w:val=\"Table Text\"/><w:basedOn w:val=\"Normal\"/>")
                    .append("<w:uiPriority w:val=\"36\"/><w:qFormat/><w:pPr><w:spacing w:before=\"20\" w:after=\"20\" w:line=\"252\" w:lineRule=\"auto\"/></w:pPr>")
                    .append("<w:rPr><w:sz w:val=\"20\"/><w:szCs w:val=\"20\"/></w:rPr></w:style>");
            s.append("<w:style w:type=\"paragraph\" w:styleId=\"Footer\"><w:name w:val=\"footer\"/><w:basedOn w:val=\"Normal\"/>")
                    .append("<w:uiPriority w:val=\"99\"/><w:pPr><w:spacing w:after=\"0\"/></w:pPr>")
                    .append("<w:rPr><w:color w:val=\"7A8494\"/><w:sz w:val=\"18\"/><w:szCs w:val=\"18\"/></w:rPr></w:style>");
            s.append("<w:style w:type=\"character\" w:styleId=\"Hyperlink\"><w:name w:val=\"Hyperlink\"/><w:basedOn w:val=\"DefaultParagraphFont\"/>")
                    .append("<w:uiPriority w:val=\"99\"/><w:unhideWhenUsed/><w:rPr><w:color w:val=\"").append(accent)
                    .append("\"/><w:u w:val=\"single\"/></w:rPr></w:style>");
            s.append("<w:style w:type=\"character\" w:styleId=\"CodeChar\"><w:name w:val=\"Code Char\"/><w:basedOn w:val=\"DefaultParagraphFont\"/>")
                    .append("<w:uiPriority w:val=\"36\"/><w:rPr><w:rFonts w:ascii=\"").append(mf).append("\" w:hAnsi=\"").append(mf)
                    .append("\" w:cs=\"").append(mf).append("\"/><w:sz w:val=\"20\"/><w:szCs w:val=\"20\"/>")
                    .append("<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"EEF1F6\"/></w:rPr></w:style>");
            return s.append("</w:styles>").toString();
        }

        String headingStyle(String id, String name, int sz, String color, String font, int outline, int before,
                            int after, String borderColor, boolean isTitle, int ui) {
            StringBuilder s = new StringBuilder();
            s.append("<w:style w:type=\"paragraph\" w:styleId=\"").append(id).append("\"><w:name w:val=\"").append(name)
                    .append("\"/><w:basedOn w:val=\"Normal\"/><w:next w:val=\"Normal\"/><w:uiPriority w:val=\"").append(ui)
                    .append("\"/><w:qFormat/><w:pPr><w:keepNext/>");
            if (!isTitle) s.append("<w:keepLines/>");
            if (borderColor != null) {
                s.append("<w:pBdr><w:bottom w:val=\"single\" w:sz=\"6\" w:space=\"4\" w:color=\"").append(borderColor).append("\"/></w:pBdr>");
            }
            s.append("<w:spacing w:before=\"").append(before).append("\" w:after=\"").append(after)
                    .append("\" w:line=\"").append(isTitle ? 240 : 264).append("\" w:lineRule=\"auto\"/>");
            if (!isTitle) s.append("<w:outlineLvl w:val=\"").append(outline).append("\"/>");
            s.append("</w:pPr><w:rPr><w:rFonts w:ascii=\"").append(font).append("\" w:hAnsi=\"").append(font)
                    .append("\" w:cs=\"").append(font).append("\"/><w:b/><w:bCs/><w:color w:val=\"").append(color)
                    .append("\"/><w:sz w:val=\"").append(sz).append("\"/><w:szCs w:val=\"").append(sz).append("\"/></w:rPr></w:style>");
            return s.toString();
        }
    }
}
