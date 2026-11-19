package app.relay.chat.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Chats and messages. Messages are cached in memory while a chat is open so a streaming answer can update every
 * few dozen milliseconds without touching the disk; {@link #saveMessage} decides when to persist.
 * Every read hands out copies, so UI code can diff old and new lists safely.
 */
public final class ChatStore {
    public interface Observer {
        void onChatsChanged();

        void onMessagesChanged(long chatId);
    }

    private final Db db;
    private final Map<Long, List<Msg>> cache = new HashMap<>();
    private final List<Observer> observers = new CopyOnWriteArrayList<>();

    public ChatStore(Context c) {
        db = new Db(c.getApplicationContext());
    }

    public void addObserver(Observer o) {
        if (!observers.contains(o)) observers.add(o);
    }

    public void removeObserver(Observer o) {
        observers.remove(o);
    }

    private void fireChats() {
        for (Observer o : observers) o.onChatsChanged();
    }

    private void fireMessages(long chatId) {
        for (Observer o : observers) o.onMessagesChanged(chatId);
    }

    // ------------------------------------------------------------------ chats

    private static Chat readChat(Cursor c) {
        Chat ch = new Chat();
        ch.id = c.getLong(0);
        ch.title = c.getString(1);
        ch.pinned = c.getInt(2) != 0;
        ch.created = c.getLong(3);
        ch.updated = c.getLong(4);
        ch.mode = c.getString(5);
        ch.manualModel = c.getString(6);
        return ch;
    }

    private static final String CHAT_COLS = "id, title, pinned, created, updated, mode, manual_model";

    public synchronized Chat createChat(String mode, String manualModel) {
        long now = System.currentTimeMillis();
        ContentValues v = new ContentValues();
        v.put("title", "");
        v.put("created", now);
        v.put("updated", now);
        v.put("mode", mode == null ? Chat.AUTO : mode);
        v.put("manual_model", manualModel == null ? "" : manualModel);
        long id = db.getWritableDatabase().insert(Db.CHATS, null, v);
        Chat c = new Chat();
        c.id = id;
        c.created = now;
        c.updated = now;
        c.mode = mode == null ? Chat.AUTO : mode;
        c.manualModel = manualModel == null ? "" : manualModel;
        fireChats();
        return c;
    }

    public synchronized Chat getChat(long id) {
        try (Cursor c = db.getReadableDatabase().rawQuery("SELECT " + CHAT_COLS + " FROM " + Db.CHATS + " WHERE id=?",
                new String[]{String.valueOf(id)})) {
            return c.moveToFirst() ? readChat(c) : null;
        }
    }

    /** Pinned first, then most recently updated. A non-empty query matches titles and message text. */
    public synchronized List<Chat> listChats(String query) {
        List<Chat> out = new ArrayList<>();
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        String sql;
        String[] args;
        if (q.isEmpty()) {
            sql = "SELECT " + CHAT_COLS + " FROM " + Db.CHATS + " WHERE EXISTS (SELECT 1 FROM " + Db.MSGS
                    + " m WHERE m.chat_id=chats.id) ORDER BY pinned DESC, updated DESC LIMIT 500";
            args = new String[0];
        } else {
            String like = "%" + q.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            sql = "SELECT " + CHAT_COLS + " FROM " + Db.CHATS + " WHERE lower(title) LIKE ? ESCAPE '\\' OR EXISTS "
                    + "(SELECT 1 FROM " + Db.MSGS + " m WHERE m.chat_id=chats.id AND lower(m.content) LIKE ? ESCAPE '\\') "
                    + "ORDER BY pinned DESC, updated DESC LIMIT 200";
            args = new String[]{like, like};
        }
        try (Cursor c = db.getReadableDatabase().rawQuery(sql, args)) {
            while (c.moveToNext()) out.add(readChat(c));
        }
        return out;
    }

    public synchronized long lastChatId() {
        try (Cursor c = db.getReadableDatabase().rawQuery("SELECT id FROM " + Db.CHATS + " WHERE EXISTS (SELECT 1 FROM "
                + Db.MSGS + " m WHERE m.chat_id=chats.id) ORDER BY updated DESC LIMIT 1", null)) {
            return c.moveToFirst() ? c.getLong(0) : 0;
        }
    }

    public synchronized void renameChat(long id, String title) {
        ContentValues v = new ContentValues();
        v.put("title", title == null ? "" : title.trim());
        db.getWritableDatabase().update(Db.CHATS, v, "id=?", new String[]{String.valueOf(id)});
        fireChats();
    }

    public synchronized void setPinned(long id, boolean pinned) {
        ContentValues v = new ContentValues();
        v.put("pinned", pinned ? 1 : 0);
        db.getWritableDatabase().update(Db.CHATS, v, "id=?", new String[]{String.valueOf(id)});
        fireChats();
    }

    public synchronized void setMode(long id, String mode, String manualModel) {
        ContentValues v = new ContentValues();
        v.put("mode", mode);
        v.put("manual_model", manualModel == null ? "" : manualModel);
        db.getWritableDatabase().update(Db.CHATS, v, "id=?", new String[]{String.valueOf(id)});
        fireChats();
    }

    private void touch(long id) {
        ContentValues v = new ContentValues();
        v.put("updated", System.currentTimeMillis());
        db.getWritableDatabase().update(Db.CHATS, v, "id=?", new String[]{String.valueOf(id)});
    }

    public synchronized void deleteChat(long id) {
        SQLiteDatabase w = db.getWritableDatabase();
        w.delete(Db.MSGS, "chat_id=?", new String[]{String.valueOf(id)});
        w.delete(Db.CHATS, "id=?", new String[]{String.valueOf(id)});
        cache.remove(id);
        fireChats();
    }

    public synchronized void deleteAll() {
        SQLiteDatabase w = db.getWritableDatabase();
        w.delete(Db.MSGS, null, null);
        w.delete(Db.CHATS, null, null);
        w.delete(Db.USAGE_LOGS, null, null);
        cache.clear();
        fireChats();
    }

    public synchronized void vacuum() {
        db.vacuum();
    }

    // ------------------------------------------------------------------ usage logs

    public synchronized void recordUsage(UsageLog log) {
        if (log == null) return;
        ContentValues v = new ContentValues();
        v.put("timestamp", log.timestamp <= 0 ? System.currentTimeMillis() : log.timestamp);
        v.put("model_id", log.modelId == null ? "" : log.modelId);
        v.put("model_name", log.modelName == null ? "" : log.modelName);
        v.put("is_free", log.isFreeTier ? 1 : 0);
        v.put("input_tokens", log.inputTokens);
        v.put("output_tokens", log.outputTokens);
        v.put("reasoning_tokens", log.reasoningTokens);
        v.put("cost_usd", log.estimatedCostUsd);
        db.getWritableDatabase().insert(Db.USAGE_LOGS, null, v);
    }

    public synchronized List<UsageLog> listUsageLogs(long sinceTimestamp) {
        List<UsageLog> out = new ArrayList<>();
        String sql = "SELECT id, timestamp, model_id, model_name, is_free, input_tokens, output_tokens, reasoning_tokens, cost_usd "
                + "FROM " + Db.USAGE_LOGS + " WHERE timestamp >= ? ORDER BY timestamp DESC";
        try (Cursor c = db.getReadableDatabase().rawQuery(sql, new String[]{String.valueOf(sinceTimestamp)})) {
            while (c.moveToNext()) {
                UsageLog l = new UsageLog();
                l.id = c.getLong(0);
                l.timestamp = c.getLong(1);
                l.modelId = c.getString(2);
                l.modelName = c.getString(3);
                l.isFreeTier = c.getInt(4) != 0;
                l.inputTokens = c.getInt(5);
                l.outputTokens = c.getInt(6);
                l.reasoningTokens = c.getInt(7);
                l.estimatedCostUsd = c.getDouble(8);
                out.add(l);
            }
        }
        return out;
    }

    public synchronized List<UsageLog> listAllUsageLogs() {
        return listUsageLogs(0L);
    }

    // ------------------------------------------------------------------ messages

    private static final String MSG_COLS = "id, chat_id, role, content, reasoning, status, error, model_id, model_label, tier, "
            + "route, atts, escalated_from, created, prompt_tokens, completion_tokens, cost, duration_ms";

    private static Msg readMsg(Cursor c) {
        Msg m = new Msg();
        m.id = c.getLong(0);
        m.chatId = c.getLong(1);
        m.role = c.getString(2);
        m.content = c.getString(3);
        m.reasoning = c.getString(4);
        m.status = c.getString(5);
        m.error = c.getString(6);
        m.modelId = c.getString(7);
        m.modelLabel = c.getString(8);
        m.tier = c.getString(9);
        m.route = c.getString(10);
        m.attsJson = c.getString(11);
        m.escalatedFrom = c.getString(12);
        m.created = c.getLong(13);
        m.promptTokens = c.getInt(14);
        m.completionTokens = c.getInt(15);
        m.cost = c.getDouble(16);
        m.durationMs = c.getLong(17);
        if (Msg.STREAMING.equals(m.status)) m.status = Msg.STOPPED; // the app died mid-answer
        return m;
    }

    private static ContentValues values(Msg m) {
        ContentValues v = new ContentValues();
        v.put("chat_id", m.chatId);
        v.put("role", m.role);
        v.put("content", m.content);
        v.put("reasoning", m.reasoning);
        v.put("status", m.status);
        v.put("error", m.error);
        v.put("model_id", m.modelId);
        v.put("model_label", m.modelLabel);
        v.put("tier", m.tier);
        v.put("route", m.route);
        v.put("atts", m.attsJson);
        v.put("escalated_from", m.escalatedFrom);
        v.put("created", m.created);
        v.put("prompt_tokens", m.promptTokens);
        v.put("completion_tokens", m.completionTokens);
        v.put("cost", m.cost);
        v.put("duration_ms", m.durationMs);
        return v;
    }

    private List<Msg> load(long chatId) {
        List<Msg> list = cache.get(chatId);
        if (list != null) return list;
        list = new ArrayList<>();
        try (Cursor c = db.getReadableDatabase().rawQuery("SELECT " + MSG_COLS + " FROM " + Db.MSGS
                + " WHERE chat_id=? ORDER BY id", new String[]{String.valueOf(chatId)})) {
            while (c.moveToNext()) list.add(readMsg(c));
        }
        cache.put(chatId, list);
        return list;
    }

    public synchronized List<Msg> messages(long chatId) {
        List<Msg> out = new ArrayList<>();
        for (Msg m : load(chatId)) out.add(m.copy());
        return out;
    }

    public synchronized int countMessages(long chatId) {
        return load(chatId).size();
    }

    public synchronized Msg getMessage(long chatId, long msgId) {
        for (Msg m : load(chatId)) if (m.id == msgId) return m.copy();
        return null;
    }

    /** Inserts a new message (id 0) or updates an existing one. {@code persist=false} only refreshes the memory cache. */
    public synchronized Msg saveMessage(Msg msg, boolean persist) {
        Msg m = msg.copy();
        if (m.created == 0) m.created = System.currentTimeMillis();
        List<Msg> list = load(m.chatId);
        if (m.id == 0) {
            m.id = db.getWritableDatabase().insert(Db.MSGS, null, values(m));
            list.add(m);
            touch(m.chatId);
            fireMessages(m.chatId);
            fireChats();
            return m.copy();
        }
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id == m.id) {
                list.set(i, m);
                break;
            }
        }
        if (persist) db.getWritableDatabase().update(Db.MSGS, values(m), "id=?", new String[]{String.valueOf(m.id)});
        fireMessages(m.chatId);
        return m.copy();
    }

    /** Deletes the message and everything after it (used by regenerate and edit-and-resend). */
    public synchronized void deleteFrom(long chatId, long msgId) {
        db.getWritableDatabase().delete(Db.MSGS, "chat_id=? AND id>=?", new String[]{String.valueOf(chatId), String.valueOf(msgId)});
        cache.remove(chatId);
        touch(chatId);
        fireMessages(chatId);
        fireChats();
    }
}
