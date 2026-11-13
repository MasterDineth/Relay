package app.relay.chat.ui;

import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import app.relay.chat.R;
import app.relay.chat.RelayApp;
import app.relay.chat.core.docs.FileNames;
import app.relay.chat.core.model.Tier;
import app.relay.chat.data.Att;
import app.relay.chat.data.Msg;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** The conversation list: right-aligned bubbles for you, open text with a route header for the assistant. */
public final class MessageAdapter extends ListAdapter<Msg, RecyclerView.ViewHolder> {
    public interface Callbacks extends FileCardView.Actions {
        void onCopy(Msg m);

        void onSpeak(Msg m);

        /** @param harder true for "Think harder" (one tier up), false for a plain retry */
        void onRetry(Msg m, boolean harder);

        void onMore(Msg m, View anchor);

        void onRoute(Msg m);

        void onUserMenu(Msg m, View anchor);

        void onImage(Att a);
    }

    private static final int T_USER = 0, T_ASSISTANT = 1;

    private static final DiffUtil.ItemCallback<Msg> DIFF = new DiffUtil.ItemCallback<Msg>() {
        @Override
        public boolean areItemsTheSame(Msg a, Msg b) {
            return a.id == b.id;
        }

        @Override
        public boolean areContentsTheSame(Msg a, Msg b) {
            return a.content.equals(b.content) && a.reasoning.equals(b.reasoning) && a.status.equals(b.status)
                    && a.error.equals(b.error) && a.modelId.equals(b.modelId) && a.modelLabel.equals(b.modelLabel)
                    && a.tier.equals(b.tier) && a.attsJson.equals(b.attsJson) && a.escalatedFrom.equals(b.escalatedFrom)
                    && a.route.equals(b.route) && a.completionTokens == b.completionTokens && a.durationMs == b.durationMs;
        }
    };

    private final Callbacks cb;
    private final RelayApp app;
    private final Set<Long> seen = new HashSet<>();
    private final Set<Long> expanded = new HashSet<>();
    private boolean firstSubmit = true;
    private long lastAssistantId;
    private long speakingId;
    private boolean generating;

    public MessageAdapter(RelayApp app, Callbacks cb) {
        super(DIFF);
        this.app = app;
        this.cb = cb;
    }

    public void reset() {
        seen.clear();
        expanded.clear();
        firstSubmit = true;
    }

    public void submit(List<Msg> list, Runnable committed) {
        lastAssistantId = 0;
        for (Msg m : list) if (!m.isUser()) lastAssistantId = m.id;
        if (firstSubmit) {
            for (Msg m : list) seen.add(m.id);
            firstSubmit = false;
        }
        submitList(list, committed);
    }

    public void setGenerating(boolean g) {
        if (generating == g) return;
        generating = g;
        notifyDataSetChanged();
    }

    public void setSpeaking(long id) {
        if (speakingId == id) return;
        speakingId = id;
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return getItem(position).isUser() ? T_USER : T_ASSISTANT;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(parent.getContext());
        if (viewType == T_USER) return new UserVH(inf.inflate(R.layout.item_msg_user, parent, false));
        return new AssistantVH(inf.inflate(R.layout.item_msg_assistant, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int position) {
        Msg m = getItem(position);
        if (h instanceof UserVH) ((UserVH) h).bind(m);
        else ((AssistantVH) h).bind(m);
    }

    @Override
    public void onViewAttachedToWindow(@NonNull RecyclerView.ViewHolder h) {
        super.onViewAttachedToWindow(h);
        int pos = h.getBindingAdapterPosition();
        if (pos == RecyclerView.NO_POSITION) return;
        long id = getItem(pos).id;
        if (seen.add(id)) Motion.slideUpIn(h.itemView, 14, 0);
    }

    @Override
    public void onViewRecycled(@NonNull RecyclerView.ViewHolder h) {
        h.itemView.animate().cancel();
        h.itemView.setAlpha(1f);
        h.itemView.setTranslationY(0f);
        super.onViewRecycled(h);
    }

    // ------------------------------------------------------------------ user bubble

    private final class UserVH extends RecyclerView.ViewHolder {
        final TextView bubble;
        final LinearLayout attRow;

        UserVH(View v) {
            super(v);
            bubble = v.findViewById(R.id.bubble);
            attRow = v.findViewById(R.id.att_row);
        }

        void bind(final Msg m) {
            bubble.setVisibility(m.content.isEmpty() ? View.GONE : View.VISIBLE);
            Ui.setText(bubble, m.content);
            View.OnLongClickListener lc = v -> {
                Haptics.play(v, Haptics.Kind.LONG_PRESS);
                cb.onUserMenu(m, v);
                return true;
            };
            bubble.setOnLongClickListener(lc);
            attRow.removeAllViews();
            List<Att> atts = m.atts();
            attRow.setVisibility(atts.isEmpty() ? View.GONE : View.VISIBLE);
            for (final Att a : atts) {
                if (a.isImage()) {
                    ImageView iv = new ImageView(itemView.getContext());
                    iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    iv.setClipToOutline(true);
                    GradientDrawable bg = new GradientDrawable();
                    bg.setCornerRadius(Ui.dp(iv, 14));
                    bg.setColor(itemView.getContext().getColor(R.color.surface2));
                    iv.setBackground(bg);
                    iv.setOutlineProvider(android.view.ViewOutlineProvider.BACKGROUND);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(iv, 96), Ui.dp(iv, 96));
                    lp.setMarginStart(Ui.dp(iv, 6));
                    lp.bottomMargin = Ui.dp(iv, 6);
                    attRow.addView(iv, lp);
                    Thumbs.load(iv, a.path, 360);
                    iv.setOnClickListener(v -> cb.onImage(a));
                    iv.setOnLongClickListener(lc);
                } else {
                    attRow.addView(docChip(a, lc));
                }
            }
        }

        private View docChip(final Att a, View.OnLongClickListener lc) {
            TextView t = new TextView(itemView.getContext());
            String ext = FileNames.extension(a.name).toUpperCase(Locale.ROOT);
            t.setText((ext.isEmpty() ? "FILE" : ext) + "  " + a.name);
            t.setSingleLine(true);
            t.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
            t.setMaxWidth(Ui.dp(t, 220));
            t.setTextSize(13f);
            t.setTextColor(itemView.getContext().getColor(R.color.ink2));
            t.setPadding(Ui.dp(t, 12), Ui.dp(t, 8), Ui.dp(t, 12), Ui.dp(t, 8));
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(Ui.dp(t, 14));
            bg.setColor(itemView.getContext().getColor(R.color.surface2));
            t.setBackground(bg);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginStart(Ui.dp(t, 6));
            lp.bottomMargin = Ui.dp(t, 6);
            t.setLayoutParams(lp);
            t.setOnLongClickListener(lc);
            return t;
        }
    }

    // ------------------------------------------------------------------ assistant answer

    private final class AssistantVH extends RecyclerView.ViewHolder {
        final View headRow, reasoningBox, reasoningHeader, errorBox;
        final OrbView orb;
        final TextView modelName, reasoningTitle, reasoningText, statusText, noticeText, errorTitle, errorText, errorRetry, meta;
        final ImageView boltIcon, chevron;
        final MessageContentView content;
        final ImageButton copy, speak, think, retry, more;
        final View actions;

        AssistantVH(View v) {
            super(v);
            headRow = v.findViewById(R.id.head_row);
            orb = v.findViewById(R.id.orb);
            modelName = v.findViewById(R.id.model_name);
            boltIcon = v.findViewById(R.id.escalated_icon);
            reasoningBox = v.findViewById(R.id.reasoning_box);
            reasoningHeader = v.findViewById(R.id.reasoning_header);
            reasoningTitle = v.findViewById(R.id.reasoning_title);
            chevron = v.findViewById(R.id.reasoning_chevron);
            reasoningText = v.findViewById(R.id.reasoning_text);
            content = v.findViewById(R.id.content);
            statusText = v.findViewById(R.id.status_text);
            noticeText = v.findViewById(R.id.notice_text);
            errorBox = v.findViewById(R.id.error_box);
            errorTitle = v.findViewById(R.id.error_title);
            errorText = v.findViewById(R.id.error_text);
            errorRetry = v.findViewById(R.id.error_retry);
            actions = v.findViewById(R.id.actions);
            copy = v.findViewById(R.id.btn_copy);
            speak = v.findViewById(R.id.btn_speak);
            think = v.findViewById(R.id.btn_think);
            retry = v.findViewById(R.id.btn_retry);
            more = v.findViewById(R.id.btn_more);
            meta = v.findViewById(R.id.meta_text);
            for (View b : new View[]{copy, speak, think, retry, more, errorRetry}) Motion.press(b);
        }

        void bind(final Msg m) {
            boolean streaming = m.isStreaming();
            boolean hasText = !m.content.trim().isEmpty();
            boolean isLast = m.id == lastAssistantId;

            orb.setTier(Tier.parse(m.tier, Tier.BALANCED), false);
            orb.setMode(streaming ? OrbView.Mode.ACTIVE : OrbView.Mode.IDLE);
            Ui.setText(modelName, m.modelLabel.isEmpty() ? "Relay" : m.modelLabel);
            boltIcon.setVisibility(m.escalatedFrom.isEmpty() ? View.GONE : View.VISIBLE);
            headRow.setOnClickListener(v -> {
                Haptics.play(v, Haptics.Kind.TAP);
                cb.onRoute(m);
            });

            // reasoning (only when the model shared it and the user wants to see it)
            boolean showReasoning = app.prefs.showReasoning() && !m.reasoning.trim().isEmpty();
            reasoningBox.setVisibility(showReasoning ? View.VISIBLE : View.GONE);
            if (showReasoning) {
                final boolean open = expanded.contains(m.id);
                Ui.setText(reasoningTitle, streaming && !hasText ? "Thinking\u2026" : "Thought process");
                chevron.setRotation(open ? 180f : 0f);
                reasoningText.setVisibility(open ? View.VISIBLE : View.GONE);
                if (open) Ui.setText(reasoningText, m.reasoning.trim());
                reasoningHeader.setOnClickListener(v -> {
                    Haptics.play(v, Haptics.Kind.SELECT);
                    if (!expanded.remove(m.id)) expanded.add(m.id);
                    notifyDataSetChanged();
                });
            }

            // answer
            boolean hasAtts = false;
            for (Att a : m.atts()) if (Att.FILE.equals(a.kind)) hasAtts = true;
            boolean hasFileBlock = m.content.toLowerCase(Locale.ROOT).contains("<file");
            content.setVisibility(hasText || hasAtts || hasFileBlock ? View.VISIBLE : View.GONE);
            if (hasText || hasAtts || hasFileBlock) content.bind(m.content, m.atts(), cb);
            else content.removeAllViews();

            // status line
            String status = "";
            if (streaming && !hasText && !showReasoning) status = "Waiting for " + (m.modelLabel.isEmpty() ? "a model" : m.modelLabel) + "\u2026";
            else if (Msg.STOPPED.equals(m.status)) status = "Stopped";
            statusText.setVisibility(status.isEmpty() ? View.GONE : View.VISIBLE);
            Ui.setText(statusText, status);

            boolean isError = Msg.ERROR.equals(m.status) && !m.error.isEmpty();
            errorBox.setVisibility(isError ? View.VISIBLE : View.GONE);
            if (isError) {
                int nl = m.error.indexOf('\n');
                Ui.setText(errorTitle, nl > 0 ? m.error.substring(0, nl) : "Something went wrong");
                Ui.setText(errorText, nl > 0 ? m.error.substring(nl + 1) : m.error);
                errorRetry.setOnClickListener(v -> {
                    Haptics.play(v, Haptics.Kind.TAP);
                    cb.onRetry(m, false);
                });
            }
            boolean notice = !isError && !m.error.isEmpty() && !streaming;
            noticeText.setVisibility(notice ? View.VISIBLE : View.GONE);
            if (notice) Ui.setText(noticeText, m.error.substring(m.error.indexOf('\n') + 1));

            // actions
            boolean showActions = !streaming && !(isError && !hasText);
            actions.setVisibility(showActions ? View.VISIBLE : View.GONE);
            if (showActions) {
                copy.setVisibility(hasText ? View.VISIBLE : View.GONE);
                speak.setVisibility(hasText ? View.VISIBLE : View.GONE);
                more.setVisibility(hasText ? View.VISIBLE : View.GONE);
                retry.setVisibility(isLast && !generating ? View.VISIBLE : View.GONE);
                think.setVisibility(isLast && !generating && !"DEEP".equals(m.tier) ? View.VISIBLE : View.GONE);
                Ui.tint(speak, speakingId == m.id ? Ui.accent(itemView.getContext()) : itemView.getContext().getColor(R.color.ink3));
                speak.setImageResource(speakingId == m.id ? R.drawable.ic_stop_small : R.drawable.ic_volume);
                copy.setOnClickListener(v -> {
                    Haptics.play(v, Haptics.Kind.SELECT);
                    cb.onCopy(m);
                });
                speak.setOnClickListener(v -> {
                    Haptics.play(v, Haptics.Kind.TAP);
                    cb.onSpeak(m);
                });
                retry.setOnClickListener(v -> {
                    Haptics.play(v, Haptics.Kind.TAP);
                    cb.onRetry(m, false);
                });
                think.setOnClickListener(v -> {
                    Haptics.play(v, Haptics.Kind.ESCALATE);
                    cb.onRetry(m, true);
                });
                more.setOnClickListener(v -> {
                    Haptics.play(v, Haptics.Kind.TAP);
                    cb.onMore(m, v);
                });
                String info = "";
                if (Msg.DONE.equals(m.status) && m.durationMs > 0) {
                    info = String.format(Locale.US, "%.1f s", m.durationMs / 1000.0);
                    if (m.completionTokens > 0) info += " \u00B7 " + m.completionTokens + " tokens";
                }
                meta.setVisibility(info.isEmpty() ? View.GONE : View.VISIBLE);
                Ui.setText(meta, info);
            }
        }
    }
}
