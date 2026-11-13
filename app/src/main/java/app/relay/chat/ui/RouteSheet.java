package app.relay.chat.ui;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import app.relay.chat.R;
import app.relay.chat.core.model.Tier;
import app.relay.chat.data.Msg;
import app.relay.chat.engine.ChatEngine;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** "Why this model?": the routing explanation, backups used, usage numbers, and the escalation buttons. */
public final class RouteSheet extends BottomSheetDialogFragment {
    private static final String ARG_ID = "msg_id";

    public static RouteSheet newInstance(long msgId) {
        RouteSheet s = new RouteSheet();
        Bundle b = new Bundle();
        b.putLong(ARG_ID, msgId);
        s.setArguments(b);
        return s;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        final ChatViewModel vm = new ViewModelProvider(requireActivity()).get(ChatViewModel.class);
        long id = getArguments() == null ? 0 : getArguments().getLong(ARG_ID);
        Msg found = null;
        List<Msg> all = vm.messages.getValue();
        if (all != null) for (Msg m : all) if (m.id == id) found = m;
        final Msg m = found;

        LinearLayout col = new LinearLayout(requireContext());
        col.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(col, 24);
        col.setPadding(pad, Ui.dp(col, 12), pad, Ui.dp(col, 28));
        if (m == null) {
            col.addView(text("This answer is no longer available.", 15f, R.color.ink2, false));
            return col;
        }

        JSONObject route;
        try {
            route = new JSONObject(m.route);
        } catch (JSONException e) {
            route = new JSONObject();
        }
        Tier tier = Tier.parse(m.tier, Tier.BALANCED);
        boolean auto = route.optBoolean("auto", true);

        LinearLayout head = new LinearLayout(requireContext());
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(android.view.Gravity.CENTER_VERTICAL);
        OrbView orb = new OrbView(requireContext());
        orb.setTier(tier, false);
        head.addView(orb, new LinearLayout.LayoutParams(Ui.dp(col, 40), Ui.dp(col, 40)));
        LinearLayout titles = new LinearLayout(requireContext());
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(Ui.dp(col, 12), 0, 0, 0);
        titles.addView(text(m.modelLabel.isEmpty() ? "Relay" : m.modelLabel, 20f, R.color.ink, true));
        titles.addView(text((auto ? "Picked automatically" : "Chosen by you") + " \u00B7 " + tier.label() + " tier", 13.5f, R.color.ink3, false));
        head.addView(titles);
        col.addView(head);

        JSONArray reasons = route.optJSONArray("reasons");
        if (reasons != null && reasons.length() > 0) {
            col.addView(section("Why"));
            for (int i = 0; i < reasons.length(); i++) col.addView(text("\u2022  " + reasons.optString(i), 15f, R.color.ink2, false));
        }
        if (!m.escalatedFrom.isEmpty()) {
            col.addView(section("Escalated"));
            col.addView(text("Stepped up from " + m.escalatedFrom + " because the request needed more reasoning.", 15f, R.color.ink2, false));
        }
        JSONArray fb = route.optJSONArray("fallbacks");
        if (fb != null && fb.length() > 0) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < fb.length(); i++) {
                String fid = fb.optString(i);
                if (fid.startsWith("openrouter/")) continue;
                if (sb.length() > 0) sb.append(", ");
                sb.append(ChatEngine.prettify(fid));
            }
            if (sb.length() > 0) {
                col.addView(section("Backups"));
                col.addView(text(sb + " stood by in case the first model was busy.", 15f, R.color.ink2, false));
            }
        }
        StringBuilder use = new StringBuilder();
        if (m.durationMs > 0) use.append(String.format(Locale.US, "%.1f s", m.durationMs / 1000.0));
        if (m.promptTokens > 0 || m.completionTokens > 0) {
            if (use.length() > 0) use.append(" \u00B7 ");
            use.append(m.promptTokens).append(" in, ").append(m.completionTokens).append(" out");
        }
        if (m.cost > 0) use.append(String.format(Locale.US, " \u00B7 $%.4f", m.cost));
        if (use.length() > 0) {
            col.addView(section("Usage"));
            col.addView(text(use.toString(), 15f, R.color.ink2, false));
        }

        LinearLayout buttons = new LinearLayout(requireContext());
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = Ui.dp(col, 22);
        buttons.addView(button("Try again", false, v -> {
            dismiss();
            vm.regenerate(m.id, false);
        }), new LinearLayout.LayoutParams(0, Ui.dp(col, 48), 1f));
        if (tier != Tier.DEEP) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(col, 48), 1f);
            lp.setMarginStart(Ui.dp(col, 10));
            buttons.addView(button("Think harder", true, v -> {
                Haptics.play(v, Haptics.Kind.ESCALATE);
                dismiss();
                vm.regenerate(m.id, true);
            }), lp);
        }
        col.addView(buttons, blp);
        return col;
    }

    private TextView text(String s, float sp, int colorRes, boolean bold) {
        TextView t = new TextView(requireContext());
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(requireContext().getColor(colorRes));
        t.setLineSpacing(0f, 1.2f);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        return t;
    }

    private TextView section(String s) {
        TextView t = text(s.toUpperCase(Locale.ROOT), 12f, R.color.ink3, true);
        t.setLetterSpacing(0.08f);
        t.setPadding(0, Ui.dp(t, 20), 0, Ui.dp(t, 4));
        return t;
    }

    private TextView button(String label, boolean primary, View.OnClickListener l) {
        TextView t = text(label, 15f, primary ? R.color.accent_on : R.color.ink, true);
        t.setGravity(android.view.Gravity.CENTER);
        t.setBackgroundResource(primary ? R.drawable.bg_btn_primary : R.drawable.bg_btn_secondary);
        Motion.press(t);
        t.setOnClickListener(l);
        return t;
    }
}
