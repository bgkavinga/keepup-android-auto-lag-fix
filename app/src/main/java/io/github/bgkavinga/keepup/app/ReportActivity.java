package io.github.bgkavinga.keepup.app;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import io.github.bgkavinga.keepup.ui.Ui;

/** Writes a short report the user can read, change and share. Nothing is sent unless they choose to. */
public class ReportActivity extends Activity {
    private static final String FORUM = "https://www.mgevs.com/threads/android-auto-picture-lagging-behind-the-sound-what-i-found-and-a-free-app-that-fixed-mine.29436/";
    private static final String ISSUES = "https://github.com/bgkavinga/keepup-android-auto-lag-fix/issues/new";
    private EditText report;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui ui = new Ui(this);
        ui.header(R.mipmap.ic_launcher, "Share a report");
        ui.headline("Tell us how it went");
        ui.body(ui.page, "Fill in your car, then check the report. You can change anything. Nothing is sent until you share it yourself.");
        report = ui.input("Report");
        report.setId(R.id.report); // Lets Android keep the text if the screen turns.
        if (b == null) report.setText(write());
        ui.small(ui.page, "It doesn't include your name, location or phone number. Forum posts and GitHub issues are public.");
        ViewGroup c = ui.card();
        ui.title(c, "Where to post it");
        ui.body(c, "These copy the report, then open the page so you can paste it.");
        ui.secondary(c, "MG EVs forum", () -> { copy(); open(FORUM); });
        ui.secondary(c, "GitHub", () -> { copy(); open(ISSUES); });
        ui.primary(ui.actions, "Share", () -> startActivity(Intent.createChooser(
                new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, report.getText().toString()), "Share report")));
        ui.quiet(ui.actions, "Copy", this::copy);
    }

    private String write() {
        Bundle h = Info.helper(this);
        String auto = Info.version(this, Info.ANDROID_AUTO), helper = Info.version(this, SetupService.HELPER);
        StringBuilder s = new StringBuilder("KeepUp report\n\nCar and year: \nCar software version: \nCountry: \nCable or wireless: \n\n");
        s.append("Phone: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL)
                .append("\nAndroid: ").append(Build.VERSION.RELEASE)
                .append("\nAndroid Auto: ").append(auto == null ? "not found" : auto)
                .append("\nKeepUp: ").append(Info.version(this, getPackageName()))
                .append(", helper ").append(helper == null ? "not installed" : helper)
                .append("\n\nLag test without the limit: ").append(result(false))
                .append("\nLag test with the limit: ").append(result(true));
        if (h != null) {
            int mode = h.getInt("mode"), rate = h.getInt("checked_rate");
            s.append("\nLimit: ").append(mode == 0 ? "off" : mode == 2 ? "all the time" : "only with Android Auto")
                    .append("\nPhone accepts the limit: ").append(rate == 0 ? "not checked" : (rate > Info.LIMITED ? "no" : "yes") + " (measured " + rate + " a second)")
                    .append("\nLast 7 days: ").append(count(h.getInt("connections"), "connection")).append(", ").append(count(h.getInt("dropouts"), "possible dropout"));
        }
        return s.append("\n\nAnything else: ").toString();
    }

    private String result(boolean limited) {
        int n = Info.test(this, limited);
        return n < 0 ? "not done" : (n >= Info.LAG_SECONDS ? "lag, " : "no lag, ") + "map stopped after about " + n + " s";
    }

    private static String count(int n, String what) { return n + " " + what + (n == 1 ? "" : "s"); }

    private void copy() {
        getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("KeepUp report", report.getText()));
        // Android 13 and later show their own message.
        if (Build.VERSION.SDK_INT < 33) Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show();
    }

    private void open(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch (RuntimeException e) { Toast.makeText(this, "Couldn't open the page. The report is copied.", Toast.LENGTH_LONG).show(); }
    }
}
