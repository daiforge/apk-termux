# VMOS Termux APK installation command

After bootstrap extraction, TermuxInstaller installs the install-apk command into $PREFIX/bin/install-apk. Existing non-empty bootstraps are also updated during app startup.

## Usage

```bash
install-apk "$HOME/path/to/app.apk"
```

Run this command inside VMOS Termux. The APK must be readable by the Termux app. The script calls Android's /system/bin/content command, which invokes the exported ApkInstallProvider in the same Termux app. The provider starts InstallApkActivity, which installs through Android's PackageInstaller.Session API.

The provider accepts calls from the Termux app's own UID and Android shell UID 2000. It rejects unrelated app UIDs.

## Requirements

- The Termux APK containing ApkInstallProvider, InstallApkActivity, and InstallApkStatusReceiver is installed in VMOS.
- Termux bootstrap setup has completed, so $PREFIX/bin/install-apk exists.
- Android may require enabling Allow from this source for Termux and confirming the installation. The implementation does not bypass Android consent or platform security requirements.

## Diagnostics

```bash
/system/bin/content call --uri content://com.termux.apkinstall --method install --arg "$HOME/path/to/app.apk"
```
