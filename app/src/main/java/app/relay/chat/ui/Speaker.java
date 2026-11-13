package app.relay.chat.ui;

import android.content.Context;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import app.relay.chat.engine.Async;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Read-aloud for answers using the system text-to-speech engine. One answer at a time. */
public final class Speaker {
    public interface State {
        void onState(String id, boolean speaking);
    }

    private final Context app;
    private final State callback;
    private TextToSpeech tts;
    private boolean ready;
    private String pendingId;
    private String pendingText;
    private volatile String currentId = "";

    public Speaker(Context c, State cb) {
        this.app = c.getApplicationContext();
        this.callback = cb;
    }

    public boolean isSpeaking(String id) {
        return id.equals(currentId);
    }

    /** Starts reading, or stops when this answer is already being read. */
    public void toggle(String id, String text) {
        if (id.equals(currentId)) {
            stop();
            return;
        }
        stop();
        if (tts == null) {
            pendingId = id;
            pendingText = text;
            tts = new TextToSpeech(app, status -> {
                ready = status == TextToSpeech.SUCCESS;
                if (ready) {
                    tts.setLanguage(Locale.getDefault());
                    tts.setOnUtteranceProgressListener(listener);
                    if (pendingText != null) speak(pendingId, pendingText);
                } else {
                    notifyState(pendingId, false);
                }
                pendingText = null;
            });
            return;
        }
        if (ready) speak(id, text);
    }

    private void speak(String id, String text) {
        currentId = id;
        notifyState(id, true);
        List<String> chunks = chunk(text, Math.max(500, Math.min(3500, TextToSpeech.getMaxSpeechInputLength() - 100)));
        for (int i = 0; i < chunks.size(); i++) {
            Bundle p = new Bundle();
            tts.speak(chunks.get(i), TextToSpeech.QUEUE_ADD, p, id + "#" + (i == chunks.size() - 1 ? "last" : i));
        }
    }

    public void stop() {
        String id = currentId;
        currentId = "";
        if (tts != null && ready) tts.stop();
        if (!id.isEmpty()) notifyState(id, false);
    }

    public void shutdown() {
        currentId = "";
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
        ready = false;
    }

    private void notifyState(final String id, final boolean speaking) {
        Async.main(() -> callback.onState(id, speaking));
    }

    private final UtteranceProgressListener listener = new UtteranceProgressListener() {
        @Override
        public void onStart(String utteranceId) {
        }

        @Override
        public void onDone(String utteranceId) {
            if (utteranceId != null && utteranceId.endsWith("#last")) finished(utteranceId);
        }

        @Override
        @SuppressWarnings("deprecation")
        public void onError(String utteranceId) {
            finished(utteranceId);
        }
    };

    private void finished(String utteranceId) {
        if (utteranceId == null) return;
        String id = utteranceId.substring(0, Math.max(0, utteranceId.lastIndexOf('#')));
        if (id.equals(currentId)) {
            currentId = "";
            notifyState(id, false);
        }
    }

    /** Splits at sentence ends so the engine never cuts a word in half. */
    static List<String> chunk(String text, int max) {
        List<String> out = new ArrayList<>();
        String rest = text.trim();
        while (rest.length() > max) {
            int cut = Math.max(rest.lastIndexOf(". ", max), Math.max(rest.lastIndexOf("\n", max), rest.lastIndexOf("? ", max)));
            if (cut < max / 3) cut = rest.lastIndexOf(' ', max);
            if (cut <= 0) cut = max;
            out.add(rest.substring(0, cut + 1).trim());
            rest = rest.substring(cut + 1).trim();
        }
        if (!rest.isEmpty()) out.add(rest);
        return out;
    }
}
