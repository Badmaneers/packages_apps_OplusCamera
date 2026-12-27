package com.oplus.wrapper.os;

import java.lang.reflect.Method;

/**
 * AOSP-backed implementation of com.oplus.wrapper.os.SystemProperties for OppoGallery2.
 * ColorOS ships a thin wrapper around android.os.SystemProperties; forward the calls
 * via reflection so the stock gallery smali keeps working on AOSP.
 */
public class SystemProperties {
    private static Object invoke(String method, Object[] args, Class<?>[] types) {
        try {
            Class<?> c = Class.forName("android.os.SystemProperties");
            Method m = c.getMethod(method, types);
            return m.invoke(null, args);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static String get(String key) {
        Object value = invoke("get", new Object[]{key}, new Class<?>[]{String.class});
        String result = value instanceof String ? (String) value : "";
        return result.isEmpty() ? fallbackFor(key) : result;
    }

    public static String get(String key, String def) {
        Object value = invoke("get", new Object[]{key, def},
                new Class<?>[]{String.class, String.class});
        String result = value instanceof String ? (String) value : def;
        return result == null || result.isEmpty() ? fallbackFor(key) : result;
    }

    /**
     * ColorOS exposes its ROM version through ro.build.version.oplusrom/opporom.
     * AOSP-based ROMs leave both unset, which breaks services that require a
     * non-empty oplusOSVersion header (e.g. AI Unit model downloads).
     */
    private static String fallbackFor(String key) {
        if ("ro.build.version.oplusrom".equals(key) || "ro.build.version.opporom".equals(key)) {
            String release = android.os.Build.VERSION.RELEASE;
            if (release != null && !release.isEmpty()) {
                return release;
            }
            String display = android.os.Build.DISPLAY;
            if (display != null && !display.isEmpty()) {
                return display;
            }
            return "ColorOS";
        }
        return "";
    }

    public static boolean getBoolean(String key, boolean def) {
        Object value = invoke("getBoolean", new Object[]{key, def},
                new Class<?>[]{String.class, boolean.class});
        return value instanceof Boolean ? (Boolean) value : def;
    }

    public static int getInt(String key, int def) {
        Object value = invoke("getInt", new Object[]{key, def},
                new Class<?>[]{String.class, int.class});
        return value instanceof Integer ? (Integer) value : def;
    }

    public static long getLong(String key, long def) {
        Object value = invoke("getLong", new Object[]{key, def},
                new Class<?>[]{String.class, long.class});
        return value instanceof Long ? (Long) value : def;
    }
}
