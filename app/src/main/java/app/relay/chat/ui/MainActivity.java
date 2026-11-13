package app.relay.chat.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.IntentCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import app.relay.chat.R;
import app.relay.chat.RelayApp;
import com.google.android.material.transition.MaterialFadeThrough;
import com.google.android.material.transition.MaterialSharedAxis;
import java.util.ArrayList;

/** One activity: a drawer with the chat history and a content area that hosts chat, settings or onboarding. */
public final class MainActivity extends AppCompatActivity {
    private DrawerLayout drawer;
    private ChatViewModel vm;
    private RelayApp app;

    @Override
    protected void onCreate(Bundle state) {
        app = RelayApp.get(this);
        Accents.apply(this, app.prefs);
        EdgeToEdge.enable(this);
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        drawer = findViewById(R.id.drawer);
        drawer.setScrimColor(getColor(R.color.scrim));
        vm = new ViewModelProvider(this).get(ChatViewModel.class);

        if (state == null) {
            getSupportFragmentManager().beginTransaction().replace(R.id.drawer_frame, new HistoryFragment()).commit();
            if (app.secure.hasKey()) showChat();
            else showOnboarding();
        }
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                FragmentManager fm = getSupportFragmentManager();
                if (drawer.isDrawerOpen(Gravity.START)) {
                    drawer.closeDrawer(Gravity.START);
                } else if (fm.getBackStackEntryCount() > 0) {
                    fm.popBackStack();
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                    setEnabled(true);
                }
            }
        });
        handleIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent i) {
        if (i == null || !app.secure.hasKey()) return;
        String action = i.getAction();
        if ("app.relay.chat.NEW_CHAT".equals(action)) {
            vm.startDraft();
            return;
        }
        if (!Intent.ACTION_SEND.equals(action) && !Intent.ACTION_SEND_MULTIPLE.equals(action)) return;
        ChatViewModel.SharePayload p = new ChatViewModel.SharePayload();
        CharSequence text = i.getCharSequenceExtra(Intent.EXTRA_TEXT);
        if (text != null) p.text = text.toString();
        if (Intent.ACTION_SEND.equals(action)) {
            Uri one = IntentCompat.getParcelableExtra(i, Intent.EXTRA_STREAM, Uri.class);
            if (one != null) p.uris.add(one);
        } else {
            ArrayList<Uri> many = IntentCompat.getParcelableArrayListExtra(i, Intent.EXTRA_STREAM, Uri.class);
            if (many != null) p.uris.addAll(many);
        }
        if (p.text.isEmpty() && p.uris.isEmpty()) return;
        vm.startDraft();
        showChat();
        vm.share.setValue(p);
    }

    // ------------------------------------------------------------------ navigation

    public void showChat() {
        drawer.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED);
        FragmentManager fm = getSupportFragmentManager();
        fm.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        Fragment f = new ChatFragment();
        f.setEnterTransition(new MaterialFadeThrough());
        fm.beginTransaction().replace(R.id.content_frame, f).commit();
    }

    public void showOnboarding() {
        drawer.closeDrawer(Gravity.START);
        drawer.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED);
        FragmentManager fm = getSupportFragmentManager();
        fm.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        fm.beginTransaction().replace(R.id.content_frame, new OnboardingFragment()).commit();
    }

    public void openSettings() {
        drawer.closeDrawer(Gravity.START);
        Fragment f = new SettingsFragment();
        f.setEnterTransition(new MaterialSharedAxis(MaterialSharedAxis.X, true));
        f.setReturnTransition(new MaterialSharedAxis(MaterialSharedAxis.X, false));
        getSupportFragmentManager().beginTransaction().replace(R.id.content_frame, f).addToBackStack("settings").commit();
    }

    public void openDrawer() {
        drawer.openDrawer(Gravity.START);
    }

    public void closeDrawer() {
        drawer.closeDrawer(Gravity.START);
    }
}
