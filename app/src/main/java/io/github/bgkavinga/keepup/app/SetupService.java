package io.github.bgkavinga.keepup.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Process;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import io.github.muntashirakon.adb.android.AdbMdns;

/** Finds this phone's pairing service, takes the code from a notification, and installs the helper. */
public class SetupService extends Service {
    static final String TAG = "KeepUpSetup", HELPER = "io.github.bgkavinga.keepup.helper";
    static final int HELPER_VERSION = 3;
    static volatile String status = "";
    static volatile boolean running;
    private static final String CHANNEL = "setup", CODE = "code", ACTION_CODE = "code";
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private AdbMdns finder;
    private volatile String host;
    private volatile int port = -1;
    private volatile boolean working;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        NotificationChannel c = new NotificationChannel(CHANNEL, "Setup", NotificationManager.IMPORTANCE_HIGH);
        getSystemService(NotificationManager.class).createNotificationChannel(c);
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        foreground(note("Waiting for the pairing code screen", "In Wireless debugging, tap \"Pair device with pairing code\". An Enter code button appears here once the 6-digit code is showing.", false));
        if (i != null && ACTION_CODE.equals(i.getAction())) {
            Bundle r = RemoteInput.getResultsFromIntent(i);
            CharSequence typed = r == null ? null : r.getCharSequence(CODE);
            String code = typed == null ? "" : typed.toString().replaceAll("\\D", "");
            if (working) return START_NOT_STICKY;
            if (code.length() != 6) { say("That code wasn't 6 digits. Please try again.", true); return START_NOT_STICKY; }
            if (host == null || port <= 0) { say("The pairing screen closed. Tap \"Pair device with pairing code\" again.", false); find(); return START_NOT_STICKY; }
            working = true;
            worker.execute(() -> setup(host, port, code));
        } else {
            running = true;
            status = "Waiting for the pairing code screen.";
            find();
        }
        return START_NOT_STICKY;
    }

    private void find() {
        if (finder != null) return;
        finder = new AdbMdns(this, AdbMdns.SERVICE_TYPE_TLS_PAIRING, (InetAddress a, int p) -> {
            if (working) return;
            host = a == null ? null : a.getHostAddress();
            port = p;
            Log.i(TAG, "pairing service " + (p > 0 ? "found" : "gone"));
            if (p > 0 && host != null) say("Type the 6-digit code here. Keep the code screen open.", true);
            else say("In Wireless debugging, tap \"Pair device with pairing code\". An Enter code button appears here once the 6-digit code is showing.", false);
        });
        finder.start();
    }

    private void setup(String h, int p, String code) {
        try (AdbSession adb = new AdbSession()) {
            say("Pairing...", false);
            if (!adb.pair(h, p, code)) throw new IOException("Pairing was refused. Get a new code and try again.");
            say("Connecting...", false);
            if (!adb.connectTls(this, 15000)) throw new IOException("Paired, but could not connect. Turn Wireless debugging off and on, then try again.");
            say("Installing the helper...", false);
            byte[] apk = asset("helper.apk");
            int user = Process.myUid() / 100000;
            // Android 14 and later block apps built for old versions unless this flag is given.
            String bypass = Build.VERSION.SDK_INT >= 34 ? " --bypass-low-target-sdk-block" : "";
            String out = adb.run("cmd package install -r" + bypass + " --user " + user + " -S " + apk.length, apk);
            Log.i(TAG, "install: " + out);
            if (out.contains("VERIFICATION_FAILURE")) {
                end("Google Play Protect blocked the helper, so nothing was changed. If you trust this app, start setup again and choose More details, then Install anyway.");
                return;
            }
            if (!out.contains("Success")) throw new IOException("Android refused the helper: " + out);
            out = adb.run("appops set --user " + user + " " + HELPER + " WRITE_SETTINGS allow", null);
            if (!out.isEmpty()) Log.w(TAG, "appops: " + out);
            end("Almost done: tap here, then open the helper once.");
        } catch (Throwable e) {
            Log.e(TAG, "setup failed", e);
            String m = e.getMessage();
            end("Setup didn't finish. " + (m == null ? e.getClass().getSimpleName() : m));
        }
    }

    private byte[] asset(String name) throws IOException {
        try (InputStream in = getAssets().open(name)) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            for (int n; (n = in.read(b)) > 0; ) o.write(b, 0, n);
            return o.toByteArray();
        }
    }

    private void say(String text, boolean ask) {
        status = text;
        getSystemService(NotificationManager.class).notify(1, note("KeepUp setup", text, ask));
    }

    private void end(String text) {
        status = text;
        working = false;
        running = false;
        stopForeground(STOP_FOREGROUND_REMOVE);
        getSystemService(NotificationManager.class).notify(2, note("KeepUp setup", text, false));
        stopSelf();
    }

    private void foreground(Notification n) {
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE);
        else startForeground(1, n);
    }

    private Notification note(String title, String text, boolean ask) {
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = new Notification.Builder(this, CHANNEL).setSmallIcon(R.drawable.ic_stat_keepup).setColor(0xFF0B6B57)
                .setContentTitle(title).setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(open).setAutoCancel(true).setOnlyAlertOnce(!ask);
        if (ask) {
            // Mutable because Android adds the typed code to this intent; it is explicit, so only this service gets it.
            PendingIntent reply = PendingIntent.getForegroundService(this, 1, new Intent(this, SetupService.class).setAction(ACTION_CODE),
                    PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0));
            b.addAction(new Notification.Action.Builder(null, "Enter code", reply)
                    .addRemoteInput(new RemoteInput.Builder(CODE).setLabel("6-digit code").build()).build());
        }
        return b.build();
    }

    @Override public void onTimeout(int startId) { end("Setup timed out after 3 minutes. Tap Start setup to try again."); }

    @Override public void onDestroy() {
        running = false;
        if (finder != null) finder.stop();
        worker.shutdown();
    }
}
