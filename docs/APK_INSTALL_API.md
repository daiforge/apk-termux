# Shell APK installation API

The APK installer command is written to `$PREFIX/bin/install-apk` by `TermuxInstaller` after the bootstrap tree has been extracted. If a non-empty bootstrap already exists, the app also ensures the command is present before continuing startup. The command is therefore available only after Termux bootstrap setup has completed.

## Command

```bash
install-apk "$HOME/path/to/app.apk"
```

The command invokes Android's `content call` utility to reach the app's private same-UID ContentProvider at `content://com.termux.apkinstall`. The provider starts the Java installation activity, which installs through Android's `PackageInstaller.Session` API.

## Installation flow

1. Bootstrap extraction completes (or an existing bootstrap is detected).
2. `TermuxInstaller` writes `$PREFIX/bin/install-apk` and sets mode `0700`.
3. The shell command validates the APK and calls the private provider.
4. `InstallApkActivity` checks the per-app "install unknown apps" permission on Android 8.0+.
5. The activity creates a `PackageInstaller.Session`, streams the APK into it, and commits the session.
6. `InstallApkStatusReceiver` handles the result and launches Android's pending user confirmation UI when requested.

The flow uses the Android `PackageInstaller` API directly. It does not invoke `am` or `pm`, does not require C++, and does not install a separate helper outside the bootstrap command path.

Android may require the user to enable "Allow from this source" for Termux and confirm the installation. This implementation does not bypass Android's user-consent or platform security requirements.

## Diagnostics

```bash
logcat -s TermuxApkInstall TermuxInstaller
```
