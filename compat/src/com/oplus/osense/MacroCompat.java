package com.oplus.osense;

import android.content.Context;
import android.hardware.camera2.CameraManager;

/**
 * Checks whether the device exposes the rear macro camera (ID "3").
 */
public final class MacroCompat {
    private static Boolean sHasMacro;

    private MacroCompat() {}

    public static boolean hasMacroCamera(Context ctx) {
        if (sHasMacro != null) {
            return sHasMacro;
        }
        try {
            if (ctx != null) {
                CameraManager cm = (CameraManager) ctx.getSystemService(Context.CAMERA_SERVICE);
                if (cm != null) {
                    for (String id : cm.getCameraIdList()) {
                        if ("3".equals(id)) {
                            sHasMacro = Boolean.TRUE;
                            return true;
                        }
                    }
                    sHasMacro = Boolean.FALSE;
                    return false;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }
}
