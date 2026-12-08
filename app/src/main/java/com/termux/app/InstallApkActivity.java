package com.termux.app;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.IOException;

/**
 * Receives APK installation requests from Termux shell scripts.
 *
 * Shell API:
 * am start -n com.termux/.app.InstallApkActivity --es apk_path "/absolute/path/to/app.apk"
 *
 * Android still displays its normal package installer UI and requires user confirmation.
 */
public final class InstallApkActivity extends Activity {

    private static final int REQUEST_UNKNOWN_APP_SOURCES = 7301;
    private File mApkFile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String apkPath = getIntent().getStringExtra("apk_path");
        if (apkPath == null || apkPath.trim().isEmpty()) {
            fail("缺少 apk_path 参数");
            return;
        }

        try {
            File home = new File(getFilesDir(), "home").getCanonicalFile();
            mApkFile = new File(apkPath).getCanonicalFile();

            String homePrefix = home.getPath() + File.separator;
            if (!mApkFile.getPath().startsWith(homePrefix)) {
                fail("APK 必须位于 Termux HOME 目录内");
                return;
            }
            if (!mApkFile.isFile() || !mApkFile.canRead()
                || !mApkFile.getName().toLowerCase().endsWith(".apk")) {
                fail("APK 文件不存在、不可读或格式不正确");
                return;
            }
        } catch (IOException e) {
            fail("APK 路径无效：" + e.getMessage());
            return;
        }

        requestInstallPermissionOrContinue();
    }

    private void requestInstallPermissionOrContinue() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            && !getPackageManager().canRequestPackageInstalls()) {
            Intent settingsIntent = new Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:" + getPackageName())
            );
            try {
                startActivityForResult(settingsIntent, REQUEST_UNKNOWN_APP_SOURCES);
            } catch (Exception e) {
                fail("无法打开未知应用安装权限设置：" + e.getMessage());
            }
            return;
        }

        launchPackageInstaller();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_UNKNOWN_APP_SOURCES) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O
                || getPackageManager().canRequestPackageInstalls()) {
                launchPackageInstaller();
            } else {
                fail("尚未允许 Termux 安装未知应用");
            }
        }
    }

    private void launchPackageInstaller() {
        try {
            Uri apkUri = FileProvider.getUriForFile(
                this,
                getPackageName() + ".apk-install.files",
                mApkFile
            );

            Intent installIntent = new Intent(Intent.ACTION_INSTALL_PACKAGE);
            installIntent.setDataAndType(
                apkUri,
                "application/vnd.android.package-archive"
            );
            installIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            installIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(installIntent);
            finish();
        } catch (Exception e) {
            fail("启动系统 APK 安装器失败：" + e.getMessage());
        }
    }

    private void fail(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        finish();
    }
}
