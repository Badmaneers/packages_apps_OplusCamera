package com.oplus.os;

import android.content.Context;
import android.os.VibrationEffect;
import android.os.Vibrator;
import java.lang.reflect.Method;

/**
 * AOSP-backed implementation of com.oplus.os.LinearmotorVibrator using standard Android Vibrator.
 */
public class LinearmotorVibrator {
    private Vibrator mVibrator;

    public LinearmotorVibrator() {
        mVibrator = findSystemVibrator();
    }

    public LinearmotorVibrator(Context context) {
        if (context != null) {
            mVibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        }
        if (mVibrator == null) {
            mVibrator = findSystemVibrator();
        }
    }

    public void vibrate(WaveformEffect effect) {
        if (effect == null) {
            return;
        }
        if (mVibrator == null) {
            mVibrator = findSystemVibrator();
        }
        if (mVibrator == null || !mVibrator.hasVibrator()) {
            return;
        }
        try {
            int durationMs = Math.max(8, Math.min(35, 10 + (effect.getEffectType() % 4) * 5));
            int amp = effect.getEffectStrength();
            if (amp <= 0 || amp > 255) {
                amp = VibrationEffect.DEFAULT_AMPLITUDE;
            }
            mVibrator.vibrate(VibrationEffect.createOneShot(durationMs, amp));
        } catch (Throwable ignored) {}
    }

    public void cancelVibrate(WaveformEffect effect) {
        if (mVibrator != null) {
            try {
                mVibrator.cancel();
            } catch (Throwable ignored) {}
        }
    }

    private static Vibrator findSystemVibrator() {
        try {
            Class<?> at = Class.forName("android.app.ActivityThread");
            Method currentApp = at.getMethod("currentApplication");
            Context app = (Context) currentApp.invoke(null);
            if (app != null) {
                return (Vibrator) app.getSystemService(Context.VIBRATOR_SERVICE);
            }
        } catch (Throwable ignored) {}
        return null;
    }
}
