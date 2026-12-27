package com.oplus.osense;

import android.content.ContentValues;
import android.content.Context;
import android.os.Environment;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

/**
 * Replaces OplusCamera's dependency on the Oplus customized DownloadProvider.
 *
 * AOSP's DownloadProvider rejects the vendor-only columns (uuid, md5, extra,
 * priority, ...) used by Lf4/c, and never notifies the Oplus observer URIs.
 * Download sticker packages directly and feed the resulting state into the
 * existing u2.b callback so install/UI handling stays unchanged.
 */
public final class StickerDownloadCompat {
    private static final String TAG = "StickerDownloadCompat";
    private static final int STATUS_RUNNING = 2;
    private static final int STATUS_SUCCESSFUL = 8;
    private static final int STATUS_FAILED = 16;

    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(4, new ThreadFactory() {
        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "OplusStickerDownload");
            t.setDaemon(true);
            return t;
        }
    });

    private StickerDownloadCompat() {}

    public static int start(Context context, Object item, int downloadType, boolean allowMobileNetwork) {
        if (context == null || item == null) {
            return -1;
        }
        try {
            String url = (String) call(item, "getFileDownloadUrl");
            if (url == null || url.isEmpty()) {
                return -1;
            }
            String stickerUuid = (String) call(item, "getStickerUUID");
            if (stickerUuid == null || stickerUuid.isEmpty()) {
                return -1;
            }
            String stickerName = (String) call(item, "getStickerName");
            String expectedMd5 = (String) call(item, "getFileMd5");

            Context appContext = context.getApplicationContext();
            if (appContext == null) {
                appContext = context;
            }

            File extFiles = appContext.getExternalFilesDir(null);
            if (extFiles == null) {
                extFiles = new File(Environment.getExternalStorageDirectory(),
                        "Android/data/" + appContext.getPackageName() + "/files");
            }
            File dir = new File(new File(new File(extFiles, "OplusOS"), "Sticker"), "download");
            if (!dir.exists() && !dir.mkdirs()) {
                Log.w(TAG, "mkdirs failed: " + dir);
            }
            final File target = new File(dir, stickerUuid);
            if (downloadType == 1 && target.exists() && !target.delete()) {
                Log.w(TAG, "delete existing file failed: " + target);
                return -2;
            }

            final String downloadUuid = java.util.UUID.randomUUID().toString();
            if (!updateDownloadUuid(appContext, stickerUuid, downloadUuid)) {
                Log.w(TAG, "update download_uuid failed for " + stickerUuid);
                return -3;
            }
            call(item, "setDownloadUid", new Class<?>[]{String.class}, downloadUuid);
            call(item, "setStickerNew", new Class<?>[]{boolean.class}, false);

            Log.i(TAG, "start download " + stickerName + " (" + stickerUuid + ") -> " + target);
            dispatch(appContext, downloadUuid, STATUS_RUNNING, null);

            final Context ctx = appContext;
            final String finalUrl = url;
            final String finalMd5 = expectedMd5;
            EXECUTOR.execute(new Runnable() {
                @Override
                public void run() {
                    File temp = new File(target.getParentFile(),
                            target.getName() + ".part." + System.nanoTime());
                    boolean ok = false;
                    try {
                        download(finalUrl, temp, finalMd5);
                        if (target.exists() && !target.delete()) {
                            throw new java.io.IOException("cannot replace " + target);
                        }
                        if (!temp.renameTo(target)) {
                            throw new java.io.IOException("rename failed: " + temp + " -> " + target);
                        }
                        ok = true;
                    } catch (Throwable t) {
                        Log.w(TAG, "download failed: " + finalUrl + " e=" + t);
                    } finally {
                        if (!ok && temp.exists()) {
                            temp.delete();
                        }
                    }
                    if (ok) {
                        Log.i(TAG, "download complete: " + target);
                        dispatch(ctx, downloadUuid, STATUS_SUCCESSFUL, target.getAbsolutePath());
                    } else {
                        dispatch(ctx, downloadUuid, STATUS_FAILED, null);
                    }
                }
            });
            return 0;
        } catch (Throwable t) {
            Log.w(TAG, "start failed: " + t);
            return -1;
        }
    }

    public static void restart(Context context, Object item, boolean allowMobileNetwork) {
        if (context == null || item == null) {
            return;
        }
        int result = start(context, item, 1, allowMobileNetwork);
        if (result != 0) {
            Log.w(TAG, "restart failed, result=" + result);
        }
    }

    private static Object call(Object target, String name, Class<?>[] types, Object... args)
            throws Exception {
        Method m = target.getClass().getMethod(name, types);
        return m.invoke(target, args);
    }

    private static Object call(Object target, String name) throws Exception {
        return call(target, name, new Class<?>[0]);
    }

    private static boolean updateDownloadUuid(Context context, String stickerUuid, String downloadUuid) {
        ContentValues values = new ContentValues();
        values.put("download_uuid", downloadUuid);
        values.put("is_new", Boolean.FALSE);
        try {
            Class<?> helper = Class.forName("s3.b");
            Method update = helper.getMethod("z0", Context.class, String.class, ContentValues.class);
            Object result = update.invoke(null, context, stickerUuid, values);
            int count = result instanceof Integer ? (Integer) result : 0;
            if (count != 1) {
                // Fall back to the provider URI directly if the helper rejected the row.
                int direct = context.getContentResolver().update(
                        android.net.Uri.parse("content://com.oplus.camera.sticker.db.provider/sticker_item"),
                        values, "uuid = ?", new String[]{stickerUuid});
                Log.w(TAG, "updateDownloadUuid helper=" + count + " direct=" + direct);
                return direct > 0;
            }
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "updateDownloadUuid failed: " + t);
            return false;
        }
    }

    private static void dispatch(Context context, String downloadUuid, int status, String fileName) {
        try {
            Class<?> u2aCls = Class.forName("u2.a");
            Object singleton = u2aCls.getMethod("a").invoke(null);
            Field callbackField = u2aCls.getField("a");
            Object callback = callbackField.get(singleton);
            if (callback == null) {
                Class<?> u2bCls = Class.forName("u2.b");
                callback = u2bCls.getConstructor(Context.class).newInstance(context);
                callbackField.set(singleton, callback);
            }
            Class<?> infoCls = Class.forName("com.android.providers.downloads.DownloadInfoData");
            Object info = infoCls.getConstructor().newInstance();
            setField(infoCls, info, "mUuid", downloadUuid);
            setField(infoCls, info, "mStatus", Integer.valueOf(status));
            if (fileName != null) {
                setField(infoCls, info, "mFileName", fileName);
            }
            Method onState = callback.getClass().getMethod("c", infoCls, boolean.class);
            onState.invoke(callback, info, Boolean.FALSE);
        } catch (Throwable t) {
            Log.w(TAG, "dispatch failed, uuid=" + downloadUuid + " status=" + status + " e=" + t);
        }
    }

    private static void setField(Class<?> cls, Object obj, String name, Object value) throws Exception {
        Field f = cls.getField(name);
        f.set(obj, value);
    }

    private static void download(String urlString, File out, String expectedMd5) throws Exception {
        URL current = new URL(urlString);
        HttpURLConnection conn = null;
        for (int redirect = 0; redirect < 6; redirect++) {
            conn = (HttpURLConnection) current.openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(30000);
            conn.setReadTimeout(60000);
            conn.setRequestProperty("User-Agent", "OplusCamera/3.400.11");
            conn.setRequestProperty("Accept-Encoding", "identity");
            int code = conn.getResponseCode();
            if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                String location = conn.getHeaderField("Location");
                conn.disconnect();
                if (location == null || location.isEmpty()) {
                    throw new java.io.IOException("redirect without location, code=" + code);
                }
                current = new URL(current, location);
                continue;
            }
            if (code != 200) {
                throw new java.io.IOException("HTTP " + code + " for " + current);
            }
            break;
        }
        if (conn == null) {
            throw new java.io.IOException("no connection");
        }
        long expectedLength = conn.getContentLengthLong();
        MessageDigest digest = MessageDigest.getInstance("MD5");
        long total = 0;
        InputStream in = null;
        FileOutputStream fos = null;
        try {
            in = conn.getInputStream();
            fos = new FileOutputStream(out);
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) != -1) {
                fos.write(buf, 0, n);
                digest.update(buf, 0, n);
                total += n;
            }
            fos.getFD().sync();
        } finally {
            try {
                if (fos != null) fos.close();
            } catch (Throwable ignored) {}
            try {
                if (in != null) in.close();
            } catch (Throwable ignored) {}
            conn.disconnect();
        }
        if (expectedLength > 0 && total != expectedLength) {
            throw new java.io.IOException("size mismatch: got " + total + " expected " + expectedLength);
        }
        if (expectedMd5 != null && !expectedMd5.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            byte[] d = digest.digest();
            for (byte b : d) {
                sb.append(Character.forDigit((b >>> 4) & 0xf, 16));
                sb.append(Character.forDigit(b & 0xf, 16));
            }
            String actual = sb.toString();
            if (!actual.equalsIgnoreCase(expectedMd5)) {
                throw new java.io.IOException("md5 mismatch: got " + actual + " expected " + expectedMd5);
            }
        }
    }
}
