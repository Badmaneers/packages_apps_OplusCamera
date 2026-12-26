package com.oplus.osense;

import android.os.Bundle;
import com.oplus.osense.info.OsenseSaRequest;

public class OsenseResClientCompat {
    private static final OsenseResClientCompat sInstance = new OsenseResClientCompat();

    public static OsenseResClientCompat get(Class<?> clazz) {
        return sInstance;
    }

    public long osenseSetSceneAction(OsenseSaRequest req) {
        return 0L;
    }

    public void osenseClrSceneAction(long handle) {
    }

    public void requestSysResource(int type, Bundle data) {
    }

    public void releaseSysResource(int type) {
    }

    public void reportKeyThread(String scene, int pid, int tid, Bundle data) {
    }

    public void removeKeyThread(int pid, Bundle data) {
    }
}
