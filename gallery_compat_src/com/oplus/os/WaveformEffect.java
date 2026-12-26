package com.oplus.os;

/**
 * AOSP-backed model for com.oplus.os.WaveformEffect.
 */
public class WaveformEffect {
    private final int mEffectType;
    private final int mEffectStrength;
    private final boolean mEffectLoop;
    private final boolean mAsynchronous;

    WaveformEffect(Builder b) {
        mEffectType = b.mEffectType;
        mEffectStrength = b.mEffectStrength;
        mEffectLoop = b.mEffectLoop;
        mAsynchronous = b.mAsynchronous;
    }

    public int getEffectType() {
        return mEffectType;
    }

    public int getEffectStrength() {
        return mEffectStrength;
    }

    public boolean getEffectLoop() {
        return mEffectLoop;
    }

    public boolean getAsynchronous() {
        return mAsynchronous;
    }

    public static class Builder {
        int mEffectType = 0;
        int mEffectStrength = 128;
        boolean mEffectLoop = false;
        boolean mAsynchronous = false;

        public Builder() {}

        public Builder setEffectType(int type) {
            mEffectType = type;
            return this;
        }

        public Builder setEffectStrength(int strength) {
            mEffectStrength = strength;
            return this;
        }

        public Builder setEffectLoop(boolean loop) {
            mEffectLoop = loop;
            return this;
        }

        public Builder setAsynchronous(boolean async) {
            mAsynchronous = async;
            return this;
        }

        public WaveformEffect build() {
            return new WaveformEffect(this);
        }
    }
}
