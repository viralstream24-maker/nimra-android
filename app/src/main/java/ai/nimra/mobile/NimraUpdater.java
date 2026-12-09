package ai.nimra.mobile;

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
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public final class NimraUpdater {
    private static final String UPDATE_URL =
            "https://raw.githubusercontent.com/viralstream24-maker/nimra-android/main/update.json";

    private NimraUpdater() { }

    public static void checkAndUpdate(Activity activity) {
        Toast.makeText(activity, "Nimra update check kar rahi hai...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(UPDATE_URL).openConnection();
                connection.setConnectTimeout(12000);
                connection.setReadTimeout(12000);
                connection.setRequestProperty("Cache-Control", "no-cache");
                StringBuilder body = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream(), "UTF-8"))) {
                    String line;
                    while ((line = reader.readLine()) != null) body.append(line);
                }
                JSONObject update = new JSONObject(body.toString());
                int latestCode = update.getInt("versionCode");
                String latestName = update.optString("versionName", "new version");
                String apkUrl = update.getString("apkUrl");
                int currentCode = getCurrentVersionCode(activity);

                activity.runOnUiThread(() -> {
                    if (latestCode <= currentCode) {
                        Toast.makeText(activity, "Nimra already latest version par hai.", Toast.LENGTH_LONG).show();
                    } else {
                        new AlertDialog.Builder(activity)
                                .setTitle("Nimra update available")
                                .setMessage("Nimra version " + latestName + " available hai. Kya aap update download karna chahte hain?")
                                .setNegativeButton("Baad mein", null)
                                .setPositiveButton("Download update", (dialog, which) ->
                                        downloadUpdate(activity, apkUrl, latestName))
                                .show();
                    }
                });
            } catch (Exception e) {
                activity.runOnUiThread(() -> Toast.makeText(activity,
                        "Update check nahi ho saka. Internet check karke dobara try karein.",
                        Toast.LENGTH_LONG).show());
            } finally {
                if (connection != null) connection.disconnect();
            }
        }).start();
    }

    private static int getCurrentVersionCode(Context context) throws Exception {
        PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
        if (Build.VERSION.SDK_INT >= 28) return (int) info.getLongVersionCode();
        //noinspection deprecation
        return info.versionCode;
    }

    private static void downloadUpdate(Activity activity, String apkUrl, String versionName) {
        if (Build.VERSION.SDK_INT >= 26 && !activity.getPackageManager().canRequestPackageInstalls()) {
            Toast.makeText(activity, "Nimra ko APK install permission dein, phir Update Nimra dobara dabayein.",
                    Toast.LENGTH_LONG).show();
            Intent settings = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + activity.getPackageName()));
            activity.startActivity(settings);
            return;
        }

        try {
            DownloadManager manager = (DownloadManager) activity.getSystemService(Context.DOWNLOAD_SERVICE);
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(apkUrl));
            request.setTitle("Nimra " + versionName);
            request.setDescription("Nimra update download ho raha hai");
            request.setMimeType("application/vnd.android.package-archive");
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setDestinationInExternalFilesDir(activity, Environment.DIRECTORY_DOWNLOADS,
                    "nimra-update.apk");
            long downloadId = manager.enqueue(request);

            BroadcastReceiver receiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    if (intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1) != downloadId) return;
                    try {
                        DownloadManager.Query query = new DownloadManager.Query().setFilterById(downloadId);
                        android.database.Cursor cursor = manager.query(query);
                        if (cursor == null) throw new Exception("Download status unavailable");
                        try {
                            if (!cursor.moveToFirst()
                                    || cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                                    != DownloadManager.STATUS_SUCCESSFUL) {
                                throw new Exception("Download failed");
                            }
                        } finally {
                            cursor.close();
                        }
                        Uri apkUri = manager.getUriForDownloadedFile(downloadId);
                        if (apkUri == null) throw new Exception("APK file not found");
                        Intent install = new Intent(Intent.ACTION_VIEW);
                        install.setDataAndType(apkUri, "application/vnd.android.package-archive");
                        install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        install.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        activity.startActivity(install);
                    } catch (Exception e) {
                        Toast.makeText(activity, "Download complete nahi hua. Dobara try karein.",
                                Toast.LENGTH_LONG).show();
                    } finally {
                        try { activity.unregisterReceiver(this); } catch (Exception ignored) { }
                    }
                }
            };
            IntentFilter filter = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
            if (Build.VERSION.SDK_INT >= 33) {
                activity.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                activity.registerReceiver(receiver, filter);
            }
            Toast.makeText(activity, "Update download shuru ho gaya hai.", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(activity, "Update download start nahi ho saka.", Toast.LENGTH_LONG).show();
        }
    }
}
