package app.relay.chat.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import app.relay.chat.BuildConfig;
import app.relay.chat.R;
import app.relay.chat.RelayApp;
import app.relay.chat.core.docs.FileBlocks;
import app.relay.chat.core.model.RoutePrefs;
import app.relay.chat.core.net.ApiError;
import app.relay.chat.core.net.KeyInfo;
import app.relay.chat.core.net.OpenRouterApi;
import app.relay.chat.data.Att;
import app.relay.chat.data.Chat;
import app.relay.chat.data.Msg;
import app.relay.chat.data.Prefs;
import app.relay.chat.data.SecureStore;
import app.relay.chat.engine.Async;
import app.relay.chat.engine.FileOps;
import com.google.android.material.snackbar.Snackbar;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Settings: key, routing, chat behaviour, appearance, haptics, data. Rows are built in code so they can animate. */
public final class SettingsFragment extends Fragment {
    private RelayApp app;
    private ChatViewModel vm;
    private View root;
    private LinearLayout list;
    private View keyRow;
    private final View[] biasRowRef = new View[1];
    private final View[] strengthRowRef = new View[1];

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        app = RelayApp.get(requireContext());
        vm = new ViewModelProvider(requireActivity()).get(ChatViewModel.class);
        root = view;
        list = view.findViewById(R.id.settings_list);
        final View bar = view.findViewById(R.id.settings_bar);
        final View scroll = view.findViewById(R.id.settings_scroll);
        ViewCompat.setOnApplyWindowInsetsListener(view, new OnApplyWindowInsetsListener() {
            @NonNull
            @Override
            public WindowInsetsCompat onApplyWindowInsets(@NonNull View v, @NonNull WindowInsetsCompat insets) {
                Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
                ViewGroup.LayoutParams lp = bar.getLayoutParams();
                lp.height = Ui.dp(v, 64) + sys.top;
                bar.setLayoutParams(lp);
                scroll.setPadding(sys.left, 0, sys.right, sys.bottom);
                return insets;
            }
        });
        View back = view.findViewById(R.id.btn_back);
        Motion.press(back);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Haptics.play(v, Haptics.Kind.TAP);
                requireActivity().getOnBackPressedDispatcher().onBackPressed();
            }
        });
        build();
    }

    private void build() {
        final LayoutInflater inf = LayoutInflater.from(requireContext());
        list.removeAllViews();
        final Prefs p = app.prefs;

        // ---- OpenRouter
        Rows.section(inf, list, "OpenRouter");
        keyRow = Rows.valueRow(inf, list, "API key", "Stored encrypted on this phone", SecureStore.mask(app.secure.getKey()), new Runnable() {
            @Override
            public void run() {
                keyMenu();
            }
        });
        Rows.infoRow(inf, list, "Requests today", "Free models have a daily limit that resets at 00:00 UTC.", String.valueOf(p.requestsToday()));
        Rows.actionRow(inf, list, "Open OpenRouter", "Keys, credits and privacy settings", false, new Runnable() {
            @Override
            public void run() {
                openUrl("https://openrouter.ai/settings/privacy");
            }
        });

        // ---- Routing
        Rows.section(inf, list, "Routing");
        biasRowRef[0] = Rows.valueRow(inf, list, "Prefer", "How Auto trades speed against quality", biasLabel(p.bias()), new Runnable() {
            @Override
            public void run() {
                String[] items = {"Speed", "Balanced", "Quality"};
                int cur = p.bias() == RoutePrefs.Bias.SPEED ? 0 : p.bias() == RoutePrefs.Bias.QUALITY ? 2 : 1;
                Dialogs.choose(requireContext(), "Prefer", items, cur, new Dialogs.IndexResult() {
                    @Override
                    public void onIndex(int index) {
                        p.setBias(index == 0 ? RoutePrefs.Bias.SPEED : index == 2 ? RoutePrefs.Bias.QUALITY : RoutePrefs.Bias.BALANCED);
                        Rows.setValue(biasRowRef[0], biasLabel(p.bias()));
                    }
                });
            }
        });
        Rows.switchRow(inf, list, "Step up when needed", "A small model can hand a hard question to a stronger one.", p.selfEscalation(),
                new Rows.OnToggle() {
                    @Override
                    public void onToggle(boolean checked) {
                        p.setSelfEscalation(checked);
                    }
                });
        Rows.switchRow(inf, list, "Allow paid models", "Off keeps Auto on free models only. Paid ones show their price.", p.allowPaid(),
                new Rows.OnToggle() {
                    @Override
                    public void onToggle(boolean checked) {
                        p.setAllowPaid(checked);
                    }
                });
        Rows.actionRow(inf, list, "Refresh model list", "Free models change often", false, new Runnable() {
            @Override
            public void run() {
                app.models.refreshAsync();
                snack("Updating the model list\u2026");
            }
        });
        Rows.actionRow(inf, list, "Unhide all models", p.blocked().size() + " hidden. Long-press a model in the picker to hide it.", false, new Runnable() {
            @Override
            public void run() {
                p.setBlocked(new java.util.HashSet<String>());
                snack("All models are visible again.");
                build();
            }
        });

        // ---- Chat
        Rows.section(inf, list, "Chat");
        Rows.valueRow(inf, list, "Custom instructions", "Added to every conversation", p.instructions().isEmpty() ? "Off" : "On", new Runnable() {
            @Override
            public void run() {
                Dialogs.input(requireContext(), "Custom instructions", "For example: answer in short paragraphs", p.instructions(), true,
                        "Save", new Dialogs.TextResult() {
                            @Override
                            public void onText(String text) {
                                p.setInstructions(text);
                                build();
                            }
                        });
            }
        });
        Rows.switchRow(inf, list, "Show reasoning", "Display a model's thinking when it shares it.", p.showReasoning(), new Rows.OnToggle() {
            @Override
            public void onToggle(boolean checked) {
                p.setShowReasoning(checked);
            }
        });
        Rows.switchRow(inf, list, "Detect file requests", "Adds Word, Slides, PDF and Sheets know-how when you ask for a file.", p.autoSkills(),
                new Rows.OnToggle() {
                    @Override
                    public void onToggle(boolean checked) {
                        p.setAutoSkills(checked);
                    }
                });

        // ---- Appearance
        Rows.section(inf, list, "Appearance");
        Rows.valueRow(inf, list, "Theme", null, themeLabel(p.themeMode()), new Runnable() {
            @Override
            public void run() {
                String[] items = {"System", "Light", "Dark"};
                int cur = Prefs.THEME_LIGHT.equals(p.themeMode()) ? 1 : Prefs.THEME_DARK.equals(p.themeMode()) ? 2 : 0;
                Dialogs.choose(requireContext(), "Theme", items, cur, new Dialogs.IndexResult() {
                    @Override
                    public void onIndex(int index) {
                        String mode = index == 1 ? Prefs.THEME_LIGHT : index == 2 ? Prefs.THEME_DARK : Prefs.THEME_SYSTEM;
                        p.setThemeMode(mode);
                        RelayApp.applyNightMode(mode);
                    }
                });
            }
        });
        list.addView(accentRow());

        // ---- Haptics
        Rows.section(inf, list, "Haptics");
        Rows.switchRow(inf, list, "Haptic feedback", "Crisp taps for sends, choices and results.", p.haptics(), new Rows.OnToggle() {
            @Override
            public void onToggle(boolean checked) {
                p.setHaptics(checked);
                if (checked) Haptics.play(root, Haptics.Kind.DONE);
            }
        });
        strengthRowRef[0] = Rows.valueRow(inf, list, "Strength", null, strengthLabel(p.hapticStrength()), new Runnable() {
            @Override
            public void run() {
                String[] items = {"Subtle", "Normal", "Strong"};
                Dialogs.choose(requireContext(), "Haptic strength", items, p.hapticStrength(), new Dialogs.IndexResult() {
                    @Override
                    public void onIndex(int index) {
                        p.setHapticStrength(index);
                        Rows.setValue(strengthRowRef[0], strengthLabel(index));
                        Haptics.play(root, Haptics.Kind.SEND);
                    }
                });
            }
        });
        Rows.switchRow(inf, list, "Typing haptics", "A faint tick while an answer streams in.", p.typingHaptics(), new Rows.OnToggle() {
            @Override
            public void onToggle(boolean checked) {
                p.setTypingHaptics(checked);
            }
        });

        // ---- Data
        Rows.section(inf, list, "Data");
        Rows.actionRow(inf, list, "Export all chats", "One Markdown file you can keep or share", false, new Runnable() {
            @Override
            public void run() {
                exportAll();
            }
        });
        Rows.actionRow(inf, list, "Delete all chats", "Removes every conversation and attachment from this phone", true, new Runnable() {
            @Override
            public void run() {
                Dialogs.confirm(requireContext(), "Delete all chats?", "This can't be undone.", "Delete all", new Runnable() {
                    @Override
                    public void run() {
                        vm.startDraft();
                        Async.io(new Runnable() {
                            @Override
                            public void run() {
                                app.store.deleteAll();
                                FileOps.deleteAllChatFiles(app);
                            }
                        });
                        snack("All chats deleted.");
                    }
                });
            }
        });

        // ---- About
        Rows.section(inf, list, "About");
        Rows.infoRow(inf, list, "Relay", "Talks straight to openrouter.ai. There is no Relay server; chats stay on this phone.",
                BuildConfig.VERSION_NAME);
    }

    private static String biasLabel(RoutePrefs.Bias b) {
        return b == RoutePrefs.Bias.SPEED ? "Speed" : b == RoutePrefs.Bias.QUALITY ? "Quality" : "Balanced";
    }

    private static String themeLabel(String m) {
        return Prefs.THEME_LIGHT.equals(m) ? "Light" : Prefs.THEME_DARK.equals(m) ? "Dark" : "System";
    }

    private static String strengthLabel(int s) {
        return s == 0 ? "Subtle" : s == 2 ? "Strong" : "Normal";
    }

    // ------------------------------------------------------------------ accent swatches

    private View accentRow() {
        final android.content.Context c = requireContext();
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(Ui.dp(c, 24), Ui.dp(c, 12), Ui.dp(c, 24), Ui.dp(c, 12));
        TextView title = new TextView(c);
        title.setTextAppearance(R.style.T_Body);
        title.setText("Accent");
        row.addView(title);
        TextView sub = new TextView(c);
        sub.setTextAppearance(R.style.T_Small);
        sub.setText("Ink keeps the app monochrome; colour is then reserved for routing.");
        row.addView(sub);
        LinearLayout swatches = new LinearLayout(c);
        swatches.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(c, 12);
        row.addView(swatches, slp);
        String current = app.prefs.accent();
        for (final String id : Accents.IDS) {
            FrameLayout f = new FrameLayout(c);
            GradientDrawable d = new GradientDrawable();
            d.setShape(GradientDrawable.OVAL);
            d.setColor(Accents.color(c, id));
            f.setBackground(d);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(c, 40), Ui.dp(c, 40));
            lp.setMarginEnd(Ui.dp(c, 12));
            f.setLayoutParams(lp);
            f.setContentDescription(Accents.label(id));
            boolean on = id.equals(current);
            if (on) {
                ImageView check = new ImageView(c);
                check.setImageResource(R.drawable.ic_check);
                Ui.tint(check, c.getColor(R.color.accent_on));
                f.addView(check, new FrameLayout.LayoutParams(Ui.dp(c, 22), Ui.dp(c, 22), Gravity.CENTER));
            }
            f.setScaleX(on ? 1f : 0.88f);
            f.setScaleY(on ? 1f : 0.88f);
            Motion.press(f);
            f.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (id.equals(app.prefs.accent())) return;
                    Haptics.play(v, Haptics.Kind.SELECT);
                    app.prefs.setAccent(id);
                    requireActivity().recreate();
                }
            });
            swatches.addView(f);
        }
        return row;
    }

    // ------------------------------------------------------------------ key management

    private void keyMenu() {
        String[] items = {"Replace key", "Check connection", "Remove key"};
        Dialogs.choose(requireContext(), "API key", items, -1, new Dialogs.IndexResult() {
            @Override
            public void onIndex(int index) {
                if (index == 0) replaceKey();
                else if (index == 1) checkKey();
                else removeKey();
            }
        });
    }

    private void replaceKey() {
        Dialogs.input(requireContext(), "Replace API key", "sk-or-v1-\u2026", "", false, "Check and save", new Dialogs.TextResult() {
            @Override
            public void onText(final String text) {
                if (text.isEmpty()) return;
                snack("Checking the key\u2026");
                Async.io(new Runnable() {
                    @Override
                    public void run() {
                        String err = null;
                        try {
                            new OpenRouterApi(text).keyInfo();
                        } catch (ApiError e) {
                            err = e.kind == ApiError.Kind.AUTH ? "OpenRouter says this key isn't valid." : e.userMessage();
                        }
                        final String fe = err;
                        Async.main(new Runnable() {
                            @Override
                            public void run() {
                                if (!isAdded()) return;
                                if (fe != null) {
                                    Haptics.play(root, Haptics.Kind.ERROR);
                                    snack(fe);
                                    return;
                                }
                                app.secure.setKey(text);
                                app.models.refreshAsync();
                                Haptics.play(root, Haptics.Kind.DONE);
                                Rows.setValue(keyRow, SecureStore.mask(text));
                                snack("Key saved.");
                            }
                        });
                    }
                });
            }
        });
    }

    private void checkKey() {
        snack("Checking\u2026");
        final String key = app.secure.getKey();
        Async.io(new Runnable() {
            @Override
            public void run() {
                String msg;
                try {
                    KeyInfo k = new OpenRouterApi(key).keyInfo();
                    msg = "Key works" + (k.freeTier ? " (free tier)" : "") + String.format(Locale.US, " \u00B7 $%.2f used", k.usage);
                } catch (ApiError e) {
                    msg = e.userMessage();
                }
                final String fm = msg;
                Async.main(new Runnable() {
                    @Override
                    public void run() {
                        if (isAdded()) snack(fm);
                    }
                });
            }
        });
    }

    private void removeKey() {
        Dialogs.confirm(requireContext(), "Remove API key?", "Chats stay on this phone. You'll need a key to ask new questions.", "Remove",
                new Runnable() {
                    @Override
                    public void run() {
                        app.secure.clear();
                        ((MainActivity) requireActivity()).showOnboarding();
                    }
                });
    }

    // ------------------------------------------------------------------ data

    private void exportAll() {
        snack("Preparing export\u2026");
        final android.content.Context appCtx = requireContext().getApplicationContext();
        Async.io(new Runnable() {
            @Override
            public void run() {
                String error = null;
                Att att = null;
                try {
                    StringBuilder sb = new StringBuilder("# Relay chats\n\n");
                    for (Chat c : app.store.listChats("")) {
                        sb.append("## ").append(c.title.isEmpty() ? "Chat" : c.title).append("\n\n");
                        for (Msg m : app.store.messages(c.id)) {
                            sb.append(m.isUser() ? "**You**\n\n" : "**" + (m.modelLabel.isEmpty() ? "Relay" : m.modelLabel) + "**\n\n");
                            sb.append(m.isUser() ? m.content : FileBlocks.textOnly(m.content)).append("\n\n");
                        }
                        sb.append("---\n\n");
                    }
                    File dir = new File(appCtx.getCacheDir(), "export");
                    //noinspection ResultOfMethodCallIgnored
                    dir.mkdirs();
                    File f = new File(dir, "relay-chats.md");
                    try (FileOutputStream out = new FileOutputStream(f)) {
                        out.write(sb.toString().getBytes(StandardCharsets.UTF_8));
                    }
                    att = new Att();
                    att.name = f.getName();
                    att.path = f.getAbsolutePath();
                } catch (IOException e) {
                    error = "Couldn't create the export.";
                }
                final Att fa = att;
                final String fe = error;
                Async.main(new Runnable() {
                    @Override
                    public void run() {
                        if (!isAdded()) return;
                        if (fe != null || fa == null) snack(fe);
                        else FileOps.share(requireContext(), fa);
                    }
                });
            }
        });
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            snack("No browser available.");
        }
    }

    private void snack(String text) {
        if (root != null && text != null) Snackbar.make(root, text, Snackbar.LENGTH_LONG).show();
    }
}
