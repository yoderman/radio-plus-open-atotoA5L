package com.yoderman.volumetest;

import android.accessibilityservice.AccessibilityService;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

public class KeyService extends AccessibilityService {
    private AudioManager audio;
    private Slider slider;
    private long caughtAt = -10_000;

    // Android sends this for every volume change, whoever made it.
    private final BroadcastReceiver changes = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            int stream = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", -1);
            int value = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_VALUE", -1);
            int old = intent.getIntExtra("android.media.EXTRA_PREV_VOLUME_STREAM_VALUE", -1);
            if (value == old || stream != AudioManager.STREAM_MUSIC) return;
            boolean ours = SystemClock.elapsedRealtime() - caughtAt < 1000;
            Log.add("Media volume " + old + " > " + value + (ours ? "" : "  (no button caught)"));
            if (!ours) slider.show();
        }
    };

    @Override protected void onServiceConnected() {
        audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        slider = new Slider(this, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY);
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
            slider.show();
        }
        return true; // Swallow both halves of the press.
    }

    @Override public boolean onUnbind(Intent intent) {
        slider.remove();
        unregisterReceiver(changes);
        Log.add("Test turned off");
        return false;
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override public void onInterrupt() {}
}
