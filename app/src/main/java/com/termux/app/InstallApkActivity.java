package com.termux.app;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;

public final class InstallApkActivity extends Activity {

    public static final String EXTRA_APK_PATH = "apk_path";
    private static final String TAG = "TermuxApkInstall";
    private static final int REQUEST_UNKNOWN_APP_SOURCES = 7301;
    private File apkFile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String path = getIntent().getStringExtra(EXTRA_APK_PATH);
        if (path == null || path.trim().isEmpty()) {
            fail("Missing APK path");
            return;
        }

        try {
            apkFile = new File(path).getCanonicalFile();
            if (!apkFile.isFile() || !apkFile.canRead()
                || !apkFile.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".apk")) {
                fail("APK is missing or unreadable: " + apkFile);
                return;
            }
        } catch (Exception e) {
            fail("Invalid APK path: " + e.getMessage());
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            && !getPackageManager().canRequestPackageInstalls()) {
            Intent settings = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:" + getPackageName()));
            try {
                startActivityForResult(settings, REQUEST_UNKNOWN_APP_SOURCES);
            } catch (Exception e) {
                fail("Cannot open unknown-app install permission settings: " + e.getMessage());
            }
            return;
        }

        installWithPackageInstaller();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_UNKNOWN_APP_SOURCES) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O
                || getPackageManager().canRequestPackageInstalls()) {
                installWithPackageInstaller();
            } else {
                fail("Termux has not been allowed to install unknown apps");
            }
        }
    }

    private void installWithPackageInstaller() {
        int sessionId = -1;
        try {
            PackageInstaller installer = getPackageManager().getPackageInstaller();
            PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            sessionId = installer.createSession(params);

            PackageInstaller.Session session = installer.openSession(sessionId);
            try (FileInputStream input = new FileInputStream(apkFile);
                 OutputStream output = session.openWrite("base.apk", 0, apkFile.length())) {
                byte[] buffer = new byte[64 * 1024];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    output.write(buffer, 0, count);
                }
                session.fsync(output);
            }

            Intent callback = new Intent(this, InstallApkStatusReceiver.class);
            callback.setAction(getPackageName() + ".APK_INSTALL_STATUS." + sessionId);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                // PackageInstaller fills the status extras into this explicit callback.
                flags |= PendingIntent.FLAG_MUTABLE;
            }
            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this, sessionId, callback, flags);
            session.commit(pendingIntent.getIntentSender());
            session.close();

            Log.i(TAG, "PackageInstaller session committed: " + sessionId + ", APK=" + apkFile);
            Toast.makeText(this, "已提交系统安装请求，请按提示确认", Toast.LENGTH_LONG).show();
            finish();
        } catch (Exception e) {
            Log.e(TAG, "PackageInstaller failed", e);
            if (sessionId >= 0) {
                try {
                    getPackageManager().getPackageInstaller().abandonSession(sessionId);
                } catch (Exception ignored) {}
            }
            fail("PackageInstaller failed: " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    private void fail(String message) {
        Log.e(TAG, message);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        finish();
    }
}
