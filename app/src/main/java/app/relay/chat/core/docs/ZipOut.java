package app.relay.chat.core.docs;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** In-memory ZIP builder with insertion-ordered entries ([Content_Types].xml must be added first). */
final class ZipOut {
    private static final long FIXED_TIME = 1_700_000_000_000L;
    private final ByteArrayOutputStream bytes = new ByteArrayOutputStream(32 * 1024);
    private final ZipOutputStream zip = new ZipOutputStream(bytes, StandardCharsets.UTF_8);
    private final Set<String> names = new LinkedHashSet<>();

    ZipOut add(String name, String text) {
        return add(name, text.getBytes(StandardCharsets.UTF_8));
    }

    ZipOut add(String name, byte[] data) {
        if (!names.add(name)) throw new IllegalStateException("duplicate zip entry " + name);
        try {
            ZipEntry e = new ZipEntry(name);
            e.setTime(FIXED_TIME); // fixed timestamp keeps output reproducible
            zip.putNextEntry(e);
            zip.write(data);
            zip.closeEntry();
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
        return this;
    }

    byte[] finish() {
        try {
            zip.finish();
            zip.close();
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
        return bytes.toByteArray();
    }
}
