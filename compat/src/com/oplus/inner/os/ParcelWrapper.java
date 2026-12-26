package com.oplus.inner.os;

import android.os.Parcel;
import android.util.ArraySet;
import java.lang.reflect.Method;

public class ParcelWrapper {
    @SuppressWarnings("unchecked")
    public static ArraySet<Object> readArraySet(Parcel parcel, ClassLoader loader) {
        try {
            Method m = Parcel.class.getMethod("readArraySet", ClassLoader.class);
            return (ArraySet<Object>) m.invoke(parcel, loader);
        } catch (Throwable t) {
            return new ArraySet<>();
        }
    }

    public static String[] readStringArray(Parcel parcel) {
        return parcel != null ? parcel.createStringArray() : null;
    }

    public static void writeArraySet(Parcel parcel, ArraySet<?> val) {
        try {
            Method m = Parcel.class.getMethod("writeArraySet", ArraySet.class);
            m.invoke(parcel, val);
        } catch (Throwable t) {
            // ignored
        }
    }
}
