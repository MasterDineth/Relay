package app.relay.chat.core.docs;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** File-name hygiene for model-supplied names (no paths, no surprises). */
public final class FileNames {
    private FileNames() {}

    public static final Set<String> TEXT_EXT = new HashSet<>(Arrays.asList(
            "md", "txt", "csv", "tsv", "json", "html", "htm", "xml", "yaml", "yml", "py", "java", "kt", "js", "ts",
            "css", "sql", "sh", "c", "cpp", "h", "cs", "go", "rs", "rb", "php", "swift", "ini", "toml", "log", "tex",
            "srt", "gradle", "properties", "bat", "ps1", "r", "dart", "lua", "jsx", "tsx", "vue", "svg"));
    public static final Set<String> OFFICE_EXT = new HashSet<>(Arrays.asList("docx", "pptx", "xlsx", "pdf"));

    public static String extension(String name) {
        if (name == null) return "";
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) return "";
        return name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    /** Maps loose format words ("word", "powerpoint", "excel", ".docx") to an extension, or "" when unknown. */
    public static String normalizeType(String type) {
        if (type == null) return "";
        String t = type.trim().toLowerCase(Locale.ROOT);
        if (t.startsWith(".")) t = t.substring(1);
        switch (t) {
            case "word":
            case "doc":
            case "document":
                return "docx";
            case "powerpoint":
            case "ppt":
            case "slides":
            case "presentation":
            case "deck":
                return "pptx";
            case "excel":
            case "xls":
            case "spreadsheet":
            case "sheet":
                return "xlsx";
            case "markdown":
                return "md";
            case "text":
                return "txt";
            case "htm":
                return "html";
            default:
                return (OFFICE_EXT.contains(t) || TEXT_EXT.contains(t)) ? t : "";
        }
    }

    /** Returns a safe file name that always ends in an extension the app can write. */
    public static String sanitize(String rawName, String type) {
        String name = rawName == null ? "" : rawName.trim();
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (slash >= 0) name = name.substring(slash + 1);
        name = name.replaceAll("[\\p{Cntrl}<>:\"|?*]", " ").replaceAll("\\s+", " ").trim();
        while (name.startsWith(".")) name = name.substring(1).trim();
        String ext = extension(name);
        String typeExt = normalizeType(type);
        String base = ext.isEmpty() ? name : name.substring(0, name.length() - ext.length() - 1);
        if (base.length() > 80) base = base.substring(0, 80).trim();
        base = base.replaceAll("[. ]+$", "");
        if (base.isEmpty()) base = "document";
        boolean known = OFFICE_EXT.contains(ext) || TEXT_EXT.contains(ext);
        if (!known) {
            if (!typeExt.isEmpty()) {
                // a name without a usable extension (or a stray dot inside the title) takes the declared type
                if (!ext.isEmpty()) base = base + "." + ext;
                ext = typeExt;
            } else {
                if (!ext.isEmpty()) base = base + "." + ext;
                ext = "txt";
            }
        } else if (!typeExt.isEmpty() && OFFICE_EXT.contains(typeExt) && !typeExt.equals(ext)) {
            // declared an Office type but named it differently: the declared type wins
            base = base + "." + ext;
            ext = typeExt;
        }
        return base + "." + ext;
    }
}
