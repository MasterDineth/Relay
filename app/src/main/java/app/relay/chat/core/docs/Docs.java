package app.relay.chat.core.docs;

import app.relay.chat.core.md.Md;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

/** Turns Markdown (or raw text) into file bytes for a requested file name. Pure Java except PDF, which is injected. */
public final class Docs {
    private Docs() {}

    /** Implemented on Android with android.graphics.pdf.PdfDocument. */
    public interface PdfRenderer {
        byte[] render(String markdown, DocStyle style) throws Exception;
    }

    public static final class Out {
        public final String fileName;
        public final String mime;
        public final byte[] bytes;
        public final String summary;

        Out(String fileName, String mime, byte[] bytes, String summary) {
            this.fileName = fileName;
            this.mime = mime;
            this.bytes = bytes;
            this.summary = summary;
        }
    }

    public static Out create(String name, String type, String content, DocStyle style, PdfRenderer pdf) throws Exception {
        String fileName = FileNames.sanitize(name, type);
        String ext = FileNames.extension(fileName);
        DocStyle st = style == null ? new DocStyle() : style;
        String src = content == null ? "" : content;
        switch (ext) {
            case "docx":
                return new Out(fileName, mime(ext), DocxWriter.build(src, st), "Word document");
            case "pptx": {
                int n = PptxWriter.countSlides(src);
                return new Out(fileName, mime(ext), PptxWriter.build(src, st), n + (n == 1 ? " slide" : " slides"));
            }
            case "xlsx": {
                int n = XlsxWriter.countSheets(src);
                return new Out(fileName, mime(ext), XlsxWriter.build(src, st), n + (n == 1 ? " sheet" : " sheets"));
            }
            case "pdf": {
                if (pdf == null) throw new UnsupportedOperationException("PDF export is not available here");
                return new Out(fileName, mime(ext), pdf.render(src, st), "PDF document");
            }
            case "csv":
            case "tsv": {
                String text = toDelimited(src, ext.equals("tsv") ? '\t' : ',');
                return new Out(fileName, mime(ext), text.getBytes(StandardCharsets.UTF_8), ext.toUpperCase(Locale.ROOT) + " file");
            }
            default:
                return new Out(fileName, mime(ext), src.getBytes(StandardCharsets.UTF_8), ext.toUpperCase(Locale.ROOT) + " file");
        }
    }

    public static String mime(String ext) {
        switch (ext) {
            case "docx":
                return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "pptx":
                return "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            case "xlsx":
                return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "pdf":
                return "application/pdf";
            case "csv":
                return "text/csv";
            case "tsv":
                return "text/tab-separated-values";
            case "json":
                return "application/json";
            case "html":
            case "htm":
                return "text/html";
            case "xml":
                return "application/xml";
            case "md":
                return "text/markdown";
            default:
                return "text/plain";
        }
    }

    /** If the source contains a Markdown table, emit it as delimited text; otherwise return the source unchanged. */
    static String toDelimited(String src, char delim) {
        List<Md.Block> blocks = Md.parse(src);
        StringBuilder sb = new StringBuilder();
        boolean found = false;
        for (Md.Block b : blocks) {
            if (!(b instanceof Md.Table)) continue;
            Md.Table t = (Md.Table) b;
            if (found) sb.append('\n');
            found = true;
            appendRow(sb, t.header, delim);
            for (List<List<Md.Run>> r : t.rows) appendRow(sb, r, delim);
        }
        return found ? sb.toString() : src;
    }

    private static void appendRow(StringBuilder sb, List<List<Md.Run>> cells, char delim) {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) sb.append(delim);
            String v = Md.plain(cells.get(i));
            boolean quote = v.indexOf(delim) >= 0 || v.indexOf('"') >= 0 || v.indexOf('\n') >= 0;
            if (quote) sb.append('"').append(v.replace("\"", "\"\"")).append('"');
            else sb.append(v);
        }
        sb.append('\n');
    }
}
