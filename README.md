# 吉他练习 (Guitar Practice)

个人自用离线 Android 吉他练习 App。曲包驱动内容，统一 AlphaTab 1.8.4 练琴舞台：上方可折叠横置指板、主体六线谱、底部单排【BPM、播放/暂停、循环、节拍】主控；自由选段练习，全局速度 20～240 BPM。

## 项目结构

- **Android 主源码**：`app/src/main/java/com/a3322505a/guitarlearning/`
  - `ui/`：主界面 `PracticeApp.kt`、曲包管理 `SongLibrary.kt`、曲库 `PackageLibrary.kt`、共享组件 `AppUiKit.kt` 与主题系统
  - `alphatab/`：AlphaTab 1.8.4 原生宿主 `NativeScore.kt`、播放控制 `AlphaPlayback.kt`、谱面适配与预备拍
  - `assets/song/`：三文件 v2 曲包读取 `SongReader.kt`、事务曲库 `SongRepository.kt` 与严格 JSON Schema 校验
  - `music/` & `practice/`：乐理、谱面校验、段落编译与练习偏好存储
- **预装曲包**：`app/src/main/assets/song-packages/`（统一三文件 v2 `.gpractice` 格式）
- **脚本工具**：`scripts/`（曲包构建 `song-package.py`、旧包转换 `convert-song-packages-v2.py`、本地构建 `build-local.ps1`、签名 `sign-local.ps1`、SoundFont 生成 `build-practice-soundfont.py`）

## 文档索引

- [开发维护规范](AGENTS.md)
- [架构决策与踩坑录](docs/DECISIONS.md)
- [UI 设计系统](DESIGN_SYSTEM.md)
- [变更与调整日志](CHANGELOG.md)
- [本地构建、签名与 CI 发包](docs/build-variants.md)
- [三文件曲包 v2 制作指南](docs/song-package-v2.md)
- [素材来源与许可](docs/来源与许可.md)
- [详细文档目录](docs/README.md)

## 快速验证与手机安装

* **日常验证与云端发包（推荐）**：全量 Android 单测、Lint 与正式签名打包交由 GitHub Actions 云端执行；推送 `main` 后运行 `./scripts/ci-watch.ps1 -Wait` 查看状态、拉取失败日志或获取最新安装包链接。
* **手机直接下载安装（正式签名裸 APK）**：访问 [Releases Latest](https://github.com/a3322505a-sys/guitar-practice/releases/latest) 直接下载 `GuitarPractice-<versionName>.apk` 覆盖安装。

```powershell
# 曲包协议与预装包回归测试（本地秒级轻量校验）
$env:PYTHONPATH = "scripts"
python -m unittest test_song_packages -v

# 跟踪当前提交的云端 CI 校验、报错日志与发包链接
./scripts/ci-watch.ps1 -Wait
```
