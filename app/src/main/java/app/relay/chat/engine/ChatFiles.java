package app.relay.chat.engine;

import android.content.Context;
import java.io.File;

/** Helpers for chat file and attachment storage operations. */
public final class ChatFiles {
    private ChatFiles() {}

    /** "Plan.docx" -> "Plan (2).docx" when "Plan.docx" already exists; never overwrites. */
    public static File unique(File dir, String name) {
        File f = new File(dir, name);
        if (!f.exists()) return f;
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name;
        String ext = dot > 0 ? name.substring(dot) : "";
        int n = 2;
        while (true) {
            File candidate = new File(dir, base + " (" + n + ")" + ext);
            if (!candidate.exists()) return candidate;
            n++;
        }
    }

    /** Deletes all chat attachments across all conversations. */
    public static void deleteAll(Context context) {
        FileOps.deleteAllChatFiles(context);
    }

    /** Deletes attachments for a specific chat. */
    public static void deleteChat(Context context, long chatId) {
        FileOps.deleteChatFiles(context, chatId);
    }
}
