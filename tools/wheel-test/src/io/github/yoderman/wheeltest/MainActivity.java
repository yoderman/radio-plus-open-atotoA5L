package io.github.yoderman.wheeltest;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Bundle;
import android.os.Process;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.BufferedReader;
import java.io.FileReader;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Arrays;

/** Shows everything the steering wheel buttons send, to find out what an app can do with them. */
public class MainActivity extends Activity {
    private final StringBuilder log = new StringBuilder();
    private TextView out;
    private TextView status;
    private long last;
    private Object mcu;
    private Object listener;
    private int flags;
    private MediaSession session;

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            KeyEvent key = intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
            add("broadcast " + intent.getAction().replace("android.intent.action.", "")
                    + (key == null ? "" : "  " + describe(key)));
        }
    };

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        root.setPadding(12, 8, 12, 8);

        status = text(20);
        root.addView(status);

        LinearLayout row = new LinearLayout(this);
        button(row, "Listen: wheel", v -> listen(1));
        button(row, "Listen: all", v -> listen(1 | 4 | 16 | 32));
        button(row, "Stop listening", v -> listen(0));
        button(row, "Saved buttons", v -> saved());
        button(row, "Clear", v -> {
            log.setLength(0);
            out.setText("");
        });
        root.addView(row);

        out = text(18);
        out.setTypeface(Typeface.MONOSPACE);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(out);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        showStatus();
    }

    private TextView text(int size) {
        TextView view = new TextView(this);
        view.setTextSize(size);
        view.setTextColor(Color.WHITE);
        return view;
    }

    private void button(LinearLayout row, String label, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(18);
        b.setFocusable(false);
        b.setOnClickListener(click);
        row.addView(b, new LinearLayout.LayoutParams(0, 80, 1));
    }

    private void showStatus() {
        status.setText((Process.myUid() == Process.SYSTEM_UID ? "SYSTEM app" : "Normal app")
                + "  -  wheel listener: " + (flags == 0 ? "off" : flags == 1 ? "wheel" : "all"));
    }

    @Override
    protected void onStart() {
        super.onStart();
        IntentFilter filter = new IntentFilter();
        filter.addAction("android.intent.action.KSRC_BUTTON");
        filter.addAction("android.intent.action.GLOBAL_BUTTON");
        filter.addAction(Intent.ACTION_MEDIA_BUTTON);
        registerReceiver(receiver, filter);
        session = new MediaSession(this, "wheeltest");
        session.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS
                | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
        session.setCallback(new MediaSession.Callback() {
            @Override
            public boolean onMediaButtonEvent(Intent intent) {
                KeyEvent key = intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
                if (key != null) add("media     " + describe(key));
                return true;
            }
        });
        session.setPlaybackState(new PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_SKIP_TO_NEXT
                        | PlaybackState.ACTION_SKIP_TO_PREVIOUS)
                .setState(PlaybackState.STATE_PLAYING, 0, 1f).build());
        session.setActive(true);
    }

    @Override
    protected void onStop() {
        // Hand the wheel back to the unit whenever this screen is not showing.
        listen(0);
        unregisterReceiver(receiver);
        session.release();
        super.onStop();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(event);
        add("key       " + describe(event));
        // Not consumed for volume, so the unit's own volume still works and can be seen.
        return super.dispatchKeyEvent(event);
    }

    private static String describe(KeyEvent e) {
        String action = e.getAction() == KeyEvent.ACTION_DOWN ? "down"
                : e.getAction() == KeyEvent.ACTION_UP ? "up  " : "act " + e.getAction();
        return action + " " + e.getKeyCode() + " " + KeyEvent.keyCodeToString(e.getKeyCode())
                + (e.getRepeatCount() > 0 ? " repeat " + e.getRepeatCount() : "")
                + (e.isLongPress() ? " long" : "");
    }

    private synchronized void add(String line) {
        long now = SystemClock.uptimeMillis();
        String gap = last == 0 ? "" : "+" + Math.min(now - last, 99999);
        last = now;
        runOnUiThread(() -> {
            log.insert(0, String.format("%7s  %s%n", gap, line));
            if (log.length() > 8000) log.setLength(8000);
            out.setText(log);
        });
    }

    /** Asks the unit's own key service (android.carsource.McuManager) for button events. */
    private void listen(int wanted) {
        try {
            Class<?> type = Class.forName("android.carsource.McuManager");
            Class<?> callback = Class.forName("android.carsource.McuManager$OnEventListener");
            Method set = type.getMethod("setOnEventListener", callback, int.class);
            if (flags != 0) {
                set.invoke(mcu, null, flags);
                flags = 0;
                add("listener off");
            }
            if (wanted != 0) {
                if (mcu == null) mcu = type.getMethod("getsInstance").invoke(null);
                InvocationHandler handler = (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "equals": return proxy == args[0];
                        case "hashCode": return System.identityHashCode(proxy);
                        case "toString": return "listener";
                        default: event(args); return null;
                    }
                };
                listener = Proxy.newProxyInstance(callback.getClassLoader(), new Class[] {callback}, handler);
                set.invoke(mcu, listener, wanted);
                flags = wanted;
                add("listener on, flags " + wanted);
            }
        } catch (InvocationTargetException e) {
            add("listener failed: " + e.getCause());
        } catch (Exception e) {
            add("listener failed: " + e);
        }
        showStatus();
    }

    private void event(Object[] args) {
        StringBuilder line = new StringBuilder("unit     ");
        for (Object a : args) {
            if (a instanceof Integer) {
                int v = (Integer) a;
                line.append(' ').append(v).append(" (0x").append(Integer.toHexString(v)).append(')');
            } else if (a instanceof byte[]) {
                line.append(" bytes ").append(Arrays.toString((byte[]) a));
            } else {
                line.append(' ').append(a);
            }
        }
        add(line.toString());
    }

    /** What the unit has stored for the buttons now. */
    private void saved() {
        for (String name : new String[] {"swc_long_press_time", "swc_repeat_time", "swc_pullup",
                "swc_tolerance", "user_key1_action", "user_key2_action", "hcnhw/swc_type_predefined",
                "hcnhw/can_type_settings"}) {
            String value;
            try {
                value = Settings.System.getString(getContentResolver(), name);
            } catch (Exception e) {
                value = e.getClass().getSimpleName();
            }
            add(name + " = " + value);
        }
        for (String path : new String[] {"/data/system/swcmaps.xml", "/apd/keymaps.xml"}) {
            StringBuilder text = new StringBuilder(path + ":\n");
            try (BufferedReader in = new BufferedReader(new FileReader(path))) {
                String line;
                int n = 0;
                while ((line = in.readLine()) != null && n++ < 60) text.append(line.trim()).append('\n');
            } catch (Exception e) {
                text.append(e.getMessage());
            }
            add(text.toString());
        }
    }
}
