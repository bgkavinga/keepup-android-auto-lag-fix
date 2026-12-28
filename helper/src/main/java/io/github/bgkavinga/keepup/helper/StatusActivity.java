package io.github.bgkavinga.keepup.helper;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.SpannableString;
import android.text.format.DateUtils;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.ViewGroup;
import android.widget.RadioButton;
import android.widget.RadioGroup;

import java.util.List;

import io.github.bgkavinga.keepup.ui.Ui;

/** Shows whether the limit is on, and lets the user choose when to use it. */
public class StatusActivity extends Activity {
    private Ui ui;
    private final Runnable show = this::show;
    // Keeps this screen right if something changes while it is open, such as a car connecting or KeepUp being uninstalled.
    private final SharedPreferences.OnSharedPreferenceChangeListener changes = (p, key) -> redraw();
    private RateCheck check;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ui = new Ui(this);
    }

    @Override protected void onResume() {
        super.onResume();
        int state = RateFix.connection(this);
        History.record(this, state, false);
        RateFix.update(this, state, "app opened");
        if (limitOn()) measure();
        show();
        RateFix.prefs(this).registerOnSharedPreferenceChangeListener(changes);
        History.prefs(this).registerOnSharedPreferenceChangeListener(changes);
    }

    @Override protected void onPause() {
        super.onPause();
        RateFix.prefs(this).unregisterOnSharedPreferenceChangeListener(changes);
        History.prefs(this).unregisterOnSharedPreferenceChangeListener(changes);
        if (check != null) {
            check.cancel();
            check = null;
            RateFix.endCheck(this);
        }
    }

    private boolean limitOn() {
        return RateFix.LIMIT.equals(RateFix.current(this))
                && (RateFix.mode(this) == RateFix.MODE_ALWAYS || RateFix.mode(this) == RateFix.MODE_CAR && RateFix.connection(this) == RateFix.PROJECTION);
    }

    /** Turns the limit on if needed, measures the real rate, then puts everything back. */
    private void measure() {
        if (check != null || !RateFix.beginCheck(this)) return;
        check = new RateCheck(rate -> {
            check = null;
            RateFix.endCheck(this);
            RateCheck.save(this, rate);
            redraw();
        });
        check.start();
        redraw();
    }

    /** Waits until the current tap has finished, because drawing replaces the button being tapped. */
    private void redraw() {
        ui.page.removeCallbacks(show);
        ui.page.post(show);
    }

    private void show() {
        int mode = RateFix.mode(this), state = RateFix.connection(this);
        boolean ok = Settings.System.canWrite(this);
        String rate = RateFix.current(this);
        boolean limited = RateFix.LIMIT.equals(rate);
        ui.clear(false);
        ui.header(R.mipmap.ic_launcher, "KeepUp helper");

        if (!ok) ui.status(Ui.WARN, "Permission needed", "The helper can't limit your phone until you allow it to change system settings.");
        else if (mode == RateFix.MODE_OFF) ui.status(Ui.NEUTRAL, "Turned off", "The helper won't change anything, so the map may fall behind the voice.");
        else if (mode == RateFix.MODE_ALWAYS || state == RateFix.PROJECTION) {
            if (!limited) ui.status(Ui.WARN, "Not limited", "Your phone didn't accept the change. It may not support this setting.");
            else if (check == null && RateCheck.ignored(this)) ui.status(Ui.WARN, "Your phone ignores the limit", "The setting was saved, but the screen still updates " + RateCheck.saved(this) + " times a second, so the lag probably won't go away. Please share a report from the KeepUp app.");
            else ui.status(Ui.GOOD, "Limit is on", mode == RateFix.MODE_ALWAYS ? "Your phone is limited to 30 pictures a second all the time." : "Android Auto is connected. Your normal rate comes back when you disconnect.");
        } else if (state == RateFix.UNKNOWN) ui.status(Ui.WARN, "Can't check Android Auto", "Check that Android Auto is installed and up to date. If it still doesn't work in the car, choose All the time below.");
        else if (check == null && RateCheck.ignored(this)) ui.status(Ui.WARN, "Your phone ignores the limit", "KeepUp probably won't help on this phone. Please share a report from the KeepUp app.");
        else ui.status(Ui.GOOD, "Ready", "The limit turns on by itself when Android Auto connects.");
        if (!ok) ui.primary(ui.actions, "Allow changing system settings", () -> startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + getPackageName()))));

        ViewGroup c = ui.card();
        ui.title(c, "Limit to 30 pictures a second");
        RadioGroup modes = new RadioGroup(this);
        choice(modes, RateFix.MODE_CAR, "Only with Android Auto", "Recommended. Your phone stays smooth the rest of the time.");
        choice(modes, RateFix.MODE_ALWAYS, "All the time", "Scrolling, games and videos on the phone will look less smooth.");
        choice(modes, RateFix.MODE_OFF, "Never", "Turns the fix off.");
        modes.check(mode + 1);
        modes.setOnCheckedChangeListener((g, id) -> {
            RateFix.setMode(this, id - 1);
            redraw();
        });
        ui.add(c, modes, 8);

        if (ok) {
            c = ui.card();
            ui.title(c, "Does your phone accept the limit?");
            int real = RateCheck.saved(this);
            if (check != null) ui.body(c, "Checking. This takes about 2 seconds...");
            else {
                ui.body(c, real == 0 ? "Some phones ignore it. This turns the limit on for a moment and measures the screen."
                        : RateCheck.ignored(this) ? "No. The screen still updated " + real + " times a second."
                        : "Yes. The screen slowed to " + real + " updates a second.");
                ui.secondary(c, real == 0 ? "Check the limit" : "Check the limit again", this::measure);
            }
        }

        c = ui.card();
        ui.title(c, "Connection history");
        history(c);

        c = ui.card();
        ui.title(c, "Details");
        ui.detail(c, "Android Auto", state == RateFix.PROJECTION ? "Connected" : state == RateFix.UNKNOWN ? "Couldn't check" : "Not connected");
        ui.detail(c, "Highest rate", rate == null ? "Phone default" : rate);
        ui.detail(c, "Last event", RateFix.lastEvent(this));
        ui.small(ui.page, "Until you've checked, while parked, that the map keeps up in your car, follow the voice directions.");
    }

    private void history(ViewGroup c) {
        List<History.Trip> all = History.trips(this);
        long now = History.current(this);
        if (all.isEmpty() && now == 0) {
            ui.body(c, "Nothing yet. Each Android Auto connection will be listed here.");
            return;
        }
        int[] week = History.count(this, System.currentTimeMillis() - DateUtils.WEEK_IN_MILLIS);
        ui.body(c, week[1] == 0 ? "No dropouts in the last 7 days."
                : "Dropped out and came back " + (week[1] == 1 ? "once" : week[1] + " times") + " in the last 7 days. If this keeps happening, try another cable.");
        if (now != 0) ui.detail(c, when(now), "Connected now" + dropout(History.currentGap(this)));
        for (int i = all.size() - 1; i >= Math.max(0, all.size() - 6); i--) {
            History.Trip t = all.get(i);
            ui.detail(c, when(t.start), (t.end == 0 ? "Ended by a phone restart" : length(t.end - t.start)) + dropout(t.gap));
        }
        ui.small(c, "Kept only on this phone, with no locations. A dropout means it came back within 2 minutes, so a short stop can look like one.");
        if (!all.isEmpty()) ui.quiet(c, "Clear history", () -> History.clear(this));
    }

    private String when(long time) {
        return DateUtils.formatDateTime(this, time, DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_SHOW_TIME | DateUtils.FORMAT_ABBREV_ALL);
    }

    private static String dropout(long gap) { return gap < 0 ? "" : "\nBack after " + length(gap); }

    private static String length(long ms) {
        long s = Math.max(0, ms / 1000);
        return s < 60 ? s + " s" : s < 3600 ? s / 60 + " min" : s / 3600 + " h " + s % 3600 / 60 + " min";
    }

    private void choice(RadioGroup group, int mode, String name, String about) {
        SpannableString s = new SpannableString(name + "\n" + about);
        s.setSpan(new RelativeSizeSpan(0.875f), name.length() + 1, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        s.setSpan(new ForegroundColorSpan(ui.muted), name.length() + 1, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        RadioButton b = new RadioButton(this);
        b.setId(mode + 1); // View ids must be above 0.
        b.setText(s);
        b.setTextSize(16);
        b.setTextColor(ui.text);
        b.setPadding(ui.dp(10), ui.dp(10), 0, ui.dp(10));
        group.addView(b, new RadioGroup.LayoutParams(RadioGroup.LayoutParams.MATCH_PARENT, RadioGroup.LayoutParams.WRAP_CONTENT));
    }
}
