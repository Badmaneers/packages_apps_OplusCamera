package com.oplus.os;

public class WaveformEffect {
    public static class Builder {
        public Builder() {
        }

        public Builder setEffectType(int type) {
            return this;
        }

        public WaveformEffect build() {
            return new WaveformEffect();
        }
    }
}
