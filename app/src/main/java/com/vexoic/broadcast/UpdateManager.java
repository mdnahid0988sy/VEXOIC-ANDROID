
package com.vexoic.broadcast;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class UpdateManager {

    private final Activity activity;

    private static final String UPDATE_URL =
        "https://raw.githubusercontent.com/mdnahid0988sy/VEXOIC-ANDROID/main/update.json";

    private String apkUrl = "";
    private long downloadId = -1;

    public UpdateManager(Activity activity) {
        this.activity = activity;
    }

    public void checkUpdate() {
        new Thread(() -> {
            HttpURLConnection connection = null;

            try {
                connection = (HttpURLConnection)
                    new URL(UPDATE_URL).openConnection();

                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                if (connection.getResponseCode() != 200) return;

                StringBuilder json = new StringBuilder();

                try (InputStream input = connection.getInputStream();
                     BufferedReader reader = new BufferedReader(
                         new InputStreamReader(input, "UTF-8"))) {

                    String line;
                    while ((line = reader.readLine()) != null) {
                        json.append(line);
                    }
                }

                JSONObject data = new JSONObject(json.toString());

                long latestCode = data.optLong("versionCode", 0);
                String latestName = data.optString("versionName", "");
                apkUrl = data.optString("apkUrl", "");
                String notes = data.optString("releaseNotes", "");

                PackageInfo info =
                    activity.getPackageManager().getPackageInfo(
                        activity.getPackageName(), 0);

                long installedCode;

                if (Build.VERSION.SDK_INT >= 28) {
                    installedCode = info.getLongVersionCode();
                } else {
                    installedCode = info.versionCode;
                }

                if (latestCode > installedCode && !apkUrl.isEmpty()) {
                    new Handler(Looper.getMainLooper()).post(() ->
                        showUpdateDialog(latestName, notes));
                }

            } catch (Exception ignored) {
            } finally {
                if (connection != null) connection.disconnect();
            }
        }).start();
    }

    private void showUpdateDialog(String version, String notes) {
        if (activity.isFinishing() || activity.isDestroyed()) return;

        new AlertDialog.Builder(activity)
            .setTitle("VEXOIC UPDATE • " + version)
            .setMessage("নতুন আপডেট পাওয়া গেছে!\n\n" + notes)
            .setPositiveButton("DOWNLOAD", (dialog, which) ->
                downloadApk())
            .setNegativeButton("LATER", null)
            .show();
    }

    public void downloadApk() {
        if (apkUrl == null || apkUrl.isEmpty()) {
            Toast.makeText(activity,
                "APK লিংক পাওয়া যায়নি", Toast.LENGTH_LONG).show();
            return;
        }

        try {
            DownloadManager manager =
                (DownloadManager) activity.getSystemService(
                    Context.DOWNLOAD_SERVICE);

            DownloadManager.Request request =
                new DownloadManager.Request(Uri.parse(apkUrl));

            request.setTitle("VEXOIC APK");
            request.setDescription("Downloading VEXOIC update...");
            request.setNotificationVisibility(
                DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);

            request.setDestinationInExternalFilesDir(
                activity,
                Environment.DIRECTORY_DOWNLOADS,
                "vexoic-update.apk");

            downloadId = manager.enqueue(request);

            Toast.makeText(activity,
                "ডাউনলোড শুরু হয়েছে। Notification দেখো।",
                Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            Toast.makeText(activity,
                "Download শুরু হয়নি: " + e.getMessage(),
                Toast.LENGTH_LONG).show();
        }
    }

    public void installDownloadedApk() {
        if (downloadId == -1) {
            Toast.makeText(activity,
                "আগে APK ডাউনলোড করো", Toast.LENGTH_LONG).show();
            return;
        }

        DownloadManager manager =
            (DownloadManager) activity.getSystemService(
                Context.DOWNLOAD_SERVICE);

        Uri apkUri = manager.getUriForDownloadedFile(downloadId);

        if (apkUri == null) {
            Toast.makeText(activity,
                "ডাউনলোড এখনো শেষ হয়নি", Toast.LENGTH_LONG).show();
            return;
        }

        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(
            apkUri, "application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        try {
            activity.startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(activity,
                "Installer চালু হয়নি", Toast.LENGTH_LONG).show();
        }
    }
}
