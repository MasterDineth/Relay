package app.relay.chat.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import app.relay.chat.R;
import app.relay.chat.core.chat.Skills;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/** "+" sheet: camera, photos, files, and the skill chips that tell the model which kind of file to create. */
public final class AttachSheet extends BottomSheetDialogFragment {
    public static final String RESULT = "attach_result";
    public static final String KEY_ACTION = "action";
    public static final String KEY_SKILLS = "skills";

    private final Set<String> selected = new HashSet<>();

    public static AttachSheet newInstance(Set<String> skills) {
        AttachSheet s = new AttachSheet();
        Bundle b = new Bundle();
        b.putStringArray(KEY_SKILLS, skills.toArray(new String[0]));
        s.setArguments(b);
        return s;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        View v = inflater.inflate(R.layout.sheet_attach, container, false);
        Bundle args = getArguments();
        if (args != null && args.getStringArray(KEY_SKILLS) != null) {
            for (String s : args.getStringArray(KEY_SKILLS)) selected.add(s);
        }
        bindAction(v, R.id.act_camera, "camera");
        bindAction(v, R.id.act_photos, "photos");
        bindAction(v, R.id.act_files, "files");
        LinearLayout chips = v.findViewById(R.id.skill_chips);
        for (final Skills.Skill s : Skills.all()) {
            chips.addView(Rows.chip(requireContext(), s.name, selected.contains(s.id), on -> {
                if (on) selected.add(s.id);
                else selected.remove(s.id);
                send("skills");
            }));
        }
        return v;
    }

    private void bindAction(View root, int id, final String action) {
        View row = root.findViewById(id);
        Motion.press(row);
        row.setOnClickListener(x -> {
            Haptics.play(x, Haptics.Kind.SELECT);
            send(action);
            dismiss();
        });
    }

    private void send(String action) {
        Bundle b = new Bundle();
        b.putString(KEY_ACTION, action);
        b.putStringArray(KEY_SKILLS, new ArrayList<>(selected).toArray(new String[0]));
        getParentFragmentManager().setFragmentResult(RESULT, b);
    }
}
