# 项目决策与踩坑录 (DECISIONS)

按需使用 `grep` 按编号（`[DEC-NNN]` 架构决策 / `[FIX-NNN]` Bug 根因防复发 / `[RULE-NNN]` 核心业务硬约束）或 `Tags` 关键词检索。
新增条目必须严格遵循单条模板且每条不超过 150 字，严禁写流水账。

## 架构与设计决策 (DEC)

### [DEC-001] 单一固定 AlphaTab 宿主
- **Tags**: `alphatab`, `NativeScore`, `sonivox`
- **原因**: 多实例或条件分支重建 `AndroidView` 会丢状态、卡顿并割裂时钟。
- **结论**: 全局固定挂载单个 `NativeScore`（AlphaTab 1.8.4）与 `sonivox.sf2`，禁移入条件分支。
- **关联文件**: `app/src/main/java/com/a3322505a/guitarlearning/alphatab/NativeScore.kt`, `app/src/main/java/com/a3322505a/guitarlearning/alphatab/AlphaPlayback.kt`

### [DEC-002] 云端 CI 优先与低内存护栏
- **Tags**: `ci`, `gradle`, `oom`, `build-local`
- **原因**: 16GB 本机三合一跑全检时三 JVM 叠峰 6–7GB 易换页 OOM。
- **结论**: 全检与发包交 GitHub Actions + `ci-watch.ps1`；本机仅应急分步经 `build-local.ps1` 跑。
- **关联文件**: `.github/workflows/android.yml`, `scripts/build-local.ps1`, `scripts/ci-watch.ps1`, `gradle.properties`

### [DEC-003] 曲库轻量读头与按需编译
- **Tags**: `performance`, `SongReader`, `SongRepository`
- **原因**: 25 首预装包冷启动全解压与双遍校验导致启动慢。
- **结论**: 检查走 `readManifestHeader()`，验哈希后 `readStored()` 仅编译单段，种包收尾单次 `reload()`。
- **关联文件**: `app/src/main/java/com/a3322505a/guitarlearning/assets/song/SongReader.kt`, `app/src/main/java/com/a3322505a/guitarlearning/assets/song/SongRepository.kt`, `app/src/main/java/com/a3322505a/guitarlearning/assets/song/StrictJson.kt`

### [DEC-004] 首页双页与每日必练本地优先
- **Tags**: `ui`, `PackageLibrary`, `PhraseSettings`
- **原因**: 基本功混排摩擦大，且需区分“未设必练”与“主动清空”。
- **结论**: 首页分「练习/曲目」默认落「练习」；`PhraseSettingsStore` 区分未初始化与清空，本地覆写优先于 `practice.tier`。
- **关联文件**: `app/src/main/java/com/a3322505a/guitarlearning/ui/PackageLibrary.kt`, `app/src/main/java/com/a3322505a/guitarlearning/practice/PhraseSettings.kt`

### [DEC-005] 预备拍三态与 0 拍原生无缝循环
- **Tags**: `count-in`, `loop`, `AlphaPlayback`, `CountInPlan`
- **原因**: 每轮停机重打预备拍会打断短循环律动；0 拍模式改拍号又会破坏节拍器重音。
- **结论**: `CountInMode` 设 `4拍/2拍/0拍无缝`；`NONE` 保留原拍号并启用 AlphaTab 原生 `isLooping=true` 与光标跨界跟播，4/2 拍走停机倒数。
- **关联文件**: `app/src/main/java/com/a3322505a/guitarlearning/alphatab/CountInPlan.kt`, `app/src/main/java/com/a3322505a/guitarlearning/alphatab/AlphaPlayback.kt`, `app/src/main/java/com/a3322505a/guitarlearning/alphatab/AlphaScoreAdapter.kt`

## Bug 根因与防复发 (FIX)

### [FIX-001] 横屏光标布局直同步
- **Tags**: `cursor`, `landscape`, `NativeScore`
- **原因**: Compose 固定尺寸吞掉 `requestLayout()` 致光标停滞。
- **结论**: 视口与光标变更后直接 `measure/layout + invalidate`，禁仅用 `requestLayout()`。
- **关联文件**: `app/src/main/java/com/a3322505a/guitarlearning/alphatab/NativeScore.kt`, `app/src/main/java/com/a3322505a/guitarlearning/alphatab/PracticeCursorHandler.kt`

### [FIX-002] 保留单 Lambda 构造重载
- **Tags**: `cursor`, `kotlin`, `overload`
- **原因**: 给主构造加带默认值第二个 lambda 会破坏单参调用重载兼容。
- **结论**: 保留次构造 `constructor(scrollToStart: () -> Unit) : this(scrollToStart, {})`，勿删。
- **关联文件**: `app/src/main/java/com/a3322505a/guitarlearning/alphatab/PracticeCursorHandler.kt`

### [FIX-003] Fling 恢复与隔离跟播重绘
- **Tags**: `scroll`, `fling`, `NativeScore`
- **原因**: 急滑可能命中回收位图，复用 `touchGate.dragged` 会误把跟播判为拖拽。
- **结论**: 设独立 `userScrollInProgress`，仅用户拖滑或恢复窗口后 `settledRedraw`，跟播轻同步。
- **关联文件**: `app/src/main/java/com/a3322505a/guitarlearning/alphatab/NativeScore.kt`

### [FIX-004] 极短分母拍号预备拍折算
- **Tags**: `count-in`, `meter`, `CountInPlan`
- **原因**: `9/32` 类空白小节按原分母打预备拍会 1 秒内连打导致入拍错乱。
- **结论**: `CountInPlan.effectiveMeter()` 将分母 `>= 16` 折为 4/4，并在 `adaptMidi()` 同步改拍号事件。
- **关联文件**: `app/src/main/java/com/a3322505a/guitarlearning/alphatab/CountInPlan.kt`, `app/src/main/java/com/a3322505a/guitarlearning/alphatab/AlphaScoreAdapter.kt`

### [FIX-005] 切段 BPM 优先级与循环解耦
- **Tags**: `bpm`, `section`, `PracticeApp`
- **原因**: 同曲切段跨段继承 BPM 会覆盖目标段落的建议练习速度。
- **结论**: 仅按 `saved → practice → default` 取 BPM（只同包继承循环），`suggestedBpm` 仅校验 `> 0`。
- **关联文件**: `app/src/main/java/com/a3322505a/guitarlearning/ui/PracticeApp.kt`, `app/src/main/java/com/a3322505a/guitarlearning/practice/Phrase.kt`

### [FIX-006] 空弦滑音动画按端点线性插值
- **Tags**: `fretboard`, `slide`, `Diagrams`
- **原因**: 空弦区与品格区分离后，按 `fret < 1` 特判会导致滑音点与端点错位。
- **结论**: 滑音动画统一按起点、终点与品格跨度 `span` 线性插值，确保圆点落于显示端点间。
- **关联文件**: `app/src/main/java/com/a3322505a/guitarlearning/ui/Diagrams.kt`

### [FIX-007] 签名 Secret 禁走 PS 管道
- **Tags**: `signing`, `powershell`, `secrets`
- **原因**: `value | gh secret set` 附带换行或改编码致解密失败。
- **结论**: 写 Secrets 用 `ProcessStartInfo.StandardInput.Write()` 直传字节，禁走管道。
- **关联文件**: `scripts/setup-release-signing.ps1`

## 数据与业务硬约束 (RULE)

### [RULE-001] 三文件 v2 容器与 ASCII 命名
- **Tags**: `song-package`, `gpractice`, `ascii`
- **原因**: 嵌套目录、旧审核字段或非 ASCII 资源名致打包与读取失败。
- **结论**: `.gpractice` 为 `ZIP_DEFLATED` 根目录三文件，预装用 ASCII `kebab-case`，兼容旧五文件。
- **关联文件**: `docs/song-package-v2.md`, `app/src/main/java/com/a3322505a/guitarlearning/assets/song/SongReader.kt`, `scripts/song-package.py`

### [RULE-002] 新扩展挂入 `extensions`
- **Tags**: `song-package`, `extensions`, `schema`
- **原因**: Schema 加顶层字段会破坏旧版严格校验。
- **结论**: 扩展挂 `extensions`（`mute-main-track`/`library.category`/`practice.tier`），缺省保留回退。
- **关联文件**: `app/src/main/java/com/a3322505a/guitarlearning/assets/song/SongCodec.kt`, `app/src/main/assets/song-contract/practices.schema.json`, `docs/song-package-v2.md`

### [RULE-003] 正式包名、证书与版本单点维护
- **Tags**: `release`, `signing`, `version`
- **原因**: 换包名、证书或 `versionCode` 未增会阻断覆盖升级。
- **结论**: 固定 `com.a3322505a.guitarlearning` 与 `001-release.p12`，在 `build.gradle.kts` 增版本。
- **关联文件**: `app/build.gradle.kts`, `.github/workflows/android.yml`, `docs/build-variants.md`

### [RULE-004] Capo 口径、阶梯变速与技巧校验
- **Tags**: `capo`, `chord`, `harmonic`, `bend`
- **原因**: Capo 口径混淆、渐变速度、重复越界推弦或泛音 MIDI 错误会报错。
- **结论**: Capo 按相对把位记谱；渐变速拆阶梯；推弦采样严格递增不越界；泛音/死音按含 Capo 实音校验。
- **关联文件**: `app/src/main/java/com/a3322505a/guitarlearning/music/score/ScoreValidation.kt`, `scripts/song_package/protocol.py`, `scripts/song_package/adapters.py`

### [RULE-005] 改内置曲包必须递增 `revision`
- **Tags**: `song-package`, `revision`, `upgrade`
- **原因**: 覆盖安装靠 `revision` 刷新旧缓存，不增则停在旧谱。
- **结论**: 改预装包必增 `manifest.json` 的 `revision` 并跑 `test_song_packages`。
- **关联文件**: `app/src/main/java/com/a3322505a/guitarlearning/assets/song/SongRepository.kt`, `scripts/test_song_packages.py`
