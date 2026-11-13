package app.relay.chat.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import app.relay.chat.R;
import app.relay.chat.core.docs.FileNames;
import app.relay.chat.data.Att;
import java.util.Locale;

/** A generated file shown as a card: type badge, name, summary and Open / Share. */
public final class FileCardView extends LinearLayout {
    public interface Actions {
        void onOpen(Att file);

        void onShare(Att file);
    }

    private final TextView badge;
    private final TextView name;
    private final TextView sub;
    private final ProgressBar progress;
    private final ImageButton open;
    private final ImageButton share;
    private Att att;

    public FileCardView(Context c) {
        super(c);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(Ui.dp(c, 16));
        bg.setColor(c.getColor(R.color.surface));
        bg.setStroke(Ui.dp(c, 1), c.getColor(R.color.line));
        setBackground(bg);
        setPadding(Ui.dp(c, 12), Ui.dp(c, 10), Ui.dp(c, 6), Ui.dp(c, 10));

        badge = new TextView(c);
        badge.setGravity(Gravity.CENTER);
        badge.setTextColor(Color.WHITE);
        badge.setTextSize(10.5f);
        badge.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        addView(badge, new LayoutParams(Ui.dp(c, 44), Ui.dp(c, 44)));

        LinearLayout col = new LinearLayout(c);
        col.setOrientation(VERTICAL);
        col.setPadding(Ui.dp(c, 12), 0, Ui.dp(c, 6), 0);
        name = new TextView(c);
        name.setTextColor(c.getColor(R.color.ink));
        name.setTextSize(15f);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        sub = new TextView(c);
        sub.setTextColor(c.getColor(R.color.ink3));
        sub.setTextSize(12.5f);
        col.addView(name);
        col.addView(sub);
        addView(col, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        progress = new ProgressBar(c);
        progress.setIndeterminate(true);
        addView(progress, new LayoutParams(Ui.dp(c, 22), Ui.dp(c, 22)));
        ((LayoutParams) progress.getLayoutParams()).setMarginEnd(Ui.dp(c, 12));

        open = iconButton(c, R.drawable.ic_open, "Open file");
        share = iconButton(c, R.drawable.ic_share, "Share file");
        addView(open, new LayoutParams(Ui.dp(c, 44), Ui.dp(c, 44)));
        addView(share, new LayoutParams(Ui.dp(c, 44), Ui.dp(c, 44)));
    }

    private ImageButton iconButton(Context c, int icon, String desc) {
        ImageButton b = new ImageButton(c);
        b.setBackgroundResource(R.drawable.bg_ripple_circle);
        b.setImageResource(icon);
        Ui.tint(b, c.getColor(R.color.ink2));
        b.setContentDescription(desc);
        Motion.press(b);
        return b;
    }

    /** The model is still writing this file. */
    public void bindWriting(String fileName) {
        att = null;
        setBadge(FileNames.extension(fileName));
        Ui.setText(name, fileName);
        Ui.setText(sub, "Writing\u2026");
        progress.setVisibility(VISIBLE);
        open.setVisibility(GONE);
        share.setVisibility(GONE);
    }

    public void bindFailed(String fileName, String message) {
        att = null;
        setBadge(FileNames.extension(fileName));
        Ui.setText(name, fileName);
        Ui.setText(sub, message);
        progress.setVisibility(GONE);
        open.setVisibility(GONE);
        share.setVisibility(GONE);
    }

    public void bindReady(Att file, final Actions actions) {
        att = file;
        setBadge(FileNames.extension(file.name));
        Ui.setText(name, file.name);
        Ui.setText(sub, file.summary.isEmpty() ? "Ready" : file.summary);
        progress.setVisibility(GONE);
        open.setVisibility(VISIBLE);
        share.setVisibility(VISIBLE);
        open.setOnClickListener(v -> {
            Haptics.play(v, Haptics.Kind.TAP);
            if (att != null) actions.onOpen(att);
        });
        share.setOnClickListener(v -> {
            Haptics.play(v, Haptics.Kind.TAP);
            if (att != null) actions.onShare(att);
        });
        setOnClickListener((View v) -> {
            Haptics.play(v, Haptics.Kind.TAP);
            if (att != null) actions.onOpen(att);
        });
    }

    private void setBadge(String ext) {
        int color;
        switch (ext) {
            case "docx":
                color = 0xFF2B579A;
                break;
            case "pptx":
                color = 0xFFD24726;
                break;
            case "xlsx":
            case "csv":
                color = 0xFF1D7044;
                break;
            case "pdf":
                color = 0xFFD92D20;
                break;
            default:
                color = 0xFF5B6472;
        }
        GradientDrawable d = new GradientDrawable();
        d.setCornerRadius(Ui.dp(getContext(), 12));
        d.setColor(color);
        badge.setBackground(d);
        badge.setText(ext.isEmpty() ? "FILE" : ext.toUpperCase(Locale.ROOT));
    }
}
