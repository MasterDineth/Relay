package app.relay.chat.engine;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.text.Layout;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StrikethroughSpan;
import android.text.style.StyleSpan;
import android.text.style.TypefaceSpan;
import android.text.style.UnderlineSpan;
import app.relay.chat.core.docs.DocStyle;
import app.relay.chat.core.docs.Docs;
import app.relay.chat.core.md.Md;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

/**
 * Markdown to PDF with Android's own PdfDocument and StaticLayout: vector text, real pagination, page numbers.
 * Needs no library and works offline.
 */
public final class PdfExporter implements Docs.PdfRenderer {
    private static final float MARGIN = 56f;
    private static final float BODY = 11f;

    @Override
    public byte[] render(String markdown, DocStyle style) throws IOException {
        Renderer r = new Renderer(style == null ? new DocStyle() : style);
        r.run(Md.parse(markdown == null ? "" : markdown));
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        r.doc.writeTo(bos);
        r.doc.close();
        return bos.toByteArray();
    }

    private static final class Renderer {
        final DocStyle st;
        final PdfDocument doc = new PdfDocument();
        final float pageW, pageH, contentW, bottom;
        final int accent;
        PdfDocument.Page page;
        Canvas canvas;
        float y;
        int pageNo;

        Renderer(DocStyle st) {
            this.st = st;
            pageW = st.letter ? 612f : 595f;
            pageH = st.letter ? 792f : 842f;
            contentW = pageW - 2 * MARGIN;
            bottom = pageH - MARGIN;
            int a;
            try {
                a = Color.parseColor("#" + st.accent);
            } catch (IllegalArgumentException e) {
                a = Color.parseColor("#2B59FF");
            }
            accent = a;
        }

        // ------------------------------------------------------------ pages

        void newPage() {
            finishPage();
            pageNo++;
            page = doc.startPage(new PdfDocument.PageInfo.Builder((int) pageW, (int) pageH, pageNo).create());
            canvas = page.getCanvas();
            y = MARGIN;
        }

        void finishPage() {
            if (page == null) return;
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(Color.parseColor("#7A8494"));
            p.setTextSize(9f);
            p.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(String.valueOf(pageNo), pageW / 2f, pageH - 28f, p);
            doc.finishPage(page);
            page = null;
        }

        void ensure(float h) {
            if (page == null || y + h > bottom) newPage();
        }

        void run(List<Md.Block> blocks) {
            newPage();
            boolean first = true;
            for (Md.Block b : blocks) {
                block(b, 0f, first, 0);
                first = false;
            }
            finishPage();
        }

        // ------------------------------------------------------------ blocks

        void block(Md.Block b, float indent, boolean first, int quoteDepth) {
            if (b instanceof Md.Heading) {
                Md.Heading h = (Md.Heading) b;
                float size = first && h.level == 1 ? 26f : h.level == 1 ? 20f : h.level == 2 ? 16f : h.level == 3 ? 13.5f : 12f;
                int color = h.level == 2 ? accent : Color.parseColor("#0E1116");
                if (y > MARGIN) y += h.level <= 2 ? 10f : 6f;
                CharSequence text = spans(h.runs, size, true, color);
                StaticLayout l = layout(text, size, true, contentW - indent, color);
                ensure(Math.min(l.getHeight() + 40f, 140f));
                drawLayout(l, MARGIN + indent, null);
                if (h.level == 1) {
                    Paint rule = new Paint();
                    rule.setColor(Color.parseColor("#E3E6EC"));
                    rule.setStrokeWidth(1f);
                    canvas.drawLine(MARGIN + indent, y + 2f, MARGIN + contentW, y + 2f, rule);
                    y += 6f;
                }
                y += 6f;
            } else if (b instanceof Md.Para) {
                CharSequence text = spans(((Md.Para) b).runs, BODY, false, Color.parseColor("#1B2027"));
                StaticLayout l = layout(text, BODY, false, contentW - indent - quoteDepth * 14f, Color.parseColor("#1B2027"));
                drawLayout(l, MARGIN + indent + quoteDepth * 14f, quoteDepth > 0 ? Integer.valueOf(accent) : null);
                y += 7f;
            } else if (b instanceof Md.Code) {
                code((Md.Code) b, indent);
            } else if (b instanceof Md.Quote) {
                for (Md.Block c : ((Md.Quote) b).blocks) block(c, indent, false, quoteDepth + 1);
            } else if (b instanceof Md.Rule) {
                ensure(14f);
                Paint rule = new Paint();
                rule.setColor(Color.parseColor("#C8CDD6"));
                rule.setStrokeWidth(1f);
                canvas.drawLine(MARGIN + indent, y + 6f, MARGIN + contentW, y + 6f, rule);
                y += 14f;
            } else if (b instanceof Md.ListBlock) {
                list((Md.ListBlock) b, indent);
            } else if (b instanceof Md.Table) {
                table((Md.Table) b, indent);
            }
        }

        void list(Md.ListBlock l, float indent) {
            int n = l.start;
            for (Md.Item it : l.items) {
                String marker = it.checked != null ? (it.checked ? "\u2611" : "\u2610") : l.ordered ? (n + ".") : "\u2022";
                boolean firstPara = true;
                for (Md.Block b : it.blocks) {
                    if (b instanceof Md.Para && firstPara) {
                        firstPara = false;
                        float markerW = 20f;
                        CharSequence text = spans(((Md.Para) b).runs, BODY, false, Color.parseColor("#1B2027"));
                        StaticLayout sl = layout(text, BODY, false, contentW - indent - markerW, Color.parseColor("#1B2027"));
                        ensure(Math.min(sl.getHeight(), 60f));
                        float markerY = y;
                        TextPaint mp = paint(BODY, false, accent);
                        canvas.drawText(marker, MARGIN + indent + 2f, markerY + (-mp.ascent()), mp);
                        drawLayout(sl, MARGIN + indent + markerW, null);
                        y += 3f;
                    } else if (b instanceof Md.ListBlock) {
                        list((Md.ListBlock) b, indent + 20f);
                    } else {
                        block(b, indent + 20f, false, 0);
                    }
                }
                n++;
            }
            y += 4f;
        }

        void code(Md.Code c, float indent) {
            TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            tp.setTypeface(Typeface.MONOSPACE);
            tp.setTextSize(9.5f);
            tp.setColor(Color.parseColor("#1B2027"));
            float w = contentW - indent - 20f;
            StaticLayout l = StaticLayout.Builder.obtain(c.text.isEmpty() ? " " : c.text, 0, Math.max(1, c.text.length()), tp, (int) w)
                    .setLineSpacing(1.5f, 1f).setIncludePad(false).build();
            Paint bg = new Paint();
            bg.setColor(Color.parseColor("#F3F5F8"));
            Paint bar = new Paint();
            bar.setColor(accent);
            int line = 0;
            int lines = l.getLineCount();
            y += 2f;
            while (line < lines) {
                float room = bottom - y - 12f;
                if (room < 30f) {
                    newPage();
                    room = bottom - y - 12f;
                }
                int last = line;
                while (last + 1 < lines && l.getLineBottom(last + 1) - l.getLineTop(line) <= room) last++;
                float top = l.getLineTop(line);
                float h = l.getLineBottom(last) - top;
                canvas.drawRect(MARGIN + indent, y, MARGIN + contentW, y + h + 10f, bg);
                canvas.drawRect(MARGIN + indent, y, MARGIN + indent + 2.5f, y + h + 10f, bar);
                canvas.save();
                canvas.translate(MARGIN + indent + 10f, y + 5f - top);
                canvas.clipRect(0f, top, w + 4f, top + h);
                l.draw(canvas);
                canvas.restore();
                y += h + 10f;
                line = last + 1;
                if (line < lines) newPage();
            }
            y += 8f;
        }

        void table(Md.Table t, float indent) {
            int cols = t.columns();
            if (cols == 0) return;
            float total = contentW - indent;
            float[] weight = new float[cols];
            for (int c = 0; c < cols; c++) weight[c] = Math.max(6, Math.min(40, Md.plain(t.header.get(c)).length()));
            for (List<List<Md.Run>> row : t.rows) {
                for (int c = 0; c < cols && c < row.size(); c++) {
                    weight[c] = Math.max(weight[c], Math.max(6, Math.min(40, Md.plain(row.get(c)).length())));
                }
            }
            float sum = 0;
            for (float w : weight) sum += w;
            float[] width = new float[cols];
            for (int c = 0; c < cols; c++) width[c] = total * weight[c] / sum;
            tableRow(t, t.header, width, indent, true);
            for (List<List<Md.Run>> row : t.rows) tableRow(t, row, width, indent, false);
            y += 8f;
        }

        void tableRow(Md.Table t, List<List<Md.Run>> cells, float[] width, float indent, boolean header) {
            int cols = width.length;
            StaticLayout[] ls = new StaticLayout[cols];
            float h = 0;
            for (int c = 0; c < cols; c++) {
                List<Md.Run> runs = c < cells.size() ? cells.get(c) : java.util.Collections.<Md.Run>emptyList();
                CharSequence text = spans(runs, 9.5f, header, Color.parseColor("#1B2027"));
                int a = c < t.align.length ? t.align[c] : 0;
                ls[c] = StaticLayout.Builder.obtain(text, 0, text.length(), paint(9.5f, header, Color.parseColor("#1B2027")), (int) (width[c] - 10f))
                        .setAlignment(a == 2 ? Layout.Alignment.ALIGN_CENTER : a == 3 ? Layout.Alignment.ALIGN_OPPOSITE : Layout.Alignment.ALIGN_NORMAL)
                        .setIncludePad(false).build();
                h = Math.max(h, ls[c].getHeight());
            }
            h += 8f;
            if (page == null || y + h > bottom) {
                newPage();
            }
            Paint line = new Paint();
            line.setColor(Color.parseColor("#D0D5DD"));
            line.setStrokeWidth(0.7f);
            if (header) {
                Paint fill = new Paint();
                fill.setColor(Color.parseColor("#EEF1F6"));
                canvas.drawRect(MARGIN + indent, y, MARGIN + contentW, y + h, fill);
            }
            float x = MARGIN + indent;
            for (int c = 0; c < cols; c++) {
                canvas.save();
                canvas.translate(x + 5f, y + 4f);
                ls[c].draw(canvas);
                canvas.restore();
                x += width[c];
            }
            canvas.drawLine(MARGIN + indent, y + h, MARGIN + contentW, y + h, line);
            y += h;
        }

        // ------------------------------------------------------------ text helpers

        TextPaint paint(float size, boolean bold, int color) {
            TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            tp.setTextSize(size);
            tp.setColor(color);
            tp.setTypeface(bold ? Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) : Typeface.SANS_SERIF);
            return tp;
        }

        StaticLayout layout(CharSequence text, float size, boolean bold, float width, int color) {
            CharSequence t = text.length() == 0 ? " " : text;
            return StaticLayout.Builder.obtain(t, 0, t.length(), paint(size, bold, color), (int) Math.max(40f, width))
                    .setLineSpacing(0f, 1.18f).setIncludePad(false).build();
        }

        CharSequence spans(List<Md.Run> runs, float size, boolean allBold, int color) {
            SpannableStringBuilder sb = new SpannableStringBuilder();
            for (Md.Run r : runs) {
                if (r.isBreak()) {
                    sb.append('\n');
                    continue;
                }
                int s = sb.length();
                sb.append(r.text.replace("\n", " "));
                int e = sb.length();
                if (e == s) continue;
                int flags = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE;
                boolean bold = allBold || r.bold;
                if (bold && r.italic) sb.setSpan(new StyleSpan(Typeface.BOLD_ITALIC), s, e, flags);
                else if (bold) sb.setSpan(new StyleSpan(Typeface.BOLD), s, e, flags);
                else if (r.italic) sb.setSpan(new StyleSpan(Typeface.ITALIC), s, e, flags);
                if (r.code) {
                    sb.setSpan(new TypefaceSpan("monospace"), s, e, flags);
                    sb.setSpan(new RelativeSizeSpan(0.92f), s, e, flags);
                    sb.setSpan(new BackgroundColorSpan(Color.parseColor("#EEF1F6")), s, e, flags);
                }
                if (r.strike) sb.setSpan(new StrikethroughSpan(), s, e, flags);
                if (r.link != null) {
                    sb.setSpan(new ForegroundColorSpan(accent), s, e, flags);
                    sb.setSpan(new UnderlineSpan(), s, e, flags);
                }
            }
            return sb;
        }

        /** Draws a layout at the current y, flowing onto new pages line by line when it does not fit. */
        void drawLayout(StaticLayout l, float x, Integer sideBar) {
            int line = 0;
            int lines = l.getLineCount();
            while (line < lines) {
                float room = bottom - y;
                if (room < l.getLineBottom(line) - l.getLineTop(line)) {
                    newPage();
                    room = bottom - y;
                }
                int last = line;
                while (last + 1 < lines && l.getLineBottom(last + 1) - l.getLineTop(line) <= room) last++;
                float top = l.getLineTop(line);
                float h = l.getLineBottom(last) - top;
                if (sideBar != null) {
                    Paint bar = new Paint();
                    bar.setColor(sideBar);
                    canvas.drawRect(x - 10f, y, x - 7.5f, y + h, bar);
                }
                canvas.save();
                canvas.translate(x, y - top);
                canvas.clipRect(0f, top, l.getWidth() + 2f, top + h);
                l.draw(canvas);
                canvas.restore();
                y += h;
                line = last + 1;
                if (line < lines) newPage();
            }
        }
    }
}
