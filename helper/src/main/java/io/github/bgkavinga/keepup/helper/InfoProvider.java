package io.github.bgkavinga.keepup.helper;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Process;
import android.text.format.DateUtils;

/** Lets the main KeepUp app read the helper's status. Read-only, and refused to apps not signed with the same key. */
public class InfoProvider extends ContentProvider {
    @Override public boolean onCreate() { return true; }

    @Override public Bundle call(String method, String arg, Bundle extras) {
        Context c = getContext();
        if (c.getPackageManager().checkSignatures(Binder.getCallingUid(), Process.myUid()) != PackageManager.SIGNATURE_MATCH)
            throw new SecurityException("Only KeepUp can read this");
        if (!"info".equals(method)) return null;
        int[] week = History.count(c, System.currentTimeMillis() - DateUtils.WEEK_IN_MILLIS);
        Bundle b = new Bundle();
        b.putInt("mode", RateFix.mode(c));
        b.putBoolean("limited", RateFix.LIMIT.equals(RateFix.current(c)));
        b.putInt("checked_rate", RateCheck.saved(c));
        b.putInt("connections", week[0]);
        b.putInt("dropouts", week[1]);
        return b;
    }

    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) { return null; }
    @Override public String getType(Uri u) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
