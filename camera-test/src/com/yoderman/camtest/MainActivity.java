package com.yoderman.camtest;

import android.app.Activity;
import android.content.*;
import android.os.*;
import android.provider.Settings;
import android.widget.*;

public class MainActivity extends Activity {
    private TextView log;

    private boolean system() {
        return getPackageName().endsWith(".system");
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(24, 24, 24, 24);
        if (system()) {
            text(column, "SYSTEM version (three green boxes). Running as system: "
                    + (android.os.Process.myUid() == android.os.Process.SYSTEM_UID));
            button(column, "Turn box on", () -> startForegroundService(new Intent(this, SystemService.class)));
            button(column, "Turn box off", () -> stopService(new Intent(this, SystemService.class)));
        } else {
            text(column, "NORMAL version (blue box, top left). Turn on \"Camera test (normal)\" "
                    + "in Accessibility. Turn it off there to remove the box.");
            button(column, "Open Accessibility settings", () -> {
                try {
                    startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                } catch (ActivityNotFoundException e) {
                    Box.log(this, "Accessibility settings not found");
                    show();
                }
            });
        }
        button(column, "Refresh log", this::show);
        log = text(column, "");
        ScrollView scroll = new ScrollView(this);
        scroll.addView(column);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        show();
    }

    private void show() {
        SharedPreferences prefs = getSharedPreferences("log", MODE_PRIVATE);
        String windows = prefs.getString("windows", null);
        log.setText((windows == null ? "" : "Windows in reverse (top first):\n" + windows + "\n")
                + prefs.getString("log", "Nothing logged yet."));
    }

    private TextView text(LinearLayout column, String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(20);
        column.addView(t);
        return t;
    }

    private void button(LinearLayout column, String label, Runnable action) {
        Button b = new Button(this);
        b.setText(label);
        b.setOnClickListener(v -> action.run());
        column.addView(b);
    }
}
