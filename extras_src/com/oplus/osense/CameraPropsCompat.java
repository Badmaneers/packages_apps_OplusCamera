package com.oplus.osense;

import java.lang.reflect.Method;
import java.util.Locale;

/**
 * AOSP-backed SystemProperties lookup for OplusCamera.
 *
 * ColorOS leaves ro.build.version.oplusrom, ro.build.version.ota and
 * persist.sys.oplus.region unset on AOSP-based ROMs. The Oplus sticker server
 * rejects requests with empty version/region fields (resultCode 8001), so
 * provide non-empty fallbacks while preserving any real property values.
 */
public final class CameraPropsCompat {
    private CameraPropsCompat() {}

    public static String get(String key, String def) {
        String value = raw(key);
        if (value != null && !value.isEmpty()) {
            return value;
        }
        String fallback = fallbackFor(key);
        if (fallback != null && !fallback.isEmpty()) {
            return fallback;
        }
        return def;
    }

    private static String raw(String key) {
        try {
            Class<?> c = Class.forName("android.os.SystemProperties");
            Method m = c.getMethod("get", String.class, String.class);
            Object value = m.invoke(null, key, "");
            return value instanceof String ? (String) value : "";
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static String fallbackFor(String key) {
        if (key == null) {
            return null;
        }
        if ("ro.build.version.oplusrom".equals(key) || "ro.build.version.opporom".equals(key)) {
            return "V16.0.0";
        }
        if ("ro.build.version.ota".equals(key)) {
            return "V16.0.0";
        }
        if ("persist.sys.oplus.region".equals(key)) {
            String country = Locale.getDefault().getCountry();
            if (country != null && !country.isEmpty()) {
                return country;
            }
            return "IN";
        }
        return null;
    }
}
