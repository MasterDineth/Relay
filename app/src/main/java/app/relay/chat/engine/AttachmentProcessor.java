package app.relay.chat.engine;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import app.relay.chat.core.docs.FileNames;
import app.relay.chat.core.docs.OfficeText;
import app.relay.chat.data.Att;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Turns a picked Uri into an {@link Att}: photos are downscaled, documents are copied and their text extracted once. */
public final class AttachmentProcessor {
    private AttachmentProcessor() {}

    public static final class Rejected extends Exception {
        public Rejected(String message) {
            super(message);
        }
    }

    private static final long MAX_DOC_BYTES = 25L * 1024 * 1024;
    private static final int MAX_TEXT_CHARS = 400_000;
    private static final int MAX_PDF_PAGES = 120;

    public static Att process(Context ctx, Uri uri, File dir) throws Rejected {
        String name = displayName(ctx, uri);
        String mime = ctx.getContentResolver().getType(uri);
        String ext = FileNames.extension(name);
        try {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
            boolean image = (mime != null && mime.startsWith("image/")) || ext.matches("jpe?g|png|webp|gif|bmp|heic|heif");
            if (image) return ImageUtil.importImage(ctx, uri, dir, name);
            return document(ctx, uri, dir, name, ext, mime);
        } catch (IOException e) {
            String m = e.getMessage();
            throw new Rejected(m == null || m.isEmpty() ? "Couldn't read that file." : m);
        } catch (RuntimeException e) {
            throw new Rejected("Couldn't read that file.");
        }
    }

    private static Att document(Context ctx, Uri uri, File dir, String name, String ext, String mime) throws IOException, Rejected {
        boolean office = ext.equals("docx") || ext.equals("pptx") || ext.equals("xlsx");
        boolean pdf = ext.equals("pdf") || "application/pdf".equals(mime);
        boolean text = FileNames.TEXT_EXT.contains(ext) || (mime != null && mime.startsWith("text/"));
        if (!office && !pdf && !text) {
            throw new Rejected("Relay can read photos, PDF, Word, PowerPoint, Excel and text files.");
        }
        File copy = ChatFiles.unique(dir, name.isEmpty() ? "document." + (pdf ? "pdf" : "txt") : name);
        long total = 0;
        try (InputStream in = ctx.getContentResolver().openInputStream(uri); FileOutputStream out = new FileOutputStream(copy)) {
            if (in == null) throw new IOException("Couldn't open that file.");
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > MAX_DOC_BYTES) {
                    //noinspection ResultOfMethodCallIgnored
                    copy.delete();
                    throw new Rejected("That file is larger than 25 MB.");
                }
                out.write(buf, 0, n);
            }
        }
        String extracted;
        String summary;
        try {
            if (pdf) {
                PdfText.Result r = PdfText.extract(ctx, copy, MAX_PDF_PAGES);
                extracted = r.text;
                summary = r.pages + (r.pages == 1 ? " page" : " pages");
                if (extracted.trim().isEmpty()) {
                    //noinspection ResultOfMethodCallIgnored
                    copy.delete();
                    throw new Rejected("This PDF has no text layer (it is probably a scan). Photograph its pages instead.");
                }
            } else if (office) {
                extracted = OfficeText.extract(readBytes(copy), ext);
                summary = ext.toUpperCase(Locale.ROOT);
            } else {
                extracted = new String(readBytes(copy), StandardCharsets.UTF_8);
                summary = readable(copy.length());
            }
        } catch (IOException e) {
            //noinspection ResultOfMethodCallIgnored
            copy.delete();
            throw e;
        }
        if (extracted.trim().isEmpty()) {
            //noinspection ResultOfMethodCallIgnored
            copy.delete();
            throw new Rejected("That file has no readable text.");
        }
        if (extracted.length() > MAX_TEXT_CHARS) extracted = extracted.substring(0, MAX_TEXT_CHARS);
        File side = new File(dir, "." + copy.getName() + ".txt");
        try (FileOutputStream out = new FileOutputStream(side)) {
            out.write(extracted.getBytes(StandardCharsets.UTF_8));
        }
        Att a = new Att();
        a.kind = Att.DOC;
        a.name = copy.getName();
        a.path = copy.getAbsolutePath();
        a.mime = mime == null ? "" : mime;
        a.size = copy.length();
        a.summary = summary;
        a.textPath = side.getAbsolutePath();
        a.chars = extracted.length();
        return a;
    }

    /** Extracted text of a document attachment ("" when there is none). */
    public static String text(Att a) {
        if (a == null || a.textPath == null || a.textPath.isEmpty()) return "";
        try {
            return new String(readBytes(new File(a.textPath)), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "";
        }
    }

    private static byte[] readBytes(File f) throws IOException {
        try (FileInputStream in = new FileInputStream(f)) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream((int) Math.min(f.length(), 8_000_000));
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return bos.toByteArray();
        }
    }

    static String displayName(Context ctx, Uri uri) {
        String name = "";
        if ("content".equals(uri.getScheme())) {
            try (Cursor c = ctx.getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                if (c != null && c.moveToFirst()) {
                    String n = c.getString(0);
                    if (n != null) name = n;
                }
            } catch (RuntimeException ignore) {
                // some providers refuse the query
            }
        }
        if (name.isEmpty() && uri.getLastPathSegment() != null) name = uri.getLastPathSegment();
        int slash = name.lastIndexOf('/');
        return slash >= 0 ? name.substring(slash + 1) : name;
    }

    static String readable(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return (bytes / 1024) + " KB";
        return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
    }
}
