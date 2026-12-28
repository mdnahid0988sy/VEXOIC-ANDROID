
package com.vexoic.broadcast;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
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

    private static final String PREFS = "vexoic_update";
    private static final String DOWNLOAD_ID = "download_id";

    private String apkUrl = "";

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            long id = intent.getLongExtra(
                DownloadManager.EXTRA_DOWNLOAD_ID, -1);

            if (id == getSavedDownloadId()) {
                checkDownload(id);
            }
        }
    };

    public UpdateManager(Activity activity) {
        this.activity = activity;

        IntentFilter filter =
            new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);

        if (Build.VERSION.SDK_INT >= 33) {
            activity.registerReceiver(
                receiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            activity.registerReceiver(receiver, filter);
        }
    }

    public void checkUpdate() {
        new Thread(() -> {
            HttpURLConnection connection = null;

            try {
                connection = (HttpURLConnection)
                    new URL(UPDATE_URL).openConnection();

                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);
                connection.setUseCaches(false);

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
                String version = data.optString("versionName", "");
                apkUrl = data.optString("apkUrl", "");
                String notes = data.optString("releaseNotes", "");

                PackageInfo info =
                    activity.getPackageManager().getPackageInfo(
                        activity.getPackageName(), 0);

                long installedCode = Build.VERSION.SDK_INT >= 28
                    ? info.getLongVersionCode()
                    : info.versionCode;

                if (latestCode > installedCode && !apkUrl.isEmpty()) {
                    activity.runOnUiThread(() ->
                        showUpdateDialog(version, notes));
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
            .setPositiveButton("DOWNLOAD", (d, w) -> downloadApk())
            .setNegativeButton("LATER", null)
            .show();
    }

    public void downloadApk() {
        if (apkUrl == null || apkUrl.isEmpty()) {
            Toast.makeText(activity, "APK লিংক পাওয়া যায়নি",
                Toast.LENGTH_LONG).show();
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

            long id = manager.enqueue(request);

            activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putLong(DOWNLOAD_ID, id).apply();

            Toast.makeText(activity, "APK ডাউনলোড শুরু হয়েছে",
                Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            Toast.makeText(activity, "ডাউনলোড শুরু হয়নি",
                Toast.LENGTH_LONG).show();
        }
    }

    private long getSavedDownloadId() {
        return activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getLong(DOWNLOAD_ID, -1);
    }

    private void checkDownload(long id) {
        DownloadManager manager =
            (DownloadManager) activity.getSystemService(
                Context.DOWNLOAD_SERVICE);

        DownloadManager.Query query =
            new DownloadManager.Query().setFilterById(id);

        try (android.database.Cursor cursor = manager.query(query)) {
            if (cursor == null || !cursor.moveToFirst()) return;

            int status = cursor.getInt(
                cursor.getColumnIndexOrThrow(
                    DownloadManager.COLUMN_STATUS));

            if (status == DownloadManager.STATUS_SUCCESSFUL) {
                new AlertDialog.Builder(activity)
                    .setTitle("VEXOIC Download Complete")
                    .setMessage("APK ডাউনলোড সম্পন্ন হয়েছে। এখন ইনস্টল করবে?")
                    .setPositiveButton("INSTALL", (d, w) ->
                        installDownloadedApk())
                    .setNegativeButton("LATER", null)
                    .show();

            } else if (status == DownloadManager.STATUS_FAILED) {
                Toast.makeText(activity,
                    "ডাউনলোড ব্যর্থ হয়েছে। আবার চেষ্টা করো।",
                    Toast.LENGTH_LONG).show();
            }
        } catch (Exception ignored) {
        }
    }

    public void installDownloadedApk() {
        long id = getSavedDownloadId();

        if (id == -1) {
            Toast.makeText(activity, "আগে APK ডাউনলোড করো",
                Toast.LENGTH_LONG).show();
            return;
        }

        if (Build.VERSION.SDK_INT >= 26 &&
            !activity.getPackageManager().canRequestPackageInstalls()) {

            Intent settingsIntent = new Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:" + activity.getPackageName()));

            activity.startActivity(settingsIntent);

            Toast.makeText(activity,
                "VEXOIC-এর জন্য Allow from this source চালু করো",
                Toast.LENGTH_LONG).show();
            return;
        }

        DownloadManager manager =
            (DownloadManager) activity.getSystemService(
                Context.DOWNLOAD_SERVICE);

        Uri apkUri = manager.getUriForDownloadedFile(id);

        if (apkUri == null) {
            Toast.makeText(activity, "ডাউনলোড এখনো সম্পন্ন হয়নি",
                Toast.LENGTH_LONG).show();
            return;
        }

        Intent installIntent = new Intent(Intent.ACTION_VIEW);
        installIntent.setDataAndType(
            apkUri, "application/vnd.android.package-archive");
        installIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        installIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        try {
            activity.startActivity(installIntent);
        } catch (Exception e) {
            Toast.makeText(activity, "Installer চালু করা যায়নি",
                Toast.LENGTH_LONG).show();
        }
    }
}
