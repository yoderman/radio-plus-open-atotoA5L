package com.yoderman.camtest;

import android.content.*;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.view.*;
import android.widget.TextView;
import java.io.*;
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
    private final Handler handler = new Handler(Looper.getMainLooper());
    // System version only: one box per window layer, to see which the camera leaves visible.
    private static final int[] TYPES = {2020, 2015, 2006};
    private static final String[] NAMES = {"A (volume layer)", "B (top layer)", "C (as before)"};
    private final TextView[] extra = new TextView[TYPES.length];

    Box(Context context, boolean system) {
        this.context = context;
        this.system = system;
        view = label(system ? 0xE0187A2E : 0xE01F5FD0);
        if (system) for (int i = 0; i < TYPES.length; i++) extra[i] = label(0xE0187A2E);
        say("no reverse signal yet");
    }

    private TextView label(int color) {
        TextView t = new TextView(context);
        t.setTextColor(Color.WHITE);
        t.setTextSize(20);
        t.setPadding(16, 10, 16, 10);
        t.setBackgroundColor(color);
        return t;
    }

    private void say(String state) {
        if (!system) view.setText("NORMAL test\n" + state);
        else for (int i = 0; i < TYPES.length; i++) extra[i].setText(NAMES[i] + "\n" + state);
    }

    private void addSystemBoxes() {
        WindowManager windows = context.getSystemService(WindowManager.class);
        for (int i = 0; i < TYPES.length; i++) {
            if (extra[i].isAttachedToWindow()) windows.removeViewImmediate(extra[i]);
            WindowManager.LayoutParams p = params(320, TYPES[i]);
            p.gravity = Gravity.TOP | Gravity.LEFT;
            p.x = 10 + i * 342;
            p.y = 60;
            try {
                windows.addView(extra[i], p);
            } catch (RuntimeException e) {
                log(context, "box " + NAMES[i] + " FAILED: " + e);
            }
        }
    }

    private static WindowManager.LayoutParams params(int width, int type) {
        return new WindowManager.LayoutParams(
                width, WindowManager.LayoutParams.WRAP_CONTENT, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
    }

    /** The system may list its windows: record them, top last, while the camera is up. */
    private void recordWindows() {
        new Thread(() -> {
            StringBuilder out = new StringBuilder();
            try {
                BufferedReader in = new BufferedReader(new InputStreamReader(
                        Runtime.getRuntime().exec("dumpsys window windows").getInputStream()));
                String line, name = "";
                while ((line = in.readLine()) != null) {
                    if (line.contains("Window #")) {
                        name = line.replaceAll(".*u\\d+ (.*)\\}.*", "$1").trim();
                    } else if (line.contains("mBaseLayer=")) {
                        name += "  L" + line.replaceAll(".*mBaseLayer=(\\d+).*", "$1");
                    } else if (line.contains("isOnScreen=true")) {
                        out.insert(0, name + "\n");
                    }
                }
            } catch (IOException e) {
                out.append(e);
            }
            context.getSharedPreferences("log", Context.MODE_PRIVATE).edit()
                    .putString("windows", out.toString()).apply();
        }).start();
    }

    void show(int windowType) {
        if (system) {
            addSystemBoxes();
            log(context, "boxes added");
        } else {
            WindowManager.LayoutParams p = params(320, windowType);
            p.gravity = Gravity.TOP | Gravity.LEFT;
            p.y = 60;
            try {
                context.getSystemService(WindowManager.class).addView(view, p);
                shown = true;
                log(context, "box added");
            } catch (RuntimeException e) {
                log(context, "box FAILED: " + e);
            }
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
        handler.removeCallbacksAndMessages(null);
        for (TextView t : extra) {
            if (t != null && t.isAttachedToWindow()) {
                context.getSystemService(WindowManager.class).removeViewImmediate(t);
            }
        }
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
            boolean on = intent.getBooleanExtra("REVSTATUS", false);
            say(on ? "REVERSE ON" : "reverse off");
            handler.removeCallbacksAndMessages(null);
            if (system && on) {
                // Added again once the camera is up, in case order of arrival matters.
                handler.postDelayed(this::addSystemBoxes, 1500);
                handler.postDelayed(this::recordWindows, 3000);
            }
        }
    }

    static void log(Context c, String line) {
        SharedPreferences prefs = c.getSharedPreferences("log", Context.MODE_PRIVATE);
        String time = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
        String all = time + "  " + line + "\n" + prefs.getString("log", "");
        prefs.edit().putString("log", all.length() > 4000 ? all.substring(0, 4000) : all).apply();
    }
}
