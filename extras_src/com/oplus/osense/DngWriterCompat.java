package com.oplus.osense;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Fixes MT6769 HAL RAW16 DNG output where the P1 ISP writes a linear 2040x1536
 * Bayer frame into an 8160x6144 buffer (leaving 15/16 zero-filled).
 * Rewrites the TIFF/DNG dimensions and strip tags to 2040x1536 while preserving
 * all calibration metadata (CFAPattern=GBRG, BlackLevel, WhiteLevel, ColorMatrix, etc.).
 * If the buffer is not zero-padded (e.g. true full-res RAW), passes through untouched.
 */
public final class DngWriterCompat {
    private static final int FULL_W = 8160;
    private static final int FULL_H = 6144;
    private static final int REAL_W = 2040;
    private static final int REAL_H = 1536;
    private static final int REAL_BYTES = REAL_W * REAL_H * 2; // 6,266,880
    private static final int FULL_BYTES = FULL_W * FULL_H * 2; // 100,270,080

    private static volatile long lastFixedDngMs = 0L;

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
                // Unused variable suppression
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
                // ActiveArea order: top, left, bottom, right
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
                        // GainMap: top, left, bottom, right at +16..+31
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
}
