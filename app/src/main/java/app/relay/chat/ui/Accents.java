package app.relay.chat.ui;

import android.app.Activity;
import android.content.Context;
import app.relay.chat.R;
import app.relay.chat.data.Prefs;

/** The selectable accent colours. "Ink" keeps the whole app monochrome. */
public final class Accents {
    private Accents() {}

    public static final String[] IDS = {"ink", "cobalt", "teal", "violet", "amber", "rose"};

    public static String label(String id) {
        return Character.toUpperCase(id.charAt(0)) + id.substring(1);
    }

    public static int color(Context c, String id) {
        switch (id) {
            case "cobalt":
                return c.getColor(R.color.accent_cobalt);
            case "teal":
                return c.getColor(R.color.accent_teal);
            case "violet":
                return c.getColor(R.color.accent_violet);
            case "amber":
                return c.getColor(R.color.accent_amber);
            case "rose":
                return c.getColor(R.color.accent_rose);
            default:
                return c.getColor(R.color.accent_ink);
        }
    }

    private static int style(String id) {
        switch (id) {
            case "cobalt":
                return R.style.Accent_Cobalt;
            case "teal":
                return R.style.Accent_Teal;
            case "violet":
                return R.style.Accent_Violet;
            case "amber":
                return R.style.Accent_Amber;
            case "rose":
                return R.style.Accent_Rose;
            default:
                return R.style.Accent_Ink;
        }
    }

    /** Call before setContentView so every view resolves the chosen accent. */
    public static void apply(Activity a, Prefs prefs) {
        a.getTheme().applyStyle(style(prefs.accent()), true);
    }
}
