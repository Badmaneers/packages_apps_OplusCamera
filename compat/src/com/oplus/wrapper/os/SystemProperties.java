package com.oplus.wrapper.os;

import java.lang.reflect.Method;

public class SystemProperties {
    public static boolean getBoolean(String key, boolean def) {
        try {
            Class<?> c = Class.forName("android.os.SystemProperties");
            Method m = c.getMethod("getBoolean", String.class, boolean.class);
            return (Boolean) m.invoke(null, key, def);
        } catch (Throwable t) {
            return def;
        }
    }
}
