package io.github.bgkavinga.keepup.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;

/** What KeepUp knows about the helper, Android Auto and past lag tests. */
final class Info {
    static final int UNKNOWN = -1, PROJECTION = 2;
    static final String ANDROID_AUTO = "com.google.android.projection.gearhead";
    /** The rate above which the helper's check means the phone ignored the limit. Same as LIMITED in RateCheck.java. */
    static final int LIMITED = 40;
    /**
     * Letting go, looking and tapping can take a few seconds, so only longer counts as lag. In the car we tested,
     * delay grew by about half a second for each second of dragging, which would be about 15 seconds in this test.
     */
    static final int LAG_SECONDS = 6;

    private Info() {}

    /** The helper's status, or null if it isn't installed, hasn't been opened yet, or is too old to say. */
    static Bundle helper(Context c) {
        // Asking a helper that was never opened would make Android show its permission screen.
        if (stopped(c)) return null;
        try {
            return c.getContentResolver().call(Uri.parse("content://io.github.bgkavinga.keepup.helper.info"), "info", null, null);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Android won't wake an app that has never been opened, or that was force stopped. */
    static boolean stopped(Context c) {
        try {
            return (c.getPackageManager().getApplicationInfo(SetupService.HELPER, 0).flags & ApplicationInfo.FLAG_STOPPED) != 0;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    static boolean limitIgnored(Bundle helper) { return helper != null && helper.getInt("checked_rate") > LIMITED; }

    static int connection(Context c) {
        try (Cursor q = c.getContentResolver().query(Uri.parse("content://androidx.car.app.connection"),
                new String[] {"CarConnectionState"}, null, null, null)) {
            if (q == null || !q.moveToFirst()) return UNKNOWN;
            int i = q.getColumnIndex("CarConnectionState");
            return i < 0 ? UNKNOWN : q.getInt(i);
        } catch (RuntimeException e) {
            return UNKNOWN;
        }
    }

    static String version(Context c, String name) {
        try {
            return c.getPackageManager().getPackageInfo(name, 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    private static SharedPreferences tests(Context c) { return c.getSharedPreferences("tests", Context.MODE_PRIVATE); }
    private static String key(boolean limited) { return limited ? "with" : "without"; }
    static void saveTest(Context c, boolean limited, int seconds) { tests(c).edit().putInt(key(limited), seconds).apply(); }
    /** Seconds the map kept moving in the last test, or -1 if there wasn't one. */
    static int test(Context c, boolean limited) { return tests(c).getInt(key(limited), -1); }
}
