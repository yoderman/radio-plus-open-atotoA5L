package com.yoderman.volumetest;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.media.AudioManager;
import android.media.IVolumeController;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

/** Takes the system popup's place: Android tells us about volume changes instead of telling it. */
public class ControllerService extends Service {
    private static final int TYPE_VOLUME_OVERLAY = 2020; // Above the status bar. System apps only.
    static boolean running;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Slider slider;

    private final IVolumeController.Stub controller = new IVolumeController.Stub() {
        @Override public void volumeChanged(int stream, int flags) {
            handler.post(() -> {
                boolean popup = (flags & AudioManager.FLAG_SHOW_UI) != 0;
                Log.add("Volume changed, stream " + stream + (popup ? ", popup was asked for" : ""));
                if (popup || stream == AudioManager.STREAM_MUSIC) slider.show();
            });
        }

        @Override public void displaySafeVolumeWarning(int flags) {
            handler.post(() -> Log.add("Android asked to warn about loud volume"));
        }

        @Override public void dismiss() {
            handler.post(slider::remove);
        }

        @Override public void masterMuteChanged(int flags) {}

        @Override public void setLayoutDirection(int layoutDirection) {}

        @Override public void setA11yMode(int mode) {}
    };

    @Override public void onCreate() {
        super.onCreate();
        NotificationManager notes = getSystemService(NotificationManager.class);
        notes.createNotificationChannel(
                new NotificationChannel("test", "Volume test", NotificationManager.IMPORTANCE_LOW));
        startForeground(1, new Notification.Builder(this, "test")
                .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
                .setContentTitle("Volume test is replacing the system popup")
                .build());
        slider = new Slider(this, TYPE_VOLUME_OVERLAY);
        try {
            // Hidden from ordinary apps, open to apps signed with the system's key.
            AudioManager.class.getMethod("setVolumeController", IVolumeController.class)
                    .invoke(getSystemService(AudioManager.class), controller);
            running = true;
            Log.add("Took over from the system popup");
        } catch (ReflectiveOperationException refused) {
            Throwable why = refused.getCause() != null ? refused.getCause() : refused;
            Log.add("Could not take over: " + why);
        }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override public IBinder onBind(Intent intent) {
        return null;
    }
}
