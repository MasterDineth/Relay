package app.relay.chat.core.chat;

import app.relay.chat.core.docs.FileBlocks;
import app.relay.chat.core.md.Md;
import java.util.List;

/** Markdown to text a speech engine (or a clipboard) can use: no symbols, code blocks summarised. */
public final class PlainText {
    private PlainText() {}

    public static String speakable(String markdown) {
        String text = FileBlocks.textOnly(markdown == null ? "" : markdown);
        StringBuilder sb = new StringBuilder();
        for (Md.Block b : Md.parse(text)) append(b, sb, 0);
        return sb.toString().replaceAll("\\n{3,}", "\n\n").trim();
    }

    private static void append(Md.Block b, StringBuilder sb, int depth) {
        if (b instanceof Md.Heading) {
            sb.append(Md.plain(((Md.Heading) b).runs)).append(".\n\n");
        } else if (b instanceof Md.Para) {
            sb.append(Md.plain(((Md.Para) b).runs)).append("\n\n");
        } else if (b instanceof Md.Code) {
            sb.append("Code block omitted.\n\n");
        } else if (b instanceof Md.Quote) {
            for (Md.Block c : ((Md.Quote) b).blocks) append(c, sb, depth);
        } else if (b instanceof Md.ListBlock) {
            Md.ListBlock l = (Md.ListBlock) b;
            int n = l.start;
            for (Md.Item it : l.items) {
                StringBuilder inner = new StringBuilder();
                for (Md.Block c : it.blocks) append(c, inner, depth + 1);
                String line = inner.toString().trim().replace("\n\n", ". ").replace("\n", " ");
                sb.append(l.ordered ? (n + ". ") : "").append(line).append(line.endsWith(".") ? "" : ".").append('\n');
                n++;
            }
            sb.append('\n');
        } else if (b instanceof Md.Table) {
            Md.Table t = (Md.Table) b;
            sb.append("Table: ");
            appendRow(sb, t.header);
            for (List<List<Md.Run>> r : t.rows) appendRow(sb, r);
            sb.append('\n');
        }
    }

    private static void appendRow(StringBuilder sb, List<List<Md.Run>> cells) {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(Md.plain(cells.get(i)));
        }
        sb.append(". ");
    }
}
