package io.github.bgkavinga.keepup.helper;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.format.DateUtils;

import java.util.ArrayList;
import java.util.List;

/** Remembers when Android Auto connected and disconnected. Times only, kept on this phone. */
final class History {
    private static final String LOG = "log", START = "start";
    private static final int KEEP = 40;
    /** Coming back this soon looks like a dropout, not a new trip. */
    private static final long QUICK = 2 * DateUtils.MINUTE_IN_MILLIS;

    /** One connection. The end is 0 if it isn't known, because the phone restarted. */
    static final class Trip {
        final long start, end;
        /** How long after the previous connection this one began, if that was soon enough to be a dropout. */
        long gap = -1;
        Trip(long start, long end) { this.start = start; this.end = end; }
    }

    private History() {}

    /** A separate file, so the helper's own settings stay simple. */
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("history", Context.MODE_PRIVATE); }

    static synchronized void record(Context c, int state, boolean boot) {
        SharedPreferences p = prefs(c);
        long start = p.getLong(START, 0), now = System.currentTimeMillis();
        boolean connected = state == RateFix.PROJECTION;
        if (start != 0 && (boot || state == RateFix.NONE)) {
            List<Trip> all = trips(c);
            all.add(new Trip(start, boot ? 0 : now));
            StringBuilder s = new StringBuilder();
            for (Trip t : all.subList(Math.max(0, all.size() - KEEP), all.size())) s.append(t.start).append('-').append(t.end).append(' ');
            p.edit().putString(LOG, s.toString().trim()).remove(START).commit();
            start = 0;
        }
        if (start == 0 && connected) p.edit().putLong(START, now).commit();
    }

    /** Finished connections, oldest first. */
    static synchronized List<Trip> trips(Context c) {
        List<Trip> all = new ArrayList<>();
        long end = 0;
        for (String s : prefs(c).getString(LOG, "").split(" ")) {
            int dash = s.indexOf('-');
            if (dash < 0) continue;
            Trip t = new Trip(Long.parseLong(s.substring(0, dash)), Long.parseLong(s.substring(dash + 1)));
            t.gap = gap(end, t.start);
            end = t.end;
            all.add(t);
        }
        return all;
    }

    /** When the current connection began, or 0 if there isn't one. */
    static long current(Context c) { return prefs(c).getLong(START, 0); }

    static long currentGap(Context c) {
        List<Trip> all = trips(c);
        return all.isEmpty() ? -1 : gap(all.get(all.size() - 1).end, current(c));
    }

    private static long gap(long end, long start) {
        return end != 0 && start >= end && start - end <= QUICK ? start - end : -1;
    }

    /** Connections and dropouts since the given time. */
    static int[] count(Context c, long since) {
        int connections = 0, dropouts = 0;
        for (Trip t : trips(c)) if (t.start >= since) { connections++; if (t.gap >= 0) dropouts++; }
        if (current(c) >= since && current(c) != 0) { connections++; if (currentGap(c) >= 0) dropouts++; }
        return new int[] {connections, dropouts};
    }

    static synchronized void clear(Context c) { prefs(c).edit().remove(LOG).commit(); }
}
