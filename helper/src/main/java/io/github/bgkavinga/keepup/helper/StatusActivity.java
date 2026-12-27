package io.github.bgkavinga.keepup.helper;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.ViewGroup;
import android.widget.RadioButton;
import android.widget.RadioGroup;

import io.github.bgkavinga.keepup.ui.Ui;

/** Shows whether the limit is on, and lets the user choose when to use it. */
public class StatusActivity extends Activity {
    private Ui ui;
    private final Runnable show = this::show;
    // Keeps this screen right if something changes while it is open, such as a car connecting or KeepUp being uninstalled.
    private final SharedPreferences.OnSharedPreferenceChangeListener changes = (p, key) -> redraw();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ui = new Ui(this);
    }

    @Override protected void onResume() {
        super.onResume();
        RateFix.update(this, RateFix.connection(this), "app opened");
        show();
        RateFix.prefs(this).registerOnSharedPreferenceChangeListener(changes);
    }

    @Override protected void onPause() {
        super.onPause();
        RateFix.prefs(this).unregisterOnSharedPreferenceChangeListener(changes);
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
            else ui.status(Ui.GOOD, "Limit is on", mode == RateFix.MODE_ALWAYS ? "Your phone is limited to 30 pictures a second all the time." : "Android Auto is connected. Your normal rate comes back when you disconnect.");
        } else if (state == RateFix.UNKNOWN) ui.status(Ui.WARN, "Can't check Android Auto", "Check that Android Auto is installed and up to date. If it still doesn't work in the car, choose All the time below.");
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

        c = ui.card();
        ui.title(c, "Details");
        ui.detail(c, "Android Auto", state == RateFix.PROJECTION ? "Connected" : state == RateFix.UNKNOWN ? "Couldn't check" : "Not connected");
        ui.detail(c, "Highest rate", rate == null ? "Phone default" : rate);
        ui.detail(c, "Last event", RateFix.lastEvent(this));
        ui.small(ui.page, "Until you've checked, while parked, that the map keeps up in your car, follow the voice directions.");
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
