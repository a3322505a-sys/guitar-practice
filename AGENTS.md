# Guitar Practice · AGENTS

个人自用离线 Android 吉他练习 App，曲包驱动内容、自由选段与 20–240 BPM 调速练习。

## 1. 项目定位与技术栈

- **定位**：离线单机吉他练习台（可折叠指板 + 六线谱 + 底部 BPM/播放/循环/节拍四主控），默认发布分支 `main`（`https://github.com/a3322505a-sys/guitar-practice`）。
- **技术栈**：Kotlin `2.2.20` · Jetpack Compose（BOM `2024.12.01`, Material 3）· AGP `8.10.1` · JDK 17（`compileSdk 36` / `targetSdk 35` / `minSdk 26`）。
- **引擎与音源**：`net.alphatab:alphaTab:1.8.4` + 内置只读音源 `app/src/main/assets/sonivox.sf2`。
- **工具链与测试**：Python 3（`scripts/song_package/requirements.txt`）；单测基于 JUnit 4 + Robolectric `4.14.1` + Compose UI Test。

## 2. 高频命令（云端 CI 优先，本机仅轻量/应急）

```powershell
# 安装曲包工具链 Python 依赖
python -m pip install -r scripts/song_package/requirements.txt

# 曲包协议与 25 个预装包全量校验（本机秒级，改曲包或脚本后必跑）
$env:PYTHONPATH = "scripts"; python -m unittest test_song_packages -v

# 制作三文件 v2 曲包（输出即 .gpractice，勿追加 .zip）
python scripts/song-package.py build --input <dir> --output <name>.gpractice

# 日常验证与正式发包（推送后交 GitHub Actions 全量单测 + Lint + 签名发布 Release APK）
git push origin main
./scripts/ci-watch.ps1 -Wait

# 离线应急：本机低内存单测 / Lint / Release（build-local.ps1 自动探 JDK 17 并注入 --no-daemon）
./scripts/build-local.ps1 :app:testDebugUnitTest --tests "com.a3322505a.guitarlearning.<TestClass>"
./scripts/build-local.ps1 :app:lintDebug
./scripts/build-local.ps1 :app:assembleRelease

# 离线应急：本地正式签名（需持有 001-release.p12）
./scripts/sign-local.ps1 -Keystore <path/001-release.p12> -PasswordFile <path>
```

## 3. 核心目录地图

- `app/src/main/java/com/a3322505a/guitarlearning/`
  - `MainActivity.kt`：单 Activity 入口与主题/权限挂载。
  - `ui/`：主舞台与双页曲库 UI（`PracticeApp.kt`、`PracticeStage.kt`、`PracticeTransport.kt`、`PackageLibrary.kt`、`SongLibrary.kt`、`Diagrams.kt`、`AppUiKit.kt`、`Style.kt`）。
  - `alphatab/`：AlphaTab 固定宿主、播放/预备拍/时间轴与谱面适配（`NativeScore.kt`、`AlphaPlayback.kt`、`AlphaScoreAdapter.kt`、`CountInPlan.kt`、`PracticeCursorHandler.kt`）。
  - `assets/song/`：三文件曲包读取、缓存事务与严格 Schema 校验（`SongReader.kt`、`SongRepository.kt`、`SongCodec.kt`、`StrictJson.kt`）。
  - `music/` & `practice/`：乐理、谱面校验、段落编译与练习偏好持久化（`music/score/ScoreValidation.kt`、`practice/Phrase.kt`、`practice/PhraseSettings.kt`）。
  - `audio/`：混音与播放状态抽象（`PlaybackMix.kt`、`PracticePlayback.kt`）。
- `app/src/main/assets/song-packages/`：25 个内置预装 v2 `.gpractice` 曲包（ASCII `kebab-case`）。
- `app/src/main/assets/song-contract/`：App 运行时三份核心 Schema（`manifest-v2.schema.json`、`score.schema.json`、`practices.schema.json`）。
- `scripts/`：制包 `song-package.py`、旧包迁移 `convert-song-packages-v2.py`、CI 盯梢 `ci-watch.ps1`、低内存构建 `build-local.ps1`、签名 `sign-local.ps1`。
- **按需文档**：`docs/DECISIONS.md`（决策与踩坑检索库）· `DESIGN_SYSTEM.md`（UI 语义色/组件/四底线）· `docs/song-package-v2.md`（v2 曲包与扩展协议）· `docs/build-variants.md`（变体/签名/CI 发包）· `CHANGELOG.md`（版本与规范留痕，只增不改）。

## 4. 全局禁忌与硬规范

- **包名、证书与版本**：`release` 固定 `com.a3322505a.guitarlearning` 与证书 `001-release.p12`（`debug` 独立 `.debug`）；版本号只在 `app/build.gradle.kts` 维护且 `versionCode` 严格递增；私钥/密码严禁入库或打进日志。
- **AlphaTab 单宿主**：全应用共享单个固定挂载的 `NativeScore`（AlphaTab 1.8.4）与 `sonivox.sf2`，严禁放进条件分支反复重建，保留 20–240 BPM 与底部四主控布局。
- **曲包协议兼容**：正式包根目录平放三文件（`ZIP_DEFLATED`），预装文件名仅用 ASCII `kebab-case`；新扩展一律挂入既有 `extensions` 字典，严禁破坏旧版 Schema 顶层字段；改内置曲包必须递增 `revision`；保留旧五文件导入兼容。
- **UI 底线**：改 UI 前必读 `DESIGN_SYSTEM.md`（语义色、Material Symbols 矢量图标、顶栏与段落栏物理隔离、复用 `AppUiKit.kt`）。
- **16 GB 本机护栏**：严禁本机三合一捆跑 `:app:testDebugUnitTest :app:lintDebug :app:assembleRelease`；全检优先推 `main` 交 GitHub Actions；临时产物/日志/截图/APK 禁入 Git。

## 5. AI 协作与文档维护协议

- **改前必检**：动手改核心逻辑、曲包协议、AlphaTab 适配或重构前，必须先用关键词 `grep` 检索 `docs/DECISIONS.md`，避免重踩老坑或误删防坑补丁。
- **改后沉淀**：完成重大架构调整、反直觉设计或复杂 Bug 修复后，必须向 `docs/DECISIONS.md` 追加一条固定格式记录（严格 ≤ 150 字，按 `DEC` / `FIX` / `RULE` 递增编号）。
- **防脱节同步**：改代码导致文档路径、命令或约束失效时，必须在同一变更中同步更新或删除过时描述，严禁文档与代码脱节；版本/规范/脚本/构建变更同步只增不改追加到 `CHANGELOG.md`。
