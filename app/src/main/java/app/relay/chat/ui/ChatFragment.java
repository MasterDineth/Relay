package app.relay.chat.ui;

import android.animation.ValueAnimator;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import app.relay.chat.R;
import app.relay.chat.RelayApp;
import app.relay.chat.core.chat.PlainText;
import app.relay.chat.core.chat.Skills;
import app.relay.chat.core.docs.FileBlocks;
import app.relay.chat.core.docs.FileNames;
import app.relay.chat.core.model.ModelInfo;
import app.relay.chat.core.model.TaskProfile;
import app.relay.chat.core.model.Tier;
import app.relay.chat.core.route.TaskProfiler;
import app.relay.chat.data.Att;
import app.relay.chat.data.Chat;
import app.relay.chat.data.Msg;
import app.relay.chat.engine.ChatEngine;
import app.relay.chat.engine.FileOps;
import com.google.android.material.snackbar.Snackbar;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** The chat screen: header with the live routing orb, the conversation, and the composer. */
public final class ChatFragment extends Fragment implements MessageAdapter.Callbacks {
    private ChatViewModel vm;
    private RelayApp app;
    private MessageAdapter adapter;
    private LinearLayoutManager layoutManager;
    private Speaker speaker;

    private View topBar, routePill, emptyState, composerWrap, sendWrap, scrollDown, attScroll;
    private OrbView orb, emptyOrb;
    private TextView chatTitle, routeLabel;
    private EditText input;
    private ImageButton btnMenu, btnNew, btnAttach, btnMic, btnSend;
    private RecyclerView rv;
    private LinearLayout attRow, suggestions;

    private List<Att> pending = new ArrayList<>();
    private final Set<String> chipSkills = new LinkedHashSet<>();
    private boolean sendShown, stopIcon, stick = true, generating, wasGenerating;
    private int lastBottomInset = -1;
    private long shownChatId = -1;
    private int lastContentLen;
    private long lastTypingHaptic;
    private int processing;
    private int topBarBasePad, composerBasePad;
    private Tier predicted;
    private Uri cameraUri;

    private ActivityResultLauncher<PickVisualMediaRequest> photoPicker;
    private ActivityResultLauncher<String[]> filePicker;
    private ActivityResultLauncher<Uri> camera;
    private ActivityResultLauncher<Intent> voice;

    @Override
    public void onCreate(@Nullable Bundle b) {
        super.onCreate(b);
        photoPicker = registerForActivityResult(new ActivityResultContracts.PickMultipleVisualMedia(4), uris -> addUris(uris));
        filePicker = registerForActivityResult(new ActivityResultContracts.OpenMultipleDocuments(), uris -> addUris(uris));
        camera = registerForActivityResult(new ActivityResultContracts.TakePicture(), ok -> {
            if (Boolean.TRUE.equals(ok) && cameraUri != null) addUris(Collections.singletonList(cameraUri));
        });
        voice = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), r -> {
            if (r.getResultCode() != android.app.Activity.RESULT_OK || r.getData() == null) return;
            ArrayList<String> res = r.getData().getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (res == null || res.isEmpty() || input == null) return;
            String cur = input.getText().toString();
            input.setText(cur.isEmpty() ? res.get(0) : cur + " " + res.get(0));
            input.setSelection(input.getText().length());
        });
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        return inflater.inflate(R.layout.fragment_chat, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        vm = new ViewModelProvider(requireActivity()).get(ChatViewModel.class);
        app = vm.app();
        pending = vm.pending;
        // this fragment instance can outlive its views (settings screen and back): start every view from a clean state
        sendShown = false;
        stopIcon = false;
        lastBottomInset = -1;
        shownChatId = -1;
        lastContentLen = 0;
        stick = true;
        predicted = null;
        processing = 0;
        speaker = new Speaker(requireContext(), (id, speaking) -> {
            if (adapter != null) adapter.setSpeaking(speaking ? parseMsgId(id) : 0);
        });

        topBar = view.findViewById(R.id.top_bar);
        routePill = view.findViewById(R.id.route_pill);
        emptyState = view.findViewById(R.id.empty_state);
        composerWrap = view.findViewById(R.id.composer_wrap);
        sendWrap = view.findViewById(R.id.send_wrap);
        scrollDown = view.findViewById(R.id.btn_scroll_down);
        attScroll = view.findViewById(R.id.att_scroll);
        orb = view.findViewById(R.id.orb);
        emptyOrb = view.findViewById(R.id.empty_orb);
        chatTitle = view.findViewById(R.id.chat_title);
        routeLabel = view.findViewById(R.id.route_label);
        input = view.findViewById(R.id.input);
        btnMenu = view.findViewById(R.id.btn_menu);
        btnNew = view.findViewById(R.id.btn_new);
        btnAttach = view.findViewById(R.id.btn_attach);
        btnMic = view.findViewById(R.id.btn_mic);
        btnSend = view.findViewById(R.id.btn_send);
        rv = view.findViewById(R.id.message_list);
        attRow = view.findViewById(R.id.att_row);
        suggestions = view.findViewById(R.id.suggestions);
        topBarBasePad = topBar.getPaddingTop();
        composerBasePad = composerWrap.getPaddingBottom();

        setupInsets(view);
        setupList();
        setupComposer();
        setupTopBar();
        buildSuggestions();
        renderPending();
        observe();
    }

    @Override
    public void onDestroyView() {
        if (speaker != null) speaker.shutdown();
        super.onDestroyView();
    }

    private static long parseMsgId(String id) {
        try {
            return Long.parseLong(id.replace("msg", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ------------------------------------------------------------------ setup

    private void setupInsets(View root) {
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            topBar.setPadding(topBar.getPaddingLeft(), topBarBasePad + sys.top, topBar.getPaddingRight(), topBar.getPaddingBottom());
            int bottom = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ? Math.max(sys.bottom, ime.bottom) : sys.bottom;
            animateComposerBottom(composerBasePad + bottom);
            return insets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    private void animateComposerBottom(int target) {
        if (lastBottomInset < 0) {
            composerWrap.setPadding(composerWrap.getPaddingLeft(), composerWrap.getPaddingTop(), composerWrap.getPaddingRight(), target);
            lastBottomInset = target;
            return;
        }
        if (target == lastBottomInset) return;
        ValueAnimator a = ValueAnimator.ofInt(composerWrap.getPaddingBottom(), target);
        a.setDuration(180);
        a.addUpdateListener(x -> composerWrap.setPadding(composerWrap.getPaddingLeft(), composerWrap.getPaddingTop(),
                composerWrap.getPaddingRight(), (Integer) x.getAnimatedValue()));
        a.start();
        lastBottomInset = target;
        if (stick) rv.post(this::scrollToEnd);
    }

    private void setupTopBar() {
        for (View b : new View[]{btnMenu, btnNew, routePill}) Motion.press(b);
        btnMenu.setOnClickListener(v -> {
            Haptics.play(v, Haptics.Kind.TAP);
            Ui.hideKeyboard(v);
            ((MainActivity) requireActivity()).openDrawer();
        });
        btnNew.setOnClickListener(v -> startNew());
        routePill.setOnClickListener(v -> {
            Haptics.play(v, Haptics.Kind.SELECT);
            Ui.hideKeyboard(v);
            new ModelSheet().show(getChildFragmentManager(), "models");
        });
    }

    private void setupList() {
        layoutManager = new LinearLayoutManager(requireContext());
        rv.setLayoutManager(layoutManager);
        rv.setItemAnimator(null);
        adapter = new MessageAdapter(app, this);
        rv.setAdapter(adapter);
        rv.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView r, int dx, int dy) {
                boolean atBottom = !r.canScrollVertically(1);
                stick = atBottom;
                boolean show = !atBottom && adapter.getItemCount() > 0;
                if (show != (scrollDown.getVisibility() == View.VISIBLE)) Motion.visible(scrollDown, show);
            }

            @Override
            public void onScrollStateChanged(@NonNull RecyclerView r, int newState) {
                if (newState == RecyclerView.SCROLL_STATE_DRAGGING) stick = false;
            }
        });
        Motion.press(scrollDown);
        scrollDown.setOnClickListener(v -> {
            Haptics.play(v, Haptics.Kind.TAP);
            stick = true;
            scrollToEnd();
        });
    }

    private void setupComposer() {
        for (View b : new View[]{btnAttach, btnMic, btnSend}) Motion.press(b);
        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable e) {
                updateComposer();
                previewTier();
            }
        });
        btnSend.setOnClickListener(v -> onSendClicked());
        btnAttach.setOnClickListener(v -> {
            Haptics.play(v, Haptics.Kind.TAP);
            Ui.hideKeyboard(v);
            AttachSheet.newInstance(chipSkills).show(getChildFragmentManager(), "attach");
        });
        btnMic.setOnClickListener(v -> {
            Haptics.play(v, Haptics.Kind.TAP);
            startVoice();
        });
        getChildFragmentManager().setFragmentResultListener(AttachSheet.RESULT, this, (key, b) -> {
            String[] skills = b.getStringArray(AttachSheet.KEY_SKILLS);
            chipSkills.clear();
            if (skills != null) Collections.addAll(chipSkills, skills);
            String action = b.getString(AttachSheet.KEY_ACTION, "");
            switch (action) {
                case "camera":
                    launchCamera();
                    break;
                case "photos":
                    photoPicker.launch(new PickVisualMediaRequest.Builder()
                            .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE).build());
                    break;
                case "files":
                    filePicker.launch(new String[]{"*/*"});
                    break;
                default:
                    break;
            }
            renderPending();
        });
        updateComposer();
    }

    private void buildSuggestions() {
        String[] prompts = {
                "Explain how HTTPS works in simple terms",
                "Make a 6-slide deck about renewable energy",
                "Write a Python function that merges two sorted lists",
                "Plan a 3-day study schedule for exams"};
        suggestions.removeAllViews();
        for (String p : prompts) {
            TextView t = new TextView(requireContext());
            t.setText(p);
            t.setTextSize(15f);
            t.setTextColor(requireContext().getColor(R.color.ink2));
            t.setPadding(Ui.dp(t, 16), Ui.dp(t, 13), Ui.dp(t, 16), Ui.dp(t, 13));
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(Ui.dp(t, 16));
            bg.setColor(requireContext().getColor(R.color.surface));
            bg.setStroke(Ui.dp(t, 1), requireContext().getColor(R.color.line));
            t.setBackground(bg);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(t, 8);
            Motion.press(t);
            t.setOnClickListener(v -> {
                Haptics.play(v, Haptics.Kind.SELECT);
                input.setText(p);
                input.setSelection(p.length());
                input.requestFocus();
            });
            suggestions.addView(t, lp);
        }
    }

    private void observe() {
        vm.chat.observe(getViewLifecycleOwner(), this::showChatHeader);
        vm.messages.observe(getViewLifecycleOwner(), this::showMessages);
        vm.generating.observe(getViewLifecycleOwner(), g -> {
            boolean now = Boolean.TRUE.equals(g);
            if (wasGenerating && !now) {
                List<Msg> list = vm.messages.getValue();
                if (list != null && !list.isEmpty()) {
                    Msg last = list.get(list.size() - 1);
                    if (Msg.ERROR.equals(last.status)) Haptics.play(rv, Haptics.Kind.ERROR);
                    else if (Msg.DONE.equals(last.status)) Haptics.play(rv, Haptics.Kind.DONE);
                }
            }
            wasGenerating = now;
            generating = now;
            adapter.setGenerating(now);
            orb.setMode(now ? OrbView.Mode.ACTIVE : OrbView.Mode.IDLE);
            updateComposer();
        });
        vm.share.observe(getViewLifecycleOwner(), p -> {
            if (p == null) return;
            vm.share.setValue(null);
            if (!p.text.isEmpty()) {
                input.setText(p.text);
                input.setSelection(input.getText().length());
            }
            if (!p.uris.isEmpty()) addUris(p.uris);
        });
    }

    // ------------------------------------------------------------------ header and list

    private void showChatHeader(@Nullable Chat c) {
        if (c == null) return;
        Ui.setText(chatTitle, c.title.isEmpty() ? "New chat" : c.title);
        previewTier();
    }

    /** The orb shows the tier the router will pick for what is typed right now (auto mode only). */
    private void previewTier() {
        if (routeLabel == null) return;
        Chat c = vm.chat.getValue();
        if (c == null) return;
        Tier tier;
        String label;
        if (c.isAuto()) {
            TaskProfiler.Input in = new TaskProfiler.Input();
            in.text = input.getText().toString();
            for (Att a : pending) {
                if (a.isImage()) in.imageCount++;
                else if (Att.DOC.equals(a.kind)) in.docChars += a.chars;
            }
            in.fileSkill = !chipSkills.isEmpty() || !Skills.detect(in.text).isEmpty();
            if (in.text.trim().isEmpty() && pending.isEmpty()) {
                tier = lastTier();
            } else {
                TaskProfile p = TaskProfiler.profile(in, app.prefs.routePrefs());
                tier = p.tier;
            }
            label = "Auto \u00B7 " + tier.label();
        } else {
            ModelInfo mi = app.models.find(c.manualModel);
            label = mi != null ? mi.shortName() : ChatEngine.prettify(c.manualModel);
            tier = mi != null ? ModelSheet.tierOf(mi, System.currentTimeMillis() / 1000) : Tier.BALANCED;
        }
        Ui.setText(routeLabel, label);
        if (tier != predicted) {
            predicted = tier;
            orb.setTier(tier, true);
            emptyOrb.setTier(tier, true);
        }
    }

    private Tier lastTier() {
        List<Msg> list = vm.messages.getValue();
        if (list != null) {
            for (int i = list.size() - 1; i >= 0; i--) {
                if (!list.get(i).isUser() && !list.get(i).tier.isEmpty()) return Tier.parse(list.get(i).tier, Tier.BALANCED);
            }
        }
        return Tier.BALANCED;
    }

    private void showMessages(List<Msg> list) {
        long id = vm.chatId();
        if (id != shownChatId) {
            shownChatId = id;
            adapter.reset();
            stick = true;
            lastContentLen = 0;
            renderPending();
        }
        boolean empty = list.isEmpty();
        if (empty && emptyState.getVisibility() != View.VISIBLE) {
            emptyState.setVisibility(View.VISIBLE);
            Motion.slideUpIn(emptyState, 12, 0);
        } else if (!empty && emptyState.getVisibility() == View.VISIBLE) {
            emptyState.setVisibility(View.GONE);
        }
        adapter.submit(list, () -> {
            if (stick && adapter.getItemCount() > 0) scrollToEnd();
        });
        if (!empty) {
            Msg last = list.get(list.size() - 1);
            int len = last.content.length();
            long now = System.currentTimeMillis();
            if (!last.isUser() && last.isStreaming() && len > lastContentLen && now - lastTypingHaptic > 90) {
                Haptics.play(rv, Haptics.Kind.TYPING);
                lastTypingHaptic = now;
            }
            lastContentLen = len;
        }
        previewTier();
    }

    private void scrollToEnd() {
        if (adapter.getItemCount() == 0) return;
        rv.scrollToPosition(adapter.getItemCount() - 1);
        rv.post(() -> rv.scrollBy(0, 1_000_000));
    }

    // ------------------------------------------------------------------ composer

    private void updateComposer() {
        if (input == null) return;
        boolean hasInput = input.getText().toString().trim().length() > 0 || !pending.isEmpty();
        boolean showSend = generating || hasInput;
        if (showSend != sendShown) {
            sendShown = showSend;
            if (showSend) {
                btnMic.setVisibility(View.GONE);
                Motion.pop(sendWrap);
            } else {
                sendWrap.setVisibility(View.GONE);
                Motion.pop(btnMic);
            }
        }
        if (generating != stopIcon) {
            stopIcon = generating;
            btnSend.setImageResource(generating ? R.drawable.ic_stop : R.drawable.ic_send);
            btnSend.setContentDescription(generating ? "Stop" : "Send");
        }
    }

    private void onSendClicked() {
        if (generating) {
            Haptics.play(btnSend, Haptics.Kind.THRESHOLD);
            vm.stop();
            return;
        }
        String text = input.getText().toString().trim();
        if (text.isEmpty() && pending.isEmpty()) return;
        if (processing > 0) {
            snack("Still reading your file\u2026");
            return;
        }
        if (!app.secure.hasKey()) {
            ((MainActivity) requireActivity()).showOnboarding();
            return;
        }
        Haptics.play(btnSend, Haptics.Kind.SEND);
        Set<String> skills = new LinkedHashSet<>(chipSkills);
        input.setText("");
        chipSkills.clear();
        stick = true;
        Ui.hideKeyboard(input);
        vm.send(text, skills);
        renderPending();
        scrollToEnd();
    }

    private void startNew() {
        Haptics.play(btnNew, Haptics.Kind.SELECT);
        input.setText("");
        chipSkills.clear();
        vm.startDraft();
        renderPending();
    }

    private void startVoice() {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your message");
        try {
            voice.launch(i);
        } catch (ActivityNotFoundException e) {
            snack("Voice input isn't available on this device.");
        }
    }

    private void launchCamera() {
        try {
            File dir = new File(requireContext().getCacheDir(), "camera");
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
            File f = new File(dir, "IMG_" + System.currentTimeMillis() + ".jpg");
            cameraUri = FileOps.uri(requireContext(), f);
            camera.launch(cameraUri);
        } catch (ActivityNotFoundException | IllegalArgumentException e) {
            snack("No camera app found.");
        }
    }

    private void addUris(@Nullable List<Uri> uris) {
        if (uris == null || uris.isEmpty()) return;
        if (pending.size() + processing + uris.size() > 6) {
            snack("You can attach up to 6 files at a time.");
            return;
        }
        processing += uris.size();
        vm.addUris(uris, new ChatViewModel.AddCallback() {
            @Override
            public void onAdded(Att att) {
                processing = Math.max(0, processing - 1);
                if (isAdded() && getView() != null) {
                    Haptics.play(rv, Haptics.Kind.SELECT);
                    renderPending();
                }
            }

            @Override
            public void onRejected(String name, String reason) {
                processing = Math.max(0, processing - 1);
                if (isAdded() && getView() != null) {
                    Haptics.play(rv, Haptics.Kind.ERROR);
                    snack(reason);
                }
            }
        });
    }

    /** Shows photos, documents and active skill chips above the input. */
    private void renderPending() {
        if (attRow == null) return;
        attRow.removeAllViews();
        for (final Att a : new ArrayList<>(pending)) attRow.addView(pendingView(a));
        for (final String id : new ArrayList<>(chipSkills)) attRow.addView(skillChip(id));
        boolean any = attRow.getChildCount() > 0;
        if (any && attScroll.getVisibility() != View.VISIBLE) Motion.fadeIn(attScroll, 160);
        else if (!any) attScroll.setVisibility(View.GONE);
        updateComposer();
        previewTier();
    }

    private View pendingView(final Att a) {
        FrameLayout box = new FrameLayout(requireContext());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(box, 68));
        lp.setMarginEnd(Ui.dp(box, 8));
        box.setLayoutParams(lp);
        View body;
        if (a.isImage()) {
            ImageView iv = new ImageView(requireContext());
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setClipToOutline(true);
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(Ui.dp(iv, 14));
            bg.setColor(requireContext().getColor(R.color.surface2));
            iv.setBackground(bg);
            Thumbs.load(iv, a.path, 240);
            body = iv;
            box.addView(body, new FrameLayout.LayoutParams(Ui.dp(box, 68), Ui.dp(box, 68)));
        } else {
            TextView t = new TextView(requireContext());
            String ext = FileNames.extension(a.name).toUpperCase(Locale.ROOT);
            t.setText((ext.isEmpty() ? "FILE" : ext) + "\n" + a.name);
            t.setMaxWidth(Ui.dp(box, 150));
            t.setMaxLines(2);
            t.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
            t.setTextSize(12.5f);
            t.setTextColor(requireContext().getColor(R.color.ink2));
            t.setGravity(Gravity.CENTER_VERTICAL);
            t.setPadding(Ui.dp(t, 12), 0, Ui.dp(t, 22), 0);
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(Ui.dp(t, 14));
            bg.setColor(requireContext().getColor(R.color.surface2));
            t.setBackground(bg);
            box.addView(t, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(box, 68)));
        }
        ImageButton close = new ImageButton(requireContext());
        close.setImageResource(R.drawable.ic_close);
        Ui.tint(close, requireContext().getColor(R.color.ink2));
        close.setBackground(null);
        close.setContentDescription("Remove");
        close.setPadding(Ui.dp(close, 5), Ui.dp(close, 5), Ui.dp(close, 5), Ui.dp(close, 5));
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(Ui.dp(box, 28), Ui.dp(box, 28), Gravity.TOP | Gravity.END);
        box.addView(close, clp);
        close.setOnClickListener(v -> {
            Haptics.play(v, Haptics.Kind.TOGGLE_OFF);
            pending.remove(a);
            renderPending();
        });
        return box;
    }

    private View skillChip(final String id) {
        Skills.Skill s = Skills.byId(id);
        TextView t = new TextView(requireContext());
        t.setText((s == null ? id : s.name) + "  \u00D7");
        t.setTextSize(13.5f);
        t.setGravity(Gravity.CENTER);
        t.setTextColor(requireContext().getColor(R.color.accent_on));
        t.setPadding(Ui.dp(t, 14), Ui.dp(t, 7), Ui.dp(t, 12), Ui.dp(t, 7));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(Ui.dp(t, 18));
        bg.setColor(Ui.accent(requireContext()));
        t.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(Ui.dp(t, 8));
        lp.gravity = Gravity.CENTER_VERTICAL;
        t.setLayoutParams(lp);
        Motion.press(t);
        t.setOnClickListener(v -> {
            Haptics.play(v, Haptics.Kind.TOGGLE_OFF);
            chipSkills.remove(id);
            renderPending();
        });
        return t;
    }

    private void snack(String text) {
        if (getView() == null || text == null) return;
        Snackbar.make(getView(), text, Snackbar.LENGTH_LONG).setAnchorView(composerWrap).show();
    }

    // ------------------------------------------------------------------ message actions

    @Override
    public void onCopy(Msg m) {
        Ui.copy(requireContext(), "answer", FileBlocks.textOnly(m.content));
        snack("Copied");
    }

    @Override
    public void onSpeak(Msg m) {
        speaker.toggle("msg" + m.id, PlainText.speakable(m.content));
    }

    @Override
    public void onRetry(Msg m, boolean harder) {
        stick = true;
        vm.regenerate(m.id, harder);
    }

    @Override
    public void onRoute(Msg m) {
        Ui.hideKeyboard(rv);
        RouteSheet.newInstance(m.id).show(getChildFragmentManager(), "route");
    }

    @Override
    public void onImage(Att a) {
        FileOps.open(requireContext(), a);
    }

    @Override
    public void onOpen(Att file) {
        FileOps.open(requireContext(), file);
    }

    @Override
    public void onShare(Att file) {
        FileOps.share(requireContext(), file);
    }

    @Override
    public void onMore(final Msg m, View anchor) {
        PopupMenu pm = new PopupMenu(requireContext(), anchor);
        Menu menu = pm.getMenu();
        menu.add(Menu.NONE, 1, 1, "Save as Word document");
        menu.add(Menu.NONE, 2, 2, "Save as PDF");
        menu.add(Menu.NONE, 3, 3, "Save as slides");
        menu.add(Menu.NONE, 4, 4, "Save as spreadsheet");
        menu.add(Menu.NONE, 5, 5, "Save as Markdown");
        menu.add(Menu.NONE, 6, 6, "Share text");
        pm.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1:
                    exportAs(m, "docx");
                    return true;
                case 2:
                    exportAs(m, "pdf");
                    return true;
                case 3:
                    exportAs(m, "pptx");
                    return true;
                case 4:
                    exportAs(m, "xlsx");
                    return true;
                case 5:
                    exportAs(m, "md");
                    return true;
                case 6:
                    FileOps.shareText(requireContext(), FileBlocks.textOnly(m.content), "");
                    return true;
                default:
                    return false;
            }
        });
        pm.show();
    }

    private void exportAs(Msg m, String type) {
        snack("Creating the file\u2026");
        vm.export(m.id, type, new ChatEngine.ExportCallback() {
            @Override
            public void onDone(final Att file) {
                if (!isAdded() || getView() == null) return;
                Haptics.play(rv, Haptics.Kind.DONE);
                Snackbar.make(getView(), "Saved " + file.name, Snackbar.LENGTH_LONG).setAnchorView(composerWrap)
                        .setAction("Open", v -> FileOps.open(requireContext(), file)).show();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                Haptics.play(rv, Haptics.Kind.ERROR);
                snack(message);
            }
        });
    }

    @Override
    public void onUserMenu(final Msg m, View anchor) {
        PopupMenu pm = new PopupMenu(requireContext(), anchor);
        pm.getMenu().add(Menu.NONE, 1, 1, "Copy");
        pm.getMenu().add(Menu.NONE, 2, 2, "Edit and resend");
        pm.getMenu().add(Menu.NONE, 3, 3, "Delete from here");
        pm.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1:
                    Ui.copy(requireContext(), "message", m.content);
                    snack("Copied");
                    return true;
                case 2:
                    pending.clear();
                    pending.addAll(m.atts());
                    input.setText(m.content);
                    input.setSelection(input.getText().length());
                    vm.deleteFrom(m.id);
                    renderPending();
                    input.requestFocus();
                    return true;
                case 3:
                    vm.deleteFrom(m.id);
                    return true;
                default:
                    return false;
            }
        });
        pm.show();
    }
}
