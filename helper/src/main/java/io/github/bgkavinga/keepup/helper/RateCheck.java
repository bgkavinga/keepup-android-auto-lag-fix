package io.github.bgkavinga.keepup.helper;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.Choreographer;

/**
 * Measures how often the screen really updates. Some phones save the 30 limit but ignore it, so reading the
 * setting back isn't enough. Only works while the helper is on screen.
 */
final class RateCheck implements Choreographer.FrameCallback {
    interface Done { void rate(int perSecond); }

    /** Anything up to this counts as limited. An ignored limit gives 60 or more. */
    static final int LIMITED = 40;
    private static final long SETTLE_MS = 900, MEASURE_NS = 1_200_000_000L;
    private static final String RATE = "checked_rate";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable begin = () -> Choreographer.getInstance().postFrameCallback(this);
    private final Done done;
    private long first;
    private int frames;

    RateCheck(Done done) { this.done = done; }

    /** Waits for the phone to change its rate, then counts screen updates. */
    void start() { handler.postDelayed(begin, SETTLE_MS); }

    void cancel() {
        handler.removeCallbacks(begin);
        Choreographer.getInstance().removeFrameCallback(this);
    }

    @Override public void doFrame(long now) {
        if (first == 0) first = now;
        else frames++;
        if (now - first < MEASURE_NS) Choreographer.getInstance().postFrameCallback(this);
        else done.rate((int) Math.round(frames * 1e9 / (now - first)));
    }

    static void save(Context c, int rate) { RateFix.prefs(c).edit().putInt(RATE, rate).commit(); }
    /** The last measured rate with the limit on, or 0 if it was never measured. */
    static int saved(Context c) { return RateFix.prefs(c).getInt(RATE, 0); }
    static boolean ignored(Context c) { return saved(c) > LIMITED; }
}
