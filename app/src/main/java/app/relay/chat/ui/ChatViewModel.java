package app.relay.chat.ui;

import android.app.Application;
import android.net.Uri;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;
import app.relay.chat.RelayApp;
import app.relay.chat.data.Att;
import app.relay.chat.data.Chat;
import app.relay.chat.data.ChatStore;
import app.relay.chat.data.Msg;
import app.relay.chat.engine.Async;
import app.relay.chat.engine.AttachmentProcessor;
import app.relay.chat.engine.ChatEngine;
import app.relay.chat.engine.FileOps;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** State shared by the chat screen, the drawer and the sheets. Survives rotation and theme changes. */
public final class ChatViewModel extends AndroidViewModel implements ChatStore.Observer, ChatEngine.Listener {
    /** Content handed to the app from another app's Share sheet. */
    public static final class SharePayload {
        public String text = "";
        public List<Uri> uris = new ArrayList<>();
    }

    public interface AddCallback {
        void onAdded(Att att);

        void onRejected(String name, String reason);
    }

    public final MutableLiveData<Chat> chat = new MutableLiveData<>();
    public final MutableLiveData<List<Msg>> messages = new MutableLiveData<>(new ArrayList<Msg>());
    public final MutableLiveData<Boolean> generating = new MutableLiveData<>(false);
    public final MutableLiveData<Integer> usage = new MutableLiveData<>(0);
    public final MutableLiveData<SharePayload> share = new MutableLiveData<>();
    /** Attachments waiting in the composer. Lives here so it survives theme changes and screen recreation. */
    public final List<Att> pending = new ArrayList<>();

    private final RelayApp app;
    private long chatId;
    private String draftMode = Chat.AUTO;
    private String draftModel = "";

    public ChatViewModel(Application application) {
        super(application);
        app = RelayApp.get(application);
        app.store.addObserver(this);
        app.engine.setListener(this);
        usage.setValue(app.prefs.requestsToday());
        long last = app.store.lastChatId();
        if (last != 0) openChat(last);
        else startDraft();
    }

    public RelayApp app() {
        return app;
    }

    public long chatId() {
        return chatId;
    }

    // ------------------------------------------------------------------ chat selection

    public void openChat(long id) {
        Chat c = app.store.getChat(id);
        if (c == null) {
            startDraft();
            return;
        }
        chatId = id;
        pending.clear();
        chat.setValue(c);
        messages.setValue(app.store.messages(id));
        generating.setValue(app.engine.isRunning(id));
    }

    public void startDraft() {
        chatId = 0;
        pending.clear();
        chat.setValue(draftChat());
        messages.setValue(new ArrayList<Msg>());
        generating.setValue(false);
    }

    private Chat draftChat() {
        Chat c = new Chat();
        c.mode = draftMode;
        c.manualModel = draftModel;
        return c;
    }

    /** Creates the chat on first use (typing in a draft does not create anything until you send or attach). */
    public long ensureChat() {
        if (chatId == 0) {
            Chat c = app.store.createChat(draftMode, draftModel);
            chatId = c.id;
            chat.setValue(c);
        }
        return chatId;
    }

    public void setMode(String mode, String model) {
        if (chatId == 0) {
            draftMode = mode;
            draftModel = model == null ? "" : model;
            chat.setValue(draftChat());
        } else {
            app.store.setMode(chatId, mode, model);
            chat.setValue(app.store.getChat(chatId));
        }
    }

    // ------------------------------------------------------------------ actions

    public void send(String text, Set<String> skills) {
        long id = ensureChat();
        List<Att> atts = new ArrayList<>(pending);
        pending.clear();
        generating.setValue(true);
        app.engine.send(id, text, atts, skills);
    }

    public void stop() {
        if (chatId != 0) app.engine.stop(chatId);
    }

    public void regenerate(long msgId, boolean escalate) {
        if (chatId == 0) return;
        generating.setValue(true);
        app.engine.regenerate(chatId, msgId, escalate);
    }

    public void deleteFrom(final long msgId) {
        final long id = chatId;
        if (id == 0) return;
        Async.io(() -> app.store.deleteFrom(id, msgId));
    }

    public void export(long msgId, String type, ChatEngine.ExportCallback cb) {
        if (chatId != 0) app.engine.exportMessage(chatId, msgId, type, cb);
    }

    /** Imports picked files and photos off the main thread; each result is reported on the main thread. */
    public void addUris(final List<Uri> uris, final AddCallback cb) {
        final long id = ensureChat();
        Async.io(() -> {
            for (Uri u : uris) {
                try {
                    final Att a = AttachmentProcessor.process(app, u, FileOps.chatDir(app, id));
                    Async.main(() -> {
                        pending.add(a);
                        cb.onAdded(a);
                    });
                } catch (AttachmentProcessor.Rejected e) {
                    final String why = e.getMessage();
                    final String name = u.getLastPathSegment() == null ? "file" : u.getLastPathSegment();
                    Async.main(() -> cb.onRejected(name, why));
                }
            }
        });
    }

    // ------------------------------------------------------------------ store and engine callbacks

    @Override
    public void onChatsChanged() {
        if (chatId == 0) return;
        Chat c = app.store.getChat(chatId);
        if (c != null) chat.postValue(c);
    }

    @Override
    public void onMessagesChanged(long id) {
        if (id == chatId && id != 0) messages.postValue(app.store.messages(id));
    }

    @Override
    public void onRunning(long id, boolean running) {
        if (id == chatId) generating.postValue(running);
    }

    @Override
    public void onQuota(int requestsToday) {
        usage.postValue(requestsToday);
    }

    @Override
    protected void onCleared() {
        app.store.removeObserver(this);
        super.onCleared();
    }
}
