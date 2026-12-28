package io.github.bgkavinga.keepup.helper;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.Settings;
import android.util.Log;

/** Limits the phone's drawing rate, either while Android Auto is connected or all the time, and restores it afterwards. */
final class RateFix {
    static final String TAG = "KeepUp";
    static final String KEY = "peak_refresh_rate";
    static final String LIMIT = "30.0";
    static final String ACTION_CAR = "androidx.car.app.connection.action.CAR_CONNECTION_UPDATED";
    static final String STATE = "CarConnectionState";
    static final String MAIN_APP = "io.github.bgkavinga.keepup.app";
    static final int MODE_OFF = 0, MODE_CAR = 1, MODE_ALWAYS = 2;
    static final int UNKNOWN = -1, NONE = 0, PROJECTION = 2;
    private static final String ENABLED = "enabled", ACTIVE = "active", ORIGINAL = "original", LAST = "last",
            ALWAYS = "always", NEEDS_MAIN = "needs_main";

    private RateFix() {}

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("fix", Context.MODE_PRIVATE); }
    static boolean isEnabled(Context c) { return prefs(c).getBoolean(ENABLED, true); }
    static int mode(Context c) {
        return !isEnabled(c) ? MODE_OFF : prefs(c).getBoolean(ALWAYS, false) ? MODE_ALWAYS : MODE_CAR;
    }
    static boolean isActive(Context c) { return prefs(c).getBoolean(ACTIVE, false); }
    static String lastEvent(Context c) { return prefs(c).getString(LAST, "Nothing yet"); }
    static String current(Context c) { return Settings.System.getString(c.getContentResolver(), KEY); }

    static synchronized void setMode(Context c, int mode) {
        boolean leavingAlways = mode(c) == MODE_ALWAYS && mode != MODE_ALWAYS;
        prefs(c).edit().putBoolean(ENABLED, mode != MODE_OFF).putBoolean(ALWAYS, mode == MODE_ALWAYS)
                .putBoolean(NEEDS_MAIN, installed(c, MAIN_APP)).commit();
        int state = connection(c);
        // Don't leave the phone at 30 just because Android Auto couldn't be asked.
        if (leavingAlways && state == UNKNOWN) state = NONE;
        update(c, state, mode == MODE_ALWAYS ? "set to all the time" : mode == MODE_CAR ? "set to Android Auto only" : "turned off");
    }

    /**
     * Android clears the rate when this helper is uninstalled, because the helper wrote it. Uninstalling only the
     * main app leaves the helper behind, so stop limiting all the time then, or the phone would be stuck at 30.
     */
    private static boolean mainAppRemoved(Context c) {
        return mode(c) == MODE_ALWAYS && prefs(c).getBoolean(NEEDS_MAIN, false) && !installed(c, MAIN_APP);
    }

    private static boolean installed(Context c, String name) {
        try {
            c.getPackageManager().getPackageInfo(name, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /** Asks Android Auto for the connection state, using the same provider as Google's CarConnection API. */
    static int connection(Context c) {
        Cursor q = null;
        try {
            q = c.getContentResolver().query(Uri.parse("content://androidx.car.app.connection"),
                    new String[] {STATE}, null, null, null);
            if (q == null || !q.moveToFirst()) return UNKNOWN;
            int i = q.getColumnIndex(STATE);
            return i < 0 ? UNKNOWN : q.getInt(i);
        } catch (RuntimeException e) {
            Log.w(TAG, "state query failed: " + e);
            return UNKNOWN;
        } finally {
            if (q != null) q.close();
        }
    }

    /** Turns the limit on for a moment so the helper can check that the phone obeys it. */
    static synchronized boolean beginCheck(Context c) {
        if (!Settings.System.canWrite(c)) return false;
        limit(c);
        return LIMIT.equals(current(c));
    }

    static synchronized void endCheck(Context c) {
        int mode = mode(c);
        if (mode != MODE_ALWAYS && !(mode == MODE_CAR && connection(c) == PROJECTION)) restore(c);
    }

    static synchronized void update(Context c, int state, String why) {
        String result;
        if (mainAppRemoved(c)) {
            prefs(c).edit().putBoolean(ALWAYS, false).commit();
            why = "KeepUp was uninstalled";
            if (state == UNKNOWN) state = NONE;
        }
        int mode = mode(c);
        if (!Settings.System.canWrite(c)) result = "permission missing";
        else if (mode == MODE_ALWAYS || state == PROJECTION && mode == MODE_CAR) result = limit(c);
        else if (state == UNKNOWN && mode == MODE_CAR) result = "car state unknown, left unchanged";
        else result = restore(c);
        Log.i(TAG, why + ": state=" + state + " -> " + result + ", rate=" + current(c));
        prefs(c).edit().putString(LAST, android.text.format.DateFormat.format("d MMM, HH:mm:ss", System.currentTimeMillis())
                + " - " + why + ": " + result).commit();
    }

    private static String limit(Context c) {
        String now = current(c);
        if (LIMIT.equals(now)) return isActive(c) ? "already limited" : "phone was already at 30";
        // Save the user's value before changing anything, so it can be restored even after a crash or restart.
        prefs(c).edit().putBoolean(ACTIVE, true).putString(ORIGINAL, now).commit();
        return write(c, LIMIT) ? "limited to 30" : "could not change the rate";
    }

    static synchronized String restore(Context c) {
        if (!isActive(c)) return "nothing to restore";
        String now = current(c), original = prefs(c).getString(ORIGINAL, null);
        // If the user picked another rate during the drive, keep their choice.
        if (LIMIT.equals(now) && !write(c, original)) return "could not restore the rate";
        prefs(c).edit().putBoolean(ACTIVE, false).remove(ORIGINAL).commit();
        return "normal rate restored";
    }

    private static boolean write(Context c, String v) {
        try {
            Settings.System.putString(c.getContentResolver(), KEY, v);
            String now = current(c);
            return v == null ? now == null : v.equals(now);
        } catch (RuntimeException e) {
            Log.e(TAG, "write failed", e);
            return false;
        }
    }
}
