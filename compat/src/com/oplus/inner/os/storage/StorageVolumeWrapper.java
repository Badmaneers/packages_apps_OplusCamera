package com.oplus.inner.os.storage;

import android.os.storage.StorageVolume;

public class StorageVolumeWrapper {
    public static int getFatVolumeId(StorageVolume volume) {
        return -1;
    }

    public static int getReadOnlyType(StorageVolume volume) {
        return 0;
    }
}
