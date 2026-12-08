# VMOS ADB APK installation API

After bootstrap extraction, `TermuxInstaller` writes the `install-apk` command to `$PREFIX/bin/install-apk`. Existing non-empty bootstraps are also updated during app startup.

## Command

```bash
install-apk "$HOME/path/to/app.apk"
```

Run this command in host Termux, with ADB connected to the VMOS instance. The command validates the local APK, copies it into VMOS under `/sdcard/Download`, and invokes VMOS's Android `content call` command through `adb shell`.

Inside VMOS, the Termux APK's `ApkInstallProvider` starts `InstallApkActivity`. The activity installs through Android's `PackageInstaller.Session` API and requests user confirmation when Android requires it.

The provider is exported so Android's shell UID can reach it, but it rejects calls unless the Binder caller UID is 2000 (Android shell). A host-side APK path is never passed directly into VMOS; the APK is pushed first.

## Requirements

- VMOS is running and connected through ADB.
- The Termux APK containing this provider is installed inside VMOS.
- The command is run from host Termux, where `adb` is available.
- For multiple connected devices, select the intended VMOS device with ADB before running the command.

Android may require enabling "Allow from this source" for Termux and confirming the installation. This implementation does not bypass Android's consent or platform security requirements.

## Diagnostics

```bash
adb shell content call --uri content://com.termux.apkinstall --method install --arg /sdcard/Download/example.apk
adb logcat -s TermuxApkInstall TermuxInstaller
```
