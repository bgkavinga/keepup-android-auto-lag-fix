package io.github.bgkavinga.keepup.helper;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.provider.Settings;
import android.util.Log;

/** Limits the phone's drawing rate while Android Auto is connected and restores it afterwards. */
final class RateFix {
    static final String TAG = "KeepUp";
    static final String KEY = "peak_refresh_rate";
    static final String LIMIT = "30.0";
    static final String ACTION_CAR = "androidx.car.app.connection.action.CAR_CONNECTION_UPDATED";
    static final String STATE = "CarConnectionState";
    static final int UNKNOWN = -1, NONE = 0, PROJECTION = 2;
    private static final String ENABLED = "enabled", ACTIVE = "active", ORIGINAL = "original", LAST = "last";

    private RateFix() {}

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("fix", Context.MODE_PRIVATE); }
    static boolean isEnabled(Context c) { return prefs(c).getBoolean(ENABLED, true); }
    static boolean isActive(Context c) { return prefs(c).getBoolean(ACTIVE, false); }
    static String lastEvent(Context c) { return prefs(c).getString(LAST, "Nothing yet"); }
    static String current(Context c) { return Settings.System.getString(c.getContentResolver(), KEY); }

    static synchronized void setEnabled(Context c, boolean on) {
        prefs(c).edit().putBoolean(ENABLED, on).commit();
        update(c, connection(c), "switch turned " + (on ? "on" : "off"));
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

    static synchronized void update(Context c, int state, String why) {
        String result;
        if (!Settings.System.canWrite(c)) result = "permission missing";
        else if (state == PROJECTION && isEnabled(c)) result = limit(c);
        else if (state == UNKNOWN && isEnabled(c)) result = "car state unknown, left unchanged";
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
