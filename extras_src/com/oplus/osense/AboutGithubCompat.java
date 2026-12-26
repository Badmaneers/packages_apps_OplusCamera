package com.oplus.osense;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;

/**
 * Displays a GitHub profile dialog inside OplusCamera Settings -> About
 * with an explicit "Open in Browser" button.
 */
public final class AboutGithubCompat {
    public static final String GITHUB_URL = "https://github.com/Badmaneers";

    private AboutGithubCompat() {}

    public static void showDialog(final Activity activity) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        new AlertDialog.Builder(activity)
            .setTitle("GitHub — Badmaneers")
            .setMessage("Developer: Badmaneers\nDevice: Realme RMX3430 (even)\n\n" + GITHUB_URL)
            .setPositiveButton("Open in Browser", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    openBrowser(activity);
                }
            })
            .setNegativeButton("Close", null)
            .show();
    }

    public static void openBrowser(Activity activity) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_URL));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
        } catch (Throwable ignored) {
        }
    }
}
