# Shell APK installation API

The Termux app exposes an explicit activity that lets a shell script hand an APK file to Android's normal package installer.

## Command

```bash
am start -W \
  -n com.termux/.app.InstallApkActivity \
  --es apk_path "/data/data/com.termux/files/home/path/to/app.apk"
```

The `apk_path` value must point to a readable `.apk` file inside Termux HOME (`$HOME`). The activity validates the path and shares the file with Android's package installer through a narrowly scoped `FileProvider`.

## Behavior

- If Termux has not been allowed to install unknown apps, Android's per-app permission settings are opened first. Allow the permission and the installer is then launched.
- Android's standard package installer handles the APK and displays its normal confirmation UI.
- The app does not silently install packages and does not bypass Android's user-consent or platform security requirements.
- The shell command starts the installer UI; it is not a synchronous install-result API.
