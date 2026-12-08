package com.termux.app;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.IOException;
import java.util.Locale;

/**
 * 通用 APK 安装入口，供任意 Termux shell 命令通过 am start 调用。
 * 调用格式：am start -W -n com.termux/.app.InstallApkActivity --es apk_path "/绝对路径/app.apk"
 * 最终由 Android 系统安装器显示确认界面，不绕过系统安装授权。
 */
public final class InstallApkActivity extends Activity {

    private static final String TAG = "TermuxApkInstall";
    private static final int REQUEST_UNKNOWN_APP_SOURCES = 7301;
    private File mApkFile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String apkPath = getIntent().getStringExtra("apk_path");
        Log.i(TAG, "收到 APK 安装请求，路径=" + apkPath);

        if (apkPath == null || apkPath.trim().isEmpty()) {
            fail("缺少 apk_path 参数");
            return;
        }

        try {
            File home = new File(getFilesDir(), "home").getCanonicalFile();
            mApkFile = new File(apkPath).getCanonicalFile();

            String homePrefix = home.getPath() + File.separator;
            if (!mApkFile.getPath().startsWith(homePrefix)) {
                fail("APK 必须位于 Termux HOME 目录内：" + home.getPath());
                return;
            }
            if (!mApkFile.isFile() || !mApkFile.canRead()
                || !mApkFile.getName().toLowerCase(Locale.ROOT).endsWith(".apk")) {
                fail("APK 文件不存在、不可读或格式不正确：" + mApkFile.getPath());
                return;
            }

            Log.i(TAG, "APK 文件验证通过，大小=" + mApkFile.length());
            Toast.makeText(this, "正在调用 Android 安装器…", Toast.LENGTH_SHORT).show();
        } catch (IOException e) {
            fail("APK 路径解析失败：" + e.getMessage());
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
            installIntent.setClipData(ClipData.newRawUri("APK", apkUri));
            installIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            installIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

            Log.i(TAG, "启动系统安装器，URI=" + apkUri);
            startActivity(installIntent);
            Toast.makeText(this, "已打开 Android 系统 APK 安装器", Toast.LENGTH_LONG).show();
            finish();
        } catch (Exception e) {
            Log.e(TAG, "启动系统 APK 安装器失败", e);
            fail("启动系统 APK 安装器失败：" + e.getClass().getSimpleName()
                + "：" + e.getMessage());
        }
    }

    private void fail(String message) {
        Log.e(TAG, message);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        finish();
    }
}
