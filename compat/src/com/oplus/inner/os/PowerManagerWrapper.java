package com.oplus.inner.os;

import android.os.PowerManager;
import java.lang.reflect.Method;

public class PowerManagerWrapper {
    private static final int WAKE_REASON_APPLICATION = 2;

    public static boolean getDisplayAodStatus(PowerManager pm) {
        return false;
    }

    public static void wakeUp(PowerManager pm, long time, String details) {
        if (pm == null) return;
        try {
            Method m = PowerManager.class.getMethod("wakeUp", long.class, int.class, String.class);
            m.invoke(pm, time, WAKE_REASON_APPLICATION, details);
        } catch (Throwable t) {
            // ignored
        }
    }
}
