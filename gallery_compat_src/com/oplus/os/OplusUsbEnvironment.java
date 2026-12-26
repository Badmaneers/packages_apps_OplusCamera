package com.oplus.os;

import android.content.Context;
import android.os.Environment;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * AOSP compat implementation of com.oplus.os.OplusUsbEnvironment for OppoGallery2.
 * Uses StorageManager.getStorageVolumes() so removable SD cards are detected and scanned.
 */
public final class OplusUsbEnvironment {
    public static final int NONE = -1;
    public static final int INTERNAL = 1;
    public static final int EXTERNAL = 2;
    public static final int OTG = 3;
    public static final String MEDIA_MOUNTED = Environment.MEDIA_MOUNTED;

    private OplusUsbEnvironment() {}

    public static File getExternalStorageDirectory() {
        return Environment.getExternalStorageDirectory();
    }

    public static String getInternalPath(Context context) {
        return Environment.getExternalStorageDirectory().getAbsolutePath();
    }

    public static File getInternalSdDirectory(Context context) {
        return Environment.getExternalStorageDirectory();
    }

    public static String getInternalSdState(Context context) {
        return Environment.getExternalStorageState();
    }

    private static StorageVolume findExternalSdVolume(Context context) {
        if (context == null) {
            return null;
        }
        try {
            StorageManager sm = (StorageManager) context.getSystemService(Context.STORAGE_SERVICE);
            if (sm == null) {
                return null;
            }
            List<StorageVolume> volumes = sm.getStorageVolumes();
            if (volumes == null) {
                return null;
            }
            for (StorageVolume vol : volumes) {
                if (vol != null && !vol.isPrimary() && vol.isRemovable()) {
                    return vol;
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    public static String getExternalPath(Context context) {
        File dir = getExternalSdDirectory(context);
        return dir != null ? dir.getAbsolutePath() : null;
    }

    public static File getExternalSdDirectory(Context context) {
        StorageVolume vol = findExternalSdVolume(context);
        if (vol == null) {
            return null;
        }
        try {
            return vol.getDirectory();
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static String getExternalSdState(Context context) {
        StorageVolume vol = findExternalSdVolume(context);
        if (vol == null) {
            return Environment.MEDIA_REMOVED;
        }
        try {
            String state = vol.getState();
            return state != null ? state : Environment.MEDIA_UNKNOWN;
        } catch (Throwable ignored) {
            return Environment.MEDIA_UNKNOWN;
        }
    }

    public static String getMultiappSdDirectory() {
        return Environment.getExternalStorageDirectory().getAbsolutePath();
    }

    public static List<String> getOtgPath(Context context) {
        List<String> result = new ArrayList<>();
        if (context == null) {
            return result;
        }
        try {
            StorageManager sm = (StorageManager) context.getSystemService(Context.STORAGE_SERVICE);
            if (sm == null) {
                return result;
            }
            for (StorageVolume vol : sm.getStorageVolumes()) {
                if (vol != null && !vol.isPrimary() && vol.isRemovable()
                        && Environment.MEDIA_MOUNTED.equals(vol.getState())) {
                    File dir = vol.getDirectory();
                    if (dir != null) {
                        result.add(dir.getAbsolutePath());
                    }
                }
            }
        } catch (Throwable ignored) {}
        return result;
    }

    public static int getPathType(Context context, String path) {
        if (path == null) {
            return NONE;
        }
        String internal = getInternalPath(context);
        if (internal != null && path.startsWith(internal)) {
            return INTERNAL;
        }
        String external = getExternalPath(context);
        if (external != null && path.startsWith(external)) {
            return EXTERNAL;
        }
        return NONE;
    }

    public static boolean isExternalSDRemoved(Context context) {
        return !Environment.MEDIA_MOUNTED.equals(getExternalSdState(context));
    }

    public static boolean isNestMounted() {
        return false;
    }

    public static boolean isVolumeMounted(Context context, String path) {
        if (path == null) {
            return false;
        }
        String internal = getInternalPath(context);
        if (internal != null && path.startsWith(internal)) {
            return Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState());
        }
        String external = getExternalPath(context);
        if (external != null && path.startsWith(external)) {
            return Environment.MEDIA_MOUNTED.equals(getExternalSdState(context));
        }
        return false;
    }
}
