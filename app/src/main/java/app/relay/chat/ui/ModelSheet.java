package app.relay.chat.ui;

import android.app.Dialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import app.relay.chat.R;
import app.relay.chat.RelayApp;
import app.relay.chat.core.model.ModelInfo;
import app.relay.chat.core.model.RoutePrefs;
import app.relay.chat.core.model.Tier;
import app.relay.chat.core.route.ModelScorer;
import app.relay.chat.data.Chat;
import app.relay.chat.engine.ModelStore;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.snackbar.Snackbar;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Model picker: Auto (with routing preferences) or Manual (searchable, filterable list of every model). */
public final class ModelSheet extends BottomSheetDialogFragment {
    private ChatViewModel vm;
    private RelayApp app;
    private View autoPanel, manualPanel, root;
    private ModelAdapter adapter;
    private TextView catalogStatus, empty;
    private String query = "";
    private boolean fVision, fReasoning, fFav, fFree = true;
    private final ModelStore.Listener listener = new ModelStore.Listener() {
        @Override
        public void onModelsChanged() {
            if (!isAdded() || root == null) return;
            refreshList();
            updateStatus();
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        vm = new ViewModelProvider(requireActivity()).get(ChatViewModel.class);
        app = vm.app();
        root = inflater.inflate(R.layout.sheet_model, container, false);
        autoPanel = root.findViewById(R.id.auto_panel);
        manualPanel = root.findViewById(R.id.manual_panel);
        catalogStatus = root.findViewById(R.id.catalog_status);
        empty = root.findViewById(R.id.model_empty);

        Chat c = vm.chat.getValue();
        boolean auto = c == null || c.isAuto();

        SegmentedControl modeSeg = root.findViewById(R.id.mode_seg);
        modeSeg.setItems("Auto", "Manual");
        modeSeg.setSelected(auto ? 0 : 1, false);
        autoPanel.setVisibility(auto ? View.VISIBLE : View.GONE);
        manualPanel.setVisibility(auto ? View.GONE : View.VISIBLE);
        modeSeg.setOnSelect(new SegmentedControl.OnSelect() {
            @Override
            public void onSelect(int index) {
                if (index == 0) vm.setMode(Chat.AUTO, "");
                View show = index == 0 ? autoPanel : manualPanel;
                View hide = index == 0 ? manualPanel : autoPanel;
                hide.setVisibility(View.GONE);
                Motion.fadeIn(show, 200);
            }
        });

        buildAuto(inflater);
        buildManual(inflater);
        updateStatus();

        View refresh = root.findViewById(R.id.btn_refresh);
        Motion.press(refresh);
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Haptics.play(v, Haptics.Kind.TAP);
                app.models.refreshAsync();
                updateStatus();
            }
        });
        return root;
    }

    // ------------------------------------------------------------------ auto

    private void buildAuto(LayoutInflater inf) {
        ((TextView) root.findViewById(R.id.auto_desc)).setText(
                "Relay reads each message, picks the best free model for it, retries on a backup if one is busy, and steps up to a "
                        + "stronger model when a question needs more thinking.");
        SegmentedControl bias = root.findViewById(R.id.bias_seg);
        bias.setItems("Speed", "Balanced", "Quality");
        RoutePrefs.Bias b = app.prefs.bias();
        bias.setSelected(b == RoutePrefs.Bias.SPEED ? 0 : b == RoutePrefs.Bias.QUALITY ? 2 : 1, false);
        bias.setOnSelect(new SegmentedControl.OnSelect() {
            @Override
            public void onSelect(int index) {
                app.prefs.setBias(index == 0 ? RoutePrefs.Bias.SPEED : index == 2 ? RoutePrefs.Bias.QUALITY : RoutePrefs.Bias.BALANCED);
            }
        });
        LinearLayout rows = root.findViewById(R.id.auto_rows);
        Rows.switchRow(inf, rows, "Step up when needed", "Small models can hand a hard question to a stronger one.",
                app.prefs.selfEscalation(), new Rows.OnToggle() {
                    @Override
                    public void onToggle(boolean checked) {
                        app.prefs.setSelfEscalation(checked);
                    }
                });
        Rows.switchRow(inf, rows, "Allow paid models", "Off keeps Auto strictly free. Paid models show their price.",
                app.prefs.allowPaid(), new Rows.OnToggle() {
                    @Override
                    public void onToggle(boolean checked) {
                        app.prefs.setAllowPaid(checked);
                        refreshList();
                    }
                });
    }

    // ------------------------------------------------------------------ manual

    private void buildManual(LayoutInflater inf) {
        RecyclerView rv = root.findViewById(R.id.model_list);
        int maxH = (int) (getResources().getDisplayMetrics().heightPixels * 0.44f);
        ViewGroup.LayoutParams lp = rv.getLayoutParams();
        lp.height = Math.min(Ui.dp(rv, 380), maxH);
        rv.setLayoutParams(lp);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ModelAdapter();
        rv.setAdapter(adapter);

        EditText search = root.findViewById(R.id.model_search);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable e) {
                query = e.toString().trim().toLowerCase(Locale.ROOT);
                refreshList();
            }
        });
        LinearLayout filters = root.findViewById(R.id.filter_row);
        if (app.prefs.allowPaid()) {
            filters.addView(Rows.chip(requireContext(), "Free only", fFree, new Rows.OnToggle() {
                @Override
                public void onToggle(boolean checked) {
                    fFree = checked;
                    refreshList();
                }
            }));
        }
        filters.addView(Rows.chip(requireContext(), "Vision", false, new Rows.OnToggle() {
            @Override
            public void onToggle(boolean checked) {
                fVision = checked;
                refreshList();
            }
        }));
        filters.addView(Rows.chip(requireContext(), "Reasoning", false, new Rows.OnToggle() {
            @Override
            public void onToggle(boolean checked) {
                fReasoning = checked;
                refreshList();
            }
        }));
        filters.addView(Rows.chip(requireContext(), "Starred", false, new Rows.OnToggle() {
            @Override
            public void onToggle(boolean checked) {
                fFav = checked;
                refreshList();
            }
        }));
        refreshList();
    }

    private void refreshList() {
        if (adapter == null) return;
        List<ModelInfo> all = app.models.usable(app.prefs.allowPaid());
        final Set<String> favs = app.prefs.favorites();
        final Set<String> blocked = app.prefs.blocked();
        final long nowSec = System.currentTimeMillis() / 1000;
        List<ModelInfo> out = new ArrayList<>();
        for (ModelInfo m : all) {
            if (blocked.contains(m.id)) continue;
            if (fFree && app.prefs.allowPaid() && !m.free) continue;
            if (fVision && !m.supportsImages()) continue;
            if (fReasoning && !m.supportsReasoning()) continue;
            if (fFav && !favs.contains(m.id)) continue;
            if (!query.isEmpty() && !(m.name + " " + m.id).toLowerCase(Locale.ROOT).contains(query)) continue;
            out.add(m);
        }
        Collections.sort(out, new Comparator<ModelInfo>() {
            @Override
            public int compare(ModelInfo a, ModelInfo b) {
                boolean fa = favs.contains(a.id);
                boolean fb = favs.contains(b.id);
                if (fa != fb) return fa ? -1 : 1;
                int c = Double.compare(ModelScorer.strength(b, nowSec), ModelScorer.strength(a, nowSec));
                return c != 0 ? c : a.shortName().compareToIgnoreCase(b.shortName());
            }
        });
        Chat c = vm.chat.getValue();
        adapter.set(out, c != null && !c.isAuto() ? c.manualModel : "", favs, nowSec);
        empty.setVisibility(out.isEmpty() ? View.VISIBLE : View.GONE);
        empty.setText(all.isEmpty() ? "No models loaded yet. Tap Refresh." : "No models match.");
    }

    private void updateStatus() {
        ModelStore ms = app.models;
        String s;
        if (ms.isRefreshing()) {
            s = "Updating the model list\u2026";
        } else if (ms.all().isEmpty()) {
            s = ms.lastError().isEmpty() ? "No models yet" : ms.lastError();
        } else {
            int free = ms.usable(false).size();
            s = free + " free models \u00B7 updated " + ago(ms.updatedAt());
            if (!ms.lastError().isEmpty()) s = ms.lastError();
        }
        catalogStatus.setText(s);
    }

    static String ago(long t) {
        long d = Math.max(0, System.currentTimeMillis() - t);
        if (d < 90_000) return "just now";
        if (d < 3_600_000) return (d / 60_000) + " min ago";
        if (d < 86_400_000) return (d / 3_600_000) + " h ago";
        return (d / 86_400_000) + " d ago";
    }

    static Tier tierOf(ModelInfo m, long nowSec) {
        double s = ModelScorer.strength(m, nowSec);
        if ((m.supportsReasoning() && s >= 60) || s >= 80) return Tier.DEEP;
        if (s >= 58) return Tier.BALANCED;
        return Tier.FAST;
    }

    // ------------------------------------------------------------------ list

    private final class ModelAdapter extends RecyclerView.Adapter<ModelAdapter.VH> {
        private List<ModelInfo> items = new ArrayList<>();
        private String selected = "";
        private Set<String> favs = new HashSet<>();
        private long nowSec;

        void set(List<ModelInfo> list, String selectedId, Set<String> favorites, long now) {
            items = list;
            selected = selectedId;
            favs = favorites;
            nowSec = now;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_model, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            h.bind(items.get(position));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        final class VH extends RecyclerView.ViewHolder {
            final View row, dot;
            final TextView name, sub;
            final ImageView check;
            final ImageButton star;

            VH(View v) {
                super(v);
                row = v;
                dot = v.findViewById(R.id.m_dot);
                name = v.findViewById(R.id.m_name);
                sub = v.findViewById(R.id.m_sub);
                check = v.findViewById(R.id.m_check);
                star = v.findViewById(R.id.m_star);
                Motion.press(star);
            }

            void bind(final ModelInfo m) {
                Ui.dot(dot, Ui.tierColor(row.getContext(), tierOf(m, nowSec)));
                name.setText(m.shortName());
                sub.setText(subtitle(m));
                check.setVisibility(m.id.equals(selected) ? View.VISIBLE : View.GONE);
                row.setBackgroundResource(m.id.equals(selected) ? R.drawable.bg_row_selected : R.drawable.bg_ripple_round);
                boolean fav = favs.contains(m.id);
                star.setImageResource(fav ? R.drawable.ic_star_fill : R.drawable.ic_star);
                star.setImageTintList(android.content.res.ColorStateList.valueOf(
                        row.getContext().getColor(fav ? R.color.tier_deep : R.color.ink3)));
                row.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Haptics.play(v, Haptics.Kind.SELECT);
                        vm.setMode(Chat.MANUAL, m.id);
                        dismiss();
                    }
                });
                row.setOnLongClickListener(new View.OnLongClickListener() {
                    @Override
                    public boolean onLongClick(View v) {
                        Haptics.play(v, Haptics.Kind.LONG_PRESS);
                        final Set<String> blocked = app.prefs.blocked();
                        blocked.add(m.id);
                        app.prefs.setBlocked(blocked);
                        refreshList();
                        Snackbar.make(root, m.shortName() + " hidden from Auto and this list", Snackbar.LENGTH_LONG)
                                .setAction("Undo", new View.OnClickListener() {
                                    @Override
                                    public void onClick(View u) {
                                        Set<String> b = app.prefs.blocked();
                                        b.remove(m.id);
                                        app.prefs.setBlocked(b);
                                        refreshList();
                                    }
                                }).show();
                        return true;
                    }
                });
                star.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        boolean now = app.prefs.toggleFavorite(m.id);
                        Haptics.play(v, now ? Haptics.Kind.TOGGLE_ON : Haptics.Kind.TOGGLE_OFF);
                        favs = app.prefs.favorites();
                        int pos = getBindingAdapterPosition();
                        if (pos != RecyclerView.NO_POSITION) notifyItemChanged(pos);
                    }
                });
            }

            String subtitle(ModelInfo m) {
                StringBuilder sb = new StringBuilder(m.author());
                if (!m.contextLabel().isEmpty()) sb.append(" \u00B7 ").append(m.contextLabel()).append(" context");
                if (m.supportsImages()) sb.append(" \u00B7 Vision");
                if (m.supportsReasoning()) sb.append(" \u00B7 Reasoning");
                if (!m.free && !Double.isNaN(m.promptPrice)) {
                    sb.append(String.format(Locale.US, " \u00B7 $%.2f/M in", m.promptPrice * 1_000_000.0));
                }
                return sb.toString();
            }
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        app.models.addListener(listener);
        Dialog d = getDialog();
        if (d instanceof BottomSheetDialog) {
            FrameLayout sheet = d.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (sheet != null) {
                BottomSheetBehavior<FrameLayout> b = BottomSheetBehavior.from(sheet);
                b.setState(BottomSheetBehavior.STATE_EXPANDED);
                b.setSkipCollapsed(true);
            }
        }
    }

    @Override
    public void onStop() {
        app.models.removeListener(listener);
        super.onStop();
    }
}
