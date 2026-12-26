package com.oplus.inner.os;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;

public class FileUtilsWrapper {
    public static boolean copyFile(File srcFile, File destFile) {
        try (FileInputStream in = new FileInputStream(srcFile);
             FileOutputStream out = new FileOutputStream(destFile)) {
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public static String readTextFile(File file, int max, String ellipsis) throws IOException {
        try (FileInputStream in = new FileInputStream(file);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[1024];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
                if (max > 0 && out.size() >= max) {
                    byte[] data = out.toByteArray();
                    String s = new String(data, 0, max, StandardCharsets.UTF_8);
                    return ellipsis != null ? s + ellipsis : s;
                }
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    public static int setPermissions(FileDescriptor fd, int mode, int uid, int gid) {
        try {
            Class<?> c = Class.forName("android.os.FileUtils");
            Method m = c.getMethod("setPermissions", FileDescriptor.class, int.class, int.class, int.class);
            return (Integer) m.invoke(null, fd, mode, uid, gid);
        } catch (Throwable t) {
            return -1;
        }
    }
}
