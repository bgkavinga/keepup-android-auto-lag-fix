package io.github.bgkavinga.keepup.app;

import android.app.Activity;
import android.content.Intent;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.TextView;

import io.github.bgkavinga.keepup.ui.Ui;

/** Times how long the car's map keeps moving after someone stops dragging it. */
public class LagTestActivity extends Activity {
    private static final int INTRO = 0, DRAG = 1, LET_GO = 2, RESULT = 3, DRAG_SECONDS = 30;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::tick;
    private Ui ui;
    private int stage = INTRO, seconds, connection;
    private boolean limited, known;
    private long since;
    private TextView clock;
    private ToneGenerator tone;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ui = new Ui(this);
        connection = Info.connection(this);
        show(INTRO);
    }

    @Override protected void onResume() { super.onResume(); handler.post(tick); }

    @Override protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
        // A test that was interrupted can't be timed, so start again.
        if (stage == DRAG || stage == LET_GO) show(INTRO);
        if (tone != null) { tone.release(); tone = null; }
    }

    private void tick() {
        long gone = (SystemClock.elapsedRealtime() - since) / 1000;
        if (stage == INTRO) {
            int now = Info.connection(this);
            if (now != connection) { connection = now; show(INTRO); }
        } else if (stage == DRAG) {
            if (gone >= DRAG_SECONDS) letGo();
            else clock.setText(String.valueOf(DRAG_SECONDS - gone));
        }
        handler.postDelayed(tick, stage == DRAG ? 200 : 1000);
    }

    private void show(int to) {
        stage = to;
        since = SystemClock.elapsedRealtime();
        if (to == DRAG || to == LET_GO) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        ui.clear(true);
        ui.header(R.mipmap.ic_launcher, "Lag test");
        if (to == INTRO) intro();
        else if (to == DRAG) drag();
        else if (to == LET_GO) release();
        else result();
    }

    private void intro() {
        ui.headline("Does your map fall behind?");
        ui.body(ui.page, "This test takes about a minute. You drag the map on the car's screen, and KeepUp times how long it takes to catch up.");
        boolean off = connection != Info.PROJECTION && connection != Info.UNKNOWN;
        ui.status(Ui.WARN, "Only do this while parked", "You need to look at both the phone and the car's screen.");
        ViewGroup c = ui.card();
        ui.step(c, 1, "Connect your phone and open **Google Maps** on the car's screen.");
        ui.step(c, 2, "Tap **I'm parked, start**, then drag the map around with your finger, without stopping.");
        ui.step(c, 3, "After 30 seconds the phone beeps. Let go, and tap the button on the phone as soon as the map stops moving.");
        if (off) ui.small(ui.page, "Android Auto isn't connected yet. The start button appears when it is.");
        else ui.primary(ui.actions, "I'm parked, start", () -> show(DRAG));
        ui.quiet(ui.actions, "Close", this::finish);
    }

    private void drag() {
        ui.headline("Keep dragging the map");
        ui.body(ui.page, "Move it around on the **car's screen** without stopping.");
        clock = ui.big(String.valueOf(DRAG_SECONDS));
        ui.quiet(ui.actions, "Stop the test", () -> show(INTRO));
    }

    private void letGo() {
        Bundle helper = Info.helper(this);
        limited = helper != null && helper.getBoolean("limited");
        // An older helper can't say whether the limit is on, so don't guess.
        known = helper != null || !helperInstalled() || Info.stopped(this);
        ui.page.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        try {
            if (tone == null) tone = new ToneGenerator(AudioManager.STREAM_MUSIC, 80);
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 400);
        } catch (RuntimeException e) {
            // The screen and vibration still say it's time to let go.
        }
        show(LET_GO);
    }

    private void release() {
        ui.headline("Let go now");
        ui.body(ui.page, "Watch the map on the car's screen. Tap the button as soon as it stops moving. If it has already stopped, tap now.");
        ui.primary(ui.actions, "The map has stopped", () -> {
            seconds = (int) Math.round((SystemClock.elapsedRealtime() - since) / 1000.0);
            if (known) Info.saveTest(this, limited, seconds);
            show(RESULT);
        });
        ui.quiet(ui.actions, "Start again", () -> show(INTRO));
    }

    private void result() {
        boolean lag = seconds >= Info.LAG_SECONDS;
        String took = "The map took about " + seconds + (seconds == 1 ? " second" : " seconds") + " to stop.";
        if (!known) {
            ui.status(lag ? Ui.WARN : Ui.GOOD, lag ? "The map falls behind" : "The map keeps up", took);
            ui.body(ui.page, "KeepUp couldn't tell whether the limit was on, because the helper is an older version. Update it from the main screen to get a full result.");
        } else if (lag && limited) {
            ui.status(Ui.WARN, "The map still falls behind", took + " The limit was on, so your car may have a different problem.");
            ui.body(ui.page, "Open the helper and tap **Check the limit** to make sure your phone accepts it. If it does, please share a report so we can look into it.");
        } else if (lag) {
            ui.status(Ui.WARN, "Your map falls behind", took + " This is the kind of lag KeepUp is made for.");
            ui.body(ui.page, helperInstalled() ? "The limit wasn't on during this test. Open the helper to see why, then test again." : "Set up KeepUp, then run this test again to see if it helped.");
        } else if (limited) {
            ui.status(Ui.GOOD, "The map keeps up", took + " KeepUp's limit was on.");
            ui.body(ui.page, "Your result could help other owners. You can share it with them.");
        } else {
            ui.status(Ui.GOOD, "No lag found", took + " You probably don't need KeepUp.");
            ui.body(ui.page, "If the map falls behind on longer drives, run the test again when it happens and you're parked.");
        }
        ui.small(ui.page, "This is a rough test. It includes the time you took to tap the button.");
        ui.primary(ui.actions, "Done", this::finish);
        ui.secondary(ui.actions, "Share a report", () -> { startActivity(new Intent(this, ReportActivity.class)); finish(); });
        ui.quiet(ui.actions, "Test again", () -> show(INTRO));
    }

    private boolean helperInstalled() { return getPackageManager().getLaunchIntentForPackage(SetupService.HELPER) != null; }
}
