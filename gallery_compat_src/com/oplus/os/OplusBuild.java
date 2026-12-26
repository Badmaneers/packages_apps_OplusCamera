package com.oplus.os;

import android.os.Build;
import java.lang.reflect.Method;

/**
 * AOSP-backed implementation of com.oplus.os.OplusBuild for OppoGallery2.
 * Reads real build properties when available and falls back to ColorOS 15 compat values.
 */
public class OplusBuild {
    public static class VERSION {
        public static final int SDK_VERSION = getIntProp("ro.build.version.oplus.api", 33);
        public static final int SDK_SUB_VERSION = getIntProp("ro.build.version.oplus.sub_api", 0);
        public static final String RELEASE = getStringProp("ro.build.version.oplusrom", Build.VERSION.RELEASE);
        public static final String MARKET = getStringProp("ro.build.version.oplusrom.display", Build.DISPLAY);
    }

    public static int getOplusOSVERSION() {
        return VERSION.SDK_VERSION;
    }

    public static int getOplusOSSubVERSION() {
        return VERSION.SDK_SUB_VERSION;
    }

    public static boolean setOplusOSVERSION(int version) {
        return false;
    }

    private static String getStringProp(String key, String fallback) {
        try {
            Class<?> sp = Class.forName("android.os.SystemProperties");
            Method get = sp.getMethod("get", String.class, String.class);
            String val = (String) get.invoke(null, key, fallback);
            return (val != null && !val.isEmpty()) ? val : fallback;
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    private static int getIntProp(String key, int fallback) {
        try {
            Class<?> sp = Class.forName("android.os.SystemProperties");
            Method getInt = sp.getMethod("getInt", String.class, int.class);
            return (Integer) getInt.invoke(null, key, fallback);
        } catch (Throwable ignored) {
            return fallback;
        }
    }
}
