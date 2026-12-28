
package com.vexoic.broadcast;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import android.widget.Toast;

public class UpdateManager {

    private final Activity activity;
    private final DownloadManager manager;
    private final SharedPreferences prefs;

    private static final String APK_URL =
        "https://github.com/mdnahid0988sy/VEXOIC-ANDROID/releases/latest/download/app-debug.apk";

    private static final String KEY_ID = "vexoic_download_id";

    private BroadcastReceiver receiver;
    private boolean receiverRegistered = false;

    public UpdateManager(Activity activity) {
        this.activity = activity;
        manager = (DownloadManager)
            activity.getSystemService(Context.DOWNLOAD_SERVICE);
        prefs = activity.getSharedPreferences(
            "vexoic_updates", Context.MODE_PRIVATE
        );

        registerReceiver();
    }

    private void registerReceiver() {
        if (receiverRegistered) return;

        receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                long id = intent.getLongExtra(
                    DownloadManager.EXTRA_DOWNLOAD_ID, -1
                );

                long savedId = prefs.getLong(KEY_ID, -2);

                if (id == savedId) {
                    checkDownload(id);
                }
            }
        };

        IntentFilter filter = new IntentFilter(
            DownloadManager.ACTION_DOWNLOAD_COMPLETE
        );

        if (Build.VERSION.SDK_INT >= 33) {
            activity.registerReceiver(
                receiver, filter, Context.RECEIVER_NOT_EXPORTED
            );
        } else {
            activity.registerReceiver(receiver, filter);
        }

        receiverRegistered = true;
    }

    public void checkUpdate() {
        Toast.makeText(
            activity,
            "VEXOIC Update System Ready",
            Toast.LENGTH_SHORT
        ).show();
    }

    public void downloadApk() {
        try {
            DownloadManager.Request request =
                new DownloadManager.Request(Uri.parse(APK_URL));

            request.setTitle("VEXOIC Update");
            request.setDescription("Downloading latest VEXOIC APK");
            request.setNotificationVisibility(
                DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
            );
            request.setDestinationInExternalFilesDir(
                activity,
                Environment.DIRECTORY_DOWNLOADS,
                "vexoic-update.apk"
            );

            long id = manager.enqueue(request);
            prefs.edit().putLong(KEY_ID, id).apply();

            Toast.makeText(
                activity,
                "Update downloading...",
                Toast.LENGTH_LONG
            ).show();

        } catch (Exception e) {
            Toast.makeText(
                activity,
                "Download error: " + e.getMessage(),
                Toast.LENGTH_LONG
            ).show();
        }
    }

    private void checkDownload(long id) {
        DownloadManager.Query query =
            new DownloadManager.Query().setFilterById(id);

        try (android.database.Cursor cursor =
                 manager.query(query)) {

            if (cursor != null && cursor.moveToFirst()) {
                int status = cursor.getInt(
                    cursor.getColumnIndexOrThrow(
                        DownloadManager.COLUMN_STATUS
                    )
                );

                if (status == DownloadManager.STATUS_SUCCESSFUL) {
                    activity.runOnUiThread(() -> showInstallDialog(id));
                } else {
                    Toast.makeText(
                        activity,
                        "Download failed. Please try again.",
                        Toast.LENGTH_LONG
                    ).show();
                }
            }
        }
    }

    private void showInstallDialog(long id) {
        if (activity.isFinishing() || activity.isDestroyed()) return;

        new AlertDialog.Builder(activity)
            .setTitle("VEXOIC Update Ready")
            .setMessage("Download complete. Install the update now?")
            .setPositiveButton("INSTALL UPDATE", (dialog, which) ->
                installApk(id)
            )
            .setNegativeButton("LATER", null)
            .setCancelable(false)
            .show();
    }

    private void installApk(long id) {
        try {
            if (Build.VERSION.SDK_INT >= 26 &&
                !activity.getPackageManager()
                    .canRequestPackageInstalls()) {

                Intent settings = new Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + activity.getPackageName())
                );

                activity.startActivity(settings);

                Toast.makeText(
                    activity,
                    "Allow installs from VEXOIC, then return and download again.",
                    Toast.LENGTH_LONG
                ).show();

                return;
            }

            Uri apkUri = manager.getUriForDownloadedFile(id);

            if (apkUri == null) {
                Toast.makeText(
                    activity,
                    "APK file not found. Download again.",
                    Toast.LENGTH_LONG
                ).show();
                return;
            }

            Intent install = new Intent(Intent.ACTION_VIEW);
            install.setDataAndType(
                apkUri,
                "application/vnd.android.package-archive"
            );
            install.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            activity.startActivity(install);

        } catch (Exception e) {
            Toast.makeText(
                activity,
                "Install error: " + e.getMessage(),
                Toast.LENGTH_LONG
            ).show();
        }
    }

    public void unregister() {
        if (receiverRegistered && receiver != null) {
            try {
                activity.unregisterReceiver(receiver);
            } catch (Exception ignored) {
            }
            receiverRegistered = false;
        }
    }
}
