package app.relay.chat.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.text.method.LinkMovementMethod;
import android.widget.TextView;
import app.relay.chat.R;
import io.noties.markwon.AbstractMarkwonPlugin;
import io.noties.markwon.Markwon;
import io.noties.markwon.core.MarkwonTheme;
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin;
import io.noties.markwon.ext.tables.TablePlugin;
import io.noties.markwon.ext.tasklist.TaskListPlugin;
import io.noties.markwon.linkify.LinkifyPlugin;

/** Markdown to styled text for chat bubbles, themed from the app colours (rebuilt when the theme changes). */
public final class MarkdownRenderer {
    private MarkdownRenderer() {}

    private static Markwon cached;
    private static String cachedKey = "";

    public static Markwon get(Context c) {
        final int ink = c.getColor(R.color.ink);
        final int accent = Ui.accent(c);
        final int codeBg = c.getColor(R.color.code_bg);
        final int line = c.getColor(R.color.line);
        String key = ink + ":" + accent;
        if (cached != null && key.equals(cachedKey)) return cached;
        cached = Markwon.builder(c.getApplicationContext())
                .usePlugin(new AbstractMarkwonPlugin() {
                    @Override
                    public void configureTheme(MarkwonTheme.Builder b) {
                        b.linkColor(accent).isLinkUnderlined(true).codeTextColor(ink).codeBackgroundColor(codeBg)
                                .codeTypeface(Typeface.MONOSPACE).blockQuoteColor(accent).thematicBreakColor(line)
                                .headingBreakHeight(0).headingTextSizeMultipliers(new float[]{1.45f, 1.28f, 1.14f, 1.05f, 1f, 0.9f});
                    }
                })
                .usePlugin(StrikethroughPlugin.create())
                .usePlugin(TablePlugin.create(c.getApplicationContext()))
                .usePlugin(TaskListPlugin.create(c.getApplicationContext()))
                .usePlugin(LinkifyPlugin.create())
                .build();
        cachedKey = key;
        return cached;
    }

    public static void bind(TextView tv, String markdown) {
        get(tv.getContext()).setMarkdown(tv, markdown);
        tv.setMovementMethod(LinkMovementMethod.getInstance());
    }
}
