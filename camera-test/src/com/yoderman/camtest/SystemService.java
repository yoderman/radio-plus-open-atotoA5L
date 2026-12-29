package com.yoderman.camtest;

import android.app.*;
import android.content.Intent;
import android.os.IBinder;
import android.view.WindowManager;

/** System version: a system overlay, which needs no setting turned on. */
public class SystemService extends Service {
    private Box box;

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(
                new NotificationChannel("box", "Camera test", NotificationManager.IMPORTANCE_LOW));
        startForeground(1, new Notification.Builder(this, "box")
                .setSmallIcon(android.R.drawable.ic_menu_camera)
                .setContentTitle("Camera test box is on")
                .build());
        box = new Box(this, true);
        box.show(WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        box.remove();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
