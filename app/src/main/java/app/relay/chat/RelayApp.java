package app.relay.chat;

import android.app.Application;
import androidx.appcompat.app.AppCompatDelegate;
import app.relay.chat.data.ChatStore;
import app.relay.chat.data.Prefs;
import app.relay.chat.data.SecureStore;
import app.relay.chat.engine.Async;
import app.relay.chat.engine.ChatEngine;
import app.relay.chat.engine.ModelStore;
import app.relay.chat.ui.Haptics;
import android.content.Context;

/** Application object: owns the long-lived services so every screen shares one store, one engine, one catalog. */
public final class RelayApp extends Application {
    public Prefs prefs;
    public SecureStore secure;
    public ChatStore store;
    public ModelStore models;
    public ChatEngine engine;

    public static RelayApp get(Context c) {
        return (RelayApp) c.getApplicationContext();
    }

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = new Prefs(this);
        secure = new SecureStore(this);
        store = new ChatStore(this);
        models = new ModelStore(this, secure);
        engine = new ChatEngine(this, store, prefs, secure, models);
        Haptics.init(this, prefs);
        applyNightMode(prefs.themeMode());
        Async.io(() -> {
            models.loadCache();
            if (secure.hasKey()) models.refreshIfStale();
        });
    }

    public static void applyNightMode(String mode) {
        int m = Prefs.THEME_LIGHT.equals(mode) ? AppCompatDelegate.MODE_NIGHT_NO
                : Prefs.THEME_DARK.equals(mode) ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        AppCompatDelegate.setDefaultNightMode(m);
    }
}
