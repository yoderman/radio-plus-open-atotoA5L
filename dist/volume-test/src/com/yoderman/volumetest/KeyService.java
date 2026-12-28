package com.yoderman.volumetest;

import android.accessibilityservice.AccessibilityService;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

public class KeyService extends AccessibilityService {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private AudioManager audio;
    private LinearLayout bar;
    private TextView label;
    private ProgressBar level;
    private long caughtAt = -10_000;
    private final Runnable hide = this::remove;

    // Android sends this for every volume change, whoever made it.
    private final BroadcastReceiver changes = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            int stream = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", -1);
            int value = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_VALUE", -1);
            int old = intent.getIntExtra("android.media.EXTRA_PREV_VOLUME_STREAM_VALUE", -1);
            if (value == old || stream != AudioManager.STREAM_MUSIC) return;
            boolean ours = SystemClock.elapsedRealtime() - caughtAt < 1000;
            Log.add("Media volume " + old + " > " + value + (ours ? "" : "  (no button caught)"));
            if (!ours) show(value, "Volume (changed elsewhere)");
        }
    };

    @Override protected void onServiceConnected() {
        audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        registerReceiver(changes, new IntentFilter("android.media.VOLUME_CHANGED_ACTION"));
        Log.add("Test turned on");
    }

    @Override protected boolean onKeyEvent(KeyEvent event) {
        int code = event.getKeyCode();
        int direction;
        if (code == KeyEvent.KEYCODE_VOLUME_UP) direction = AudioManager.ADJUST_RAISE;
        else if (code == KeyEvent.KEYCODE_VOLUME_DOWN) direction = AudioManager.ADJUST_LOWER;
        else if (code == KeyEvent.KEYCODE_VOLUME_MUTE) direction = AudioManager.ADJUST_TOGGLE_MUTE;
        else return false;
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            caughtAt = SystemClock.elapsedRealtime();
            Log.add("Caught " + KeyEvent.keyCodeToString(code));
            try {
                // No flags, so the system is not asked to show its popup.
                audio.adjustSuggestedStreamVolume(direction, AudioManager.STREAM_MUSIC, 0);
            } catch (SecurityException refused) {
                Log.add("Volume change refused");
            }
            show(audio.getStreamVolume(AudioManager.STREAM_MUSIC), "Volume");
        }
        return true; // Swallow both halves of the press.
    }

    private void show(int value, String title) {
        if (bar == null) {
            bar = new LinearLayout(this);
            bar.setBackgroundColor(Color.BLACK);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            bar.setPadding(24, 0, 24, 0);
            label = new TextView(this);
            label.setTextColor(Color.WHITE);
            label.setTextSize(20);
            label.setPadding(0, 0, 24, 0);
            bar.addView(label);
            level = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            bar.addView(level, new LinearLayout.LayoutParams(0, -2, 1));
            WindowManager.LayoutParams where = new WindowManager.LayoutParams(
                    -1, Math.round(60 * getResources().getDisplayMetrics().density),
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                    PixelFormat.OPAQUE);
            where.gravity = Gravity.TOP;
            getSystemService(WindowManager.class).addView(bar, where);
        }
        int max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        level.setMax(max);
        level.setProgress(value);
        label.setText(title + "  " + value + " / " + max);
        handler.removeCallbacks(hide);
        handler.postDelayed(hide, 2000);
    }

    private void remove() {
        View shown = bar;
        bar = null;
        if (shown != null) getSystemService(WindowManager.class).removeView(shown);
    }

    @Override public boolean onUnbind(Intent intent) {
        handler.removeCallbacks(hide);
        remove();
        unregisterReceiver(changes);
        Log.add("Test turned off");
        return false;
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override public void onInterrupt() {}
}
