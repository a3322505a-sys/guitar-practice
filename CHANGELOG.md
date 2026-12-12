# 变更与调整日志 (CHANGELOG)

本文件作为独立工程留痕专档，记录本项目的规范调整、架构清理、构建配置变更与版本迭代。所有历史记录只追加、不覆盖。

---

## 2026-12-12 · 预备拍三态切换（含 0 拍无缝循环）与两套练习曲包扩充（v1.4.22）

### 调整原因
1. 现有循环模式在每遍结束后都会停机并重打 2/4 拍预备拍，练习 4 小节短循环分解和弦或切分扫弦时会出现明显停顿感，缺少零停顿无缝连弹选项。
2. 新制作的日摇清音和弦循环（《雨上がり》前奏与《おはようオーパーツ》主歌/副歌）按分解与扫弦分别归入既有练习包后，同步合入 App 预装曲库便于覆盖升级即用。

### 具体改动
1. **顶栏与弹窗预备拍升级为三态（`CountInPlan.kt`、`AlphaScoreAdapter.kt`、`AlphaPlayback.kt`、`PracticeTransport.kt`）**：
   - `CountInMode` 新增第三档 `NONE`（`0拍无缝`，`prefValue = "0"`），顶栏按钮支持 `预备4拍 → 预备2拍 → 0拍无缝` 一键循环切换，`VolumeSheet` 同步提供三档并排选择与说明。
   - 处于 `0拍无缝` 时跳过首次倒数、`AlphaScoreAdapter.adaptMidi()` 保持曲目原拍号以维持正式节拍器强弱拍准确，`AlphaPlayback` 启用 AlphaTab 原生 `isLooping = true` 并恢复 `CursorDisplayClock` 跨边界平滑跟播，实现循环首尾零停顿连播；支持播放中动态开/关循环与模式热切。
2. **同步 2 套内置练习曲包升级（总数保持 25 包）**：
   - `jpop-chords.gpractice`（rev 3 → 4，36 小节 / 7 段）：保留原有 5 段抒情分解，新增 `06 · 雨上がり` 前奏 1–4 弦分解（172 BPM）与 `07 · おはようオーパーツ` 主歌 16 音留白分解（123 BPM），补齐 7 套新指法图与 8 处和弦标注。
   - `04-rhythm-strumming-muting.gpractice`（rev 1 → 2，28 小节 / 7 段）：新增 `07 · 实战切分轻扫｜《おはようオーパーツ》副歌`（123 BPM，新增 `G` 和弦指法并复用既有指法）。
3. **单测、决策沉淀与版本**：
   - 扩充 `NativeCountInTest`、`StageTransportTest`、`UnifiedStageRenderTest` 与 `BundledSongsTest` 覆盖 `NONE` 无缝循环状态机、三态 UI 持久化及两包修订断言；在 `docs/DECISIONS.md` 追加 `[DEC-005]`；版本递增至 `versionCode = 132`、`versionName = "1.4.22"`。

### 预期效果
- 点击舞台顶栏预备拍按钮切至「0拍无缝」并开启循环后，短分解和弦与扫弦练习可首尾零停顿连续弹奏；切回 2 拍或 4 拍即可恢复每轮倒数。
- 覆盖安装 v1.4.22 APK 后，「练习」页自动升级两套曲包至最新 7 段内容。

---

## 2026-12-08 · 重构 AI 友好型轻量文档体系（AGENTS.md + docs/DECISIONS.md）

### 调整原因
随着项目迭代至 v1.4.21，架构决策、AlphaTab 坑点、曲包兼容约束与本机低内存构建经验分散在多篇长文与历史提交中，新会话接手容易遗漏细节或撑爆上下文。

### 具体改动
1. **重写根目录 `AGENTS.md`**：压缩为 150 行以内的 5 段式唯一入口地图（定位与技术栈、高频命令、核心目录地图、全局禁忌与硬规范、AI 协作与文档维护协议），明确改前 `grep docs/DECISIONS.md`、改后追加及防脱节同步机制。
2. **新建 `docs/DECISIONS.md`**：按固定模板沉淀 16 条检索级记录（`DEC-001`~`DEC-004`、`FIX-001`~`FIX-007`、`RULE-001`~`RULE-005`），涵盖 AlphaTab 单宿主、16GB CI 优先护栏、曲库冷启动优化、横屏光标布局同步、极端拍号折算、曲包 `extensions`/`revision` 兼容与签名秘密直传约束。
3. **同步索引**：在 `README.md` 与 `docs/README.md` 补充 `docs/DECISIONS.md` 入口链接。

### 预期效果
- AI Agent 仅读取 `AGENTS.md` 即可掌握全局地图与硬约束，并按需 `grep` 检索 `docs/DECISIONS.md`，避免重踩老坑且不膨胀上下文。

---

## 2026-12-08 · 舞台顶栏预备拍一键切换与 2 首内置曲包升级（v1.4.21）

### 调整原因
1. 预备拍「4 拍 / 2 拍」切换入口原先仅藏在右上角「音量与预备拍」弹窗内部，练琴时不易直接发现与快速切换，选项文案也未直观标明整小节与半小节区别。
2. 昨天已完成重构与调音的 `D调卡农（中高音版）`（rev 4）与 `回る空うさぎ`（rev 6）尚留在工作区未合入内置曲包发版。

### 具体改动
1. **舞台顶栏预备拍快捷入口与直观文案（`CountInPlan.kt`、`PracticeStage.kt`、`PracticeApp.kt`、`PracticeTransport.kt`）**：
   - `CountInMode` 新增 `shortLabel`（`预备4拍` / `预备2拍`）、`optionLabel`（`4 拍 · 整小节` / `2 拍 · 半小节`）与 `toggled()` 辅助方法，保持既有偏好键值与双状态不变。
   - 练琴舞台顶栏 `PackageStageTopBar` 在音量按钮左侧新增紧凑切换按钮（`count-in-toggle`），无需进弹窗即可一键切换 4 拍 / 2 拍并即时持久化，同时更新音量按钮无障碍描述为「音量与预备拍」。
   - `VolumeSheet` 按钮与说明文案同步标明整小节（哒哒哒哒）与半小节（哒哒）区别，并与顶栏共用 `PracticeApp.updateCountInMode()` 状态同步。
2. **合入 2 首内置曲包升级**：
   - `canon-drop-d.gpractice`（rev 3 → 4）：切回标准调弦（E A D G B E）与 1–4 弦中高音编配，清理 5/6 弦低音伴奏并更新 7 套和弦图。
   - `mawaru-sora-usagi.gpractice`（rev 5 → 6）：移除 `playback.mute-main-track` 主音静音开关恢复一/二轨正常发声，适度压低 `bass` 轨力度。
3. **单测与版本**：
   - 扩充 `StageTransportTest`、`UnifiedStageRenderTest`（覆盖播放中顶栏一键切换持久化与弹窗联动）及 `BundledSongsTest`（校验卡农标准调弦与 `回る空うさぎ` 解除静音）；版本递增至 `versionCode = 131`、`versionName = "1.4.21"`。

### 预期效果
- 在练琴界面顶栏一眼可见当前预备拍模式（`预备4拍` / `预备2拍`），点击即可随时切换，音量弹窗与顶栏状态实时同步。
- 安装 v1.4.21 APK 后内置 25 个曲包全部同步至最新修订。

---

## 2026-12-07 · 《单相思》改 Capo 4 省力指型并预装 5 套基础专项练习包（v1.4.20）

### 调整原因
1. 《单相思（カタオモイ）》原谱全曲最低音恰好位于 4 品且 4 品横按密集，改为 Capo 4 相对品位（A 调开放指型）可在保持原调 Db 发声完全不变的前提下大幅降低横按负担。
2. 新制作的 5 套基础专项练习包（`01`～`05`）此前仅存网盘，合入预装曲库后新旧机覆盖安装即可直接使用。

### 具体改动
1. **`kataomoi.gpractice` 升级为 Capo 4 省力版（rev 4 → 5）**：
   - `track.capo` 设为 `4`，全曲可弹音符品格统一减 4（实际发声 MIDI 保持原调 Db 大调不变）；`m5` 死音按 `openStringMidi + capo` 同步校准。
   - 移除 `m8/m12/m29/m31/m33` 原 4 弦 4 品（现 4 弦空弦）上的 5 处上行滑入标记，改为正常拨响空弦；其余把位滑入保留。
   - 按仓库 Capo 相对指型规范同步更新 17 套和弦指法与 55 处和弦标注为 A 调相对把位指型（`Asus2`、`E`、`Dmaj7`、`F#m11`、`Bm7`、`E7sus4` 等），并释放空弦指法编号。
2. **预装 5 套基础专项练习包（预装曲库 20 → 25 包）**：
   - 新增预装 `01-fretboard-navigation.gpractice`、`02-chord-families-transitions.gpractice`、`03-legato-hammer-pull-slide.gpractice`、`04-rhythm-strumming-muting.gpractice`、`05-fingerstyle-foundations.gpractice`（均带 `library.category: "teaching"`，归入「练习」页）。
3. **单测与版本**：
   - 同步更新 `BundledSongsTest`（25 包总数、5 套基础包 ID 与《单相思》Capo 4 校验）与 `PackageLibraryTest`（16 首曲目 + 9 套教学包分类断言）；版本号递增至 `versionCode = 130`、`versionName = "1.4.20"`。

### 预期效果
- 《单相思》变调夹夹 4 品即可免大横按原调演奏，旧机升级无缝覆盖到 rev 5。
- 安装新版 APK 后「练习」页直接内置全部 5 套基础专项练习包，无需再逐个从网盘导入。

---

## 2026-12-06 · 曲库加载提速、极短拍号预备拍兜底、横屏光标修复与深木指板图标（v1.4.19）

### 调整原因
1. 预装曲包扩充至 20 首且 v1.4.18 引入 `practiceTier` 兼容回退后，每次冷启动会重复对预装与已装曲包执行约 40 次全量解压、双遍 Schema 校验与全练习编译；导入新包与点开单曲也存在重复全量校验与全包练习编译，导致启动与载入耗时明显拉长。
2. 《Imprisoned XII》第 1 小节包含原 GP 谱遗留的 `9/32` 空白对齐小节，直接按分母打预备拍会导致 0.64 秒内连打 9 下；同类极短分母拍号缺少通用兜底。
3. 横屏/平板固定尺寸 `AndroidView` 下，AlphaTab 光标层仅依赖 `LayoutParams + requestLayout()`，易被 Compose 吞掉或因 `cursorWrapper` 未同步尺寸导致开播时橙色光标停滞，直至展开/收起指板触发外层尺寸变化才恢复。
4. 原青绿渐变拨片图标配色与通用感偏重，替换为更具器乐实体质感的深木指板设计。

### 具体改动
1. **曲库启动、导入与选曲全链路提速（`StrictJson.kt`、`SongReader.kt`、`SongRepository.kt`）**：
   - `SongSchema` 缓存已编译 `Regex`，避免校验时重复构造正则表达式对象。
   - `SongReader` 新增轻量 `readManifestHeader()`（仅解压 `manifest.json`）与已验真包单曲快读路径 `readStored()`。
   - `SongRepository` 预装检查与老版 `catalogue.json` 缺失字段回退改用 `readManifestHeader()`；首次批量种包仅在收尾执行一次 `reload()`；`commit()` 校验 staging 字节 SHA-256 一致后复用 `prepare()` 已验模型，免二次全量校验；`resolve()` 校验 SHA-256 后仅编译所选单段练习，并将已编译缓存上限提升至 8。
2. **极短拍号预备拍通用兜底 & 清理《Imprisoned XII》空白首小节（`CountInPlan.kt`、`AlphaScoreAdapter.kt`、`imprisoned-xii.gpractice`）**：
   - `CountInPlan.effectiveMeter()` 将 `denominator >= 16` 的极短拍号统一折算为 4/4 四分拍预备拍，并在 `AlphaScoreAdapter.adaptMidi()` 同步改写 `TimeSignatureEvent.denominatorIndex`。
   - 清理 `imprisoned-xii.gpractice` 第 1 小节 `9/32` 纯空白对齐小节，修订号升至 rev 5，直接从 `5/4` 正文开弹。
3. **横屏/平板光标布局直同步（`NativeScore.kt`、`PracticeCursorHandler.kt`、`AlphaPlayback.kt`）**：
   - `PracticeScoreHost` 新增 `notifyCursorMoved()` / `applyCursorLayout()`，在 `refreshViewport()` 与每次光标位置变更后直接对齐 `cursorWrapper` 尺寸并按最新 `LayoutParams` 局部 `measure/layout + invalidate` 光标视图，不再依赖 `requestLayout()` 穿透 Compose。
4. **全新深木指板自适应图标（`res/drawable/ic_launcher_*.xml`）**：
   - 替换为深胡桃木/炭黑底 + 象牙琴枕 + 4 根渐粗琴弦 + 朱砂橘高亮主音指位点，同步重绘无重叠单色层。
5. **单测与版本**：
   - 补齐 `NativeCountInTest`（极短拍号折算与 `Imprisoned XII` 首小节校验）与 `NativeScoreInputTest`（无外层重排时光标同步布局测试）；版本递增至 `versionCode = 129`、`versionName = "1.4.19"`。

### 预期效果
- 冷启动载入曲库、导入新曲包与切换单曲显著提速，老版本升级用户无需重建曲库即可生效。
- 任意含极短分母拍号的曲谱均可正常打四分拍预备拍，《Imprisoned XII》直接从 `5/4` 正式小节进入。
- 横屏/平板开播即顺滑走动橙色光标，无需切换指板触发重排。

---

## 2026-12-06 · 首页「练习 / 曲目」双页模式、每日必练分层与全新自适应图标（v1.4.18）

### 调整原因
1. 曲库原先将基本功练习与普通曲目混排在单一列表中，打开 App 后需要手动筛选，难以低摩擦进入日常热身与基本功训练；需要以无压力、非强制的方式突出「每日必练」与「加练」的视觉主次。
2. 原启动图标（`ic_guitar.xml`）仅为简化网格矢量图，缺乏 Android Adaptive Icon 安全区与 Android 13+ 单色主题适配，辨识度与精致度不足。

### 具体改动
1. **首页双页「练习 / 曲目」解耦（`PackageLibrary.kt`、`PracticeApp.kt`）**：
   - 顶栏下方通过 `SecondaryBar(listOf("练习", "曲目"))` 与 `HorizontalPager` 双向联动，默认落在第 0 页「练习」，左滑或点击 Tab 进入「曲目」，避免与 Android 左边缘系统返回冲突；从练琴舞台返回时记忆当前分页，导入新曲包自动定位到所属页并展开。
   - 「练习」页以无压力非强制形式区分 **每日必练（大卡片、`surfaceSelected` + 左侧 `4.dp` `primary` 强调条 + 快捷「继续/开练」按钮）** 与 **加练（紧凑小卡片、`surfaceLow`）**，支持右侧菜单一键互转；「曲目」页保留搜索框、精简继续横幅、收藏独立热区、`全部 / 最近 / 收藏` 筛选及「加入/移出每日必练」菜单。
2. **可选曲包分层字段与本地持久化（`SongCodec.kt`、`SongReader.kt`、`SongRepository.kt`、`PhraseSettings.kt`）**：
   - 新增可选 `extensions["practice.tier"]`（`"daily"` / `"extra"`）解析与老版 `catalogue.json` 无损兼容回退。
   - `PhraseSettingsStore` 新增每日必练本地覆盖集合，精确区分「未初始化」与「主动清空」，本地设置优先级始终高于曲包默认。
3. **全新 Android Adaptive Icon（`AndroidManifest.xml`、`res/mipmap-anydpi-v26/`、`res/drawable/ic_launcher_*.xml`）**：
   - 替换旧 `ic_guitar.xml`，升级为 `108dp` 标准自适应前景/背景/单色层（青绿渐变底 + 暖象牙吉他拨片 + 音孔琴弦 + 暖橙高亮音点），严守 `66dp` 安全圆并支持 Android 13+ 动态单色取色。
4. **单测补全与版本递增**：
   - 扩充 `PhraseSettingsTest`、`PackageLibraryTest` 与 `UnifiedStageRenderTest` 覆盖默认分页、大小卡高度对比、切换持久化、老缓存兼容与双页 `testTag` 互斥；`app/build.gradle.kts` 递增为 `versionCode = 128`、`versionName = "1.4.18"`。

### 预期效果
- 打开 App 默认直达「练习」页，每日必练与加练主次一目了然且零打卡焦虑；横滑或点 Tab 随时切换普通曲目。
- 桌面启动图标全面升级为现代极简自适应吉他拨片风格，兼容各类桌面遮罩与 Android 13+ 主题图标。

---

## 2026-12-06 · 10 首预装曲包升级与高确定性和弦/指法图批量补齐（v1.4.17）

### 调整原因
1. 曲库中多首主推歌曲此前仅有六线谱音符，缺少 `score.harmonies` 和弦名或 `score.voicings` 和弦指法图，练琴时顶部和弦栏与和弦词典无法发挥辅助作用；同时 2026-12-04 整理的 `嘘月`、`回る空うさぎ`、`Imprisoned XII` 升级及 `adapters.py` GP 和弦提取能力尚未合入主线发版。
2. 变调夹曲目统一明确采用「相对 Capo 记谱把位指型名」口径，并与 App `AlphaScoreAdapter` 精准拍点对齐及多轨 `voicing.trackId` 过滤规则保持一致。

### 具体改动
1. **批量补齐 7 首高确定性曲包和弦名与指法图（零改动原谱音符，全部递增 `revision`）**：
   - **P0 半成品收尾（3 首）**：
     - `shayou.gpractice`（rev 7 → 8）：保留原 16 套把位指法并为 `easy-guitar` 克隆 12 套同形指法（词典去重 16 卡），补齐双轨 121 处干净标准和弦名。
     - `kataomoi.gpractice`（rev 3 → 4）：提取源 GP `DiagramCollection` 9 张指法并按实谱补全 Solo/中段/桥段至 17 套指法、55 处全曲和弦标注（`Gb7M` 规范为 `Gbmaj7`）。
     - `himawari.gpractice`（rev 4 → 5）：按实际高低把位补全双轨 30 套指法（词典去重 16 卡）与 182 处双轨和弦标注，全部 8 项练习均命中。
   - **P1 明确和弦曲（4 首）**：
     - `canon-drop-d.gpractice`（rev 2 → 3）：按 Drop D 调弦补全 7 套指法与 114 处和弦标注。
     - `111511.gpractice`（rev 3 → 4）：按相对 Capo 2 把位补全 16 套指法与 78 处和弦标注。
     - `taiyou.gpractice`（rev 3 → 4）：按相对 Capo 2 把位补全 9 套指法与 61 处和弦标注（纯单音段不臆造）。
     - `tada-kimi-ni-hare.gpractice`（rev 2 → 3）：依据 GP7/8 两轨源谱补全 21 套指法（含 m98 升半音转调段）与 219 处和弦标注。
2. **合入 2026-12-04 曲包升级与 GP 导入增强**：
   - `usotsuki.gpractice`（rev 6 → 7）：由原版 GP 重建 98 小节完整 `Lead Guitar` 时间轴与 8 项练习。
   - `mawaru-sora-usagi.gpractice`（rev 4 → 5）：新增 5 项二轨（`harmony`）高把位 Riff 与双音练习（共 10 项）。
   - `imprisoned-xii.gpractice`（rev 2 → 4）：从原版 GP 补齐 21 套指法与 86 处和弦标注，并补齐 `Fmaj7`（`v-16`）缺失的左手指法以满足严格指法校验。
   - `scripts/song_package/adapters.py`：新增 GP7/8 `DiagramCollection` 与 `Beat/Chord` 自动提取及 `7M → maj7` 规范化。
3. **版本递增与进度留存**：
   - `app/build.gradle.kts` 递增为 `versionCode = 127`、`versionName = "1.4.17"`。
   - 同步勾选并纳入 `待标注.md`，便于后续按需推进剩余 8 首（P1 双音 Riff 2 首 + P2 主音/指弹 6 首）。

### 预期效果
- 预装曲库中 9 首核心歌曲完整支持谱面和弦名、顶部和弦栏与和弦指法词典；已安装旧版 App 的设备覆盖升级 v1.4.17 后将按递增的 `revision` 自动刷新曲包数据。

---

## 2026-12-03 · 切换为云端 CI 优先作业流与 GitHub Releases 裸 APK 自动直发

### 调整原因
Windows 本机仅 16 GB 内存，本地运行 Gradle 全量单测、Lint 与打包容易挤占内存并阻塞远控响应；且原有 GitHub Actions 仅上传 `.zip` 格式的 Actions Artifact，手机下载安装仍需登录并手动解压。

### 具体改动
1. **`.github/workflows/android.yml`**：为 `release` 作业授予最小必要权限 `contents: write`，在正式签名校验通过后自动使用 Runner 自带 `gh release` 创建或原地刷新对应 `v<versionName>` 的 GitHub Release（附裸 `.apk` 附件与版本/SHA-256 说明，并指向 `latest`）。
2. **新增 `scripts/ci-watch.ps1`**：基于 GitHub REST API 实现零 Gradle 内存开销的云端 CI 盯梢脚本，支持等待完成、失败时自动拉取失败作业关键报错与尾部日志、绿灯时直接输出手机可点击下载的裸 APK 直链。
3. **同步净化文档**：更新 `AGENTS.md`、`README.md` 与 `docs/build-variants.md`，统一为「本地改代码 + 轻量校验 + `git push` + `ci-watch.ps1`」默认作业流，`build-local.ps1` 退居离线应急入口。

### 预期效果
- 日常开发本地零 Gradle 内存开销与终端死等，出错直接拉回云端精准日志快速闭环。
- 每次 `main` 绿灯后手机访问 `releases/latest` 即可一键下载裸 `.apk` 覆盖安装，免解压且长期保留。

---

## 2026-12-03 · 本机低内存构建保护与分步验证规范

### 调整原因
2026-12-02 与 2026-12-03 两次在本机（16 GB RAM）执行三合一全量命令（`:app:testDebugUnitTest :app:lintDebug :app:assembleRelease`）时，Gradle Daemon（`-Xmx2048m`）、独立 Kotlin Compiler Daemon 与 Robolectric Test Executor（`2g`）三个 JVM 并发叠峰达 6~7 GB，引发剧烈磁盘换页与 JVM Native OOM（`malloc failed`），导致全量任务卡死超 1 小时并拖慢整机响应。

### 具体改动
1. **`scripts/build-local.ps1` 内置本地低内存护栏**：非控制类命令运行前自动打印可用物理内存与系统提交率（`< 1.5 GB` 或 `> 85%` 时预警），并默认注入 `--no-daemon --max-workers=2 --console=plain -Pkotlin.compiler.execution.strategy=in-process -PguitarTestMaxHeap=1536m`（消除独立 Kotlin Daemon JVM 并限制本地并行与测试堆）。
2. **`gradle.properties` & `app/build.gradle.kts`**：将 Gradle 默认堆下调至 `-Xmx1536m`；单测堆上限改为读取 `-PguitarTestMaxHeap`（默认仍保留 `2g`，GitHub Actions CI 全量流水线保持原速不受影响）。
3. **`AGENTS.md`**：将本地验证命令由三合一拆分为分步串行（定向单测优先，全检分步跑，内存紧张时交由 CI）。

### 预期效果
- 本地构建峰值由 3 个 JVM（6~7 GB）降至最多 2 个 JVM（约 2.5~3 GB），大幅降低 16 GB 机器换页卡死与 OOM 风险。
- GitHub Actions 云端 `verify` / `release` 流水线行为与速度保持不变。

---

## 2026-12-02 · 曲库命名与分类理顺、网盘曲包同步及 2/4 拍预备拍切换（v1.4.16）

### 调整原因
1. 既有曲包 `display.title` 与文件名混杂版本号、小节数、修复说明等过程后缀；曲库「教学 / 歌曲」筛选完全依赖 `practices.json` 是否含 `lesson` / `teaching` 字段，导致附带演奏技巧说明的歌曲被错归入「教学」，而纯音阶基本功曲包被错归入「歌曲」。
2. Google Drive【曲包】根目录存在重复上传副本、旧版 r9 与两首新包协议校验报错（泛音空弦/MIDI 与推弦曲线时间重复/越界），且《太阳》尾奏含 `AlphaScoreAdapter` 暂不支持的渐变速度。
3. 预备拍原先对 4/4 拍固定倒数 4 拍，快速起练短句时缺少 2 拍精简倒数选项。

### 具体改动
1. **统一命名与预装曲库升级（20 首：16 歌曲 + 4 教学）**：
   - 全量规范 `app/src/main/assets/song-packages/*.gpractice` 为干净的 `kebab-case.gpractice` 文件名，清理 `display.title` 过程后缀并将作者/编配/调弦信息归入 `display.author`，同步递增各包 `revision` 以便旧机无缝覆盖升级。
   - 按确认方案移除旧版 C 调 32 小节《卡农》试听版，收录《卡农（Drop D 指弹版）》，并将《小星星变奏曲（K.265）》升级为网盘 r10 完整版（主题 + 第一变奏，48 小节 8 练）。
   - 收录网盘新增的《单相思（カタオモイ）》、《太阳（太陽）》（尾奏 1 拍 80→60 BPM 渐慢改为 4 级十六分阶梯速度以适配 AlphaTab 播放）、《Rewrite（前奏）》以及两套 A 小调五声音阶基本功训练。
   - 按乐理修复并收录两首报错新包：《Imprisoned XII》（修正 6 处自然泛音空弦 `fret=0`/`midi=soundMidi` 及 1 处推弦重复采样点）、《ただ君に晴れ》（修正 11 处推弦曲线采样点重复/越界及第 80–81 小节跨段延音 `tie-33` 边界策略）。
2. **彻底理顺「教学 / 歌曲」分类**：
   - 在全部预装包 `manifest.json -> extensions` 写入显式 `"library.category": "song" | "teaching"`；`SongReader` / `SongPackage` / `SongRepository` 读取并缓存该字段，`PackageLibrary.kt` 优先采用显式分类，外部未声明旧包仍回退原 `lesson`/`teaching` 推断逻辑。
3. **预备拍支持「2 拍 / 4 拍」切换**：
   - 新增 `CountInMode`（`TWO_BEATS` / `FOUR_BEATS`，默认 `FOUR_BEATS`）并持久化至 `SharedPreferences`；在右上角音量与预备拍弹窗（`VolumeSheet`）新增两段切换控件，底部四主控布局不变。
   - 将 `CountInMode` 贯穿 `CountInPlan`、`AlphaScoreAdapter.adaptMidi`、`AlphaPlayback.MidiLoadKey` 与 `StageCountInCue`；选择「2 拍」时所有拍号固定给 2 拍基础倒数，弱起小节自动补齐前置拍位以保证入拍网格准确。
4. **Google Drive【曲包】同步与版本递增**：
   - 将网盘重复副本及旧版 `mozart-k265-theme-variation1-r9.gpractice.zip` 移入回收站，原地更新并重命名全部 20 份 `.gpractice` 及 `曲包清单.md` 与仓库保持一致。
   - `app/build.gradle.kts` 递增版本至 `1.4.16`（`versionCode = 126`），同步更新 Python/Android 单元测试。

### 预期效果
- 曲库列表名称清爽统一，「歌曲（16）」与「教学（4）」分类 100% 准确且不丢失歌曲内演奏技巧说明。
- 练琴时可一键切换 2 拍 / 4 拍预备拍并跨重启持久化，弱起与循环段落均与音频倒数及上方逐拍提示严格对齐。
- Google Drive【曲包】目录无重复/失效文件，与仓库预装包逐字节同步。

---

## 2026-12-02 · 重构 AGENTS.md 为快速定位与接手指南

### 调整原因
上一版 `AGENTS.md` 偏重规范约束，缺少本地仓库路径、源码目录一句话地图、本机 JDK 17/MinGit 工具链坐标与 `--no-daemon` 避坑命令，新会话接手仍需反复摸索环境。

### 具体改动
- 将根目录 `AGENTS.md` 精简重构为四段式快速接手手册（仓库与源码速查、本机工具链与常用命令、核心基线、交付与留痕），保持单一权威入口不制造大小写重复文件。

### 预期效果
- 后续任意 Antigravity / Codex 实例打开项目即可 10 秒定位入口文件、直接跑通本机验证命令并遵循核心基线。

---

## 2026-12-02 · 全面打扫整理与维护接管基线

### 调整原因
项目早期由用户与 Codex 边开发边维护，长期积累了以下工程债务与上下文污染：
1. `AGENTS.md` 及多份 `docs/` 文档夹杂过时的旧播放器防卫禁令、已完工施工单（如 1.4.6 整合方案）、与代码脱节的旧目录引用（已删的 `audio/Pcm.kt`、`app/src/debug/assets/guitar/`）以及“不新增单元测试”等临时施工口令。
2. 仓库内残留早期下线旧播放器时的一次性脚本（`audit-runtime-isolation.py`）、废弃构建变体（`compare`/`standalone` 及 `app/src/compare/`）、APK 资产中 4 份零引用旧 v1 schema，以及 5 个已决定废弃的旧 5 文件预装包（`daily-practice`、`demo-c`、`demo-capo`、`demo-rock`、`teaching-native`）及其配套生成器/审计脚本。
3. 本地存在约 1.1 GB 仓库内未追踪旧构建/验收垃圾（`output/` 等）及约 45.7 GB 仓库外历史调试/归档目录；本机默认 Java 9 导致 `build-local.ps1` 无法开箱即用，且系统缺少可用 `git` 命令。

### 具体改动
1. **规范与文档净化**：
   - 重写 `README.md`、`AGENTS.md`、`docs/README.md`、`docs/build-variants.md`、`docs/song-package-v2.md`、`docs/来源与许可.md`、`assets/README.md`，清除旧残骸与负向反例污染，建立正向精炼规范。
   - 删除已完工的旧施工单 `docs/曲包库与连续练习-整合实施方案.md`。
   - 新增独立 `CHANGELOG.md` 留痕专档。
2. **仓库废品与旧预装包清理**：
   - 废弃并删除 5 个旧 5 文件预装曲包（`daily-practice.gpractice`、`demo-c.gpractice`、`demo-capo.gpractice`、`demo-rock.gpractice`、`teaching-native.gpractice`），同步清理仅服务于这 5 个包的生成/审计脚本，移除 `SongRepository.kt`/`PhraseSettings.kt` 对 `local.teaching-native` 的硬编码，并更新 Kotlin/Python 测试与 CI 校验为覆盖全部现存三文件 v2 预装包。
   - 删除零引用的 `scripts/audit-runtime-isolation.py` 与 `scripts/runtime-retired-types.json`。
   - 移除 `app/build.gradle.kts` 中的 `compare`/`standalone` 构建变体并删除 `app/src/compare/`。
   - 删除 `app/src/main/assets/song-contract/` 下 App 零引用的 4 份旧 v1 schema（`manifest.schema.json`、`provenance.schema.json`、`review.schema.json`、`capabilities.json`）；保留根目录 `contracts/song-package/v1/` 供回归测试。
   - `.gitignore` 增补 `.serena/`；`scripts/build-local.ps1` 增加本机 JDK 17 自动探测兜底。
3. **本地环境与磁盘清理**：
   - 清理仓库内 `output/`、`docs/validation/`、`.serena/`、`work/` 与失效软链 `.local`，以及仓库外 3 个历史目录（释放约 47 GB 磁盘空间）。
   - 配通本机用户态便携 Git，实现常规本地 `git commit` 与 HTTPS `git push`。

### 预期效果
- 项目文档与代码现状 100% 一致，后续维护零历史上下文污染。
- 预装曲库 100% 统一为三文件 v2 `.gpractice` 格式（13 首），无废弃构建变体与死脚本。
- 本地与 GitHub Actions 全量 Python 曲包校验、Android 单元测试、Lint 与 Release 编译全部通过。
