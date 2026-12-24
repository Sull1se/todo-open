[English](README.md)

# Todo

**Android v3.9.2** · [下载已签名 APK](https://github.com/Sull1se/todo-open/releases/download/v3.9.2/todo-open-release.apk) · [SHA-256 校验文件](https://github.com/Sull1se/todo-open/releases/download/v3.9.2/todo-open-release.apk.sha256) · [版本说明](https://github.com/Sull1se/todo-open/releases/tag/v3.9.2)

Todo 是一款在 Android 和浏览器上使用的本地待办应用。你可以按清单整理待办、插旗、拖动排序和设置提醒。默认的两个客户端都使用系统字体，各自保存数据，无需账号，不会自动跨设备同步。

## 打开网页版

将 [web/](web/) 作为静态网站根目录。如果已安装 Python 3，在仓库根目录运行以下命令。

```sh
python -m http.server 8000 --bind 127.0.0.1 --directory web
```

用新版浏览器打开[本地 Todo](http://127.0.0.1:8000/)。网页使用简体中文和 JavaScript 模块，请通过本机地址或 HTTPS 访问。

- 待办和保留 30 天的回收站存放在 IndexedDB 中。主题和默认清单偏好保存在浏览器本地存储中。
- 再次使用时请保持浏览器配置、主机名和端口一致。清除网站数据会删除待办和回收站内容。
- 提醒列表按北京时间（UTC+8）展示时间，不发送通知。

使用 Node.js 22 或更高版本运行 `node --test tests/storage.test.mjs` 可检查本地存储逻辑。

## Android 版

将 [android/](android/) 作为 Gradle 项目打开。应用使用 Kotlin、Jetpack Compose 和 Room，提供桌面小组件，支持 Android 7.0（API 24）及以上版本，编译所需的 SDK 为 37.1。

应用包名为 `io.github.sull1se.todo`。此版本独立安装，使用自己的数据库。可通过 JSON 导出和导入迁移兼容数据，选择覆盖已有清单前请先核对导入预览。仅导入未完成待办的未来本机提醒。

本机提醒需要通知权限，精确定时权限会影响提醒的准时性。应用排除了网络权限，并关闭了 Android 云备份。请另行保存导出的 JSON 文件。

### 已签名 APK

从同一条 [GitHub Release](https://github.com/Sull1se/todo-open/releases/latest) 下载 APK 和对应的校验文件，保存在同一目录，执行 `sha256sum -c todo-open-release.apk.sha256`。在 Windows PowerShell 中，可将 `(Get-FileHash .\todo-open-release.apk -Algorithm SHA256).Hash` 的结果与校验文件中的第一列进行比对。

使用 Android SDK Build Tools 执行 `apksigner verify --print-certs todo-open-release.apk` 可验证签名。本项目签名证书的 SHA-256 指纹为

```text
4fe6134ee3af5859df26aec027facec90e336ce3b194fcdbdae50137601bc18f
```

### 维护与发布

1. 在[应用配置](android/app/build.gradle.kts)中更新 `versionName` 并递增 `versionCode`，从 `main` 手动触发 [Android APK](https://github.com/Sull1se/todo-open/actions/workflows/android.yml)。构建任务会检查 APK 的字体、许可、包名和权限。
2. 独立签名任务使用仅对 `main` 开放的 `android-release` 环境。后续更新沿用同一把签名密钥。`ANDROID_KEYSTORE_BASE64` 保存只含一把私钥的 PKCS#12 文件的 Base64 编码，`ANDROID_KEYSTORE_PASSWORD` 保存其口令。请在 Git 之外保留可恢复的安全备份。派生仓库应使用自己的密钥，并更新[工作流](.github/workflows/android.yml)和两份 README 里的证书指纹。
3. 在 30 天内下载已签名的 `todo-open-release` 构建产物，按上文核对文件哈希和签名证书。在实际构建的提交上打 `v<versionName>` 标签，向 Release 上传 APK 和配套的 `.sha256` 文件，再更新两份 README 的下载链接。

## 字体与打包检查

Android 和网页只使用系统字体。在仓库根目录运行 `python tests/check_fonts.py` 检查源码。打包后运行 `python tests/check_fonts.py path/to/app.apk`，检查依赖或打包流程是否引入字体。

## 存储接口

[Android SnapshotStore](android/app/src/main/java/com/example/data/transfer/SnapshotStore.kt) 为 Android 备份定义了带版本校验的可选读写接口，未注册远端实现。[Web 存储模块](web/storage.mjs) 在浏览器本地完成快照读取、修改提交和回收站操作。两个接口的数据模型各自独立。

## 可选云服务模板

[cloud-template/](cloud-template/README.zh-CN.md) 提供独立的 Node.js 和 SQLite 服务及网页入口，包含通行密钥登录、设备配对、OAuth 授权的 MCP 工具、提醒投递和带版本校验的同步实现。Kotlin 网络客户端示例位于 Android 构建目录之外。

模板复用静态网页的界面资源和待办模型，数据单独存储，不会自动读取本地待办。外部推送和 OAuth 客户端均须显式配置。

## 许可

Todo 原创代码和本次分发中由 Sull1se 创作的 design-0 部分使用 [MIT 许可证](LICENSE)。其他组件的许可见[第三方声明](THIRD_PARTY_NOTICES.md)。Android 可在「应用设置 → 开源许可」中离线阅读，网页可从「设置 → 开源许可」查看。

运行 `python tests/check_licenses.py` 检查随附的许可文本。更新许可原文后，加上 `--write` 可重新生成两端的副本。发布前请核对 Android 实际解析的运行时依赖及其许可，确认最终清单没有网络权限，并对 APK 执行以下两项检查。

```sh
python tests/check_licenses.py path/to/app.apk
python tests/check_fonts.py path/to/app.apk
```
