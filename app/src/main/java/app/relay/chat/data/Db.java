package app.relay.chat.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/** Plain SQLite schema: chats and messages. Small enough that Room would only add build time. */
final class Db extends SQLiteOpenHelper {
    static final String CHATS = "chats";
    static final String MSGS = "msgs";
    static final String USAGE_LOGS = "usage_logs";

    Db(Context c) {
        super(c, "relay.db", null, 2);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + CHATS + " (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL DEFAULT '', "
                + "pinned INTEGER NOT NULL DEFAULT 0, created INTEGER NOT NULL, updated INTEGER NOT NULL, "
                + "mode TEXT NOT NULL DEFAULT 'auto', manual_model TEXT NOT NULL DEFAULT '')");
        db.execSQL("CREATE TABLE " + MSGS + " (id INTEGER PRIMARY KEY AUTOINCREMENT, chat_id INTEGER NOT NULL, "
                + "role TEXT NOT NULL, content TEXT NOT NULL DEFAULT '', reasoning TEXT NOT NULL DEFAULT '', "
                + "status TEXT NOT NULL DEFAULT 'done', error TEXT NOT NULL DEFAULT '', model_id TEXT NOT NULL DEFAULT '', "
                + "model_label TEXT NOT NULL DEFAULT '', tier TEXT NOT NULL DEFAULT '', route TEXT NOT NULL DEFAULT '', "
                + "atts TEXT NOT NULL DEFAULT '[]', escalated_from TEXT NOT NULL DEFAULT '', created INTEGER NOT NULL, "
                + "prompt_tokens INTEGER NOT NULL DEFAULT 0, completion_tokens INTEGER NOT NULL DEFAULT 0, "
                + "cost REAL NOT NULL DEFAULT 0, duration_ms INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE INDEX idx_msgs_chat ON " + MSGS + " (chat_id, id)");
        db.execSQL("CREATE TABLE IF NOT EXISTS " + USAGE_LOGS + " (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "timestamp INTEGER NOT NULL, model_id TEXT NOT NULL DEFAULT '', model_name TEXT NOT NULL DEFAULT '', "
                + "is_free INTEGER NOT NULL DEFAULT 1, input_tokens INTEGER NOT NULL DEFAULT 0, "
                + "output_tokens INTEGER NOT NULL DEFAULT 0, reasoning_tokens INTEGER NOT NULL DEFAULT 0, "
                + "cost_usd REAL NOT NULL DEFAULT 0.0)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_usage_time ON " + USAGE_LOGS + " (timestamp)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("CREATE TABLE IF NOT EXISTS " + USAGE_LOGS + " (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "timestamp INTEGER NOT NULL, model_id TEXT NOT NULL DEFAULT '', model_name TEXT NOT NULL DEFAULT '', "
                    + "is_free INTEGER NOT NULL DEFAULT 1, input_tokens INTEGER NOT NULL DEFAULT 0, "
                    + "output_tokens INTEGER NOT NULL DEFAULT 0, reasoning_tokens INTEGER NOT NULL DEFAULT 0, "
                    + "cost_usd REAL NOT NULL DEFAULT 0.0)");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_usage_time ON " + USAGE_LOGS + " (timestamp)");
        }
    }

    public void vacuum() {
        getWritableDatabase().execSQL("VACUUM");
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(false);
    }
}
