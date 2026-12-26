package com.oplus.app;

import android.util.SparseArray;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/**
 * AOSP-backed model for com.oplus.app.OplusAppSwitchConfig.
 */
public class OplusAppSwitchConfig {
    public static final int TYPE_ACTIVITY = 1;
    public static final int TYPE_PACKAGE = 2;

    private final SparseArray<HashSet<String>> mConfigs = new SparseArray<>();

    public OplusAppSwitchConfig() {}

    public void addAppConfig(int type, List<String> list) {
        if (list == null) {
            return;
        }
        HashSet<String> set = mConfigs.get(type);
        if (set == null) {
            set = new HashSet<>();
            mConfigs.put(type, set);
        }
        set.addAll(list);
    }

    public void removeAppConfig(int type) {
        mConfigs.remove(type);
    }

    public List<String> getConfigs(int type) {
        HashSet<String> set = mConfigs.get(type);
        return set != null ? new ArrayList<>(set) : new ArrayList<>();
    }
}
