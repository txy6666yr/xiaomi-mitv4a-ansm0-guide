package com.avautoswitch;

import android.app.Notification;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import java.util.List;

/** 监听 TV 输入源热插拔：AV 信号出现→切 AV；AV 信号消失→打开配置的应用（默认 MyDV）；开机无 AV→打开配置的应用。 */
public class WatchService extends Service {
    private static final String TAG = "AvAutoSwitch";
    private static final String XIAOMI_PKG = "com.xiaomi.mitv.tvplayer";
    private static final String XIAOMI_ACTIVITY = "com.xiaomi.mitv.tvplayer.ExternalSourceActivity";
    private static final String XIAOMI_ACTION = "com.xiaomi.mitv.tvplayer.EXTSRC_PLAY";
    private static final int XIAOMI_AV_INPUT = 2;
    static final String DEFAULT_FALLBACK_PKG = "com.github.mytv.dv";
    static final String DEFAULT_FALLBACK_CLS = "com.github.mytv.dv.MainActivity";

    private TvInputManager mTvInputManager;
    private Handler mHandler;

    private final TvInputManager.TvInputCallback mCallback = new TvInputManager.TvInputCallback() {
        @Override
        public void onInputAdded(String inputId) {
            Log.i(TAG, "onInputAdded: " + inputId);
            if (isAv(inputId)) {
                switchToAv();
            }
        }

        @Override
        public void onInputRemoved(String inputId) {
            Log.i(TAG, "onInputRemoved: " + inputId);
            if (isAv(inputId)) {
                openFallback();
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        mHandler = new Handler(Looper.getMainLooper());
        mTvInputManager = (TvInputManager) getSystemService(TV_INPUT_SERVICE);
        try {
            mTvInputManager.registerCallback(mCallback, mHandler);
        } catch (Throwable t) {
            Log.e(TAG, "registerCallback failed", t);
        }
        try {
            Notification.Builder b = new Notification.Builder(this);
            b.setContentTitle("AV 自动切源");
            b.setContentText("正在监听 AV 信号");
            b.setSmallIcon(android.R.drawable.ic_dialog_info);
            startForeground(1, b.build());
        } catch (Throwable t) {
            Log.e(TAG, "startForeground failed", t);
        }
        // 开机时输入源列表可能稍晚才稳定，延迟再检查一次：有 AV → 切 AV；无 AV → 打开配置的应用
        mHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                checkNow();
            }
        }, 10000);
    }

    private void checkNow() {
        try {
            List<TvInputInfo> list = mTvInputManager.getTvInputList();
            boolean av = false;
            for (TvInputInfo info : list) {
                Log.i(TAG, "input: " + info.getId());
                if (isAv(info.getId())) {
                    av = true;
                }
            }
            if (av) {
                switchToAv();
            } else {
                openFallback();
            }
        } catch (Throwable t) {
            Log.e(TAG, "checkNow failed", t);
        }
    }

    private static boolean isAv(String inputId) {
        return inputId != null && inputId.contains("AV1InputService");
    }

    private void switchToAv() {
        try {
            Intent i = new Intent(XIAOMI_ACTION);
            i.setClassName(XIAOMI_PKG, XIAOMI_ACTIVITY);
            i.putExtra("input", XIAOMI_AV_INPUT);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            Log.i(TAG, "switchToAv: intent sent");
        } catch (Throwable t) {
            Log.e(TAG, "switchToAv failed", t);
        }
    }

    /** 打开设置页里选定的应用（默认 MyDV）。 */
    private void openFallback() {
        SharedPreferences sp = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE);
        String pkg = sp.getString(MainActivity.KEY_PKG, "");
        String cls = sp.getString(MainActivity.KEY_CLS, "");
        if (pkg.isEmpty()) {
            pkg = DEFAULT_FALLBACK_PKG;
            cls = DEFAULT_FALLBACK_CLS;
        }
        try {
            Intent i = new Intent(Intent.ACTION_MAIN);
            if (cls != null && !cls.isEmpty()) {
                i.setClassName(pkg, cls);
            } else {
                i = getPackageManager().getLaunchIntentForPackage(pkg);
                if (i == null) {
                    goHome();
                    return;
                }
            }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            Log.i(TAG, "openFallback: " + pkg + "/" + cls);
        } catch (Throwable t) {
            Log.e(TAG, "openFallback failed: " + pkg, t);
            goHome();
        }
    }

    private void goHome() {
        try {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.addCategory(Intent.CATEGORY_HOME);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            Log.i(TAG, "goHome: intent sent");
        } catch (Throwable t) {
            Log.e(TAG, "goHome failed", t);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        try {
            if (mTvInputManager != null) {
                mTvInputManager.unregisterCallback(mCallback);
            }
        } catch (Throwable ignored) {
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
