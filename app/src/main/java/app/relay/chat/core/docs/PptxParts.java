package app.relay.chat.core.docs;

/** Static OOXML parts (theme, master, layouts, notes master) for PptxWriter. */
final class PptxParts {
    private PptxParts() {}

    static final String NS_A = "http://schemas.openxmlformats.org/drawingml/2006/main";
    static final String NS_R = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
    static final String NS_P = "http://schemas.openxmlformats.org/presentationml/2006/main";
    static final String NS_ALL = "xmlns:a=\"" + NS_A + "\" xmlns:r=\"" + NS_R + "\" xmlns:p=\"" + NS_P + "\"";

    static final long SLIDE_W = 12192000L;
    static final long SLIDE_H = 6858000L;
    static final long MARGIN_X = 685800L;
    static final long CONTENT_W = SLIDE_W - 2 * MARGIN_X; // 10820400
    static final long TITLE_Y = 457200L;
    static final long TITLE_H = 1005840L;
    static final long BODY_Y = 1645920L;
    static final long BODY_H = 4343400L;

    static final String GROUP_HEAD = "<p:nvGrpSpPr><p:cNvPr id=\"1\" name=\"\"/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>"
            + "<p:grpSpPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"0\" cy=\"0\"/><a:chOff x=\"0\" y=\"0\"/>"
            + "<a:chExt cx=\"0\" cy=\"0\"/></a:xfrm></p:grpSpPr>";

    static String theme(String name, String accent, String font) {
        String f = Xml.esc(font);
        String solid = "<a:solidFill><a:schemeClr val=\"phClr\"/></a:solidFill>";
        String ln1 = "<a:ln w=\"6350\" cap=\"flat\" cmpd=\"sng\" algn=\"ctr\"><a:solidFill><a:schemeClr val=\"phClr\"/></a:solidFill><a:prstDash val=\"solid\"/><a:miter lim=\"800000\"/></a:ln>";
        String ln2 = ln1.replace("6350", "12700");
        String ln3 = ln1.replace("6350", "19050");
        String eff = "<a:effectStyle><a:effectLst/></a:effectStyle>";
        return Xml.DECL + "<a:theme xmlns:a=\"" + NS_A + "\" name=\"" + Xml.esc(name) + "\"><a:themeElements>"
                + "<a:clrScheme name=\"" + Xml.esc(name) + "\">"
                + "<a:dk1><a:srgbClr val=\"0E1116\"/></a:dk1><a:lt1><a:srgbClr val=\"FFFFFF\"/></a:lt1>"
                + "<a:dk2><a:srgbClr val=\"1F2937\"/></a:dk2><a:lt2><a:srgbClr val=\"F3F5F8\"/></a:lt2>"
                + "<a:accent1><a:srgbClr val=\"" + accent + "\"/></a:accent1><a:accent2><a:srgbClr val=\"1EC8B0\"/></a:accent2>"
                + "<a:accent3><a:srgbClr val=\"8B4DFF\"/></a:accent3><a:accent4><a:srgbClr val=\"F59E0B\"/></a:accent4>"
                + "<a:accent5><a:srgbClr val=\"EF4444\"/></a:accent5><a:accent6><a:srgbClr val=\"64748B\"/></a:accent6>"
                + "<a:hlink><a:srgbClr val=\"" + accent + "\"/></a:hlink><a:folHlink><a:srgbClr val=\"6B7280\"/></a:folHlink>"
                + "</a:clrScheme><a:fontScheme name=\"" + Xml.esc(name) + "\"><a:majorFont><a:latin typeface=\"" + f
                + "\"/><a:ea typeface=\"\"/><a:cs typeface=\"\"/></a:majorFont><a:minorFont><a:latin typeface=\"" + f
                + "\"/><a:ea typeface=\"\"/><a:cs typeface=\"\"/></a:minorFont></a:fontScheme>"
                + "<a:fmtScheme name=\"Relay\"><a:fillStyleLst>" + solid + solid + solid + "</a:fillStyleLst>"
                + "<a:lnStyleLst>" + ln1 + ln2 + ln3 + "</a:lnStyleLst>"
                + "<a:effectStyleLst>" + eff + eff + eff + "</a:effectStyleLst>"
                + "<a:bgFillStyleLst>" + solid + solid + solid + "</a:bgFillStyleLst></a:fmtScheme>"
                + "</a:themeElements><a:objectDefaults/><a:extraClrSchemeLst/></a:theme>";
    }

    private static String ph(int id, String name, String phAttrs, String xfrm, String bodyPr, String lstStyle,
                             String paragraphs) {
        return "<p:sp><p:nvSpPr><p:cNvPr id=\"" + id + "\" name=\"" + name + "\"/><p:cNvSpPr><a:spLocks noGrp=\"1\"/>"
                + "</p:cNvSpPr><p:nvPr><p:ph " + phAttrs + "/></p:nvPr></p:nvSpPr><p:spPr>" + xfrm + "</p:spPr>"
                + "<p:txBody>" + bodyPr + lstStyle + paragraphs + "</p:txBody></p:sp>";
    }

    private static String xfrm(long x, long y, long w, long h) {
        return "<a:xfrm><a:off x=\"" + x + "\" y=\"" + y + "\"/><a:ext cx=\"" + w + "\" cy=\"" + h + "\"/></a:xfrm>"
                + "<a:prstGeom prst=\"rect\"><a:avLst/></a:prstGeom>";
    }

    private static String bodyPr(String anchor, boolean autofit) {
        return "<a:bodyPr vert=\"horz\" lIns=\"0\" tIns=\"0\" rIns=\"0\" bIns=\"0\" rtlCol=\"0\" anchor=\"" + anchor + "\">"
                + (autofit ? "<a:normAutofit/>" : "<a:noAutofit/>") + "</a:bodyPr>";
    }

    private static String sampleParagraph(String text) {
        return "<a:p><a:r><a:rPr lang=\"en-US\"/><a:t>" + text + "</a:t></a:r></a:p>";
    }

    private static String slideNumberSp(int id, boolean withXfrm) {
        String x = withXfrm ? xfrm(SLIDE_W - MARGIN_X - 914400L, 6400800L, 914400L, 274320L) : "";
        String lst = withXfrm
                ? "<a:lstStyle><a:lvl1pPr algn=\"r\"><a:defRPr sz=\"1200\"><a:solidFill><a:srgbClr val=\"8A94A3\"/></a:solidFill></a:defRPr></a:lvl1pPr></a:lstStyle>"
                : "<a:lstStyle/>";
        return ph(id, "Slide Number Placeholder " + (id - 1), "type=\"sldNum\" sz=\"quarter\" idx=\"12\"", x,
                withXfrm ? bodyPr("ctr", false) : "<a:bodyPr/>", lst,
                "<a:p><a:fld id=\"{B6F15528-21DE-4FAA-801E-634DDDAF4B2B}\" type=\"slidenum\"><a:rPr lang=\"en-US\"/>"
                        + "<a:t>\u2039#\u203A</a:t></a:fld><a:endParaRPr lang=\"en-US\"/></a:p>");
    }

    static String master(int layoutCount) {
        StringBuilder sb = new StringBuilder(Xml.DECL);
        sb.append("<p:sldMaster ").append(NS_ALL).append("><p:cSld><p:bg><p:bgRef idx=\"1001\"><a:schemeClr val=\"bg1\"/>"
                + "</p:bgRef></p:bg><p:spTree>").append(GROUP_HEAD);
        sb.append(ph(2, "Title Placeholder 1", "type=\"title\"", xfrm(MARGIN_X, TITLE_Y, CONTENT_W, TITLE_H),
                bodyPr("b", true), "<a:lstStyle/>", sampleParagraph("Click to edit Master title style")));
        sb.append(ph(3, "Text Placeholder 2", "type=\"body\" idx=\"1\"", xfrm(MARGIN_X, BODY_Y, CONTENT_W, BODY_H),
                bodyPr("t", true), "<a:lstStyle/>",
                sampleParagraph("Click to edit Master text styles")));
        sb.append(slideNumberSp(4, true));
        sb.append("</p:spTree></p:cSld>");
        sb.append("<p:clrMap bg1=\"lt1\" tx1=\"dk1\" bg2=\"lt2\" tx2=\"dk2\" accent1=\"accent1\" accent2=\"accent2\" "
                + "accent3=\"accent3\" accent4=\"accent4\" accent5=\"accent5\" accent6=\"accent6\" hlink=\"hlink\" folHlink=\"folHlink\"/>");
        sb.append("<p:sldLayoutIdLst>");
        for (int i = 1; i <= layoutCount; i++) {
            sb.append("<p:sldLayoutId id=\"").append(2147483648L + i).append("\" r:id=\"rId").append(i).append("\"/>");
        }
        sb.append("</p:sldLayoutIdLst><p:txStyles><p:titleStyle><a:lvl1pPr algn=\"l\" defTabSz=\"914400\" rtl=\"0\" eaLnBrk=\"1\" "
                + "latinLnBrk=\"0\" hangingPunct=\"1\"><a:lnSpc><a:spcPct val=\"90000\"/></a:lnSpc><a:spcBef><a:spcPct val=\"0\"/>"
                + "</a:spcBef><a:buNone/><a:defRPr sz=\"3200\" b=\"1\" kern=\"1200\"><a:solidFill><a:schemeClr val=\"tx1\"/>"
                + "</a:solidFill><a:latin typeface=\"+mj-lt\"/><a:ea typeface=\"+mj-ea\"/><a:cs typeface=\"+mj-cs\"/></a:defRPr>"
                + "</a:lvl1pPr></p:titleStyle><p:bodyStyle>");
        int[] sizes = {2400, 2000, 1800, 1600, 1600, 1600, 1600, 1600, 1600};
        for (int l = 0; l < 9; l++) {
            int marL = 285750 + l * 342900;
            sb.append("<a:lvl").append(l + 1).append("pPr marL=\"").append(marL).append("\" indent=\"-285750\" algn=\"l\" "
                    + "defTabSz=\"914400\" rtl=\"0\" eaLnBrk=\"1\" latinLnBrk=\"0\" hangingPunct=\"1\"><a:lnSpc><a:spcPct val=\"100000\"/>"
                    + "</a:lnSpc><a:spcBef><a:spcPts val=\"600\"/></a:spcBef><a:buClr><a:schemeClr val=\"accent1\"/></a:buClr>"
                    + "<a:buFont typeface=\"Arial\"/><a:buChar char=\"\u2022\"/><a:defRPr sz=\"").append(sizes[l])
                    .append("\" kern=\"1200\"><a:solidFill><a:schemeClr val=\"tx1\"/></a:solidFill><a:latin typeface=\"+mn-lt\"/>"
                            + "<a:ea typeface=\"+mn-ea\"/><a:cs typeface=\"+mn-cs\"/></a:defRPr></a:lvl").append(l + 1).append("pPr>");
        }
        sb.append("</p:bodyStyle><p:otherStyle><a:defPPr><a:defRPr lang=\"en-US\"/></a:defPPr></p:otherStyle></p:txStyles></p:sldMaster>");
        return sb.toString();
    }

    static String masterRels(int layoutCount) {
        StringBuilder sb = new StringBuilder(Xml.DECL);
        sb.append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">");
        for (int i = 1; i <= layoutCount; i++) {
            sb.append("<Relationship Id=\"rId").append(i).append("\" Type=\"").append(NS_R)
                    .append("/slideLayout\" Target=\"../slideLayouts/slideLayout").append(i).append(".xml\"/>");
        }
        sb.append("<Relationship Id=\"rId").append(layoutCount + 1).append("\" Type=\"").append(NS_R)
                .append("/theme\" Target=\"../theme/theme1.xml\"/></Relationships>");
        return sb.toString();
    }

    static String layoutRels() {
        return Xml.DECL + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"" + NS_R + "/slideMaster\" Target=\"../slideMasters/slideMaster1.xml\"/></Relationships>";
    }

    static final String[] LAYOUT_NAMES = {"Title", "Section", "Title and Content", "Title Only", "Blank"};
    static final int L_TITLE = 1, L_SECTION = 2, L_CONTENT = 3, L_TITLE_ONLY = 4, L_BLANK = 5;

    static String layout(int which, String accent) {
        String bg = "";
        String type;
        String shapes;
        switch (which) {
            case L_TITLE:
                type = "title";
                bg = "<p:bg><p:bgPr><a:solidFill><a:srgbClr val=\"0E1116\"/></a:solidFill><a:effectLst/></p:bgPr></p:bg>";
                shapes = ph(2, "Title 1", "type=\"ctrTitle\"", xfrm(MARGIN_X, 2011680L, CONTENT_W, 1645920L), bodyPr("b", true),
                        "<a:lstStyle><a:lvl1pPr algn=\"l\"><a:defRPr sz=\"4800\" b=\"1\"><a:solidFill><a:srgbClr val=\"FFFFFF\"/></a:solidFill></a:defRPr></a:lvl1pPr></a:lstStyle>",
                        sampleParagraph("Click to edit Master title style"))
                        + ph(3, "Subtitle 2", "type=\"subTitle\" idx=\"1\"", xfrm(MARGIN_X, 3840480L, CONTENT_W, 1371600L), bodyPr("t", true),
                        "<a:lstStyle><a:lvl1pPr marL=\"0\" indent=\"0\" algn=\"l\"><a:buNone/><a:defRPr sz=\"2400\"><a:solidFill><a:srgbClr val=\"B8C0CC\"/></a:solidFill></a:defRPr></a:lvl1pPr></a:lstStyle>",
                        sampleParagraph("Click to edit Master subtitle style"));
                break;
            case L_SECTION:
                type = "secHead";
                bg = "<p:bg><p:bgPr><a:solidFill><a:srgbClr val=\"" + accent + "\"/></a:solidFill><a:effectLst/></p:bgPr></p:bg>";
                shapes = ph(2, "Title 1", "type=\"title\"", xfrm(MARGIN_X, 2286000L, CONTENT_W, 1371600L), bodyPr("b", true),
                        "<a:lstStyle><a:lvl1pPr algn=\"l\"><a:defRPr sz=\"4000\" b=\"1\"><a:solidFill><a:srgbClr val=\"FFFFFF\"/></a:solidFill></a:defRPr></a:lvl1pPr></a:lstStyle>",
                        sampleParagraph("Click to edit Master title style"))
                        + ph(3, "Text Placeholder 2", "type=\"body\" idx=\"1\"", xfrm(MARGIN_X, 3840480L, CONTENT_W, 1005840L), bodyPr("t", true),
                        "<a:lstStyle><a:lvl1pPr marL=\"0\" indent=\"0\"><a:buNone/><a:defRPr sz=\"2200\"><a:solidFill><a:srgbClr val=\"FFFFFF\"/></a:solidFill></a:defRPr></a:lvl1pPr></a:lstStyle>",
                        sampleParagraph("Click to edit Master text styles"));
                break;
            case L_CONTENT:
                type = "obj";
                shapes = ph(2, "Title 1", "type=\"title\"", "", "<a:bodyPr/>", "<a:lstStyle/>",
                        sampleParagraph("Click to edit Master title style"))
                        + ph(3, "Content Placeholder 2", "idx=\"1\"", "", "<a:bodyPr/>", "<a:lstStyle/>",
                        sampleParagraph("Click to edit Master text styles"))
                        + slideNumberSp(4, false);
                break;
            case L_TITLE_ONLY:
                type = "titleOnly";
                shapes = ph(2, "Title 1", "type=\"title\"", "", "<a:bodyPr/>", "<a:lstStyle/>",
                        sampleParagraph("Click to edit Master title style"))
                        + slideNumberSp(3, false);
                break;
            default:
                type = "blank";
                shapes = "";
                break;
        }
        return Xml.DECL + "<p:sldLayout " + NS_ALL + " type=\"" + type + "\" preserve=\"1\"><p:cSld name=\"" + LAYOUT_NAMES[which - 1]
                + "\">" + bg + "<p:spTree>" + GROUP_HEAD + shapes + "</p:spTree></p:cSld>"
                + "<p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr></p:sldLayout>";
    }

    static String notesMaster() {
        StringBuilder sb = new StringBuilder(Xml.DECL);
        sb.append("<p:notesMaster ").append(NS_ALL).append("><p:cSld><p:bg><p:bgRef idx=\"1001\"><a:schemeClr val=\"bg1\"/></p:bgRef></p:bg><p:spTree>")
                .append(GROUP_HEAD);
        sb.append("<p:sp><p:nvSpPr><p:cNvPr id=\"2\" name=\"Slide Image Placeholder 1\"/><p:cNvSpPr><a:spLocks noGrp=\"1\" noRot=\"1\" noChangeAspect=\"1\"/>"
                + "</p:cNvSpPr><p:nvPr><p:ph type=\"sldImg\" idx=\"2\"/></p:nvPr></p:nvSpPr><p:spPr><a:xfrm><a:off x=\"685800\" y=\"1143000\"/>"
                + "<a:ext cx=\"5486400\" cy=\"3086100\"/></a:xfrm><a:prstGeom prst=\"rect\"><a:avLst/></a:prstGeom>"
                + "<a:noFill/><a:ln w=\"12700\"><a:solidFill><a:prstClr val=\"black\"/></a:solidFill></a:ln></p:spPr></p:sp>");
        sb.append("<p:sp><p:nvSpPr><p:cNvPr id=\"3\" name=\"Notes Placeholder 2\"/><p:cNvSpPr><a:spLocks noGrp=\"1\"/></p:cNvSpPr>"
                + "<p:nvPr><p:ph type=\"body\" sz=\"quarter\" idx=\"3\"/></p:nvPr></p:nvSpPr><p:spPr><a:xfrm><a:off x=\"685800\" y=\"4400550\"/>"
                + "<a:ext cx=\"5486400\" cy=\"3600450\"/></a:xfrm><a:prstGeom prst=\"rect\"><a:avLst/></a:prstGeom></p:spPr>"
                + "<p:txBody><a:bodyPr vert=\"horz\" lIns=\"91440\" tIns=\"45720\" rIns=\"91440\" bIns=\"45720\" rtlCol=\"0\"/><a:lstStyle/>"
                + "<a:p><a:pPr lvl=\"0\"/><a:r><a:rPr lang=\"en-US\"/><a:t>Click to edit Master text styles</a:t></a:r></a:p></p:txBody></p:sp>");
        sb.append("</p:spTree></p:cSld><p:clrMap bg1=\"lt1\" tx1=\"dk1\" bg2=\"lt2\" tx2=\"dk2\" accent1=\"accent1\" accent2=\"accent2\" "
                + "accent3=\"accent3\" accent4=\"accent4\" accent5=\"accent5\" accent6=\"accent6\" hlink=\"hlink\" folHlink=\"folHlink\"/>"
                + "<p:notesStyle><a:lvl1pPr marL=\"0\" algn=\"l\" defTabSz=\"914400\" rtl=\"0\" eaLnBrk=\"1\" latinLnBrk=\"0\" hangingPunct=\"1\">"
                + "<a:defRPr sz=\"1200\" kern=\"1200\"><a:solidFill><a:schemeClr val=\"tx1\"/></a:solidFill><a:latin typeface=\"+mn-lt\"/>"
                + "<a:ea typeface=\"+mn-ea\"/><a:cs typeface=\"+mn-cs\"/></a:defRPr></a:lvl1pPr></p:notesStyle></p:notesMaster>");
        return sb.toString();
    }

    static String notesSlide(String text) {
        StringBuilder paras = new StringBuilder();
        for (String line : text.split("\n", -1)) {
            paras.append("<a:p><a:r><a:rPr lang=\"en-US\"/><a:t>").append(Xml.esc(line)).append("</a:t></a:r></a:p>");
        }
        return Xml.DECL + "<p:notes " + NS_ALL + "><p:cSld><p:spTree>" + GROUP_HEAD
                + "<p:sp><p:nvSpPr><p:cNvPr id=\"2\" name=\"Slide Image Placeholder 1\"/><p:cNvSpPr><a:spLocks noGrp=\"1\" noRot=\"1\" noChangeAspect=\"1\"/>"
                + "</p:cNvSpPr><p:nvPr><p:ph type=\"sldImg\"/></p:nvPr></p:nvSpPr><p:spPr/></p:sp>"
                + "<p:sp><p:nvSpPr><p:cNvPr id=\"3\" name=\"Notes Placeholder 2\"/><p:cNvSpPr><a:spLocks noGrp=\"1\"/></p:cNvSpPr>"
                + "<p:nvPr><p:ph type=\"body\" idx=\"1\"/></p:nvPr></p:nvSpPr><p:spPr/><p:txBody><a:bodyPr/><a:lstStyle/>" + paras
                + "</p:txBody></p:sp></p:spTree></p:cSld><p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr></p:notes>";
    }
}
