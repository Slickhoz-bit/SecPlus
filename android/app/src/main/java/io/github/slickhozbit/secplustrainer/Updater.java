package io.github.slickhozbit.secplustrainer;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * In-app updates: asks GitHub for the latest release of this repo, and if it is
 * newer than the installed version, downloads the APK and hands it to Android's
 * package installer. The new APK must be signed with the same key.
 */
class Updater {
    static final String REPO = "Slickhoz-bit/secplus-trainer";
    static final String API = "https://api.github.com/repos/" + REPO + "/releases/latest";
    static final long DAY = 24L * 60 * 60 * 1000;

    private final Activity a;
    private boolean busy;

    Updater(Activity a) { this.a = a; }

    static String currentVersion(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "0";
        }
    }

    /** Automatic check at most once a day (on top of the check at launch). */
    void checkIfDue() {
        SharedPreferences p = a.getSharedPreferences("updates", Context.MODE_PRIVATE);
        if (System.currentTimeMillis() - p.getLong("last", 0) > DAY) check(false);
    }

    void check(boolean manual) {
        if (busy) return;
        busy = true;
        a.getSharedPreferences("updates", Context.MODE_PRIVATE).edit().putLong("last", System.currentTimeMillis()).apply();
        if (manual) toast("Checking for updates…");
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(API).openConnection();
                c.setRequestProperty("Accept", "application/vnd.github+json");
                c.setConnectTimeout(10000);
                c.setReadTimeout(15000);
                if (c.getResponseCode() != 200) {
                    if (manual) toast("Couldn't reach GitHub to check for updates.");
                    return;
                }
                JSONObject j = new JSONObject(readAll(c.getInputStream()));
                String latest = j.optString("tag_name", "").replaceFirst("^v", "");
                String notes = j.optString("body", "").trim();
                String apk = null;
                JSONArray assets = j.optJSONArray("assets");
                for (int i = 0; assets != null && i < assets.length(); i++) {
                    JSONObject as = assets.getJSONObject(i);
                    if (as.optString("name").endsWith(".apk")) apk = as.optString("browser_download_url");
                }
                String mine = currentVersion(a);
                if (apk != null && newer(latest, mine)) {
                    final String url = apk;
                    a.runOnUiThread(() -> offer(latest, notes, url));
                } else if (manual) {
                    toast("You're on the latest version (" + mine + ").");
                }
            } catch (Exception e) {
                if (manual) toast("Couldn't check for updates. Are you online?");
            } finally {
                busy = false;
            }
        }).start();
    }

    static boolean newer(String a, String b) {
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < 3; i++) {
            int p = i < x.length ? num(x[i]) : 0, q = i < y.length ? num(y[i]) : 0;
            if (p != q) return p > q;
        }
        return false;
    }

    static int num(String s) {
        try { return Integer.parseInt(s.replaceAll("[^0-9].*$", "")); } catch (Exception e) { return 0; }
    }

    private void offer(String version, String notes, String url) {
        if (a.isFinishing()) return;
        new AlertDialog.Builder(a)
                .setTitle("Update available: " + version)
                .setMessage((notes.isEmpty() ? "" : notes + "\n\n") + "Your study progress is kept.")
                .setPositiveButton("Update", (d, w) -> download(url))
                .setNegativeButton("Later", null)
                .show();
    }

    private void download(String url) {
        if (Build.VERSION.SDK_INT >= 26 && !a.getPackageManager().canRequestPackageInstalls()) {
            new AlertDialog.Builder(a)
                    .setTitle("Allow updates")
                    .setMessage("Android needs your permission for Sec+ Trainer to install its own updates. Turn on \"Allow from this source\", come back, and tap Update again.")
                    .setPositiveButton("Open settings", (d, w) -> a.startActivity(new Intent(
                            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.getPackageName()))))
                    .setNegativeButton("Cancel", null)
                    .show();
            return;
        }
        TextView tv = new TextView(a);
        int pad = (int) (24 * a.getResources().getDisplayMetrics().density);
        tv.setPadding(pad, pad, pad, pad);
        tv.setText("Downloading…");
        AlertDialog dlg = new AlertDialog.Builder(a).setTitle("Updating").setView(tv).setCancelable(false).show();
        new Thread(() -> {
            PackageInstaller.Session session = null;
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                c.setInstanceFollowRedirects(true);
                c.setConnectTimeout(15000);
                c.setReadTimeout(30000);
                long total = c.getContentLengthLong();
                PackageInstaller pi = a.getPackageManager().getPackageInstaller();
                PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                int id = pi.createSession(params);
                session = pi.openSession(id);
                try (InputStream in = c.getInputStream(); OutputStream out = session.openWrite("update.apk", 0, total)) {
                    byte[] buf = new byte[65536];
                    long done = 0;
                    int n, lastPct = -1;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        done += n;
                        if (total > 0) {
                            int pct = (int) (done * 100 / total);
                            if (pct != lastPct) {
                                lastPct = pct;
                                a.runOnUiThread(() -> tv.setText("Downloading… " + pct + "%"));
                            }
                        }
                    }
                    session.fsync(out);
                }
                int flags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
                PendingIntent pend = PendingIntent.getBroadcast(a, id, new Intent(a, InstallReceiver.class), flags);
                session.commit(pend.getIntentSender());
                session.close();
                session = null;
                a.runOnUiThread(() -> { dlg.dismiss(); toast("Confirm the install to finish updating."); });
            } catch (Exception e) {
                if (session != null) session.abandon();
                a.runOnUiThread(() -> { dlg.dismiss(); toast("Update download failed. Please try again."); });
            }
        }).start();
    }

    private void toast(String msg) {
        a.runOnUiThread(() -> Toast.makeText(a, msg, Toast.LENGTH_LONG).show());
    }

    static String readAll(InputStream in) throws java.io.IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
        in.close();
        return b.toString("UTF-8");
    }
}
