package com.oplus.osense;

import android.content.ContentResolver;
import android.provider.Settings;

public class SettingsCompat {
    public static boolean putInt(ContentResolver cr, String name, int value) {
        try {
            return Settings.System.putInt(cr, name, value);
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean putString(ContentResolver cr, String name, String value) {
        try {
            return Settings.System.putString(cr, name, value);
        } catch (Throwable t) {
            return false;
        }
    }
}
