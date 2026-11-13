package app.relay.chat.ui;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import app.relay.chat.R;
import app.relay.chat.RelayApp;
import app.relay.chat.core.model.Tier;
import app.relay.chat.core.net.ApiError;
import app.relay.chat.core.net.OpenRouterApi;
import app.relay.chat.engine.Async;

/** First run: explain Relay in one breath, take the OpenRouter key, check it, and fade into the chat. */
public final class OnboardingFragment extends Fragment {
    private RelayApp app;
    private EditText keyInput;
    private TextView keyError, btnContinue;
    private OrbView orb;
    private boolean checking;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_onboarding, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        app = RelayApp.get(requireContext());
        keyInput = view.findViewById(R.id.key_input);
        keyError = view.findViewById(R.id.key_error);
        btnContinue = view.findViewById(R.id.btn_continue);
        orb = view.findViewById(R.id.ob_orb);
        final View content = view.findViewById(R.id.onboarding_content);
        final int padTop = content.getPaddingTop();
        final int padBottom = content.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(view, new OnApplyWindowInsetsListener() {
            @NonNull
            @Override
            public WindowInsetsCompat onApplyWindowInsets(@NonNull View v, @NonNull WindowInsetsCompat insets) {
                Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
                Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
                content.setPadding(content.getPaddingLeft(), padTop + sys.top, content.getPaddingRight(),
                        padBottom + Math.max(sys.bottom, ime.bottom));
                return insets;
            }
        });

        orb.setTier(Tier.BALANCED, false);
        Motion.pop(orb);
        Motion.slideUpIn(view.findViewById(R.id.ob_title), 14, 120);
        Motion.slideUpIn(view.findViewById(R.id.ob_sub), 14, 200);
        Motion.slideUpIn(keyInput, 14, 280);
        Motion.slideUpIn(btnContinue, 14, 340);
        Motion.press(btnContinue);
        Motion.press(view.findViewById(R.id.btn_paste));
        Motion.press(view.findViewById(R.id.btn_get_key));

        view.findViewById(R.id.btn_paste).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Haptics.play(v, Haptics.Kind.TAP);
                ClipboardManager cm = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = cm == null ? null : cm.getPrimaryClip();
                if (clip != null && clip.getItemCount() > 0 && clip.getItemAt(0).getText() != null) {
                    keyInput.setText(clip.getItemAt(0).getText().toString().trim());
                    keyInput.setSelection(keyInput.getText().length());
                    showError("");
                }
            }
        });
        view.findViewById(R.id.btn_get_key).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Haptics.play(v, Haptics.Kind.TAP);
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://openrouter.ai/keys")));
                } catch (ActivityNotFoundException e) {
                    showError("No browser found. Open openrouter.ai/keys on any device.");
                }
            }
        });
        btnContinue.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                submit();
            }
        });
        keyInput.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView tv, int actionId, KeyEvent e) {
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    submit();
                    return true;
                }
                return false;
            }
        });
    }

    private void showError(String text) {
        if (keyError == null) return;
        if (text.isEmpty()) {
            keyError.setVisibility(View.GONE);
        } else {
            keyError.setText(text);
            Motion.visible(keyError, true);
        }
    }

    private void submit() {
        if (checking) return;
        final String key = keyInput.getText().toString().trim();
        if (key.isEmpty()) {
            Haptics.play(btnContinue, Haptics.Kind.ERROR);
            Motion.shake(keyInput);
            showError("Paste your OpenRouter API key to continue.");
            return;
        }
        InputMethodManager imm = (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(keyInput.getWindowToken(), 0);
        checking = true;
        showError("");
        btnContinue.setText("Checking\u2026");
        btnContinue.setAlpha(0.7f);
        orb.setMode(OrbView.Mode.ACTIVE);
        Haptics.play(btnContinue, Haptics.Kind.SEND);
        Async.io(new Runnable() {
            @Override
            public void run() {
                String error = null;
                try {
                    new OpenRouterApi(key).keyInfo();
                } catch (ApiError e) {
                    error = e.kind == ApiError.Kind.AUTH ? "OpenRouter says this key isn't valid. Copy it again from openrouter.ai/keys."
                            : e.userMessage();
                }
                final String fe = error;
                Async.main(new Runnable() {
                    @Override
                    public void run() {
                        if (!isAdded() || getView() == null) return;
                        checking = false;
                        orb.setMode(OrbView.Mode.IDLE);
                        btnContinue.setText("Continue");
                        btnContinue.setAlpha(1f);
                        if (fe != null) {
                            Haptics.play(btnContinue, Haptics.Kind.ERROR);
                            Motion.shake(keyInput);
                            showError(fe);
                            return;
                        }
                        app.secure.setKey(key);
                        app.models.refreshAsync();
                        orb.setTier(Tier.DEEP, true);
                        Haptics.play(btnContinue, Haptics.Kind.ESCALATE);
                        Async.postDelayed(new Runnable() {
                            @Override
                            public void run() {
                                if (isAdded()) ((MainActivity) requireActivity()).showChat();
                            }
                        }, 420);
                    }
                });
            }
        });
    }
}
