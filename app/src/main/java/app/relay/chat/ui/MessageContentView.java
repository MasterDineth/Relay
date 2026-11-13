package app.relay.chat.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import app.relay.chat.R;
import app.relay.chat.core.docs.FileBlocks;
import app.relay.chat.data.Att;
import java.util.ArrayList;
import java.util.List;

/**
 * Renders one assistant answer as a stack of text, code blocks and file cards. While the answer streams it
 * reuses existing child views so only the last segment changes (no flicker, no relayout of earlier text).
 */
public final class MessageContentView extends LinearLayout {
    static final int MD = 0, CODE = 1, FILE = 2;

    static final class Seg {
        int type;
        String text = "";
        String lang = "";
        boolean closed = true;
        String fileName = "";
        Att att;
    }

    public MessageContentView(Context c) {
        this(c, null);
    }

    public MessageContentView(Context c, AttributeSet a) {
        super(c, a);
        setOrientation(VERTICAL);
    }

    // ------------------------------------------------------------------ segmentation (pure, unit tested)

    static List<Seg> segments(String raw, List<Att> atts) {
        List<Seg> out = new ArrayList<>();
        List<Att> generated = new ArrayList<>();
        for (Att a : atts) if (Att.FILE.equals(a.kind)) generated.add(a);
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

    // ------------------------------------------------------------------ binding

    public void bind(String raw, List<Att> atts, FileCardView.Actions actions) {
        List<Seg> segs = segments(raw, atts);
        for (int i = 0; i < segs.size(); i++) {
            Seg s = segs.get(i);
            View existing = i < getChildCount() ? getChildAt(i) : null;
            View view = reuse(existing, s);
            if (view != existing) {
                if (existing != null) removeViewAt(i);
                addView(view, i, params(s, i == 0));
            }
            fill(view, s, actions);
        }
        while (getChildCount() > segs.size()) removeViewAt(getChildCount() - 1);
    }

    private View reuse(View existing, Seg s) {
        if (existing != null) {
            Object kind = existing.getTag(R.id.tag_kind);
            if (kind instanceof Integer && (Integer) kind == s.type) return existing;
        }
        View v;
        if (s.type == CODE) v = new CodeBlockView(getContext());
        else if (s.type == FILE) v = new FileCardView(getContext());
        else v = newText();
        v.setTag(R.id.tag_kind, s.type);
        return v;
    }

    private TextView newText() {
        TextView tv = new TextView(getContext());
        tv.setTextColor(getContext().getColor(R.color.ink));
        tv.setTextSize(16f);
        tv.setLineSpacing(0f, 1.22f);
        tv.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        tv.setLinkTextColor(Ui.accent(getContext()));
        return tv;
    }

    private LinearLayout.LayoutParams params(Seg s, boolean first) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = first ? 0 : Ui.dp(this, s.type == MD ? 6 : 10);
        if (s.type != MD) lp.bottomMargin = Ui.dp(this, 4);
        return lp;
    }

    private void fill(View v, Seg s, FileCardView.Actions actions) {
        if (s.type == MD) {
            TextView tv = (TextView) v;
            Object last = tv.getTag(R.id.tag_text);
            if (!s.text.equals(last)) {
                MarkdownRenderer.bind(tv, s.text);
                tv.setTag(R.id.tag_text, s.text);
            }
        } else if (s.type == CODE) {
            ((CodeBlockView) v).bind(s.lang, s.text, s.closed);
        } else {
            FileCardView card = (FileCardView) v;
            if (s.att != null && !s.att.path.isEmpty()) card.bindReady(s.att, actions);
            else if (s.att != null) card.bindFailed(s.fileName, s.att.summary);
            else if (s.closed) card.bindWriting(s.fileName);
            else card.bindWriting(s.fileName);
        }
    }
}
