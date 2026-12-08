# Shell APK installation API

Termux exposes a private, same-UID Android ContentProvider bridge for shell commands. The shell command uses Android's `content call` utility to invoke the provider; the provider opens the Java installation activity, which installs through the Android `PackageInstaller` session API.

## Command

```bash
install-apk "$HOME/path/to/app.apk"
```

The command validates the APK path and calls:

```bash
content call --uri content://com.termux.apkinstall --method install --arg "/absolute/path/app.apk"
```

Termux shell processes run with the Termux app UID, so the provider is declared `exported=false`. Other applications cannot use this provider as an installation endpoint.

## Installation flow

1. The shell script validates the APK and invokes the private provider.
2. The provider starts `InstallApkActivity` inside the Termux app process.
3. The activity checks the per-app "install unknown apps" permission on Android 8.0+.
4. The activity creates a `PackageInstaller.Session`, streams the APK into it, and commits the session.
5. `InstallApkStatusReceiver` handles the result and launches Android's pending user confirmation UI when requested.

The flow uses the Android `PackageInstaller` API directly. It does not invoke `am` or `pm`, does not require C++, and does not install a native executable into `$PREFIX/bin`.

Android may require the user to enable "Allow from this source" for Termux and confirm the installation. This implementation does not bypass Android's user-consent or platform security requirements.

## Local command installation

Copy `scripts/install-apk` to a directory already present in the user's PATH, such as `$HOME/termux-bin/install-apk`. Do not copy it to `$PREFIX/bin` unless that is explicitly desired.

## Diagnostics

```bash
logcat -s TermuxApkInstall
```
