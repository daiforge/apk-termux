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


## Reusable shell command

The repository also provides `scripts/termux-install-apk`. Install it as `$PREFIX/bin/termux-install-apk` to let any shell command request installation by passing only an APK path:

```bash
termux-install-apk "$HOME/build/outputs/apk/debug/app-debug.apk"
```

A script such as `delog` can call the same command; the Android activity is not tied to `delog` or any other caller. The helper validates the APK path and invokes the exported Android activity. The activity logs diagnostic details under the `TermuxApkInstall` Logcat tag and displays a Toast when validation or installer launch fails.

To inspect the activity log:

```bash
logcat -s TermuxApkInstall
```
