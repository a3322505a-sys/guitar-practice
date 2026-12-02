# Guitar Practice 开发维护规范

本项目为个人自用离线 Android 吉他练习工具，坚持**简单、直接、好用、低维护成本**原则。所有改动围绕实际练琴体验展开，避免过度抽象与无谓复杂度。

## 核心架构基线

- **单一练琴内核**：全应用共享单个 AlphaTab 1.8.4 原生宿主（`NativeScore` 固定挂载，不跨分支重建），音频与时间轴完全由其原生合成器驱动，使用内置 `app/src/main/assets/sonivox.sf2`（保持只读，不随常规改动修改）。
- **练琴舞台交互**：保持上方可折叠横置指板、主体六线谱、底部四主控【BPM、播放/暂停、循环、节拍】、重新开始、预备拍与光标同步微调；练习速度统一 20～240 BPM（读取优先级：段落已存值 > 曲包建议值 > 默认 60；超出引擎原生倍率范围时仅临时缩放 MIDI，不改写源谱）。
- **UI 一致性**：改动界面前先阅读 [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md)，复用语义主题色、Material Symbols 矢量图标与 `AppUiKit.kt` 共享组件。

## 曲包协议与制作

- **统一三文件 v2 协议**：正式曲包为 `.gpractice`（ZIP_DEFLATED 容器，根目录平放 UTF-8 的 `manifest.json`、`score.json`、`practices.json`）。App 读取层同时向后兼容导入外部旧五文件 v1 包（自动忽略旧审核元数据）。
- **校验体系**：保留 `SongReader`、`SongRepository`、三份核心 Schema（`manifest-v2`、`score`、`practices`）与 `ScoreValidation` 校验，保障数据安全、路径安全与乐理/节奏正确性。
- **制包与预装**：
  - 新制曲包：`python scripts/song-package.py build --input <目录> --output <name>.gpractice`
  - 旧包转 v2：`python scripts/convert-song-packages-v2.py <旧包目录> --output-dir <新包目录>`
  - 内置预装曲包固定置于 `app/src/main/assets/song-packages/`，同 `packageId` 按 `revision` 更新。

## 构建、版本与发布

- **包名与签名**：
  - `release`：`com.a3322505a.guitarlearning`（应用名“吉他练习”），固定沿用既有正式证书 `001-release.p12`（确保手机直接覆盖安装）。
  - `debug`：`com.a3322505a.guitarlearning.debug`（应用名“吉他练习·调试”）。
- **唯一版本源**：版本号仅在 `app/build.gradle.kts` 维护（`versionName = X.Y.Z`，`versionCode` 严格递增；日常修复升 PATCH）。
- **本地验证**：构建环境需 JDK 17 与 Android SDK（`local.properties` 已配置，`scripts/build-local.ps1` 自动探测本机 JDK 17）。详见 [docs/build-variants.md](docs/build-variants.md)。
- **发布流**：开始任务前先同步最新 `main`；本地跑通 Python 曲包测试及 Gradle `:app:testDebugUnitTest :app:lintDebug :app:assembleRelease` 后推送到 `main`，由 GitHub Actions（`.github/workflows/android.yml`）自动全检并签发正式 APK。仅在高风险大重构时临时切分支。

## 工程卫生与留痕

- **修改留痕**：规范、脚本、构建配置或版本变更统一以新增条目追加到 [CHANGELOG.md](CHANGELOG.md)，写明原因、改动与验证结果；只追加不覆盖历史记录。
- **仓库清洁**：临时构建产物、日志、截图、调试 APK 与私钥绝不提交进 Git；文档只保留当期有效内容，不堆放一次性施工单。
- **实事求是**：未实际执行的测试、构建或真机试弹，一律明确标注为未验证。
