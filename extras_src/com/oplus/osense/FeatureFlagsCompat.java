package com.oplus.osense;

/**
 * Forces selected OplusCamera feature flags on when absent from CameraCharacteristics.
 */
public final class FeatureFlagsCompat {
    private FeatureFlagsCompat() {}

    public static boolean isForceEnabled(String keyName) {
        if (keyName == null) {
            return false;
        }
        return "com.oplus.feature.professional.raw.support".equals(keyName)
                || "com.oplus.feature.open.parse.menu.panel".equals(keyName)
                || "com.oplus.feature.portrait.filter.support".equals(keyName)
                || "com.oplus.feature.portrait.neon.support".equals(keyName)
                || "com.oplus.feature.front.supernight.support".equals(keyName)
                || "com.oplus.feature.aiscene.support".equals(keyName);
    }
}
