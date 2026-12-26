package com.oplus.osense;

import android.app.Activity;
import android.app.WallpaperManager;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;

/**
 * Fixes PictureEditorDM.a() "Set as wallpaper" when WallpaperManager.getCropAndSetWallpaperIntent()
 * rejects the URI MIME type (e.g. RAW/DNG or non-standard MediaStore URI).
 */
public final class WallpaperCompat {
    private static final String TAG = "WallpaperCompat";

    private WallpaperCompat() {}

    public static void setWallpaper(Activity activity, Uri uri) {
        if (activity == null || uri == null) {
            return;
        }
        try {
            WallpaperManager wm = WallpaperManager.getInstance(activity);
            if (wm != null) {
                Intent intent = wm.getCropAndSetWallpaperIntent(uri);
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                intent.putExtra("from", activity.getPackageName());
                activity.startActivity(intent);
                return;
            }
        } catch (Throwable t) {
            Log.w(TAG, "getCropAndSetWallpaperIntent failed, using fallback: " + t);
        }
        try {
            Intent intent = new Intent("android.service.wallpaper.CROP_AND_SET_WALLPAPER");
            intent.setDataAndType(uri, "image/*");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.putExtra("mimeType", "image/*");
            activity.startActivity(intent);
            return;
        } catch (Throwable t) {
            Log.w(TAG, "CROP_AND_SET_WALLPAPER fallback failed: " + t);
        }
        try {
            Intent intent = new Intent(Intent.ACTION_ATTACH_DATA);
            intent.setDataAndType(uri, "image/*");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.putExtra("mimeType", "image/*");
            activity.startActivity(Intent.createChooser(intent, "Set as"));
        } catch (Throwable t) {
            Log.e(TAG, "ACTION_ATTACH_DATA fallback failed: " + t);
        }
    }
}
