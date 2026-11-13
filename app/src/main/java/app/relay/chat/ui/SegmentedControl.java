package app.relay.chat.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import app.relay.chat.R;
import java.util.ArrayList;
import java.util.List;

/** A pill-shaped segmented control with a sliding indicator. */
public final class SegmentedControl extends FrameLayout {
    public interface OnSelect {
        void onSelect(int index);
    }

    private final View indicator;
    private final LinearLayout row;
    private final List<TextView> labels = new ArrayList<>();
    private int selected;
    private OnSelect listener;

    public SegmentedControl(Context c) {
        this(c, null);
    }

    public SegmentedControl(Context c, AttributeSet a) {
        super(c, a);
        GradientDrawable track = new GradientDrawable();
        track.setCornerRadius(Ui.dp(c, 14));
        track.setColor(c.getColor(R.color.surface2));
        setBackground(track);
        int pad = Ui.dp(c, 3);
        setPadding(pad, pad, pad, pad);
        indicator = new View(c);
        GradientDrawable thumb = new GradientDrawable();
        thumb.setCornerRadius(Ui.dp(c, 11));
        thumb.setColor(c.getColor(R.color.surface));
        thumb.setStroke(Ui.dp(c, 1), c.getColor(R.color.line));
        indicator.setBackground(thumb);
        addView(indicator, new LayoutParams(0, LayoutParams.MATCH_PARENT));
        row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        addView(row, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    }

    public void setItems(String... items) {
        row.removeAllViews();
        labels.clear();
        for (int i = 0; i < items.length; i++) {
            final int index = i;
            TextView tv = new TextView(getContext());
            tv.setText(items[i]);
            tv.setGravity(Gravity.CENTER);
            tv.setTextSize(14f);
            tv.setMinHeight(Ui.dp(this, 36));
            tv.setOnClickListener(v -> {
                if (index == selected) return;
                Haptics.play(v, Haptics.Kind.SELECT);
                setSelected(index, true);
                if (listener != null) listener.onSelect(index);
            });
            row.addView(tv, new LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f));
            labels.add(tv);
        }
        setSelected(Math.min(selected, Math.max(0, items.length - 1)), false);
    }

    public void setOnSelect(OnSelect l) {
        listener = l;
    }

    public int getSelectedIndex() {
        return selected;
    }

    public void setSelected(final int index, final boolean animate) {
        selected = index;
        for (int i = 0; i < labels.size(); i++) {
            TextView tv = labels.get(i);
            boolean on = i == index;
            tv.setTextColor(getContext().getColor(on ? R.color.ink : R.color.ink3));
            tv.setTypeface(Typeface.create("sans-serif-medium", on ? Typeface.BOLD : Typeface.NORMAL));
        }
        post(() -> moveIndicator(animate));
        if (getWidth() > 0) moveIndicator(animate);
    }

    private void moveIndicator(boolean animate) {
        int n = Math.max(1, labels.size());
        int inner = getWidth() - getPaddingLeft() - getPaddingRight();
        if (inner <= 0) return;
        int w = inner / n;
        LayoutParams lp = (LayoutParams) indicator.getLayoutParams();
        if (lp.width != w) {
            lp.width = w;
            indicator.setLayoutParams(lp);
        }
        float x = selected * w;
        if (animate) indicator.animate().translationX(x).setDuration(220).setInterpolator(new DecelerateInterpolator(1.6f)).start();
        else indicator.setTranslationX(x);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        moveIndicator(false);
    }
}
