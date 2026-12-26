package com.oplus.util;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;

public class OplusNetworkUtil {
    public static boolean isMobileDataConnected(Context context) {
        return hasTransport(context, NetworkCapabilities.TRANSPORT_CELLULAR);
    }

    public static boolean isWifiConnected(Context context) {
        return hasTransport(context, NetworkCapabilities.TRANSPORT_WIFI);
    }

    private static boolean hasTransport(Context context, int transport) {
        if (context == null) return false;
        ConnectivityManager cm = context.getSystemService(ConnectivityManager.class);
        if (cm == null) return false;
        NetworkCapabilities caps = cm.getNetworkCapabilities(cm.getActiveNetwork());
        return caps != null && caps.hasTransport(transport);
    }
}
