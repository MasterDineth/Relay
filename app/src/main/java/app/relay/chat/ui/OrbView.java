package app.relay.chat.ui;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;
import app.relay.chat.core.model.Tier;

/**
 * Relay's signature mark: a soft orb whose colour is the routing tier (teal fast, blue balanced, violet deep).
 * Idle it breathes slowly; while a model is thinking it pulses rings and a bright arc sweeps around it.
 */
public final class OrbView extends View {
    public enum Mode { IDLE, ACTIVE }

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private int color = 0xFF2E5BFF;
    private Mode mode = Mode.IDLE;
    private float phase;           // 0..1 loop
    private ValueAnimator loop;
    private ValueAnimator colorAnim;

    public OrbView(Context c) {
        super(c);
        init();
    }

    public OrbView(Context c, AttributeSet a) {
        super(c, a);
        init();
    }

    public OrbView(Context c, AttributeSet a, int s) {
        super(c, a, s);
        init();
    }

    private void init() {
        ring.setStyle(Paint.Style.STROKE);
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeCap(Paint.Cap.ROUND);
    }

    public void setTier(Tier t, boolean animate) {
        int target = Ui.tierColor(getContext(), t);
        if (colorAnim != null) colorAnim.cancel();
        if (!animate || !isAttachedToWindow()) {
            color = target;
            invalidate();
            return;
        }
        colorAnim = ValueAnimator.ofObject(new ArgbEvaluator(), color, target);
        colorAnim.setDuration(420);
        colorAnim.addUpdateListener(a -> {
            color = (Integer) a.getAnimatedValue();
            invalidate();
        });
        colorAnim.start();
    }

    public void setMode(Mode m) {
        if (mode == m) return;
        mode = m;
        restartLoop();
    }

    private void restartLoop() {
        if (loop != null) loop.cancel();
        if (!isAttachedToWindow() || getVisibility() != VISIBLE) return;
        loop = ValueAnimator.ofFloat(0f, 1f);
        loop.setInterpolator(new LinearInterpolator());
        loop.setRepeatCount(ValueAnimator.INFINITE);
        loop.setDuration(mode == Mode.ACTIVE ? 1500 : 4200);
        loop.addUpdateListener(a -> {
            phase = (Float) a.getAnimatedValue();
            invalidate();
        });
        loop.start();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        restartLoop();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (loop != null) loop.cancel();
        if (colorAnim != null) colorAnim.cancel();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onVisibilityChanged(View changed, int visibility) {
        super.onVisibilityChanged(changed, visibility);
        if (visibility == VISIBLE) restartLoop();
        else if (loop != null) loop.cancel();
    }

    @Override
    protected void onMeasure(int w, int h) {
        int def = Ui.dp(this, 34);
        setMeasuredDimension(resolveSize(def, w), resolveSize(def, h));
    }

    @Override
    protected void onDraw(Canvas c) {
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float max = Math.min(getWidth(), getHeight()) / 2f;
        double wave = Math.sin(phase * Math.PI * 2);
        float breathe = mode == Mode.ACTIVE ? 0.04f : 0.025f;
        float r = max * 0.56f * (1f + (float) wave * breathe);

        if (mode == Mode.ACTIVE) {
            for (int i = 0; i < 2; i++) {
                float p = (phase + i * 0.5f) % 1f;
                ring.setColor(Ui.alpha(color, 0.35f * (1f - p)));
                ring.setStrokeWidth(Math.max(1f, max * 0.06f));
                c.drawCircle(cx, cy, r + (max - r) * p, ring);
            }
        } else {
            ring.setColor(Ui.alpha(color, 0.22f));
            ring.setStrokeWidth(Math.max(1f, max * 0.06f));
            c.drawCircle(cx, cy, r + max * 0.18f * (1f + (float) wave * 0.15f), ring);
        }
        int light = blend(color, 0xFFFFFFFF, 0.45f);
        fill.setShader(new RadialGradient(cx - r * 0.3f, cy - r * 0.35f, r * 1.4f, light, color, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r, fill);
        if (mode == Mode.ACTIVE) {
            arc.setColor(0xCCFFFFFF);
            arc.setStrokeWidth(Math.max(1.5f, max * 0.07f));
            float rr = r * 0.72f;
            oval.set(cx - rr, cy - rr, cx + rr, cy + rr);
            c.drawArc(oval, phase * 360f, 70f, false, arc);
        }
    }

    private static int blend(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        return 0xFF000000 | (Math.round(ar + (br - ar) * t) << 16) | (Math.round(ag + (bg - ag) * t) << 8) | Math.round(ab + (bb - ab) * t);
    }
}
