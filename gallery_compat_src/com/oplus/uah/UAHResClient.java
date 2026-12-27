package com.oplus.uah;

import com.oplus.uah.info.UAHEventRequest;

/**
 * AOSP no-op compat implementation of com.oplus.uah.UAHResClient for OppoGallery2.
 * The stock doodle/markup engine calls this ColorOS framework API to request
 * stylus latency-reduction resources; AOSP has no such service.
 */
public class UAHResClient {
    private static final UAHResClient INSTANCE = new UAHResClient();

    private UAHResClient() {
    }

    public static UAHResClient get(Class<?> clazz) {
        return INSTANCE;
    }

    public int acquireEvent(UAHEventRequest request) {
        return -1;
    }

    public void release(int handle) {
    }
}
