package com.oplus.inner.os;

import java.io.File;

public class EnvironmentWrapper {
    public static File getVendorDirectory() {
        return new File("/vendor");
    }
}
