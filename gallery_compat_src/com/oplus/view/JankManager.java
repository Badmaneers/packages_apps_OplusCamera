package com.oplus.view;

import android.content.Context;
import android.os.Trace;

public class JankManager {
    private static final JankManager INSTANCE = new JankManager();

    public static JankManager getInstance() {
        return INSTANCE;
    }

    public void gfxSceneBegin(Context context, int scene, String tag, long timeout) {
        if (tag != null) {
            Trace.beginSection(tag);
        }
    }

    public void gfxSceneEnd(Context context, int scene) {
        Trace.endSection();
    }
}
