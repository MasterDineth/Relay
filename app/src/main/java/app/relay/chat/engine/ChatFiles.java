package app.relay.chat.engine;

import java.io.File;

/** File-name helpers shared by the engine and the attachment code. */
final class ChatFiles {
    private ChatFiles() {}

    /** "Plan.docx" -> "Plan (2).docx" when "Plan.docx" already exists; never overwrites. */
    static File unique(File dir, String name) {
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
}
