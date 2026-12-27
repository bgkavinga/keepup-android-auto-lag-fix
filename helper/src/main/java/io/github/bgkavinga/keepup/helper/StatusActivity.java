package io.github.bgkavinga.keepup.helper;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/** On/off switch and current status. */
public class StatusActivity extends Activity {
    private TextView status;
    private Button grant;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        int p = (int) (24 * getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(p, p, p, p);
        Switch on = new Switch(this);
        on.setText("Limit to 30 while Android Auto is connected");
        on.setTextSize(18);
        on.setChecked(RateFix.isEnabled(this));
        on.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton v, boolean checked) {
                RateFix.setEnabled(StatusActivity.this, checked);
                show();
            }
        });
        box.addView(on);
        status = new TextView(this);
        status.setTextSize(16);
        status.setPadding(0, p, 0, p);
        box.addView(status);
        grant = new Button(this);
        grant.setText("Allow changing system settings");
        grant.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + getPackageName())));
            }
        });
        box.addView(grant);
        ScrollView s = new ScrollView(this);
        s.setFitsSystemWindows(true);
        s.addView(box);
        setContentView(s);
    }

    @Override protected void onResume() {
        super.onResume();
        RateFix.update(this, RateFix.connection(this), "app opened");
        show();
    }

    private void show() {
        boolean ok = Settings.System.canWrite(this);
        int state = RateFix.connection(this);
        grant.setVisibility(ok ? View.GONE : View.VISIBLE);
        String rate = RateFix.current(this);
        status.setText("Permission: " + (ok ? "allowed" : "needed, tap the button below")
                + "\n\nAndroid Auto: " + (state == RateFix.PROJECTION ? "connected" : state == RateFix.UNKNOWN ? "could not check" : "not connected")
                + "\n\nPhone's highest rate: " + (rate == null ? "phone default" : rate)
                + "\n\nLast event: " + RateFix.lastEvent(this)
                + "\n\nFollow voice directions until you have checked that the map keeps up in your car.");
    }
}
