package com.yoderman.camtest;

import android.accessibilityservice.AccessibilityService;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

/** Normal version: an accessibility overlay. It reads nothing from the screen. */
public class AccessService extends AccessibilityService {
    private Box box;

    @Override
    protected void onServiceConnected() {
        if (box != null) return;
        box = new Box(this, false);
        box.show(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY);
    }

    @Override
    public boolean onUnbind(android.content.Intent intent) {
        if (box != null) box.remove();
        box = null;
        return false;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override
    public void onInterrupt() {}
}
