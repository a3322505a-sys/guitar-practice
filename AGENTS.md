# Guitar Practice · Agent 快速接手指南

个人自用离线 Android 吉他练习 App（Kotlin / Jetpack Compose / AlphaTab 1.8.4）。坚持**简单、直接、好用、低维护成本**原则。

## 1. 仓库与源码速查

- **本地路径**：`C:\Users\b3322\Documents\Codex\projects\guitar-practice`
- **GitHub**：`https://github.com/a3322505a-sys/guitar-practice`（默认发布分支 `main`）
- **核心目录地图**：
  - `app/src/main/java/com/a3322505a/guitarlearning/`
    - `ui/`：`PracticeApp.kt`（练琴主舞台）、`PackageLibrary.kt`（曲库）、`SongLibrary.kt`（导入/管理）、`AppUiKit.kt`（共享组件）、`Style.kt` & `Theme*.kt`（主题）
    - `alphatab/`：`NativeScore.kt`（固定宿主）、`AlphaPlayback.kt`（播放/预备拍/循环/音量）、`AlphaScoreAdapter.kt`（谱面适配）
    - `assets/song/`：`SongReader.kt`（三文件解析）、`SongRepository.kt`（曲库事务）、`StrictJson.kt`（Schema 校验）
    - `music/` & `practice/`：乐理、谱面校验、段落编译、`PhraseSettings.kt`
  - `app/src/main/assets/song-packages/`：内置预装曲包（统一三文件 v2 `.gpractice`）
  - `app/src/main/assets/song-contract/`：App 运行时三份核心 Schema（`manifest-v2` / `score` / `practices`）
  - `scripts/`：`song-package.py`（制包）、`convert-song-packages-v2.py`（旧包转 v2）、`build-local.ps1`（本地构建）、`sign-local.ps1`（本地签名）
  - `docs/`：[构建与签名](docs/build-variants.md)、[曲包 v2 指南](docs/song-package-v2.md)、[来源与许可](docs/来源与许可.md)

## 2. 本机工具链与常用命令

- **JDK 17 / Android SDK**：位于 `C:\Users\b3322\Documents\Codex\projects\001\work\toolchain\`（`local.properties` 已配置 SDK；`scripts/build-local.ps1` 自动探测 JDK 17，避免命中系统默认 Java 9）。
- **Git**：`C:\Users\b3322\AppData\Local\Programs\MinGit\cmd\git.exe`（HTTPS + Windows 凭据管理器，走代理 `127.0.0.1:17891`）。
- **验证与构建**（`scripts/build-local.ps1` 已内置本机低内存保护：运行前检查可用内存，并默认附加 `--no-daemon --max-workers=2 --console=plain -Pkotlin.compiler.execution.strategy=in-process -PguitarTestMaxHeap=1536m`；**本地务必分步串行执行，避免将单测、Lint、Release 捆在同一条命令里并发叠峰**，内存吃紧时本机仅跑定向单测，全量验收交由 GitHub Actions CI）：
  ```powershell
  # 1. 曲包协议与预装包全量校验（轻量，优先跑）
  $env:PYTHONPATH = "scripts"; python -m unittest test_song_packages -v

  # 2. Android 定向单测（日常开发推荐）
  ./scripts/build-local.ps1 :app:testDebugUnitTest --tests "com.a3322505a.guitarlearning.<TestClass>"

  # 3. 如需本地全检，严格按步串行执行（切勿三合一捆跑）
  ./scripts/build-local.ps1 :app:testDebugUnitTest
  ./scripts/build-local.ps1 :app:lintDebug
  ./scripts/build-local.ps1 :app:assembleRelease

  # 制作新三文件 v2 曲包
  python scripts/song-package.py build --input <目录> --output <name>.gpractice
  ```

## 3. 核心基线（改前必看）

- **播放内核与舞台**：全应用共享单个 AlphaTab 1.8.4 原生宿主（`NativeScore` 固定挂载），音频与时间轴由其原生合成器与只读内置音源 `app/src/main/assets/sonivox.sf2` 驱动；保持上方可折叠指板、主体六线谱、底部四主控【BPM、播放/暂停、循环、节拍】及 20～240 BPM 速度体系。改动 UI 前先读 [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md)。
- **曲包协议**：正式曲包为 `.gpractice`（ZIP_DEFLATED，根目录平放 UTF-8 的 `manifest.json`、`score.json`、`practices.json`）；读取层向后兼容导入外部旧五文件包。保留 `SongReader`、`SongRepository`、Schema 与 `ScoreValidation`。
- **包名、版本与发包**：正式包固定 `com.a3322505a.guitarlearning`（显示名“吉他练习”）与既有证书 `001-release.p12`；debug 独立 `.debug`。版本仅在 `app/build.gradle.kts` 维护（`versionName = X.Y.Z`，`versionCode` 严格递增）。本地验证通过后直接推送 `main`，由 `.github/workflows/android.yml` 自动全检并签发正式 APK。

## 4. 交付与留痕

- 规范、脚本、构建配置或版本变更统一以新增条目追加到 [CHANGELOG.md](CHANGELOG.md)（只追加不覆盖）。
- 临时构建产物、日志、截图、调试 APK 与私钥不提交进 Git；未实际运行的测试或真机试弹如实标注。
