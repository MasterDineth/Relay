package app.relay.chat.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.LinearLayout;
import app.relay.chat.core.docs.FileBlocks;
import app.relay.chat.data.Att;
import java.util.ArrayList;
import java.util.List;

/**
 * Pure parsing and segmentation of assistant answers into markdown text, code blocks, and file cards.
 * Tested by MessageSegmentsTest and consumed by ChatViewModel.
 */
public class MessageContentView extends LinearLayout {
    public static final int MD = 0, CODE = 1, FILE = 2;

    public static final class Seg {
        public int type;
        public String text = "";
        public String lang = "";
        public boolean closed = true;
        public String fileName = "";
        public Att att;
    }

    public MessageContentView(Context c) {
        this(c, null);
    }

    public MessageContentView(Context c, AttributeSet a) {
        super(c, a);
        setOrientation(VERTICAL);
    }

    // ------------------------------------------------------------------ segmentation (pure, unit tested)

    public static List<Seg> segments(String raw, List<Att> atts) {
        List<Seg> out = new ArrayList<>();
        List<Att> generated = new ArrayList<>();
        if (atts != null) {
            for (Att a : atts) {
                if (Att.FILE.equals(a.kind)) generated.add(a);
            }
        }
        int next = 0;
        for (FileBlocks.Part p : FileBlocks.parse(raw == null ? "" : raw)) {
            if (p.isFile) {
                Seg s = new Seg();
                s.type = FILE;
                s.fileName = p.name;
                s.closed = p.closed;
                if (p.closed && next < generated.size()) s.att = generated.get(next++);
                out.add(s);
            } else {
                splitText(p.text, out);
            }
        }
        while (next < generated.size()) {
            Att a = generated.get(next++);
            Seg s = new Seg();
            s.type = FILE;
            s.fileName = a.name;
            s.att = a;
            out.add(s);
        }
        return out;
    }

    /** Splits plain answer text into markdown and fenced-code segments. */
    private static void splitText(String text, List<Seg> out) {
        String[] lines = text.split("\n", -1);
        StringBuilder md = new StringBuilder();
        StringBuilder code = new StringBuilder();
        boolean inCode = false;
        String lang = "";
        String fence = "";
        for (String line : lines) {
            String t = line.trim();
            if (!inCode) {
                int ticks = leading(t, '`');
                if (ticks >= 3 && !t.substring(ticks).contains("`")) {
                    flushMd(md, out);
                    inCode = true;
                    fence = t.substring(0, ticks);
                    lang = t.substring(ticks).trim();
                    code.setLength(0);
                } else {
                    md.append(line).append('\n');
                }
            } else {
                int ticks = leading(t, '`');
                if (ticks >= fence.length() && t.substring(ticks).trim().isEmpty()) {
                    flushCode(code, lang, true, out);
                    inCode = false;
                } else {
                    code.append(line).append('\n');
                }
            }
        }
        if (inCode) flushCode(code, lang, false, out);
        else flushMd(md, out);
    }

    private static int leading(String s, char c) {
        int k = 0;
        while (k < s.length() && s.charAt(k) == c) k++;
        return k;
    }

    private static void flushMd(StringBuilder md, List<Seg> out) {
        String t = md.toString().trim();
        md.setLength(0);
        if (t.isEmpty()) return;
        Seg s = new Seg();
        s.type = MD;
        s.text = t;
        out.add(s);
    }

    private static void flushCode(StringBuilder code, String lang, boolean closed, List<Seg> out) {
        String t = code.toString();
        if (t.endsWith("\n")) t = t.substring(0, t.length() - 1);
        code.setLength(0);
        Seg s = new Seg();
        s.type = CODE;
        s.lang = lang;
        s.text = t;
        s.closed = closed;
        out.add(s);
    }
}
