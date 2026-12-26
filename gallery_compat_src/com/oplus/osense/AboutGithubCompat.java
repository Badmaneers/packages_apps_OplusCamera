package com.oplus.osense;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import java.lang.reflect.Method;

/**
 * Adds the GitHub — Badmaneers entry and dialog on OppoGallery2's About page.
 */
public final class AboutGithubCompat {
    private static final String GITHUB_URL = "https://github.com/Badmaneers";

    private AboutGithubCompat() {}

    public static void setupPref(Object preference) {
        if (preference == null) {
            return;
        }
        try {
            Method setTitle = preference.getClass().getMethod("setTitle", CharSequence.class);
            setTitle.invoke(preference, "GitHub — Badmaneers");
        } catch (Throwable ignored) {}
    }

    public static void showDialog(final Activity activity) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        new AlertDialog.Builder(activity)
                .setTitle("GitHub — Badmaneers")
                .setMessage("OppoGallery2 port for RMX3430 (even)\n\n" + GITHUB_URL)
                .setPositiveButton("OPEN IN BROWSER", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        try {
                            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_URL));
                            activity.startActivity(intent);
                        } catch (Throwable ignored) {}
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
