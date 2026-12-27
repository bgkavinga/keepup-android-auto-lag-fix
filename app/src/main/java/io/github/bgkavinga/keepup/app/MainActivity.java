package io.github.bgkavinga.keepup.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Guides the one-time setup, then opens the helper. */
public class MainActivity extends Activity {
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() { refresh(); ui.postDelayed(this, 1000); }
    };
    private LinearLayout box;
    private TextView status;
    private String shown = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        int p = (int) (24 * getResources().getDisplayMetrics().density);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(p, p, p, p);
        ScrollView s = new ScrollView(this);
        s.setFitsSystemWindows(true);
        s.addView(box);
        setContentView(s);
    }

    @Override protected void onResume() { super.onResume(); ui.post(tick); }
    @Override protected void onPause() { super.onPause(); ui.removeCallbacks(tick); }

    private void refresh() {
        boolean helper = getPackageManager().getLaunchIntentForPackage(SetupService.HELPER) != null;
        String page = !helper ? "setup" : stopped() ? "open" : "ready";
        if (!page.equals(shown)) { shown = page; build(page); }
        status.setText(SetupService.status);
        status.setVisibility(helper || SetupService.status.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void build(String page) {
        box.removeAllViews();
        text("For cars where the Android Auto picture falls behind the sound. It limits your phone to 30 pictures a second while Android Auto is connected, then puts your normal setting back.\n\nTested so far on one Pixel 7 Pro with an MG4 Urban. It may not help other cars or phones.", 16);
        status = text("", 18);
        status.setTypeface(null, Typeface.BOLD);
        if (page.equals("setup")) {
            text("Part 1 of 2: set up", 20);
            // Newer Android versions hide whether Developer options is on, so ask instead of checking.
            text("Haven't used Developer options before? Tap below, find Build number and tap it 7 times. Then come back here.", 16);
            button("Turn on Developer options", () -> open(new Intent(Settings.ACTION_DEVICE_INFO_SETTINGS)));
            text("Before you start: expect a Google warning", 20);
            text("Play Protect will probably say \"Unsafe app blocked\" when the helper is installed. Google doesn't know the helper, and it is built in an old style because newer apps aren't allowed to change this setting.\n\nThe helper changes one setting, your screen's highest refresh rate. It has no internet or location access.\n\nOnly continue if you trust where you got this app. If you do, choose More details, then Install anyway. If you're not sure, stop here: nothing has been changed.", 16);
            text("Connect to Wi-Fi, then start here:", 16);
            button("1. Start setup", this::start);
            text("This opens Developer options and adds a KeepUp notification. If asked, allow notifications: that is where you type the code.", 16);
            text("2. In Developer options, turn on Wireless debugging, then tap its name to open it.\n\n3. Tap \"Pair device with pairing code\" and leave the code on screen.\n\n4. While the code is showing, pull down your notifications, tap Enter code on the KeepUp one, and type the 6 digits. The button only appears while the code is on screen.\n\nYou have about 3 minutes. If it runs out, start again.", 16);
            text("This lets the app install its small helper, which Android doesn't allow any other way. The access key is deleted when setup ends.", 14);
        } else if (page.equals("open")) {
            text("Not finished yet", 28);
            text("The helper is installed but won't work until you open it once.\n\nTap the button. If Android shows a permission screen, tap Continue. Then come back here.", 18);
            button("Open helper to finish", this::helper);
        } else {
            text("Setup finished", 28);
            text("The helper now works by itself when Android Auto connects. Don't use Force stop on it, or you will need to open it again.\n\nKeepUp doesn't need Wireless debugging any more, so you can turn it off below.\n\nIf Android says \"Please enable developer options first\", Wireless debugging is already off. There's nothing left to do, so don't turn Developer options back on.", 16);
            button("Open helper", this::helper);
            button("Turn off Wireless debugging", this::developer);
            button("Remove helper", () -> open(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + SetupService.HELPER))));
            text("Removing the helper also resets the phone's refresh rate to its default. Afterwards, check Smooth display (or your phone's similar setting) under Settings > Display.", 14);
        }
        text("Follow voice directions until you have checked, while parked, that the map keeps up in your car.", 14);
    }

    /** Android won't wake an app that has never been opened, or that was force stopped. */
    private boolean stopped() {
        try {
            return (getPackageManager().getApplicationInfo(SetupService.HELPER, 0).flags & ApplicationInfo.FLAG_STOPPED) != 0;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private void helper() { open(getPackageManager().getLaunchIntentForPackage(SetupService.HELPER)); }

    private void start() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, 1);
            return;
        }
        startForegroundService(new Intent(this, SetupService.class));
        developer();
    }

    @Override public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) start();
        else Toast.makeText(this, "Setup can't start: allow notifications for KeepUp in Settings, so you can type the code.", Toast.LENGTH_LONG).show();
    }

    private void developer() { open(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)); }

    private void open(Intent i) {
        try { startActivity(i); }
        catch (RuntimeException e) { Toast.makeText(this, "Couldn't open that screen. Find it in Settings.", Toast.LENGTH_LONG).show(); }
    }

    private TextView text(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(getColor(night() ? android.R.color.white : android.R.color.black));
        t.setPadding(0, 0, 0, 40);
        box.addView(t);
        return t;
    }

    private boolean night() {
        return (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    private void button(String s, Runnable r) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setOnClickListener(v -> r.run());
        box.addView(b);
    }
}
