package app.relay.chat.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import app.relay.chat.R;

/** Builders for the rows used on the settings screen and in sheets. */
public final class Rows {
    private Rows() {}

    public interface OnToggle {
        void onToggle(boolean checked);
    }

    public static void section(LayoutInflater inf, ViewGroup parent, String title) {
        TextView t = (TextView) inf.inflate(R.layout.row_section, parent, false);
        t.setText(title);
        parent.addView(t);
    }

    private static void bindText(View row, String title, String sub) {
        ((TextView) row.findViewById(R.id.row_title)).setText(title);
        TextView s = row.findViewById(R.id.row_sub);
        if (sub == null || sub.isEmpty()) s.setVisibility(View.GONE);
        else s.setText(sub);
    }

    public static View valueRow(LayoutInflater inf, ViewGroup parent, String title, String sub, String value, final Runnable onClick) {
        View v = inf.inflate(R.layout.row_value, parent, false);
        bindText(v, title, sub);
        ((TextView) v.findViewById(R.id.row_value)).setText(value == null ? "" : value);
        Motion.press(v);
        v.setOnClickListener(x -> {
            Haptics.play(x, Haptics.Kind.TAP);
            onClick.run();
        });
        parent.addView(v);
        return v;
    }

    public static View actionRow(LayoutInflater inf, ViewGroup parent, String title, String sub, boolean danger, final Runnable onClick) {
        View v = inf.inflate(R.layout.row_value, parent, false);
        bindText(v, title, sub);
        v.findViewById(R.id.row_value).setVisibility(View.GONE);
        if (danger) ((TextView) v.findViewById(R.id.row_title)).setTextColor(v.getContext().getColor(R.color.danger));
        Motion.press(v);
        v.setOnClickListener(x -> {
            Haptics.play(x, danger ? Haptics.Kind.LONG_PRESS : Haptics.Kind.TAP);
            onClick.run();
        });
        parent.addView(v);
        return v;
    }

    /** A non-interactive row: title on the left, value on the right. */
    public static View infoRow(LayoutInflater inf, ViewGroup parent, String title, String sub, String value) {
        View v = inf.inflate(R.layout.row_value, parent, false);
        bindText(v, title, sub);
        ((TextView) v.findViewById(R.id.row_value)).setText(value == null ? "" : value);
        ViewGroup row = (ViewGroup) v;
        row.getChildAt(row.getChildCount() - 1).setVisibility(View.GONE); // chevron
        v.setClickable(false);
        v.setBackground(null);
        parent.addView(v);
        return v;
    }

    public static View switchRow(LayoutInflater inf, ViewGroup parent, String title, String sub, boolean checked, final OnToggle toggle) {
        View v = inf.inflate(R.layout.row_switch, parent, false);
        bindText(v, title, sub);
        final CompoundButton sw = v.findViewById(R.id.row_switch);
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener((b, on) -> {
            Haptics.play(b, on ? Haptics.Kind.TOGGLE_ON : Haptics.Kind.TOGGLE_OFF);
            toggle.onToggle(on);
        });
        v.setOnClickListener(x -> sw.toggle());
        parent.addView(v);
        return v;
    }

    public static void setValue(View row, String value) {
        ((TextView) row.findViewById(R.id.row_value)).setText(value == null ? "" : value);
    }

    /** A filter chip that toggles on tap. */
    public static View chip(Context c, String label, boolean checked, final OnToggle toggle) {
        final TextView t = new TextView(c);
        t.setText(label);
        t.setTextSize(13.5f);
        t.setGravity(android.view.Gravity.CENTER);
        t.setPadding(Ui.dp(c, 14), Ui.dp(c, 7), Ui.dp(c, 14), Ui.dp(c, 7));
        t.setTag(R.id.tag_kind, checked ? 1 : 0);
        styleChip(t, checked);
        t.setOnClickListener(v -> {
            boolean now = !((Integer) t.getTag(R.id.tag_kind) == 1);
            t.setTag(R.id.tag_kind, now ? 1 : 0);
            styleChip(t, now);
            Haptics.play(v, now ? Haptics.Kind.TOGGLE_ON : Haptics.Kind.TOGGLE_OFF);
            toggle.onToggle(now);
        });
        Motion.press(t);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(Ui.dp(c, 8));
        t.setLayoutParams(lp);
        return t;
    }

    private static void styleChip(TextView t, boolean on) {
        Context c = t.getContext();
        GradientDrawable d = new GradientDrawable();
        d.setCornerRadius(Ui.dp(c, 18));
        if (on) {
            d.setColor(Ui.accent(c));
            t.setTextColor(c.getColor(R.color.accent_on));
        } else {
            d.setColor(c.getColor(R.color.surface2));
            t.setTextColor(c.getColor(R.color.ink2));
        }
        t.setBackground(d);
    }
}
