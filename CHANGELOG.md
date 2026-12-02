# 变更与调整日志 (CHANGELOG)

本文件作为独立工程留痕专档，记录本项目的规范调整、架构清理、构建配置变更与版本迭代。所有历史记录只追加、不覆盖。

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
