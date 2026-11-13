package app.relay.chat.engine;

import android.os.Handler;
import android.os.Looper;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

/** Tiny threading helpers: a shared background pool and the main-thread handler. */
public final class Async {
    private Async() {}

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ExecutorService IO = Executors.newCachedThreadPool(new ThreadFactory() {
        private int n;

        @Override
        public synchronized Thread newThread(Runnable r) {
            Thread t = new Thread(r, "relay-io-" + (++n));
            t.setDaemon(true);
            return t;
        }
    });

    public static void io(Runnable r) {
        IO.execute(r);
    }

    /** Runs now when already on the main thread, otherwise posts. */
    public static void main(Runnable r) {
        if (Looper.myLooper() == Looper.getMainLooper()) r.run();
        else MAIN.post(r);
    }

    public static void post(Runnable r) {
        MAIN.post(r);
    }

    public static void postDelayed(Runnable r, long ms) {
        MAIN.postDelayed(r, ms);
    }

    public static void cancel(Runnable r) {
        MAIN.removeCallbacks(r);
    }
}
