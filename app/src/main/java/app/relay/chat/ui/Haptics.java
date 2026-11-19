package app.relay.chat.ui;

import android.content.ContentResolver;
import android.content.Context;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.provider.Settings;
import android.view.HapticFeedbackConstants;
import android.view.View;
import app.relay.chat.data.Prefs;

/**
 * Crisp haptics with graceful fallback: composed primitives (Android 11+), then the system's haptic constants,
 * then a short one-shot vibration. Every call respects the in-app toggle, the strength setting and the system
 * "touch feedback" switch.
 */
public final class Haptics {
    private Haptics() {}

    public enum Kind { TAP, SELECT, TOGGLE_ON, TOGGLE_OFF, LONG_PRESS, THRESHOLD, SEND, DONE, ERROR, ESCALATE, TYPING }

    private static Vibrator vibrator;
    private static Prefs prefs;
    private static ContentResolver resolver;
    private static boolean primitives;

    @SuppressWarnings("deprecation")
    public static void init(Context c, Prefs p) {
        Context app = c.getApplicationContext();
        prefs = p;
        resolver = app.getContentResolver();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibratorManager vm = (VibratorManager) app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            vibrator = vm == null ? null : vm.getDefaultVibrator();
        } else {
            vibrator = (Vibrator) app.getSystemService(Context.VIBRATOR_SERVICE);
        }
        primitives = vibrator != null && vibrator.hasVibrator() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Prim.supported(vibrator);
    }

    @SuppressWarnings("deprecation")
    private static boolean systemAllows() {
        try {
            return resolver == null || Settings.System.getInt(resolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) == 1;
        } catch (RuntimeException e) {
            return true;
        }
    }

    private static float scale() {
        int s = prefs.hapticStrength();
        return s == 0 ? 0.55f : s == 2 ? 1f : 0.82f;
    }

    public static void play(View v, Kind k) {
        if (prefs == null || !prefs.haptics()) return;
        if (k == Kind.TYPING && !prefs.typingHaptics()) return;
        if (!systemAllows()) return;
        float s = scale();
        try {
            if (primitives && playPrimitive(k, s)) return;
            if (v != null && playConstant(v, k)) return;
            playOneShot(k, s);
        } catch (RuntimeException ignore) {
            // haptics must never crash the app
        }
    }

    /** Triggers a sample tactile tick at the given strength setting. */
    public static void sample(View v, int strength) {
        if (!systemAllows()) return;
        float s = strength == 0 ? 0.55f : strength == 2 ? 1f : 0.82f;
        try {
            if (primitives && Prim.play(vibrator, new int[]{Prim.TICK}, new float[]{0.8f * s}, new int[]{0})) return;
            if (v != null && playConstant(v, Kind.SELECT)) return;
            playOneShot(Kind.SELECT, s);
        } catch (RuntimeException ignore) {
            // haptics must never crash the app
        }
    }

    // ------------------------------------------------------------------ primitives (API 30+)

    private static boolean playPrimitive(Kind k, float s) {
        switch (k) {
            case TAP:
                return Prim.play(vibrator, new int[]{Prim.CLICK}, new float[]{0.45f * s}, new int[]{0});
            case SELECT:
                return Prim.play(vibrator, new int[]{Prim.TICK}, new float[]{0.8f * s}, new int[]{0});
            case TOGGLE_ON:
                return Prim.play(vibrator, new int[]{Prim.LOW_TICK, Prim.CLICK}, new float[]{0.5f * s, 0.9f * s}, new int[]{0, 35});
            case TOGGLE_OFF:
                return Prim.play(vibrator, new int[]{Prim.CLICK}, new float[]{0.6f * s}, new int[]{0});
            case LONG_PRESS:
                return Prim.play(vibrator, new int[]{Prim.CLICK}, new float[]{1f * s}, new int[]{0});
            case THRESHOLD:
                return Prim.play(vibrator, new int[]{Prim.TICK}, new float[]{1f * s}, new int[]{0});
            case SEND:
                return Prim.play(vibrator, new int[]{Prim.LOW_TICK, Prim.CLICK}, new float[]{0.5f * s, 0.9f * s}, new int[]{0, 35});
            case DONE:
                return Prim.play(vibrator, new int[]{Prim.TICK, Prim.CLICK}, new float[]{0.6f * s, 0.8f * s}, new int[]{0, 60});
            case ERROR:
                return Prim.play(vibrator, new int[]{Prim.CLICK, Prim.CLICK}, new float[]{1f * s, 1f * s}, new int[]{0, 90});
            case ESCALATE:
                return Prim.play(vibrator, new int[]{Prim.LOW_TICK, Prim.TICK, Prim.CLICK}, new float[]{0.45f * s, 0.7f * s, 1f * s}, new int[]{0, 50, 50});
            default:
                return Prim.play(vibrator, new int[]{Prim.LOW_TICK}, new float[]{0.25f * s}, new int[]{0});
        }
    }

    /** Isolated so the Android 11 classes are only touched on devices that have them. */
    private static final class Prim {
        static final int CLICK = VibrationEffect.Composition.PRIMITIVE_CLICK;
        static final int TICK = VibrationEffect.Composition.PRIMITIVE_TICK;
        /** Resolved in {@link #supported}: LOW_TICK exists only on Android 12+, otherwise a TICK stands in. */
        static int LOW_TICK = TICK;

        static boolean supported(Vibrator v) {
            try {
                boolean ok = v.areAllPrimitivesSupported(CLICK, TICK);
                if (ok && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                        && v.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)) {
                    LOW_TICK = VibrationEffect.Composition.PRIMITIVE_LOW_TICK;
                }
                return ok;
            } catch (RuntimeException e) {
                return false;
            }
        }

        static boolean play(Vibrator v, int[] ids, float[] scales, int[] delays) {
            try {
                VibrationEffect.Composition c = VibrationEffect.startComposition();
                for (int i = 0; i < ids.length; i++) c.addPrimitive(ids[i], Math.max(0.05f, Math.min(1f, scales[i])), delays[i]);
                v.vibrate(c.compose());
                return true;
            } catch (RuntimeException e) {
                return false;
            }
        }
    }

    // ------------------------------------------------------------------ system constants

    private static boolean playConstant(View v, Kind k) {
        int sdk = Build.VERSION.SDK_INT;
        int c;
        switch (k) {
            case TAP:
                c = HapticFeedbackConstants.KEYBOARD_TAP;
                break;
            case SELECT:
                c = HapticFeedbackConstants.CLOCK_TICK;
                break;
            case TOGGLE_ON:
                c = sdk >= 34 ? HapticFeedbackConstants.TOGGLE_ON : HapticFeedbackConstants.CONTEXT_CLICK;
                break;
            case TOGGLE_OFF:
                c = sdk >= 34 ? HapticFeedbackConstants.TOGGLE_OFF : HapticFeedbackConstants.KEYBOARD_TAP;
                break;
            case LONG_PRESS:
                c = HapticFeedbackConstants.LONG_PRESS;
                break;
            case THRESHOLD:
                c = sdk >= 34 ? HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE : HapticFeedbackConstants.CLOCK_TICK;
                break;
            case SEND:
            case DONE:
                c = sdk >= 30 ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.CONTEXT_CLICK;
                break;
            case ERROR:
                c = sdk >= 30 ? HapticFeedbackConstants.REJECT : HapticFeedbackConstants.LONG_PRESS;
                break;
            case ESCALATE:
                c = HapticFeedbackConstants.CONTEXT_CLICK;
                break;
            default:
                c = HapticFeedbackConstants.CLOCK_TICK;
                break;
        }
        return v.performHapticFeedback(c);
    }

    // ------------------------------------------------------------------ last resort

    private static void playOneShot(Kind k, float s) {
        if (vibrator == null || !vibrator.hasVibrator()) return;
        int ms = k == Kind.TYPING ? 8 : k == Kind.TAP || k == Kind.SELECT ? 14 : k == Kind.ERROR ? 45 : 24;
        int amp = Math.max(1, Math.min(255, Math.round(200 * s)));
        vibrator.vibrate(VibrationEffect.createOneShot(ms, amp));
    }
}
