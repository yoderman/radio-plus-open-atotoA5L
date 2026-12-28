package com.yoderman.volumetest;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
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
        Button start = new Button(this);
        start.setText("Start: replace the system popup");
        start.setOnClickListener(v -> startForegroundService(new Intent(this, ControllerService.class)));
        column.addView(start);
        TextView help = text(16);
        help.setText("Turn the unsigned Volume Test off first. Press Start, then change the volume here "
                + "and in other apps. To get the system popup back, restart the unit.");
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
        status.setText(ControllerService.running ? "Test is ON" : "Test is OFF");
        log.setText(Log.text());
    }
}
