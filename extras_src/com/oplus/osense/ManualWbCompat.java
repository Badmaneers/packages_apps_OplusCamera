package com.oplus.osense;

import android.hardware.camera2.params.RggbChannelVector;

/**
 * Standard Camera2 manual white balance helper.
 * Converts Kelvin CCT (2000K-8000K) to monotonic RGGB channel gains so
 * continuous WB slider drags update every frame via COLOR_CORRECTION_GAINS.
 */
public final class ManualWbCompat {
    private ManualWbCompat() {}

    public static RggbChannelVector kelvinToGains(int kelvin) {
        float k = Math.max(2000, Math.min(8000, kelvin));
        // Normalized around 5000K daylight:
        //   2000K -> cool/blue (lower R, higher B)
        //   5000K -> neutral   (R=1.70, G=1.00, B=1.60)
        //   8000K -> warm/amber (higher R, lower B)
        float t = (k - 5000.0f) / 3000.0f; // -1.0 .. +1.0
        float rGain;
        float bGain;
        if (t < 0.0f) {
            rGain = 1.70f + (t * 0.65f);   // 1.05 .. 1.70
            bGain = 1.60f - (t * 1.10f);   // 2.70 .. 1.60
        } else {
            rGain = 1.70f + (t * 1.05f);   // 1.70 .. 2.75
            bGain = 1.60f - (t * 0.55f);   // 1.60 .. 1.05
        }
        return new RggbChannelVector(rGain, 1.0f, 1.0f, bGain);
    }
}
