package app.relay.chat.ui;

import android.graphics.Color;
import java.util.Arrays;
import java.util.List;

/**
 * Organic earthy accent tokens for Relay:
 * Espresso, Terracotta, Caramel, Cocoa, Olive, and Ink.
 */
public final class Accents {
    private Accents() {}

    public static final String ESPRESSO = "espresso";
    public static final String TERRACOTTA = "terracotta";
    public static final String CARAMEL = "caramel";
    public static final String COCOA = "cocoa";
    public static final String OLIVE = "olive";
    public static final String INK = "ink";

    public static final List<String> ALL = Arrays.asList(
            ESPRESSO,
            TERRACOTTA,
            CARAMEL,
            COCOA,
            OLIVE,
            INK
    );

    public static int color(String id) {
        if (id == null) return color(ESPRESSO);
        switch (id.toLowerCase()) {
            case TERRACOTTA:
                return Color.parseColor("#8C3A27");
            case CARAMEL:
                return Color.parseColor("#B45309");
            case COCOA:
                return Color.parseColor("#5D4037");
            case OLIVE:
                return Color.parseColor("#4E5D37");
            case INK:
                return Color.parseColor("#1C1B1F");
            case ESPRESSO:
            default:
                return Color.parseColor("#3E2723");
        }
    }

    public static String label(String id) {
        if (id == null || id.isEmpty()) return "Espresso";
        return Character.toUpperCase(id.charAt(0)) + id.substring(1).toLowerCase();
    }
}
