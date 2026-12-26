package com.oplus.osense;

import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.os.Handler;
import android.os.Looper;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Fixes MT6769 HAL RAW16 DNG output where the P1 ISP writes a linear 2040x1536
 * Bayer frame into an 8160x6144 buffer (leaving 15/16 zero-filled).
 * Rewrites the TIFF/DNG dimensions, strip tags, DefaultCrop, ActiveArea, and
 * OpcodeList2 GainMap rects to 2040x1536 while preserving all calibration tags.
 * Also skips saving the broken paired null.jpg, spins the shutter ring during
 * RAW capture, and updates the circular preview thumbnail from the clean DNG.
 */
public final class DngWriterCompat {
    private static final int FULL_W = 8160;
    private static final int FULL_H = 6144;
    private static final int REAL_W = 2040;
    private static final int REAL_H = 1536;
    private static final int REAL_BYTES = REAL_W * REAL_H * 2; // 6,266,880
    private static final int FULL_BYTES = FULL_W * FULL_H * 2; // 100,270,080

    private static final int[] GAMMA_LUT = new int[1024];
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static volatile long lastFixedDngMs = 0L;
    private static volatile int spinnerSeq = 0;

    static {
        for (int i = 0; i < 1024; i++) {
            double v = i / 1023.0;
            int g = (int) Math.round(Math.pow(v, 1.0 / 2.2) * 255.0);
            GAMMA_LUT[i] = g < 0 ? 0 : (g > 255 ? 255 : g);
        }
    }

    private DngWriterCompat() {}

    /**
     * Returns true for the broken paired JPEG emitted by the MT6769 HAL right
     * after a PRO RAW/DNG capture so we skip writing null.jpg and keep only the DNG.
     */
    public static boolean shouldSkipBrokenRawJpeg(Object mode, String format) {
        if (mode == null || format == null) {
            return false;
        }
        if (!"jpeg".equalsIgnoreCase(format) && !"jpg".equalsIgnoreCase(format)) {
            return false;
        }
        if (!"j2.v".equals(mode.getClass().getName())) {
            return false;
        }
        long ts = lastFixedDngMs;
        if (ts > 0L && (System.currentTimeMillis() - ts) < 5000L) {
            lastFixedDngMs = 0L;
            return true;
        }
        return false;
    }

    /**
     * Starts the spinning shutter ring when PRO RAW capture begins.
     */
    public static void onProShutterStart(final Object mode) {
        if (mode == null) {
            return;
        }
        try {
            Method w2 = mode.getClass().getMethod("w2");
            Object isRaw = w2.invoke(mode);
            if (!(isRaw instanceof Boolean) || !((Boolean) isRaw).booleanValue()) {
                return;
            }
            final int mySeq = ++spinnerSeq;
            MAIN_HANDLER.post(new Runnable() {
                @Override
                public void run() {
                    setShutterButtonState(mode, 4, "button_color_inside_none");
                }
            });
            // Safety fallback: stop spinner after 10s if capture is aborted
            MAIN_HANDLER.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (spinnerSeq == mySeq) {
                        setShutterButtonState(mode, 1, "button_color_inside_none");
                    }
                }
            }, 10000L);
        } catch (Throwable ignored) {}
    }

    /**
     * Stops the spinning shutter ring and updates the circular preview thumbnail
     * directly from the fixed 2040x1536 DNG without saving null.jpg.
     */
    public static void onRawDngReady(final Object mode, final byte[] fixedDng) {
        if (mode == null || fixedDng == null) {
            return;
        }
        try {
            spinnerSeq++;
            final Bitmap thumb = renderDngThumbnail(fixedDng);
            MAIN_HANDLER.post(new Runnable() {
                @Override
                public void run() {
                    setShutterButtonState(mode, 1, "button_color_inside_none");
                    if (thumb != null) {
                        updateThumbnailView(mode, thumb);
                    }
                }
            });
        } catch (Throwable ignored) {}
    }

    private static void setShutterButtonState(Object mode, int state, String insideColor) {
        try {
            Object ui = getFieldValue(mode, "t1.i", "L");
            if (ui == null) {
                return;
            }
            Class<?> shutterParamCls = Class.forName("e3.j", false, mode.getClass().getClassLoader());
            Object param = shutterParamCls.getDeclaredConstructor().newInstance();
            Field aField = shutterParamCls.getDeclaredField("a");
            aField.setAccessible(true);
            aField.setInt(param, state);
            Field bField = shutterParamCls.getDeclaredField("b");
            bField.setAccessible(true);
            bField.set(param, insideColor);

            Method a1 = ui.getClass().getMethod("a1", shutterParamCls);
            a1.invoke(ui, param);
        } catch (Throwable ignored) {}
    }

    private static void updateThumbnailView(Object mode, Bitmap thumb) {
        try {
            Object ui = getFieldValue(mode, "t1.i", "L");
            if (ui == null) {
                return;
            }
            Object control = getFieldValue(ui, "c3.v", "j");
            if (control == null) {
                return;
            }
            Object thumbView = getFieldValue(control, "com.oplus.camera.ui.control.d", "O");
            if (thumbView == null) {
                return;
            }
            Method setThumb = thumbView.getClass().getMethod("c", Bitmap.class, int.class);
            setThumb.invoke(thumbView, thumb, 2);
        } catch (Throwable ignored) {}
    }

    private static Object getFieldValue(Object obj, String className, String fieldName) {
        try {
            Class<?> cls = obj.getClass();
            while (cls != null) {
                if (cls.getName().equals(className)) {
                    Field f = cls.getDeclaredField(fieldName);
                    f.setAccessible(true);
                    return f.get(obj);
                }
                cls = cls.getSuperclass();
            }
        } catch (Throwable ignored) {}
        return null;
    }

    public static byte[] fixDng(byte[] dng) {
        if (dng == null || dng.length < FULL_BYTES) {
            return dng;
        }
        try {
            boolean littleEndian = (dng[0] == 'I' && dng[1] == 'I');
            boolean bigEndian = (dng[0] == 'M' && dng[1] == 'M');
            if (!littleEndian && !bigEndian) {
                return dng;
            }
            ByteOrder order = littleEndian ? ByteOrder.LITTLE_ENDIAN : ByteOrder.BIG_ENDIAN;
            ByteBuffer bb = ByteBuffer.wrap(dng).order(order);

            int ifdOff = bb.getInt(4);
            if (ifdOff <= 0 || ifdOff + 2 >= dng.length) {
                return dng;
            }
            int entryCount = bb.getShort(ifdOff) & 0xFFFF;

            int imgW = -1, imgH = -1;
            int stripOffsetsEntryOff = -1, stripCountsEntryOff = -1;
            int imgWEntryOff = -1, imgHEntryOff = -1, rowsPerStripEntryOff = -1;
            int defaultCropOriginOff = -1, defaultCropSizeOff = -1, activeAreaOff = -1;
            int opcodeList2Off = -1, opcodeList2Len = 0;
            int strip0Off = -1;

            for (int i = 0; i < entryCount; i++) {
                int off = ifdOff + 2 + i * 12;
                if (off + 12 > dng.length) {
                    return dng;
                }
                int tag = bb.getShort(off) & 0xFFFF;
                int type = bb.getShort(off + 2) & 0xFFFF;
                int count = bb.getInt(off + 4);
                int val = bb.getInt(off + 8);

                if (tag == 256) { // ImageWidth
                    imgW = val;
                    imgWEntryOff = off;
                } else if (tag == 257) { // ImageLength
                    imgH = val;
                    imgHEntryOff = off;
                } else if (tag == 273) { // StripOffsets
                    stripOffsetsEntryOff = off;
                    strip0Off = (count == 1) ? val : ((val >= 0 && val + 4 <= dng.length) ? bb.getInt(val) : -1);
                } else if (tag == 278) { // RowsPerStrip
                    rowsPerStripEntryOff = off;
                } else if (tag == 279) { // StripByteCounts
                    stripCountsEntryOff = off;
                } else if (tag == 50719 && count == 2) { // DefaultCropOrigin
                    defaultCropOriginOff = val;
                } else if (tag == 50720 && count == 2) { // DefaultCropSize
                    defaultCropSizeOff = val;
                } else if (tag == 50829 && count == 4) { // ActiveArea (top, left, bottom, right)
                    activeAreaOff = val;
                } else if (tag == 51009 && count > 4) { // OpcodeList2 (big-endian per DNG spec)
                    opcodeList2Off = val;
                    opcodeList2Len = count;
                }
                if (type == -1) {
                    return dng;
                }
            }

            if (imgW != FULL_W || imgH != FULL_H || strip0Off <= 0 || strip0Off + FULL_BYTES > dng.length) {
                return dng;
            }
            if (imgWEntryOff < 0 || imgHEntryOff < 0 || stripOffsetsEntryOff < 0
                    || stripCountsEntryOff < 0 || rowsPerStripEntryOff < 0) {
                return dng;
            }

            // Confirm the tail after 2040x1536 is actually zero-padded
            int tailStart = strip0Off + REAL_BYTES;
            int tailEnd = strip0Off + FULL_BYTES;
            int step = 4096;
            for (int p = tailStart; p < tailEnd; p += step) {
                if (dng[p] != 0) {
                    return dng;
                }
            }

            // Patch TIFF IFD in-place to 2040x1536 single-strip DNG
            bb.putInt(imgWEntryOff + 8, REAL_W);
            bb.putInt(imgHEntryOff + 8, REAL_H);
            bb.putInt(rowsPerStripEntryOff + 8, REAL_H);

            bb.putShort(stripOffsetsEntryOff + 2, (short) 4); // LONG
            bb.putInt(stripOffsetsEntryOff + 4, 1);
            bb.putInt(stripOffsetsEntryOff + 8, strip0Off);

            bb.putShort(stripCountsEntryOff + 2, (short) 4); // LONG
            bb.putInt(stripCountsEntryOff + 4, 1);
            bb.putInt(stripCountsEntryOff + 8, REAL_BYTES);

            // Patch DNG crop/active area tags that otherwise stay at 8160x6144
            if (defaultCropOriginOff > 0 && defaultCropOriginOff + 8 <= dng.length) {
                bb.putInt(defaultCropOriginOff, 0);
                bb.putInt(defaultCropOriginOff + 4, 0);
            }
            if (defaultCropSizeOff > 0 && defaultCropSizeOff + 8 <= dng.length) {
                bb.putInt(defaultCropSizeOff, REAL_W);
                bb.putInt(defaultCropSizeOff + 4, REAL_H);
            }
            if (activeAreaOff > 0 && activeAreaOff + 16 <= dng.length) {
                bb.putInt(activeAreaOff, 0);
                bb.putInt(activeAreaOff + 4, 0);
                bb.putInt(activeAreaOff + 8, REAL_H);
                bb.putInt(activeAreaOff + 12, REAL_W);
            }

            // Patch OpcodeList2 GainMap rects (always big-endian per DNG spec)
            if (opcodeList2Off > 0 && opcodeList2Off + opcodeList2Len <= dng.length) {
                ByteBuffer op = ByteBuffer.wrap(dng, opcodeList2Off, opcodeList2Len).slice().order(ByteOrder.BIG_ENDIAN);
                int opCount = op.getInt(0);
                int pos = 4;
                for (int i = 0; i < opCount && pos + 16 <= opcodeList2Len; i++) {
                    int opId = op.getInt(pos);
                    int opSize = op.getInt(pos + 12);
                    if (opId == 9 && opSize >= 16 && pos + 32 <= opcodeList2Len) {
                        int bottom = op.getInt(pos + 24);
                        int right = op.getInt(pos + 28);
                        if (bottom == FULL_H && right == FULL_W) {
                            op.putInt(pos + 24, REAL_H);
                            op.putInt(pos + 28, REAL_W);
                        }
                    }
                    pos += 16 + opSize;
                }
            }

            int newLen = strip0Off + REAL_BYTES;
            byte[] out = new byte[newLen];
            System.arraycopy(dng, 0, out, 0, newLen);
            lastFixedDngMs = System.currentTimeMillis();
            return out;
        } catch (Throwable t) {
            return dng;
        }
    }

    private static Bitmap renderDngThumbnail(byte[] dng) {
        try {
            if (dng.length < 16) return null;
            ByteOrder order = (dng[0] == 'I' && dng[1] == 'I') ? ByteOrder.LITTLE_ENDIAN : ByteOrder.BIG_ENDIAN;
            ByteBuffer bb = ByteBuffer.wrap(dng).order(order);
            int ifdOff = bb.getInt(4);
            int entryCount = bb.getShort(ifdOff) & 0xFFFF;
            int w = REAL_W, h = REAL_H, stripOff = -1, orient = 1;
            int black = 64, white = 1023, neutralOff = -1;
            for (int i = 0; i < entryCount; i++) {
                int off = ifdOff + 2 + i * 12;
                int tag = bb.getShort(off) & 0xFFFF;
                int type = bb.getShort(off + 2) & 0xFFFF;
                int count = bb.getInt(off + 4);
                int val = bb.getInt(off + 8);
                if (tag == 256) w = val;
                else if (tag == 257) h = val;
                else if (tag == 273) stripOff = val;
                else if (tag == 274) orient = (type == 3) ? (bb.getShort(off + 8) & 0xFFFF) : val;
                else if (tag == 50714 && type == 5 && val > 0 && val + 8 <= dng.length) {
                    int den = bb.getInt(val + 4);
                    if (den > 0) black = bb.getInt(val) / den;
                } else if (tag == 50717 && count == 1 && val > black) white = val;
                else if (tag == 50728 && type == 5 && count == 3) neutralOff = val;
            }
            if (stripOff <= 0 || w < 8 || h < 8 || stripOff + w * h * 2 > dng.length) {
                return null;
            }
            float rGain = 1.8f, bGain = 1.3f;
            if (neutralOff > 0 && neutralOff + 24 <= dng.length) {
                float rn = getRat(bb, neutralOff);
                float gn = getRat(bb, neutralOff + 8);
                float bn = getRat(bb, neutralOff + 16);
                if (rn > 0.05f && gn > 0.05f && bn > 0.05f) {
                    rGain = gn / rn;
                    bGain = gn / bn;
                }
            }
            // Fast 4x downsample (2x2 Bayer pairs skipped by 4) -> 255x192 thumbnail
            int step = 8;
            int tw = w / step;
            int th = h / step;
            int[] pixels = new int[tw * th];
            float invRange = 1023.0f / Math.max(1, white - black);
            float exposure = 1.8f;
            float rScale = invRange * rGain * exposure;
            float gScale = invRange * exposure;
            float bScale = invRange * bGain * exposure;
            int rowBytes = w * 2;
            for (int y = 0; y < th; y++) {
                int r0 = stripOff + (y * step) * rowBytes;
                int r1 = r0 + rowBytes;
                int dst = y * tw;
                for (int x = 0; x < tw; x++) {
                    int c = (x * step) * 2;
                    int g1 = ((dng[r0 + c] & 0xFF) | ((dng[r0 + c + 1] & 0xFF) << 8)) - black;
                    int b  = ((dng[r0 + c + 2] & 0xFF) | ((dng[r0 + c + 3] & 0xFF) << 8)) - black;
                    int r  = ((dng[r1 + c] & 0xFF) | ((dng[r1 + c + 1] & 0xFF) << 8)) - black;
                    int g2 = ((dng[r1 + c + 2] & 0xFF) | ((dng[r1 + c + 3] & 0xFF) << 8)) - black;
                    int ri = r <= 0 ? 0 : Math.min(1023, (int) (r * rScale));
                    int gi = (g1 + g2) <= 0 ? 0 : Math.min(1023, (int) (((g1 + g2) * 0.5f) * gScale));
                    int bi = b <= 0 ? 0 : Math.min(1023, (int) (b * bScale));
                    pixels[dst + x] = 0xFF000000 | (GAMMA_LUT[ri] << 16) | (GAMMA_LUT[gi] << 8) | GAMMA_LUT[bi];
                }
            }
            Bitmap bmp = Bitmap.createBitmap(pixels, tw, th, Bitmap.Config.ARGB_8888);
            int rot = 0;
            if (orient == 6) rot = 90;
            else if (orient == 3) rot = 180;
            else if (orient == 8) rot = 270;
            if (rot != 0) {
                Matrix m = new Matrix();
                m.postRotate(rot);
                Bitmap rotated = Bitmap.createBitmap(bmp, 0, 0, tw, th, m, false);
                bmp.recycle();
                return rotated;
            }
            return bmp;
        } catch (Throwable t) {
            return null;
        }
    }

    private static float getRat(ByteBuffer bb, int off) {
        int num = bb.getInt(off);
        int den = bb.getInt(off + 4);
        return den == 0 ? 0f : (num / (float) den);
    }
}
