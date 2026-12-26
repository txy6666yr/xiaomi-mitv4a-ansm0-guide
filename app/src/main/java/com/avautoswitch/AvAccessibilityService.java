package com.avautoswitch;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;

/** 开机时代系统自动绑定无障碍服务，借此绕过 stopped 状态不被 BOOT_COMPLETED 送达的问题。 */
public class AvAccessibilityService extends AccessibilityService {
    private static final String TAG = "AvAutoSwitch";

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        Log.i(TAG, "AccessibilityService connected");
        try {
            startService(new Intent(this, WatchService.class));
        } catch (Throwable t) {
            Log.e(TAG, "start WatchService failed", t);
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public void onDestroy() {
        Log.i(TAG, "AccessibilityService destroyed");
        super.onDestroy();
    }
}
