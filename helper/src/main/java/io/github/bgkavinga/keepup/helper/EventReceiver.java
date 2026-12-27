package io.github.bgkavinga.keepup.helper;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Woken by Android when Android Auto connects or disconnects, after a restart, and after an update. */
public class EventReceiver extends BroadcastReceiver {
    @Override public void onReceive(final Context c, Intent i) {
        final String action = String.valueOf(i.getAction());
        final PendingResult done = goAsync();
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    // Always ask Android Auto itself: any app could send this broadcast.
                    int state = RateFix.connection(c);
                    boolean boot = Intent.ACTION_BOOT_COMPLETED.equals(action);
                    // A restart always ends the car session; a later connection sends its own event.
                    if (boot && state == RateFix.UNKNOWN) state = RateFix.NONE;
                    RateFix.update(c, state, boot ? "phone restarted"
                            : RateFix.ACTION_CAR.equals(action) ? "car connection changed" : "app updated");
                } finally {
                    done.finish();
                }
            }
        }).start();
    }
}
