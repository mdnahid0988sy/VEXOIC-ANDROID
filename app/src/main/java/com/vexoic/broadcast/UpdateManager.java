
package com.vexoic.broadcast;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class UpdateManager {

    private final Activity activity;
    private final DownloadManager manager;
    private final SharedPreferences prefs;

    private static final String UPDATE_JSON =
        "https://raw.githubusercontent.com/mdnahid0988sy/VEXOIC-ANDROID/main/update.json";

    private String apkUrl = "";
    private String releaseNotes = "";
    private long latestDownloadId = -1;
    private boolean receiverRegistered = false;
    private BroadcastReceiver receiver;

    public UpdateManager(Activity activity) {
        this.activity = activity;

        manager = (DownloadManager)
            activity.getSystemService(Context.DOWNLOAD_SERVICE);

        prefs = activity.getSharedPreferences(
            "vexoic_updates", Context.MODE_PRIVATE
        );

        registerReceiver();
    }

    private int getInstalledVersion() throws Exception {
        PackageInfo info = activity.getPackageManager()
            .getPackageInfo(activity.getPackageName(), 0);

        if (Build.VERSION.SDK_INT >= 28) {
            return (int) info.getLongVersionCode();
        }

        return info.versionCode;
    }

    public void checkUpdate() {
        new Thread(() -> {
            HttpURLConnection connection = null;

            try {
                URL url = new URL(UPDATE_JSON);
                connection = (HttpURLConnection) url.openConnection();
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);
                connection.setRequestMethod("GET");

                if (connection.getResponseCode() != 200) {
                    throw new Exception("Update server unavailable");
                }

                BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream())
                );

                StringBuilder response = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }

                reader.close();

                JSONObject data = new JSONObject(response.toString());

                int remoteVersion = data.getInt("versionCode");
                String remoteName = data.optString("versionName", "");
                apkUrl = data.optString("apkUrl", "");
                releaseNotes = data.optString("releaseNotes", "");

                int installedVersion = getInstalledVersion();

                if (remoteVersion > installedVersion &&
                    !apkUrl.isEmpty()) {

                    activity.runOnUiThread(() ->
                        showUpdateDialog(remoteName)
                    );
                }

            } catch (Exception e) {
                android.util.Log.e(
                    "VEXOIC_UPDATE",
                    "Update check failed",
                    e
                );
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        }).start();
    }

    private void showUpdateDialog(String versionName) {
        if (activity.isFinishing() || activity.isDestroyed()) return;

        String message = "New version: " + versionName;

        if (!releaseNotes.isEmpty()) {
            message += "\n\nWhat's new:\n" + releaseNotes;
        }

        new AlertDialog.Builder(activity)
            .setTitle("VEXOIC UPDATE AVAILABLE")
            .setMessage(message)
            .setPositiveButton("UPDATE NOW", (dialog, which) ->
                downloadApk()
            )
            .setNegativeButton("LATER", null)
            .show();
    }

    public void downloadApk() {
        try {
            if (apkUrl.isEmpty()) {
                Toast.makeText(
                    activity,
                    "No update available. Check again.",
                    Toast.LENGTH_LONG
                ).show();
                checkUpdate();
                return;
            }

            DownloadManager.Request request =
                new DownloadManager.Request(Uri.parse(apkUrl));

            request.setTitle("VEXOIC Update");
            request.setDescription("Downloading latest APK...");
            request.setNotificationVisibility(
                DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
            );

            request.setDestinationInExternalFilesDir(
                activity,
                Environment.DIRECTORY_DOWNLOADS,
                "vexoic-update.apk"
            );

            long id = manager.enqueue(request);

            prefs.edit().putLong("vexoic_download_id", id).apply();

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

    private void registerReceiver() {
        if (receiverRegistered) return;

        receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                long id = intent.getLongExtra(
                    DownloadManager.EXTRA_DOWNLOAD_ID, -1
                );

                long savedId = prefs.getLong(
                    "vexoic_download_id", -2
                );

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

    private void checkDownload(long id) {
        DownloadManager.Query query =
            new DownloadManager.Query().setFilterById(id);

        try (android.database.Cursor cursor = manager.query(query)) {
            if (cursor != null && cursor.moveToFirst()) {
                int status = cursor.getInt(
                    cursor.getColumnIndexOrThrow(
                        DownloadManager.COLUMN_STATUS
                    )
                );

                if (status == DownloadManager.STATUS_SUCCESSFUL) {
                    activity.runOnUiThread(() ->
                        showInstallDialog(id)
                    );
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
            .setPositiveButton("INSTALL UPDATE", (d, w) ->
                installApk(id)
            )
            .setNegativeButton("LATER", null)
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
                    "Allow VEXOIC to install apps, then return.",
                    Toast.LENGTH_LONG
                ).show();

                return;
            }

            Uri uri = manager.getUriForDownloadedFile(id);

            if (uri == null) {
                Toast.makeText(
                    activity,
                    "APK not found. Download again.",
                    Toast.LENGTH_LONG
                ).show();
                return;
            }

            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(
                uri,
                "application/vnd.android.package-archive"
            );
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            activity.startActivity(intent);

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
