package com.yoderman.camtest;

import android.content.*;

/** System version only: puts the box back after a restart. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            c.startForegroundService(new Intent(c, SystemService.class));
        }
    }
}
