package com.termux.app;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Process;

import java.io.File;

/**
 * Termux shell bridge for starting the in-app PackageInstaller flow inside VMOS.
 * Calls are accepted from this app's UID or Android's shell UID.
 */
public final class ApkInstallProvider extends ContentProvider {

    public static final String AUTHORITY = "com.termux.apkinstall";

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Bundle call(String method, String arg, Bundle extras) {
        Bundle result = new Bundle();

        // In-app Termux uses this app UID; UID 2000 is also accepted for adb diagnostics.
        int callingUid = Binder.getCallingUid();
        if (callingUid != Process.myUid() && callingUid != 2000) {
            result.putBoolean("success", false);
            result.putString("error", "Caller is not this Termux app or Android shell");
            return result;
        }

        if (!"install".equals(method)) {
            result.putBoolean("success", false);
            result.putString("error", "Unsupported method: " + method);
            return result;
        }

        if (arg == null || arg.trim().isEmpty()) {
            result.putBoolean("success", false);
            result.putString("error", "APK path is empty");
            return result;
        }

        try {
            File apk = new File(arg).getCanonicalFile();
            if (!apk.isFile() || !apk.canRead()
                || !apk.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".apk")) {
                throw new IllegalArgumentException("APK is missing, unreadable, or has no .apk extension: " + apk);
            }

            Intent intent = new Intent(getContext(), InstallApkActivity.class);
            intent.putExtra(InstallApkActivity.EXTRA_APK_PATH, apk.getAbsolutePath());
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(intent);

            result.putBoolean("success", true);
            result.putString("message", "Installer activity started");
        } catch (Exception e) {
            result.putBoolean("success", false);
            result.putString("error", e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        return result;
    }

    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) { return null; }
    @Override public String getType(Uri uri) { return null; }
    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String selection, String[] selectionArgs) { return 0; }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) { return 0; }
}
