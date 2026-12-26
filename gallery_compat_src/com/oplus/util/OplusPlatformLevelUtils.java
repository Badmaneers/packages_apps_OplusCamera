package com.oplus.util;

import android.app.ActivityManager;
import android.content.Context;

/**
 * AOSP-backed implementation of com.oplus.util.OplusPlatformLevelUtils for OppoGallery2.
 * Computes the device tier (1 = low, 2 = middle, 3 = high) from real RAM and CPU cores.
 */
public class OplusPlatformLevelUtils {
    private static volatile OplusPlatformLevelUtils sInstance;
    private final int mLevel;

    private OplusPlatformLevelUtils(Context context) {
        mLevel = computeLevel(context);
    }

    public static OplusPlatformLevelUtils getInstance(Context context) {
        if (sInstance == null) {
            synchronized (OplusPlatformLevelUtils.class) {
                if (sInstance == null) {
                    sInstance = new OplusPlatformLevelUtils(context);
                }
            }
        }
        return sInstance;
    }

    private static int computeLevel(Context context) {
        long totalRamBytes = 0L;
        if (context != null) {
            try {
                ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
                if (am != null) {
                    ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                    am.getMemoryInfo(mi);
                    totalRamBytes = mi.totalMem;
                }
            } catch (Throwable ignored) {}
        }
        int cores = Runtime.getRuntime().availableProcessors();
        long gb = totalRamBytes / (1024L * 1024L * 1024L);
        if (gb >= 7 && cores >= 8) {
            return 3; // high
        }
        if (gb >= 4 && cores >= 6) {
            return 2; // middle
        }
        return 1; // low
    }

    public int getPlatformLevel(int type) {
        return mLevel;
    }

    public int getPlatformAnimationLevel() {
        return mLevel;
    }

    public int getPlatformGaussianLevel() {
        return mLevel;
    }
}
