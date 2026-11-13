package app.relay.chat.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

/** All animation helpers in one place so motion stays consistent: short, springy, never blocking. */
public final class Motion {
    private Motion() {}

    /** Pressed state: the view dips slightly and springs back. Does not consume the touch. */
    public static void press(final View v) {
        v.setOnTouchListener((view, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.animate().cancel();
                    view.animate().scaleX(0.94f).scaleY(0.94f).setDuration(90).setInterpolator(new DecelerateInterpolator()).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    view.animate().cancel();
                    view.animate().scaleX(1f).scaleY(1f).setDuration(220).setInterpolator(new OvershootInterpolator(2.2f)).start();
                    break;
                default:
                    break;
            }
            return false;
        });
    }

    /** Appears with a small springy scale-in. */
    public static void pop(View v) {
        v.animate().cancel();
        v.setAlpha(0f);
        v.setScaleX(0.6f);
        v.setScaleY(0.6f);
        v.setVisibility(View.VISIBLE);
        v.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(240).setInterpolator(new OvershootInterpolator(2f)).start();
    }

    public static void fadeIn(View v, long ms) {
        v.animate().cancel();
        v.setAlpha(0f);
        v.setVisibility(View.VISIBLE);
        v.animate().alpha(1f).setDuration(ms).setInterpolator(new DecelerateInterpolator()).start();
    }

    public static void slideUpIn(View v, float dp, long delayMs) {
        v.animate().cancel();
        v.setAlpha(0f);
        v.setTranslationY(Ui.dp(v, dp));
        v.setVisibility(View.VISIBLE);
        v.animate().alpha(1f).translationY(0f).setStartDelay(delayMs).setDuration(320)
                .setInterpolator(new DecelerateInterpolator(1.6f)).start();
    }

    /** Fades a view in or out; hidden views are GONE. No-op when already in the requested state. */
    public static void visible(final View v, boolean show) {
        if (show) {
            if (v.getVisibility() == View.VISIBLE && v.getAlpha() == 1f) return;
            fadeIn(v, 180);
        } else {
            if (v.getVisibility() != View.VISIBLE) return;
            v.animate().cancel();
            v.animate().alpha(0f).setDuration(140).setListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator a) {
                    v.setVisibility(View.GONE);
                    v.setAlpha(1f);
                    v.animate().setListener(null);
                }
            }).start();
        }
    }

    /** "No" shake for invalid input. */
    public static void shake(View v) {
        float d = Ui.dp(v, 10);
        ObjectAnimator a = ObjectAnimator.ofPropertyValuesHolder(v,
                PropertyValuesHolder.ofFloat(View.TRANSLATION_X, 0, -d, d * 0.9f, -d * 0.7f, d * 0.5f, -d * 0.25f, 0));
        a.setDuration(380);
        a.start();
    }
}
