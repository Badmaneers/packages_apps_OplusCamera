package com.oplus.inner.hardware.camera2.impl;

import android.hardware.camera2.CaptureResult;
import java.util.concurrent.ConcurrentHashMap;

public class CameraMetadataNativeWrapper {
    public static int copyBuf(Object metadata, long dstPtr) {
        return 0;
    }

    public static int getBufSize(Object metadata) {
        return 0;
    }

    public static long getMetadataPtr(Object metadata) {
        return 0L;
    }

    public static ConcurrentHashMap<String, Integer> getVendorTagId(CaptureResult result) {
        return new ConcurrentHashMap<>();
    }
}
