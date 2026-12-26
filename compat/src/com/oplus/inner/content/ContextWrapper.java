package com.oplus.inner.content;

import android.content.Context;
import android.view.Display;

public class ContextWrapper {
    public static Display getDisplay(Context context) {
        return context != null ? context.getDisplay() : null;
    }
}
