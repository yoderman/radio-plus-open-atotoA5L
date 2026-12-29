package com.yoderman.camtest;

import android.content.*;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.view.*;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.*;

/** The test box drawn over everything, and a record of the reverse-gear signals it hears. */
final class Box extends BroadcastReceiver {
    private static final String REVSTATUS = "android.mcu.device.action.REVSTATUS";
    private static final String[] ACTIONS = {
        REVSTATUS,
        "android.mcu.device.action.PARKING",
        "android.backcar.action.PREPARE_START",
        "android.backcar.action.FINISH",
        "autochips.intent.action.ARM2_BACKCAR_EXIT",
    };

    private final Context context;
    private final boolean system;
    private final TextView view;
    private boolean shown;

    Box(Context context, boolean system) {
        this.context = context;
        this.system = system;
        view = new TextView(context);
        view.setTextColor(Color.WHITE);
        view.setTextSize(20);
        view.setPadding(16, 10, 16, 10);
        view.setBackgroundColor(system ? 0xE0187A2E : 0xE01F5FD0);
        say("no reverse signal yet");
    }

    private void say(String state) {
        view.setText((system ? "SYSTEM test" : "NORMAL test") + "\n" + state);
    }

    void show(int windowType) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                320, WindowManager.LayoutParams.WRAP_CONTENT, windowType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        // Opposite top corners, so both versions can be seen at once.
        p.gravity = Gravity.TOP | (system ? Gravity.RIGHT : Gravity.LEFT);
        p.y = 60;
        try {
            context.getSystemService(WindowManager.class).addView(view, p);
            shown = true;
            log(context, "box added");
        } catch (RuntimeException e) {
            log(context, "box FAILED: " + e);
        }
        IntentFilter filter = new IntentFilter();
        for (String a : ACTIONS) filter.addAction(a);
        filter.setPriority(999);
        context.registerReceiver(this, filter);
    }

    void remove() {
        context.unregisterReceiver(this);
        if (shown) context.getSystemService(WindowManager.class).removeView(view);
        shown = false;
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        String name = intent.getAction().substring(intent.getAction().lastIndexOf('.') + 1);
        String extras = "";
        if (intent.getExtras() != null) {
            for (String key : intent.getExtras().keySet()) {
                extras += " " + key + "=" + intent.getExtras().get(key);
            }
        }
        log(c, name + extras);
        if (REVSTATUS.equals(intent.getAction())) {
            say(intent.getBooleanExtra("REVSTATUS", false) ? "REVERSE ON" : "reverse off");
        }
    }

    static void log(Context c, String line) {
        SharedPreferences prefs = c.getSharedPreferences("log", Context.MODE_PRIVATE);
        String time = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
        String all = time + "  " + line + "\n" + prefs.getString("log", "");
        prefs.edit().putString("log", all.length() > 4000 ? all.substring(0, 4000) : all).apply();
    }
}
