package app.relay.chat.data;

import android.content.Context;
import android.content.SharedPreferences;
import app.relay.chat.core.model.RoutePrefs;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.Set;

/** Every setting in one place. Reads are cheap (SharedPreferences caches in memory). */
public final class Prefs {
    public static final String THEME_SYSTEM = "system";
    public static final String THEME_LIGHT = "light";
    public static final String THEME_DARK = "dark";

    private final SharedPreferences sp;

    public Prefs(Context c) {
        sp = c.getApplicationContext().getSharedPreferences("relay_prefs", Context.MODE_PRIVATE);
    }

    public SharedPreferences raw() {
        return sp;
    }

    // ---- routing
    public RoutePrefs.Bias bias() {
        try {
            return RoutePrefs.Bias.valueOf(sp.getString("bias", "BALANCED"));
        } catch (IllegalArgumentException e) {
            return RoutePrefs.Bias.BALANCED;
        }
    }

    public void setBias(RoutePrefs.Bias b) {
        sp.edit().putString("bias", b.name()).apply();
    }

    public boolean selfEscalation() {
        return sp.getBoolean("self_escalation", true);
    }

    public void setSelfEscalation(boolean v) {
        sp.edit().putBoolean("self_escalation", v).apply();
    }

    public boolean allowPaid() {
        return sp.getBoolean("allow_paid", false);
    }

    public void setAllowPaid(boolean v) {
        sp.edit().putBoolean("allow_paid", v).apply();
    }

    public Set<String> favorites() {
        return new HashSet<>(sp.getStringSet("favorites", new HashSet<String>()));
    }

    /** @return true when the model is now a favourite */
    public boolean toggleFavorite(String id) {
        Set<String> f = favorites();
        boolean now = f.add(id);
        if (!now) f.remove(id);
        sp.edit().putStringSet("favorites", f).apply();
        return now;
    }

    public Set<String> blocked() {
        return new HashSet<>(sp.getStringSet("blocked", new HashSet<String>()));
    }

    public void setBlocked(Set<String> s) {
        sp.edit().putStringSet("blocked", new HashSet<>(s)).apply();
    }

    public boolean autoRoute() {
        return sp.getBoolean("auto_route", true);
    }

    public void setAutoRoute(boolean v) {
        sp.edit().putBoolean("auto_route", v).apply();
    }

    public String manualModel() {
        return sp.getString("manual_model", "");
    }

    public void setManualModel(String m) {
        sp.edit().putString("manual_model", m == null ? "" : m).apply();
    }

    public RoutePrefs routePrefs() {
        RoutePrefs rp = new RoutePrefs(bias(), allowPaid(), selfEscalation()).withFavorites(favorites()).withBlocked(blocked());
        rp.autoRoute = autoRoute();
        rp.manualModel = manualModel();
        return rp;
    }

    // ---- chat
    public String instructions() {
        return sp.getString("instructions", "");
    }

    public void setInstructions(String s) {
        sp.edit().putString("instructions", s == null ? "" : s.trim()).apply();
    }

    public boolean showReasoning() {
        return sp.getBoolean("show_reasoning", true);
    }

    public void setShowReasoning(boolean v) {
        sp.edit().putBoolean("show_reasoning", v).apply();
    }

    public boolean autoSkills() {
        return sp.getBoolean("auto_skills", true);
    }

    public void setAutoSkills(boolean v) {
        sp.edit().putBoolean("auto_skills", v).apply();
    }

    // ---- profile
    public String userName() {
        return sp.getString("user_name", "Relay User");
    }

    public void setUserName(String name) {
        sp.edit().putString("user_name", name == null || name.trim().isEmpty() ? "Relay User" : name.trim()).apply();
    }

    public String userEmail() {
        return sp.getString("user_email", "");
    }

    public void setUserEmail(String email) {
        sp.edit().putString("user_email", email == null ? "" : email.trim()).apply();
    }

    // ---- appearance
    public String themeMode() {
        return sp.getString("theme", THEME_SYSTEM);
    }

    public void setThemeMode(String m) {
        sp.edit().putString("theme", m).apply();
    }

    public String accent() {
        return sp.getString("accent", "ink");
    }

    public void setAccent(String id) {
        sp.edit().putString("accent", id).apply();
    }

    // ---- haptics
    public boolean haptics() {
        return sp.getBoolean("haptics", true);
    }

    public void setHaptics(boolean v) {
        sp.edit().putBoolean("haptics", v).apply();
    }

    /** 0 subtle, 1 normal, 2 strong */
    public int hapticStrength() {
        return Math.max(0, Math.min(2, sp.getInt("haptic_strength", 1)));
    }

    public void setHapticStrength(int s) {
        sp.edit().putInt("haptic_strength", s).apply();
    }

    public boolean typingHaptics() {
        return sp.getBoolean("typing_haptics", false);
    }

    public void setTypingHaptics(boolean v) {
        sp.edit().putBoolean("typing_haptics", v).apply();
    }

    // ---- request counter (free limits reset at 00:00 UTC)
    private static String today() {
        return LocalDate.now(ZoneOffset.UTC).toString();
    }

    public int requestsToday() {
        return today().equals(sp.getString("req_day", "")) ? sp.getInt("req_count", 0) : 0;
    }

    public int countRequest() {
        int n = requestsToday() + 1;
        sp.edit().putString("req_day", today()).putInt("req_count", n).apply();
        return n;
    }
}
