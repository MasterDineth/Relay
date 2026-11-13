package app.relay.chat.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import app.relay.chat.R;
import app.relay.chat.engine.Async;

/** A fenced code block: language label, copy button and a horizontally scrolling monospace body. */
public final class CodeBlockView extends LinearLayout {
    private final TextView lang;
    private final TextView body;
    private final ImageButton copy;
    private String code = "";
    private final Runnable resetIcon;

    public CodeBlockView(Context c) {
        super(c);
        setOrientation(VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(Ui.dp(c, 14));
        bg.setColor(c.getColor(R.color.code_bg));
        setBackground(bg);
        setClipToOutline(true);

        LinearLayout head = new LinearLayout(c);
        head.setOrientation(HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(Ui.dp(c, 14), Ui.dp(c, 2), Ui.dp(c, 4), 0);
        lang = new TextView(c);
        lang.setTextSize(12f);
        lang.setTextColor(c.getColor(R.color.ink3));
        lang.setAllCaps(true);
        lang.setLetterSpacing(0.06f);
        head.addView(lang, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        copy = new ImageButton(c);
        copy.setBackgroundResource(R.drawable.bg_ripple_circle);
        copy.setImageResource(R.drawable.ic_copy);
        Ui.tint(copy, c.getColor(R.color.ink3));
        copy.setContentDescription("Copy code");
        Motion.press(copy);
        head.addView(copy, new LayoutParams(Ui.dp(c, 40), Ui.dp(c, 40)));
        addView(head, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        HorizontalScrollView scroll = new HorizontalScrollView(c);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setOverScrollMode(OVER_SCROLL_NEVER);
        body = new TextView(c);
        body.setTypeface(Typeface.MONOSPACE);
        body.setTextSize(13f);
        body.setTextColor(c.getColor(R.color.ink));
        body.setPadding(Ui.dp(c, 14), Ui.dp(c, 2), Ui.dp(c, 14), Ui.dp(c, 14));
        body.setLineSpacing(0f, 1.12f);
        scroll.addView(body);
        addView(scroll, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        resetIcon = () -> {
            copy.setImageResource(R.drawable.ic_copy);
            Ui.tint(copy, getContext().getColor(R.color.ink3));
        };
        copy.setOnClickListener((View v) -> {
            Ui.copy(getContext(), "code", code);
            Haptics.play(v, Haptics.Kind.SELECT);
            copy.setImageResource(R.drawable.ic_check);
            Ui.tint(copy, Ui.accent(getContext()));
            Async.cancel(resetIcon);
            Async.postDelayed(resetIcon, 1400);
        });
    }

    public void bind(String language, String text, boolean closed) {
        code = text;
        Ui.setText(lang, language == null || language.isEmpty() ? "code" : language);
        Ui.setText(body, text.isEmpty() ? " " : text);
        copy.setVisibility(closed ? VISIBLE : INVISIBLE);
    }
}
