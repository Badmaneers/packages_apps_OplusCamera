package com.oplus.app;

import android.content.Context;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AOSP-backed observer registry for com.oplus.app.OplusAppSwitchManager.
 * Note: Cross-app switch IPC (IOplusAppSwitchObserver) is ColorOS-framework-only
 * and does not exist in AOSP ActivityTaskManager.
 */
public class OplusAppSwitchManager {
    private static final OplusAppSwitchManager INSTANCE = new OplusAppSwitchManager();
    private final Map<OnAppSwitchObserver, OplusAppSwitchConfig> mObservers = new ConcurrentHashMap<>();

    public interface OnAppSwitchObserver {
        void onAppEnter(OplusAppEnterInfo info);
        void onAppExit(OplusAppExitInfo info);
        void onActivityEnter(OplusAppEnterInfo info);
        void onActivityExit(OplusAppExitInfo info);
    }

    public static OplusAppSwitchManager getInstance() {
        return INSTANCE;
    }

    public boolean registerAppSwitchObserver(Context context, OnAppSwitchObserver observer, OplusAppSwitchConfig config) {
        if (observer == null) {
            return false;
        }
        mObservers.put(observer, config != null ? config : new OplusAppSwitchConfig());
        return true;
    }

    public boolean unregisterAppSwitchObserver(Context context, OnAppSwitchObserver observer) {
        if (observer == null) {
            return false;
        }
        return mObservers.remove(observer) != null;
    }
}
