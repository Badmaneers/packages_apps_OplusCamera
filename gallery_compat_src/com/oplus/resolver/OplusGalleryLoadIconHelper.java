package com.oplus.resolver;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import com.oplus.widget.OplusItem;

/**
 * Compatibility implementation of OplusGalleryLoadIconHelper backed by PackageManager.
 */
public class OplusGalleryLoadIconHelper {
    private static OplusGalleryLoadIconHelper sInstance;
    private final Context mContext;

    private OplusGalleryLoadIconHelper(Context context) {
        mContext = context.getApplicationContext();
    }

    public static synchronized OplusGalleryLoadIconHelper getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new OplusGalleryLoadIconHelper(context);
        }
        return sInstance;
    }

    public OplusItem getOplusItem(Intent intent, ResolveInfo info, PackageManager pm) {
        PackageManager pkgMgr = pm != null ? pm : mContext.getPackageManager();
        if (info == null || pkgMgr == null) {
            return null;
        }
        CharSequence labelCs = info.loadLabel(pkgMgr);
        String label = labelCs != null ? labelCs.toString() : "";
        Drawable icon = info.loadIcon(pkgMgr);
        OplusItem item = new OplusItem();
        item.setLabel(label);
        item.setText(label);
        item.setIcon(icon);
        return item;
    }
}
