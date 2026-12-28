package com.yoderman.volumetest;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private TextView status;
    private TextView log;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(32, 24, 32, 24);
        status = text(20);
        column.addView(status);
        Button settings = new Button(this);
        settings.setText("Open accessibility settings");
        settings.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            } catch (ActivityNotFoundException missing) {
                Log.add("No accessibility settings on this device");
            }
        });
        column.addView(settings);
        TextView help = text(16);
        help.setText("Turn on Volume Test there, then press the volume buttons or turn the knob, "
                + "here and in other apps. Note whether the system popup still appears, "
                + "then come back and take a picture of the list below.");
        column.addView(help);
        log = text(16);
        log.setPadding(0, 24, 0, 0);
        column.addView(log);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(column);
        setContentView(scroll);
    }

    private TextView text(int size) {
        TextView view = new TextView(this);
        view.setTextSize(size);
        return view;
    }

    @Override protected void onResume() {
        super.onResume();
        Log.onChange = this::refresh;
        refresh();
    }

    @Override protected void onPause() {
        Log.onChange = null;
        super.onPause();
    }

    private void refresh() {
        String on = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        status.setText(on != null && on.contains(getPackageName() + "/") ? "Test is ON" : "Test is OFF");
        log.setText(Log.text());
    }
}
