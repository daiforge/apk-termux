package com.termux.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.util.Log;
import android.widget.Toast;

/** Handles asynchronous PackageInstaller session results. */
public final class InstallApkStatusReceiver extends BroadcastReceiver {

    private static final String TAG = "TermuxApkInstall";

    @Override
    public void onReceive(Context context, Intent intent) {
        int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS,
            PackageInstaller.STATUS_FAILURE);
        String message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);

        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirmation = intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirmation != null) {
                confirmation.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    context.startActivity(confirmation);
                } catch (Exception e) {
                    Log.e(TAG, "Could not launch installation confirmation", e);
                    Toast.makeText(context, "无法打开安装确认界面：" + e.getMessage(),
                        Toast.LENGTH_LONG).show();
                }
            }
            return;
        }

        if (status == PackageInstaller.STATUS_SUCCESS) {
            Log.i(TAG, "APK installation succeeded");
            Toast.makeText(context, "APK 安装成功", Toast.LENGTH_LONG).show();
        } else {
            Log.e(TAG, "APK installation failed: status=" + status + ", message=" + message);
            Toast.makeText(context, "APK 安装失败：" + message, Toast.LENGTH_LONG).show();
        }
    }
}
