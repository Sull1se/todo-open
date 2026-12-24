[简体中文](README.zh-CN.md)

# Todo

Todo is a local task manager for Android and the web. Organize tasks into lists, flag important items, change their order and set reminders. Each client keeps its own data. Both default clients run without an account and use system fonts. They do not sync with one another.

## Open the web app

Serve [web/](web/) as the root of a static site. With Python 3 installed, run this command from the repository root.

```sh
python -m http.server 8000 --bind 127.0.0.1 --directory web
```

Open [Todo on localhost](http://127.0.0.1:8000/) in a recent browser. The interface is in Simplified Chinese. The app uses JavaScript modules and needs localhost or HTTPS.

- Tasks and the 30-day trash are stored in IndexedDB. Theme and default list preferences are stored in local storage.
- Use the same browser profile, host and port to see your data again. Clearing site data removes your tasks and trash.
- The reminders view shows times in Beijing time (UTC+8). It does not send notifications.

Run the storage tests with Node.js 22 or later using `node --test tests/storage.test.mjs`.

## Android

Open [android/](android/) as a Gradle project. The app uses Kotlin, Jetpack Compose, Room and a home screen widget. It supports Android 7.0 (API 24) and later. The compile SDK is 37.1.

The application ID is `io.github.sull1se.todo`. This edition installs separately and starts with its own database. Use JSON export and import to move compatible data. Review the import preview before choosing to replace existing lists. Only future phone reminders for unfinished tasks are imported.

Allow notifications for local reminders. Exact alarm access affects delivery timing. The app excludes network permissions and disables Android cloud backup. Keep a separate copy of your JSON export.

### Signed APK

Open [Android APK runs](https://github.com/Sull1se/todo-open/actions/workflows/android.yml), select a successful run and download the **todo-open-release** artifact. Extract the ZIP to get the APK, its SHA-256 checksum and the signing certificate report. GitHub retains the artifact for 30 days. The intermediate `unsigned-input` artifact is only for the signing job.

To verify the APK with Android SDK Build Tools, run `apksigner verify --print-certs todo-open-release.apk`. The signing certificate SHA-256 fingerprint for this project is

```text
4fe6134ee3af5859df26aec027facec90e336ce3b194fcdbdae50137601bc18f
```

Maintainers start [the workflow](.github/workflows/android.yml) manually on `main`. The build job checks the packaged fonts, notices, application ID and permissions. A separate job signs the APK using the `android-release` environment. Forks need their own signing key, certificate fingerprint and environment secrets. Use a base64-encoded, single-key PKCS#12 file for `ANDROID_KEYSTORE_BASE64` and its password for `ANDROID_KEYSTORE_PASSWORD`. Keep a secure backup outside Git.

## Fonts and packaging

The Android and web clients use system fonts only. Run `python tests/check_fonts.py` from the repository root to check the sources. After packaging, run `python tests/check_fonts.py path/to/app.apk` to check the archive for fonts introduced by dependencies or packaging.

## Storage interfaces

[Android SnapshotStore](android/app/src/main/java/com/example/data/transfer/SnapshotStore.kt) defines optional versioned reads and writes for Android backup data. No remote implementation is registered. The [web store](web/storage.mjs) implements snapshot, commit and trash operations locally. These interfaces use separate data models.

## Optional cloud template

[cloud-template/](cloud-template/README.md) contains a separate Node.js and SQLite service with its own web entry point. It demonstrates passkey sign-in, device pairing, MCP tools with OAuth, reminder delivery and versioned sync. It also includes a Kotlin HTTP client example outside the Android build.

The template shares UI assets and task models with the static web app. It has separate storage and never reads local tasks automatically. External delivery and OAuth clients require explicit configuration.

## License

The [MIT License](LICENSE) covers the original Todo code and Sull1se's original design-0 work included here. See [third-party notices](THIRD_PARTY_NOTICES.md) for other components. Open **Settings → Open source licenses** in Android or **设置 → 开源许可** on the web to read the notices.

Run `python tests/check_licenses.py` to check the bundled notices. Use `--write` to regenerate them after updating license texts. Before release, review the resolved Android runtime dependencies and their notices, check the final manifest for network permissions and run both checks on the APK.

```sh
python tests/check_licenses.py path/to/app.apk
python tests/check_fonts.py path/to/app.apk
```
