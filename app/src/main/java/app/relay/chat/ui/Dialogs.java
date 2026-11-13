package app.relay.chat.ui;

import android.app.Dialog;
import android.content.Context;
import android.text.InputType;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import app.relay.chat.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Small Material dialogs with the callbacks the screens need. */
public final class Dialogs {
    private Dialogs() {}

    public interface TextResult {
        void onText(String text);
    }

    public interface IndexResult {
        void onIndex(int index);
    }

    public static void input(Context c, String title, String hint, String initial, boolean multiline, String positive,
                             final TextResult result) {
        final EditText et = new EditText(c);
        et.setHint(hint);
        et.setText(initial == null ? "" : initial);
        et.setSelection(et.getText().length());
        et.setTextColor(c.getColor(R.color.ink));
        et.setHintTextColor(c.getColor(R.color.ink3));
        et.setInputType(multiline ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        if (multiline) {
            et.setMinLines(4);
            et.setGravity(Gravity.TOP | Gravity.START);
        } else {
            et.setSingleLine(true);
        }
        FrameLayout box = new FrameLayout(c);
        int pad = Ui.dp(c, 24);
        box.setPadding(pad, Ui.dp(c, 8), pad, 0);
        box.addView(et, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
        Dialog d = new MaterialAlertDialogBuilder(c)
                .setTitle(title)
                .setView(box)
                .setPositiveButton(positive, (dialog, which) -> result.onText(et.getText().toString().trim()))
                .setNegativeButton("Cancel", null)
                .show();
        if (d != null && d.getWindow() != null) {
            d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }
        et.requestFocus();
    }

    /** Single-choice list; picking an item closes the dialog and reports its index. */
    public static void choose(Context c, String title, String[] items, int current, final IndexResult result) {
        final Dialog[] holder = new Dialog[1];
        holder[0] = new MaterialAlertDialogBuilder(c)
                .setTitle(title)
                .setSingleChoiceItems(items, current, (dialog, which) -> {
                    dialog.dismiss();
                    result.onIndex(which);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    public static void confirm(Context c, String title, String message, String positive, final Runnable onYes) {
        new MaterialAlertDialogBuilder(c)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(positive, (dialog, which) -> onYes.run())
                .setNegativeButton("Cancel", null)
                .show();
    }
}
