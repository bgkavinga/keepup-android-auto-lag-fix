package io.github.bgkavinga.keepup.app;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import io.github.bgkavinga.keepup.ui.Ui;

/** Guides the one-time setup one step at a time, then shows that everything is ready. */
public class MainActivity extends Activity {
    private static final String HELP = "https://github.com/bgkavinga/keepup-android-auto-lag-fix#something-not-working";
    private static final int WELCOME = 0, WARNING = 1, DEVELOPER = 2, PAIR = 3, STEPS = 4;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() { refresh(); handler.postDelayed(this, 1000); }
    };
    private Ui ui;
    private int step = WELCOME;
    private boolean updating;
    private String shown = "";
    private Object back;
    private Bundle info;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (b != null) { step = b.getInt("step"); updating = b.getBoolean("updating"); }
        ui = new Ui(this);
    }

    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putInt("step", step);
        b.putBoolean("updating", updating);
    }

    @Override protected void onResume() {
        super.onResume();
        info = Info.helper(this);
        handler.post(tick);
    }
    @Override protected void onPause() { super.onPause(); handler.removeCallbacks(tick); }

    private void refresh() {
        boolean helper = getPackageManager().getLaunchIntentForPackage(SetupService.HELPER) != null;
        boolean old = helper && outdated();
        if (!old && updating) { updating = false; step = WELCOME; }
        String page = !helper || updating ? "setup" + step : stopped() ? "open" : old ? "update" : "ready";
        // Redraw only when something changed, so the page doesn't jump while someone is reading.
        String now = page + (page.equals("setup" + PAIR) ? SetupService.status + SetupService.running : "") + Info.limitIgnored(info);
        if (now.equals(shown)) return;
        shown = now;
        ui.clear(true);
        ui.header(R.mipmap.ic_launcher, "KeepUp");
        if (page.equals("open")) open();
        else if (page.equals("ready") || page.equals("update")) ready(page.equals("update"));
        else if (step == WELCOME) welcome();
        else if (step == WARNING) warning();
        else if (step == DEVELOPER) developerOptions();
        else pair();
        catchBack(page.startsWith("setup") && step > WELCOME);
    }

    private void welcome() {
        ui.headline("Keep the map in step with the voice");
        ui.body(ui.page, "In some cars, the Android Auto picture falls behind the sound. KeepUp fixes this by limiting your phone to 30 pictures a second while it's connected, then puts your normal setting back.");
        ViewGroup c = ui.card();
        ui.title(c, "Before you start");
        ui.bullet(c, "Set aside a few minutes, while parked or at home");
        ui.bullet(c, "Connect your phone to Wi-Fi");
        ui.small(ui.page, "Tested so far on one Pixel 7 Pro with an MG4 Urban. It may not help other cars or phones.");
        ui.primary(ui.actions, "Get started", () -> go(WARNING));
        ui.quiet(ui.actions, "Test my car for lag first", this::lagTest);
    }

    private void warning() {
        ui.progress(1, STEPS);
        ui.headline(updating ? "Update the helper" : "Expect a Google warning");
        if (updating) ui.body(ui.page, "These are the same steps as the first time. Your settings are kept.");
        ui.body(ui.page, "KeepUp installs a small helper app. Google Play Protect will probably say \"Unsafe app blocked\".");
        ViewGroup c = ui.card();
        ui.title(c, "Why?");
        ui.body(c, "Google doesn't know the helper. It's also built in an older style, because newer apps aren't allowed to change this setting.");
        c = ui.card();
        ui.title(c, "What the helper can do");
        ui.body(c, "It changes one setting: your screen's highest refresh rate. It has no internet or location access.");
        ui.body(ui.page, "Only continue if you trust where you got KeepUp. When the warning appears, choose **More details**, then **Install anyway**.");
        ui.small(ui.page, "Not sure? Stop here. Nothing has been changed.");
        ui.primary(ui.actions, "I understand, continue", () -> go(DEVELOPER));
        ui.quiet(ui.actions, "Back", this::back);
    }

    private void developerOptions() {
        ui.progress(2, STEPS);
        ui.headline("Turn on Developer options");
        ui.body(ui.page, "This is a hidden Android menu that KeepUp needs during setup. Already turned it on? Tap **Next**.");
        ViewGroup c = ui.card();
        ui.step(c, 1, "Tap **Open phone info** below.");
        ui.step(c, 2, "Find **Build number**. On some phones it's under **Software information**.");
        ui.step(c, 3, "Tap **Build number** 7 times, and enter your PIN if asked.");
        ui.step(c, 4, "Come back here and tap **Next**.");
        ui.secondary(c, "Open phone info", () -> open(new Intent(Settings.ACTION_DEVICE_INFO_SETTINGS)));
        ui.primary(ui.actions, "Next", () -> go(PAIR));
        ui.quiet(ui.actions, "Back", this::back);
    }

    private void pair() {
        ui.progress(3, STEPS);
        ui.headline("Install the helper");
        String s = SetupService.status;
        boolean running = SetupService.running;
        if (!s.isEmpty()) ui.status(running ? Ui.NEUTRAL : Ui.WARN, running ? "Setup is running" : "Setup stopped", s);
        ui.body(ui.page, "Read these steps first. You have about 3 minutes once you start, and you can try again if time runs out.");
        ViewGroup c = ui.card();
        ui.step(c, 1, "Tap **Start setup**. Allow notifications if asked: that's where you type the code.");
        ui.step(c, 2, "In Developer options, turn on **Wireless debugging**, then tap its name to open it.");
        ui.step(c, 3, "Tap **Pair device with pairing code**. Leave the code on screen.");
        ui.step(c, 4, "Pull down your notifications, tap **Enter code** on the KeepUp one, and type the 6 digits.");
        ui.step(c, 5, "If Play Protect blocks the helper, tap **More details**, then **Install anyway**.");
        ui.small(ui.page, "Wireless debugging is the only way Android lets KeepUp install its helper. The access key is deleted when setup ends.");
        if (running) ui.primary(ui.actions, "Open Developer options", this::developer);
        else ui.primary(ui.actions, s.isEmpty() ? "Start setup" : "Try again", this::start);
        ui.quiet(ui.actions, "Back", this::back);
    }

    private void open() {
        ui.progress(4, STEPS);
        ui.headline("One last step");
        ui.body(ui.page, "The helper is installed, but Android won't let it work until you open it once.");
        ViewGroup c = ui.card();
        ui.step(c, 1, "Tap **Open helper** below.");
        ui.step(c, 2, "If Android shows a permission screen, tap **Continue**.");
        ui.step(c, 3, "If it says the app was built for an older version of Android, tap **OK**.");
        ui.step(c, 4, "Come back to KeepUp.");
        ui.primary(ui.actions, "Open helper", this::helper);
    }

    private void ready(boolean update) {
        if (Info.limitIgnored(info)) ui.status(Ui.WARN, "Your phone ignores the limit", "KeepUp is set up, but your phone doesn't slow down when asked, so it probably won't fix the lag. Please share a report.");
        else ui.status(Ui.GOOD, "KeepUp is set up", "It works by itself whenever Android Auto connects. You don't need to open this app again.");
        if (update) {
            ViewGroup c = ui.card();
            ui.title(c, "Helper update available");
            ui.body(c, "Adds a check that your phone really accepts the limit, a connection history, and a choice to limit the phone all the time. The lag fix is the same, so you can skip this.");
            ui.secondary(c, "Update helper", () -> { updating = true; SetupService.status = ""; go(WARNING); });
        }
        ViewGroup c = ui.card();
        ui.title(c, "Check it in your car");
        ui.body(c, "While parked, use the lag test to see if the map keeps up. Until you've checked, follow the voice directions.");
        ui.secondary(c, "Start the lag test", this::lagTest);
        c = ui.card();
        ui.title(c, "Help other owners");
        ui.body(c, "Whether it worked or not, a short report helps show which cars and phones KeepUp works with.");
        ui.secondary(c, "Share a report", () -> open(new Intent(this, ReportActivity.class)));
        c = ui.card();
        ui.title(c, "Turn off Wireless debugging");
        ui.body(c, "It's only needed during setup. If Android says \"Please enable developer options first\", it's already off.");
        ui.secondary(c, "Open Developer options", this::developer);
        c = ui.card();
        ui.title(c, "Helper");
        ui.body(c, update ? "Turn the limit on or off." : "Choose when to limit the phone, check that your phone accepts the limit, and see your connection history.");
        ui.secondary(c, "Open helper", this::helper);
        c = ui.card();
        ui.title(c, "Uninstall");
        ui.body(c, "Remove the helper first, then uninstall KeepUp. Your phone goes back to its default refresh rate, so check **Smooth display** (or similar) under **Settings > Display**.");
        ui.secondary(c, "Remove helper", () -> open(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + SetupService.HELPER))));
        ui.small(ui.page, "Don't use Force stop on the helper, or you'll need to open it again.");
        ui.quiet(ui.page, "Help and feedback", () -> open(new Intent(Intent.ACTION_VIEW, Uri.parse(HELP))));
    }

    private void lagTest() { open(new Intent(this, LagTestActivity.class)); }

    private void go(int to) { step = to; refresh(); }

    private void back() {
        if (updating && step == WARNING) { updating = false; step = WELCOME; }
        else if (step > WELCOME) step--;
        refresh();
    }

    /** Makes the phone's Back gesture go to the previous step instead of leaving the app. */
    private void catchBack(boolean on) {
        if (Build.VERSION.SDK_INT < 33) return;
        if (on && back == null) {
            OnBackInvokedCallback c = this::back;
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, c);
            back = c;
        } else if (!on && back != null) {
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback((OnBackInvokedCallback) back);
            back = null;
        }
    }

    // Android 15 and earlier call this instead of the callback above.
    @SuppressLint("GestureBackNavigation")
    @Override public void onBackPressed() {
        if (shown.startsWith("setup") && step > WELCOME) back();
        else super.onBackPressed();
    }

    /** Android won't wake an app that has never been opened, or that was force stopped. */
    private boolean stopped() {
        return Info.stopped(this);
    }

    /** The helper inside this app always has the version number set in helper/build.gradle. */
    private boolean outdated() {
        try {
            return getPackageManager().getPackageInfo(SetupService.HELPER, 0).getLongVersionCode() < SetupService.HELPER_VERSION;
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
}
