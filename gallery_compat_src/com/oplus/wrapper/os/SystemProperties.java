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
        return value instanceof String ? (String) value : "";
    }

    public static String get(String key, String def) {
        Object value = invoke("get", new Object[]{key, def},
                new Class<?>[]{String.class, String.class});
        return value instanceof String ? (String) value : def;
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
