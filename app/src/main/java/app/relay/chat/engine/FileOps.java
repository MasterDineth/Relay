package app.relay.chat.engine;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import app.relay.chat.core.docs.Docs;
import app.relay.chat.core.docs.FileNames;
import app.relay.chat.data.Att;
import java.io.File;

/** Opening and sharing files through the app's FileProvider. */
public final class FileOps {
    private FileOps() {}

    public static File chatDir(Context c, long chatId) {
        File d = new File(c.getApplicationContext().getFilesDir(), "chats/" + chatId);
        //noinspection ResultOfMethodCallIgnored
        d.mkdirs();
        return d;
    }

    public static void deleteChatFiles(Context c, long chatId) {
        deleteRecursive(new File(c.getApplicationContext().getFilesDir(), "chats/" + chatId));
    }

    public static void deleteAllChatFiles(Context c) {
        deleteRecursive(new File(c.getApplicationContext().getFilesDir(), "chats"));
    }

    private static void deleteRecursive(File f) {
        if (f == null || !f.exists()) return;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteRecursive(k);
        //noinspection ResultOfMethodCallIgnored
        f.delete();
    }

    public static Uri uri(Context c, File f) {
        return FileProvider.getUriForFile(c, c.getPackageName() + ".files", f);
    }

    private static String mimeOf(Att a) {
        if (a.mime != null && !a.mime.isEmpty()) return a.mime;
        return Docs.mime(FileNames.extension(a.name));
    }

    public static void open(Context c, Att a) {
        try {
            Uri u = uri(c, new File(a.path));
            Intent i = new Intent(Intent.ACTION_VIEW).setDataAndType(u, mimeOf(a))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            i.setClipData(ClipData.newRawUri(a.name, u));
            c.startActivity(i);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(c, "No app installed can open this file. Use Share instead.", Toast.LENGTH_LONG).show();
        } catch (RuntimeException e) {
            Toast.makeText(c, "Couldn't open the file.", Toast.LENGTH_SHORT).show();
        }
    }

    public static void share(Context c, Att a) {
        try {
            Uri u = uri(c, new File(a.path));
            Intent send = new Intent(Intent.ACTION_SEND).setType(mimeOf(a)).putExtra(Intent.EXTRA_STREAM, u)
                    .putExtra(Intent.EXTRA_SUBJECT, a.name).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            send.setClipData(ClipData.newRawUri(a.name, u));
            Intent chooser = Intent.createChooser(send, "Share " + a.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(chooser);
        } catch (RuntimeException e) {
            Toast.makeText(c, "Couldn't share the file.", Toast.LENGTH_SHORT).show();
        }
    }

    public static void shareText(Context c, String text, String title) {
        Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
        if (title != null && !title.isEmpty()) send.putExtra(Intent.EXTRA_SUBJECT, title);
        c.startActivity(Intent.createChooser(send, "Share").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }
}
