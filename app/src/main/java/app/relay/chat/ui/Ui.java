package app.relay.chat.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.ImageView;
import android.widget.TextView;
import app.relay.chat.R;
import app.relay.chat.core.model.Tier;

public final class Ui {
    private Ui() {}

    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static int dp(View v, float x) {
        return dp(v.getContext(), x);
    }

    /** A solid circle (or any view) filled with one colour. */
    public static void dot(View v, int color) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        v.setBackground(d);
    }

    public static int tierColor(Context c, Tier t) {
        switch (t) {
            case FAST:
                return c.getColor(R.color.tier_fast);
            case DEEP:
                return c.getColor(R.color.tier_deep);
            default:
                return c.getColor(R.color.tier_balanced);
        }
    }

    public static void tint(ImageView v, int color) {
        v.setImageTintList(ColorStateList.valueOf(color));
    }

    /** Sets text only when it changed (avoids needless relayout while streaming). */
    public static void setText(TextView tv, CharSequence text) {
        if (!text.toString().contentEquals(tv.getText())) tv.setText(text);
    }

    public static int attr(Context c, int attr) {
        TypedValue tv = new TypedValue();
        c.getTheme().resolveAttribute(attr, tv, true);
        return tv.data;
    }

    /** The user's accent colour for the current theme. */
    public static int accent(Context c) {
        return attr(c, android.R.attr.colorAccent);
    }

    public static int alpha(int color, float a) {
        return Color.argb(Math.round(255 * a), Color.red(color), Color.green(color), Color.blue(color));
    }

    public static void hideKeyboard(View v) {
        InputMethodManager imm = (InputMethodManager) v.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
    }

    public static void copy(Context c, String label, CharSequence text) {
        ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(label, text));
    }
}
