# Android 构建、变体与签名

工具链与目标版本：JDK 17、`compileSdk 36`、`targetSdk 35`、`minSdk 26`。版本号仅在 `app/build.gradle.kts` 维护（`versionName = X.Y.Z`，`versionCode` 严格递增）。

| 变体 | 包名 | 用途 |
| --- | --- | --- |
| `release` | `com.a3322505a.guitarlearning` | 正式安装包，显示名“吉他练习” |
| `debug` | `com.a3322505a.guitarlearning.debug` | 本机调试，显示名“吉他练习·调试” |

Gradle 自动输出 `app/build/outputs/apk/release/GuitarPractice-<versionName>.apk`；未提供签名环境变量时自动带 `-unsigned` 后缀（仅用于本地/CI 编译检查）。

## 正式签名配置（本地与 CI 共用）

Gradle 读取 4 个环境变量：`ANDROID_KEYSTORE_PATH`、`ANDROID_KEYSTORE_PASSWORD`、`ANDROID_KEY_ALIAS`、`ANDROID_KEY_PASSWORD`。私钥与密码不得入库或打印到日志。

- 既有正式密钥文件：`001-release.p12`（alias：`guitar-release`）
- 证书 SHA-256 指纹：`43b7af607adb264fb2faa79437d91dbc7e1bea7d7ce92804965fe0f1c8daf320`
- 固定沿用既有证书，确保手机可直接覆盖升级。

## 本地构建与签名（离线应急）

日常全量单测、Lint 与正式签名打包统一交由 GitHub Actions 云端执行；仅离线应急时使用 Windows 本地脚本 `scripts/build-local.ps1`（自动探测本机 JDK 17 并附加低内存参数，切勿三合一捆跑）：

```powershell
# 定向单测 / 分步验证（离线应急）
./scripts/build-local.ps1 :app:testDebugUnitTest --tests "com.a3322505a.guitarlearning.<TestClass>"
./scripts/build-local.ps1 :app:lintDebug
./scripts/build-local.ps1 :app:assembleRelease

# 本地正式签名（需本机持有正式密钥文件）
./scripts/sign-local.ps1 -Keystore /private/001-release.p12 -PasswordFile /private/001-release.password
```

## GitHub Actions 自动全检与正式包直发

仓库 `Settings → Secrets and variables → Actions` 需配置以下 4 项 Repository secrets（可使用 `./scripts/setup-release-signing.ps1 -BackupZip <backup.zip>` 一次性写入）：

| Secret | 说明 |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | `001-release.p12` 的 Base64 |
| `ANDROID_KEYSTORE_PASSWORD` | 密钥库密码 |
| `ANDROID_KEY_ALIAS` | `guitar-release` |
| `ANDROID_KEY_PASSWORD` | 同一密钥密码 |

推送到 `main` 后，`.github/workflows/android.yml` 自动完成以下闭环：
1. `verify`：在云端 Linux 跑完 Python 曲包全量校验、Android 全量单元测试、Lint 与未签名 Release 检查；
2. `release`：自动恢复正式密钥、校验证书 SHA-256 指纹、签出 `GuitarPractice-<versionName>.apk`，同步上传 `official-release-apk` Artifact，并自动创建或原地刷新对应 `v<versionName>` 的 **GitHub Release 裸 `.apk`**（设为 `latest`）；
3. 手机固定访问 `https://github.com/a3322505a-sys/guitar-practice/releases/latest` 即可免解压一键下载覆盖安装；本地开发运行 `./scripts/ci-watch.ps1 -Wait` 可跟踪进度、失败时自动拉取失败步骤日志。
